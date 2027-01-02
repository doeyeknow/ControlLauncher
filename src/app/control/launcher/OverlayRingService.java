/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntUnaryOperator;

public class OverlayRingService extends Service {
    private static final String CHANNEL_ID = "control-background";
    private static final int NOTIF_ID = 5;
    private static volatile OverlayRingService instance;
    public static volatile int lastBridgeVersion;
    public static volatile long lastHoldAtMs;
    public static volatile HoldWatchStatus lastHoldStatus;
    public static volatile long lastWatchEndAtMs;
    public static volatile boolean serviceAlive;
    private GripSensorRing.Controller gripController;
    private boolean gripOpenPending;
    private boolean gripOpenedOverlay;
    private CircleMenuView menu;
    private FrameLayout overlayRoot;
    private RingSearchBox searchBox;
    private View slideStrip;
    private OverlayRingSource source;
    private float stripDownX;
    private float stripDownY;
    private boolean stripForwarding;
    private Runnable stripLongPress;
    private HoldWatchClient watcher;
    private WindowManager windowManager;
    public static volatile BridgeGate.State lastBridgeState = BridgeGate.State.UNKNOWN;
    public static volatile String lastWatchEndReason = "";
    public static volatile String lastShowError = "";
    private static final AtomicInteger controlUiResumedCount = new AtomicInteger();
    private final Handler stripHandler = new Handler(Looper.getMainLooper());
    private final Runnable overlayHostCloser = new OverlayRingService$$ExternalSyntheticLambda0(this);

    public static void controlUiResumed() {
        controlUiResumedCount.incrementAndGet();
        OverlayRingService overlayRingService = instance;
        if (overlayRingService != null) {
            Handler handler = overlayRingService.stripHandler;
            Objects.requireNonNull(overlayRingService);
            handler.post(new OverlayRingService$$ExternalSyntheticLambda2(overlayRingService));
        }
    }

