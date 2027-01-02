/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.WeakHashMap;
import org.apache.commons.compress.harmony.pack200.PackingOptions;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public class CircleMenuView extends View implements RingVolumeKeys.Handler {
    private static final int DIAL_ADD = 13;
    private static final int DIAL_CALL = 14;
    private static final int DIAL_DELETE = 0;
    public static final int ITEM_ACTIVITY = 4;
    public static final int ITEM_APPS = 3;
    public static final int ITEM_BROWSER = 1;
    public static final int ITEM_CAMERAS = 13;
    public static final int ITEM_CHAT = 12;
    public static final int ITEM_CONNECTIONS = 5;
    public static final int ITEM_CONTACTS = 10;
    public static final int ITEM_DIALER = 11;
    public static final int ITEM_FILES = 8;
    public static final int ITEM_HOME = 0;
    public static final int ITEM_MESSAGES = 9;
    public static final int ITEM_SEARCH = 14;
    public static final int ITEM_SEARCH_RESULTS = 14;
    public static final int ITEM_SETTINGS = 6;
    public static final int ITEM_WALKIE = 2;
    public static final int ITEM_WALLET = 7;
    private static final float LABEL_LEFT_PX = 100.0f;
    private static int openMenuCount;
    private static CircleMenuView shared;
    private static Runnable sharedHostCloser;
    private int activeLetter;
    private int appsMode;
    private final Paint arcPaint;
    private boolean backCandidate;
    private final Paint bitmapPaint;
    private Runnable centerAnim;
    private final Handler centerHandler;
    private final TextPaint centerLabel;
    private final TextPaint centerSub;
    private String customTitle;
    private float cx;
    private float cy;
    private boolean debugBadgeTap;
    private final List<DebugBadge> debugBadges;
    private final HashMap<String, int[]> debugStateCache;
    private volatile List<SystemContacts.Contact> dialContacts;
    private boolean dialContactsLoading;
    private boolean inCallView359;
    private boolean addCall359;
    private String inCallPhotoUri359;
    private android.graphics.drawable.Drawable inCallPhoto359;
    private final StringBuilder dialNumber;
    private final List<Integer> dividerCache;
    private final List<Hit> dividerHitPoolList;
    private final List<Hit> dividerHits;
    private List<RingItems.Item> dividerItems;
    private boolean downInSpinStrip;
    private boolean downInsideMenu;
    private double downOffset;
    private boolean downOnWheel;
    private long downTime;
    private float downX;
    private float downY;
    private boolean dragMode;
    private int droppedFrames;
    private boolean[] dupGlyphFlags;
    private List<RingItems.Item> dupGlyphItems;
    private final RingMath.Dwell dwell;
    private final Handler dwellHandler;
    private final Runnable dwellTick;
    private boolean dwellTicking;
    private final HashMap<String, String> ellipsizeCache;
    private final Paint fill;
    private boolean fingerDown;
    private String flipOrigPkg;
    private long flipStart;
    private boolean flipToDebuggable;
    private float[] frameAngles;
    private int frameCount;
    private float[] frameDepths;
    private double frameIntervalEmaMs;
    private double frameMsEma;
    private double frameMsWorst;
    private int[] frameOrder;
    private final RingMath.Gesture gesture;
    private final List<Hit> hits;
    private final WeakHashMap<Drawable, Bitmap> iconBitmaps;
    private boolean indexDragging;
    private String inspectorLabel;
    private String inspectorLockKey;
    private boolean inspectorMode;
    private String inspectorPkg;
    private int inspectorTaskId;
    private List<RingItems.Item> items;
    private boolean itemsLoading;
    private KeyboardGate keyboardGate;
    private final TextPaint label;
    private int lastDrawnPucks;
    private long lastFrameNano;
    private long lastSearchActivityPing;
    private int lastStripTapIcon;
    private int lastStripTapParent;
    private long lastStripTapUpTime;
    private int lastTotalPucks;
    private float lastX;
    private float lastY;
    private boolean lcdTapCandidate;
    private final int[] letterFirst;
    private boolean letterIndexVisible;
    private Listener listener;
    private final Paint numberPaint;
    private boolean open;
    private OpenChangeListener openChangeListener;
    private String optionsChannelId;
    private String optionsContactKey;
    private SystemContacts.Details optionsDetails;
    private int optionsParent;
    private boolean outsideTouchDismisses;
    private int parent;
    private boolean pttHeld;
    private long pulseAllowedAt;
    private boolean pulseAllowedCache;
    private final Choreographer.FrameCallback pulseFrame;
    private long pulseLastFrame;
    private long pulseLastInvalidate324;
    private boolean pulseRunning;
    private final RectF scratchRect;
    private final Paint scrimPaint;
    private Runnable searchActivityListener;
    private SearchExitListener searchExitListener;
    private List<RingItems.Item> searchItemsBeforeOptions;
    private String searchTitleBeforeOptions;
    private boolean slideFired;
    private RingItems.Source source;
    private final RingMath.Spin spin;
    private boolean spinActive;
    private final Choreographer.FrameCallback spinFrame;
    private List<RingItems.Item> stripCatItems;
    private final List<String> stripCatLabels;
    private final List<int[]> stripCats;
    private int stripSelectedIcon;
    private int stripSelectedParent;
    private final Paint stroke;
    private int submenuIconCandidate;
    private TiltRing.Controller tiltController;
    private int tiltLastFront;
    private boolean tiltMoving;
    private int volumeDir;
    private long volumeDownAt;
    private final Handler volumeHandler;
    private final Runnable volumeRepeat;
    private WalkieHost walkieHost;
    private boolean walkieSubmenu381;
    private int walkieSubmenuEncoded381;
    // 3.382 walkie channel lock swipe tracking.
    private boolean lockCrossedFront382;
    private static final int[] GLYPHS = {0, 1, 2, 3, 5, 7, 24, 15, 6, 14, 17, 18, 19, 20};
    private static final String[] LABELS = {"Home", "Browser", "Walkie", "Apps", "Activity", "Connections", "Location", "Camera", "Settings", "Wallet", "Files", "Messages", "Contacts", "Dialer"};
    private static volatile String perfSnapshot = "no frames yet";
    private static boolean mainRingBreadcrumb326;
    private static final char[] DIAL_KEYS = {'1', '2', '3', '4', '5', '6', '7', '8', '9', '*', '0', '#'};
    private static final String[] DIAL_LETTERS = {"", "ABC", "DEF", "GHI", "JKL", "MNO", "PQRS", "TUV", "WXYZ", "", "+", ""};

    public interface KeyboardGate {
        void hideKeyboard();

        boolean keyboardUp();
    }

    public interface Listener {
        void onChoose(int i);

        void onDismiss();
    }

    public interface OpenChangeListener {
        void onOpenChange(boolean z);
    }

    public interface SearchExitListener {
        void onSearchSwipeUp();
    }

    public interface WalkieHost {
        int currentChannel();

        boolean isTalking();

        String lcdBadgeLine();

        String lcdModeLine();

        String lcdRoadLine();

        boolean lcdTickerScroll();

        String lcdTickerText();

        void pttDown();

        void pttUp();

        void setRingActive(boolean z);

        void showChannelSettings(int i);

        java.util.List<RingItems.Item> channelSubmenuItems381(int i);

        void tune(int i);
    }

    private void chooseGuarded(int i) {
        try {
            choose(i);
        } catch (Throwable th) {
            this.inspectorMode = false;
            this.inspectorPkg = null;
            this.inspectorLabel = null;
            InspectorGuard.onFailure(getContext(), "Menu action", th);
            invalidate();
        }
    }

    private boolean openContactOptionsGuarded() {
        try {
            return openContactOptions();
        } catch (Throwable th) {
            this.optionsParent = -1;
            InspectorGuard.onFailure(getContext(), "Options menu", th);
            invalidate();
            return false;
        }
    }

    private boolean openContactOptionsGuarded(int i) {
        try {
            return openContactOptions(i);
        } catch (Throwable th) {
            this.optionsParent = -1;
            InspectorGuard.onFailure(getContext(), "Options menu", th);
            invalidate();
            return false;
        }
    }

    private boolean openInspectorMenuGuarded() {
        try {
            return openInspectorMenu();
        } catch (Throwable th) {
            this.inspectorMode = false;
            this.inspectorPkg = null;
            this.inspectorLabel = null;
            this.inspectorLockKey = null;
            this.inspectorTaskId = -1;
            InspectorGuard.onFailure(getContext(), "Inspector menu", th);
            invalidate();
            return false;
        }
    }

    private void tuneFrontChannel() {
        // 3.382: locked channel cannot retune.
        int locked382 = walkieLocked382();
        if (locked382 != 0) {
            int fi382 = frontIndex();
            if (fi382 >= 0 && this.items != null
                    && fi382 < this.items.size()
                    && this.items.get(fi382).action != null
                    && this.items.get(fi382)
                            .action.number
                            != locked382) {
                snapToLocked382();
                return;
            }
        }
        int iFrontIndex;
        if (this.items != null && (iFrontIndex = frontIndex()) >= 0 && iFrontIndex < this.items.size()) {
            RingItems.Action action = this.items.get(iFrontIndex).action;
            if (action != null) {
                int i = action.number;
                WalkieHost walkieHost = this.walkieHost;
                if (walkieHost != null) {
                    if (PrivateWalkie271.shouldTune(getContext(), i, walkieHost.currentChannel())) {
                        this.walkieHost.tune(i);
                    }
                }
            }
            invalidate();
        }
    }

    private float wheelScale() {
        float f;
        if (longListCompact()) {
            f = 2.0f;
        } else {
            f = this.parent == 3 ? 3.0f : 1.5f;
        }
        return RingScale.apply(getContext(), f);
    }

    public void showSettingsRing() {
        SettingsRing.openRing(getContext());
    }

    private static String parentLabel(int i) {
        if (i >= 0 && i < 12) {
            if (i >= 6) {
                if (Modules.locationOnCached()) {
                    i++;
                }
                if (Modules.cameraOnCached()) {
                    i++;
                }
            }
            return LABELS[i];
        }
        if (i == 12) {
            return "Chat";
        }
        if (i == 13) {
            return "Cameras";
        }
        if (i == 14) {
            return "Search";
        }
        return i == 15 ? "Camera" : "Menu";
    }

    public static boolean isAnyMenuOpen() {
        return openMenuCount > 0;
    }

    public static CircleMenuView shared(Context context) {
        if (shared == null) {
            shared = new CircleMenuView(context.getApplicationContext());
        }
        return shared;
    }

    public static void closeShared() {
        if (shared != null) {
            shared.close();
        }
    }

    public void attachTo(ViewGroup viewGroup, Runnable runnable) {
        if (getParent() == viewGroup && sharedHostCloser == runnable) {
            return;
        }
        if (sharedHostCloser != null && sharedHostCloser != runnable) {
            Runnable runnable2 = sharedHostCloser;
            sharedHostCloser = null;
            runnable2.run();
        }
        close();
        this.openChangeListener = null;
        this.searchExitListener = null;
        this.keyboardGate = null;
        this.searchActivityListener = null;
        cancelCenterAnim();
        ViewParent parent = getParent();
        if (parent instanceof ViewGroup) {
            ((ViewGroup) parent).removeView(this);
        }
        setPadding(0, 0, 0, 0);
        // 3.324: no system focus-highlight
        // rounded rectangle over the ring.
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            setDefaultFocusHighlightEnabled(false);
        }
        viewGroup.addView(this, new FrameLayout.LayoutParams(-1, -1));
        sharedHostCloser = runnable;
    }

    public void releaseHost(Runnable runnable) {
        if (sharedHostCloser == runnable) {
            sharedHostCloser = null;
        }
    }

    public boolean hostedBy(ViewGroup viewGroup) {
        return getParent() == viewGroup;
    }

    private static class Hit {
        float depth;
        int index;
        RectF rect;

        private Hit() {
        }
    }

    private static final class DebugBadge {
        String origPkg;
        final RectF rect;
        int state;

        private DebugBadge() {
            this.rect = new RectF();
        }
    }

    private ApplicationInfo appInfoAny(String str) {
        try {
            return getContext().getPackageManager().getApplicationInfo(str, 8192);
        } catch (Exception e) {
            return null;
        }
    }

    private boolean pkgActive(String str, ApplicationInfo applicationInfo) {
        if (applicationInfo == null || !applicationInfo.enabled) {
            return false;
        }
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getContext().getSystemService("device_policy");
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(getContext().getPackageName()) && devicePolicyManager.isApplicationHidden(AdminControl.component(getContext()), str)) {
                return false;
            }
        } catch (Exception e) {
        }
        return (applicationInfo.flags & 1073741824) == 0;
    }

    private boolean repackFileExists(String str) {
        try {
            return new File(new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Control Repack"), str).exists();
        } catch (Exception e) {
            return false;
        }
    }

    private int debugStateFor(String str) {
        boolean z;
        int i = 0;
        if (str == null) {
            return 0;
        }
        String strSubstring = str.endsWith(".clone") ? str.substring(0, str.length() - 6) : str;
        long jUptimeMillis = SystemClock.uptimeMillis();
        int[] iArr = this.debugStateCache.get(str);
        int i2 = 1;
        if (iArr != null && jUptimeMillis - ((long) iArr[1]) < NotifyPolicy.TALKING_REFRESH_MS) {
            return iArr[0];
        }
        ApplicationInfo applicationInfoAppInfoAny = appInfoAny(strSubstring + ".clone");
        if (applicationInfoAppInfoAny == null || (applicationInfoAppInfoAny.flags & 2) == 0) {
            z = false;
        } else {
            z = true;
        }
        if (z) {
            boolean zPkgActive = pkgActive(strSubstring, appInfoAny(strSubstring));
            boolean zPkgActive2 = pkgActive(strSubstring + ".clone", applicationInfoAppInfoAny);
            if (zPkgActive2 && !zPkgActive) {
                i2 = 2;
            }
            i = (str.endsWith(".clone") && zPkgActive2) ? 2 : i2;
        } else {
            ApplicationInfo applicationInfoAppInfoAny2 = appInfoAny(strSubstring);
            if (applicationInfoAppInfoAny2 == null || (applicationInfoAppInfoAny2.flags & 2) == 0) {
                i2 = 0;
            }
            boolean zRepackFileExists = repackFileExists(strSubstring + "-original-backup.apk");
            boolean zRepackFileExists2 = repackFileExists(strSubstring + "-modified.apk");
            if (i2 != 0 && (zRepackFileExists || zRepackFileExists2)) {
                i = 3;
            } else if (i2 == 0 && applicationInfoAppInfoAny2 != null && zRepackFileExists && zRepackFileExists2) {
                i = 4;
            }
        }
        this.debugStateCache.put(str, new int[]{i, (int) jUptimeMillis});
        return i;
    }

    private void toggleDebugCopy(DebugBadge debugBadge) {
        String str;
        if (DebugBadgeFix.handleBadge(this, debugBadge.origPkg, debugBadge.state)) {
            return;
        }
        final String str2 = debugBadge.origPkg;
        this.flipOrigPkg = str2;
        this.flipStart = SystemClock.uptimeMillis();
        this.flipToDebuggable = debugBadge.state == 1 || debugBadge.state == 4;
        startPulse();
        invalidate();
        if (debugBadge.state >= 3) {
            try {
                Context context = getContext();
                close();
                context.startActivity(ResourceEditorActivity.intent(context, str2, str2));
                if (debugBadge.state == 3) {
                    str = "Debuggable copy active — Repackage → Restore original from backup";
                } else {
                    str = "Original active — Repackage → Backup + swap install";
                }
                Toast.makeText(context, str, 1).show();
                return;
            } catch (Exception e) {
                Toast.makeText(getContext(), "Open decompiler failed: " + e.getMessage(), 1).show();
                return;
            }
        }
        final boolean z = debugBadge.state == 1;
        Toast.makeText(getContext(), z ? "Switching to debuggable…" : "Switching to original…", 0).show();
        new Thread(new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                CircleMenuView.this.lambda$toggleDebugCopy$1(str2, z);
            }
        }, "control-debug-toggle").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleDebugCopy$1(String str, boolean z) {
        String str2;
        try {
            setPkgEnabled(str, !z);
            setPkgEnabled(str + ".clone", z);
            if (z) {
                str2 = "Debuggable copy active (original disabled)";
            } else {
                str2 = "Original active (debuggable disabled)";
            }
        } catch (Exception e) {
            str2 = "Switch failed: " + e.getMessage();
        }
        this.debugStateCache.remove(str);
        final String strResult = str2;
        post(new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                CircleMenuView.this.lambda$toggleDebugCopy$0(strResult);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleDebugCopy$0(String str) {
        Toast.makeText(getContext(), str, 1).show();
        invalidate();
    }

    private void setPkgEnabled(String str, boolean z) throws Exception {
        if (z || !SuspendRecovery281.isProtected289(str)) {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getContext().getSystemService("device_policy");
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(getContext().getPackageName())) {
                devicePolicyManager.setApplicationHidden(AdminControl.component(getContext()), str, !z);
                devicePolicyManager.setPackagesSuspended(AdminControl.component(getContext()), new String[]{str}, !z);
            } else {
                ShellBridgeClient.Response appEnabled = ShellBridgeClient.setAppEnabled(getContext(), str, z);
                if (!appEnabled.ok) {
                    throw new Exception(appEnabled.error);
                }
            }
        }
    }

    public static String perfSnapshot() {
        return perfSnapshot;
    }

    private boolean pulseAllowed() {
        long jUptimeMillis = SystemClock.uptimeMillis();
        if (jUptimeMillis - this.pulseAllowedAt < 1000 && this.pulseAllowedAt != 0) {
            return this.pulseAllowedCache;
        }
        this.pulseAllowedAt = jUptimeMillis;
        if (PowerSaver.isActive(getContext())) {
            this.pulseAllowedCache = false;
            return false;
        }
        try {
            this.pulseAllowedCache = Settings.Global.getFloat(getContext().getContentResolver(), "animator_duration_scale", 1.0f) > SkyCycle.ICE_SOLID_C;
        } catch (Throwable th) {
            this.pulseAllowedCache = true;
        }
        return this.pulseAllowedCache;
    }

    private void startPulse() {
        if (this.pulseRunning || !pulseAllowed()) {
            return;
        }
        this.pulseRunning = true;
        this.pulseLastFrame = 0L;
        Choreographer.getInstance().postFrameCallback(this.pulseFrame);
    }

    private void stopPulse() {
        this.pulseRunning = false;
        Choreographer.getInstance().removeFrameCallback(this.pulseFrame);
    }

    private float pulsePhase() {
        if (pulseAllowed()) {
            return (float) (0.5d - (Math.cos(((((this.pulseLastFrame > 0 ? this.pulseLastFrame : SystemClock.uptimeMillis()) % 1600) / 1600.0d) * 3.141592653589793d) * 2.0d) * 0.5d));
        }
        return 0.5f;
    }

    public CircleMenuView(Context context) {
        super(context);
        this.fill = new Paint(1);
        this.stroke = new Paint(1);
        this.label = new TextPaint(1);
        this.centerLabel = new TextPaint(1);
        this.centerSub = new TextPaint(1);
        this.arcPaint = new Paint(1);
        this.numberPaint = new Paint(1);
        this.hits = new ArrayList();
        this.dividerHits = new ArrayList();
        this.debugBadges = new ArrayList();
        this.debugStateCache = new HashMap<>();
        this.frameDepths = new float[0];
        this.frameAngles = new float[0];
        this.frameOrder = new int[0];
        this.iconBitmaps = new WeakHashMap<>();
        this.bitmapPaint = new Paint(2);
        this.scrimPaint = new Paint();
        this.scratchRect = new RectF();
        this.ellipsizeCache = new HashMap<>();
        this.dupGlyphFlags = new boolean[0];
        this.stripCats = new ArrayList();
        this.stripCatLabels = new ArrayList();
        this.dividerCache = new ArrayList();
        this.spin = new RingMath.Spin();
        this.tiltLastFront = -1;
        this.spinFrame = new Choreographer.FrameCallback() { // from class: app.control.launcher.CircleMenuView.1
            @Override // android.view.Choreographer.FrameCallback
            public void doFrame(long j) {
                if (CircleMenuView.this.open) {
                    boolean zStep = CircleMenuView.this.spin.step(j / PackingOptions.SEGMENT_LIMIT);
                    CircleMenuView.this.invalidate();
                    if (zStep) {
                        Choreographer.getInstance().postFrameCallback(this);
                    } else {
                        CircleMenuView.this.tick();
                    }
                }
            }
        };
        this.pulseFrame = new Choreographer.FrameCallback() { // from class: app.control.launcher.CircleMenuView.2
            @Override // android.view.Choreographer.FrameCallback
            public void doFrame(long j) {
                if (!CircleMenuView.this.open || !CircleMenuView.this.pulseRunning) {
                    return;
                }
                CircleMenuView.this.pulseLastFrame = j / PackingOptions.SEGMENT_LIMIT;
                // 3.324: settled ring pulse redraws
                // at ~30fps, not every vsync (spin/
                // finger roads invalidate themselves).
                // 3.337: while Wiggle runs, the
                // settled interval follows the
                // rate slider (10-100fps) so
                // steps are not skipped by the
                // 33ms cap; the display refresh
                // rate still caps visible steps
                // (Choreographer vsync).
                long interval337 = 33L;
                try {
                    if (!IconPacks.WIGGLE_OFF.equals(
                            IconPacks.wiggleMode335(
                                    CircleMenuView.this
                                            .getContext()))) {
                        interval337 = Math.max(10L,
                                Math.min(33L,
                                        Math.round(1000.0
                                                / IconPacks
                                                        .wiggleRateFpsFloat337(
                                                                CircleMenuView.this
                                                                        .getContext()))));
                    }
                } catch (Throwable ignored) {
                }
                if (!CircleMenuView.this.fingerDown && CircleMenuView.this.spin.isSettled()
                        && CircleMenuView.this.pulseLastFrame
                                - CircleMenuView.this.pulseLastInvalidate324 >= interval337) {
                    CircleMenuView.this.pulseLastInvalidate324 =
                            CircleMenuView.this.pulseLastFrame;
                    CircleMenuView.this.invalidate();
                }
                Choreographer.getInstance().postFrameCallback(this);
            }
        };
        this.pulseAllowedCache = true;
        this.parent = -1;
        this.appsMode = 0;
        this.letterFirst = new int[26];
        this.activeLetter = -1;
        this.submenuIconCandidate = -1;
        this.stripSelectedIcon = -1;
        this.stripSelectedParent = PKIFailureInfo.systemUnavail;
        this.lastStripTapIcon = -1;
        this.lastStripTapParent = PKIFailureInfo.systemUnavail;
        this.inspectorTaskId = -1;
        this.optionsParent = -1;
        this.dialNumber = new StringBuilder();
        this.dwell = new RingMath.Dwell(1000L, 12.0f);
        this.dwellHandler = new Handler(Looper.getMainLooper());
        this.dwellTick = new Runnable() { // from class: app.control.launcher.CircleMenuView.3
            @Override // java.lang.Runnable
            public void run() {
                CircleMenuView.this.dwellTicking = false;
                if (!CircleMenuView.this.open || CircleMenuView.this.parent >= 0 || !CircleMenuView.this.fingerDown) {
                    return;
                }
                if (CircleMenuView.this.dwell.update(CircleMenuView.this.lastX, CircleMenuView.this.lastY, SystemClock.uptimeMillis())) {
                    int iFrontIndex = CircleMenuView.this.frontIndex();
                    if (iFrontIndex >= 0) {
                        RingZoom.openMainSubRing287(CircleMenuView.this, iFrontIndex);
                        return;
                    }
                    return;
                }
                if (CircleMenuView.this.dwell.isTracking()) {
                    CircleMenuView.this.dwellTicking = true;
                    CircleMenuView.this.dwellHandler.postDelayed(this, 50L);
                    CircleMenuView.this.invalidate();
                }
            }
        };
        this.centerHandler = new Handler(Looper.getMainLooper());
        this.volumeHandler = new Handler(Looper.getMainLooper());
        this.volumeRepeat = new Runnable() { // from class: app.control.launcher.CircleMenuView.4
            @Override // java.lang.Runnable
            public void run() {
                long j;
                if (CircleMenuView.this.volumeDir == 0 || !CircleMenuView.this.open) {
                    return;
                }
                // 3.335: Camera/Location volume
                // roads step themselves; the
                // generic repeat must not also
                // step (double rotation), but
                // volumeDir stays set so tilt
                // stays overridden while held.
                if (RingZoom.cameraMenuActive297() || LocationMenu305.active305()) {
                    CircleMenuView.this.volumeHandler.postDelayed(this, 120L);
                    return;
                }
                CircleMenuView.this.stepVolume(CircleMenuView.this.volumeDir);
                long jUptimeMillis = SystemClock.uptimeMillis() - CircleMenuView.this.volumeDownAt;
                if (jUptimeMillis < 600) {
                    j = 320;
                } else if (jUptimeMillis < WalkieMode.TEXT_MIN_RTT_MS) {
                    j = 200;
                } else if (jUptimeMillis < CamProxy.ANNOUNCE_INTERVAL_MS) {
                    j = 120;
                } else {
                    j = jUptimeMillis < 3200 ? 70L : 40L;
                }
                CircleMenuView.this.volumeHandler.postDelayed(this, j);
            }
        };
        this.dividerHitPoolList = new ArrayList();
        IconPacks.init(context);
        this.gesture = new RingMath.Gesture(Ui.dp(context, 12.0f));
        setLayerType(2, null);
        this.scrimPaint.setColor(Color.argb(255, 0, 0, 0));
        this.scrimPaint.setStyle(Paint.Style.FILL);
        this.fill.setStyle(Paint.Style.FILL);
        this.stroke.setStyle(Paint.Style.STROKE);
        this.stroke.setStrokeCap(Paint.Cap.ROUND);
        this.stroke.setStrokeJoin(Paint.Join.ROUND);
        this.label.setTextAlign(Paint.Align.CENTER);
        this.label.setTypeface(Typeface.MONOSPACE);
        this.centerLabel.setTypeface(Typeface.MONOSPACE);
        this.centerLabel.setTextAlign(Paint.Align.CENTER);
        this.centerSub.setTypeface(Typeface.MONOSPACE);
        this.centerSub.setTextAlign(Paint.Align.CENTER);
        this.arcPaint.setStyle(Paint.Style.STROKE);
        this.arcPaint.setStrokeCap(Paint.Cap.ROUND);
        this.numberPaint.setTextAlign(Paint.Align.CENTER);
        this.numberPaint.setTypeface(Typeface.MONOSPACE);
        setVisibility(0);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setOpenChangeListener(OpenChangeListener openChangeListener) {
        this.openChangeListener = openChangeListener;
    }

    public void setSearchExitListener(SearchExitListener searchExitListener) {
        this.searchExitListener = searchExitListener;
    }

    public void setKeyboardGate(KeyboardGate keyboardGate) {
        this.keyboardGate = keyboardGate;
    }

    public void setSearchActivityListener(Runnable runnable) {
        this.searchActivityListener = runnable;
    }

    private void cancelCenterAnim() {
        if (this.centerAnim != null) {
            this.centerAnim.run();
            this.centerAnim = null;
        }
    }

    public void centerRing() {
        if (this.open) {
            cancelCenterAnim();
            final float f = this.cx;
            final float f2 = this.cy;
            final float fClampCenter = RingMath.clampCenter(boundsWidth() / 2.0f, reachX(), boundsWidth());
            final float fClampWheelY = clampWheelY(boundsHeight() / 2.0f);
            final long[] jArr = {0};
            final Choreographer.FrameCallback[] frameCallbackArr = new Choreographer.FrameCallback[1];
            frameCallbackArr[0] = new Choreographer.FrameCallback() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda2
                @Override // android.view.Choreographer.FrameCallback
                public final void doFrame(long j) {
                    CircleMenuView.this.lambda$centerRing$2(jArr, f, fClampCenter, f2, fClampWheelY, frameCallbackArr, j);
                }
            };
            this.centerAnim = new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    Choreographer.getInstance().removeFrameCallback(frameCallbackArr[0]);
                }
            };
            Choreographer.getInstance().postFrameCallback(frameCallbackArr[0]);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$centerRing$2(long[] jArr, float f, float f2, float f3, float f4, Choreographer.FrameCallback[] frameCallbackArr, long j) {
        if (!this.open) {
            this.centerAnim = null;
            return;
        }
        long j2 = j / PackingOptions.SEGMENT_LIMIT;
        if (jArr[0] == 0) {
            jArr[0] = j2;
        }
        float fMin = Math.min(1.0f, (j2 - jArr[0]) / 320.0f);
        float f5 = 1.0f - fMin;
        float f6 = 1.0f - (f5 * f5);
        this.cx = f + ((f2 - f) * f6);
        this.cy = f3 + ((f4 - f3) * f6);
        invalidate();
        if (fMin < 1.0f) {
            Choreographer.getInstance().postFrameCallback(frameCallbackArr[0]);
        } else {
            this.centerAnim = null;
        }
    }

    private boolean hideKeyboardInsteadOfDismiss() {
        if (this.keyboardGate != null && this.keyboardGate.keyboardUp()) {
            try {
                this.keyboardGate.hideKeyboard();
                return true;
            } catch (Throwable th) {
                return true;
            }
        }
        return false;
    }

    public void exitSearchBySwipeUp() {
        if (this.searchExitListener != null) {
            try {
                this.searchExitListener.onSearchSwipeUp();
                return;
            } catch (Throwable th) {
                exitSearchRingToMain();
                return;
            }
        }
        exitSearchRingToMain();
    }

    private void fireOpenChange(boolean z) {
        if (this.openChangeListener != null) {
            try {
                this.openChangeListener.onOpenChange(z);
            } catch (Throwable th) {
            }
        }
    }

    public void setSource(RingItems.Source source) {
        this.source = source;
    }

    public void setOutsideTouchDismisses(boolean z) {
        this.outsideTouchDismisses = z;
    }

    public void setWalkieHost(WalkieHost walkieHost) {
        this.walkieHost = walkieHost;
    }

    private boolean walkieMode() {
        return this.parent == 2 && this.walkieHost != null;
    }

    /** 3.382: locked encoded channel in the
     *  channel ring (not submenu), else 0. */
    private int walkieLocked382() {
        if (!walkieMode() || this.walkieSubmenu381) {
            return 0;
        }
        return WalkieLock382.lockedEncoded(
                getContext());
    }

    private int walkieIndexOfEncoded382(int enc) {
        if (this.items == null) return -1;
        for (int i = 0; i < this.items.size(); i++) {
            RingItems.Item it = this.items.get(i);
            if (it.action != null
                    && it.action.number == enc) {
                return i;
            }
        }
        return -1;
    }

    /** Snap front back to the locked channel. */
    private void snapToLocked382() {
        int enc = walkieLocked382();
        int idx = walkieIndexOfEncoded382(enc);
        if (idx >= 0) {
            this.spin.setOffset(idx);
        }
        invalidate();
    }

    private boolean frontRect382(
            android.graphics.RectF out) {
        int fi = frontIndex();
        if (fi < 0) return false;
        for (Hit h : this.hits) {
            if (h.index == fi) {
                out.set(h.rect);
                float pad = Ui.dp(getContext(), 18.0f);
                out.inset(-pad, -pad);
                return true;
            }
        }
        return false;
    }

    private void toggleWalkieLock382() {
        int fi = frontIndex();
        if (fi < 0 || this.items == null
                || fi >= this.items.size()) {
            return;
        }
        RingItems.Item item = this.items.get(fi);
        if (item.divider || item.action == null
                || item.action.number == 0) {
            return;
        }
        int enc = item.action.number;
        tuneFrontChannel();
        int now = WalkieLock382.toggle(
                getContext(), enc);
        int slot = PrivateWalkie271.decodeSlot(enc);
        Toast.makeText(getContext(),
                now != 0
                        ? "\uD83D\uDD12 Locked to channel "
                                + slot
                                + " — swipe number to unlock"
                        : "Unlocked channel " + slot,
                Toast.LENGTH_SHORT).show();
        this.spin.setOffset(fi);
        invalidate();
    }

    private boolean dialerMode() {
        return this.parent == 11;
    }

    private void leaveWalkieMode() {
        if (walkieMode()) {
            if (this.pttHeld) {
                this.pttHeld = false;
                this.walkieHost.pttUp();
            }
            this.walkieHost.setRingActive(false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void stepVolume(int i) {
        int iItemCount = itemCount();
        if (iItemCount <= 0) {
            return;
        }
        spinTo((((frontIndex() + i) % iItemCount) + iItemCount) % iItemCount, SystemClock.uptimeMillis());
    }

    @Override // app.control.launcher.RingVolumeKeys.Handler
    public boolean handleVolumeKey(int i, int i2, int i3) {
        if (!this.open) {
            return false;
        }
        // 3.382: locked walkie channel: volume
        // keys adjust media volume, never tune.
        // Submenu volume rotation still works.
        if (walkieLocked382() != 0) {
            return false;
        }
        int i4 = i == 24 ? 1 : i == 25 ? -1 : 0;
        if (i4 == 0) {
            return false;
        }
        // 3.335 (Tim): volume override is
        // absolute on EVERY road (main,
        // submenu, Walkie tune, Camera
        // down-rotate/up-shutter, Location
        // down-rotate/up-activate, volume-
        // ring pref off). Press/hold/repeat:
        // volumeDir set + tilt paused, so
        // tilt cannot rotate or fight.
        // Release: tilt re-baselines from
        // the current hold, resumes at zero
        // speed, no jump.
        boolean changed335 = false;
        if (i2 == 0) {
            if (this.volumeDir != i4) {
                this.volumeDir = i4;
                this.volumeDownAt = SystemClock.uptimeMillis();
                changed335 = true;
            }
            this.tiltMoving = false;
            pauseTilt();
        } else if (i2 == 1 && this.volumeDir != 0) {
            this.volumeDir = 0;
            this.volumeHandler.removeCallbacks(this.volumeRepeat);
            // 3.336: always resume tilt on
            // volume release (finger-down gate
            // in onTilt still applies); a
            // missed resume left tilt dead.
            if (this.tiltController != null) {
                this.tiltController.rebaseline335();
            }
        }
        // 3.323 parity hooks before volume-ring pref gate.
        if (RingZoom.cameraMenuActive297()) {
            return RingZoom.cameraVolume298(this, i, i2, i3);
        }
        if (LocationMenu305.active305()) {
            return LocationMenu305.handleVolume305(this, i, i2, i3);
        }
        if (!Prefs.get(getContext()).getBoolean(Prefs.KEY_VOLUME_RING_ON, true)) {
            return false;
        }
        if (i2 == 0 && (i3 == 0 || changed335)) {
            stepVolume(i4);
            this.volumeHandler.removeCallbacks(this.volumeRepeat);
            this.volumeHandler.postDelayed(this.volumeRepeat, 420L);
        }
        return true;
    }

    static String volumeOverrideMarker335() {
        return "volume-override-tilt-3.335 wiggle-in-ring-3.336 tilt-resume-3.336 wiggle-selected-only-3.337";
    }

    public boolean isOpen() {
        return this.open;
    }

    public boolean isInSubRing() {
        return this.open && this.parent >= 0;
    }

    public boolean gripReleaseSelect() {
        return selectFrontItem();
    }

    private boolean selectFrontItem() {
        int iFrontIndex;
        if (!this.open || (iFrontIndex = frontIndex()) < 0) {
            return false;
        }
        if (this.parent < 0 && iFrontIndex == 0) {
            close();
            if (this.listener != null) {
                this.listener.onDismiss();
            }
            return true;
        }
        stopSpinTick();
        this.spin.setOffset(iFrontIndex);
        chooseGuarded(iFrontIndex);
        return true;
    }

    public void showAt(float f, float f2) {
        showInternal(f, f2, false);
    }

    public void showAtHeld(float f, float f2) {
        showInternal(f, f2, true);
    }

    public void showWalkieRing() {
        showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.42f, false);
        openSubRing(2);
    }

    public void showMainRing() {
        showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.42f, false);
    }

    /** 3.374 (Tim): back from stack/messages
     *  lands on main ring, Messages selected. */
    public void showMainRingMessagesSelected374() {
        showMainRing();
        for (int i = 0; i < LABELS.length; i++) {
            if ("Messages".equals(LABELS[i])) {
                this.spin.setOffset(i);
                break;
            }
        }
        invalidate();
        try {
            StartupGuard.breadcrumb(getContext(),
                    "messages-stack-ring-nobg-3.374"
                            + " back-messages-selected");
        } catch (Throwable ignored) {
        }
    }

    public void showAllAppsRing() {
        showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.42f, false);
        openSubRing(3);
        if (this.source != null) {
            this.appsMode = 2;
            this.items = this.source.appsItemsFor(this.appsMode);
            this.itemsLoading = this.items == null;
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            invalidate();
        }
        RingZoom.recalibrateRecents390(this,
                "all-apps");
    }

    public void showOpenAppsRing() {
        // 3.351 (Tim): leaving an app into
        // Open apps -- baseline due exit+1s,
        // position 20% (consumed by
        // RingZoom.onOpenSubRing parent 3).
        RingZoom.noteOpenAppsExit351();
        boolean z = false;
        showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.42f, false);
        openSubRing(3);
        if (this.source != null) {
            this.appsMode = 1;
            this.items = this.source.appsItemsFor(this.appsMode);
            if (this.items == null) {
                z = true;
            }
            this.itemsLoading = z;
            rebuildLetterIndex();
            // 3.338: All apps first (left),
            // current/most-recent open app
            // selected, red Close last (right).
            this.spin.setOffset(this.items != null && this.items.size() > 2 ? 1.0d : 0.0d);
            invalidate();
        }
        // 3.390: fresh pressure baseline every
        // recents open, every road.
        RingZoom.recalibrateRecents390(this,
                "open-apps");
    }

    public void showSearchRing(List<RingItems.Item> list, String str) {
        showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.42f, false);
        this.parent = 14;
        this.customTitle = str;
        this.inspectorMode = false;
        this.inspectorPkg = null;
        this.inspectorLabel = null;
        this.optionsParent = -1;
        this.optionsChannelId = null;
        this.items = list;
        this.itemsLoading = false;
        rebuildLetterIndex();
        this.spin.setOffset(0.0d);
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        invalidate();
    }

    public void exitSearchRingToMain() {
        if (isSearchRingOpen()) {
            showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.62f, false);
            invalidate();
        }
    }

    public boolean isSearchRingOpen() {
        return this.open && this.parent == 14;
    }

    public void updateSearchRing(List<RingItems.Item> list, String str) {
        if (isSearchRingOpen()) {
            if (this.optionsParent == 14) {
                this.searchItemsBeforeOptions = list;
                this.searchTitleBeforeOptions = str;
                return;
            }
            String strFrontLabel = frontLabel();
            this.customTitle = str;
            this.items = list;
            int i = 0;
            this.itemsLoading = false;
            rebuildLetterIndex();
            if (this.items != null) {
                for (int i2 = 0; i2 < this.items.size(); i2++) {
                    if (this.items.get(i2).label.equals(strFrontLabel)) {
                        i = i2;
                        break;
                    }
                }
            }
            this.spin.setOffset(i);
            invalidate();
        }
    }

    private void showInternal(float f, float f2, boolean z) {
        boolean z2;
        RingZoom.onRingOpen(this);
        RingPreload.warm(getContext());
        boolean z3 = this.open;
        this.cx = RingMath.clampCenter(f, reachX(), boundsWidth());
        this.cy = clampWheelY(f2);
        this.open = true;
        startPulse();
        this.volumeDir = 0;
        this.volumeHandler.removeCallbacks(this.volumeRepeat);
        RingVolumeKeys.register(this);
        this.dragMode = z;
        this.parent = -1;
        this.inspectorMode = false;
        this.inspectorPkg = null;
        this.inspectorLabel = null;
        this.items = null;
        this.itemsLoading = false;
        if (!mainRingBreadcrumb326) {
            mainRingBreadcrumb326 = true;
            StartupGuard.breadcrumb(getContext(),
                    "main-ring-repair-3.326 open parent=-1 items=null labels=14");
        }
        rebuildLetterIndex();
        this.spin.setOffset(0.0d);
        this.gesture.begin();
        this.backCandidate = false;
        this.spinActive = false;
        if (z) {
            long jUptimeMillis = SystemClock.uptimeMillis();
            this.fingerDown = true;
            this.downOnWheel = insideWheel(f, f2);
            this.downInSpinStrip = inBottomSpinStrip(f, f2);
            if (this.downOnWheel || this.downInSpinStrip) {
                z2 = true;
            } else {
                z2 = false;
            }
            this.downInsideMenu = z2;
            this.downX = f;
            this.downY = f2;
            this.lastX = f;
            this.lastY = f2;
            this.downOffset = this.spin.offset();
            this.downTime = jUptimeMillis;
            if (this.downInSpinStrip) {
                activateBottomSpin(f, jUptimeMillis);
            }
            if (this.parent < 0 && this.downOnWheel && !this.spinActive) {
                this.dwell.start(f, f2, jUptimeMillis);
                startDwellTick();
            } else {
                this.dwell.reset();
                stopDwellTick();
            }
        } else {
            this.fingerDown = false;
            this.downOnWheel = false;
            this.downInSpinStrip = false;
            this.dwell.reset();
            stopDwellTick();
        }
        stopSpinTick();
        setVisibility(0);
        if (!z3) {
            openMenuCount++;
        }
        fireOpenChange(true);
        startTilt();
        if (z) {
            pauseTilt();
        }
        invalidate();
    }

    private void startTilt() {
        if (this.tiltController == null) {
            this.tiltController = new TiltRing.Controller(getContext(), new TiltRing.Listener() { // from class: app.control.launcher.CircleMenuView.5
                @Override // app.control.launcher.TiltRing.Listener
                public void onTilt(double d, double d2) {
                    CircleMenuView.this.onTilt(d, d2);
                }
            });
        }
        this.tiltMoving = false;
        this.tiltLastFront = frontIndex();
        this.tiltController.start();
    }

    private void stopTilt() {
        this.tiltMoving = false;
        if (this.tiltController != null) {
            this.tiltController.stop();
        }
    }

    private void pauseTilt() {
        this.tiltMoving = false;
        if (this.tiltController != null) {
            this.tiltController.pause();
        }
    }

    private void resumeTilt() {
        if (this.open) {
            this.tiltLastFront = frontIndex();
            if (this.tiltController == null) {
                startTilt();
            } else {
                this.tiltController.resume();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onTilt(double d, double d2) {
        int iItemCount;
        // 3.333 (Tim): volume buttons and
        // touching the bottom slider override
        // tilt rotation while active; tilt
        // resumes smoothly after (TiltRing
        // speed smoothing, no jump/fight).
        // Camera/Walkie/Location volume roads
        // are handled before this hook.
        if (!this.open || this.fingerDown || this.indexDragging || this.volumeDir != 0 || this.pttHeld || walkieLocked382() != 0 || (iItemCount = itemCount()) <= 1 || this.itemsLoading) {
            this.tiltMoving = false;
            return;
        }
        if (d == 0.0d) {
            if (this.tiltMoving) {
                this.tiltMoving = false;
                this.spin.snapTo(Math.round(this.spin.offset()), SystemClock.uptimeMillis());
                startSpinTick();
                return;
            }
            return;
        }
        if (!this.tiltMoving) {
            this.tiltMoving = true;
            stopSpinTick();
            this.tiltLastFront = frontIndex();
        }
        double dOffset = this.spin.offset() + (d2 * d);
        double d3 = iItemCount;
        double d4 = dOffset % d3;
        if (d4 < 0.0d) {
            d4 += d3;
        }
        this.spin.setOffset(d4);
        int iFrontIndex = frontIndex();
        if (iFrontIndex != this.tiltLastFront) {
            this.tiltLastFront = iFrontIndex;
            if (Math.abs(d) < 4.0d) {
                detentTick();
            }
        }
        invalidate();
    }

    private void detentTick() {
        if (RingZoom.hapticsEnabled(getContext())) {
            try {
                Vibrator vibrator = (Vibrator) getContext().getSystemService("vibrator");
                if (vibrator != null && vibrator.hasVibrator()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(8L, 40));
                }
            } catch (Exception e) {
            }
        }
    }

    @Override // android.view.View
    protected void onDetachedFromWindow() {
        RingZoom.onRingClose292(this, "detach");
        stopPulse();
        stopTilt();
        super.onDetachedFromWindow();
    }

    public void close() {
        RingZoom.onRingClose292(this, "close");
        boolean z = this.open;
        stopTilt();
        leaveWalkieMode();
        if (this.open) {
            openMenuCount = Math.max(0, openMenuCount - 1);
        }
        this.open = false;
        stopPulse();
        this.volumeDir = 0;
        this.volumeHandler.removeCallbacks(this.volumeRepeat);
        RingVolumeKeys.unregister(this);
        this.dragMode = false;
        this.indexDragging = false;
        this.letterIndexVisible = false;
        this.parent = -1;
        this.walkieSubmenu381 = false;
        this.optionsParent = -1;
        this.optionsChannelId = null;
        this.optionsContactKey = null;
        this.optionsDetails = null;
        this.inspectorMode = false;
        this.inspectorPkg = null;
        this.inspectorLabel = null;
        this.items = null;
        this.itemsLoading = false;
        this.customTitle = null;
        this.gesture.begin();
        this.fingerDown = false;
        this.downOnWheel = false;
        this.downInSpinStrip = false;
        this.spinActive = false;
        this.backCandidate = false;
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        setVisibility(8);
        if (z) {
            fireOpenChange(false);
        }
        BackgroundView.notifyRingClosed();
        if (z) {
            // 3.362: ring closed back to
            // homescreen after app return:
            // replay lake splash visibly.
            HomeScene280.noteRingClosedSplash362(
                    getContext());
        }
    }

    public boolean goBack() {
        if (RingZoom.onGoBack(this)) {
            return true;
        }
        if (!this.open || this.parent < 0) {
            return false;
        }
        if (this.parent == 14 && this.optionsParent == 14) {
            this.optionsParent = -1;
            this.optionsChannelId = null;
            this.items = this.searchItemsBeforeOptions;
            this.customTitle = this.searchTitleBeforeOptions;
            this.searchItemsBeforeOptions = null;
            this.searchTitleBeforeOptions = null;
            this.itemsLoading = false;
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            this.gesture.begin();
            this.fingerDown = false;
            this.downOnWheel = false;
            this.downInSpinStrip = false;
            this.spinActive = false;
            this.backCandidate = false;
            this.dwell.reset();
            stopDwellTick();
            stopSpinTick();
            invalidate();
            return true;
        }
        if (this.parent == 14) {
            close();
            return true;
        }
        if ((this.inspectorMode || this.optionsParent >= 0) && this.source != null) {
            this.inspectorMode = false;
            this.inspectorPkg = null;
            this.inspectorLabel = null;
            this.optionsParent = -1;
            this.optionsChannelId = null;
            this.items = this.parent == 3 ? this.source.appsItemsFor(this.appsMode) : this.source.itemsFor(this.parent);
            this.itemsLoading = this.items == null;
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            if (this.walkieSubmenu381 && this.items != null) {
                for (int wi = 0; wi < this.items.size(); wi++) {
                    RingItems.Item wItem = this.items.get(wi);
                    if (wItem.action != null
                            && wItem.action.number
                                    == this.walkieSubmenuEncoded381) {
                        this.spin.setOffset(wi);
                        break;
                    }
                }
                this.walkieSubmenu381 = false;
            }
            this.gesture.begin();
            this.fingerDown = false;
            this.downOnWheel = false;
            this.downInSpinStrip = false;
            this.spinActive = false;
            this.backCandidate = false;
            this.dwell.reset();
            stopDwellTick();
            stopSpinTick();
            invalidate();
            return true;
        }
        if (this.parent == 3 && this.appsMode == 2 && this.source != null) {
            this.appsMode = 1;
            this.items = this.source.appsItemsFor(this.appsMode);
            this.itemsLoading = this.items == null;
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            this.dwell.reset();
            stopDwellTick();
            stopSpinTick();
            invalidate();
            return true;
        }
        this.appsMode = 0;
        leaveWalkieMode();
        int i = this.parent;
        this.parent = -1;
        this.cy = clampWheelY(this.cy);
        this.items = null;
        this.itemsLoading = false;
        rebuildLetterIndex();
        this.spin.setOffset(i < GLYPHS.length ? i : 0.0d);
        this.gesture.begin();
        this.fingerDown = false;
        this.downOnWheel = false;
        this.downInSpinStrip = false;
        this.spinActive = false;
        this.backCandidate = false;
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        invalidate();
        return true;
    }

    public void refreshSubRing() {
        if (!this.open || this.parent < 0 || this.source == null || this.inspectorMode || this.optionsParent >= 0 || this.parent == 14 || this.parent == 11) {
            return;
        }
        List<RingItems.Item> listAppsItemsFor = this.parent == 3 ? this.source.appsItemsFor(this.appsMode) : this.source.itemsFor(this.parent);
        this.items = listAppsItemsFor;
        this.itemsLoading = listAppsItemsFor == null;
        rebuildLetterIndex();
        int iItemCount = itemCount();
        if (iItemCount > 0) {
            this.spin.setOffset(RingMath.selectedIndex(this.spin.offset(), iItemCount));
        }
        stopSpinTick();
        invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openSubRing(int i) {
        List<RingItems.Item> listItemsFor;
        RingZoom.onOpenSubRing(this, i);
        if (i == 9) {
            close();
            if (this.listener != null) {
                this.listener.onChoose(i);
                return;
            }
            return;
        }
        if (i == 11 && this.parent < 0) {
            openDialerRing();
            return;
        }
        if (i == 14 && this.parent < 0) {
            chooseGuarded(14);
            return;
        }
        if (this.source == null) {
            return;
        }
        this.inspectorMode = false;
        this.inspectorPkg = null;
        this.inspectorLabel = null;
        this.optionsParent = -1;
        this.optionsChannelId = null;
        this.parent = i;
        this.cx = RingMath.clampCenter(this.cx, reachX(), boundsWidth());
        if (i == 2) {
            this.cx = boundsWidth() / 2.0f;
        }
        this.cy = clampWheelY(this.cy);
        this.appsMode = 0;
        if (i == 3) {
            this.appsMode = 1;
            listItemsFor = this.source.appsItemsFor(this.appsMode);
        } else {
            listItemsFor = this.source.itemsFor(i);
        }
        this.items = listItemsFor;
        this.itemsLoading = this.items == null;
        if ((i == 7 || i == 13) && this.items != null && this.items.isEmpty()) {
            close();
            if (this.listener != null) {
                this.listener.onChoose(i);
                return;
            }
            return;
        }
        rebuildLetterIndex();
        this.spin.setOffset(0.0d);
        if (walkieMode() && this.items != null && !this.items.isEmpty()) {
            this.spin.setOffset(Math.max(0, Math.min(this.items.size() - 1, this.walkieHost.currentChannel() - 1)));
            // 3.382: locked channel is front and
            // tuned on every walkie ring entry.
            int locked382 = walkieLocked382();
            int li382 = walkieIndexOfEncoded382(
                    locked382);
            if (li382 >= 0) {
                this.spin.setOffset(li382);
                tuneFrontChannel();
            }
            this.walkieHost.setRingActive(true);
        }
        this.gesture.onMorph(this.lastX, this.lastY);
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        invalidate();
    }

    private int itemCount() {
        if (this.parent < 0) {
            return GLYPHS.length;
        }
        if (this.items == null) {
            return 0;
        }
        return this.items.size();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int frontIndex() {
        return RingMath.selectedIndex(this.spin.offset(), itemCount());
    }

    private String frontLabel() {
        int iFrontIndex = frontIndex();
        if (this.parent < 0) {
            return iFrontIndex >= 0 ? LABELS[iFrontIndex] : "Menu";
        }
        if (!this.itemsLoading && this.items != null
                && iFrontIndex >= 0
                && iFrontIndex < this.items.size()) {
            return this.items.get(iFrontIndex).label;
        }
        return parentLabel(this.parent);
    }

    private boolean longListCompact() {
        if (this.parent < 0 || this.items == null || this.items.size() < 12) {
            return false;
        }
        if (this.parent == 10) {
            return true;
        }
        return this.parent == 3 && this.appsMode == 2;
    }

    private void rebuildLetterIndex() {
        String str;
        char upperCase;
        for (int i = 0; i < 26; i++) {
            this.letterFirst[i] = -1;
        }
        this.letterIndexVisible = longListCompact();
        if (!this.letterIndexVisible || this.items == null) {
            return;
        }
        for (int i2 = 0; i2 < this.items.size(); i2++) {
            if ((this.parent != 10 || contactForRingItem(this.items.get(i2)) != null) && (str = this.items.get(i2).label) != null && !str.isEmpty() && (upperCase = Character.toUpperCase(str.charAt(0))) >= 'A' && upperCase <= 'Z') {
                int i3 = upperCase - 'A';
                if (this.letterFirst[i3] < 0) {
                    this.letterFirst[i3] = i2;
                }
            }
        }
    }

    private float letterStripHeight() {
        return Ui.dp(getContext(), 50.0f);
    }

    private RectF letterIndexRect() {
        float fBoundsWidth = boundsWidth() * 0.9f;
        float fBoundsWidth2 = (boundsWidth() - fBoundsWidth) / 2.0f;
        float fBoundsHeight = boundsHeight() - bottomSpinStripHeight();
        return new RectF(fBoundsWidth2, fBoundsHeight - letterStripHeight(), fBoundsWidth + fBoundsWidth2, fBoundsHeight);
    }

    private int letterIndexForX(float f) {
        RectF rectFLetterIndexRect = letterIndexRect();
        float fMax = (f - rectFLetterIndexRect.left) / Math.max(1.0f, rectFLetterIndexRect.width());
        if (fMax < SkyCycle.ICE_SOLID_C) {
            fMax = 0.0f;
        }
        int i = (int) ((fMax <= 1.0f ? fMax : 1.0f) * 26.0f);
        if (i > 25) {
            return 25;
        }
        return i;
    }

    private int jumpTargetForLetter(int i) {
        for (int i2 = i; i2 < 26; i2++) {
            if (this.letterFirst[i2] >= 0) {
                return this.letterFirst[i2];
            }
        }
        for (int i3 = i - 1; i3 >= 0; i3--) {
            if (this.letterFirst[i3] >= 0) {
                return this.letterFirst[i3];
            }
        }
        return -1;
    }

    private void jumpToLetter(int i, long j) {
        int iItemCount;
        int iJumpTargetForLetter = jumpTargetForLetter(i);
        if (iJumpTargetForLetter >= 0 && (iItemCount = itemCount()) > 0) {
            int iFrontIndex = iJumpTargetForLetter - frontIndex();
            if (iFrontIndex > iItemCount / 2) {
                iFrontIndex -= iItemCount;
            }
            if (iFrontIndex < (-iItemCount) / 2) {
                iFrontIndex += iItemCount;
            }
            this.spin.setOffset(this.spin.offset() + ((double) iFrontIndex));
            invalidate();
        }
    }

    private boolean submenuStripVisible() {
        return this.open && !walkieMode();
    }

    private float submenuStripHeight() {
        // 3.337 (Tim): bigger slider icons
        // -- strip 48 -> 60dp, grows upward
        // (alphabet strip below unchanged).
        return submenuStripVisible() ? Ui.dp(getContext(), 60.0f) : SkyCycle.ICE_SOLID_C;
    }

    private RectF submenuStripRect() {
        float fBoundsWidth = boundsWidth() * 0.9f;
        float fBoundsWidth2 = (boundsWidth() - fBoundsWidth) / 2.0f;
        float fBoundsHeight = (boundsHeight() - bottomSpinStripHeight()) - (this.letterIndexVisible ? letterStripHeight() : SkyCycle.ICE_SOLID_C);
        return new RectF(fBoundsWidth2, fBoundsHeight - submenuStripHeight(), fBoundsWidth + fBoundsWidth2, fBoundsHeight);
    }

    private List<Integer> searchDividerIndices() {
        if (this.dividerItems != this.items) {
            this.dividerItems = this.items;
            this.dividerCache.clear();
            if (this.items != null) {
                for (int i = 0; i < this.items.size(); i++) {
                    if (this.items.get(i).divider) {
                        this.dividerCache.add(Integer.valueOf(i));
                    }
                }
            }
        }
        return this.parent == 14 ? this.dividerCache : Collections.emptyList();
    }

    private boolean contextualStrip() {
        if (this.parent < 0 || this.parent == 14 || this.items == null || this.items.isEmpty()) {
            return false;
        }
        if (this.stripCatItems != this.items) {
            this.stripCatItems = this.items;
            this.stripCats.clear();
            this.stripCatLabels.clear();
            HashSet hashSet = new HashSet();
            for (int i = 0; i < this.items.size(); i++) {
                RingItems.Item item = this.items.get(i);
                // 3.317 camera parent 15: every item in strip (Modes only / all modes), no glyph dedupe.
                // 3.332 contacts parent 10: every
                // contact in strip (initials/photo
                // dock, windowed 7), no dedupe --
                // shared glyph collapsed it to the
                // main-labels strip before.
                boolean contacts332 = this.parent == 10 && this.optionsParent < 0;
                if (!item.divider && (contacts332 || (item.glyph >= 0 && (this.parent == 15 || hashSet.add(Integer.valueOf(item.glyph)))))) {
                    this.stripCats.add(new int[]{item.glyph, i});
                    this.stripCatLabels.add(item.label == null ? "" : item.label);
                }
            }
            if ((this.parent == 10 && this.optionsParent < 0) ? this.stripCats.size() < 1 : this.parent == 15 ? (this.stripCats.size() < 1 || this.stripCats.size() > 24) : (this.stripCats.size() < 2 || this.stripCats.size() > 14)) {
                this.stripCats.clear();
                this.stripCatLabels.clear();
            }
        }
        return !this.stripCats.isEmpty();
    }

    private int submenuIconCount() {
        if (dialerMode()) {
            return this.inCallView359 ? 11 : 15;
        }
        if (this.parent != 14) {
            return contextualStrip() ? this.stripCats.size() : GLYPHS.length;
        }
        int size = searchDividerIndices().size();
        return size > 0 ? size : GLYPHS.length;
    }

    private int submenuIconForX(float f) {
        RectF rectFSubmenuStripRect = submenuStripRect();
        int iMax = Math.max(1, submenuIconCount());
        int iMax2 = (int) (((f - rectFSubmenuStripRect.left) / Math.max(1.0f, rectFSubmenuStripRect.width())) * iMax);
        if (iMax2 < 0) {
            iMax2 = 0;
        }
        if (iMax2 >= iMax) {
            iMax2 = iMax - 1;
        }
        if (dialerMode()) {
            return iMax2 + AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS;
        }
        if (this.parent == 14) {
            List<Integer> listSearchDividerIndices = searchDividerIndices();
            if (!listSearchDividerIndices.isEmpty()) {
                return listSearchDividerIndices.get(iMax2).intValue() + 1000;
            }
        }
        if (contextualStrip()) {
            // M3 parity 3.321 dock window: tap slot -> windowed index
            if ((this.parent == 15 || (this.parent == 10 && this.optionsParent < 0)) && iMax > 7) {
                int iStart = Math.max(0, Math.min(frontIndex() - 3, iMax - 7));
                int iSlot = (int) (((f - rectFSubmenuStripRect.left) / Math.max(1.0f, rectFSubmenuStripRect.width())) * 7);
                if (iSlot < 0) iSlot = 0;
                if (iSlot >= 7) iSlot = 6;
                iMax2 = iStart + iSlot;
            }
            return this.stripCats.get(iMax2)[1] + 2000;
        }
        return iMax2;
    }

    private void jumpToSubmenuIcon(int i, long j) {
        if (i >= 3000) {
            int i2 = i - AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS;
            spinTo(i2, j);
            dialerChoose(i2);
            return;
        }
        if (i >= 2000) {
            spinTo(i - 2000, j);
            return;
        }
        if (i >= 1000) {
            jumpToCategory(i - 1000, j);
            return;
        }
        if (i < 0 || i >= GLYPHS.length) {
            return;
        }
        if (i == 14) {
            this.parent = -1;
            this.items = null;
            chooseGuarded(14);
            return;
        }
        RingZoom.openDockMenu291(this, i);
    }

    private float boundsWidth() {
        int width;
        if (getWidth() > 0) {
            return getWidth();
        }
        return (!(getParent() instanceof View) || (width = ((View) getParent()).getWidth()) <= 0) ? getResources().getDisplayMetrics().widthPixels : width;
    }

    private float boundsHeight() {
        int height;
        if (getHeight() > 0) {
            return Math.max(0, getHeight() - getPaddingBottom());
        }
        return (!(getParent() instanceof View) || (height = ((View) getParent()).getHeight()) <= 0) ? getResources().getDisplayMetrics().heightPixels : height;
    }

    private float platformRx() {
        // 3.392 icon spacing: radii multiplier
        // after fit/oversize caps, live.
        return SearchRingFit.capRxPx(getContext(), Math.min(Ui.dp(getContext(), 66.0f) * wheelScale(), Math.max(Ui.dp(getContext(), 30.0f), ((boundsWidth() - puckSize()) / 2.0f) - Ui.dp(getContext(), 8.0f))), this.parent, puckSize(), boundsWidth())
                * RingScale.spacingFactor392(getContext());
    }

    private float platformRy() {
        float ry332 = SearchRingFit.capRyPx(getContext(), Math.min(Ui.dp(getContext(), 205.0f) * wheelScale(), Math.max(Ui.dp(getContext(), 60.0f), (wheelAvailHeight() - puckSize()) / 2.0f)), this.parent, puckSize(), wheelAvailHeight());
        if (this.optionsParent >= 0) {
            // 3.332: neighbour pucks stay clear
            // of dock strip/search above/below.
            ry332 = Math.min(ry332, wheelAvailHeight() * 0.34f);
        }
        // 3.392 icon spacing (see platformRx).
        return ry332
                * RingScale.spacingFactor392(getContext());
    }

    private float puckSize() {
        float fDp = Ui.dp(getContext(), 88.0f) * wheelScale();
        if (this.optionsParent >= 0) {
            // 3.332 contact submenu: smaller
            // pucks, no overlap with dock/label.
            fDp *= 0.80f;
        }
        if (this.parent == 14) {
            fDp = Math.min(fDp, Math.max(Ui.dp(getContext(), 64.0f), wheelAvailHeight() * 0.3f));
        }
        return SearchRingFit.capPuckPx(getContext(), fDp, this.parent, itemCount(), boundsWidth(), wheelAvailHeight());
    }

    private float bottomSpinStripHeight() {
        if (this.parent == 14) {
            return Ui.dp(getContext(), 96.0f);
        }
        return Ui.dp(getContext(), 168.0f);
    }

    private RectF slideAreaRect() {
        float fBoundsWidth = boundsWidth() * 0.9f;
        float fBoundsWidth2 = (boundsWidth() - fBoundsWidth) / 2.0f;
        return new RectF(fBoundsWidth2, boundsHeight() - bottomSpinStripHeight(), fBoundsWidth + fBoundsWidth2, boundsHeight());
    }

    private float walkiePttReserve() {
        return walkieMode() ? Ui.dp(getContext(), 150.0f) : SkyCycle.ICE_SOLID_C;
    }

    private float wheelAvailHeight() {
        return (((((boundsHeight() - bottomSpinStripHeight()) - (this.letterIndexVisible ? letterStripHeight() : SkyCycle.ICE_SOLID_C)) - submenuStripHeight()) - walkiePttReserve()) - Ui.dp(getContext(), 14.0f)) - Ui.dp(getContext(), 8.0f);
    }

    private float reachX() {
        return platformRx() + (puckSize() * 0.55f);
    }

    private float wheelReachY() {
        return platformRy() + (puckSize() * 0.55f);
    }

    private float clampWheelY(float f) {
        float fWheelReachY = wheelReachY() + Ui.dp(getContext(), 8.0f);
        float fBoundsHeight = (((((boundsHeight() - bottomSpinStripHeight()) - (this.letterIndexVisible ? letterStripHeight() : SkyCycle.ICE_SOLID_C)) - submenuStripHeight()) - walkiePttReserve()) - Ui.dp(getContext(), 14.0f)) - wheelReachY();
        return fBoundsHeight < fWheelReachY ? (fWheelReachY + fBoundsHeight) / 2.0f : Math.max(fWheelReachY, Math.min(fBoundsHeight, f));
    }

    private boolean inBottomSpinStrip(float f, float f2) {
        return slideAreaRect().contains(f, f2);
    }

    /* JADX WARN: Type inference failed for: r3v0, types: [boolean, int] */
    private boolean insideWheel(float f, float f2) {
        var CenteredInsideWheel = RingZoom.centeredInsideWheel(this, f, f2);
        if (CenteredInsideWheel >= 0) {
            return CenteredInsideWheel != 0;
        }
        float fPlatformRx = (f - this.cx) / (platformRx() + (puckSize() * 0.5f));
        float fPlatformRy = (f2 - this.cy) / (platformRy() + (puckSize() * 0.6f));
        return (fPlatformRx * fPlatformRx) + (fPlatformRy * fPlatformRy) <= 1.15f;
    }

    private boolean insideMenu(float f, float f2) {
        return insideWheel(f, f2) || inBottomSpinStrip(f, f2) || (this.letterIndexVisible && letterIndexRect().contains(f, f2)) || (submenuStripVisible() && submenuStripRect().contains(f, f2));
    }

    private RectF centerLabelRect() {
        float fMin = Math.min(boundsWidth() * 0.58f, Ui.dp(getContext(), 210.0f));
        float fDp = Ui.dp(getContext(), 58.0f);
        float f = this.cx - LABEL_LEFT_PX;
        float f2 = fMin / 2.0f;
        float f3 = fDp / 2.0f;
        return new RectF(f - f2, this.cy - f3, f + f2, this.cy + f3);
    }

    /* JADX WARN: Type inference failed for: r2v0, types: [boolean, int] */
    private boolean hitCenter(float f, float f2) {
        if (walkieMode()) {
            return hitLcd(f, f2);
        }
        var CenteredHitCenter = RingZoom.centeredHitCenter(this, f, f2);
        if (CenteredHitCenter >= 0) {
            return CenteredHitCenter != 0;
        }
        return centerLabelRect().contains(f, f2) || dist(f, f2, this.cx, this.cy) < ((float) Ui.dp(getContext(), 40.0f));
    }

    private RectF lcdRect() {
        float fMin = Math.min(boundsWidth() * 0.92f, Ui.dp(getContext(), 340.0f));
        float fDp = Ui.dp(getContext(), 118.0f);
        float fBoundsWidth = boundsWidth() / 2.0f;
        float f = fMin / 2.0f;
        float f2 = fBoundsWidth - f;
        float f3 = fBoundsWidth + f;
        float fBoundsHeight = boundsHeight() * 0.1f;
        float fBoundsHeight2 = (boundsHeight() * 0.38f) - fDp;
        if (fBoundsHeight2 < SkyCycle.ICE_SOLID_C) {
            fBoundsHeight2 = SkyCycle.ICE_SOLID_C;
        }
        if (fBoundsHeight > fBoundsHeight2) {
            fBoundsHeight = fBoundsHeight2;
        }
        return new RectF(f2, fBoundsHeight, f3, fBoundsHeight + fDp);
    }

    private boolean hitLcd(float f, float f2) {
        return walkieMode() && lcdRect().contains(f, f2);
    }

    private float pttCenterX() {
        return boundsWidth() / 2.0f;
    }

    private float pttCenterY() {
        return (boundsHeight() - bottomSpinStripHeight()) - Ui.dp(getContext(), 70.0f);
    }

    private boolean hitPtt(float f, float f2) {
        return walkieMode() && dist(f, f2, pttCenterX(), pttCenterY()) < ((float) Ui.dp(getContext(), 64.0f));
    }

    private void activateBottomSpin(float f, long j) {
        // 3.382: slider cannot retune locked.
        if (walkieLocked382() != 0) {
            this.spinActive = false;
            snapToLocked382();
            return;
        }
        this.spinActive = true;
        this.spin.beginDrag(j);
        this.spin.dragTo(absoluteSpinOffset(f), j);
        this.dwell.reset();
        stopDwellTick();
    }

    private double absoluteSpinOffset(float f) {
        int iMax = Math.max(1, itemCount());
        RectF rectFSlideAreaRect = slideAreaRect();
        float fMax = (f - rectFSlideAreaRect.left) / Math.max(1.0f, rectFSlideAreaRect.width());
        if (fMax < SkyCycle.ICE_SOLID_C) {
            fMax = 0.0f;
        }
        return (fMax <= 1.0f ? fMax : 1.0f) * iMax;
    }

    private int hitPuck(float f, float f2) {
        int i = -1;
        float f3 = -2.0f;
        for (Hit hit : this.hits) {
            if (hit.rect.contains(f, f2) && hit.depth > f3) {
                i = hit.index;
                f3 = hit.depth;
            }
        }
        return i;
    }

    private int hitDivider(float f, float f2) {
        int i = -1;
        float f3 = -2.0f;
        for (Hit hit : this.dividerHits) {
            if (hit.rect.contains(f, f2) && hit.depth > f3) {
                i = hit.index;
                f3 = hit.depth;
            }
        }
        return i;
    }

    private void jumpToCategory(int i, long j) {
        int i2;
        if (this.items != null && (i2 = i + 1) < this.items.size() && !this.items.get(i2).divider) {
            i = i2;
        }
        spinTo(i, j);
    }

    @Override // android.view.View
    protected void onSizeChanged(int i, int i2, int i3, int i4) {
        super.onSizeChanged(i, i2, i3, i4);
        if (this.open && i > 0 && i2 > 0) {
            this.cx = RingMath.clampCenter(this.cx, reachX(), i);
            if (walkieMode()) {
                this.cx = boundsWidth() / 2.0f;
            }
            this.cy = clampWheelY(this.cy);
            invalidate();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void tick() {
        if (RingZoom.hapticsEnabled(getContext())) {
            try {
                Vibrator vibrator = (Vibrator) getContext().getSystemService("vibrator");
                if (vibrator != null && vibrator.hasVibrator()) {
                    vibrator.vibrate(VibrationEffect.createOneShot(12L, 60));
                }
            } catch (Exception e) {
            }
        }
        if (walkieMode()) {
            tuneFrontChannel();
        }
    }

    private void startDwellTick() {
        if (this.dwellTicking) {
            return;
        }
        this.dwellTicking = true;
        this.dwellHandler.postDelayed(this.dwellTick, 50L);
    }

    private void stopDwellTick() {
        this.dwellTicking = false;
        this.dwellHandler.removeCallbacks(this.dwellTick);
    }

    private void startSpinTick() {
        Choreographer.getInstance().removeFrameCallback(this.spinFrame);
        if (PowerSaver.isActive(getContext())) {
            this.spin.step(SystemClock.uptimeMillis() + 1000);
            this.spin.setOffset(Math.round(this.spin.offset()));
            invalidate();
            return;
        }
        Choreographer.getInstance().postFrameCallback(this.spinFrame);
    }

    private void stopSpinTick() {
        Choreographer.getInstance().removeFrameCallback(this.spinFrame);
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        return onMenuTouch(motionEvent);
    }

    public boolean onMenuTouch(MotionEvent motionEvent) {
        RingZoom.onTouch(this, motionEvent);
        if (RingZoom.miniTap330(this, motionEvent)) {
            return true;
        }
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0 || actionMasked == 2) {
            cancelCenterAnim();
            long jUptimeMillis = SystemClock.uptimeMillis();
            if (this.searchActivityListener != null && jUptimeMillis - this.lastSearchActivityPing > 250) {
                this.lastSearchActivityPing = jUptimeMillis;
                try {
                    this.searchActivityListener.run();
                } catch (Throwable th) {
                }
            }
        }
        if (actionMasked == 0) {
            pauseTilt();
        }
        boolean zOnMenuTouchInternal = onMenuTouchInternal(motionEvent);
        if (actionMasked == 1 || actionMasked == 3) {
            resumeTilt();
        }
        return zOnMenuTouchInternal;
    }

    private boolean onMenuTouchInternal(MotionEvent motionEvent) {
        int iFrontIndex;
        int iHitDivider;
        int iCurrentChannel;
        int iFrontIndex2;
        String str;
        int iFrontIndex3;
        boolean z = false;
        if (!this.open) {
            return false;
        }
        float x = motionEvent.getX();
        float y = motionEvent.getY();
        this.lastX = x;
        this.lastY = y;
        long jUptimeMillis = SystemClock.uptimeMillis();
        switch (motionEvent.getActionMasked()) {
            case 0:
                for (DebugBadge debugBadge : this.debugBadges) {
                    if (debugBadge.rect.contains(x, y)) {
                        this.debugBadgeTap = true;
                        this.fingerDown = true;
                        this.downX = x;
                        this.downY = y;
                        this.downTime = jUptimeMillis;
                        toggleDebugCopy(debugBadge);
                        return true;
                    }
                }
                if (submenuStripVisible() && submenuStripRect().contains(x, y)) {
                    this.submenuIconCandidate = submenuIconForX(x);
                    this.fingerDown = true;
                    this.downX = x;
                    this.downY = y;
                    this.downTime = jUptimeMillis;
                    invalidate();
                    return true;
                }
                if (this.letterIndexVisible && letterIndexRect().contains(x, y)) {
                    this.indexDragging = true;
                    this.fingerDown = true;
                    this.activeLetter = letterIndexForX(x);
                    jumpToLetter(this.activeLetter, jUptimeMillis);
                    invalidate();
                    return true;
                }
                stopSpinTick();
                this.fingerDown = true;
                this.lockCrossedFront382 = false;
                if (walkieMode()
                        && !this.walkieSubmenu381) {
                    android.graphics.RectF fr382 =
                            new android.graphics.RectF();
                    if (frontRect382(fr382)
                            && fr382.contains(x, y)) {
                        this.lockCrossedFront382 =
                                true;
                    }
                }
                this.downOnWheel = insideWheel(x, y);
                this.downInSpinStrip = inBottomSpinStrip(x, y);
                this.downInsideMenu = this.downOnWheel || this.downInSpinStrip;
                this.backCandidate = this.parent >= 0 && !walkieMode() && hitCenter(x, y);
                this.lcdTapCandidate = hitLcd(x, y);
                if (hitPtt(x, y)) {
                    this.pttHeld = true;
                    this.walkieHost.pttDown();
                }
                if ((this.outsideTouchDismisses || this.parent == 14) && !this.downInsideMenu && !this.pttHeld && !this.lcdTapCandidate && !this.backCandidate) {
                    if (hideKeyboardInsteadOfDismiss()) {
                        return true;
                    }
                    close();
                    if (this.listener != null) {
                        this.listener.onDismiss();
                    }
                    return true;
                }
                this.downX = x;
                this.downY = y;
                this.downOffset = this.spin.offset();
                this.downTime = jUptimeMillis;
                this.spinActive = false;
                this.slideFired = false;
                this.gesture.begin();
                if (this.downInSpinStrip) {
                    activateBottomSpin(x, jUptimeMillis);
                } else if (this.parent < 0 && this.downOnWheel) {
                    this.dwell.start(x, y, jUptimeMillis);
                    startDwellTick();
                } else {
                    this.dwell.reset();
                    stopDwellTick();
                }
                invalidate();
                return true;
            case 1:
                this.fingerDown = false;
                if (this.debugBadgeTap) {
                    this.debugBadgeTap = false;
                    return true;
                }
                if (this.submenuIconCandidate < 0) {
                    this.activeLetter = -1;
                    if (this.slideFired) {
                        this.slideFired = false;
                        this.spinActive = false;
                        this.dragMode = false;
                        this.backCandidate = false;
                        this.lcdTapCandidate = false;
                        stopDwellTick();
                        this.dwell.reset();
                        this.spin.setOffset(Math.round(this.spin.offset()));
                        invalidate();
                        return true;
                    }
                    if (this.indexDragging) {
                        this.indexDragging = false;
                        stopDwellTick();
                        this.dwell.reset();
                        invalidate();
                        return true;
                    }
                    if (this.pttHeld) {
                        this.pttHeld = false;
                        this.walkieHost.pttUp();
                        invalidate();
                        return true;
                    }
                    boolean z2 = this.spinActive;
                    this.spinActive = false;
                    stopDwellTick();
                    this.dwell.reset();
                    if (this.backCandidate) {
                        this.backCandidate = false;
                        if (hitCenter(x, y)) {
                            goBack();
                        }
                        return true;
                    }
                    if (this.lcdTapCandidate) {
                        this.lcdTapCandidate = false;
                        float fAbs = Math.abs(x - this.downX) + Math.abs(y - this.downY);
                        if (hitLcd(x, y) && fAbs < Ui.dp(getContext(), 14.0f) && jUptimeMillis - this.downTime < 350) {
                            int iFrontIndex4 = frontIndex();
                            if (iFrontIndex4 >= 0 && this.items != null) {
                                iCurrentChannel = this.items.get(iFrontIndex4).action.number;
                            } else {
                                iCurrentChannel = this.walkieHost.currentChannel();
                            }
                            this.walkieHost.showChannelSettings(iCurrentChannel);
                        }
                        return true;
                    }
                    if ((Math.abs(x - this.downX) + Math.abs(y - this.downY) < ((float) Ui.dp(getContext(), 14.0f)) && jUptimeMillis - this.downTime < 350) && !this.dragMode) {
                        if (this.parent == 14 && (iHitDivider = hitDivider(x, y)) >= 0) {
                            jumpToCategory(iHitDivider, jUptimeMillis);
                            return true;
                        }
                        int iHitPuck = hitPuck(x, y);
                        int iFrontIndex5 = frontIndex();
                        if (this.parent < 0 && iHitPuck == 3) {
                            RingZoom.openMainSubRing287(this, iHitPuck);
                            return true;
                        }
                        if (this.parent < 0 && iHitPuck == 14) {
                            chooseGuarded(iHitPuck);
                            return true;
                        }
                        if (iHitPuck >= 0 && iHitPuck == iFrontIndex5) {
                            chooseGuarded(iFrontIndex5);
                            return true;
                        }
                        if (this.downInSpinStrip) {
                            if (this.gesture.isMorphFresh()) {
                                this.dragMode = false;
                                this.spin.setOffset(Math.round(this.spin.offset()));
                                invalidate();
                                return true;
                            }
                            int iFrontIndex6 = frontIndex();
                            if (iFrontIndex6 >= 0 && itemCount() > 0) {
                                if (this.parent < 0) {
                                    RingZoom.openMainSubRing287(this, iFrontIndex6);
                                } else {
                                    chooseGuarded(iFrontIndex6);
                                }
                            }
                            return true;
                        }
                        if (iHitPuck >= 0) {
                            spinTo(iHitPuck, jUptimeMillis);
                            return true;
                        }
                        if (this.downInsideMenu || hideKeyboardInsteadOfDismiss()) {
                            return true;
                        }
                        close();
                        if (this.listener != null) {
                            this.listener.onDismiss();
                        }
                        return true;
                    }
                    if (this.gesture.isMorphFresh()) {
                        this.dragMode = false;
                        this.spin.setOffset(Math.round(this.spin.offset()));
                        invalidate();
                        return true;
                    }
                    if (z2) {
                        this.spin.setOffset(Math.round(this.spin.offset()));
                        this.dragMode = false;
                        if (walkieMode()) {
                            tuneFrontChannel();
                            invalidate();
                            return true;
                        }
                        int iFrontIndex7 = frontIndex();
                        if (iFrontIndex7 >= 0 && itemCount() > 0) {
                            if (this.parent < 0) {
                                RingZoom.openMainSubRing287(this, iFrontIndex7);
                            } else {
                                chooseGuarded(iFrontIndex7);
                            }
                            return true;
                        }
                        invalidate();
                        return true;
                    }
                    this.spin.setOffset(Math.round(this.spin.offset()));
                    boolean z3 = Math.abs(0.0d) < 1.2d;
                    boolean z4 = this.dragMode;
                    this.dragMode = false;
                    if (z4 && z3 && Math.abs(this.spin.offset() - Math.round(this.spin.offset())) < 0.3d && (iFrontIndex = frontIndex()) >= 0 && itemCount() > 0) {
                        if (this.parent < 0) {
                            RingZoom.openMainSubRing287(this, iFrontIndex);
                        } else {
                            chooseGuarded(iFrontIndex);
                        }
                        return true;
                    }
                    startSpinTick();
                    return true;
                }
                int i = this.submenuIconCandidate;
                this.submenuIconCandidate = -1;
                this.activeLetter = -1;
                if (Math.abs(x - this.downX) + Math.abs(y - this.downY) < Ui.dp(getContext(), 14.0f) && jUptimeMillis - this.downTime < 350) {
                    z = true;
                }
                if (i >= 3000 && z) {
                    this.lastStripTapIcon = -1;
                    this.stripSelectedIcon = i;
                    this.stripSelectedParent = this.parent;
                    int i2 = i - AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS;
                    spinTo(i2, jUptimeMillis);
                    dialerChoose(i2);
                } else if (z) {
                    this.lastStripTapIcon = -1;
                    this.stripSelectedIcon = i;
                    this.stripSelectedParent = this.parent;
                    jumpToSubmenuIcon(i, jUptimeMillis);
                } else {
                    this.stripSelectedIcon = i;
                    this.stripSelectedParent = this.parent;
                    if (!z) {
                        this.lastStripTapIcon = -1;
                        if (i >= 3000) {
                            spinTo(i - AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS, jUptimeMillis);
                        }
                    } else {
                        this.lastStripTapIcon = i;
                        this.lastStripTapParent = this.parent;
                        this.lastStripTapUpTime = jUptimeMillis;
                    }
                }
                invalidate();
                return true;
            case 2:
                if (this.debugBadgeTap) {
                    return true;
                }
                if (this.submenuIconCandidate >= 0) {
                    this.submenuIconCandidate = submenuIconForX(x);
                    invalidate();
                    return true;
                }
                if (this.indexDragging) {
                    this.activeLetter = letterIndexForX(x);
                    jumpToLetter(this.activeLetter, jUptimeMillis);
                    invalidate();
                    return true;
                }
                if (!this.fingerDown || this.pttHeld) {
                    return true;
                }
                if (!this.slideFired && this.parent == 14 && ((this.downOnWheel || this.downInSpinStrip) && this.downY - y > Ui.dp(getContext(), 56.0f) && Math.abs(this.downY - y) > Math.abs(x - this.downX))) {
                    this.slideFired = true;
                    this.spinActive = false;
                    exitSearchBySwipeUp();
                    return true;
                }
                // 3.382 (Tim): swipe over the
                // selected channel number locks /
                // unlocks. Horizontal-dominant
                // swipe whose path crosses the
                // front number puck; vertical
                // swipes keep submenu/choose.
                if (!this.slideFired && walkieMode()
                        && !this.walkieSubmenu381
                        && WalkieLock382.moduleOn(
                                getContext())
                        && !this.pttHeld) {
                    android.graphics.RectF fr382 =
                            new android.graphics.RectF();
                    if (frontRect382(fr382)
                            && fr382.contains(x, y)) {
                        this.lockCrossedFront382 =
                                true;
                    }
                    float dx382 = x - this.downX;
                    float dy382 = y - this.downY;
                    if (this.lockCrossedFront382
                            && Math.abs(dx382)
                                    > Ui.dp(getContext(),
                                            56.0f)
                            && Math.abs(dx382)
                                    > Math.abs(dy382)
                                            * 1.5f) {
                        this.slideFired = true;
                        this.spinActive = false;
                        toggleWalkieLock382();
                        return true;
                    }
                }
                if (!this.slideFired && this.downOnWheel && !this.spinActive) {
                    float f = y - this.downY;
                    float f2 = x - this.downX;
                    float fDp = Ui.dp(getContext(), 56.0f);
                    if (this.parent == 3 && this.appsMode == 1 && !this.inspectorMode && Math.abs(f2) > fDp && Math.abs(f2) > Math.abs(f) * 1.5f && (iFrontIndex3 = frontIndex()) >= 0 && this.items != null && iFrontIndex3 < this.items.size()) {
                        RingItems.Item item = this.items.get(iFrontIndex3);
                        if (item.lockKey != null) {
                            this.slideFired = true;
                            if (f2 < SkyCycle.ICE_SOLID_C) {
                                boolean z5 = LockedApps.toggle(getContext(), item.lockKey);
                                item.lockBadge = z5;
                                Toast.makeText(getContext(), (z5 ? "🔒 Locked " : "Unlocked ") + item.label, 0).show();
                            } else {
                                if (item.closeTaskId >= 0) {
                                    OpenApps.closeWindow(getContext(), item.closeTaskId, item.label);
                                } else {
                                    OpenApps.closeOne(getContext(), item.lockKey, item.label);
                                }
                                this.items.remove(iFrontIndex3);
                                rebuildLetterIndex();
                                this.spin.setOffset(Math.max(0.0d, Math.min(this.spin.offset(), this.items.size() - 1)));
                            }
                            invalidate();
                            return true;
                        }
                    }
                    if (f < (-fDp)) {
                        this.slideFired = true;
                        int iFrontIndex8 = frontIndex();
                        if (iFrontIndex8 >= 0) {
                            chooseGuarded(iFrontIndex8);
                        }
                        return true;
                    }
                    if (f > fDp) {
                        this.slideFired = true;
                        if (this.parent < 0) {
                            int iFrontIndex9 = frontIndex();
                            if (iFrontIndex9 >= 0) {
                                RingZoom.openMainSubRing287(this, iFrontIndex9);
                            }
                        } else {
                            openItemOptions();
                        }
                        return true;
                    }
                }
                if (!this.slideFired && this.downInSpinStrip && this.downY - y > Ui.dp(getContext(), 56.0f)) {
                    this.slideFired = true;
                    this.spinActive = false;
                    if (this.parent >= 0) {
                        goBack();
                    } else {
                        close();
                        if (this.listener != null) {
                            this.listener.onDismiss();
                        }
                    }
                    return true;
                }
                if (!this.slideFired && this.downInSpinStrip && this.parent >= 0 && y - this.downY > Ui.dp(getContext(), 56.0f)) {
                    this.slideFired = true;
                    this.spinActive = false;
                    if (walkieMode()
                            && !Modules.isEnabled(getContext(),
                                    Modules.WALKIE_CHANNEL_SUBMENU)) {
                        this.slideFired = false;
                        this.spinActive = true;
                    } else {
                        openItemOptions();
                        return true;
                    }
                }
                this.gesture.onMove(x, y);
                if (this.backCandidate && !hitCenter(x, y)) {
                    this.backCandidate = false;
                }
                if (this.lcdTapCandidate && !hitLcd(x, y)) {
                    this.lcdTapCandidate = false;
                }
                if (!this.spinActive && inBottomSpinStrip(x, y)) {
                    activateBottomSpin(x, jUptimeMillis);
                }
                if (this.spinActive
                        && walkieLocked382() != 0) {
                    snapToLocked382();
                } else if (this.spinActive) {
                    this.spin.dragTo(absoluteSpinOffset(x), jUptimeMillis);
                    if (this.letterIndexVisible && (iFrontIndex2 = frontIndex()) >= 0 && this.items != null && iFrontIndex2 < this.items.size() && (str = this.items.get(iFrontIndex2).label) != null && !str.isEmpty()) {
                        char upperCase = Character.toUpperCase(str.charAt(0));
                        this.activeLetter = (upperCase < 'A' || upperCase > 'Z') ? -1 : upperCase - 'A';
                    }
                } else if (this.parent < 0 && this.downOnWheel && this.dwell.update(x, y, jUptimeMillis)) {
                    int iFrontIndex10 = frontIndex();
                    if (iFrontIndex10 >= 0) {
                        RingZoom.openMainSubRing287(this, iFrontIndex10);
                    }
                    return true;
                }
                invalidate();
                return true;
            case 3:
                this.fingerDown = false;
                this.indexDragging = false;
                this.activeLetter = -1;
                this.submenuIconCandidate = -1;
                if (this.pttHeld) {
                    this.pttHeld = false;
                    this.walkieHost.pttUp();
                }
                this.spinActive = false;
                this.slideFired = false;
                this.backCandidate = false;
                this.lcdTapCandidate = false;
                this.dragMode = false;
                this.gesture.begin();
                this.dwell.reset();
                stopDwellTick();
                this.spin.setOffset(Math.round(this.spin.offset()));
                invalidate();
                return true;
            default:
                return true;
        }
    }

    private void spinTo(int i, long j) {
        // 3.382: no spin away from locked channel.
        int locked382 = walkieLocked382();
        if (locked382 != 0
                && i != walkieIndexOfEncoded382(
                        locked382)) {
            snapToLocked382();
            return;
        }
        int iItemCount = itemCount();
        if (iItemCount <= 0) {
            return;
        }
        int iFrontIndex = i - frontIndex();
        if (iFrontIndex > iItemCount / 2) {
            iFrontIndex -= iItemCount;
        }
        if (iFrontIndex < (-iItemCount) / 2) {
            iFrontIndex += iItemCount;
        }
        this.spin.snapTo(this.spin.offset() + ((double) iFrontIndex), j);
        startSpinTick();
    }

    // 3.381 (Tim): selecting a walkie channel
    // enters its submenu. Spinning still tunes;
    // back returns to the channel ring with the
    // same channel front. Module off: prior
    // tap-to-tune exactly.
    private boolean openWalkieSubmenu381() {
        if (!Modules.isEnabled(getContext(),
                Modules.WALKIE_CHANNEL_SUBMENU)) {
            return false;
        }
        int iFront = frontIndex();
        if (iFront < 0 || this.items == null
                || iFront >= this.items.size()) {
            return false;
        }
        RingItems.Item item = this.items.get(iFront);
        if (item.divider || item.action == null
                || item.action.kind != 2
                || item.action.number == 0) {
            return false;
        }
        int encoded = item.action.number;
        tuneFrontChannel();
        java.util.List<RingItems.Item> sub =
                this.walkieHost.channelSubmenuItems381(encoded);
        if (sub == null || sub.isEmpty()) {
            return false;
        }
        RingZoom.onOpenSubmenu(this);
        this.optionsParent = 2;
        this.walkieSubmenu381 = true;
        this.walkieSubmenuEncoded381 = encoded;
        this.items = sub;
        rebuildLetterIndex();
        this.spin.setOffset(0.0d);
        this.gesture.onMorph(this.lastX, this.lastY);
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        invalidate();
        try {
            StartupGuard.breadcrumb(getContext(),
                    WalkieChannel381.MARKER
                            + " enter ch"
                            + PrivateWalkie271.decodeSlot(encoded));
        } catch (Throwable ignored) {}
        return true;
    }

    private boolean openItemOptions() {
        if (walkieMode()) {
            return this.walkieSubmenu381
                    || openWalkieSubmenu381();
        }
        if (dialerMode()) {
            if (frontIndex() == 0 && this.dialNumber.length() > 0) {
                this.dialNumber.setLength(0);
                detentTick();
                invalidate();
                return true;
            }
            return true;
        }
        if (this.parent == 3) {
            return openInspectorMenuGuarded();
        }
        if (this.parent == 10 || this.parent == 12 || this.parent == 14) {
            return openContactOptionsGuarded();
        }
        return false;
    }

    private boolean openContactOptions() {
        return openContactOptionsGuarded(frontIndex());
    }

    private SystemContacts.Contact contactForRingItem(RingItems.Item item) {
        if (item == null || item.action == null) {
            return null;
        }
        if (item.action.kind == 19) {
            return item.action.contact;
        }
        if (this.parent == 10) {
            return RingPreload.contactForAction(item.action);
        }
        if (this.parent == 12 && item.action.kind == 4 && item.action.text != null) {
            for (ChatPage.Convo convo : MainActivity.chatConvos()) {
                if (item.action.text.equals(convo.channelId)) {
                    if (!"dm".equals(convo.kind)) {
                        return null;
                    }
                    return ContactSubmenu.forRelayKey(getContext(), convo.peerPub, convo.title);
                }
            }
        }
        return null;
    }

    private boolean openContactOptions(int i) {
        final SystemContacts.Contact contactContactForRingItem;
        List<RingItems.Item> listContactOptionsItems;
        RingZoom.onOpenSubmenu(this);
        if ((this.parent != 10 && this.parent != 12 && this.parent != 14) || this.optionsParent >= 0 || i < 0 || this.items == null || i >= this.items.size()) {
            return false;
        }
        RingItems.Item item = this.items.get(i);
        if (item.action == null || (contactContactForRingItem = contactForRingItem(item)) == null) {
            return false;
        }
        this.optionsChannelId = this.parent == 12 ? item.action.text : null;
        final String strOptionsKey = optionsKey(contactContactForRingItem);
        if (strOptionsKey.equals(this.optionsContactKey) && this.optionsDetails != null) {
            listContactOptionsItems = contactOptionsItems(contactContactForRingItem, this.optionsDetails);
        } else {
            listContactOptionsItems = contactOptionsItems(contactContactForRingItem);
        }
        if (listContactOptionsItems == null || listContactOptionsItems.isEmpty()) {
            return false;
        }
        if (this.parent == 14) {
            this.searchItemsBeforeOptions = this.items;
            this.searchTitleBeforeOptions = this.customTitle;
        }
        this.optionsParent = this.parent;
        if (!strOptionsKey.equals(this.optionsContactKey)) {
            this.optionsContactKey = strOptionsKey;
            this.optionsDetails = null;
        }
        this.items = listContactOptionsItems;
        rebuildLetterIndex();
        this.spin.setOffset(0.0d);
        this.gesture.onMorph(this.lastX, this.lastY);
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        invalidate();
        if (this.optionsDetails == null) {
            final Context applicationContext = getContext().getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    CircleMenuView.this.lambda$openContactOptions$5(applicationContext, contactContactForRingItem, strOptionsKey);
                }
            }, "contact-details").start();
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openContactOptions$5(Context context, final SystemContacts.Contact contact, final String str) {
        final SystemContacts.Details detailsLoadDetails;
        try {
            detailsLoadDetails = SystemContacts.loadDetails(context, contact);
        } catch (Exception e) {
            return;
        } catch (Throwable t) {
            // loadDetails declares throws Throwable in source; 3.294 bytecode
            // catches only Exception here, so non-Exceptions still propagate.
            throw t instanceof Error ? (Error) t : new AssertionError(t);
        }
        if (detailsLoadDetails == null) {
            return;
        }
        post(new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                CircleMenuView.this.lambda$openContactOptions$4(str, detailsLoadDetails, contact);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openContactOptions$4(String str, SystemContacts.Details details, SystemContacts.Contact contact) {
        if (!this.open || this.optionsParent < 0 || !str.equals(this.optionsContactKey)) {
            return;
        }
        this.optionsDetails = details;
        List<RingItems.Item> listContactOptionsItems = contactOptionsItems(contact, details);
        if (listContactOptionsItems == null || listContactOptionsItems.size() <= this.items.size()) {
            return;
        }
        this.items = listContactOptionsItems;
        rebuildLetterIndex();
        int iItemCount = itemCount();
        if (iItemCount > 0) {
            this.spin.setOffset(RingMath.selectedIndex(this.spin.offset(), iItemCount));
        }
        invalidate();
    }

    private static String optionsKey(SystemContacts.Contact contact) {
        return ContactSubmenu.key(contact);
    }

    private List<RingItems.Item> contactOptionsItems(SystemContacts.Contact contact) {
        return ringItems(ContactSubmenu.baseEntries(contact));
    }

    private List<RingItems.Item> contactOptionsItems(SystemContacts.Contact contact, SystemContacts.Details details) {
        return ringItems(ContactSubmenu.entries(contact, details));
    }

    private static List<RingItems.Item> ringItems(List<ContactSubmenu.Entry> list) {
        ArrayList arrayList = new ArrayList();
        for (ContactSubmenu.Entry entry : list) {
            arrayList.add(RingItems.Item.glyph(entry.label, entry.glyph, entry.action));
        }
        return arrayList;
    }

    private boolean openInspectorMenu() {
        int iFrontIndex;
        RingZoom.onOpenSubmenu(this);
        if (this.parent < 0 || this.items == null || walkieMode() || (iFrontIndex = frontIndex()) < 0 || iFrontIndex >= this.items.size()) {
            return false;
        }
        RingItems.Item item = this.items.get(iFrontIndex);
        boolean z = item.closeTaskId >= 0 && item.lockKey != null;
        if (!z && (item.action == null || item.action.kind != 0 || item.action.text == null || item.action.text.isEmpty())) {
            return false;
        }
        this.inspectorPkg = z ? getContext().getPackageName() : item.action.text;
        this.inspectorLockKey = item.lockKey != null ? item.lockKey : this.inspectorPkg;
        this.inspectorTaskId = item.closeTaskId;
        this.inspectorLabel = item.label;
        this.inspectorMode = true;
        this.items = inspectorItems();
        this.itemsLoading = false;
        rebuildLetterIndex();
        this.spin.setOffset(0.0d);
        this.gesture.onMorph(this.lastX, this.lastY);
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        invalidate();
        return true;
    }

    private List<RingItems.Item> inspectorItems() {
        Context context = getContext();
        ArrayList arrayList = new ArrayList();
        arrayList.add(RingItems.Item.glyph(InspectorGuard.isLockedSafe(context, this.inspectorLockKey != null ? this.inspectorLockKey : this.inspectorPkg) ? "Unlock app" : "Lock app", 11, RingItems.Action.toggleLockApp(this.inspectorLockKey != null ? this.inspectorLockKey : this.inspectorPkg)));
        arrayList.add(RingItems.Item.glyph("Decompile", 33, RingItems.Action.openIntent(InspectorGuard.finderWorkspaceIntent(context, this.inspectorPkg, this.inspectorLabel, "swipe-inspector"))));
        // 3.352: swipe-down inspector menu gets Inject
        // helper directly after Decompile.
        Intent inject352 = new Intent(context, (Class<?>) InjectBridgeActivity.class);
        inject352.putExtra("control.resedit_pkg", this.inspectorPkg);
        inject352.putExtra("control.resedit_label", this.inspectorLabel);
        arrayList.add(RingItems.Item.glyph("Inject helper", 33, RingItems.Action.openIntent(inject352)));
        Intent intent = new Intent(context, (Class<?>) AppActivitiesActivity.class);
        intent.putExtra(AppActivitiesActivity.EXTRA_PACKAGE, this.inspectorPkg);
        intent.putExtra(AppActivitiesActivity.EXTRA_LABEL, this.inspectorLabel);
        arrayList.add(RingItems.Item.glyph("Activities", 5, RingItems.Action.openIntent(intent)));
        arrayList.add(RingItems.Item.glyph("Assets", 8, RingItems.Action.openIntent(AppInspectorActivity.intent(context, this.inspectorPkg, this.inspectorLabel, AppInspectorActivity.MODE_ASSETS))));
        arrayList.add(RingItems.Item.glyph("Databases", 31, RingItems.Action.openIntent(AppInspectorActivity.intent(context, this.inspectorPkg, this.inspectorLabel, AppInspectorActivity.MODE_DATABASES))));
        arrayList.add(RingItems.Item.glyph("Files", 17, RingItems.Action.openIntent(AppInspectorActivity.intent(context, this.inspectorPkg, this.inspectorLabel, AppInspectorActivity.MODE_FILES))));
        arrayList.add(RingItems.Item.glyph("Permissions", 10, RingItems.Action.openIntent(AppInspectorActivity.intent(context, this.inspectorPkg, this.inspectorLabel, AppInspectorActivity.MODE_PERMISSIONS))));
        arrayList.add(RingItems.Item.glyph("Extract APK", 29, RingItems.Action.openIntent(AppInspectorActivity.intent(context, this.inspectorPkg, this.inspectorLabel, AppInspectorActivity.MODE_EXTRACT))));
        arrayList.add(RingItems.Item.glyph("App info", 13, RingItems.Action.openIntent(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + this.inspectorPkg)))));
        if (this.appsMode == 1) {
            arrayList.add(RingItems.Item.glyph("Close", 26, RingItems.Action.closeApp(this.inspectorPkg)));
        }
        return arrayList;
    }

    // 3.359 in-call submenu: fixed center disc
    // (photo/initials, name, number, state, timer)
    // + ring actions. Indices stable.
    private List<RingItems.Item> inCallItems359() {
        ArrayList arrayList = new ArrayList();
        boolean ringing = Dialer353.callState()
                == android.telecom.Call.STATE_RINGING;
        boolean holding = Dialer353.callState()
                == android.telecom.Call.STATE_HOLDING;
        String[][] rows = {
            {ringing ? "Answer" : "End call",
             ringing ? "Answer incoming"
                     : "Hang up"},
            {"Mute", Dialer353.muted()
                    ? "Muted — tap to unmute"
                    : "Mute microphone"},
            {"Speaker", Dialer353.speakerOn()
                    ? "Speaker on" : "Speaker off"},
            {"Keypad", "DTMF keypad"},
            {holding ? "Unhold" : "Hold",
             holding ? "Resume call" : "Hold call"},
            {"Add call", "Add another caller"},
            {"Merge", "Merge into conference"},
            {"Message", "Text this number"},
            {"Record", CallRecord359.statusLine()},
            {"Transcribe", CallRecord359.transcribing()
                    ? "Stop + save transcript"
                    : "Live transcription"},
            {"Add contact",
             "Save number + photo"},
        };
        int[] glyphs = {20, 18, 2, 14, 13, 35, 5,
                12, 34, 25, 35};
        for (int i = 0; i < rows.length; i++) {
            RingItems.Item it = RingItems.Item.glyph(
                    rows[i][0], glyphs[i], null);
            it.detail = rows[i][1];
            arrayList.add(it);
        }
        return arrayList;
    }

    private void refreshInCall359() {
        if (Dialer353.inCall()) {
            this.inCallView359 = true;
            this.items = inCallItems359();
        } else {
            this.inCallView359 = false;
            this.items = dialerItems();
        }
        rebuildLetterIndex();
        invalidate();
    }

    private List<RingItems.Item> dialerItems() {
        ArrayList arrayList = new ArrayList();
        RingItems.Item itemGlyph = RingItems.Item.glyph("Delete", 34, null);
        itemGlyph.detail = "Slide down clears all";
        arrayList.add(itemGlyph);
        for (int i = 0; i < DIAL_KEYS.length; i++) {
            RingItems.Item itemNumber = RingItems.Item.number(String.valueOf(DIAL_KEYS[i]), String.valueOf(DIAL_KEYS[i]), 0, null);
            itemNumber.detail = DIAL_LETTERS[i];
            arrayList.add(itemNumber);
        }
        RingItems.Item itemGlyph2 = RingItems.Item.glyph("Add contact", 35, null);
        itemGlyph2.detail = "Save the entered number";
        arrayList.add(itemGlyph2);
        RingItems.Item itemGlyph3 = RingItems.Item.glyph("Call", 20, null);
        itemGlyph3.detail = Dialer353.inCall()
                ? "Answer / call state"
                : "5/7 digits ring in Control";
        arrayList.add(itemGlyph3);
        // 3.353 phone options in the existing
        // dialer ring (indices 15/16/17).
        RingItems.Item recents353 =
                RingItems.Item.glyph("Recents", 13, null);
        recents353.detail = "Call log";
        arrayList.add(recents353);
        RingItems.Item vm353 =
                RingItems.Item.glyph("Voicemail", 18, null);
        vm353.detail = "Carrier voicemail";
        arrayList.add(vm353);
        if (Dialer353.inCall()) {
            RingItems.Item end353 =
                    RingItems.Item.glyph("End call", 34, null);
            end353.detail = Dialer353.callStateLine();
            arrayList.add(end353);
        }
        return arrayList;
    }

    private void openDialerRing() {
        RingZoom.onOpenSubmenu(this);
        this.inspectorMode = false;
        this.inspectorPkg = null;
        this.inspectorLabel = null;
        this.optionsParent = -1;
        this.optionsChannelId = null;
        this.parent = 11;
        this.cx = RingMath.clampCenter(this.cx, reachX(), boundsWidth());
        this.cy = clampWheelY(this.cy);
        this.inCallView359 = Dialer353.inCall();
        this.items = this.inCallView359
                ? inCallItems359() : dialerItems();
        this.itemsLoading = false;
        rebuildLetterIndex();
        this.spin.setOffset(this.inCallView359 ? 0.0d : 5.0d);
        this.gesture.onMorph(this.lastX, this.lastY);
        this.dwell.reset();
        stopDwellTick();
        stopSpinTick();
        loadDialContacts();
        invalidate();
    }

    public void showDialerRing() {
        showDialerRing(null);
    }

    /** 3.353: prefilled from contact Call /
     *  ACTION_DIAL / InCallService. Regular
     *  keypad style shows the regular keypad
     *  over the same dialer state. */
    public void showDialerRing(String number) {
        if (number != null && !number.isEmpty()) {
            this.dialNumber.setLength(0);
            this.dialNumber.append(number);
        }
        showInternal(boundsWidth() / 2.0f, boundsHeight() * 0.42f, false);
        openDialerRing();
        if (Dialer353.regularKeypad(getContext())) {
            showRegularKeypad353();
        }
    }

    private void showRegularKeypad353() {
        Context ctx = getContext();
        if (!(ctx instanceof Activity)) return;
        final android.widget.TextView display =
                new android.widget.TextView(ctx);
        display.setTextSize(24f);
        display.setText(this.dialNumber.length() == 0
                ? "Dialer" : this.dialNumber.toString());
        android.widget.GridLayout grid =
                new android.widget.GridLayout(ctx);
        grid.setColumnCount(3);
        String[] keys = {"1","2","3","4","5","6",
                "7","8","9","*","0","#"};
        for (final String k : keys) {
            android.widget.Button b =
                    new android.widget.Button(ctx);
            b.setText(k);
            b.setOnClickListener(v -> {
                if (Dialer353.inCall()) {
                    Dialer353.dtmf(k.charAt(0));
                }
                if (this.dialNumber.length() < 24) {
                    this.dialNumber.append(k);
                }
                display.setText(
                        this.dialNumber.toString());
                invalidate();
            });
            grid.addView(b);
        }
        android.widget.LinearLayout col =
                new android.widget.LinearLayout(ctx);
        col.setOrientation(
                android.widget.LinearLayout.VERTICAL);
        col.addView(display);
        col.addView(grid);
        new android.app.AlertDialog.Builder(ctx)
                .setTitle(Dialer353.inCall()
                        ? "Call keypad · "
                          + Dialer353.callStateLine()
                        : "Keypad")
                .setView(col)
                .setPositiveButton(
                        Dialer353.inCall()
                                ? "End call" : "Call",
                        (d, w) -> {
                            if (Dialer353.inCall()) {
                                Dialer353.rejectOrEnd();
                            } else {
                                dialCall();
                            }
                        })
                .setNeutralButton("Delete",
                        (d, w) -> {
                            if (this.dialNumber
                                    .length() > 0) {
                                this.dialNumber
                                    .deleteCharAt(
                                        this.dialNumber
                                            .length() - 1);
                            }
                            showRegularKeypad353();
                        })
                .setNegativeButton("Ring keypad",
                        (d, w) -> invalidate())
                .show();
    }

    private void loadDialContacts() {
        if (this.dialContacts != null || this.dialContactsLoading) {
            return;
        }
        this.dialContactsLoading = true;
        final Context applicationContext = getContext().getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                CircleMenuView.this.lambda$loadDialContacts$6(applicationContext);
            }
        }, "ring-dialer-contacts").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadDialContacts$6(Context context) {
        try {
            this.dialContacts = SystemContacts.load(context);
        } catch (Throwable th) {
            this.dialContacts = null;
        }
        this.dialContactsLoading = false;
        post(new Runnable() { // from class: app.control.launcher.CircleMenuView$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                CircleMenuView.this.invalidate();
            }
        });
    }

    private void dialerChoose(int i) {
        if (this.inCallView359) {
            inCallChoose359(i);
            return;
        }
        if (i == 0) {
            if (this.dialNumber.length() > 0) {
                this.dialNumber.deleteCharAt(this.dialNumber.length() - 1);
                detentTick();
            }
            invalidate();
            return;
        }
        if (i == 14) {
            if (Dialer353.inCall()) {
                Dialer353.answer();
                this.items = dialerItems();
                invalidate();
            } else {
                dialCall();
            }
            return;
        }
        if (i == 15) {
            if (getContext() instanceof Activity) {
                Dialer353.showRecents(
                        (Activity) getContext());
            }
            return;
        }
        if (i == 16) {
            if (getContext() instanceof Activity) {
                Dialer353.showVoicemail(
                        (Activity) getContext());
            }
            return;
        }
        if (i == 17) {
            Dialer353.rejectOrEnd();
            this.items = dialerItems();
            invalidate();
            return;
        }
        if (i == 13) {
            dialAddContact();
            return;
        }
        if (i >= 1 && i <= DIAL_KEYS.length) {
            if (Dialer353.inCall()) {
                Dialer353.dtmf(DIAL_KEYS[i - 1]);
            }
            if (this.dialNumber.length() < 24) {
                this.dialNumber.append(DIAL_KEYS[i - 1]);
                detentTick();
            }
            invalidate();
        }
    }

    private void inCallChoose359(int i) {
        Context ctx = getContext();
        switch (i) {
            case 0:
                if (Dialer353.callState()
                        == android.telecom.Call
                                .STATE_RINGING) {
                    Dialer353.answer();
                } else {
                    Dialer353.rejectOrEnd();
                }
                break;
            case 1:
                Dialer353.setMuted(
                        !Dialer353.muted());
                break;
            case 2:
                Dialer353.toggleSpeaker();
                break;
            case 3:
                this.inCallView359 = false;
                this.items = dialerItems();
                rebuildLetterIndex();
                this.spin.setOffset(5.0d);
                invalidate();
                return;
            case 4:
                Dialer353.toggleHold();
                break;
            case 5:
                this.addCall359 = true;
                this.inCallView359 = false;
                this.dialNumber.setLength(0);
                this.items = dialerItems();
                rebuildLetterIndex();
                this.spin.setOffset(5.0d);
                Toast.makeText(ctx, "Dial the "
                        + "second number, tap Call, "
                        + "then Merge.", 1).show();
                invalidate();
                return;
            case 6:
                Toast.makeText(ctx,
                        Dialer353.mergeCalls(),
                        1).show();
                break;
            case 7:
                Dialer353.messageCaller(ctx);
                break;
            case 8:
                if (ctx instanceof Activity) {
                    CallRecord359.toggleRecord(
                            (Activity) ctx);
                }
                break;
            case 9:
                if (ctx instanceof Activity) {
                    CallRecord359.toggleTranscribe(
                            (Activity) ctx);
                }
                break;
            case 10:
                Dialer353.addContact(ctx);
                break;
            default:
                break;
        }
        postDelayed(() -> refreshInCall359(), 350L);
        invalidate();
    }

    private SystemContacts.Contact dialMatch(String str) {
        List<SystemContacts.Contact> list = this.dialContacts;
        SystemContacts.Contact contact = null;
        if (list == null || str.length() < 5) {
            return null;
        }
        for (SystemContacts.Contact contact2 : list) {
            if (contact2.phone != null && !contact2.phone.isEmpty()) {
                String strReplaceAll = contact2.phone.replaceAll("\\D", "");
                if (strReplaceAll.equals(str)) {
                    return contact2;
                }
                if (str.length() >= 7 && strReplaceAll.endsWith(str)) {
                    contact = contact2;
                }
                if (strReplaceAll.length() >= 7 && str.endsWith(strReplaceAll)) {
                    contact = contact2;
                }
            }
        }
        return contact;
    }

    private String dialCenterTitle() {
        return this.dialNumber.length() == 0 ? "Dialer" : dialFormat(this.dialNumber.toString());
    }

    private String dialCenterSub() {
        if (Dialer353.inCall()) {
            return Dialer353.callStateLine()
                    + " · Call answers · End call ends";
        }
        String strReplaceAll = this.dialNumber.toString().replaceAll("\\D", "");
        if (this.dialNumber.length() == 0) {
            return "Spin to a digit · let go enters it";
        }
        SystemContacts.Contact contactDialMatch = dialMatch(strReplaceAll);
        if (contactDialMatch != null) {
            return contactDialMatch.name + " · " + contactDialMatch.phone;
        }
        if (strReplaceAll.length() == 5) {
            return "5-digit Control number — Call rings in Control";
        }
        if (strReplaceAll.length() == 7) {
            return "Old 7-digit alias — still rings them in Control";
        }
        return strReplaceAll.length() + " digit" + (strReplaceAll.length() != 1 ? "s" : "") + " · tap center for back";
    }

    private static String dialFormat(String str) {
        if (str.matches("\\d{10}")) {
            return "(" + str.substring(0, 3) + ") " + str.substring(3, 6) + "-" + str.substring(6);
        }
        if (str.matches("\\d{7}")) {
            return str.substring(0, 3) + "-" + str.substring(3);
        }
        return str;
    }

    private void dialCall() {
        String string = this.dialNumber.toString();
        String strReplaceAll = string.replaceAll("\\D", "");
        if (strReplaceAll.isEmpty()) {
            Toast.makeText(getContext(), "Spin in a number first", 0).show();
            return;
        }
        boolean z = string.matches("\\d{5}") || string.matches("\\d{7}");
        Context context = getContext();
        if (!this.addCall359) {
            close();
        }
        if (z && dialMatch(strReplaceAll) == null) {
            CallManager.dialNumber(context, strReplaceAll, false);
            return;
        }
        // 3.357 direct Telecom call, no chooser tray.
        Toast.makeText(context,
                this.addCall359
                        ? Dialer353.addCall(context,
                                string)
                        : Dialer353.placeCallDirect(
                                context, string),
                1).show();
        this.addCall359 = false;
    }

    private void dialAddContact() {
        String string = this.dialNumber.toString();
        Context context = getContext();
        close();
        try {
            Intent intent = new Intent("android.intent.action.INSERT");
            intent.setType("vnd.android.cursor.dir/contact");
            if (!string.isEmpty()) {
                intent.putExtra("phone", string);
            }
            if (!(context instanceof Activity)) {
                intent.addFlags(268435456);
            }
            context.startActivity(intent);
        } catch (Throwable th) {
            Toast.makeText(context, "Add contact failed: " + th.getMessage(), 1).show();
        }
    }

    private void choose(int i) {
        if (LocationMenu305.ringChoose(this, i) || CameraMenu294.ringChoose(this, i) || SettingsRing.ringChoose(this, i)) {
            return;
        }
        if (this.parent < 0) {
            int iDisplayToInternal = Modules.displayToInternal(i, Modules.locationOnCached(), Modules.cameraOnCached());
            if (iDisplayToInternal == -2) {
                LocationPin287.openMaps(this);
                return;
            }
            if (iDisplayToInternal == -3) {
                CameraMenu294.openSubmenu(this);
                return;
            }
            if (iDisplayToInternal == 3 || iDisplayToInternal == 2 || iDisplayToInternal == 6 || iDisplayToInternal == 10) {
                openSubRing(iDisplayToInternal);
                return;
            }
            if (iDisplayToInternal == 11) {
                openDialerRing();
                return;
            }
            if (iDisplayToInternal == 9) {
                close();
                if (this.listener != null) {
                    this.listener.onChoose(iDisplayToInternal);
                    return;
                }
                return;
            }
            if (iDisplayToInternal == 14) {
                this.parent = 14;
                this.customTitle = "Search";
                this.items = new ArrayList();
                RingItems.Item itemGlyph = RingItems.Item.glyph("Type to search", 25, null);
                itemGlyph.detail = "Apps · Contacts · Messages · Files · Websites";
                this.items.add(itemGlyph);
                this.itemsLoading = false;
                rebuildLetterIndex();
                this.spin.setOffset(0.0d);
                this.dwell.reset();
                stopDwellTick();
                stopSpinTick();
                invalidate();
                if (this.listener != null) {
                    this.listener.onChoose(iDisplayToInternal);
                    return;
                }
                return;
            }
            close();
            if (this.listener != null) {
                this.listener.onChoose(iDisplayToInternal);
                return;
            }
            return;
        }
        if (this.items == null || i < 0 || i >= this.items.size()) {
            return;
        }
        if (dialerMode()) {
            dialerChoose(i);
            return;
        }
        if (walkieMode()) {
            if (this.walkieSubmenu381) {
                RingItems.Item subItem = this.items.get(i);
                if (subItem.action != null
                        && subItem.action.kind == 17
                        && subItem.action.runnable != null) {
                    subItem.action.runnable.run();
                    // Refresh state labels (private/
                    // public, listeners, subscribe,
                    // mute) keeping selection.
                    java.util.List<RingItems.Item> sub =
                            this.walkieHost
                                    .channelSubmenuItems381(
                                            this.walkieSubmenuEncoded381);
                    if (sub != null && !sub.isEmpty()) {
                        this.items = sub;
                        rebuildLetterIndex();
                        this.spin.setOffset(Math.min(i,
                                sub.size() - 1));
                        invalidate();
                    }
                }
                return;
            }
            if (openWalkieSubmenu381()) {
                return;
            }
            tuneFrontChannel();
            return;
        }
        RingItems.Item item = this.items.get(i);
        if (item.divider) {
            jumpToCategory(i, SystemClock.uptimeMillis());
            return;
        }
        if ((this.parent == 10 || this.parent == 12 || this.parent == 14) && this.optionsParent < 0 && contactForRingItem(item) != null) {
            openContactOptionsGuarded(i);
            return;
        }
        if (item.action != null && (item.action.kind == 15 || (item.action.kind == 1 && MessagesActivity.isMessagesIntent(item.action.intent) && this.optionsParent == 12))) {
            if (this.optionsParent == 12 && this.optionsChannelId != null && !this.optionsChannelId.isEmpty() && this.source != null) {
                String str = this.optionsChannelId;
                close();
                this.source.onLeafAction(RingItems.Action.openConvo(str));
                return;
            } else if (item.action.kind == 15) {
                RingItems.Action action = item.action;
                close();
                if (this.source != null) {
                    this.source.onLeafAction(action);
                    return;
                }
                return;
            }
        }
        if (item.action == null) {
            return;
        }
        if (this.parent == 3 && this.source != null && (item.action.kind == 9 || item.action.kind == 10)) {
            this.inspectorMode = false;
            this.inspectorPkg = null;
            this.inspectorLabel = null;
            this.appsMode = item.action.kind == 9 ? 1 : 2;
            this.items = this.source.appsItemsFor(this.appsMode);
            this.itemsLoading = this.items == null;
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            this.gesture.onMorph(this.lastX, this.lastY);
            this.dwell.reset();
            stopDwellTick();
            stopSpinTick();
            invalidate();
            return;
        }
        if (item.action.kind == 16) {
            boolean z = LockedApps.toggle(getContext(), item.action.text);
            Toast.makeText(getContext(), (z ? "Locked " : "Unlocked ") + (this.inspectorLabel != null ? this.inspectorLabel : item.action.text) + (z ? " — survives Close all, cleanup and suspension in Control. Samsung's own Close all can still close it." : ""), 1).show();
            this.items = inspectorItems();
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            invalidate();
            return;
        }
        if (item.action.kind == 18) {
            String str2 = item.action.text;
            String str3 = this.inspectorLabel;
            if (this.inspectorTaskId >= 0) {
                OpenApps.closeWindow(getContext(), this.inspectorTaskId, str3);
            } else {
                OpenApps.closeOne(getContext(), str2, str3);
            }
            this.inspectorTaskId = -1;
            this.inspectorLockKey = null;
            this.inspectorMode = false;
            this.inspectorPkg = null;
            this.inspectorLabel = null;
            if (this.source != null) {
                this.items = this.source.appsItemsFor(1);
                this.itemsLoading = this.items == null;
            }
            rebuildLetterIndex();
            this.spin.setOffset(0.0d);
            invalidate();
            return;
        }
        close();
        if (item.action.kind == 17 && item.action.runnable != null) {
            item.action.runnable.run();
        } else if (this.source != null) {
            this.source.onLeafAction(item.action);
        }
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        double d;
        if (this.open) {
            long jNanoTime = System.nanoTime();
            RingZoom.noteDraw(this);
            try {
                drawMenu(canvas);
                RingZoom.afterDraw(this, canvas);
            } catch (Throwable th) {
                // 3.326: swallowed draw abort must
                // be diagnosable (3.325 main-ring
                // NPE hid here every frame).
                if (!mainRingBreadcrumb326) {
                    mainRingBreadcrumb326 = true;
                    StartupGuard.breadcrumb(getContext(),
                            "main-ring-repair-3.326 draw-abort "
                            + th.getClass().getSimpleName());
                }
                RingZoom.afterDraw(this, canvas);
            }
            double dNanoTime = (System.nanoTime() - jNanoTime) / 1000000.0d;
            if (this.lastFrameNano > 0) {
                double d2 = (jNanoTime - this.lastFrameNano) / 1000000.0d;
                if (d2 > 0.0d && d2 < 250.0d) {
                    if (this.frameIntervalEmaMs == 0.0d) {
                        d = d2;
                    } else {
                        d = (this.frameIntervalEmaMs * 0.9d) + (d2 * 0.1d);
                    }
                    this.frameIntervalEmaMs = d;
                    if (d2 > 24.0d) {
                        this.droppedFrames++;
                    }
                }
            }
            this.lastFrameNano = jNanoTime;
            this.frameMsEma = this.frameCount == 0 ? dNanoTime : (this.frameMsEma * 0.9d) + (0.1d * dNanoTime);
            if (dNanoTime > this.frameMsWorst) {
                this.frameMsWorst = dNanoTime;
            }
            int i = this.frameCount + 1;
            this.frameCount = i;
            if (i % 30 == 0) {
                perfSnapshot = String.format(Locale.US, "%.0f fps (frame %.1fms) draw avg %.2fms worst %.2fms dropped %d pucks %d/%d", Double.valueOf(this.frameIntervalEmaMs > 0.0d ? 1000.0d / this.frameIntervalEmaMs : 0.0d), Double.valueOf(this.frameIntervalEmaMs), Double.valueOf(this.frameMsEma), Double.valueOf(this.frameMsWorst), Integer.valueOf(this.droppedFrames), Integer.valueOf(this.lastDrawnPucks), Integer.valueOf(this.lastTotalPucks));
            }
        }
    }

    private void drawMenu(Canvas canvas) {
        canvas.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, getWidth(), getHeight(), this.scrimPaint);
        // 3.335 (Tim): Wiggle Stereoscopy.
        // Ring alternates 3 horizontal-angle
        // views (-1/0/+1) in a locked loop
        // at 10-15 fps (default 12, each
        // angle ~83ms): foreground pucks/
        // mini/dock/label shift +amplitude,
        // backdrop/hologram layers shift
        // opposite at half amplitude, brain
        // reads depth/parallax pop with the
        // wireframe interference. Input is
        // NOT offset (hit roads unchanged,
        // amplitude is a few dp). Pulse
        // redraw (~30fps settled) drives
        // steps; Power Saver / animator
        // scale off = still centre view
        // (battery cap). OFF = clean ring.
        float wiggleX335 = 0f;
        String wiggleMode335 =
                IconPacks.WIGGLE_OFF;
        try {
            wiggleMode335 = IconPacks
                    .wiggleMode335(getContext());
            if (pulseAllowed()) {
                wiggleX335 = Ui.dp(getContext(),
                        IconPacks
                                .wiggleOffsetDp335(
                                        getContext(),
                                        SystemClock
                                                .uptimeMillis()));
            }
        } catch (Throwable ignored) {
            wiggleX335 = 0f;
        }
        // Modes (Tim): wireframe-stereowiggle
        // = globe layers only (RingZoom
        // offsets the globe, icons still);
        // wireframe-icon = both together
        // (foreground +x, backdrop -x/2);
        // wireframe-icon-depth = depth icon
        // background -x/2, wireframe
        // foreground (RingZoom globe extra
        // +1.5x, net +x), backdrop -x.
        // 3.336 (Tim screenshot: "icons came
        // out of the ring"): NO whole-canvas
        // foreground/background wiggle
        // translate. Pucks, platform,
        // backdrop, mini, dock, slider and
        // label all draw in ONE transform so
        // icons stay in their ring pucks;
        // wiggle amplitude is applied only
        // as local parallax inside each
        // disc (RingZoom globe layer,
        // capped to a fraction of disc
        // radius). Input exact.
        RingZoom.beforeDraw(this, canvas);
        drawPucks(canvas);
        drawCenterLabel(canvas);
        RingZoom.afterDraw(this, canvas);
        if (walkieMode()) {
            drawWalkieWave383(canvas);
            drawWalkieLcd(canvas);
            drawWalkieLock382(canvas);
        }
        if (walkieMode()) {
            drawWalkiePtt(canvas);
        }
        if (!CameraModule313.viewing319()) {
            drawSlideArea(canvas);
            if (this.letterIndexVisible) {
                drawLetterIndex(canvas);
            }
            if (submenuStripVisible()) {
                drawSubmenuStrip(canvas);
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:103:0x01d6  */
    /* JADX WARN: Code duplicated, block: B:105:0x01de  */
    /* JADX WARN: Code duplicated, block: B:106:0x01e1  */
    /* JADX WARN: Code duplicated, block: B:109:0x01ea  */
    /* JADX WARN: Code duplicated, block: B:110:0x01ed  */
    /* JADX WARN: Code duplicated, block: B:117:0x0205  */
    /* JADX WARN: Code duplicated, block: B:120:0x0226  */
    /* JADX WARN: Code duplicated, block: B:121:0x0277  */
    /* JADX WARN: Code duplicated, block: B:123:0x029a  */
    /* JADX WARN: Code duplicated, block: B:124:0x02a1  */
    /* JADX WARN: Code duplicated, block: B:129:0x02ab  */
    /* JADX WARN: Code duplicated, block: B:136:0x02ec  */
    /* JADX WARN: Code duplicated, block: B:142:0x0300  */
    /* JADX WARN: Code duplicated, block: B:148:0x0313  */
    /* JADX WARN: Code duplicated, block: B:154:0x0324  */
    /* JADX WARN: Code duplicated, block: B:157:0x033a  */
    /* JADX WARN: Code duplicated, block: B:163:0x0344 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:99:0x01c8  */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r12v15 */
    /* JADX WARN: Type inference failed for: r12v17 */
    /* JADX WARN: Type inference failed for: r12v26 */
    /* JADX WARN: Type inference failed for: r12v27 */
    /* JADX WARN: Type inference failed for: r12v31 */
    /* JADX WARN: Type inference failed for: r12v7 */
    /* JADX WARN: Type inference failed for: r19v2 */
    /* JADX WARN: Type inference failed for: r19v3 */
    /* JADX WARN: Type inference failed for: r19v4 */
    /* JADX WARN: Type inference failed for: r1v6, types: [android.text.TextPaint] */
    /* JADX WARN: Type inference failed for: r20v0 */
    /* JADX WARN: Type inference failed for: r20v1 */
    /* JADX WARN: Type inference failed for: r20v2 */
    /* JADX WARN: Type inference failed for: r2v8, types: [boolean] */
    /* JADX WARN: Type inference failed for: r3v10 */
    /* JADX WARN: Type inference failed for: r3v11 */
    /* JADX WARN: Type inference failed for: r3v16 */
    /* JADX WARN: Type inference failed for: r3v20 */
    /* JADX WARN: Type inference failed for: r3v21 */
    /* JADX WARN: Type inference failed for: r3v22 */
    /* JADX WARN: Type inference failed for: r3v26 */
    /* JADX WARN: Type inference failed for: r3v51 */
    /* JADX WARN: Type inference failed for: r3v52 */
    /* JADX WARN: Type inference failed for: r3v53 */
    /* JADX WARN: Type inference failed for: r3v6 */
    /* JADX WARN: Type inference failed for: r3v7 */
    /* JADX WARN: Type inference failed for: r3v8 */
    /* JADX WARN: Type inference failed for: r7v0 */
    /* JADX WARN: Type inference failed for: r7v1 */
    /* JADX WARN: Type inference failed for: r7v16 */
    /* JADX WARN: Type inference failed for: r8v0 */
    /* JADX WARN: Type inference failed for: r8v1 */
    /* JADX WARN: Type inference failed for: r8v20 */
    private void drawSubmenuStrip(Canvas canvas) {
        boolean r3;
        int i;
        int i2;
        String str;
        int i3;
        boolean r4;
        boolean r12;
        float f;
        float fDp;
        float f3;
        float fDp2;
        int i4;
        int i5;
        int i6;
        int i7;
        int i8;
        int i9;
        int i10;
        int iSpectrumColor;
        float f4;
        float f5;
        int i11;
        boolean z3;
        TextPaint textPaint;
        float fDp3;
        float fMax;
        float fMeasureText;
        String str2;
        int i12;
        RectF rectFSubmenuStripRect = submenuStripRect();
        this.fill.setColor(Ui.SURFACE);
        this.fill.setAlpha(255);
        float fHeight = rectFSubmenuStripRect.height() / 2.0f;
        canvas.drawRoundRect(rectFSubmenuStripRect, fHeight, fHeight, this.fill);
        this.stroke.setColor(Ui.LINE);
        this.stroke.setAlpha(200);
        this.stroke.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        canvas.drawRoundRect(rectFSubmenuStripRect, fHeight, fHeight, this.stroke);
        List<Integer> listSearchDividerIndices = searchDividerIndices();
        boolean zDialerMode = dialerMode();
        int i13 = 14;
        int i14 = (zDialerMode || this.parent != 14 || listSearchDividerIndices.isEmpty()) ? 0 : 1;
        int i15 = (!zDialerMode && i14 == 0 && contextualStrip()) ? 1 : 0;
        int iMax = Math.max(1, submenuIconCount());
        float fWidth = rectFSubmenuStripRect.width() / iMax;
        int iFrontIndex = frontIndex();
        // M3 parity 3.321 dock window: camera strip max 7 cells centred
        int iStart321 = 0;
        int iVisible321 = iMax;
        if ((this.parent == 15 || (this.parent == 10 && this.optionsParent < 0)) && iMax > 7) {
            iVisible321 = 7;
            iStart321 = Math.max(0, Math.min(iFrontIndex - 3, iMax - 7));
            fWidth = rectFSubmenuStripRect.width() / 7;
        }
        int i16 = 0;
        while (i16 < iMax) {
            int iSlot321 = i16 - iStart321;
            if (iSlot321 < 0 || iSlot321 >= iVisible321) {
                i16++;
                continue;
            }
            float f6 = ((iSlot321 + 0.5f) * fWidth) + rectFSubmenuStripRect.left;
            if (zDialerMode) {
                if (i16 == 0) {
                    i12 = 34;
                    str2 = "Delete";
                } else if (i16 == 13) {
                    i12 = 35;
                    str2 = "Add";
                } else if (i16 == i13) {
                    i12 = 20;
                    str2 = "Call";
                } else {
                    str2 = DIAL_LETTERS[i16 - 1];
                    i12 = -1;
                }
                boolean r20 = iFrontIndex == i16;
                i2 = i16 + AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS;
                i = i12;
                str = str2;
                r4 = r20;
            } else if (i14 != 0) {
                int iIntValue = listSearchDividerIndices.get(i16).intValue();
                RingItems.Item item = this.items.get(iIntValue);
                i = item.glyph;
                String str3 = item.label == null ? "" : item.label;
                int i17 = i16 + 1;
                boolean r5 = iFrontIndex >= iIntValue && iFrontIndex < (i17 < listSearchDividerIndices.size() ? listSearchDividerIndices.get(i17).intValue() : Integer.MAX_VALUE);
                i2 = iIntValue + 1000;
                str = str3;
                r4 = r5;
            } else if (i15 != 0) {
                int i18 = this.stripCats.get(i16)[0];
                String str4 = this.stripCatLabels.get(i16);
                int i19 = this.stripCats.get(i16)[1];
                int i20 = i16 + 1;
                if (i20 < this.stripCats.size()) {
                    i3 = this.stripCats.get(i20)[1];
                } else {
                    i3 = Integer.MAX_VALUE;
                }
                boolean r13 = (this.parent == 10 && this.optionsParent < 0)
                        ? iFrontIndex == i19
                        : !((iFrontIndex < i19 || iFrontIndex >= i3) && (iFrontIndex < 0 || this.items == null || iFrontIndex >= this.items.size() || this.items.get(iFrontIndex).glyph != i18));
                int i21 = i19 + 2000;
                i = i18;
                str = str4;
                r4 = r13;
                i2 = i21;
            } else {
                int i22 = GLYPHS[i16];
                String str5 = LABELS[i16];
                int i23 = this.parent;
                if (i23 >= 0) {
                    if (i23 >= 6 && i23 <= 11) {
                        i23++;
                    }
                    r3 = i23 == i16;
                } else {
                    r3 = iFrontIndex == i16;
                }
                i = i22;
                i2 = i16;
                str = str5;
                r4 = r3;
            }
            boolean r19 = i2 == this.submenuIconCandidate;
            if (i2 == this.stripSelectedIcon && this.parent == this.stripSelectedParent) {
                r12 = true;
            } else {
                r12 = r4;
            }
            // M2: jadx duplicated this draw tail (candidate copy + generic copy
            // with 'selected' inverted); 3.294 bytecode has one tail where every
            // highlight condition is (selected || candidate). Restored to match.
            boolean highlighted = r12 || r19;
            Context context = getContext();
            // 3.335 slider icons only (Tim): no text
            // labels under slider icons, so icons are
            // larger and centred in the strip; the
            // selected pin/pill label above the slider
            // and alphabet letters are unchanged.
            // 3.337 (Tim): bigger still (24/36/42dp
            // in the 60dp strip), capped by cell
            // width so the 14-icon main strip and
            // dialer never overlap neighbours;
            // fewer-icon submenus get full size.
            f = r19 ? 42.0f : r12 ? 36.0f : 24.0f;
            float cellDp337 = fWidth
                    / Math.max(1.0f,
                            Ui.dp(context, 1.0f));
            float cap337 = cellDp337
                    * (r19 ? 1.5f
                            : r12 ? 1.25f : 0.95f);
            if (f > cap337) {
                f = Math.max(12.0f, cap337);
            }
            fDp = Ui.dp(context, f);
            fDp2 = rectFSubmenuStripRect.centerY();
            if (highlighted) {
                Paint paint = this.fill;
                if (IconPacks.spectrumEnabled()) {
                    i4 = Ui.SURFACE;
                } else {
                    i4 = Ui.ACCENT;
                }
                paint.setColor(i4);
                this.fill.setAlpha(r19 ? 255 : 200);
                canvas.drawCircle(f6, fDp2, Math.min(0.72f * fDp, (rectFSubmenuStripRect.height() / 2.0f) - Ui.dp(getContext(), 2.0f)), this.fill);
            }
            Paint paint3 = this.stroke;
            if (highlighted) {
                i6 = Ui.ACCENT_INK;
            } else {
                i6 = Ui.TEXT;
            }
            paint3.setColor(i6);
            this.stroke.setAlpha(255);
            this.stroke.setStrokeWidth(Math.max(1.4f, fDp * 0.09f));
            RingItems.Item stripItem332 = (i15 != 0 && this.items != null
                    && this.stripCats.get(i16)[1] < this.items.size())
                    ? this.items.get(this.stripCats.get(i16)[1]) : null;
            if (stripItem332 != null && stripItem332.initials != null) {
                // 3.332 dock: contact photo round,
                // else initials centred spectrum.
                Drawable stripPhoto332 = stripItem332.resolveIcon();
                if (stripPhoto332 != null) {
                    int save332 = canvas.save();
                    try {
                        android.graphics.Path clip332 = new android.graphics.Path();
                        clip332.addCircle(f6, fDp2, fDp * 0.46f, android.graphics.Path.Direction.CW);
                        canvas.clipPath(clip332);
                        float art332 = fDp * 0.56f;
                        this.scratchRect.set(f6 - art332, fDp2 - art332, f6 + art332, fDp2 + art332);
                        this.bitmapPaint.setAlpha(255);
                        canvas.drawBitmap(iconBitmap(stripPhoto332), (Rect) null, this.scratchRect, this.bitmapPaint);
                    } finally {
                        canvas.restoreToCount(save332);
                    }
                } else {
                    this.centerSub.setTextAlign(Paint.Align.CENTER);
                    this.centerSub.setTextSize(fDp * (stripItem332.initials.length() > 1 ? 0.62f : 0.78f));
                    this.centerSub.setColor(IconPacks.spectrumEnabled()
                            ? IconPacks.spectrumColor(this.stripCats.get(i16)[1], Math.max(1, this.items.size()))
                            : (highlighted ? Ui.ACCENT_INK : Ui.TEXT));
                    this.centerSub.setAlpha(255);
                    this.centerSub.setFakeBoldText(true);
                    canvas.drawText(stripItem332.initials, f6, fDp2 + (fDp * 0.24f), this.centerSub);
                    this.centerSub.setFakeBoldText(false);
                }
                i10 = i16;
                i8 = iMax;
                i9 = 255;
                f4 = f6;
            } else if (i >= 0) {
                float f8 = fDp * 0.82f;
                Paint paint4 = this.stroke;
                int i24 = i14;
                int i25 = (zDialerMode ? 1 : 0) + i24 + i24;
                int i26 = i15;
                int i27 = i26 + i26;
                int color = paint4.getColor();
                int i28 = i;
                i9 = 255;
                int i29 = i16;
                i8 = iMax;
                // 3.327: Mac pack in dock/slider strip
                // too (round, full-bleed); other packs
                // keep glyph + detail badge.
                if (HolographicIcons328.selected(getContext())) {
                    HolographicIcons328.draw(canvas, str, i28, f6, fDp2, f8 * 1.18f, 255, true, false, IconPacks.spectrumColor(i29, i8));
                } else if (!PersonalIcons325.drawRound(getContext(), canvas, str, f6, fDp2, f8 * 1.18f, 255)) {
                    PageGlyphs.draw(canvas, i28, f6, fDp2, f8, paint4, i29, i8);
                    CustomIcons291.drawDockBadge292(getContext(), canvas, str, i16, f6, fDp2, f8, color, i25 + i27 + i27);
                }
                i10 = i29;
                f4 = f6;
            } else {
                i7 = i16;
                i8 = iMax;
                i9 = 255;
                this.centerSub.setTextAlign(Paint.Align.CENTER);
                this.centerSub.setTextSize(0.95f * fDp);
                TextPaint textPaint2 = this.centerSub;
                if (IconPacks.spectrumEnabled()) {
                    i10 = i7;
                    iSpectrumColor = IconPacks.spectrumColor(i10, i8);
                } else {
                    i10 = i7;
                    if (highlighted) {
                        iSpectrumColor = Ui.ACCENT;
                    } else {
                        iSpectrumColor = Ui.TEXT;
                    }
                }
                textPaint2.setColor(iSpectrumColor);
                this.centerSub.setAlpha(255);
                this.centerSub.setFakeBoldText(true);
                f4 = f6;
                canvas.drawText(String.valueOf(DIAL_KEYS[i10 - 1]), f4, fDp2 + (fDp * 0.34f), this.centerSub);
                this.centerSub.setFakeBoldText(false);
            }
            // 3.335: slider label text removed (icons only).
            i16 = i10 + 1;
            iMax = i8;
            i13 = 14;
        }
        this.centerSub.setFakeBoldText(false);
        this.fill.setAlpha(255);
        this.stroke.setAlpha(255);
    }

    private void drawLetterCallout(Canvas canvas) {
        int iSpectrumColor;
        String str;
        if (!this.fingerDown || this.activeLetter < 0 || !this.letterIndexVisible) {
            return;
        }
        float fDp = Ui.dp(getContext(), 40.0f);
        float fMax = Math.max(Ui.dp(getContext(), 4.0f) + fDp, Math.min((boundsWidth() - fDp) - Ui.dp(getContext(), 4.0f), this.lastX));
        float fDp2 = this.lastY - Ui.dp(getContext(), 164.0f);
        if (fDp2 < Ui.dp(getContext(), 8.0f) + fDp) {
            fDp2 = Ui.dp(getContext(), 8.0f) + fDp;
        }
        if (IconPacks.spectrumEnabled()) {
            iSpectrumColor = IconPacks.spectrumColor(this.activeLetter, 26);
        } else {
            iSpectrumColor = Ui.ACCENT;
        }
        this.stroke.setColor(iSpectrumColor);
        this.stroke.setAlpha(220);
        this.stroke.setStrokeWidth(Ui.dp(getContext(), 3.0f));
        canvas.drawLine(fMax, fDp2 + (0.8f * fDp), this.lastX, this.lastY - Ui.dp(getContext(), 18.0f), this.stroke);
        this.fill.setColor(iSpectrumColor);
        this.fill.setAlpha(255);
        canvas.drawCircle(fMax, fDp2, fDp, this.fill);
        this.stroke.setColor(Ui.ACCENT_INK);
        this.stroke.setAlpha(255);
        this.stroke.setStrokeWidth(Ui.dp(getContext(), 2.0f));
        canvas.drawCircle(fMax, fDp2, fDp, this.stroke);
        this.centerSub.setTextAlign(Paint.Align.CENTER);
        this.centerSub.setColor(Ui.ACCENT_INK);
        this.centerSub.setAlpha(255);
        this.centerSub.setFakeBoldText(true);
        this.centerSub.setTextSize(Ui.dp(getContext(), 44.0f));
        canvas.drawText(String.valueOf((char) (this.activeLetter + 65)), fMax, Ui.dp(getContext(), 15.0f) + fDp2, this.centerSub);
        this.centerSub.setFakeBoldText(false);
        int iFrontIndex = frontIndex();
        if (iFrontIndex >= 0 && this.items != null && iFrontIndex < this.items.size() && (str = this.items.get(iFrontIndex).label) != null && !str.isEmpty()) {
            this.centerSub.setTextSize(Ui.dp(getContext(), 17.0f));
            this.centerSub.setColor(-1);
            this.centerSub.setFakeBoldText(true);
            String strEllipsize = ellipsize(str, new TextPaint(this.centerSub), boundsWidth() * 0.7f);
            float fMeasureText = this.centerSub.measureText(strEllipsize);
            float fDp3 = Ui.dp(getContext(), 16.0f);
            float f = fMeasureText / 2.0f;
            float f2 = fDp2 + fDp;
            RectF rectF = new RectF((fMax - f) - fDp3, Ui.dp(getContext(), 4.0f) + f2, f + fMax + fDp3, f2 + Ui.dp(getContext(), 34.0f));
            this.fill.setColor(-16777216);
            this.fill.setAlpha(NfcShare.INS_COMMIT);
            canvas.drawRoundRect(rectF, rectF.height() / 2.0f, rectF.height() / 2.0f, this.fill);
            this.stroke.setColor(iSpectrumColor);
            this.stroke.setAlpha(255);
            this.stroke.setStrokeWidth(Ui.dp(getContext(), 1.6f));
            canvas.drawRoundRect(rectF, rectF.height() / 2.0f, rectF.height() / 2.0f, this.stroke);
            canvas.drawText(strEllipsize, fMax, rectF.bottom - Ui.dp(getContext(), 11.0f), this.centerSub);
            this.centerSub.setFakeBoldText(false);
        }
        this.fill.setAlpha(255);
        this.stroke.setAlpha(255);
    }

    /* JADX WARN: Code duplicated, block: B:37:0x00d3  */
    static String alphabetAlignMarker334() {
        return "alphabet-align-3.334";
    }

    static String sliderIconsOnlyMarker335() {
        return "slider-icons-only-3.335 slider-icons-bigger-3.337";
    }

    private void drawLetterIndex(Canvas canvas) {
        int i;
        float fDp;
        float f;
        int iSpectrumColor;
        int i2;
        Drawable drawableResolveIcon;
        String str;
        char upperCase;
        if (this.items == null) {
            return;
        }
        RectF rectFLetterIndexRect = letterIndexRect();
        float fWidth = rectFLetterIndexRect.width() / 26.0f;
        int iFrontIndex = frontIndex();
        boolean z = false;
        if (iFrontIndex >= 0 && iFrontIndex < this.items.size() && (str = this.items.get(iFrontIndex).label) != null && !str.isEmpty() && (upperCase = Character.toUpperCase(str.charAt(0))) >= 'A' && upperCase <= 'Z') {
            i = upperCase - 'A';
        } else {
            i = -1;
        }
        // 3.334 alphabet alignment (Tim screenshot):
        // icon diameter was fixed 16dp in a ~12.5dp
        // letter cell (art scaled 1.22x), so icons
        // overlapped neighbours and read shifted
        // against their letters; magnification lifted
        // the letter alone into the icon row/dock
        // labels. Now one cell geometry for touch,
        // icon and letter: icon fits its cell, letter
        // centred under it on the same x, active pair
        // magnifies together, selected column pill.
        float baseBaseline334 = rectFLetterIndexRect.bottom
                - Ui.dp(getContext(), 6.0f);
        float iconCy334 = rectFLetterIndexRect.top
                + Ui.dp(getContext(), 15.0f);
        float baseIconR334 = Math.min(
                Ui.dp(getContext(), 8.0f),
                Math.max(Ui.dp(getContext(), 4.0f),
                        (fWidth - Ui.dp(getContext(),
                                2.0f)) / 2.0f));
        int focus334 = this.fingerDown
                && this.activeLetter >= 0
                ? this.activeLetter : i;
        this.centerSub.setTextAlign(Paint.Align.CENTER);
        int i3 = 0;
        while (i3 < 26) {
            float f6 = rectFLetterIndexRect.left
                    + ((i3 + 0.5f) * fWidth);
            boolean z2 = this.letterFirst[i3] >= 0;
            int dist334 = focus334 < 0 ? 99
                    : Math.abs(i3 - focus334);
            float lift334;
            float text334;
            float iconR334;
            if (this.fingerDown && dist334 == 0) {
                lift334 = Ui.dp(getContext(), 6.0f);
                text334 = 20.0f;
                iconR334 = Math.min(
                        Ui.dp(getContext(), 11.0f),
                        fWidth * 0.70f);
            } else if (this.fingerDown
                    && dist334 == 1) {
                lift334 = Ui.dp(getContext(), 3.0f);
                text334 = 15.0f;
                iconR334 = baseIconR334;
            } else if (this.fingerDown
                    && dist334 == 2) {
                lift334 = Ui.dp(getContext(), 1.0f);
                text334 = 12.5f;
                iconR334 = baseIconR334 * 0.92f;
            } else {
                lift334 = 0.0f;
                text334 = i3 == i ? 13.0f : 11.0f;
                iconR334 = baseIconR334;
            }
            boolean selected334 = i3 == i
                    || i3 == this.activeLetter;
            int color334;
            if (selected334
                    && IconPacks.spectrumEnabled()) {
                color334 = IconPacks.spectrumColor(
                        i3, 26);
            } else {
                color334 = selected334
                        ? Ui.ACCENT : Ui.DIM;
            }
            if (selected334) {
                this.fill.setColor(color334);
                this.fill.setAlpha(52);
                float pillW334 = Math.max(fWidth,
                        Ui.dp(getContext(), 15.0f));
                RectF pill334 = new RectF(
                        f6 - pillW334 / 2.0f,
                        rectFLetterIndexRect.top
                                + Ui.dp(getContext(),
                                        2.0f),
                        f6 + pillW334 / 2.0f,
                        rectFLetterIndexRect.bottom
                                - Ui.dp(getContext(),
                                        2.0f));
                canvas.drawRoundRect(pill334,
                        pillW334 / 2.0f,
                        pillW334 / 2.0f, this.fill);
                this.fill.setAlpha(255);
            }
            float cy334 = iconCy334 - lift334;
            if (z2 && (drawableResolveIcon = this.items
                    .get(this.letterFirst[i3])
                    .resolveIcon()) != null) {
                int save334 = canvas.save();
                try {
                    android.graphics.Path clip334 =
                            new android.graphics.Path();
                    clip334.addCircle(f6, cy334,
                            iconR334,
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipPath(clip334);
                    float art334 = iconR334 * 1.18f;
                    this.scratchRect.set(
                            f6 - art334, cy334 - art334,
                            f6 + art334, cy334 + art334);
                    this.bitmapPaint.setAlpha(
                            selected334 ? 255
                                    : z2 ? 225 : 120);
                    canvas.drawBitmap(
                            iconBitmap(
                                    drawableResolveIcon),
                            (Rect) null,
                            this.scratchRect,
                            this.bitmapPaint);
                    this.bitmapPaint.setAlpha(255);
                } finally {
                    canvas.restoreToCount(save334);
                }
            } else if (z2) {
                // App group exists but no artwork:
                // spectrum dot centred in the cell,
                // never a blank/shifted slot.
                this.fill.setColor(color334);
                this.fill.setAlpha(selected334
                        ? 255 : 170);
                canvas.drawCircle(f6, cy334,
                        Math.max(Ui.dp(getContext(),
                                2.5f), iconR334 * 0.42f),
                        this.fill);
                this.fill.setAlpha(255);
            }
            this.centerSub.setTextSize(
                    Ui.dp(getContext(), text334));
            this.centerSub.setColor(color334);
            this.centerSub.setAlpha(selected334
                    ? 255 : z2 ? 220 : 90);
            this.centerSub.setFakeBoldText(selected334);
            canvas.drawText(String.valueOf(
                    (char) (i3 + 65)), f6,
                    baseBaseline334 - lift334,
                    this.centerSub);
            i3++;
        }
        this.centerSub.setFakeBoldText(false);
        this.centerSub.setAlpha(255);
    }

    private void drawSlideArea(Canvas canvas) {
        if (Ui.showRingSlider(getContext())) {
            RectF rectFSlideAreaRect = slideAreaRect();
            float fCenterY = rectFSlideAreaRect.centerY();
            float fDp = Ui.dp(getContext(), 6.0f);
            float f = fDp / 2.0f;
            float f2 = fCenterY - f;
            this.fill.setColor(Ui.DIM);
            this.fill.setAlpha(90);
            canvas.drawRoundRect(new RectF(rectFSlideAreaRect.left, f2, rectFSlideAreaRect.right, fDp + f2), f, f, this.fill);
            int iItemCount = itemCount();
            if (iItemCount > 0) {
                float fOffset = (float) (this.spin.offset() / ((double) iItemCount));
                float fFloor = rectFSlideAreaRect.left + ((fOffset - ((float) Math.floor(fOffset))) * rectFSlideAreaRect.width());
                float fDp2 = Ui.dp(getContext(), 16.0f);
                this.fill.setColor(Ui.ACCENT);
                this.fill.setAlpha(255);
                canvas.drawCircle(fFloor, fCenterY, fDp2, this.fill);
                this.stroke.setColor(Ui.ACCENT_INK);
                this.stroke.setAlpha(255);
                this.stroke.setStrokeWidth(Ui.dp(getContext(), 2.0f));
                canvas.drawCircle(fFloor, fCenterY, fDp2, this.stroke);
            }
            this.fill.setAlpha(255);
            this.stroke.setAlpha(255);
        }
    }

    /** 3.383: live waveform inside the selected
     *  channel puck, behind the number (number
     *  redrawn over it). Redraws ~20fps only
     *  while audio for this channel is live. */
    private void drawWalkieWave383(Canvas canvas) {
        if (this.walkieSubmenu381
                || !WalkieWave383.moduleOn(
                        getContext())) {
            return;
        }
        int fi = frontIndex();
        if (fi < 0 || this.items == null
                || fi >= this.items.size()) {
            return;
        }
        RingItems.Item item = this.items.get(fi);
        if (item.divider || item.action == null
                || item.action.number == 0) {
            return;
        }
        int slot = PrivateWalkie271.decodeSlot(
                item.action.number);
        if (!WalkieWave383.active(slot, 900L)) {
            return;
        }
        android.graphics.RectF r =
                new android.graphics.RectF();
        if (!frontRect382(r)) return;
        float cx = r.centerX();
        float cy = r.centerY();
        float rad = Math.min(r.width(), r.height())
                / 2.0f;
        boolean priv = !PrivateWalkie271
                .isPublicEncoded(item.action.number);
        WalkieWave383.draw(canvas, cx, cy,
                rad * 0.92f, this.stroke,
                priv ? 0xFFB388FF : 0xFF4DD0E1,
                215);
        // Number back over the waveform.
        this.centerLabel.setColor(0xFFFFFFFF);
        this.centerLabel.setAlpha(255);
        this.centerLabel.setTextAlign(
                Paint.Align.CENTER);
        this.centerLabel.setFakeBoldText(true);
        this.centerLabel.setTextSize(rad * 0.78f);
        Paint.FontMetrics fm =
                this.centerLabel.getFontMetrics();
        canvas.drawText(String.valueOf(slot), cx,
                cy - (fm.ascent + fm.descent) / 2.0f,
                this.centerLabel);
        this.centerLabel.setFakeBoldText(false);
        postInvalidateDelayed(50L);
    }

    /** 3.382: amber lock ring + padlock over
     *  the selected channel number. */
    private void drawWalkieLock382(Canvas canvas) {
        int enc = walkieLocked382();
        if (enc == 0) return;
        android.graphics.RectF r =
                new android.graphics.RectF();
        if (!frontRect382(r)) return;
        float cx = r.centerX();
        float cy = r.centerY();
        float rad = Math.max(r.width(), r.height())
                / 2.0f;
        this.stroke.setColor(0xFFFFB300);
        this.stroke.setAlpha(255);
        this.stroke.setStrokeWidth(
                Ui.dp(getContext(), 3.5f));
        canvas.drawCircle(cx, cy, rad, this.stroke);
        this.centerLabel.setColor(0xFFFFB300);
        this.centerLabel.setTextSize(
                Ui.dp(getContext(), 20.0f));
        this.centerLabel.setTextAlign(
                Paint.Align.CENTER);
        canvas.drawText("\uD83D\uDD12", cx,
                cy - rad - Ui.dp(getContext(), 6.0f),
                this.centerLabel);
    }

    private void drawWalkiePtt(Canvas canvas) {
        boolean z = this.pttHeld || (this.walkieHost != null && this.walkieHost.isTalking());
        float fPttCenterX = pttCenterX();
        float fPttCenterY = pttCenterY();
        float fDp = Ui.dp(getContext(), 56.0f);
        this.fill.setColor(z ? Ui.ACCENT : Ui.PTT_BG);
        this.fill.setAlpha(255);
        canvas.drawCircle(fPttCenterX, fPttCenterY, fDp, this.fill);
        this.stroke.setColor(z ? Ui.ACCENT : Ui.PTT_LINE);
        this.stroke.setAlpha(255);
        this.stroke.setStrokeWidth(Ui.dp(getContext(), 3.0f));
        canvas.drawCircle(fPttCenterX, fPttCenterY, fDp, this.stroke);
        this.centerLabel.setColor(z ? Ui.ACCENT_INK : Ui.ACCENT);
        this.centerLabel.setTextSize(Ui.dp(getContext(), 15.0f));
        canvas.drawText(z ? "TALKING" : "HOLD TO", fPttCenterX, fPttCenterY - Ui.dp(getContext(), 4.0f), this.centerLabel);
        if (!z) {
            canvas.drawText("TALK", fPttCenterX, fPttCenterY + Ui.dp(getContext(), 16.0f), this.centerLabel);
        }
    }

    private void drawWalkieLcd(Canvas canvas) {
        int i;
        String strFrequencyText;
        String str;
        int iFrontIndex = frontIndex();
        boolean z = false;
        if (iFrontIndex < 0 || this.items == null) {
            i = 0;
        } else {
            i = this.items.get(iFrontIndex).action.number;
        }
        if (iFrontIndex >= 0 && this.items != null && this.items.get(iFrontIndex).numberColor != 0) {
            z = true;
        }
        String strFrontLabel = frontLabel();
        RectF rectFLcdRect = lcdRect();
        this.fill.setColor(-4601437);
        this.fill.setAlpha(255);
        float fDp = Ui.dp(getContext(), 12.0f);
        canvas.drawRoundRect(rectFLcdRect, fDp, fDp, this.fill);
        this.stroke.setColor(-12364742);
        this.stroke.setAlpha(255);
        this.stroke.setStrokeWidth(Ui.dp(getContext(), 1.4f));
        canvas.drawRoundRect(rectFLcdRect, fDp, fDp, this.stroke);
        float fDp2 = Ui.dp(getContext(), 12.0f);
        this.centerLabel.setColor(-14536676);
        this.centerLabel.setTextSize(Ui.dp(getContext(), 34.0f));
        this.centerLabel.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(i > 0 ? String.valueOf(i) : "—", rectFLcdRect.left + fDp2, rectFLcdRect.top + Ui.dp(getContext(), 42.0f), this.centerLabel);
        this.centerLabel.setTextAlign(Paint.Align.CENTER);
        float fDp3 = rectFLcdRect.left + Ui.dp(getContext(), 64.0f);
        float f = (rectFLcdRect.right - fDp2) - fDp3;
        this.centerLabel.setTextAlign(Paint.Align.LEFT);
        this.centerLabel.setTextSize(Ui.dp(getContext(), 15.0f));
        if (i <= 0) {
            strFrequencyText = "";
        } else {
            strFrequencyText = TunerView.frequencyText(i);
        }
        canvas.drawText(strFrequencyText, fDp3, rectFLcdRect.top + Ui.dp(getContext(), 24.0f), this.centerLabel);
        if (i > 0) {
            if ("Open".equals(strFrontLabel) || "Private".equals(strFrontLabel)) {
                strFrontLabel = "";
            }
            str = WalkieLcd.readoutLine(i, strFrontLabel, z);
        } else {
            str = "WALKIE";
        }
        this.centerLabel.setTextSize(Ui.dp(getContext(), 14.0f));
        canvas.drawText(ellipsize(str, this.centerLabel, f), fDp3, rectFLcdRect.top + Ui.dp(getContext(), 44.0f), this.centerLabel);
        this.centerLabel.setTextAlign(Paint.Align.CENTER);
        StringBuilder sb = new StringBuilder();
        String strLcdRoadLine = this.walkieHost.lcdRoadLine();
        String strLcdModeLine = this.walkieHost.lcdModeLine();
        String strLcdBadgeLine = this.walkieHost.lcdBadgeLine();
        // 3.382 clear lock indicator on LCD.
        if (WalkieLock382.isLocked(getContext(), i)
                && !this.walkieSubmenu381) {
            strLcdBadgeLine = "\uD83D\uDD12 LOCKED"
                    + (strLcdBadgeLine == null
                            || strLcdBadgeLine.isEmpty()
                            ? ""
                            : "  \u00B7  "
                                    + strLcdBadgeLine);
        }
        if (strLcdRoadLine != null && !strLcdRoadLine.isEmpty()) {
            sb.append(strLcdRoadLine);
        }
        if (strLcdModeLine != null && !strLcdModeLine.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("  ·  ");
            }
            sb.append(strLcdModeLine);
        }
        if (strLcdBadgeLine != null && !strLcdBadgeLine.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("  ·  ");
            }
            sb.append(strLcdBadgeLine);
        }
        this.centerSub.setColor(-12364742);
        this.centerSub.setAlpha(255);
        this.centerSub.setTextSize(Ui.dp(getContext(), 10.0f));
        float f2 = 2.0f * fDp2;
        canvas.drawText(ellipsize(sb.toString(), this.centerSub, rectFLcdRect.width() - f2), rectFLcdRect.centerX(), rectFLcdRect.top + Ui.dp(getContext(), 68.0f), this.centerSub);
        String strLcdTickerText = this.walkieHost.lcdTickerText();
        if (strLcdTickerText == null || strLcdTickerText.isEmpty()) {
            strLcdTickerText = WalkieLcd.EMPTY_TICKER;
        }
        this.centerSub.setColor(-14536676);
        this.centerSub.setTextSize(Ui.dp(getContext(), 11.0f));
        this.centerSub.setTextAlign(Paint.Align.LEFT);
        float fDp4 = rectFLcdRect.top + Ui.dp(getContext(), 92.0f);
        float fMeasureText = this.centerSub.measureText(strLcdTickerText);
        float fWidth = rectFLcdRect.width() - f2;
        if (!this.walkieHost.lcdTickerScroll() || fMeasureText <= fWidth) {
            canvas.drawText(ellipsize(strLcdTickerText, this.centerSub, fWidth), rectFLcdRect.left + fDp2, fDp4, this.centerSub);
        } else {
            float fDp5 = fMeasureText + Ui.dp(getContext(), 40.0f);
            float fUptimeMillis = (SystemClock.uptimeMillis() / 40.0f) % fDp5;
            int iSave = canvas.save();
            canvas.clipRect(rectFLcdRect.left + fDp2, rectFLcdRect.top, rectFLcdRect.right - fDp2, rectFLcdRect.bottom);
            canvas.drawText(strLcdTickerText, (rectFLcdRect.left + fDp2) - fUptimeMillis, fDp4, this.centerSub);
            canvas.drawText(strLcdTickerText, ((rectFLcdRect.left + fDp2) - fUptimeMillis) + fDp5, fDp4, this.centerSub);
            canvas.restoreToCount(iSave);
            postInvalidateDelayed(50L);
        }
        this.centerSub.setTextAlign(Paint.Align.CENTER);
        this.centerSub.setColor(Ui.DIM);
        this.centerSub.setTextSize(Ui.dp(getContext(), 10.0f));
        canvas.drawText(WalkieLock382.isLocked(
                        getContext(), i)
                        && !this.walkieSubmenu381
                        ? "Locked \u00B7 swipe number to unlock \u00B7 select for submenu"
                        : "Swipe number to lock \u00B7 tap screen for settings",
                rectFLcdRect.centerX(), rectFLcdRect.bottom + Ui.dp(getContext(), 18.0f), this.centerSub);
    }

    /* JADX WARN: Code duplicated, block: B:17:0x007e  */
    // 3.359 large FIXED center icon: does not
    // spin/zoom with ring items or slider.
    private void drawInCallCenter359(Canvas canvas) {
        float r = Ui.dp(getContext(), 84.0f);
        float x = this.cx;
        float y = this.cy;
        String number = Dialer353.callNumber();
        String digits = number.replaceAll("\\D", "");
        SystemContacts.Contact contact =
                dialMatch(digits);
        String name = contact != null
                ? contact.name : "";
        // waveform running middle BEHIND center
        // icon (live mic level, honest source)
        Dialer353.startWave(getContext());
        float[] levels = Dialer353.waveLevels();
        float waveW = boundsWidth() * 0.92f;
        float waveX0 = x - waveW / 2.0f;
        this.stroke.setColor(Ui.ACCENT);
        this.stroke.setAlpha(150);
        this.stroke.setStrokeWidth(
                Ui.dp(getContext(), 2.0f));
        synchronized (levels) {
            float step = waveW
                    / Math.max(1, levels.length - 1);
            for (int i = 1; i < levels.length;
                    i++) {
                float amp0 = levels[i - 1]
                        * Ui.dp(getContext(), 46.0f);
                float amp1 = levels[i]
                        * Ui.dp(getContext(), 46.0f);
                canvas.drawLine(
                        waveX0 + step * (i - 1),
                        y - amp0,
                        waveX0 + step * i,
                        y - amp1, this.stroke);
                canvas.drawLine(
                        waveX0 + step * (i - 1),
                        y + amp0,
                        waveX0 + step * i,
                        y + amp1, this.stroke);
            }
        }
        this.centerSub.setColor(Ui.DIM);
        this.centerSub.setTextSize(
                Ui.dp(getContext(), 9.0f));
        this.centerSub.setTextAlign(
                Paint.Align.CENTER);
        canvas.drawText("waveform: "
                + Dialer353.waveSource(),
                x, y + r + Ui.dp(getContext(),
                        14.0f), this.centerSub);
        // scrolling transcript ABOVE center icon
        if (CallRecord359.transcribing()
                || CallRecord359.transcriptText()
                        .length() > 0) {
            String txt = CallRecord359
                    .transcriptText()
                    .replace("\n", " ");
            if (txt.isEmpty()) {
                txt = "Transcribing…";
            }
            this.centerSub.setColor(Ui.TEXT);
            this.centerSub.setTextSize(
                    Ui.dp(getContext(), 13.0f));
            float tw = boundsWidth() * 0.86f;
            float textW = this.centerSub
                    .measureText(txt);
            float scroll = textW > tw
                    ? (SystemClock.uptimeMillis()
                            / 28L)
                            % (long) (textW + tw)
                    : 0;
            int saveT = canvas.save();
            canvas.clipRect(x - tw / 2.0f,
                    y - r - Ui.dp(getContext(),
                            44.0f),
                    x + tw / 2.0f,
                    y - r - Ui.dp(getContext(),
                            8.0f));
            this.centerSub.setTextAlign(
                    Paint.Align.LEFT);
            canvas.drawText(txt,
                    x - tw / 2.0f - scroll
                            + (textW > tw ? tw : 0),
                    y - r - Ui.dp(getContext(),
                            18.0f),
                    this.centerSub);
            canvas.restoreToCount(saveT);
            this.centerSub.setTextAlign(
                    Paint.Align.CENTER);
        }
        // disc
        this.fill.setColor(Ui.SURFACE);
        this.fill.setAlpha(245);
        canvas.drawCircle(x, y, r, this.fill);
        this.stroke.setColor(
                CallRecord359.recording()
                        ? 0xFFFF3B30 : Ui.ACCENT);
        this.stroke.setAlpha(220);
        this.stroke.setStrokeWidth(
                Ui.dp(getContext(), 2.5f));
        canvas.drawCircle(x, y, r, this.stroke);
        // photo or initials
        String uri = contact != null
                ? contact.photoUri : null;
        if (uri != null && !uri.equals(
                this.inCallPhotoUri359)) {
            this.inCallPhotoUri359 = uri;
            this.inCallPhoto359 =
                    SystemContacts.photoDrawable(
                            getContext(), uri);
        }
        float pr = Ui.dp(getContext(), 44.0f);
        float py = y - Ui.dp(getContext(), 26.0f);
        if (this.inCallPhoto359 != null) {
            int save = canvas.save();
            android.graphics.Path clip =
                    new android.graphics.Path();
            clip.addCircle(x, py, pr,
                    android.graphics.Path
                            .Direction.CW);
            canvas.clipPath(clip);
            this.inCallPhoto359.setBounds(
                    (int) (x - pr), (int) (py - pr),
                    (int) (x + pr), (int) (py + pr));
            this.inCallPhoto359.draw(canvas);
            canvas.restoreToCount(save);
        } else {
            this.fill.setColor(Ui.ACCENT);
            this.fill.setAlpha(60);
            canvas.drawCircle(x, py, pr, this.fill);
            String initials = "?";
            if (!name.isEmpty()) {
                String[] parts = name.trim()
                        .split("\\s+");
                initials = parts[0].substring(0, 1);
                if (parts.length > 1) {
                    initials += parts[parts.length - 1]
                            .substring(0, 1);
                }
                initials = initials.toUpperCase(
                        Locale.US);
            }
            this.centerLabel.setColor(Ui.TEXT);
            this.centerLabel.setTextSize(
                    Ui.dp(getContext(), 34.0f));
            this.centerLabel.setTextAlign(
                    Paint.Align.CENTER);
            canvas.drawText(initials, x,
                    py + Ui.dp(getContext(), 12.0f),
                    this.centerLabel);
        }
        // name / number / state+timer / record
        this.centerLabel.setColor(Ui.TEXT);
        this.centerLabel.setTextSize(
                Ui.dp(getContext(), 17.0f));
        canvas.drawText(ellipsize(
                name.isEmpty() ? number : name,
                this.centerLabel, r * 1.8f),
                x, y + Ui.dp(getContext(), 38.0f),
                this.centerLabel);
        this.centerSub.setColor(Ui.DIM);
        this.centerSub.setTextSize(
                Ui.dp(getContext(), 13.0f));
        this.centerSub.setTextAlign(
                Paint.Align.CENTER);
        long ms = Dialer353.callElapsedMs();
        long sec = ms / 1000;
        String line2 = (name.isEmpty() ? ""
                : number + " · ")
                + Dialer353.callStateWord()
                + (ms > 0 ? " · " + (sec / 60)
                        + ":" + String.format(
                                Locale.US, "%02d",
                                sec % 60) : "");
        canvas.drawText(ellipsize(line2,
                this.centerSub, r * 1.85f),
                x, y + Ui.dp(getContext(), 58.0f),
                this.centerSub);
        if (CallRecord359.recording()
                || CallRecord359.transcribing()) {
            this.centerSub.setColor(0xFFFF3B30);
            this.centerSub.setTextSize(
                    Ui.dp(getContext(), 12.0f));
            canvas.drawText(
                    CallRecord359.statusLine(),
                    x, y + Ui.dp(getContext(),
                            76.0f),
                    this.centerSub);
        }
        postInvalidateDelayed(1000L);
    }

    private void drawCenterLabel(Canvas canvas) {
        if (dialerMode() && this.inCallView359
                && Dialer353.inCall()) {
            drawInCallCenter359(canvas);
            return;
        }
        boolean z = false;
        String strDialCenterTitle;
        String strParentLabel;
        if (!walkieMode() && dialerMode()) {
            RectF rectFCenterLabelRect = centerLabelRect();
            this.fill.setColor(Ui.SURFACE);
            this.fill.setAlpha(242);
            float fDp = Ui.dp(getContext(), 16.0f);
            canvas.drawRoundRect(rectFCenterLabelRect, fDp, fDp, this.fill);
            this.stroke.setColor(Ui.ACCENT);
            this.stroke.setAlpha(140);
            this.stroke.setStrokeWidth(Ui.dp(getContext(), 1.4f));
            canvas.drawRoundRect(rectFCenterLabelRect, fDp, fDp, this.stroke);
            this.centerLabel.setColor(Ui.TEXT);
            this.centerLabel.setTextSize(Ui.dp(getContext(), 16.0f));
            if (this.parent == 3) {
                z = this.appsMode == 1 && !this.itemsLoading && itemCount() == 0;
            }
            if (dialerMode()) {
                this.centerLabel.setTextSize(Ui.dp(getContext(), this.dialNumber.length() > 12 ? 15.0f : 20.0f));
            }
            if (z) {
                strDialCenterTitle = "No apps are running";
            } else {
                strDialCenterTitle = dialerMode() ? dialCenterTitle() : frontLabel();
            }
            canvas.drawText(ellipsize(strDialCenterTitle, this.centerLabel, rectFCenterLabelRect.width() - Ui.dp(getContext(), 24.0f)), rectFCenterLabelRect.centerX(), rectFCenterLabelRect.centerY() - Ui.dp(getContext(), 2.0f), this.centerLabel);
            this.centerSub.setColor(Ui.DIM);
            this.centerSub.setTextSize(Ui.dp(getContext(), 10.0f));
            if (dialerMode()) {
                strParentLabel = dialCenterSub();
            } else if (this.parent >= 0) {
                if (this.itemsLoading) {
                    strParentLabel = "Loading…";
                } else if (z) {
                    strParentLabel = "Tap center for back";
                } else if (itemCount() == 0) {
                    if (this.parent == 14) {
                        strParentLabel = this.customTitle != null ? this.customTitle : "";
                    } else {
                        strParentLabel = this.source != null ? this.source.emptyHint(this.parent) : "";
                    }
                } else if (this.parent == 14) {
                    int iFrontIndex = frontIndex();
                    strParentLabel = (iFrontIndex < 0 || this.items == null || iFrontIndex >= this.items.size()) ? null : this.items.get(iFrontIndex).detail;
                    if (strParentLabel == null || strParentLabel.isEmpty()) {
                        strParentLabel = this.customTitle != null ? this.customTitle : parentLabel(this.parent);
                    }
                } else {
                    strParentLabel = parentLabel(this.parent) + "  ·  tap center for back";
                }
            } else {
                strParentLabel = "Slide bottom to spin";
            }
            canvas.drawText(ellipsize(strParentLabel, this.centerSub, rectFCenterLabelRect.width() - Ui.dp(getContext(), 24.0f)), rectFCenterLabelRect.centerX(), rectFCenterLabelRect.centerY() + Ui.dp(getContext(), 16.0f), this.centerSub);
        }
    }

    /* JADX WARN: Code duplicated, block: B:162:0x0629  */
    /* JADX WARN: Code duplicated, block: B:163:0x062e  */
    /* JADX WARN: Code duplicated, block: B:165:0x0632  */
    /* JADX WARN: Code duplicated, block: B:177:0x0691  */
    /* JADX WARN: Code duplicated, block: B:180:0x0698 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:181:0x069b  */
    /* JADX WARN: Code duplicated, block: B:182:0x06a6  */
    /* JADX WARN: Code duplicated, block: B:183:0x06ad  */
    /* JADX WARN: Code duplicated, block: B:185:0x06b4  */
    /* JADX WARN: Code duplicated, block: B:188:0x06b8 A[LOOP:9: B:186:0x06b5->B:188:0x06b8, LOOP_END] */
    /* JADX WARN: Code duplicated, block: B:190:0x072a  */
    /* JADX WARN: Code duplicated, block: B:193:0x073e  */
    /* JADX WARN: Code duplicated, block: B:194:0x0741  */
    /* JADX WARN: Code duplicated, block: B:200:0x0763  */
    /* JADX WARN: Code duplicated, block: B:203:0x0776  */
    /* JADX WARN: Code duplicated, block: B:204:0x0787  */
    /* JADX WARN: Code duplicated, block: B:208:0x07a3 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:209:0x07a5  */
    /* JADX WARN: Code duplicated, block: B:210:0x07a8  */
    /* JADX WARN: Code duplicated, block: B:213:0x07b9  */
    /* JADX WARN: Code duplicated, block: B:214:0x07bc  */
    /* JADX WARN: Code duplicated, block: B:217:0x07c1  */
    /* JADX WARN: Code duplicated, block: B:218:0x07c7  */
    /* JADX WARN: Code duplicated, block: B:229:0x07d7  */
    /* JADX WARN: Code duplicated, block: B:230:0x07da  */
    /* JADX WARN: Code duplicated, block: B:241:0x080d  */
    /* JADX WARN: Code duplicated, block: B:243:0x0820  */
    /* JADX WARN: Code duplicated, block: B:244:0x0824  */
    /* JADX WARN: Code duplicated, block: B:246:0x082f  */
    /* JADX WARN: Code duplicated, block: B:248:0x0846  */
    /* JADX WARN: Code duplicated, block: B:252:0x084f  */
    /* JADX WARN: Code duplicated, block: B:256:0x0859  */
    /* JADX WARN: Code duplicated, block: B:259:0x0870  */
    /* JADX WARN: Code duplicated, block: B:260:0x08ba  */
    /* JADX WARN: Code duplicated, block: B:262:0x08e0  */
    /* JADX WARN: Code duplicated, block: B:265:0x08e8 A[ADDED_TO_REGION, REMOVE] */
    /* JADX WARN: Code duplicated, block: B:268:0x08f9  */
    /* JADX WARN: Code duplicated, block: B:270:0x08ff A[ADDED_TO_REGION] */
    /* JADX WARN: Code duplicated, block: B:305:0x09f4 A[ADDED_TO_REGION, REMOVE] */
    /* JADX WARN: Code duplicated, block: B:308:0x0a01 A[ADDED_TO_REGION] */
    /* JADX WARN: Code duplicated, block: B:320:0x0a90  */
    private void drawPucks(Canvas canvas) {
        int i;
        boolean z;
        int i2;
        int i3;
        int i4;
        float f;
        float f2;
        int i5;
        int i6;
        int i7;
        int i8;
        int i9;
        float fPulsePhase;
        float f3;
        int i10;
        String strSubstring;
        int i11;
        int iSpectrumColor;
        int i12;
        int i13;
        int i14;
        int i15;
        float fDp;
        int i16;
        int i17;
        int iDebugStateFor;
        float f4;
        float f5;
        float fSin;
        float f6;
        int i18;
        float f7;
        boolean z2;
        boolean z3;
        int i19;
        char c;
        int i20;
        int i21;
        int i22;
        int i23;
        float fUptimeMillis;
        int i24;
        int i25;
        List<Integer> list;
        int i26;
        int iSpectrumColor2;
        int iSpectrumColor3;
        float fMax;
        int iSpectrumColor4;
        int i27;
        float fPlatformRx = platformRx();
        float fPlatformRy = platformRy();
        int iItemCount = itemCount();
        if (iItemCount <= 0) {
            this.hits.clear();
            return;
        }
        double d = 6.283185307179586d / ((double) iItemCount);
        if (this.frameDepths.length < iItemCount) {
            this.frameDepths = new float[iItemCount];
            this.frameAngles = new float[iItemCount];
            this.frameOrder = new int[iItemCount];
        }
        if (iItemCount <= 48) {
            int i28 = 0;
            int i29 = 0;
            while (i28 < iItemCount) {
                this.frameOrder[i29] = i28;
                i28++;
                i29++;
            }
            i = i29;
        } else {
            int iFrontIndex = frontIndex();
            int iMax = Math.max(2, (iItemCount + 27) / 28);
            int i30 = 0;
            int i31 = 0;
            while (i30 < iItemCount) {
                this.frameOrder[i31] = i30;
                i30 += iMax;
                i31++;
            }
            for (int i32 = -7; i32 <= 7; i32++) {
                int i33 = (((iFrontIndex + i32) % iItemCount) + iItemCount) % iItemCount;
                int i34 = 0;
                while (true) {
                    if (i34 >= i31) {
                        z = false;
                        break;
                    } else {
                        if (this.frameOrder[i34] == i33) {
                            z = true;
                            break;
                        }
                        i34++;
                    }
                }
                if (!z) {
                    this.frameOrder[i31] = i33;
                    i31++;
                }
            }
            i = i31;
        }
        this.lastDrawnPucks = i;
        this.lastTotalPucks = iItemCount;
        for (int i35 = 0; i35 < i; i35++) {
            int i36 = this.frameOrder[i35];
            double dAngle = angle(i36, d);
            this.frameAngles[i36] = (float) dAngle;
            this.frameDepths[i36] = (float) Math.cos(dAngle);
        }
        for (int i37 = 1; i37 < i; i37++) {
            int i38 = this.frameOrder[i37];
            float f8 = this.frameDepths[i38];
            int i39 = i37 - 1;
            while (i39 >= 0 && this.frameDepths[this.frameOrder[i39]] > f8) {
                this.frameOrder[i39 + 1] = this.frameOrder[i39];
                i39--;
            }
            this.frameOrder[i39 + 1] = i38;
        }
        while (true) {
            if (this.hits.size() >= i) {
                break;
            }
            Hit hit = new Hit();
            hit.rect = new RectF();
            this.hits.add(hit);
        }
        while (this.hits.size() > i) {
            this.hits.remove(this.hits.size() - 1);
        }
        int iFrontIndex2 = frontIndex();
        float fPuckSize = puckSize();
        if (this.fingerDown && this.downOnWheel) {
            float f9 = 0.9f * fPuckSize;
            int i40 = -1;
            for (int i41 = 0; i41 < i; i41++) {
                int i42 = this.frameOrder[i41];
                int i43 = i40;
                float fDist = dist(this.lastX, this.lastY, this.cx + (this.frameDepths[i42] * fPlatformRx), this.cy + (((float) Math.sin(this.frameAngles[i42])) * fPlatformRy));
                if (fDist >= f9) {
                    i40 = i43;
                } else {
                    f9 = fDist;
                    i40 = i42;
                }
            }
            i2 = i40;
        } else {
            i2 = -1;
        }
        this.debugBadges.clear();
        this.dividerHits.clear();
        if (this.parent != 14 || this.items == null) {
            i3 = i;
            i4 = iFrontIndex2;
            f = fPlatformRx;
            f2 = fPlatformRy;
            i5 = iItemCount;
            i6 = i2;
            i7 = 0;
        } else {
            List<Integer> listSearchDividerIndices = searchDividerIndices();
            int i44 = 0;
            while (i44 < listSearchDividerIndices.size()) {
                int iIntValue = listSearchDividerIndices.get(i44).intValue();
                if (iIntValue >= this.items.size()) {
                    list = listSearchDividerIndices;
                    i26 = i;
                    i27 = iFrontIndex2;
                    i25 = i44;
                } else {
                    RingItems.Item item = this.items.get(iIntValue);
                    int i45 = i44 + 1;
                    int iIntValue2 = i45 < listSearchDividerIndices.size() ? listSearchDividerIndices.get(i45).intValue() : iItemCount;
                    int i46 = i44;
                    List<Integer> list2 = listSearchDividerIndices;
                    double d2 = d / 2.0d;
                    double dOffset = ((((double) iIntValue) - this.spin.offset()) * d) - d2;
                    double dOffset2 = ((((double) iIntValue2) - this.spin.offset()) * d) - d2;
                    double d3 = (dOffset + dOffset2) / 2.0d;
                    float fCos = (float) Math.cos(d3);
                    float f10 = (fCos + 1.0f) / 2.0f;
                    boolean z4 = iFrontIndex2 >= iIntValue && iFrontIndex2 < iIntValue2;
                    int i47 = z4 ? 255 : (int) ((f10 * 242.0f) + 13.0f);
                    float f11 = 0.78f * fPuckSize;
                    float f12 = fPlatformRx + f11;
                    float f13 = f11 + fPlatformRy;
                    int i48 = i;
                    int i49 = iFrontIndex2;
                    this.scratchRect.set(this.cx - f12, this.cy - f13, this.cx + f12, this.cy + f13);
                    float degrees = (float) Math.toDegrees(Math.atan2(Math.sin(dOffset) * ((double) f13), Math.cos(dOffset) * ((double) f12)));
                    float degrees2 = (float) Math.toDegrees(dOffset2 - dOffset);
                    float f14 = degrees2 > 359.0f ? 359.0f : degrees2;
                    this.stroke.setColor(Ui.BG);
                    this.stroke.setAlpha(i47);
                    this.stroke.setStrokeWidth(Ui.dp(getContext(), 11.0f));
                    i25 = i46;
                    list = list2;
                    int i50 = i47;
                    i26 = i48;
                    canvas.drawArc(this.scratchRect, degrees, f14, false, this.stroke);
                    Paint paint = this.stroke;
                    if (IconPacks.spectrumEnabled()) {
                        iSpectrumColor2 = IconPacks.spectrumColor(i25, list.size());
                    } else {
                        iSpectrumColor2 = Ui.ACCENT;
                    }
                    paint.setColor(iSpectrumColor2);
                    this.stroke.setAlpha(i50);
                    this.stroke.setStrokeWidth(Ui.dp(getContext(), z4 ? 10.0f : 5.5f));
                    canvas.drawArc(this.scratchRect, degrees, f14, false, this.stroke);
                    Paint paint2 = this.fill;
                    if (IconPacks.spectrumEnabled()) {
                        iSpectrumColor3 = IconPacks.spectrumColor(i25, list.size());
                    } else {
                        iSpectrumColor3 = Ui.ACCENT;
                    }
                    paint2.setColor(iSpectrumColor3);
                    this.fill.setAlpha(i50);
                    float fDp2 = Ui.dp(getContext(), z4 ? 5.0f : 4.0f);
                    canvas.drawCircle(this.cx + (((float) Math.cos(dOffset)) * f12), this.cy + (((float) Math.sin(dOffset)) * f13), fDp2, this.fill);
                    canvas.drawCircle(this.cx + (((float) Math.cos(dOffset2)) * f12), this.cy + (((float) Math.sin(dOffset2)) * f13), fDp2, this.fill);
                    float f15 = 0.46f * fPuckSize * (z4 ? 1.45f : 0.425f);
                    if (!z4) {
                        fMax = Math.max(Ui.dp(getContext(), 4.0f) + f15, (this.cx - fPlatformRx) - (0.95f * fPuckSize));
                    } else {
                        fMax = Math.min((boundsWidth() - f15) - Ui.dp(getContext(), 4.0f), this.cx + fPlatformRx + (0.95f * fPuckSize));
                    }
                    float fMax2 = Math.max(Ui.dp(getContext(), 4.0f) + f15, Math.min((boundsHeight() - f15) - Ui.dp(getContext(), 4.0f), this.cy + (((float) Math.sin(d3)) * fPlatformRy)));
                    this.fill.setColor(IconPacks.spectrumEnabled() ? Ui.SURFACE : Ui.ACCENT);
                    this.fill.setAlpha(i50);
                    canvas.drawCircle(fMax, fMax2, f15, this.fill);
                    Paint paint3 = this.stroke;
                    if (IconPacks.spectrumEnabled()) {
                        iSpectrumColor4 = IconPacks.spectrumColor(i25, list.size());
                    } else {
                        iSpectrumColor4 = Ui.ACCENT_INK;
                    }
                    paint3.setColor(iSpectrumColor4);
                    this.stroke.setAlpha(i50);
                    this.stroke.setStrokeWidth(Ui.dp(getContext(), 2.2f));
                    canvas.drawCircle(fMax, fMax2, f15, this.stroke);
                    this.stroke.setStrokeWidth(Math.max(1.6f, 0.16f * f15));
                    i27 = i49;
                    PageGlyphs.draw(canvas, item.glyph, fMax, fMax2, f15 * 1.2f, this.stroke, i25, list.size());
                    if (item.label != null && !item.label.isEmpty() && z4) {
                        this.centerSub.setTextAlign(Paint.Align.CENTER);
                        this.centerSub.setTextSize(Ui.dp(getContext(), 12.0f));
                        this.centerSub.setFakeBoldText(true);
                        String strEllipsize = ellipsize(item.label, this.centerSub, Ui.dp(getContext(), 110.0f));
                        float fMeasureText = this.centerSub.measureText(strEllipsize) / 2.0f;
                        float fMin = Math.min((boundsWidth() - fMeasureText) - Ui.dp(getContext(), 6.0f), Math.max(Ui.dp(getContext(), 6.0f) + fMeasureText, fMax));
                        float fDp3 = fMax2 + f15 + Ui.dp(getContext(), 16.0f);
                        this.scratchRect.set((fMin - fMeasureText) - Ui.dp(getContext(), 8.0f), fDp3 - Ui.dp(getContext(), 14.0f), fMeasureText + fMin + Ui.dp(getContext(), 8.0f), Ui.dp(getContext(), 5.0f) + fDp3);
                        this.fill.setColor(Ui.SURFACE);
                        this.fill.setAlpha(i50);
                        canvas.drawRoundRect(this.scratchRect, this.scratchRect.height() / 2.0f, this.scratchRect.height() / 2.0f, this.fill);
                        this.centerSub.setColor(Ui.ACCENT);
                        this.centerSub.setAlpha(i50);
                        canvas.drawText(strEllipsize, fMin, fDp3, this.centerSub);
                        this.centerSub.setFakeBoldText(false);
                    }
                    Hit hitDividerHitPool = dividerHitPool(this.dividerHits.size());
                    float fMax3 = Math.max(f15, Ui.dp(getContext(), 22.0f));
                    hitDividerHitPool.rect.set(fMax - fMax3, fMax2 - fMax3, fMax + fMax3, fMax2 + fMax3);
                    hitDividerHitPool.index = iIntValue;
                    hitDividerHitPool.depth = fCos;
                    this.dividerHits.add(hitDividerHitPool);
                }
                i44 = i25 + 1;
                fPlatformRy = fPlatformRy;
                fPlatformRx = fPlatformRx;
                listSearchDividerIndices = list;
                d = d;
                iItemCount = iItemCount;
                i2 = i2;
                i = i26;
                iFrontIndex2 = i27;
            }
            i3 = i;
            i4 = iFrontIndex2;
            f = fPlatformRx;
            f2 = fPlatformRy;
            i5 = iItemCount;
            i6 = i2;
            i7 = 0;
        }
        int i51 = i7;
        while (true) {
            i3 = i3;
            if (i51 < i3) {
                int i52 = this.frameOrder[i51];
                double d4 = this.frameAngles[i52];
                float f16 = this.frameDepths[i52];
                float f17 = (f16 + 1.0f) / 2.0f;
                float f18 = ((0.48f * f17) + 0.52f) * fPuckSize;
                if (this.parent >= 0 && this.items != null && i52 < this.items.size() && this.items.get(i52).divider) {
                    f18 *= 0.62f;
                }
                float f19 = this.cx + (f16 * f);
                float fSin2 = this.cy + (((float) Math.sin(d4)) * f2);
                Hit hit2 = this.hits.get(i51);
                hit2.index = i52;
                hit2.depth = f16;
                if (this.parent >= 0 && this.items != null && i52 < this.items.size() && this.items.get(i52).divider) {
                    hit2.rect.setEmpty();
                    i51 = i51;
                    i3 = i3;
                    i12 = i6;
                    i13 = i4;
                    i21 = i7;
                    i11 = i5;
                } else {
                    int i53 = i4;
                    i8 = i6;
                    // M2: jadx triple-duplicated this per-puck tail (non-front,
                    // generic, front copies) with several conditions inverted;
                    // 3.294 bytecode has one tail, highlighted = front puck or
                    // finger-nearest candidate. Copies deleted, conditions
                    // below restored from smali (glow, fill, mirror, flip,
                    // scale, badge, dwell-parent).
                    i9 = (i52 == i53 || i52 == i8) ? 1 : i7;
                    if (i9 != 0) {
                        fPulsePhase = pulsePhase();
                    } else {
                        fPulsePhase = 0.0f;
                    }
                    if (i9 != 0) {
                        f18 *= (0.08f * fPulsePhase) + 1.16f;
                    }
                    f3 = f18;
                    float f20 = f3 / 2.0f;
                    hit2.rect.set(f19 - f20, fSin2 - f20, f19 + f20, fSin2 + f20);
                    i10 = (int) ((f17 * f17 * f17 * 242.0f) + 13.0f);
                    if (this.optionsParent >= 0) {
                        // 3.332: contact submenu back
                        // icons readable, never blank.
                        i10 = Math.max(i10, 110);
                    }
                    if (this.parent < 0 || this.items == null || i52 >= this.items.size() || this.items.get(i52).action == null || this.items.get(i52).action.kind != 0) {
                        strSubstring = null;
                    } else {
                        strSubstring = this.items.get(i52).action.text;
                    }
                    if (IconPacks.spectrumEnabled()) {
                        if (strSubstring != null) {
                            iSpectrumColor = IconPacks.spectrumColorForPackage(getContext(), strSubstring);
                            i11 = i5;
                        } else {
                            i11 = i5;
                            iSpectrumColor = IconPacks.spectrumColor(i52, i11);
                        }
                    } else {
                        i11 = i5;
                        iSpectrumColor = Ui.ACCENT;
                    }
                    if (i9 == 0) {
                        i12 = i8;
                        i13 = i53;
                    } else {
                        i24 = 3;
                        boolean holo329 = HolographicIcons328.selected(getContext());
                        while (i24 >= 1) {
                            this.fill.setColor(iSpectrumColor);
                            int i54 = i8;
                            float f21 = i24;
                            // 3.329: holo selected glow
                            // smaller/softer, spectrum
                            // colour dominant.
                            this.fill.setAlpha(holo329
                                    ? (int) (((16.0f * fPulsePhase) + 9.0f) / f21)
                                    : (int) (((44.0f * fPulsePhase) + 26.0f) / f21));
                            canvas.drawCircle(f19, fSin2, holo329
                                    ? ((f21 * 0.07f) + 0.52f + (0.02f * fPulsePhase)) * f3
                                    : ((f21 * 0.13f) + 0.56f + (0.05f * fPulsePhase)) * f3, this.fill);
                            i24--;
                            i8 = i54;
                            i53 = i53;
                        }
                        i12 = i8;
                        i13 = i53;
                        this.stroke.setColor(iSpectrumColor);
                        this.stroke.setAlpha(holo329
                                ? (int) ((fPulsePhase * 50.0f) + 80.0f)
                                : (int) ((fPulsePhase * 110.0f) + 120.0f));
                        this.stroke.setStrokeWidth(Ui.dp(getContext(), holo329
                                ? (fPulsePhase * 0.8f) + 1.4f
                                : (fPulsePhase * 1.6f) + 2.0f));
                        canvas.drawCircle(f19, fSin2, ((fPulsePhase * 0.03f) + 0.54f) * f3, this.stroke);
                    }
                    this.fill.setColor(Ui.ACCENT);
                    Paint paint4 = this.fill;
                    if (i9 != 0) {
                        i14 = 90;
                    } else {
                        i14 = 34;
                    }
                    paint4.setAlpha(i14);
                    float f22 = 0.44f * f3;
                    canvas.drawCircle((0.06f * f3) + f19, fSin2, f22, this.fill);
                    Paint paint5 = this.fill;
                    if (i9 != 0 && !IconPacks.spectrumEnabled()) {
                        i15 = Ui.ACCENT;
                    } else {
                        i15 = Ui.SURFACE;
                    }
                    paint5.setColor(i15);
                    this.fill.setAlpha(i10);
                    canvas.drawCircle(f19, fSin2, f22, this.fill);
                    Paint paint6 = this.stroke;
                    if (i9 != 0) {
                        fDp = Ui.dp(getContext(), 2.0f);
                    } else {
                        fDp = Ui.dp(getContext(), 1.2f);
                    }
                    paint6.setStrokeWidth(fDp);
                    Paint paint7 = this.stroke;
                    if (!IconPacks.spectrumEnabled()) {
                        if (i9 != 0) {
                            iSpectrumColor = Ui.ACCENT;
                        } else {
                            iSpectrumColor = Ui.LINE;
                        }
                    }
                    paint7.setColor(iSpectrumColor);
                    this.stroke.setAlpha(i10);
                    canvas.drawCircle(f19, fSin2, f22, this.stroke);
                    if (i9 != 0) {
                        i16 = Ui.ACCENT_INK;
                    } else {
                        i16 = Ui.TEXT;
                    }
                    i17 = i16;
                    if (strSubstring != null) {
                        iDebugStateFor = debugStateFor(strSubstring);
                    } else {
                        iDebugStateFor = 0;
                    }
                    if (iDebugStateFor == 2 || iDebugStateFor == 3) {
                        f4 = -1.0f;
                    } else {
                        f4 = 1.0f;
                    }
                    fSin = 1.0f;
                    if (strSubstring == null || this.flipOrigPkg == null) {
                        f5 = fSin2;
                    } else {
                        if (strSubstring.equals(this.flipOrigPkg)) {
                            f5 = fSin2;
                            fUptimeMillis = (SystemClock.uptimeMillis() - this.flipStart) / 650.0f;
                            if (fUptimeMillis >= 1.0f) {
                                this.flipOrigPkg = null;
                            } else {
                                double d5 = ((double) fUptimeMillis) * 3.141592653589793d;
                                float fCos2 = ((float) Math.cos(d5)) * (this.flipToDebuggable ? 1.0f : -1.0f);
                                fSin = 1.0f - (((float) Math.sin(d5)) * 0.38f);
                                f4 = fCos2;
                            }
                        } else if (strSubstring.equals(this.flipOrigPkg + ".clone")) {
                            f5 = fSin2;
                            fUptimeMillis = (SystemClock.uptimeMillis() - this.flipStart) / 650.0f;
                            if (fUptimeMillis >= 1.0f) {
                                this.flipOrigPkg = null;
                            } else {
                                double d6 = ((double) fUptimeMillis) * 3.141592653589793d;
                                float fCos3 = ((float) Math.cos(d6)) * (this.flipToDebuggable ? 1.0f : -1.0f);
                                fSin = 1.0f - (((float) Math.sin(d6)) * 0.38f);
                                f4 = fCos3;
                            }
                        } else {
                            f5 = fSin2;
                        }
                    }
                    if (f4 != 1.0f || fSin != 1.0f) {
                        int iSave = canvas.save();
                        f6 = f5;
                        canvas.translate(f19, f6);
                        canvas.scale(f4 * fSin, fSin);
                        canvas.translate(-f19, -f6);
                        i18 = iSave;
                    } else {
                        i18 = -1;
                        f6 = f5;
                    }
                    if (this.parent >= 0) {
                        f7 = f6;
                        RingItems.Item item2 = this.items.get(i52);
                        float f23 = f3 * 0.72f;
                        if (!this.items.get(i52).divider) {
                            isDuplicateGlyph(i52);
                        }
                        z2 = false;
                        drawLeafGlyph(canvas, item2, f19, f7, f23, i17, z2, i52, i11, i10);
                    } else {
                        this.stroke.setColor(i17);
                        this.stroke.setAlpha(i10);
                        this.stroke.setStrokeWidth(Math.max(1.4f, 0.07f * f3));
                        f7 = f6;
                        // Main ring invariant: parent < 0 and
                        // items == null; labels live in LABELS.
                        // 3.325 dereferenced items here and
                        // crashed every main-ring draw.
                        String mainLabel326 = LABELS[i52];
                        if (HolographicIcons328.selected(getContext())) {
                            HolographicIcons328.draw(canvas, mainLabel326, GLYPHS[i52], f19, f6, f3 * 0.88f, i10, true, false, iSpectrumColor);
                        } else if (!CustomIcons291.enabled(getContext()) || !PersonalIcons325.drawRound(getContext(), canvas, mainLabel326, f19, f6, f3 * 0.88f, i10)) {
                            PageGlyphs.draw(canvas, GLYPHS[i52], f19, f6, f3 * 0.72f, this.stroke, i52, GLYPHS.length);
                        }
                    }
                    if (i18 >= 0) {
                        canvas.restoreToCount(i18);
                    }
                    if (strSubstring == null || iDebugStateFor == 0) {
                        z3 = true;
                        i19 = 0;
                        c = 52429;
                        i20 = 255;
                    } else {
                        float fMax4 = Math.max(Ui.dp(getContext(), 11.0f), 0.2f * f3);
                        float f24 = f3 * 0.38f;
                        float f25 = f19 + f24;
                        float f26 = f7 - f24;
                        Paint paint8 = this.fill;
                        if (iDebugStateFor == 2 || iDebugStateFor == 3) {
                            i22 = Ui.ACCENT;
                        } else {
                            i22 = Ui.SURFACE;
                        }
                        paint8.setColor(i22);
                        i20 = 255;
                        this.fill.setAlpha(255);
                        BadgeDepth.drawCircle(canvas, f25, f26, fMax4, i22);
                        Paint paint9 = this.stroke;
                        if (iDebugStateFor == 2 || iDebugStateFor == 3) {
                            i23 = Ui.ACCENT_INK;
                        } else {
                            i23 = Ui.ACCENT;
                        }
                        paint9.setColor(i23);
                        this.stroke.setAlpha(255);
                        c = 52429;
                        this.stroke.setStrokeWidth(Ui.dp(getContext(), 1.6f));
                        canvas.drawCircle(f25, f26, fMax4, this.stroke);
                        this.numberPaint.setColor((iDebugStateFor == 2 || iDebugStateFor == 3) ? Ui.ACCENT_INK : Ui.ACCENT);
                        this.numberPaint.setAlpha(255);
                        this.numberPaint.setTextAlign(Paint.Align.CENTER);
                        this.numberPaint.setTextSize(1.05f * fMax4);
                        z3 = true;
                        this.numberPaint.setFakeBoldText(true);
                        canvas.drawText((iDebugStateFor == 2 || iDebugStateFor == 3) ? "D" : "O", f25, f26 + (0.38f * fMax4), this.numberPaint);
                        this.numberPaint.setFakeBoldText(false);
                        DebugBadge debugBadge = new DebugBadge();
                        float fMax5 = Math.max(fMax4, Ui.dp(getContext(), 20.0f));
                        debugBadge.rect.set(f25 - fMax5, f26 - fMax5, f25 + fMax5, f26 + fMax5);
                        if (strSubstring.endsWith(".clone")) {
                            i19 = 0;
                            strSubstring = strSubstring.substring(0, strSubstring.length() - 6);
                        } else {
                            i19 = 0;
                        }
                        debugBadge.origPkg = strSubstring;
                        debugBadge.state = iDebugStateFor;
                        this.debugBadges.add(debugBadge);
                    }
                    if (this.parent >= 0 || i9 == 0 || !this.fingerDown) {
                        i21 = i19;
                    } else if (!this.dwell.isTracking() || this.dwell.isFired()) {
                        i21 = i19;
                    } else {
                        float fProgress = this.dwell.progress(SystemClock.uptimeMillis());
                        if (fProgress > SkyCycle.ICE_SOLID_C) {
                            this.arcPaint.setColor(Ui.ACCENT);
                            this.arcPaint.setAlpha(i20);
                            this.arcPaint.setStrokeWidth(Ui.dp(getContext(), 3.0f));
                            float fDp4 = f20 + Ui.dp(getContext(), 5.0f);
                            i21 = i19;
                            canvas.drawArc(f19 - fDp4, f7 - fDp4, f19 + fDp4, f7 + fDp4, -90.0f, fProgress * 360.0f, false, this.arcPaint);
                        } else {
                            i21 = i19;
                        }
                    }
                }
                i51++;
                i5 = i11;
                i7 = i21;
                i6 = i12;
                i4 = i13;
            } else {
                return;
            }
        }
    }

    private double angle(int i, double d) {
        double dOffset = (((double) i) - this.spin.offset()) * d;
        while (dOffset > 3.141592653589793d) {
            dOffset -= 6.283185307179586d;
        }
        while (dOffset < -3.141592653589793d) {
            dOffset += 6.283185307179586d;
        }
        return dOffset;
    }

    private float depth(int i, double d) {
        return (float) Math.cos(angle(i, d));
    }

    private boolean isDuplicateGlyph(int i) {
        if (this.items == null || i < 0 || i >= this.items.size()) {
            return false;
        }
        if (this.dupGlyphItems != this.items || this.dupGlyphFlags.length != this.items.size()) {
            this.dupGlyphItems = this.items;
            this.dupGlyphFlags = new boolean[this.items.size()];
            HashSet hashSet = new HashSet();
            for (int i2 = 0; i2 < this.items.size(); i2++) {
                RingItems.Item item = this.items.get(i2);
                if (item.glyph >= 0 && item.numberText == null) {
                    this.dupGlyphFlags[i2] = !hashSet.add(Integer.valueOf(item.glyph));
                }
            }
        }
        return this.dupGlyphFlags[i];
    }

    private void drawLeafGlyph(Canvas canvas, RingItems.Item item, float f, float f2, float f3, int i, boolean z, int i2, int i3, int alpha326) {
        int iSpectrumColor;
        if (!IconPacks.spectrumEnabled()) {
            iSpectrumColor = i;
        } else {
            iSpectrumColor = IconPacks.spectrumColor(i2, i3);
        }
        Drawable drawableResolveIcon = item.resolveIcon();
        if (drawableResolveIcon != null) {
            // 3.330: app artwork full-bleed round;
            // no square bitmap behind/inside puck.
            float f4 = f3 / 2.0f;
            int save330 = canvas.save();
            try {
                android.graphics.Path clip330 =
                        new android.graphics.Path();
                clip330.addCircle(f, f2, f4,
                        android.graphics.Path
                                .Direction.CW);
                canvas.clipPath(clip330);
                float art330 = f4 * 1.22f;
                this.scratchRect.set(f - art330,
                        f2 - art330, f + art330,
                        f2 + art330);
                this.bitmapPaint.setAlpha(alpha326);
                canvas.drawBitmap(
                        iconBitmap(drawableResolveIcon),
                        (Rect) null, this.scratchRect,
                        this.bitmapPaint);
            } finally {
                canvas.restoreToCount(save330);
            }
        } else if (item.numberText != null) {
            Paint paint = this.numberPaint;
            if (!IconPacks.spectrumEnabled() && item.numberColor != 0) {
                iSpectrumColor = item.numberColor;
            }
            paint.setColor(iSpectrumColor);
            this.numberPaint.setTextSize(f3 * 0.62f);
            this.numberPaint.setFakeBoldText(true);
            canvas.drawText(item.numberText, f, f2 + (f3 * 0.22f), this.numberPaint);
            this.numberPaint.setFakeBoldText(false);
        } else if (item.initials != null && !item.initials.isEmpty()) {
            // 3.332: contact initials icon,
            // centred, spectrum colour, depth
            // alpha; selected wireframe globe
            // draws over it (RingZoom road).
            this.numberPaint.setColor(iSpectrumColor);
            this.numberPaint.setAlpha(alpha326);
            this.numberPaint.setTextAlign(Paint.Align.CENTER);
            this.numberPaint.setTextSize(f3 * (item.initials.length() > 1 ? 0.52f : 0.62f));
            this.numberPaint.setFakeBoldText(true);
            canvas.drawText(item.initials, f, f2 + (f3 * 0.19f), this.numberPaint);
            this.numberPaint.setFakeBoldText(false);
        } else if (z) {
            String upperCase = (item.label == null || item.label.isEmpty()) ? "?" : item.label.substring(0, 1).toUpperCase();
            this.numberPaint.setColor(iSpectrumColor);
            this.numberPaint.setTextSize(0.62f * f3);
            this.numberPaint.setFakeBoldText(true);
            canvas.drawText(upperCase, f, f2 + (f3 * 0.22f), this.numberPaint);
            this.numberPaint.setFakeBoldText(false);
        } else if (HolographicIcons328.selected(getContext())) {
            HolographicIcons328.draw(canvas, item.label, item.glyph, f, f2, f3 * 1.22f, alpha326, true, false, iSpectrumColor);
        } else if (!(!CustomIcons291.enabled(getContext()) || !PersonalIcons325.drawRound(getContext(), canvas, item.label, f, f2, f3 * 1.22f, alpha326))) {
            if (PersonalIcons325.selected(getContext())) {
                // Mac pack, no assigned artwork:
                // original recreated spectrum
                // icon -- every item has an
                // icon, no neon overlay.
                this.stroke.setColor(iSpectrumColor);
                this.stroke.setAlpha(alpha326);
                this.stroke.setStrokeWidth(Math.max(1.4f, 0.12f * f3));
                CustomIcons291.drawIcon(canvas, "ring/" + this.parent + "/" + item.label, item.glyph, f, f2, f3 * 1.05f, this.stroke, iSpectrumColor);
            } else {
                this.stroke.setColor(iSpectrumColor);
                this.stroke.setStrokeWidth(Math.max(1.4f, 0.12f * f3));
                int i4 = item.glyph;
                Paint paint2 = this.stroke;
                PageGlyphs.draw(canvas, i4, f, f2, f3, paint2, i2, i3);
                CustomIcons291.drawPuckBadge291(getContext(), canvas, item, this.parent, f, f2, f3, paint2.getColor());
            }
        }
        // 3.332: never a blank puck -- items
        // with no icon/number/initials/glyph
        // draw their label initial.
        if (drawableResolveIcon == null && item.numberText == null
                && (item.initials == null || item.initials.isEmpty())
                && item.glyph < 0 && !z) {
            String letter332 = (item.label == null || item.label.isEmpty())
                    ? "?" : item.label.substring(0, 1).toUpperCase();
            this.numberPaint.setColor(iSpectrumColor);
            this.numberPaint.setAlpha(alpha326);
            this.numberPaint.setTextAlign(Paint.Align.CENTER);
            this.numberPaint.setTextSize(f3 * 0.62f);
            this.numberPaint.setFakeBoldText(true);
            canvas.drawText(letter332, f, f2 + (f3 * 0.22f), this.numberPaint);
            this.numberPaint.setFakeBoldText(false);
        }
        if (item.lockBadge) {
            float f5 = 0.34f * f3;
            float f6 = f + f5;
            float f7 = f2 + f5;
            float f8 = 0.3f * f3;
            this.fill.setColor(Ui.ACCENT);
            this.fill.setAlpha(255);
            BadgeDepth.drawCircle(canvas, f6, f7, f8, Ui.ACCENT);
            this.stroke.setColor(Ui.ACCENT_INK);
            this.stroke.setAlpha(255);
            this.stroke.setStrokeWidth(Math.max(1.2f, 0.22f * f8));
            PageGlyphs.draw(canvas, 11, f6, f7, f8 * 1.15f, this.stroke);
        }
    }

    private Hit dividerHitPool(int i) {
        while (this.dividerHitPoolList.size() <= i) {
            Hit hit = new Hit();
            hit.rect = new RectF();
            this.dividerHitPoolList.add(hit);
        }
        return this.dividerHitPoolList.get(i);
    }

    private Bitmap iconBitmap(Drawable drawable) {
        Bitmap bitmap = this.iconBitmaps.get(drawable);
        if (bitmap == null) {
            int iMax = Math.max(48, Ui.dp(getContext(), 72.0f));
            Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iMax, iMax, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmapCreateBitmap);
            drawable.setBounds(0, 0, iMax, iMax);
            drawable.draw(canvas);
            this.iconBitmaps.put(drawable, bitmapCreateBitmap);
            return bitmapCreateBitmap;
        }
        return bitmap;
    }

    private String ellipsize(String str, TextPaint textPaint, float f) {
        if (str == null) {
            return "";
        }
        String str2 = StringUtils.LF;
        String strReplace = str.replace(StringUtils.LF, StringUtils.SPACE);
        if (textPaint.measureText(strReplace) <= f) {
            return strReplace;
        }
        int i = (int) f;
        int textSize = (int) textPaint.getTextSize();
        if (textPaint.isFakeBoldText()) {
            str2 = "b";
        }
        String str3 = strReplace + "\u0001" + i + "\u0001" + textSize + str2;
        String str4 = this.ellipsizeCache.get(str3);
        if (str4 != null) {
            return str4;
        }
        String string = TextUtils.ellipsize(strReplace, textPaint, f, TextUtils.TruncateAt.END).toString();
        if (this.ellipsizeCache.size() > 512) {
            this.ellipsizeCache.clear();
        }
        this.ellipsizeCache.put(str3, string);
        return string;
    }

    private Paint withAlpha(int i) {
        Paint paint = new Paint();
        paint.setColor(Color.argb(i, 8, 12, 10));
        paint.setStyle(Paint.Style.FILL);
        return paint;
    }

    private static float dist(float f, float f2, float f3, float f4) {
        float f5 = f - f3;
        float f6 = f2 - f4;
        return (float) Math.sqrt((f5 * f5) + (f6 * f6));
    }
}
