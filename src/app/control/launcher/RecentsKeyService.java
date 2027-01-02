/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.accessibilityservice.AccessibilityButtonController;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class RecentsKeyService extends AccessibilityService {
    private static View floatButton;
    private static boolean floatButtonShown;
    private static WindowManager.LayoutParams floatParams;
    private static RecentsKeyService instance;
    public static volatile boolean ringShowing;
    private AccessibilityButtonController.AccessibilityButtonCallback buttonCallback;
    private long keyDownAt;
    private long lastTakeoverAt;
    // 3.347 OOM repair: foreground-note throttle so a
    // window-event storm cannot queue unbounded
    // postDelayed work on the main handler.
    private String lastForegroundPkg347;
    private long lastForegroundNoteAt347;
    private final Runnable foregroundRefresh347 =
            new Runnable() {
                @Override
                public void run() {
                    ensureFloatButton();
                }
            };
    private CircleMenuView menu;
    private FrameLayout ringRoot;
    private RingSearchBox searchBox;
    private OverlayRingSource source;
    private View styleRoot;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable ringHostCloser = new RecentsKeyService$$ExternalSyntheticLambda6(this);

    public static RecentsKeyService instance() {
        return instance;
    }

    public static void refreshForDisplayLock() {
        RecentsKeyService recentsKeyService = instance;
        if (recentsKeyService != null) {
            Handler handler = recentsKeyService.main;
            Objects.requireNonNull(recentsKeyService);
            handler.post(new RecentsKeyService$$ExternalSyntheticLambda4(recentsKeyService));
        }
    }

    @Override // android.accessibilityservice.AccessibilityService
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        try {
            AccessibilityServiceInfo serviceInfo = getServiceInfo();
            // 3.338: nav recents + accessibility
            // button both need their flags; the
            // button flag was missing from the
            // XML config, so Android never
            // offered/called the button.
            int wantFlags = AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
                    | AccessibilityServiceInfo.FLAG_REQUEST_ACCESSIBILITY_BUTTON;
            if (serviceInfo != null && (serviceInfo.flags & wantFlags) != wantFlags) {
                serviceInfo.flags |= wantFlags;
                setServiceInfo(serviceInfo);
                OwnLog.log(this, "Recents338", "Asserted key-filter + accessibility-button flags");
            }
        } catch (Exception e) {
            OwnLog.log(this, "Volume ring", "Key filter assert failed: " + e.getClass().getSimpleName());
        }
        InstalledApps.preload(this);
        OwnLog.log(this, "App switch ring", "Accessibility service connected");
        showFloatButton();
        try {
            this.buttonCallback = new AccessibilityButtonController.AccessibilityButtonCallback() { // from class: app.control.launcher.RecentsKeyService.1
                @Override // android.accessibilityservice.AccessibilityButtonController.AccessibilityButtonCallback
                public void onClicked(AccessibilityButtonController accessibilityButtonController) {
                    OwnLog.log(RecentsKeyService.this, "App switch ring", "Accessibility button tapped");
                    // 3.338: accessibility button
                    // always toggles Open apps ring.
                    RecentsKeyService.this.toggleOpenApps338("Accessibility button");
                }
            };
            getAccessibilityButtonController().registerAccessibilityButtonCallback(this.buttonCallback, this.main);
        } catch (Exception e2) {
            OwnLog.log(this, "App switch ring", "Button callback failed: " + e2.getClass().getSimpleName());
        }
    }

    @Override // android.app.Service
    public boolean onUnbind(Intent intent) {
        if (instance == this) {
            instance = null;
        }
        hideRing();
        hideStyle();
        hideFloatButton();
        try {
            if (this.buttonCallback != null) {
                getAccessibilityButtonController().unregisterAccessibilityButtonCallback(this.buttonCallback);
            }
        } catch (Exception e) {
        }
        return super.onUnbind(intent);
    }

    private void toggleRing(final boolean z) {
        if (this.ringRoot != null) {
            hideRing();
            return;
        }
        try {
            if (this.source == null) {
                this.source = new OverlayRingSource(this);
                this.source.setLeafChosenListener(new RecentsKeyService$$ExternalSyntheticLambda6(this));
            }
            FrameLayout frameLayout = new FrameLayout(this);
            this.menu = CircleMenuView.shared(this);
            this.menu.attachTo(frameLayout, this.ringHostCloser);
            this.menu.setListener(new CircleMenuView.Listener() { // from class: app.control.launcher.RecentsKeyService.2
                @Override // app.control.launcher.CircleMenuView.Listener
                public void onChoose(int i) {
                    RecentsKeyService.this.hideRing();
                    OverlayRingSource.openMainDestination(RecentsKeyService.this, i);
                }

                @Override // app.control.launcher.CircleMenuView.Listener
                public void onDismiss() {
                    RecentsKeyService.this.hideRing();
                }
            });
            this.menu.setSource(this.source);
            this.menu.setOutsideTouchDismisses(true);
            // 3.338: recents overlay opens
            // search-closed -- no search field
            // attached at all on the Open apps
            // road; main ring keeps search.
            if (z) {
                this.searchBox = new RingSearchBox(this, this.menu, new RecentsKeyService$$ExternalSyntheticLambda6(this));
                this.searchBox.attachTo(frameLayout);
            }
            frameLayout.setOnKeyListener(new View.OnKeyListener() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda7
                @Override // android.view.View.OnKeyListener
                public final boolean onKey(View view, int i, KeyEvent keyEvent) {
                    return RecentsKeyService.this.lambda$toggleRing$0(view, i, keyEvent);
                }
            });
            WindowManager windowManager = (WindowManager) getSystemService("window");
            try {
                windowManager.addView(frameLayout, ringParams(2038));
            } catch (Exception e) {
                windowManager.addView(frameLayout, ringParams(2032));
            }
            this.ringRoot = frameLayout;
            ringShowing = true;
            frameLayout.requestFocus();
            frameLayout.post(new Runnable() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    RecentsKeyService.this.lambda$toggleRing$1(z);
                }
            });
            OwnLog.log(this, "App switch ring", "Ring shown");
        } catch (Exception e2) {
            OwnLog.log(this, "App switch ring", "Ring show failed: " + e2.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$toggleRing$0(View view, int i, KeyEvent keyEvent) {
        if (i == 4 && keyEvent.getAction() == 1) {
            if (this.menu == null || !this.menu.goBack()) {
                hideRing();
            }
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleRing$1(boolean z) {
        if (this.menu == null) {
            return;
        }
        if (!z) {
            this.menu.showOpenAppsRing();
        } else {
            this.menu.showMainRing();
        }
    }

    public static final String MARKER338 = "recents-open-apps-3.338";
    public static final String MARKER340 = "recents-not-home-3.340";

    /** 3.338 pure: tap decision for nav /
     *  accessibility / floating recents.
     *  Attached showing ring closes; stale
     *  unattached root recovers then opens;
     *  otherwise opens. Empty recents still
     *  opens (All apps + red Close). */
    public static int recentsDecision338(boolean rootPresent,
            boolean rootAttached, boolean showing) {
        if (rootPresent && rootAttached && showing) return 2;
        if (rootPresent && !rootAttached) return 3;
        return 1;
    }

    /** 3.338: every recents road toggles
     *  the Open apps ring directly --
     *  All apps left, open apps middle
     *  (current selected), red Close right,
     *  search closed, fullscreen overlay. */
    public void toggleOpenApps338(String source) {
        if (DisplayLockActivity.ACTIVE) {
            hideRing();
            hideStyle();
            hideFloatButton();
            recordPress(source + ": skipped, display off is showing");
            return;
        }
        KeyguardManager km = (KeyguardManager) getSystemService("keyguard");
        if (km != null && km.isKeyguardLocked()) {
            recordPress(source + ": skipped, lockscreen is up");
            return;
        }
        boolean attached = this.ringRoot != null
                && this.ringRoot.isAttachedToWindow();
        int decision = recentsDecision338(
                this.ringRoot != null, attached, ringShowing);
        recordPress(source + " -> Open apps ring decision=" + decision);
        if (decision == 2) {
            hideRing();
            ensureFloatButton();
            return;
        }
        if (this.styleRoot != null) hideStyle();
        if (decision == 3) hideRing();
        toggleRing(false);
        // Floating button re-added after the
        // ring window so it stays reachable
        // above the ring to tap-close.
        removeFloatButtonWindow();
        showFloatButton();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleSwitcher() {
        if (DisplayLockActivity.ACTIVE) {
            hideRing();
            hideStyle();
            hideFloatButton();
            return;
        }
        String string = Prefs.get(this).getString(Prefs.KEY_APP_SWITCH_STYLE, "ring");
        // 3.338: empty recents still opens
        // Open apps (All + red Close always).
        if ("ring".equals(string)) {
            toggleOpenApps338("App switch");
        } else if (this.styleRoot != null) {
            hideStyle();
        } else {
            showStyle(string);
        }
    }

    private void hideStyle() {
        if (this.styleRoot == null) {
            return;
        }
        try {
            ((WindowManager) getSystemService("window")).removeViewImmediate(this.styleRoot);
        } catch (Exception e) {
        }
        this.styleRoot = null;
        this.main.postDelayed(new RecentsKeyService$$ExternalSyntheticLambda4(this), 350L);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:5:0x0027  */
    private void showStyle(String str) {
        View viewBuildDock;
        try {
            List<String> listRecentPackages = OpenApps.recentPackages(this);
            FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setBackgroundColor(1711276032);
            frameLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    RecentsKeyService.this.lambda$showStyle$2(view);
                }
            });
            frameLayout.setOnKeyListener(new View.OnKeyListener() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda1
                @Override // android.view.View.OnKeyListener
                public final boolean onKey(View view, int i, KeyEvent keyEvent) {
                    return RecentsKeyService.this.lambda$showStyle$3(view, i, keyEvent);
                }
            });
            switch (str) {
                case "dock":
                    viewBuildDock = buildDock(listRecentPackages);
                    break;
                case "edge":
                    viewBuildDock = buildEdge(listRecentPackages);
                    break;
                case "carousel":
                    viewBuildDock = buildCarousel(listRecentPackages);
                    break;
                default:
                    viewBuildDock = buildGrid(listRecentPackages);
                    break;
            }
            frameLayout.addView(viewBuildDock);
            WindowManager windowManager = (WindowManager) getSystemService("window");
            try {
                windowManager.addView(frameLayout, ringParams(2038));
            } catch (Exception e) {
                windowManager.addView(frameLayout, ringParams(2032));
            }
            this.styleRoot = frameLayout;
            frameLayout.requestFocus();
            OwnLog.log(this, "App switch", "Style shown: " + str);
        } catch (Exception e2) {
            OwnLog.log(this, "App switch", "Style show failed: " + e2.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showStyle$2(View view) {
        hideStyle();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showStyle$3(View view, int i, KeyEvent keyEvent) {
        if (i == 4 && keyEvent.getAction() == 1) {
            hideStyle();
            return true;
        }
        return false;
    }

    private ImageView appIcon(final String str, int i) {
        ImageView imageView = new ImageView(this);
        try {
            imageView.setImageDrawable(IconPacks.wrapAppIcon(this, getPackageManager().getApplicationIcon(str), str));
        } catch (Exception e) {
        }
        int iDp = Ui.dp(this, i);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(iDp, iDp));
        imageView.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RecentsKeyService.this.lambda$appIcon$4(str, view);
            }
        });
        imageView.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda3
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return RecentsKeyService.this.lambda$appIcon$5(str, view);
            }
        });
        return imageView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$appIcon$4(String str, View view) {
        hideStyle();
        InstalledApps.launch(this, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$appIcon$5(String str, View view) {
        AdbStarter.runShellCommand(this, "am force-stop " + str, new AdbStarter.ShellCallback() { // from class: app.control.launcher.RecentsKeyService.3
            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onStatus(String str2) {
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onDone(boolean z, String str2, String str3) {
            }
        });
        hideStyle();
        return true;
    }

    private String appLabel(String str) {
        try {
            return String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(str, 0)));
        } catch (Exception e) {
            return str;
        }
    }

    private View buildDock(List<String> list) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(17);
        linearLayout.setBackgroundColor(Ui.SURFACE);
        int iDp = Ui.dp(this, 10.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.addView(linearLayout);
        for (String str : list) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setGravity(17);
            linearLayout2.setPadding(Ui.dp(this, 6.0f), 0, Ui.dp(this, 6.0f), 0);
            linearLayout2.addView(appIcon(str, 52));
            linearLayout2.addView(Ui.text(this, appLabel(str), 10.0f, Ui.TEXT));
            linearLayout.addView(linearLayout2);
        }
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -2);
        layoutParams.gravity = 80;
        horizontalScrollView.setLayoutParams(layoutParams);
        return horizontalScrollView;
    }

    private View buildEdge(List<String> list) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setBackgroundColor(Ui.SURFACE);
        int iDp = Ui.dp(this, 8.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayout);
        for (String str : list) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setGravity(17);
            linearLayout2.setPadding(0, Ui.dp(this, 6.0f), 0, Ui.dp(this, 6.0f));
            linearLayout2.addView(appIcon(str, 44));
            linearLayout.addView(linearLayout2);
        }
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -1);
        layoutParams.gravity = 8388613;
        scrollView.setLayoutParams(layoutParams);
        return scrollView;
    }

    private View buildCarousel(List<String> list) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(17);
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.addView(linearLayout);
        for (String str : list) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setGravity(17);
            linearLayout2.setBackgroundColor(Ui.SURFACE);
            int iDp = Ui.dp(this, 14.0f);
            linearLayout2.setPadding(iDp, iDp, iDp, iDp);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 120.0f), Ui.dp(this, 150.0f));
            layoutParams.setMargins(Ui.dp(this, 6.0f), 0, Ui.dp(this, 6.0f), 0);
            linearLayout2.setLayoutParams(layoutParams);
            linearLayout2.addView(appIcon(str, 64));
            linearLayout2.addView(Ui.text(this, appLabel(str), 12.0f, Ui.TEXT));
            linearLayout.addView(linearLayout2);
        }
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams2.gravity = 17;
        horizontalScrollView.setLayoutParams(layoutParams2);
        return horizontalScrollView;
    }

    private View buildGrid(List<String> list) {
        GridLayout gridLayout = new GridLayout(this);
        gridLayout.setColumnCount(4);
        gridLayout.setBackgroundColor(Ui.SURFACE);
        int iDp = Ui.dp(this, 12.0f);
        gridLayout.setPadding(iDp, iDp, iDp, iDp);
        for (String str : list) {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setGravity(17);
            linearLayout.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f));
            linearLayout.addView(appIcon(str, 52));
            linearLayout.addView(Ui.text(this, appLabel(str), 10.0f, Ui.TEXT));
            gridLayout.addView(linearLayout);
        }
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-2, -2);
        layoutParams.gravity = 17;
        gridLayout.setLayoutParams(layoutParams);
        return gridLayout;
    }

    private WindowManager.LayoutParams ringParams(int i) {
        return new WindowManager.LayoutParams(-1, -1, i, 262432, -3);
    }

    private void showFloatButton() {
        if (DisplayLockActivity.ACTIVE) {
            return;
        }
        if (floatButton != null) {
            if (floatButton.getContext() == this && (floatButtonShown || floatButton.getParent() != null || floatButton.getWindowToken() != null)) {
                return;
            } else {
                removeFloatButtonWindow();
            }
        }
        try {
            final View view = new View(this) { // from class: app.control.launcher.RecentsKeyService.4
                private final Paint bgPaint = new Paint(1);
                private final Paint dotPaint = new Paint(1);

                @Override // android.view.View
                protected void onDraw(Canvas canvas) {
                    this.bgPaint.setColor(-869915090);
                    float width = getWidth() / 2.0f;
                    float height = getHeight() / 2.0f;
                    canvas.drawCircle(width, height, width, this.bgPaint);
                    this.dotPaint.setColor(Ui.ACCENT);
                    float fDp = Ui.dp(getContext(), 3.0f);
                    float fDp2 = Ui.dp(getContext(), 9.0f);
                    for (int i = -1; i <= 1; i++) {
                        for (int i2 = -1; i2 <= 1; i2++) {
                            canvas.drawCircle((i * fDp2) + width, (i2 * fDp2) + height, fDp, this.dotPaint);
                        }
                    }
                }
            };
            int iDp = Ui.dp(this, 52.0f);
            floatParams = new WindowManager.LayoutParams(iDp, iDp, 2038, 264, -3);
            floatParams.gravity = 8388693;
            floatParams.x = Ui.dp(this, 6.0f);
            floatParams.y = Ui.dp(this, 140.0f);
            final float[] fArr = new float[4];
            view.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.RecentsKeyService$$ExternalSyntheticLambda5
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view2, MotionEvent motionEvent) {
                    return RecentsKeyService.this.lambda$showFloatButton$6(fArr, view, view2, motionEvent);
                }
            });
            view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { // from class: app.control.launcher.RecentsKeyService.5
                @Override // android.view.View.OnAttachStateChangeListener
                public void onViewAttachedToWindow(View view2) {
                    if (RecentsKeyService.floatButton == view2) {
                        RecentsKeyService.floatButtonShown = true;
                    }
                }

                @Override // android.view.View.OnAttachStateChangeListener
                public void onViewDetachedFromWindow(View view2) {
                    if (RecentsKeyService.floatButton == view2) {
                        RecentsKeyService.floatButtonShown = false;
                    }
                }
            });
            ((WindowManager) getSystemService("window")).addView(view, floatParams);
            floatButton = view;
            floatButtonShown = true;
            OwnLog.log(this, "App switch ring", "Floating button shown");
        } catch (Exception e) {
            floatButton = null;
            floatButtonShown = false;
            OwnLog.log(this, "App switch ring", "Floating button failed: " + e.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showFloatButton$6(float[] fArr, View view, View view2, MotionEvent motionEvent) {
        WindowManager windowManager = (WindowManager) getSystemService("window");
        switch (motionEvent.getActionMasked()) {
            case 0:
                fArr[0] = motionEvent.getRawX();
                fArr[1] = motionEvent.getRawY();
                fArr[2] = floatParams.x;
                fArr[3] = floatParams.y;
                break;
            case 1:
                float fAbs = Math.abs(motionEvent.getRawX() - fArr[0]);
                float fAbs2 = Math.abs(motionEvent.getRawY() - fArr[1]);
                if (fAbs < Ui.dp(this, 10.0f) && fAbs2 < Ui.dp(this, 10.0f)) {
                    OwnLog.log(this, "App switch ring", "Floating button tapped");
                    FloatButton295.onTap295(this); // 3.295 sync: tap always opens Open-apps/recents ring
                }
                break;
            case 2:
                floatParams.y = (int) Math.max(SkyCycle.ICE_SOLID_C, fArr[3] + (fArr[1] - motionEvent.getRawY()));
                try {
                    windowManager.updateViewLayout(view, floatParams);
                } catch (Exception e) {
                }
                break;
        }
        return true; // M2: jadx duplicated this return; one removed
    }

    private void removeFloatButtonWindow() {
        if (floatButton != null) {
            try {
                ((WindowManager) getSystemService("window")).removeViewImmediate(floatButton);
            } catch (Exception e) {
            }
        }
        floatButton = null;
        floatButtonShown = false;
    }

    private void hideFloatButton() {
        removeFloatButtonWindow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void ensureFloatButton() {
        if (DisplayLockActivity.ACTIVE) {
            hideRing();
            hideStyle();
            hideFloatButton();
            return;
        }
        if (floatButton != null) {
            if (floatButton.getContext() == this && (floatButtonShown || floatButton.getParent() != null || floatButton.getWindowToken() != null)) {
                return;
            } else {
                removeFloatButtonWindow();
            }
        }
        showFloatButton();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideRing() {
        if (this.searchBox != null) {
            this.searchBox.destroy();
            this.searchBox = null;
        }
        if (this.ringRoot != null) {
            try {
                ((WindowManager) getSystemService("window")).removeView(this.ringRoot);
            } catch (Exception e) {
            }
        }
        if (this.menu != null) {
            this.menu.close();
            this.menu.releaseHost(this.ringHostCloser);
            this.menu = null;
        }
        this.ringRoot = null;
        ringShowing = false;
        this.main.postDelayed(new RecentsKeyService$$ExternalSyntheticLambda4(this), 350L);
    }

    public static boolean isEnabled(Context context) {
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "enabled_accessibility_services");
            if (string == null) {
                return false;
            }
            String str = context.getPackageName() + SharePayload.PAGE_PATH + RecentsKeyService.class.getName();
            for (String str2 : string.split(":")) {
                if (str2.equalsIgnoreCase(str)) {
                    return true;
                }
            }
        } catch (Exception e) {
        }
        return false;
    }

    public static boolean takeoverOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_RECENTS_TAKEOVER, true); // 3.338 default on
    }

    public static String recentsAction(Context context) {
        return Prefs.get(context).getString(Prefs.KEY_RECENTS_ACTION, "ring");
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:16:0x002c  */
    public static String actionLabel(String str) {
        if (str == null) {
            str = "ring";
        }
        switch (str) {
            case "all_apps":
                return "All apps ring";
            case "messages":
                return "Messages";
            case "system":
                return "System recents";
            default:
                return "Open-apps ring";
        }
    }

    public static String navModeLabel(Context context) {
        try {
            switch (Settings.Secure.getInt(context.getContentResolver(), "navigation_mode", -1)) {
                case 0:
                    return "3-button navigation";
                case 1:
                    return "2-button navigation";
                case 2:
                    return "gesture navigation (no recents button)";
                default:
                    return "navigation mode unknown";
            }
        } catch (Exception e) {
            return "navigation mode unknown";
        }
    }

    private void recordPress(String str) {
        Prefs.get(this).edit().putString(Prefs.KEY_RECENTS_LAST, new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + " · " + str).apply();
        OwnLog.log(this, "Recents button", str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:24:0x0070  */
    public boolean performRecentsAction(String str) {
        if (DisplayLockActivity.ACTIVE) {
            recordPress(str + ": skipped, display off is showing");
            return false;
        }
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService("keyguard");
        if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
            recordPress(str + ": skipped, lockscreen is up");
            return false;
        }
        String strRecentsAction = recentsAction(this);
        switch (strRecentsAction) {
            case "system":
                recordPress(str + ": system recents (your choice)");
                return false;
            case "all_apps":
                hideRing();
                hideStyle();
                Intent intent = new Intent(this, (Class<?>) MainActivity.class);
                intent.putExtra(MainActivity.EXTRA_APPS, true);
                intent.addFlags(268435456);
                startActivity(intent);
                recordPress(str + " → All apps ring");
                return true;
            case "messages":
                hideRing();
                hideStyle();
                MessagesActivity.openFloating(this);
                recordPress(str + " → Messages");
                return true;
            default:
                toggleOpenApps338(str);
                return true;
        }
    }

    private static boolean isRecentsWindow(CharSequence charSequence, CharSequence charSequence2) {
        if (charSequence == null || charSequence2 == null) {
            return false;
        }
        String string = charSequence.toString();
        if (!string.equals("com.android.systemui") && !string.equals("com.sec.android.app.launcher") && !string.startsWith("com.android.launcher") && !string.contains("launcher") && !string.startsWith("com.motorola.")) {
            return false;
        }
        String lowerCase = charSequence2.toString().toLowerCase(Locale.US);
        return lowerCase.contains("recents") || lowerCase.contains("overview");
    }

    @Override // android.accessibilityservice.AccessibilityService
    protected boolean onKeyEvent(KeyEvent keyEvent) {
        PowerHold.onPowerKey(this, keyEvent);
        if ((keyEvent.getKeyCode() == 24 || keyEvent.getKeyCode() == 25) && RingVolumeKeys.dispatch(keyEvent, "accessibility")) {
            return true;
        }
        if (keyEvent.getKeyCode() != 187 || !takeoverOn(this) || "system".equals(recentsAction(this))) {
            return super.onKeyEvent(keyEvent);
        }
        if (keyEvent.getAction() == 0) {
            if (keyEvent.getRepeatCount() == 0) {
                this.keyDownAt = keyEvent.getEventTime();
            }
            return true;
        }
        if (keyEvent.getAction() != 1) {
            return true;
        }
        if (keyEvent.getEventTime() - this.keyDownAt > 600) {
            recordPress("Recents key long-press → system recents");
            performGlobalAction(3);
        } else {
            performRecentsAction("Recents key");
        }
        return true;
    }

    // 3.347 OOM repair: the accessibility service is
    // long-lived and must survive heap pressure.
    // Evict retained caches on trim instead of
    // holding them until a binder allocation OOMs.
    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        HeapGuard347.trim(this, level);
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        HeapGuard347.trim(this,
                android.content.ComponentCallbacks2
                        .TRIM_MEMORY_COMPLETE);
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onAccessibilityEvent(AccessibilityEvent accessibilityEvent) {
        CharSequence packageName;
        // 3.347: essential roads (recents window,
        // foreground note) always run below;
        // nonessential sampling drops under heap
        // pressure. Event itself is system-owned;
        // never retain it or its source node.
        try {
            AppMask.noteA11yEvent284(accessibilityEvent);
        } catch (Throwable ignored) {
        }
        try {
            MonitorLog341.noteEvent(this, accessibilityEvent);
        } catch (Throwable ignored) {
        }
        int eventType = accessibilityEvent.getEventType();
        if (eventType == 8) {
            AccessibilityNodeInfo source = null;
            try {
                source = accessibilityEvent.getSource();
                OneTimeCodes.tryPaste(this, source);
                if (source == null) {
                    return;
                }
            } catch (Exception e) {
                if (source == null) {
                    return;
                }
            } finally {
                if (source != null) {
                    source.recycle();
                }
            }
            return;
        }
        if ((eventType == 32 || eventType == 4194304) && (packageName = accessibilityEvent.getPackageName()) != null) {
            String string = packageName.toString();
            // 3.347: only note/post on foreground change
            // (or 2s refresh), not every window event.
            long now347 = System.currentTimeMillis();
            if (!string.equals(lastForegroundPkg347)
                    || now347 - lastForegroundNoteAt347
                            > 2000L) {
                lastForegroundPkg347 = string;
                lastForegroundNoteAt347 = now347;
                PowerHold.noteForeground(string);
                // 3.349: arm lower-minimize for
                // apps opened outside Control.
                AppMask.noteForegroundApp349(
                        this, string);
                this.main.removeCallbacks(
                        foregroundRefresh347);
                this.main.postDelayed(
                        foregroundRefresh347, 350L);
            }
            if (takeoverOn(this) && !"system".equals(recentsAction(this)) && isRecentsWindow(packageName, accessibilityEvent.getClassName())) {
                long jCurrentTimeMillis = System.currentTimeMillis();
                if (jCurrentTimeMillis - this.lastTakeoverAt > 1500) {
                    this.lastTakeoverAt = jCurrentTimeMillis;
                    if (DisplayLockActivity.ACTIVE) {
                        recordPress("Recents window: skipped, display off is showing");
                        return;
                    }
                    KeyguardManager keyguardManager = (KeyguardManager) getSystemService("keyguard");
                    if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
                        recordPress("Recents window: skipped, lockscreen is up");
                        return;
                    }
                    recordPress("Recents window detected → " + actionLabel(recentsAction(this)));
                    // 3.340 (Tim: "Recents button
                    // is going home not opening
                    // the recents app ring"): the
                    // old road fired HOME first
                    // and opened the ring 150ms
                    // later, so the user landed
                    // home. Open the Open apps
                    // ring overlay FIRST, then
                    // dismiss the system recents
                    // window behind it with HOME
                    // -- the ring stays on top,
                    // tap again closes it.
                    // Marker:
                    // recents-not-home-3.340
                    performRecentsAction("Recents button");
                    this.main.postDelayed(new Runnable() {
                        @Override // java.lang.Runnable
                        public final void run() {
                            if (RecentsKeyService.ringShowing) {
                                RecentsKeyService.this.performGlobalAction(2);
                            }
                        }
                    }, 250L);
                    return;
                }
                return;
            }
            if (string.equals(getPackageName()) || string.startsWith("com.android.systemui")) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onAccessibilityEvent$7() {
        performRecentsAction("Recents button");
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onInterrupt() {
    }
}