    public static void controlUiPaused() {
        controlUiResumedCount.updateAndGet(new IntUnaryOperator() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda3
            @Override // java.util.function.IntUnaryOperator
            public final int applyAsInt(int i) {
                return Math.max(0, i - 1);
            }
        });
        OverlayRingService overlayRingService = instance;
        if (overlayRingService != null) {
            Handler handler = overlayRingService.stripHandler;
            Objects.requireNonNull(overlayRingService);
            handler.post(new OverlayRingService$$ExternalSyntheticLambda2(overlayRingService));
        }
    }

    private static boolean controlUiForeground() {
        return controlUiResumedCount.get() > 0 || MainActivity.launcherForeground;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyStripVisibility() {
        if (switchOn(this) && this.overlayRoot == null && !controlUiForeground()) {
            addSlideStrip();
        } else {
            removeSlideStrip();
        }
    }

    public static boolean switchOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_OVERLAY_RING_ON, false);
    }

    public static boolean ringOverAppsOn(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_RING_OVER_APPS_ON, true);
    }

    public static void setRingOverAppsOn(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_RING_OVER_APPS_ON, z).apply();
    }

    public static boolean gripRingWanted(Context context) {
        return ringOverAppsOn(context) && GripSensorRing.enabled(context) && GripSensorRing.findSensor(context) != null;
    }

    public static String ringOverAppsStateLine(Context context) {
        if (!ringOverAppsOn(context)) {
            return "Off — grip opens the ring only inside Control";
        }
        if (GripSensorRing.findSensor(context) == null) {
            return "On, but no grip sensor is exposed on this device";
        }
        if (!GripSensorRing.enabled(context)) {
            return "On, but Grip to open ring is off";
        }
        if (!overlayGranted(context)) {
            return "Needs Display over other apps permission — tap the row below";
        }
        if (serviceAlive) {
            return "On — grip the frame in any app to open the ring";
        }
        return "On — waiting for the ring service to start";
    }

    public static boolean overlayGranted(Context context) {
        try {
            return Settings.canDrawOverlays(context);
        } catch (Exception e) {
            return false;
        }
    }

    public static String stateLine(Context context) {
        return BridgeGate.stateLine(switchOn(context), overlayGranted(context), lastBridgeState, serviceAlive);
    }

    public static String statusLine2(Context context) {
        return HoldWatchStatus.formatLine(switchOn(context), serviceAlive, lastWatchEndReason, lastWatchEndAtMs, lastHoldAtMs, lastShowError, lastHoldStatus, SystemClock.elapsedRealtime());
    }

    public static void reconcile(Context context) {
        reconcile(context, null);
    }

    public static void reconcile(Context context, final Runnable runnable) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                OverlayRingService.lambda$reconcile$1(applicationContext, runnable);
            }
        }, "overlay-ring-reconcile").start();
    }

    static /* synthetic */ void lambda$reconcile$1(Context context, Runnable runnable) {
        ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(context);
        int i = responsePing.bridgeVersion;
        BridgeGate.State stateClassify = BridgeGate.classify(responsePing.ok, i);
        lastBridgeState = stateClassify;
        lastBridgeVersion = i;
        if (switchOn(context) && stateClassify == BridgeGate.State.CURRENT) {
            try {
                ShellBridgeClient.Response responseHoldWatchStatus = ShellBridgeClient.holdWatchStatus(context);
                lastHoldStatus = responseHoldWatchStatus.ok ? HoldWatchStatus.parse(responseHoldWatchStatus.text) : null;
            } catch (Exception e) {
                lastHoldStatus = null;
            }
        } else {
            lastHoldStatus = null;
        }
        boolean z = overlayGranted(context) && (switchOn(context) || gripRingWanted(context));
        Intent intent = new Intent(context, (Class<?>) OverlayRingService.class);
        if (z) {
            try {
                context.startForegroundService(intent);
            } catch (Exception e2) {
                lastShowError = "Service start: " + e2.getClass().getSimpleName();
                OwnLog.log(context, "Hold-anywhere menu", "Service start failed: " + e2.getClass().getSimpleName());
            }
        } else {
            try {
                context.stopService(intent);
            } catch (Exception e3) {
            }
        }
        if (runnable != null) {
            new Handler(Looper.getMainLooper()).post(runnable);
        }
    }

    public static Intent overlaySettingsIntent(Context context) {
        Intent intent = new Intent("android.settings.action.MANAGE_OVERLAY_PERMISSION", Uri.parse("package:" + context.getPackageName()));
        intent.addFlags(268435456);
        return intent;
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        instance = this;
        serviceAlive = true;
        startForeground(5, buildNotification());
        this.windowManager = (WindowManager) getSystemService("window");
        InstalledApps.preload(this);
        this.source = new OverlayRingSource(this);
        this.source.setLeafChosenListener(new OverlayRingService$$ExternalSyntheticLambda0(this));
        this.watcher = new HoldWatchClient(this, new HoldWatchClient.Callback() { // from class: app.control.launcher.OverlayRingService.1
            @Override // app.control.launcher.HoldWatchClient.Callback
            public void onHold(float f, float f2) {
                OverlayRingService.this.onHoldDetected(f, f2);
            }

            @Override // app.control.launcher.HoldWatchClient.Callback
            public void onEnded(String str) {
                OverlayRingService.lastWatchEndReason = str == null ? "" : str;
                OverlayRingService.lastWatchEndAtMs = SystemClock.elapsedRealtime();
                OwnLog.log(OverlayRingService.this, "Hold-anywhere menu", "Watch ended: " + str);
            }
        });
        this.gripController = new GripSensorRing.Controller(this, new Runnable() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                OverlayRingService.this.openRingFromGrip();
            }
        }, new Runnable() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                OverlayRingService.this.selectRingFromGripRelease();
            }
        }, null);
        refreshModes();
    }

    private void refreshModes() {
        boolean zSwitchOn = switchOn(this);
        boolean z = gripRingWanted(this) && overlayGranted(this);
        if (this.watcher != null) {
            if (zSwitchOn && lastBridgeState == BridgeGate.State.CURRENT) {
                this.watcher.start();
            } else {
                this.watcher.stop();
            }
        }
        if (zSwitchOn) {
            applyStripVisibility();
        } else {
            removeSlideStrip();
        }
        if (this.gripController != null) {
            if (z) {
                this.gripController.start(false);
            } else {
                this.gripController.stop();
                this.gripOpenedOverlay = false;
                this.gripOpenPending = false;
            }
        }
        updateNotification();
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, int i2) {
        refreshModes();
        return 1;
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onDestroy() {
        if (this.gripController != null) {
            this.gripController.stop();
            this.gripController = null;
        }
        if (this.watcher != null) {
            this.watcher.stop();
            this.watcher = null;
        }
        hideOverlay();
        removeSlideStrip();
        if (instance == this) {
            instance = null;
        }
        serviceAlive = false;
        try {
            stopForeground(1);
        } catch (Exception e) {
        }
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openRingFromGrip() {
        try {
            if (!GripDisplayService.shouldSuppressRingOpen() && serviceAlive && !MainActivity.launcherForeground && gripRingWanted(this) && overlayGranted(this) && this.overlayRoot == null && !RecentsKeyService.ringShowing && !CircleMenuView.isAnyMenuOpen()) {
                KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
                if ((keyguardManager == null || !keyguardManager.isKeyguardLocked()) && !Prefs.get(this).getBoolean(Prefs.KEY_APP_LOCKED, false) && !PowerSaver.isActive(this) && !CallActivity.inCall()) {
                    AudioManager audioManager = (AudioManager) getSystemService(AudioManager.class);
                    if (audioManager != null && (audioManager.getMode() == 2 || audioManager.getMode() == 3)) {
                        return;
                    }
                    DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
                    this.gripOpenedOverlay = true;
                    this.gripOpenPending = true;
                    showOverlay(displayMetrics.widthPixels / 2.0f, displayMetrics.heightPixels * 0.62f, false);
                    if (this.overlayRoot == null) {
                        this.gripOpenedOverlay = false;
                        this.gripOpenPending = false;
                    }
                }
            }
        } catch (Throwable th) {
            this.gripOpenedOverlay = false;
            this.gripOpenPending = false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void selectRingFromGripRelease() {
        boolean z = this.gripOpenedOverlay;
        boolean z2 = this.gripOpenPending;
        this.gripOpenedOverlay = false;
        this.gripOpenPending = false;
        if (!z || MainActivity.launcherForeground) {
            return;
        }
        try {
            if (this.overlayRoot != null && this.menu != null) {
                if (z2 && !this.menu.isOpen()) {
                    hideOverlay();
                } else if (this.menu.isOpen() && this.menu.hostedBy(this.overlayRoot)) {
                    this.menu.gripReleaseSelect();
                }
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onHoldDetected(float f, float f2) {
        onHoldDetected(f, f2, false);
    }

    private void onHoldDetected(float f, float f2, boolean z) {
        lastHoldAtMs = SystemClock.elapsedRealtime();
        if (this.overlayRoot != null || RecentsKeyService.ringShowing || CircleMenuView.isAnyMenuOpen()) {
            return;
        }
        showOverlay(f, f2, z);
    }

    private void showOverlay(final float f, final float f2, final boolean z) {
        String str = "";
        try {
            DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
            int i = displayMetrics.widthPixels;
            int i2 = displayMetrics.heightPixels;
            final OverlayRoot overlayRoot = new OverlayRoot(this);
            overlayRoot.setLayoutParams(new ViewGroup.LayoutParams(i, i2));
            this.menu = CircleMenuView.shared(this);
            this.menu.attachTo(overlayRoot, this.overlayHostCloser);
            this.menu.setListener(new CircleMenuView.Listener() { // from class: app.control.launcher.OverlayRingService.2
                @Override // app.control.launcher.CircleMenuView.Listener
                public void onChoose(int i3) {
                    OverlayRingService.this.hideOverlay();
                    OverlayRingSource.openMainDestination(OverlayRingService.this, i3);
                }

                @Override // app.control.launcher.CircleMenuView.Listener
                public void onDismiss() {
                    OverlayRingService.this.hideOverlay();
                }
            });
            this.menu.setSource(this.source);
            this.menu.setOutsideTouchDismisses(true);
            this.menu.setWalkieHost(null);
            if (WalkiePage.ringInstance != null) {
                this.menu.setWalkieHost(new CircleMenuView.WalkieHost() { // from class: app.control.launcher.OverlayRingService.3
                    private WalkiePage engine() {
                        return WalkiePage.ringInstance;
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public int currentChannel() {
                        WalkiePage walkiePageEngine = engine();
                        if (walkiePageEngine == null) {
                            return 1;
                        }
                        return walkiePageEngine.currentChannelNumber();
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public void tune(int i3) {
                        WalkiePage walkiePageEngine = engine();
                        if (walkiePageEngine != null) {
                            walkiePageEngine.tuneToChannel(i3);
                        }
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public void setRingActive(boolean z2) {
                        WalkiePage walkiePageEngine = engine();
                        if (walkiePageEngine != null) {
                            walkiePageEngine.setRingActive(z2);
                        }
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public void pttDown() {
                        WalkiePage walkiePageEngine = engine();
                        if (walkiePageEngine != null) {
                            walkiePageEngine.pressRingPtt();
                        }
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public void pttUp() {
                        WalkiePage walkiePageEngine = engine();
                        if (walkiePageEngine != null) {
                            walkiePageEngine.releaseRingPtt();
                        }
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public boolean isTalking() {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine != null && walkiePageEngine.isRingTalking();
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public void showChannelSettings(int i3) {
                        OverlayRingService.this.hideOverlay();
                        Intent intent = new Intent(OverlayRingService.this, (Class<?>) MainActivity.class);
                        intent.addFlags(268435456);
                        intent.putExtra(MainActivity.EXTRA_WALKIE_SETTINGS, i3);
                        OverlayRingService.this.startActivity(intent);
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public java.util.List<RingItems.Item> channelSubmenuItems381(int i3) {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine == null ? null : walkiePageEngine.channelSubmenuItems381(i3);
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public String lcdRoadLine() {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine == null ? "" : walkiePageEngine.lcdRoadLine();
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public String lcdModeLine() {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine == null ? "" : walkiePageEngine.lcdModeLine();
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public String lcdBadgeLine() {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine == null ? "" : walkiePageEngine.lcdBadgeLine();
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public String lcdTickerText() {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine == null ? "" : walkiePageEngine.lcdTickerText();
                    }

                    @Override // app.control.launcher.CircleMenuView.WalkieHost
                    public boolean lcdTickerScroll() {
                        WalkiePage walkiePageEngine = engine();
                        return walkiePageEngine != null && walkiePageEngine.lcdTickerScroll();
                    }
                });
            }
            this.searchBox = new RingSearchBox(this, this.menu, new OverlayRingService$$ExternalSyntheticLambda0(this));
            this.searchBox.attachTo(overlayRoot);
            this.overlayRoot = overlayRoot;
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(i, i2, 2038, 262432, -3);
            layoutParams.gravity = 8388659;
            layoutParams.softInputMode = 16;
            layoutParams.x = 0;
            layoutParams.y = 0;
            this.windowManager.addView(overlayRoot, layoutParams);
            lastShowError = "";
            overlayRoot.requestFocus();
            overlayRoot.post(new Runnable() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    OverlayRingService.this.lambda$showOverlay$2(overlayRoot, z, f, f2);
                }
            });
        } catch (Exception e) {
            String simpleName = e.getClass().getSimpleName();
            if (e.getMessage() != null) {
                str = ": " + e.getMessage();
            }
            String strSubstring = simpleName + str;
            if (strSubstring.length() > 120) {
                strSubstring = strSubstring.substring(0, Voicemail.MAX_SECONDS);
            }
            lastShowError = strSubstring;
            OwnLog.log(this, "Hold-anywhere menu", "Overlay window failed: " + strSubstring);
            hideOverlay();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showOverlay$2(OverlayRoot overlayRoot, boolean z, float f, float f2) {
        if (this.menu == null || this.overlayRoot != overlayRoot) {
            return;
        }
        if (z) {
            this.menu.showAtHeld(f, f2);
        } else {
            this.menu.showAt(f, f2);
        }
        if (this.gripOpenedOverlay) {
            this.gripOpenPending = false;
        }
    }

    private void addSlideStrip() {
        if (this.slideStrip != null || this.windowManager == null) {
            return;
        }
        try {
            View view = new View(this);
            int dimensionPixelSize = 0;
            view.setBackgroundColor(0);
            view.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda8
                @Override // android.view.View.OnTouchListener
                public final boolean onTouch(View view2, MotionEvent motionEvent) {
                    return OverlayRingService.this.lambda$addSlideStrip$4(view2, motionEvent);
                }
            });
            try {
                int identifier = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
                if (identifier > 0) {
                    dimensionPixelSize = getResources().getDimensionPixelSize(identifier);
                }
            } catch (Exception e) {
            }
            WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(-1, Ui.dp(this, 56.0f) + dimensionPixelSize, 2038, 264, -3);
            layoutParams.gravity = 80;
            this.windowManager.addView(view, layoutParams);
            this.slideStrip = view;
        } catch (Exception e2) {
            lastShowError = "Slide strip: " + e2.getClass().getSimpleName();
            OwnLog.log(this, "Hold-anywhere menu", "Slide strip failed: " + e2.getClass().getSimpleName());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$addSlideStrip$4(View view, MotionEvent motionEvent) {
        switch (motionEvent.getActionMasked()) {
            case 0:
                final float rawX = motionEvent.getRawX();
                final float rawY = motionEvent.getRawY();
                this.stripDownX = rawX;
                this.stripDownY = rawY;
                this.stripForwarding = false;
                this.stripLongPress = new Runnable() { // from class: app.control.launcher.OverlayRingService$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        OverlayRingService.this.lambda$addSlideStrip$3(rawX, rawY);
                    }
                };
                this.stripHandler.postDelayed(this.stripLongPress, 450L);
                break;
            case 1:
            case 3:
                if (this.stripLongPress != null) {
                    this.stripHandler.removeCallbacks(this.stripLongPress);
                    this.stripLongPress = null;
                }
                if (this.stripForwarding) {
                    this.stripForwarding = false;
                    forwardToMenu(motionEvent);
                    if (this.overlayRoot != null) {
                        removeSlideStrip();
                    }
                }
                break;
            case 2:
                if (this.stripForwarding) {
                    forwardToMenu(motionEvent);
                } else if (this.stripLongPress != null) {
                    float rawX2 = motionEvent.getRawX() - this.stripDownX;
                    float rawY2 = motionEvent.getRawY() - this.stripDownY;
                    if (Math.abs(rawX2) > Ui.dp(this, 36.0f) || Math.abs(rawY2) > Ui.dp(this, 36.0f)) {
                        this.stripHandler.removeCallbacks(this.stripLongPress);
                        this.stripLongPress = null;
                    }
                }
                break;
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addSlideStrip$3(float f, float f2) {
        this.stripLongPress = null;
        this.stripForwarding = true;
        onHoldDetected(f, f2, true);
        if (this.overlayRoot == null) {
            this.stripForwarding = false;
        }
    }

    private void forwardToMenu(MotionEvent motionEvent) {
        if (this.menu == null) {
            return;
        }
        MotionEvent motionEventObtain = MotionEvent.obtain(motionEvent);
        motionEventObtain.setLocation(motionEvent.getRawX(), motionEvent.getRawY());
        this.menu.onMenuTouch(motionEventObtain);
        motionEventObtain.recycle();
    }

    private void removeSlideStrip() {
        if (this.stripLongPress != null) {
            this.stripHandler.removeCallbacks(this.stripLongPress);
            this.stripLongPress = null;
        }
        if (this.slideStrip != null && this.windowManager != null) {
            try {
                this.windowManager.removeView(this.slideStrip);
            } catch (Exception e) {
            }
        }
        this.slideStrip = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideOverlay() {
        this.gripOpenedOverlay = false;
        this.gripOpenPending = false;
        if (this.overlayRoot != null && this.windowManager != null) {
            try {
                this.windowManager.removeView(this.overlayRoot);
            } catch (Exception e) {
            }
        }
        if (this.menu != null) {
            this.menu.close();
            this.menu.releaseHost(this.overlayHostCloser);
        }
        if (this.searchBox != null) {
            this.searchBox.destroy();
            this.searchBox = null;
        }
        this.overlayRoot = null;
        this.menu = null;
        if (serviceAlive) {
            applyStripVisibility();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    final class OverlayRoot extends FrameLayout {
        OverlayRoot(Context context) {
            super(context);
            setFocusable(true);
            setFocusableInTouchMode(true);
        }

        @Override // android.view.ViewGroup, android.view.View
        public boolean dispatchKeyEvent(KeyEvent keyEvent) {
            if (RingVolumeKeys.dispatch(keyEvent, "overlay")) {
                return true;
            }
            if (keyEvent.getKeyCode() == 4) {
                if (keyEvent.getAction() != 1 || OverlayRingService.this.menu == null || OverlayRingService.this.menu.goBack()) {
                    return true;
                }
                OverlayRingService.this.hideOverlay();
                return true;
            }
            return super.dispatchKeyEvent(keyEvent);
        }

        @Override // android.view.View
        public boolean onTouchEvent(MotionEvent motionEvent) {
            if (motionEvent.getActionMasked() == 4) {
                OverlayRingService.this.hideOverlay();
                return true;
            }
            return super.onTouchEvent(motionEvent);
        }
    }

    private Notification buildNotification() {
        String str;
        String str2;
        NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Ring over apps", 1));
        }
        boolean z = false;
        PendingIntent activity = PendingIntent.getActivity(this, 0, new Intent(this, (Class<?>) MainActivity.class), 201326592);
        if (gripRingWanted(this) && overlayGranted(this)) {
            z = true;
        }
        boolean zSwitchOn = switchOn(this);
        if (z) {
            str = "Ring over apps is on";
        } else {
            str = "Hold-anywhere menu is on";
        }
        if (z && zSwitchOn) {
            str2 = "Grip the frame, or long-press the bottom strip, to open the ring.";
        } else if (z) {
            str2 = "Grip the frame in any app to open the ring.";
        } else {
            str2 = "Long-press the bottom strip to open the ring.";
        }
        return new Notification.Builder(this, CHANNEL_ID).setContentTitle(str).setContentText(str2).setSmallIcon(R.drawable.ic_notify_control).setColor(Ui.alertColor()).setContentIntent(activity).setOngoing(true).build();
    }

    private void updateNotification() {
        try {
            NotificationManager notificationManager = (NotificationManager) getSystemService("notification");
            if (notificationManager != null) {
                notificationManager.notify(5, buildNotification());
            }
        } catch (Exception e) {
        }
    }
}
