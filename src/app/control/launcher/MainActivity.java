/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends ThemedActivity {
    public static final String EXTRA_APPS = "control.all_apps_ring";
    public static final String EXTRA_CAMERA_ID = "control.camera_id";
    public static final String EXTRA_CHAT_CHANNEL_ID = "control.chat_channel";
    public static final String EXTRA_CHAT_CHANNEL_KEY = "control.chat_key";
    public static final String EXTRA_CHAT_NAME = "control.chat_name";
    public static final String EXTRA_CHAT_PEER = "control.chat_peer";
    public static final String EXTRA_DIALER = "control.ring_dialer";
    public static final String EXTRA_PAGE = "control.page";
    public static final String EXTRA_PREVIEW_INTRO = "control.preview_intro";
    public static final String EXTRA_REQUEST_CONTACTS = "request_contacts_permission";
    public static final String EXTRA_REQUEST_HOME_ROLE = "control.request_home_role";
    public static final String EXTRA_SEARCH = "control.ring_search";
    public static final String EXTRA_TUNE_CHANNEL = "control.tune_channel";
    public static final String EXTRA_URL = "control.url";
    public static final String EXTRA_WALKIE_SETTINGS = "control.walkie_settings";
    public static final int PAGE_BROWSER = 0;
    public static final int PAGE_CAMERAS = -4;
    public static final int PAGE_CHAT = -3;
    public static final int PAGE_HOME = 1;
    public static final int PAGE_MESSAGES = 2;
    public static final int PAGE_WALKIE = -2;
    public static final int REQ_CHAT_LISTEN = 7300;
    public static final int REQ_CONTACTS = 1007;
    public static final int REQ_HOME_ROLE = 7100;
    public static final int REQ_WALKIE_LISTEN = 7200;
    public static volatile boolean launcherForeground;
    private static WeakReference<MainActivity> live;
    private boolean activityResumed;
    private BackgroundView backgroundView;
    private BrowserPage browserPage;
    private ChatPage chatPage;
    private CircleMenuView circleMenu;
    private BroadcastReceiver displayLockReceiver;
    private boolean displayOffArmed;
    private boolean gripOpenedRing;
    private GripSensorRing.Controller gripRingController;
    private HomePage homePage;
    private boolean introArmedByScreenOff;
    private int introLayoutRetries;
    private int introPauseRetries;
    private boolean introPending;
    private boolean introPreviewPending;
    private MessageLogs.Entry logTapCandidate;
    private MessagesPage messagesPage;
    private PagerLayout pager;
    private boolean pagesLive;
    private OnBackInvokedCallback ringSearchBackCallback;
    private EditText ringSearchField;
    private boolean ringSearchFieldGesture;
    private boolean ringSearchImeVisible;
    private boolean ringSearchOpen;
    private TextView saverBattery;
    private TextView saverClock;
    private LinearLayout saverOverlay;
    private BroadcastReceiver saverReceiver;
    private SceneTimeOverlayView sceneTimeOverlay;
    private float sceneTouchDownX;
    private float sceneTouchDownY;
    private SkyIntroView skyIntro;
    private FrameLayout stage;
    private WalkiePage walkiePage;
    private final Handler ringSearchIdleHandler = new Handler(Looper.getMainLooper());
    private final Runnable ringSearchIdleHide = new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda23
        @Override // java.lang.Runnable
        public final void run() {
            MainActivity.this.lambda$new$0();
        }
    };
    private int currentPage = 1;
    private final Handler saverHandler = new Handler(Looper.getMainLooper());
    private final Runnable saverTick = new Runnable() { // from class: app.control.launcher.MainActivity.1
        @Override // java.lang.Runnable
        public void run() {
            MainActivity.this.updateSaverStrip();
            MainActivity.this.saverHandler.postDelayed(this, 30000L);
        }
    };
    private final Runnable ringHostCloser = new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda24
        @Override // java.lang.Runnable
        public final void run() {
            MainActivity.this.lambda$new$8();
        }
    };
    private final RingItems.Source ringSource = new RingItems.Source() { // from class: app.control.launcher.MainActivity.6
        @Override // app.control.launcher.RingItems.Source
        public List<RingItems.Item> itemsFor(int i) {
            switch (i) {
                case 0:
                    return MainActivity.this.homeRingItems();
                case 1:
                    return MainActivity.this.browserRingItems();
                case 2:
                    return MainActivity.this.walkieRingItems();
                case 3:
                    return MainActivity.this.openAppRingItems();
                case 4:
                    return MainActivity.this.activityRingItems();
                case 5:
                    return MainActivity.this.connectionsRingItems();
                case 6:
                    return MainActivity.this.settingsRingItems();
                case 7:
                    return MainActivity.this.walletRingItems();
                case 8:
                    return RingItems.filesItems(MainActivity.this);
                case 9:
                    return new ArrayList();
                case 10:
                    return MainActivity.this.contactsRingItems();
                case 11:
                default:
                    return new ArrayList();
                case 12:
                    return MainActivity.this.chatRingItems();
                case 13:
                    return MainActivity.this.camerasRingItems();
            }
        }

        @Override // app.control.launcher.RingItems.Source
        public List<RingItems.Item> appsItemsFor(int i) {
            if (i == 1) {
                return MainActivity.this.openAppRingItems();
            }
            return i == 2 ? MainActivity.this.appRingItems() : MainActivity.this.openAppRingItems();
        }

        @Override // app.control.launcher.RingItems.Source
        public String emptyHint(int i) {
            switch (i) {
                case 0:
                    return "No favorites yet — pick them in Settings → Home screen → Choose favorites";
                case 1:
                    return "No bookmarks yet";
                case 3:
                    return "No open apps found — usage access may be off";
                case 7:
                    return "No cards saved yet — add one in the wallet";
                case 10:
                    return "No contacts yet — add one in Contacts";
                case 12:
                    return "No conversations yet — exchange contact cards or start a chat";
                case 13:
                    return "No cameras yet — scan or add one on the Cameras page";
                default:
                    return "";
            }
        }

        @Override // app.control.launcher.RingItems.Source
        public void onLeafAction(RingItems.Action action) {
            MainActivity.this.pager.setMenuOpen(false);
            switch (action.kind) {
                case 0:
                    InstalledApps.launch(MainActivity.this, action.text);
                    break;
                case 1:
                    if (DisplayLockActivity.isDisplayLockIntent(action.intent)) {
                        DisplayLockActivity.openFullscreen(MainActivity.this);
                    } else if (SettingsAdminActivity.isSettingsAdminIntent(action.intent)) {
                        SettingsAdminActivity.openFullscreen(MainActivity.this);
                    } else if (AppInspectorActivity.isInspectorIntent(action.intent)) {
                        AppInspectorActivity.openFloating(MainActivity.this, action.intent);
                    } else if (FileManagerActivity.isFileManagerIntent(action.intent)) {
                        FileManagerActivity.openFloating(MainActivity.this, action.intent);
                    } else if (SettingsActivity.isSettingsIntent(action.intent)) {
                        SettingsActivity.openFloating(MainActivity.this);
                    } else if (ChatActivity.isChatIntent(action.intent)) {
                        ChatActivity.openFloating(MainActivity.this, action.intent);
                    } else if (MessagesActivity.isMessagesIntent(action.intent)) {
                        MessagesActivity.openFloating(MainActivity.this, action.intent);
                    } else if (CameraActivity.isCameraIntent(action.intent)) {
                        CameraActivity.openFloating(MainActivity.this, action.intent.getStringExtra(MainActivity.EXTRA_CAMERA_ID));
                    } else if (WalletActivity.isWalletIntent(action.intent)) {
                        WalletActivity.openFloating(MainActivity.this);
                    } else if (ControlRoomActivity.isControlRoomIntent(action.intent)) {
                        ControlRoomActivity.openFloating(MainActivity.this, action.intent);
                    } else if (action.intent != null && action.intent.getComponent() != null && DeepViewActivity.class.getName().equals(action.intent.getComponent().getClassName())) {
                        DeepViewActivity.openFloating(MainActivity.this);
                    } else {
                        InspectorGuard.startSafely(MainActivity.this, action.intent, "Menu action");
                    }
                    break;
                case 2:
                    MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).tuneToChannel(action.number);
                    MainActivity.this.openWalkieRing();
                    break;
                case 3:
                    MainActivity.m713$$Nest$fgetbrowserPage(MainActivity.this).openUrl(action.text);
                    MainActivity.this.pager.goToPage(0, true);
                    break;
                case 4:
                    ChatActivity.openFloating(MainActivity.this, action.text);
                    break;
                case 5:
                    HomeRole.request(MainActivity.this, MainActivity.REQ_HOME_ROLE);
                    break;
                case 6:
                    try {
                        MainActivity.this.startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Open Settings → Notifications → Device and app notifications", 1).show();
                        return;
                    }
                    break;
                case 7:
                    CameraActivity.openFloating(MainActivity.this, action.text);
                    break;
                case 8:
                    MainActivity.this.pager.goToPage(1, true);
                    break;
                case 11:
                    OpenApps.closeAll(MainActivity.this);
                    MainActivity.this.pager.goToPage(1, true);
                    break;
                case 12:
                    Intent intent = new Intent(MainActivity.this, (Class<?>) ContactEditActivity.class);
                    intent.putExtra("index", action.number);
                    InspectorGuard.startSafely(MainActivity.this, intent, "Menu action");
                    break;
                case 13:
                    if (action.text != null && !action.text.isEmpty()) {
                        try {
                            MainActivity.this.startActivity(new Intent("android.intent.action.VIEW", Uri.parse(action.text)));
                        } catch (Exception e2) {
                            return;
                        }
                        break;
                    }
                    break;
                case 14:
                    MainActivity.this.requestContactsPermission();
                    break;
                case 15:
                    // 3.348: ring-menu Messages icon
                    // uses its own configured view.
                    MessagesViews348.openRingIcon(
                            MainActivity.this, null);
                    break;
            }
        }
    };

    /* JADX INFO: renamed from: -$$Nest$fgetbrowserPage, reason: not valid java name */
    static /* bridge */ /* synthetic */ BrowserPage m713$$Nest$fgetbrowserPage(MainActivity mainActivity) {
        mainActivity.ensurePage(0);
        return mainActivity.browserPage;
    }

    /* JADX INFO: renamed from: -$$Nest$fgetwalkiePage, reason: not valid java name */
    static /* bridge */ /* synthetic */ WalkiePage m721$$Nest$fgetwalkiePage(MainActivity mainActivity) {
        mainActivity.ensureWalkie();
        return mainActivity.walkiePage;
    }

    private void ensureChat() {
        if (this.chatPage == null) {
            StartupGuard.breadcrumb(this, "ensureChat-3.170");
            try {
                this.chatPage = new ChatPage(this);
            } catch (Throwable th) {
                RescueGuards.pageFailed(this, "Chat", th);
            }
        }
    }

    private void ensurePage(int i) {
        StartupGuard.breadcrumb(this, "ensurePage-3.170");
        switch (i) {
            case 0:
                if (this.browserPage == null) {
                    try {
                        BrowserPage browserPage = new BrowserPage(this);
                        this.browserPage = browserPage;
                        swapPagerPage(i, browserPage);
                    } catch (Throwable th) {
                        RescueGuards.pageFailed(this, "Browser", th);
                        return;
                    }
                }
                break;
            case 1:
                if (this.homePage == null) {
                    try {
                        HomePage homePage = new HomePage(this);
                        this.homePage = homePage;
                        swapPagerPage(i, homePage);
                    } catch (Throwable th2) {
                        RescueGuards.pageFailed(this, "Home", th2);
                        return;
                    }
                }
                break;
            case 2:
                if (this.messagesPage == null) {
                    try {
                        MessagesPage messagesPage = new MessagesPage(this);
                        this.messagesPage = messagesPage;
                        messagesPage.setCloseListener(new MessagesPage.CloseListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda7
                            @Override // app.control.launcher.MessagesPage.CloseListener
                            public final void onRequestClose() {
                                MainActivity.this.lambda$onCreate$1();
                            }
                        });
                        messagesPage.setTransparentBackground(false); // 3.375 stack solid black
                        swapPagerPage(i, messagesPage);
                    } catch (Throwable th3) {
                        RescueGuards.pageFailed(this, "Messages", th3);
                        return;
                    }
                }
                break;
        }
    }

    private void ensureWalkie() {
        if (this.walkiePage == null) {
            StartupGuard.breadcrumb(this, "ensureWalkie-3.170");
            try {
                this.walkiePage = new WalkiePage(this);
            } catch (Throwable th) {
                RescueGuards.pageFailed(this, "Walkie", th);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List settingsRingItems() {
        return SettingsRing.categoryItems();
    }

    private void swapPagerPage(int i, View view) {
        PagerLayout pagerLayout = this.pager;
        if (pagerLayout != null) {
            if (i >= pagerLayout.getChildCount()) {
                pagerLayout.addView(view);
            } else {
                pagerLayout.removeViewAt(i);
                pagerLayout.addView(view, i);
            }
        }
    }

    public static MainActivity liveActivity() {
        try {
            if (live == null) {
                return null;
            }
            return live.get();
        } catch (Exception e) {
            return null;
        }
    }

    public static void refreshHomeSections(Context context) {
        try {
            MainActivity mainActivity = live == null ? null : live.get();
            if (mainActivity == null || mainActivity.homePage == null) {
                return;
            }
            mainActivity.homePage.refresh();
        } catch (Throwable th) {
        }
    }

    public void showBrowserPage() {
        if (this.pager != null) {
            this.pager.goToPage(0, true);
        }
    }

    public static void openBrowserUrl(String str) {
        try {
            MainActivity mainActivity = live == null ? null : live.get();
            if (mainActivity != null && mainActivity.browserPage != null) {
                mainActivity.browserPage.openUrl(str);
                mainActivity.pager.goToPage(0, true);
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        if (!this.ringSearchImeVisible || this.ringSearchField == null) {
            return;
        }
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(this.ringSearchField.getWindowToken(), 0);
            }
        } catch (Exception e) {
        }
        this.ringSearchField.clearFocus();
        if (this.circleMenu != null) {
            CircleMenuView circleMenuView = this.circleMenu;
            CircleMenuView circleMenuView2 = this.circleMenu;
            Objects.requireNonNull(circleMenuView2);
            circleMenuView.postDelayed(new MainActivity$$ExternalSyntheticLambda39(circleMenuView2), 400L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void noteRingSearchActivity() {
        this.ringSearchIdleHandler.removeCallbacks(this.ringSearchIdleHide);
        if (this.ringSearchImeVisible) {
            this.ringSearchIdleHandler.postDelayed(this.ringSearchIdleHide, 5000L);
        }
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean padContentForSystemBars() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        StartupGuard.breadcrumb(this, "main-onCreate-3.170 first");
        CrashGuard.install(this);
        SuspendRecovery281.maybeAutoRecover(this);
        StartupGuard.noteStartup(this);
        if (RescueGuards.shouldOpenRescue(this)) {
            RescueGuards.openRescue(this);
            finish();
            return;
        }
        live = new WeakReference<>(this);
        try {
            RescueGuards.sanitizePrefs(this);
        } catch (Throwable th) {
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        StartupGuard.breadcrumb(this, "main-setContentView-3.170");
        setContentView(linearLayoutColumn);
        this.pager = new PagerLayout(this);
        StartupGuard.breadcrumb(this, "page-lazy-Browser-3.170");
        StartupGuard.breadcrumb(this, "page-lazy-Home-3.170");
        StartupGuard.breadcrumb(this, "page-lazy-Messages-3.170");
        StartupGuard.breadcrumb(this, "page-lazy-Walkie-3.170");
        StartupGuard.breadcrumb(this, "page-lazy-Chat-3.170");
        this.pager.addView(RescueGuards.pageOrPlaceholder(this, (View) null, "Browser"));
        this.pager.addView(RescueGuards.pageOrPlaceholder(this, (View) null, "Home"));
        this.pager.addView(RescueGuards.pageOrPlaceholder(this, (View) null, "Messages"));
        this.pager.setListener(new PagerLayout.Listener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda9
            @Override // app.control.launcher.PagerLayout.Listener
            public final void onPageSelected(int i) {
                MainActivity.this.lambda$onCreate$2(i);
            }
        });
        this.stage = new FrameLayout(this);
        this.backgroundView = new BackgroundView(this);
        this.stage.addView(this.backgroundView, new FrameLayout.LayoutParams(-1, -1));
        this.stage.addView(this.pager, new FrameLayout.LayoutParams(-1, -1));
        this.sceneTimeOverlay = new SceneTimeOverlayView(this);
        this.stage.addView(this.sceneTimeOverlay, new FrameLayout.LayoutParams(-1, -1));
        // 3.393: identity widget moved into the
        // HomePage flow (was a stage overlay in
        // 3.392 overlapping Favorites/icons).
        this.skyIntro = new SkyIntroView(this);
        this.stage.addView(this.skyIntro, new FrameLayout.LayoutParams(-1, -1));
        this.circleMenu = CircleMenuView.shared(this);
        this.gripRingController = new GripSensorRing.Controller(this, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.openRingFromGrip();
            }
        }, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.selectRingFromGripRelease();
            }
        }, null);
        attachRingToStage();
        linearLayoutColumn.addView(this.stage, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.stage.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return MainActivity.this.lambda$onCreate$3(view, windowInsets);
            }
        });
        this.stage.requestApplyInsets();
        this.pager.setMenuTouchHandler(new PagerLayout.MenuTouchHandler() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda13
            @Override // app.control.launcher.PagerLayout.MenuTouchHandler
            public final boolean onMenuTouch(MotionEvent motionEvent) {
                return MainActivity.this.lambda$onCreate$4(motionEvent);
            }
        });
        this.pager.setChromeLongPressListener(new PagerLayout.ChromeLongPressListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda14
            @Override // app.control.launcher.PagerLayout.ChromeLongPressListener
            public final void onChromeLongPress(float f, float f2) {
                MainActivity.this.lambda$onCreate$5(f, f2);
            }
        });
        this.pager.setBottomStripGate(new BooleanSupplier() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda15
            @Override // java.util.function.BooleanSupplier
            public final boolean getAsBoolean() {
                return MainActivity.this.lambda$onCreate$6();
            }
        });
        this.pager.setBottomStripListener(new PagerLayout.BottomStripListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda16
            @Override // app.control.launcher.PagerLayout.BottomStripListener
            public final void onBottomSwipeUp() {
                MainActivity.this.openAllAppsRing();
            }
        });
        this.pager.setWallpaperTapListener(new PagerLayout.WallpaperTapListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda17
            @Override // app.control.launcher.PagerLayout.WallpaperTapListener
            public final void onWallpaperTap() {
                MainActivity.this.lambda$onCreate$7();
            }
        });
        this.pager.setSceneTapListener(new PagerLayout.SceneTapListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda8
            @Override // app.control.launcher.PagerLayout.SceneTapListener
            public final boolean onSceneTap(float f, float f2) {
                return MainActivity.this.onSceneTap(f, f2);
            }
        });
        try {
            this.saverOverlay = buildSaverOverlay();
            this.stage.addView(this.saverOverlay, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable th2) {
            this.saverOverlay = null;
        }
        this.pager.goToPage(1, false);
        handleIntent(getIntent());
        this.displayLockReceiver = new BroadcastReceiver() { // from class: app.control.launcher.MainActivity.2
            @Override // android.content.BroadcastReceiver
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if ("android.intent.action.SCREEN_OFF".equals(action)) {
                    MainActivity.this.displayOffArmed = true;
                    MainActivity.this.introArmedByScreenOff = true;
                    SkyIntroView.noteLocked(context);
                    return;
                }
                if ("android.intent.action.USER_PRESENT".equals(action)) {
                    MainActivity.this.displayOffArmed = false;
                    SkyIntroView.noteUnlocked(context, "keyguard");
                    MainActivity.this.requestSkyIntro("unlock");
                    return;
                }
                if ("android.intent.action.SCREEN_ON".equals(action)) {
                    KeyguardManager keyguardManager = (KeyguardManager) MainActivity.this.getSystemService(KeyguardManager.class);
                    boolean z = keyguardManager != null && keyguardManager.isKeyguardLocked();
                    boolean z2 = keyguardManager != null && keyguardManager.isKeyguardSecure();
                    if (!GripDisplayService.enabled(context)) {
                        if ((z || (MainActivity.this.displayOffArmed && !z2)) && DisplayLockActivity.fingerprintReady(context) && !Prefs.get(context).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
                            MainActivity.this.displayOffArmed = false;
                            DisplayLockActivity.openFullscreenAuto(context, z);
                        }
                    }
                }
            }
        };
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.USER_PRESENT");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(this.displayLockReceiver, intentFilter, 4);
        } else {
            registerReceiver(this.displayLockReceiver, intentFilter);
        }
        if (Prefs.get(this).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
            startActivity(new Intent(this, (Class<?>) LockActivity.class));
        }
        if (!Prefs.get(this).getBoolean(Prefs.KEY_FIRSTRUN_DONE, false)) {
            startActivity(new Intent(this, (Class<?>) SetupActivity.class));
        }
        // 3.389 five-digit-default-3.389: migrate/claim
        // the 5-digit calling account automatically.
        NumberMigration389.ensureFiveDigit(this);
        StartupGuard.breadcrumb(this, "main-onCreate-end-3.170");
        CrashGuard.maybeShowLastCrash(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        this.pager.goToPage(1, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Unreachable blocks removed: 4, instructions: 6 */
    public /* synthetic */ WindowInsets lambda$onCreate$3(View view, WindowInsets windowInsets) {
        int i;
        int iMax;
        try {
            Ui.transparentNavbar(this);
            int systemWindowInsetTop = windowInsets.getSystemWindowInsetTop();
            int systemWindowInsetBottom = windowInsets.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT < 30) {
                i = 0;
            } else {
                i = windowInsets.getInsets(WindowInsets.Type.ime()).bottom;
            }
            boolean z = this.ringSearchImeVisible;
            this.ringSearchImeVisible = i > 0;
            if (this.ringSearchImeVisible && !z) {
                noteRingSearchActivity();
            } else if (!this.ringSearchImeVisible) {
                this.ringSearchIdleHandler.removeCallbacks(this.ringSearchIdleHide);
            }
            if (Build.VERSION.SDK_INT >= 30) {
                iMax = Math.max(systemWindowInsetBottom, windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom);
            } else {
                iMax = Math.max(systemWindowInsetBottom, windowInsets.getSystemWindowInsetBottom());
            }
            int iMax2 = Math.max(systemWindowInsetBottom, i);
            setStageChildInsets(this.pager, systemWindowInsetTop, iMax2);
            if (this.circleMenu.hostedBy(this.stage)) {
                // 3.330 (Tim screenshot: ring
                // not whole screen, search in
                // Camera): ring open = true
                // fullscreen, no status/nav
                // inset margins, search field
                // gone in Camera/Location/
                // Open-apps submenus.
                boolean ringOpen330 = false;
                int parent330 = -1;
                try {
                    java.lang.reflect.Field of =
                            this.circleMenu
                                    .getClass()
                                    .getDeclaredField(
                                            "open");
                    of.setAccessible(true);
                    ringOpen330 = of.getBoolean(
                            this.circleMenu);
                    java.lang.reflect.Field pf =
                            this.circleMenu
                                    .getClass()
                                    .getDeclaredField(
                                            "parent");
                    pf.setAccessible(true);
                    parent330 = pf.getInt(
                            this.circleMenu);
                } catch (Throwable ignored) {
                }
                if (ringOpen330
                        && RingZoom
                                .searchHiddenParent321(
                                        parent330)
                        && this.ringSearchField
                                != null) {
                    this.ringSearchField
                            .setVisibility(8);
                }
                if (this.ringSearchField != null && this.ringSearchField.getVisibility() == 0) {
                    FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.ringSearchField.getLayoutParams();
                    int iMax3 = Math.max(i, iMax);
                    layoutParams.bottomMargin = Ui.dp(this, 12.0f) + iMax3;
                    this.ringSearchField.setLayoutParams(layoutParams);
                    // 3.324 (Tim): surrounding section
                    // around the search pill is
                    // transparent -- the ring itself
                    // extends full-height behind the
                    // pill (padding reserves the old
                    // 76dp geometry, boundsHeight
                    // subtracts it) instead of ending
                    // above a separate dark stage
                    // band. Pill itself unchanged.
                    this.circleMenu.setPadding(0, 0, 0, Ui.dp(this, 76.0f));
                } else {
                    this.circleMenu.setPadding(0, 0, 0, 0);
                }
                setStageChildInsets(this.circleMenu,
                        ringOpen330 ? 0
                                : systemWindowInsetTop,
                        ringOpen330 ? 0 : iMax2);
            }
        } catch (Throwable th) {
        }
        return windowInsets;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$4(MotionEvent motionEvent) {
        if (motionEvent.getActionMasked() == 0 && TouchGuard.reconcile(this)) {
            return false;
        }
        if (this.ringSearchField != null && this.ringSearchField.getVisibility() == 0) {
            int actionMasked = motionEvent.getActionMasked();
            if (actionMasked == 0) {
                float x = motionEvent.getX() + this.pager.getLeft();
                float y = motionEvent.getY() + this.pager.getTop();
                this.ringSearchFieldGesture = x >= ((float) this.ringSearchField.getLeft()) && x < ((float) this.ringSearchField.getRight()) && y >= ((float) this.ringSearchField.getTop()) && y < ((float) this.ringSearchField.getBottom());
            }
            if (this.ringSearchFieldGesture) {
                MotionEvent motionEventObtain = MotionEvent.obtain(motionEvent);
                motionEventObtain.offsetLocation(this.pager.getLeft() - this.ringSearchField.getLeft(), this.pager.getTop() - this.ringSearchField.getTop());
                boolean zDispatchTouchEvent = this.ringSearchField.dispatchTouchEvent(motionEventObtain);
                motionEventObtain.recycle();
                if (actionMasked == 1 || actionMasked == 3) {
                    this.ringSearchFieldGesture = false;
                }
                return zDispatchTouchEvent;
            }
        }
        return this.circleMenu.hostedBy(this.stage) && this.circleMenu.onMenuTouch(motionEvent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(float f, float f2) {
        this.gripOpenedRing = false;
        hideRingSearch();
        attachRingToStage();
        this.circleMenu.showAtHeld(f, f2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$onCreate$6() {
        return this.currentPage == 1;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7() {
        if (this.pager.getCurrentPage() == 1) {
            minimizeAllApps();
        }
    }

    private void setStageChildInsets(View view, int i, int i2) {
        if (view == null) {
            return;
        }
        ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        if (layoutParams instanceof FrameLayout.LayoutParams) {
            FrameLayout.LayoutParams layoutParams2 = (FrameLayout.LayoutParams) layoutParams;
            layoutParams2.topMargin = i;
            layoutParams2.bottomMargin = i2;
            view.setLayoutParams(layoutParams2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$8() {
        this.pager.setMenuOpen(false);
    }

    private void attachRingToStage() {
        this.circleMenu.attachTo(this.stage, this.ringHostCloser);
        configureRingForLauncher();
        this.stage.requestApplyInsets();
    }

    private void configureRingForLauncher() {
        this.circleMenu.setOutsideTouchDismisses(false);
        this.circleMenu.setOpenChangeListener(new CircleMenuView.OpenChangeListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda0
            @Override // app.control.launcher.CircleMenuView.OpenChangeListener
            public final void onOpenChange(boolean z) {
                MainActivity.this.syncRingSearchField(z);
            }
        });
        this.circleMenu.setSearchExitListener(new CircleMenuView.SearchExitListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda1
            @Override // app.control.launcher.CircleMenuView.SearchExitListener
            public final void onSearchSwipeUp() {
                MainActivity.this.resetRingSearchToMain();
            }
        });
        this.circleMenu.setSearchActivityListener(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.noteRingSearchActivity();
            }
        });
        this.circleMenu.setKeyboardGate(new CircleMenuView.KeyboardGate() { // from class: app.control.launcher.MainActivity.3
            @Override // app.control.launcher.CircleMenuView.KeyboardGate
            public boolean keyboardUp() {
                return MainActivity.this.ringSearchImeVisible;
            }

            @Override // app.control.launcher.CircleMenuView.KeyboardGate
            public void hideKeyboard() {
                try {
                    InputMethodManager inputMethodManager = (InputMethodManager) MainActivity.this.getSystemService("input_method");
                    if (inputMethodManager != null && MainActivity.this.ringSearchField != null) {
                        inputMethodManager.hideSoftInputFromWindow(MainActivity.this.ringSearchField.getWindowToken(), 0);
                    }
                } catch (Exception e) {
                }
                if (MainActivity.this.ringSearchField != null) {
                    MainActivity.this.ringSearchField.clearFocus();
                }
            }
        });
        this.circleMenu.setListener(new CircleMenuView.Listener() { // from class: app.control.launcher.MainActivity.4
            @Override // app.control.launcher.CircleMenuView.Listener
            public void onChoose(int i) {
                MainActivity.this.gripOpenedRing = false;
                if (i != 14) {
                    MainActivity.this.pager.setMenuOpen(false);
                    MainActivity.this.hideRingSearch();
                }
                MainActivity.this.chooseMenuItem(i);
            }

            @Override // app.control.launcher.CircleMenuView.Listener
            public void onDismiss() {
                MainActivity.this.gripOpenedRing = false;
                MainActivity.this.pager.setMenuOpen(false);
                boolean z = MainActivity.this.ringSearchOpen;
                MainActivity.this.hideRingSearch();
                if (z) {
                    MainActivity.this.pager.goToPage(1, true);
                }
            }
        });
        this.circleMenu.setSource(this.ringSource);
        this.circleMenu.setWalkieHost(new CircleMenuView.WalkieHost() { // from class: app.control.launcher.MainActivity.5
            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public int currentChannel() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).currentChannelNumber();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public void tune(int i) {
                MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).tuneToChannel(i);
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public void setRingActive(boolean z) {
                MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).setRingActive(z);
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public void pttDown() {
                MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).pressRingPtt();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public void pttUp() {
                MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).releaseRingPtt();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public boolean isTalking() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).isRingTalking();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public void showChannelSettings(int i) {
                MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).showRingChannelSettings(i);
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public java.util.List<RingItems.Item> channelSubmenuItems381(int i) {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).channelSubmenuItems381(i);
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public String lcdRoadLine() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).lcdRoadLine();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public String lcdModeLine() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).lcdModeLine();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public String lcdBadgeLine() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).lcdBadgeLine();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public String lcdTickerText() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).lcdTickerText();
            }

            @Override // app.control.launcher.CircleMenuView.WalkieHost
            public boolean lcdTickerScroll() {
                return MainActivity.m721$$Nest$fgetwalkiePage(MainActivity.this).lcdTickerScroll();
            }
        });
    }

    private void minimizeAllApps() {
        try {
            Intent intent = new Intent("android.intent.action.MAIN");
            intent.addCategory("android.intent.category.HOME");
            intent.addFlags(268435456);
            startActivity(intent);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openWalkieRing() {
        ensureWalkie();
        this.gripOpenedRing = false;
        attachRingToStage();
        this.pager.setMenuOpen(true);
        this.circleMenu.showWalkieRing();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openDialerRing() {
        this.gripOpenedRing = false;
        attachRingToStage();
        this.pager.setMenuOpen(true);
        this.circleMenu.showDialerRing();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRingFromGrip() {
        try {
            if (!GripDisplayService.shouldSuppressRingOpen() && !isFinishing() && !isDestroyed() && this.pagesLive && hasWindowFocus() && !Prefs.get(this).getBoolean(Prefs.KEY_APP_LOCKED, false) && !PowerSaver.isActive(this) && !CircleMenuView.isAnyMenuOpen()) {
                KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
                if (keyguardManager == null || !keyguardManager.isKeyguardLocked()) {
                    hideRingSearch();
                    attachRingToStage();
                    this.pager.setMenuOpen(true);
                    this.circleMenu.showAt((this.circleMenu.getWidth() > 0 ? this.circleMenu.getWidth() : getResources().getDisplayMetrics().widthPixels) / 2.0f, (this.circleMenu.getHeight() > 0 ? this.circleMenu.getHeight() : getResources().getDisplayMetrics().heightPixels) * 0.62f);
                    this.gripOpenedRing = this.circleMenu.isOpen();
                }
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void selectRingFromGripRelease() {
        boolean z = this.gripOpenedRing;
        this.gripOpenedRing = false;
        if (z) {
            try {
                if (!isFinishing() && !isDestroyed() && this.pagesLive && this.circleMenu != null && this.circleMenu.isOpen() && this.circleMenu.hostedBy(this.stage) && this.circleMenu.gripReleaseSelect() && !this.circleMenu.isOpen()) {
                    this.pager.setMenuOpen(false);
                }
            } catch (Throwable th) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void chooseMenuItem(int i) {
        switch (i) {
            case 0:
                this.pager.goToPage(1, true);
                break;
            case 1:
                this.pager.goToPage(0, true);
                break;
            case 2:
                openWalkieRing();
                break;
            case 3:
                openAllAppsRing();
                break;
            case 4:
                ControlRoomActivity.openFloating(this);
                break;
            case 5:
                startActivity(new Intent(this, (Class<?>) ConnectionsActivity.class));
                break;
            case 6:
                SettingsActivity.openFloating(this);
                break;
            case 7:
                WalletActivity.openFloating(this);
                break;
            case 8:
                FileManagerActivity.openFloating(this, (String) null);
                break;
            case 9:
                MessagesActivity.openFloating(this);
                break;
            case 10:
                startActivity(new Intent(this, (Class<?>) ContactsActivity.class));
                break;
            case 11:
                openDialerRing();
                break;
            case 12:
                ChatActivity.openFloating(this);
                break;
            case 13:
                CameraActivity.openFloating(this);
                break;
            case 14:
                openRingSearch();
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> appRingItems() {
        RingPreload.warm(this);
        ArrayList arrayList = new ArrayList();
        for (InstalledApps.Entry entry : InstalledApps.all(this)) {
            final String str = entry.pkg;
            arrayList.add(RingItems.Item.appLazy(entry.label, new RingItems.Item.IconSource() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda37
                @Override // app.control.launcher.RingItems.Item.IconSource
                public final Drawable get() {
                    return MainActivity.this.lambda$appRingItems$9(str);
                }
            }, RingItems.Action.launchApp(str)));
        }
        AppListStore.refreshAsync(this, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda38
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$appRingItems$10();
            }
        });
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Drawable lambda$appRingItems$9(String str) {
        return InstalledApps.iconFor(this, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$appRingItems$10() {
        if (this.circleMenu != null) {
            this.circleMenu.refreshSubRing();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> openAppRingItems() {
        return OpenApps.ringItems(this);
    }

    private RingItems.Item settingsLeaf(String str, int i, Class<?> cls) {
        return RingItems.Item.glyph(str, i, RingItems.Action.openIntent(new Intent(this, cls)));
    }

        // M2 reconstruction: dex294 live path only. The smali patch
    // returns PrivateWalkie271.buildItems(...) and the original
    // 1..50 channel loop after it is dead code in 3.294 (verified
    // by dexdump: return-object at 0x0022, loop unreachable), so
    // the loop is omitted, not restored.
    @SuppressWarnings("unchecked")
    public List<RingItems.Item> walkieRingItems() {
        int lastChannel = Prefs.get(this).getInt("last_channel_number", 1);
        int[][] counts = RelayPresence.channelCounts(this, PresenceStore.live(this),
                lastChannel, !MessageNotifier.isWalkieChannelVisible(lastChannel));
        return (List<RingItems.Item>) (List<?>) PrivateWalkie271.buildItems(this, counts);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> homeRingItems() {
        Set<String> set = Prefs.getSet(this, Prefs.KEY_FAVORITES);
        HashMap map = new HashMap();
        for (InstalledApps.Entry entry : InstalledApps.all(this)) {
            map.put(entry.pkg, entry.label);
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(RingItems.Item.glyph("Home", 0, RingItems.Action.goHome()));
        for (final String str : set) {
            String str2 = (String) map.get(str);
            if (str2 == null) {
                InstalledApps.Entry entryOne = InstalledApps.one(this, str);
                if (entryOne != null) {
                    str2 = entryOne.label;
                }
            }
            arrayList.add(RingItems.Item.appLazy(str2, new RingItems.Item.IconSource() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda29
                @Override // app.control.launcher.RingItems.Item.IconSource
                public final Drawable get() {
                    return MainActivity.this.lambda$homeRingItems$11(str);
                }
            }, RingItems.Action.launchApp(str)));
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Drawable lambda$homeRingItems$11(String str) {
        return InstalledApps.iconFor(this, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> browserRingItems() {
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayBookmarks = Profile.bookmarks(this);
        for (int i = 0; i < jSONArrayBookmarks.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBookmarks.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                String strOptString = jSONObjectOptJSONObject.optString("url", "");
                if (!strOptString.isEmpty()) {
                    String strOptString2 = jSONObjectOptJSONObject.optString("title", "Page");
                    arrayList.add(RingItems.Item.glyph(strOptString2.isEmpty() ? "Page" : strOptString2, 1, RingItems.Action.openUrl(strOptString)));
                }
            }
        }
        return arrayList;
    }

    public static List<ChatPage.Convo> chatConvos() {
        try {
            MainActivity mainActivity = live == null ? null : live.get();
            if (mainActivity != null && mainActivity.chatPage != null) {
                return mainActivity.chatPage.ringConvos();
            }
        } catch (Throwable th) {
        }
        return new ArrayList();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> contactsRingItems() {
        RingPreload.refreshAsync(this, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda42
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$contactsRingItems$12();
            }
        });
        return RingPreload.contactsItems(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$contactsRingItems$12() {
        if (this.circleMenu != null) {
            this.circleMenu.refreshSubRing();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> chatRingItems() {
        ArrayList arrayList = new ArrayList();
        ensureChat();
        ChatPage chatPage = this.chatPage;
        if (chatPage != null) {
            for (ChatPage.Convo convo : chatPage.ringConvos()) {
                arrayList.add(RingItems.Item.glyph(convo.title, "locked".equals(convo.kind) ? 11 : 4, RingItems.Action.openConvo(convo.channelId)));
            }
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> activityRingItems() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(RingItems.Item.glyph("Notifications", 9, RingItems.Action.openIntent(roomIntent("notifications"))));
        arrayList.add(RingItems.Item.glyph("Apps", 3, RingItems.Action.openIntent(roomIntent("apps"))));
        arrayList.add(RingItems.Item.glyph("Network", 7, RingItems.Action.openIntent(roomIntent("network"))));
        arrayList.add(RingItems.Item.glyph("This app", 13, RingItems.Action.openIntent(roomIntent("own"))));
        arrayList.add(RingItems.Item.glyph("Deep view", 5, RingItems.Action.openIntent(new Intent(this, (Class<?>) DeepViewActivity.class))));
        arrayList.add(RingItems.Item.glyph("Governed controls", 6, RingItems.Action.openIntent(new Intent(this, (Class<?>) DeepControlActivity.class))));
        return arrayList;
    }

    private Intent roomIntent(String str) {
        Intent intent = new Intent(this, (Class<?>) ControlRoomActivity.class);
        intent.putExtra(ControlRoomActivity.EXTRA_SECTION, str);
        return intent;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> connectionsRingItems() {
        String[] strArr = {"Wi-Fi", "Bluetooth", "Cellular", "Airplane mode", "NFC", "Location", "VPN & filter"};
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < 7; i++) {
            String str = strArr[i];
            Intent intent = new Intent(this, (Class<?>) ConnectionsActivity.class);
            intent.putExtra(ConnectionsActivity.EXTRA_SECTION, str);
            arrayList.add(RingItems.Item.glyph(str, RingZoom.connectionGlyph287(i), RingItems.Action.openIntent(intent)));
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> walletRingItems() {
        ArrayList arrayList = new ArrayList();
        try {
            for (WalletStore.Card card : WalletStore.list(this)) {
                String str = "";
                String strTrim = card.nickname == null ? "" : card.nickname.trim();
                if (strTrim.isEmpty()) {
                    strTrim = card.network == null ? "Card" : card.network;
                    if (card.last4 != null) {
                        str = card.last4;
                    }
                    if (!str.isEmpty()) {
                        strTrim = strTrim + " ••" + str;
                    }
                }
                arrayList.add(RingItems.Item.glyph(strTrim, 14, RingItems.Action.openIntent(new Intent(this, (Class<?>) WalletActivity.class))));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public List<RingItems.Item> camerasRingItems() {
        List<CamRecord> arrayList;
        ArrayList arrayList2 = new ArrayList();
        try {
            arrayList = CamStore.list(this);
        } catch (Exception e) {
            arrayList = new ArrayList();
        }
        for (CamRecord camRecord : arrayList) {
            arrayList2.add(RingItems.Item.glyph(camRecord.displayName(), 15, RingItems.Action.openCamera(camRecord.id)));
        }
        return arrayList2;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        // 3.377: Home press while already
        // resumed lands here, not onResume --
        // animations resume on return home.
        if (this.backgroundView != null) {
            this.backgroundView.sceneVisible377();
            this.backgroundView.resume377(
                    "return home");
        }
        RingZoom.onHomeIntent283(this, intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        String stringExtra;
        if (intent == null) {
            return;
        }
        if ("android.intent.action.ASSIST".equals(intent.getAction())) {
            this.gripOpenedRing = false;
            hideRingSearch();
            attachRingToStage();
            this.circleMenu.post(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda25
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$handleIntent$13();
                }
            });
        }
        if (intent.hasExtra(EXTRA_URL) && (stringExtra = intent.getStringExtra(EXTRA_URL)) != null && !stringExtra.isEmpty()) {
            ensurePage(0);
            BrowserPage browserPage = this.browserPage;
            if (browserPage != null) {
                browserPage.openUrl(stringExtra);
            }
        }
        if (intent.hasExtra(EXTRA_PAGE)) {
            int intExtra = intent.getIntExtra(EXTRA_PAGE, 1);
            if (intExtra == -2) {
                openWalkieRing();
            } else if (intExtra == -3) {
                ChatActivity.openFloating(this);
            } else if (intExtra == -4) {
                CameraActivity.openFloating(this);
            } else if (intExtra == 0 || intExtra == 1 || intExtra == 2) {
                this.pager.goToPage(intExtra, false);
            }
        }
        if (intent.hasExtra(EXTRA_CHAT_CHANNEL_ID)) {
            Intent intent2 = new Intent(this, (Class<?>) ChatActivity.class);
            intent2.putExtra(EXTRA_CHAT_CHANNEL_ID, intent.getStringExtra(EXTRA_CHAT_CHANNEL_ID));
            intent2.putExtra(EXTRA_CHAT_CHANNEL_KEY, intent.getStringExtra(EXTRA_CHAT_CHANNEL_KEY));
            intent2.putExtra(EXTRA_CHAT_NAME, intent.getStringExtra(EXTRA_CHAT_NAME));
            intent2.putExtra(EXTRA_CHAT_PEER, intent.getStringExtra(EXTRA_CHAT_PEER));
            ChatActivity.openFloating(this, intent2);
        }
        if (intent.getBooleanExtra(EXTRA_PREVIEW_INTRO, false)) {
            this.introPreviewPending = true;
            if (this.activityResumed) {
                consumeSkyIntroPending();
            }
        }
        if (intent.getBooleanExtra(EXTRA_APPS, false)) {
            this.circleMenu.post(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda26
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.openAllAppsRing();
                }
            });
        }
        String callNumber357 = intent.getStringExtra(
                Dialer353.EXTRA_CALL_NUMBER);
        if (callNumber357 != null
                && !callNumber357.isEmpty()) {
            intent.removeExtra(
                    Dialer353.EXTRA_CALL_NUMBER);
            final String cn357 = callNumber357;
            this.circleMenu.post(() ->
                    android.widget.Toast.makeText(
                        MainActivity.this,
                        Dialer353.placeCallDirect(
                                MainActivity.this,
                                cn357), 1).show());
        }
        // 3.353: ACTION_DIAL / tel: VIEW and
        // contact Call route into the existing
        // ring dialer; module OFF = system dialer.
        String dialNumber353 = intent.getStringExtra(
                Dialer353.EXTRA_NUMBER);
        boolean dialIntent353 =
                "android.intent.action.DIAL".equals(
                        intent.getAction())
                || ("android.intent.action.VIEW"
                        .equals(intent.getAction())
                    && intent.getData() != null
                    && "tel".equals(intent.getData()
                            .getScheme()));
        if (dialIntent353 && intent.getData() != null) {
            dialNumber353 = intent.getData()
                    .getSchemeSpecificPart();
        }
        if (intent.getBooleanExtra(EXTRA_DIALER, false)
                || dialIntent353) {
            intent.removeExtra(EXTRA_DIALER);
            final String number353 = dialNumber353;
            this.circleMenu.post(new Runnable() {
                @Override // java.lang.Runnable
                public final void run() {
                    if (!Dialer353.enabled(
                            MainActivity.this)
                            && number353 != null
                            && !number353.isEmpty()) {
                        try {
                            startActivity(new Intent(
                                "android.intent.action"
                                        + ".DIAL",
                                android.net.Uri.parse(
                                        "tel:" + android
                                        .net.Uri.encode(
                                                number353))));
                        } catch (Throwable ignored) {
                        }
                        return;
                    }
                    MainActivity.this.circleMenu
                            .showDialerRing(number353);
                }
            });
        }
        if (intent.getBooleanExtra(EXTRA_SEARCH, false)) {
            this.circleMenu.post(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda28
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.openRingSearch();
                }
            });
        }
        if (intent.hasExtra(EXTRA_TUNE_CHANNEL)) {
            ensureWalkie();
            WalkiePage walkiePage = this.walkiePage;
            if (walkiePage != null) {
                walkiePage.tuneToChannel(intent.getIntExtra(EXTRA_TUNE_CHANNEL, 1));
            }
            openWalkieRing();
        }
        if (intent.hasExtra(EXTRA_WALKIE_SETTINGS)) {
            openWalkieRing();
            WalkiePage walkiePage2 = this.walkiePage;
            if (walkiePage2 != null) {
                walkiePage2.showRingChannelSettings(intent.getIntExtra(EXTRA_WALKIE_SETTINGS, 1));
            }
        }
        if (intent.getBooleanExtra(EXTRA_REQUEST_HOME_ROLE, false)) {
            HomeRole.request(this, REQ_HOME_ROLE);
        }
        if (intent.getBooleanExtra(EXTRA_REQUEST_CONTACTS, false)) {
            requestContactsPermission();
        }
        if (intent.hasExtra(EXTRA_CAMERA_ID)) {
            CameraActivity.openFloating(this, intent.getStringExtra(EXTRA_CAMERA_ID));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleIntent$13() {
        float width = this.circleMenu.getWidth() > 0 ? this.circleMenu.getWidth() : getResources().getDisplayMetrics().widthPixels;
        float height = this.circleMenu.getHeight() > 0 ? this.circleMenu.getHeight() : getResources().getDisplayMetrics().heightPixels;
        this.pager.setMenuOpen(true);
        this.circleMenu.showAt(width / 2.0f, height * 0.62f);
        // 3.390: digital-assistant button road
        // takes a fresh pressure baseline.
        RingZoom.forcePressureZero(this.circleMenu);
    }

    /* JADX WARN: Unreachable blocks removed: 11, instructions: 16 */
    public void openMessagesSearch(String str, String str2, String str3) {
        MessageRingActivity.openThread(this, str, str2, str3);
    }

    public void openAllAppsRing() {
        this.gripOpenedRing = false;
        attachRingToStage();
        this.pager.setMenuOpen(true);
        this.circleMenu.showAllAppsRing();
    }

    public void openSearchRing(List<RingItems.Item> list, String str) {
        RingZoom.searchBackdrop(this, true);
        this.gripOpenedRing = false;
        attachRingToStage();
        this.pager.setMenuOpen(true);
        this.circleMenu.showSearchRing(list, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void syncRingSearchField(boolean z) {
        RingZoom.onSyncSearch300(this, z); // 3.323 parity hook
        if (z && this.circleMenu.hostedBy(this.stage)) {
            if (this.browserPage != null) {
                this.browserPage.setSearchChromeVisible(false);
            }
            ensureRingSearchField();
            this.ringSearchField.setVisibility(0);
            this.ringSearchField.bringToFront();
            if (this.stage != null) {
                this.stage.requestApplyInsets();
                return;
            }
            return;
        }
        if (this.ringSearchField != null) {
            this.ringSearchField.setVisibility(8);
        }
        if (this.browserPage != null) {
            this.browserPage.setSearchChromeVisible(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void resetRingSearchToMain() {
        this.ringSearchOpen = false;
        unregisterRingSearchBack();
        if (this.browserPage != null) {
            this.browserPage.setRingSearchMode(false);
            this.browserPage.setRingSearchQuery("");
        }
        if (this.ringSearchField != null && this.ringSearchField.getText().length() > 0) {
            this.ringSearchField.setText("");
        }
        if (this.circleMenu != null) {
            this.circleMenu.exitSearchRingToMain();
        }
        this.pager.setMenuOpen(true);
        if (this.ringSearchField != null) {
            this.ringSearchField.setVisibility(0);
            this.ringSearchField.bringToFront();
            this.ringSearchField.clearFocus();
            try {
                InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
                if (inputMethodManager != null) {
                    inputMethodManager.hideSoftInputFromWindow(this.ringSearchField.getWindowToken(), 0);
                }
            } catch (Exception e) {
            }
        }
        if (this.stage != null) {
            this.stage.requestApplyInsets();
        }
    }

    private void ensureRingSearchField() {
        if (this.ringSearchField != null) {
            return;
        }
        this.ringSearchField = new EditText(this);
        this.ringSearchField.setHint("Search apps, contacts, messages, files, web");
        this.ringSearchField.setSingleLine(true);
        this.ringSearchField.setTextSize(17.0f);
        this.ringSearchField.setTextColor(Ui.TEXT);
        this.ringSearchField.setHintTextColor(Ui.DIM);
        this.ringSearchField.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 24.0f, Ui.LINE));
        // 3.324: no system focus-highlight
        // rectangle around ring/search.
        if (Build.VERSION.SDK_INT >= 26) {
            this.ringSearchField.setDefaultFocusHighlightEnabled(false);
        }
        int iDp = Ui.dp(this, 18.0f);
        this.ringSearchField.setPadding(iDp, Ui.dp(this, 12.0f), iDp, Ui.dp(this, 12.0f));
        this.ringSearchField.setImeOptions(3);
        final float[] fArr = new float[1];
        final boolean[] zArr = new boolean[1];
        this.ringSearchField.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda31
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z) {
                MainActivity.this.lambda$ensureRingSearchField$14(view, z);
            }
        });
        this.ringSearchField.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MainActivity.this.lambda$ensureRingSearchField$15(fArr, zArr, view, motionEvent);
            }
        });
        this.ringSearchField.addTextChangedListener(new AnonymousClass7());
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -2);
        int iDp2 = Ui.dp(this, 16.0f);
        layoutParams.setMargins(iDp2, 0, iDp2, Ui.dp(this, 12.0f));
        layoutParams.gravity = 80;
        this.ringSearchField.setVisibility(8);
        this.stage.addView(this.ringSearchField, layoutParams);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensureRingSearchField$14(View view, boolean z) {
        if (z) {
            noteRingSearchActivity();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$ensureRingSearchField$15(float[] fArr, boolean[] zArr, View view, MotionEvent motionEvent) {
        noteRingSearchActivity();
        if (motionEvent.getActionMasked() == 0) {
            fArr[0] = motionEvent.getY();
            zArr[0] = false;
        } else if (motionEvent.getActionMasked() == 2 && !zArr[0] && this.ringSearchOpen && fArr[0] - motionEvent.getY() > Ui.dp(this, 56.0f)) {
            zArr[0] = true;
            resetRingSearchToMain();
            return true;
        }
        return zArr[0];
    }

    /* JADX INFO: renamed from: app.control.launcher.MainActivity$7, reason: invalid class name */
    class AnonymousClass7 implements TextWatcher {
        AnonymousClass7() {
        }

        @Override // android.text.TextWatcher
        public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
        }

        @Override // android.text.TextWatcher
        public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            MainActivity.this.noteRingSearchActivity();
            String string = charSequence == null ? "" : charSequence.toString();
            if (MainActivity.m713$$Nest$fgetbrowserPage(MainActivity.this) != null) {
                MainActivity.m713$$Nest$fgetbrowserPage(MainActivity.this).setRingSearchQuery(string);
            }
            if (!string.trim().isEmpty() && !MainActivity.this.ringSearchOpen) {
                MainActivity.this.ringSearchField.post(new Runnable() { // from class: app.control.launcher.MainActivity$7$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass7.this.lambda$onTextChanged$0();
                    }
                });
                return;
            }
            if (string.trim().isEmpty() && MainActivity.this.ringSearchOpen) {
                MainActivity.this.ringSearchOpen = false;
                MainActivity.this.unregisterRingSearchBack();
                if (MainActivity.m713$$Nest$fgetbrowserPage(MainActivity.this) != null) {
                    MainActivity.m713$$Nest$fgetbrowserPage(MainActivity.this).setRingSearchMode(false);
                }
                if (MainActivity.this.circleMenu != null) {
                    MainActivity.this.circleMenu.exitSearchRingToMain();
                }
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onTextChanged$0() {
            MainActivity.this.openRingSearch(null);
        }

        @Override // android.text.TextWatcher
        public void afterTextChanged(Editable editable) {
        }
    }

    public void openRingSearch() {
        openRingSearch(null);
    }

    public void openRingSearch(String str) {
        List<RingItems.Item> listEmptyList;
        RingZoom.onSearchOpen300(this); // 3.323 parity hook
        RingZoom.searchBackdrop(this, true);
        ensurePage(0);
        this.gripOpenedRing = false;
        this.ringSearchOpen = true;
        registerRingSearchBack();
        attachRingToStage();
        this.pager.setMenuOpen(true);
        if (this.browserPage != null) {
            this.browserPage.setRingSearchMode(true);
        }
        if (!this.circleMenu.isSearchRingOpen()) {
            CircleMenuView circleMenuView = this.circleMenu;
            BrowserPage browserPage = this.browserPage;
            String strSearchRingTitle;
            if (browserPage != null) {
                listEmptyList = browserPage.searchRingSnapshot();
                BrowserPage browserPage2 = this.browserPage;
                strSearchRingTitle = browserPage2 != null ? browserPage2.searchRingTitle() : "Search";
            } else {
                listEmptyList = Collections.emptyList();
                strSearchRingTitle = "Search";
            }
            circleMenuView.showSearchRing(listEmptyList, strSearchRingTitle);
        }
        ensureRingSearchField();
        if (str != null && !str.equals(this.ringSearchField.getText().toString())) {
            this.ringSearchField.setText(str);
        }
        this.ringSearchField.setVisibility(0);
        if (this.circleMenu.hostedBy(this.stage)) {
            this.circleMenu.bringToFront();
        }
        this.ringSearchField.bringToFront();
        this.stage.requestApplyInsets();
        this.ringSearchField.requestFocus();
        this.ringSearchField.setSelection(this.ringSearchField.getText().length());
        this.ringSearchField.post(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda45
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$openRingSearch$16();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openRingSearch$16() {
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.showSoftInput(this.ringSearchField, 1);
            }
        } catch (Exception e) {
        }
    }

    public void closeSearchOverlay() {
        RingZoom.searchBackdrop(this, false);
        this.gripOpenedRing = false;
        if (this.circleMenu != null) {
            this.circleMenu.close();
        }
        this.pager.setMenuOpen(false);
        hideRingSearch();
        this.pager.goToPage(1, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onRingSearchBack() {
        if (this.ringSearchImeVisible && this.ringSearchField != null) {
            try {
                InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
                if (inputMethodManager != null) {
                    inputMethodManager.hideSoftInputFromWindow(this.ringSearchField.getWindowToken(), 0);
                    return;
                }
                return;
            } catch (Exception e) {
                return;
            }
        }
        closeSearchOverlay();
    }

    private void registerRingSearchBack() {
        if (Build.VERSION.SDK_INT < 33 || this.ringSearchBackCallback != null) {
            return;
        }
        this.ringSearchBackCallback = new OnBackInvokedCallback() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda44
            @Override // android.window.OnBackInvokedCallback
            public final void onBackInvoked() {
                MainActivity.this.onRingSearchBack();
            }
        };
        try {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(1000000, this.ringSearchBackCallback);
        } catch (Throwable th) {
            this.ringSearchBackCallback = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void unregisterRingSearchBack() {
        if (Build.VERSION.SDK_INT < 33 || this.ringSearchBackCallback == null) {
            return;
        }
        try {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(this.ringSearchBackCallback);
        } catch (Throwable th) {
        }
        this.ringSearchBackCallback = null;
    }

    public void hideRingSearch() {
        this.ringSearchIdleHandler.removeCallbacks(this.ringSearchIdleHide);
        RingZoom.searchBackdrop(this, false);
        this.ringSearchOpen = false;
        unregisterRingSearchBack();
        if (this.browserPage != null) {
            this.browserPage.setRingSearchMode(false);
            this.browserPage.setRingSearchQuery("");
        }
        if (this.ringSearchField != null && this.ringSearchField.getText().length() > 0) {
            this.ringSearchField.setText("");
        }
        this.ringSearchFieldGesture = false;
        if (this.ringSearchField == null) {
            return;
        }
        this.ringSearchField.setVisibility(8);
        if (this.stage != null) {
            this.stage.requestApplyInsets();
        }
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(this.ringSearchField.getWindowToken(), 0);
            }
        } catch (Exception e) {
        }
    }

    public boolean updateSearchRing(List<RingItems.Item> list, String str) {
        if (this.circleMenu == null || !this.circleMenu.isSearchRingOpen() || !this.circleMenu.hostedBy(this.stage)) {
            return false;
        }
        this.circleMenu.updateSearchRing(list, str);
        return true;
    }

    public void openMessagesHome() {
        MessagesActivity.openFloating(this);
    }

    public void refreshSceneVisibility() {
        if (this.backgroundView == null) {
            return;
        }
        BackgroundView backgroundView = this.backgroundView;
        boolean z = true;
        if (this.currentPage != 1 && this.currentPage != 2 && (this.currentPage != 0 || this.browserPage == null || !this.browserPage.isSceneVisible())) {
            z = false;
        }
        backgroundView.setSceneVisible(z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void returnHomeFromLogPopup() {
        ComponentName componentName;
        boolean zEquals;
        try {
            if (this.pager != null) {
                this.pager.goToPage(1, false);
            }
            try {
                ActivityManager activityManager = (ActivityManager) getSystemService("activity");
                if (activityManager != null) {
                    for (ActivityManager.AppTask appTask : activityManager.getAppTasks()) {
                        ActivityManager.RecentTaskInfo taskInfo = appTask.getTaskInfo();
                        if (taskInfo.baseActivity != null) {
                            componentName = taskInfo.baseActivity;
                        } else {
                            componentName = taskInfo.topActivity;
                        }
                        if (componentName != null) {
                            String className = componentName.getClassName();
                            if (className.endsWith(".MessagesActivity") || className.endsWith(".FinderMessagesActivity")) {
                                try {
                                    zEquals = Boolean.TRUE.equals(activityManager.getClass().getMethod("moveTaskToBack", Integer.TYPE, Integer.TYPE).invoke(activityManager, Integer.valueOf(taskInfo.id), 0));
                                } catch (Exception e) {
                                    zEquals = false;
                                }
                                if (!zEquals) {
                                    appTask.finishAndRemoveTask();
                                }
                            }
                        }
                    }
                }
            } catch (Exception e2) {
            }
            Intent intent = new Intent(this, (Class<?>) MainActivity.class);
            intent.putExtra(EXTRA_PAGE, 1);
            intent.addFlags(872546304);
            startActivity(intent);
            OwnLog.log(this, "Log popup", "Reply done — returned Home, Messages window sent to back.");
        } catch (Exception e3) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean onSceneTap(float f, float f2) {
        if (this.backgroundView == null || this.pager == null || !Backgrounds.TYPE_SKY.equals(Backgrounds.effectiveType(this))) {
            return false;
        }
        if (!(this.currentPage == 1 || this.currentPage == 2 || (this.currentPage == 0 && this.browserPage != null && this.browserPage.isSceneVisible()))) {
            return false;
        }
        float left = f + this.pager.getLeft();
        float top = f2 + this.pager.getTop();
        final MessageLogs.Entry entryTapAt = MessageLogs.tapAt(left, top);
        if (entryTapAt != null) {
            if (this.sceneTimeOverlay != null) {
                this.sceneTimeOverlay.dismiss();
            }
            LogPopup.show(this, entryTapAt, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda35
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$onSceneTap$17(entryTapAt);
                }
            }, new MainActivity$$ExternalSyntheticLambda19(this));
            return true;
        }
        this.backgroundView.refreshStats();
        if (SkyCycle.bodyHit(this.backgroundView.getWidth(), this.backgroundView.getHeight(), left, top, System.currentTimeMillis(), Ui.dp(this, 30.0f), Ui.dp(this, 38.0f))) {
            if (this.sceneTimeOverlay != null) {
                this.sceneTimeOverlay.showTime();
            }
            showSceneToast(SceneStats.EL_BODY);
            return true;
        }
        String strElementAt = SkyCycle.elementAt(this.backgroundView.getWidth(), this.backgroundView.getHeight(), left, top, System.currentTimeMillis());
        if (SceneStats.EL_OPEN_SIGN.equals(strElementAt) && OpenWifi.strongest() != null) {
            showOpenWifiPrompt();
            return true;
        }
        if (SceneStats.EL_TOWER.equals(strElementAt)) {
            OpenWifi.openAndroidPanel(this, new OpenWifi.Outcome() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda36
                @Override // app.control.launcher.OpenWifi.Outcome
                public final void onResult(String str) {
                    MainActivity.this.lambda$onSceneTap$18(str);
                }
            });
            return true;
        }
        if (strElementAt != null) {
            if (SceneStats.EL_OPEN_SIGN.equals(strElementAt)) {
                strElementAt = SceneStats.EL_SIGNAL;
            }
            showSceneToast(strElementAt);
            return true;
        }
        SceneToast.showRefreshed(this);
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSceneTap$17(MessageLogs.Entry entry) {
        openMessagesSearch(entry.sender, entry.address, entry.appName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onSceneTap$18(String str) {
        SceneToast.show(this, SceneStats.SIGNAL, "Wi-Fi", str);
    }

    private void showSceneToast(String str) {
        String[] strArrDescribeElement = SceneStats.describeElement(this, str, SkyWeather.current(this), SignalGrass.currentScale());
        SceneToast.show(this, strArrDescribeElement[0], strArrDescribeElement[1], strArrDescribeElement[2]);
        if (this.backgroundView != null) {
            this.backgroundView.noteInteraction();
        }
    }

    private void showOpenWifiPrompt() {
        OpenWifi.refresh(this);
        final OpenWifi.Found foundStrongest = OpenWifi.strongest();
        if (foundStrongest == null) {
            showSceneToast(SceneStats.EL_SIGNAL);
            return;
        }
        Ui.dialogBuilder(this).setTitle("Open Wi-Fi nearby").setMessage("Strongest open network: " + foundStrongest.ssid + " (" + foundStrongest.levelDbm + " dBm).\n\nBest road: Android's Wi-Fi panel — pick " + foundStrongest.ssid + " there and it becomes a real system network, so portal sign-in (xfinitywifi etc.) works natively. Or connect inside Control (temporary network; portal best-effort, diagnostics in Connections > Wi-Fi).\n\nScan state: " + OpenWifi.state()).setPositiveButton("Android Wi-Fi panel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda33
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$showOpenWifiPrompt$20(foundStrongest, dialogInterface, i);
            }
        }).setNeutralButton("Connect in Control", new DialogInterface.OnClickListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda34
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MainActivity.this.lambda$showOpenWifiPrompt$22(foundStrongest, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        if (this.backgroundView != null) {
            this.backgroundView.noteInteraction();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOpenWifiPrompt$20(final OpenWifi.Found found, DialogInterface dialogInterface, int i) {
        OpenWifi.openAndroidPanel(this, new OpenWifi.Outcome() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda41
            @Override // app.control.launcher.OpenWifi.Outcome
            public final void onResult(String str) {
                MainActivity.this.lambda$showOpenWifiPrompt$19(found, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOpenWifiPrompt$19(OpenWifi.Found found, String str) {
        SceneToast.show(this, SceneStats.SIGNAL, found.ssid, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOpenWifiPrompt$22(final OpenWifi.Found found, DialogInterface dialogInterface, int i) {
        OpenWifi.connect(this, found, new OpenWifi.Outcome() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda22
            @Override // app.control.launcher.OpenWifi.Outcome
            public final void onResult(String str) {
                MainActivity.this.lambda$showOpenWifiPrompt$21(found, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOpenWifiPrompt$21(OpenWifi.Found found, String str) {
        SceneToast.show(this, SceneStats.SIGNAL, found.ssid, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: selectPage, reason: merged with bridge method [inline-methods] */
    public void lambda$onCreate$2(int i) {
        if (i == 2 && this.pagesLive) {
            this.pager.goToPage(1, true);
            MessagesActivity.openFloating(this);
            return;
        }
        if (i != this.currentPage && this.sceneTimeOverlay != null) {
            this.sceneTimeOverlay.dismiss();
        }
        // 3.393 identity widget in HomePage flow.
        try {
            if (i == 1 && this.homePage != null) {
                this.homePage.refreshIdentity393();
            }
        } catch (Throwable ignored) {
        }
        if (i == this.currentPage && this.pagesLive) {
            return;
        }
        ensurePage(i);
        PagerLayout.PagerPage pagerPagePageAt = pageAt(this.currentPage);
        PagerLayout.PagerPage pagerPagePageAt2 = pageAt(i);
        this.currentPage = i;
        ensurePage(i);
        refreshSceneVisibility();
        if (this.pagesLive) {
            if (pagerPagePageAt != null && pagerPagePageAt != pagerPagePageAt2) {
                pagerPagePageAt.onPageHidden();
            }
            if (pagerPagePageAt2 != null) {
                pagerPagePageAt2.onPageShown();
            }
        }
        refreshSaverOverlay();
    }

    private PagerLayout.PagerPage pageAt(int i) {
        switch (i) {
            case 0:
                return this.browserPage;
            case 1:
                return this.homePage;
            case 2:
                return this.messagesPage;
            default:
                return null;
        }
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        if (motionEvent != null) {
            int actionMasked = motionEvent.getActionMasked();
            if (actionMasked == 0) {
                GripDisplayService.noteUserInteraction();
                if (this.backgroundView != null) {
                    this.backgroundView.noteInteraction();
                }
                this.sceneTouchDownX = motionEvent.getX();
                this.sceneTouchDownY = motionEvent.getY();
                if (this.currentPage == 1 && !CircleMenuView.isAnyMenuOpen()) {
                    this.logTapCandidate = MessageLogs.pressAt(motionEvent.getX(), motionEvent.getY());
                    if (this.logTapCandidate != null) {
                        if (this.backgroundView != null) {
                            this.backgroundView.invalidate();
                        }
                        return true;
                    }
                }
            } else {
                // 3.370 lake tap: splash on tap
                // release only (not swipe/drag),
                // never consumes: favorites and
                // swipe keep their roads.
                if (actionMasked == 1
                        && this.currentPage == 1
                        && !CircleMenuView
                                .isAnyMenuOpen()) {
                    try {
                        int wh = getWindow()
                                .getDecorView()
                                .getHeight();
                        int ww = getWindow()
                                .getDecorView()
                                .getWidth();
                        float dx = motionEvent.getX()
                                - this.sceneTouchDownX;
                        float dy = motionEvent.getY()
                                - this.sceneTouchDownY;
                        long dur = motionEvent
                                .getEventTime()
                                - motionEvent
                                        .getDownTime();
                        if (wh > 0 && ww > 0
                                && dur < 500L
                                && Math.hypot(dx, dy)
                                        < Ui.dp(this,
                                                24.0f)
                                && motionEvent.getY()
                                        >= wh
                                        * HomeScene280
                                                .lakeTopAtFrac(
                                                motionEvent
                                                        .getX()
                                                        / ww)) {
                            HomeScene280
                                    .noteLakeTap366(
                                            this,
                                            motionEvent
                                                    .getX()
                                                    / ww,
                                            motionEvent
                                                    .getY()
                                                    / wh);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                if (this.logTapCandidate != null) {
                    if (actionMasked == 1) {
                        final MessageLogs.Entry entry = this.logTapCandidate;
                        this.logTapCandidate = null;
                        MessageLogs.endPress(entry, true);
                        if (this.backgroundView != null) {
                            this.backgroundView.invalidate();
                        }
                        LogPopup.show(this, entry, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda18
                            @Override // java.lang.Runnable
                            public final void run() {
                                MainActivity.this.lambda$dispatchTouchEvent$23(entry);
                            }
                        }, new MainActivity$$ExternalSyntheticLambda19(this));
                    } else if (actionMasked == 2) {
                        if (!MessageLogs.stillOn(this.logTapCandidate, motionEvent.getX(), motionEvent.getY())) {
                            MessageLogs.endPress(this.logTapCandidate, false);
                            this.logTapCandidate = null;
                            if (this.backgroundView != null) {
                                this.backgroundView.invalidate();
                            }
                        }
                    } else if (actionMasked == 3) {
                        MessageLogs.endPress(this.logTapCandidate, false);
                        this.logTapCandidate = null;
                    }
                    return true;
                }
                if (actionMasked == 2 && this.sceneTimeOverlay != null && this.sceneTimeOverlay.isShowing()) {
                    float fAbs = Math.abs(motionEvent.getX() - this.sceneTouchDownX);
                    float fAbs2 = Math.abs(motionEvent.getY() - this.sceneTouchDownY);
                    if (fAbs > Ui.dp(this, 24.0f) && fAbs > fAbs2 * 1.4f) {
                        this.sceneTimeOverlay.dismiss();
                    }
                }
            }
        }
        return super.dispatchTouchEvent(motionEvent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dispatchTouchEvent$23(MessageLogs.Entry entry) {
        openMessagesSearch(entry.sender, entry.address, entry.appName);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void requestSkyIntro(String str) {
        this.introPending = true;
        if (!this.activityResumed) {
            SkyIntroView.recordOutcome(this, "queued (" + str + ", launcher not in front)");
        } else {
            consumeSkyIntroPending();
        }
    }

    private void consumeSkyIntroPending() {
        boolean z = this.introPreviewPending;
        if (this.introPending || z) {
            this.introPending = false;
            this.introPreviewPending = false;
            lambda$playSkyIntro$24(z ? "preview" : "unlock", z);
        }
    }

    private void maybePlaySkyIntro(boolean z) {
        if (!z) {
            requestSkyIntro("unlock");
            return;
        }
        try {
            int i = Settings.Global.getInt(getContentResolver(), "boot_count", -1);
            int i2 = Prefs.get(this).getInt(Prefs.KEY_INTRO_LAST_BOOT, -1);
            if (i >= 0 && i != i2) {
                lambda$playSkyIntro$24("boot", false);
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: playSkyIntro, reason: merged with bridge method [inline-methods] */
    public void lambda$playSkyIntro$24(final String str, final boolean z) {
        try {
            if (this.skyIntro == null) {
                SkyIntroView.recordOutcome(this, "skipped: no intro view");
                return;
            }
            if (this.skyIntro.isPlaying()) {
                return;
            }
            String strMode = SkyIntroView.mode(this);
            int i = Settings.Global.getInt(getContentResolver(), "boot_count", -1);
            boolean z2 = i >= 0 && i != Prefs.get(this).getInt(Prefs.KEY_INTRO_LAST_BOOT, -1);
            if (!z) {
                if ("boot".equals(strMode) && !z2 && !"boot".equals(str)) {
                    SkyIntroView.recordOutcome(this, "skipped: Boot only mode");
                    SkyIntroView.markCycleDone(this);
                    return;
                }
                String strEligibleReason = SkyIntroView.eligibleReason(this);
                if (strEligibleReason != null) {
                    SkyIntroView.recordOutcome(this, "skipped: " + strEligibleReason);
                    SkyIntroView.markCycleDone(this);
                    return;
                } else {
                    if ((this.skyIntro.getWidth() == 0 || this.skyIntro.getHeight() == 0) && this.introLayoutRetries < 10) {
                        this.introLayoutRetries++;
                        SkyIntroView.recordOutcome(this, "queued: waiting for layout");
                        this.skyIntro.postDelayed(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda20
                            @Override // java.lang.Runnable
                            public final void run() {
                                MainActivity.this.lambda$playSkyIntro$24(str, z);
                            }
                        }, 200L);
                        return;
                    }
                    this.introLayoutRetries = 0;
                }
            }
            if (i >= 0) {
                Prefs.get(this).edit().putInt(Prefs.KEY_INTRO_LAST_BOOT, i).apply();
            }
            if (this.currentPage != 1 && this.pager != null) {
                this.pager.goToPage(1, false);
            }
            if (this.backgroundView != null) {
                this.backgroundView.setCovered(true);
            }
            SkyIntroView.recordOutcome(this, "played (" + str + ")");
            if (!z) {
                SkyIntroView.markCycleDone(this);
            }
            this.skyIntro.bringToFront();
            this.skyIntro.play(new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    MainActivity.this.lambda$playSkyIntro$25();
                }
            });
        } catch (Throwable th) {
            SkyIntroView.recordOutcome(this, "failed: " + String.valueOf(th));
            if (!z) {
                SkyIntroView.markCycleDone(this);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$playSkyIntro$25() {
        if (this.backgroundView != null) {
            this.backgroundView.setCovered(false);
            this.backgroundView.refresh();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        StartupGuard.breadcrumb(this, "main-onResume-3.170");
        super.onResume();
        HomeWindowGuard.onResume(this);
        SettingsRing.consumePendingOpenRing286(this);
        FingerprintDisplay277.startWatcher(this);
        AppMask.consumeOpenRing(this);
        // 3.370: pending app-return splash
        // replays once home scene is front
        // and no ring covers the lake.
        getWindow().getDecorView().postDelayed(
                () -> {
                    try {
                        if (MainActivity.this
                                        .currentPage
                                        == 1
                                && !CircleMenuView
                                .isAnyMenuOpen()) {
                            HomeScene280
                                .noteRingClosedSplash362(
                                        this);
                        }
                    } catch (Throwable ignored) {
                    }
                }, 450L);
        TouchGuard.reconcile(this);
        // 3.393 identity widget: live status /
        // signal / counts on every return home.
        try {
            if (this.homePage != null) {
                this.homePage.refreshIdentity393();
            }
        } catch (Throwable ignored) {
        }
        CrashGuard.maybeShowLastCrash(this);
        StartupGuard.bridgeOnResume(this);
        if (Prefs.get(this).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
            startActivity(new Intent(this, (Class<?>) LockActivity.class));
        }
        this.pagesLive = true;
        launcherForeground = true;
        this.activityResumed = true;
        if (this.gripRingController != null) {
            GripSensorRing.Controller controller = this.gripRingController;
        }
        ensurePage(this.currentPage);
        PagerLayout.PagerPage pagerPagePageAt = pageAt(this.currentPage);
        if (pagerPagePageAt != null) {
            pagerPagePageAt.onPageShown();
        }
        HomePage homePage = this.homePage;
        if (homePage != null) {
            homePage.refresh();
        }
        RescueGuards.noteHomeDrawn(this);
        if (this.backgroundView != null) {
            this.backgroundView.refresh();
            // 3.377 resume on return/unlock
            this.backgroundView.resume377(
                    "resume");
        }
        StartupGuard.meshReconcile(this);
        StartupGuard.helperKick(this);
        try {
            long j = Prefs.get(this).getLong(Prefs.KEY_INTRO_PENDING_AT, 0L);
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
            boolean z = keyguardManager == null || !keyguardManager.isKeyguardLocked();
            if (z && j > 0 && System.currentTimeMillis() - j > 600000) {
                SkyIntroView.recordOutcome(this, "skipped: unlock was over 10 minutes ago");
                SkyIntroView.markCycleDone(this);
            } else if (z && (j > 0 || SkyIntroView.lockCyclePending(this))) {
                this.introPending = true;
            }
        } catch (Throwable th) {
        }
        if (this.introPending || this.introPreviewPending) {
            this.introArmedByScreenOff = false;
            consumeSkyIntroPending();
        } else {
            if (this.introArmedByScreenOff) {
                KeyguardManager keyguardManager2 = (KeyguardManager) getSystemService(KeyguardManager.class);
                if (keyguardManager2 == null || !keyguardManager2.isKeyguardLocked()) {
                    this.introArmedByScreenOff = false;
                    requestSkyIntro("unlock");
                    return;
                }
                return;
            }
            maybePlaySkyIntro(true);
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.activityResumed = false;
        if (this.skyIntro != null && this.skyIntro.isPlaying()) {
            long jElapsedMs = this.skyIntro.elapsedMs();
            this.skyIntro.finish();
            if (jElapsedMs >= 0 && jElapsedMs < CamProxy.ANNOUNCE_INTERVAL_MS && this.introPauseRetries < 3) {
                this.introPauseRetries++;
                this.introPending = true;
                SkyIntroView.recordOutcome(this, "requeued: paused right after start");
            } else {
                this.introPauseRetries = 0;
            }
        }
        launcherForeground = false;
        this.gripOpenedRing = false;
        if (this.sceneTimeOverlay != null) {
            this.sceneTimeOverlay.dismiss();
        }
        if (this.gripRingController != null) {
            this.gripRingController.stop();
        }
        PagerLayout.PagerPage pagerPagePageAt = pageAt(this.currentPage);
        if (pagerPagePageAt != null) {
            pagerPagePageAt.onPageHidden();
        }
        this.pagesLive = false;
        if (this.circleMenu != null && this.circleMenu.isOpen() && this.circleMenu.hostedBy(this.stage)) {
            this.circleMenu.close();
            this.pager.setMenuOpen(false);
        }
        unregisterSaverReceiver();
        this.saverHandler.removeCallbacks(this.saverTick);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.gripRingController != null) {
            this.gripRingController.stop();
        }
        HomePage homePage = this.homePage;
        if (homePage != null) {
            homePage.onPageDestroy();
        }
        BrowserPage browserPage = this.browserPage;
        if (browserPage != null) {
            browserPage.onPageDestroy();
        }
        MessagesPage messagesPage = this.messagesPage;
        if (messagesPage != null) {
            messagesPage.onPageDestroy();
        }
        WalkiePage walkiePage = this.walkiePage;
        if (walkiePage != null) {
            walkiePage.onPageDestroy();
        }
        ChatPage chatPage = this.chatPage;
        if (chatPage != null) {
            chatPage.onPageDestroy();
        }
        super.onDestroy();
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (WidgetSupport.handleResult(this, i, i2, intent, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda30
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$onActivityResult$26();
            }
        })) {
            return;
        }
        if (i == 7100) {
            HomePage homePage = this.homePage;
            if (homePage != null) {
                homePage.refresh();
                return;
            }
            return;
        }
        if (i == 7200 && i2 == -1 && intent != null) {
            ensureWalkie();
            WalkiePage walkiePage = this.walkiePage;
            if (walkiePage != null) {
                walkiePage.handleHeardText(intent.getStringExtra(AudioKeyListenActivity.RESULT_TEXT));
            }
            openWalkieRing();
            return;
        }
        if (i == 7300 && i2 == -1 && intent != null) {
            Intent intent2 = new Intent(this, (Class<?>) ChatActivity.class);
            intent2.putExtra(ChatActivity.EXTRA_HEARD_TEXT, intent.getStringExtra(AudioKeyListenActivity.RESULT_TEXT));
            ChatActivity.openFloating(this, intent2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$26() {
        if (this.homePage != null) {
            this.homePage.refresh();
        }
    }

    public void requestContactsPermission() {
        try {
            if (SystemContacts.hasPermission(this)) {
                SystemContacts.setDeclined(this, false);
                RingPreload.forceRefresh(this, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda43
                    @Override // java.lang.Runnable
                    public final void run() {
                        MainActivity.this.lambda$requestContactsPermission$27();
                    }
                });
            } else {
                requestPermissions(new String[]{"android.permission.READ_CONTACTS"}, REQ_CONTACTS);
            }
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$requestContactsPermission$27() {
        if (this.circleMenu != null) {
            this.circleMenu.refreshSubRing();
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i != 1007) {
            return;
        }
        boolean z = false;
        if (iArr != null && iArr.length > 0 && iArr[0] == 0) {
            z = true;
        }
        SystemContacts.setDeclined(this, true ^ z);
        RingPreload.forceRefresh(this, new Runnable() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda40
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.lambda$onRequestPermissionsResult$28();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onRequestPermissionsResult$28() {
        if (this.circleMenu != null) {
            this.circleMenu.refreshSubRing();
        }
    }

    private LinearLayout buildSaverOverlay() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(-16777216);
        linearLayout.setClickable(true);
        linearLayout.setFocusable(true);
        linearLayout.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 4.0f));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackgroundColor(Ui.SURFACE);
        linearLayout2.setPadding(Ui.dp(this, 20.0f), Ui.dp(this, 12.0f), Ui.dp(this, 20.0f), Ui.dp(this, 16.0f));
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        linearLayout3.setGravity(16);
        this.saverClock = Ui.text(this, "", 30.0f, Ui.TEXT);
        linearLayout3.addView(this.saverClock, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.saverBattery = Ui.text(this, "", 20.0f, Ui.ACCENT);
        linearLayout3.addView(this.saverBattery);
        linearLayout2.addView(linearLayout3);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        linearLayout4.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        Button buttonSmallButton = Ui.smallButton(this, "Phone");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildSaverOverlay$29(view);
            }
        });
        linearLayout4.addView(buttonSmallButton, saverBtnLp());
        Button buttonSmallButton2 = Ui.smallButton(this, "Chat");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildSaverOverlay$30(view);
            }
        });
        linearLayout4.addView(buttonSmallButton2, saverBtnLp());
        Button buttonSmallButton3 = Ui.smallButton(this, "Walkie");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildSaverOverlay$31(view);
            }
        });
        linearLayout4.addView(buttonSmallButton3, saverBtnLp());
        Button button = Ui.button(this, "Exit saver", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MainActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MainActivity.this.lambda$buildSaverOverlay$32(view);
            }
        });
        linearLayout4.addView(button, saverBtnLp());
        linearLayout2.addView(linearLayout4);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayout.setVisibility(8);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSaverOverlay$29(View view) {
        try {
            openDialerRing();
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSaverOverlay$30(View view) {
        ChatActivity.openFloating(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSaverOverlay$31(View view) {
        openWalkieRing();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSaverOverlay$32(View view) {
        PowerSaver.setActive(this, false);
        refreshSaverOverlay();
    }

    private LinearLayout.LayoutParams saverBtnLp() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 3.0f), 0, Ui.dp(this, 3.0f), 0);
        return layoutParams;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateSaverStrip() {
        try {
            if (this.saverClock != null) {
                this.saverClock.setText(new SimpleDateFormat("h:mm a", Locale.US).format(new Date()));
            }
            if (this.saverBattery != null) {
                int iBatteryPercent = PowerSaver.batteryPercent(this);
                this.saverBattery.setText(iBatteryPercent >= 0 ? iBatteryPercent + "%" : "");
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:10:0x0015  */
    public void refreshSaverOverlay() {
        boolean z;
        try {
            PowerSaver.applyWindow(this);
            if (this.saverOverlay == null) {
                return;
            }
            int i = 0;
            if (PowerSaver.isActive(this)) {
                z = true;
                if (this.currentPage != 1) {
                    z = false;
                }
            } else {
                z = false;
            }
            LinearLayout linearLayout = this.saverOverlay;
            if (!z) {
                i = 8;
            }
            linearLayout.setVisibility(i);
            this.saverHandler.removeCallbacks(this.saverTick);
            if (z) {
                updateSaverStrip();
                this.saverHandler.postDelayed(this.saverTick, 30000L);
            }
        } catch (Throwable th) {
        }
    }

    private void registerSaverReceiver() {
        try {
            if (this.saverReceiver != null) {
                return;
            }
            this.saverReceiver = new BroadcastReceiver() { // from class: app.control.launcher.MainActivity.8
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    PowerSaver.checkBattery(MainActivity.this);
                    MainActivity.this.refreshSaverOverlay();
                }
            };
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.intent.action.BATTERY_CHANGED");
            intentFilter.addAction("android.intent.action.ACTION_POWER_CONNECTED");
            registerReceiver(this.saverReceiver, intentFilter);
        } catch (Throwable th) {
            this.saverReceiver = null;
        }
    }

    private void unregisterSaverReceiver() {
        try {
            if (this.saverReceiver != null) {
                unregisterReceiver(this.saverReceiver);
            }
            if (this.displayLockReceiver != null) {
                try {
                    unregisterReceiver(this.displayLockReceiver);
                } catch (Exception e) {
                }
                this.displayLockReceiver = null;
            }
        } catch (Throwable th) {
        }
        this.saverReceiver = null;
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        if (RingVolumeKeys.dispatch(keyEvent, "launcher")) {
            return true;
        }
        return super.dispatchKeyEvent(keyEvent);
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (RingZoom.onHomeBack293(this)) {
            return;
        }
        if (this.ringSearchOpen) {
            onRingSearchBack();
            return;
        }
        if (this.circleMenu != null && this.circleMenu.isOpen() && this.circleMenu.hostedBy(this.stage)) {
            if (this.circleMenu.goBack()) {
                if (!this.circleMenu.isOpen()) {
                    this.pager.setMenuOpen(false);
                    hideRingSearch();
                    return;
                }
                return;
            }
            this.gripOpenedRing = false;
            this.circleMenu.close();
            this.pager.setMenuOpen(false);
            return;
        }
        if (this.currentPage == 1 && this.homePage != null && this.homePage.onBackPressed()) {
            return;
        }
        if (this.currentPage == 2 && this.messagesPage != null && this.messagesPage.onBackPressed()) {
            return;
        }
        if ((this.currentPage != 0 || this.browserPage == null || !this.browserPage.onBackPressed()) && this.currentPage != 1) {
            this.pager.goToPage(1, true);
        }
    }
}
