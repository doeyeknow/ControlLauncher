/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.hardware.fingerprint.FingerprintManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class DisplayLockActivity extends ThemedActivity {
    public static volatile boolean ACTIVE = false;
    private static final Object BRIGHTNESS_RESTORE_LOCK = new Object();
    public static final String EXTRA_AUTO = "display_lock_auto";
    public static final String EXTRA_OVER_KEYGUARD = "display_lock_over_keyguard";
    private static final long NO_FINGERPRINT_SLEEP_MS = 10000;
    private static volatile DisplayLockActivity liveInstance;
    private boolean authenticating;
    private boolean autoMode;
    private boolean brightnessHoldInFlight;
    private volatile boolean brightnessHoldOk;
    private volatile boolean brightnessRestored;
    private Object keyguardListener;
    private boolean kioskFailureLogged;
    private boolean kioskStartedByUs;
    private final Handler lockHandler = new Handler(Looper.getMainLooper());
    private final Runnable noFingerprintSleep = new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda8
        @Override // java.lang.Runnable
        public final void run() {
            DisplayLockActivity.this.lambda$new$1();
        }
    };
    private boolean overKeyguard;
    private boolean overscanApplied;
    private boolean overscanInFlight;
    private boolean overscanRestored;
    private boolean promptDismissed;
    private BroadcastReceiver screenReceiver;
    private CancellationSignal signal;
    private boolean sleeping;
    private boolean slept;
    private boolean started;
    private TextView status;
    private boolean systemBarsListenerInstalled;
    private boolean unavailable;
    private boolean wasKeyguardLocked;

    public static void finishForGripWake() {
        final DisplayLockActivity displayLockActivity = liveInstance;
        if (displayLockActivity == null) {
            return;
        }
        displayLockActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.lambda$finishForGripWake$0(displayLockActivity);
            }
        });
    }

    static /* synthetic */ void lambda$finishForGripWake$0(DisplayLockActivity displayLockActivity) {
        try {
            KeyguardManager keyguardManager = (KeyguardManager) displayLockActivity.getSystemService(KeyguardManager.class);
            if (keyguardManager == null || !keyguardManager.isKeyguardLocked()) {
                UnlockTimeline.event(displayLockActivity, "grip wake, keyguard unlocked");
                displayLockActivity.enableDisplay("grip held");
            } else {
                displayLockActivity.wasKeyguardLocked = true;
                UnlockTimeline.event(displayLockActivity, "grip wake, keyguard LOCKED - waiting on its scan");
                displayLockActivity.recordUnlockRoad("grip wake waiting on keyguard");
            }
        } catch (Throwable th) {
        }
    }

    public static void finishForExternalWake() {
        finishForGripWake();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        if (isFinishing() || this.unavailable) {
            return;
        }
        sleepNow("no fingerprint timeout");
    }

    public static boolean fingerprintReady(Context context) {
        int iCanAuthenticate;
        if (Build.VERSION.SDK_INT < 28) {
            return false;
        }
        if (Build.VERSION.SDK_INT == 28) {
            return true;
        }
        try {
            BiometricManager biometricManager = (BiometricManager) context.getSystemService(BiometricManager.class);
            if (biometricManager == null) {
                return false;
            }
            if (Build.VERSION.SDK_INT >= 30) {
                iCanAuthenticate = biometricManager.canAuthenticate(255);
            } else {
                iCanAuthenticate = biometricManager.canAuthenticate();
            }
            return iCanAuthenticate == 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static void restoreBrightnessAfterUnlock(Context context) {
        final Context applicationContext = context.getApplicationContext();
        final DisplayLockActivity displayLockActivity = liveInstance;
        if (ACTIVE && displayLockActivity != null) {
            displayLockActivity.runOnUiThread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    DisplayLockActivity.lambda$restoreBrightnessAfterUnlock$2(displayLockActivity);
                }
            });
            return;
        }
        SharedPreferences sharedPreferences = Prefs.get(applicationContext);
        if (sharedPreferences.getInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_MODE, -1) >= 0 || sharedPreferences.getInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS, -1) >= 0 || sharedPreferences.getString(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_FLOAT, null) != null) {
            new Thread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda15
                @Override // java.lang.Runnable
                public final void run() {
                    DisplayLockActivity.restoreSavedBrightness(applicationContext, "watchdog unlock");
                }
            }, "display-lock-brightness-unlock-restore").start();
        }
    }

    static /* synthetic */ void lambda$restoreBrightnessAfterUnlock$2(DisplayLockActivity displayLockActivity) {
        KeyguardManager keyguardManager = (KeyguardManager) displayLockActivity.getSystemService(KeyguardManager.class);
        if (keyguardManager == null || !keyguardManager.isKeyguardLocked()) {
            displayLockActivity.enableDisplay("watchdog unlock");
        } else {
            UnlockTimeline.event(displayLockActivity, "brightness restore deferred: keyguard still locked");
        }
    }

    private static String brightnessState(Context context) {
        try {
            return "mode=" + Settings.System.getInt(context.getContentResolver(), "screen_brightness_mode", -1) + " int=" + Settings.System.getInt(context.getContentResolver(), "screen_brightness", -1) + " float=" + Settings.System.getFloat(context.getContentResolver(), "screen_brightness_float", -1.0f);
        } catch (Throwable th) {
            return "unreadable";
        }
    }

    public static void openFullscreen(Context context) {
        openFullscreen(context, false);
    }

    public static void openFullscreenAuto(Context context, boolean z) {
        openFullscreen(context, true, z);
    }

    private static void openFullscreen(Context context, boolean z) {
        openFullscreen(context, z, false);
    }

    private static void openFullscreen(Context context, boolean z, boolean z2) {
        // 3.323 parity: auto road requires explicit enable + prerequisites.
        if (z && !DisplayLockGuard311.autoOpenAllowed311(context, "screen-on-auto")) {
            return;
        }
        Intent intent = new Intent(context, (Class<?>) DisplayLockActivity.class);
        intent.putExtra(EXTRA_AUTO, z);
        intent.putExtra(EXTRA_OVER_KEYGUARD, z2);
        intent.addFlags(268533760);
        try {
            context.startActivity(intent);
        } catch (Exception e) {
        }
    }

    public static boolean isDisplayLockIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !DisplayLockActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    public static boolean openFingerprintEnrollment(Context context) {
        try {
            Intent intent = new Intent(context, (Class<?>) FingerprintEnrollActivity.class);
            intent.addFlags(268533760);
            context.startActivity(intent);
            OwnLog.log(context, "Display lock", "Fingerprint enrollment via fullscreen trampoline");
            return true;
        } catch (Exception e) {
            OwnLog.log(context, "Display lock", "Fingerprint trampoline failed: " + e.getClass().getSimpleName());
            return launchEnrollmentNow(context);
        }
    }

    static boolean launchEnrollmentNow(Context context) {
        ArrayList<Intent> arrayList = new ArrayList();
        if (Build.VERSION.SDK_INT >= 30) {
            Intent intent = new Intent("android.settings.BIOMETRIC_ENROLL");
            intent.putExtra("android.provider.extra.BIOMETRIC_AUTHENTICATORS_ALLOWED", 255);
            arrayList.add(intent);
            arrayList.add(new Intent("android.settings.BIOMETRIC_ENROLL"));
        }
        arrayList.add(new Intent("android.settings.SECURITY_SETTINGS"));
        arrayList.add(new Intent("android.settings.SETTINGS"));
        for (Intent intent2 : arrayList) {
            try {
                ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(intent2, 65536);
                if (resolveInfoResolveActivity == null) {
                    OwnLog.log(context, "Display lock", "Fingerprint enrollment unresolved: " + intent2.getAction());
                } else {
                    intent2.addFlags(268468224);
                    context.startActivity(intent2);
                    OwnLog.log(context, "Display lock", "Fingerprint enrollment: " + intent2.getAction() + " -> " + resolveInfoResolveActivity.activityInfo.packageName + SharePayload.PAGE_PATH + resolveInfoResolveActivity.activityInfo.name);
                    return true;
                }
            } catch (Exception e) {
                OwnLog.log(context, "Display lock", "Fingerprint enrollment failed: " + intent2.getAction() + " (" + e.getClass().getSimpleName() + ")");
            }
        }
        return false;
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean padContentForSystemBars() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean nfcContactExchangeEnabled() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        liveInstance = this;
        ACTIVE = true;
        RecentsKeyService.refreshForDisplayLock();
        this.autoMode = getIntent() != null && getIntent().getBooleanExtra(EXTRA_AUTO, false);
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        this.overKeyguard = getIntent() != null && (getIntent().getBooleanExtra(EXTRA_OVER_KEYGUARD, false) || (keyguardManager != null && (keyguardManager.isKeyguardLocked() || keyguardManager.isKeyguardSecure())));
        this.slept = Prefs.get(this).getBoolean(Prefs.KEY_DISPLAY_LOCK_SLEPT, false);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(-16777216);
        this.status = new TextView(this);
        this.status.setText("Display disabled\nTouch the fingerprint sensor");
        this.status.setTextColor(-10066330);
        this.status.setTextSize(14.0f);
        this.status.setGravity(17);
        frameLayout.addView(this.status, new FrameLayout.LayoutParams(-1, -1));
        frameLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DisplayLockActivity.this.lambda$onCreate$4(view);
            }
        });
        setContentView(frameLayout);
        applyBlackWindow();
        holdManualBrightness();
        hideNavBarByOverscan();
        this.wasKeyguardLocked = keyguardManager != null && keyguardManager.isKeyguardLocked();
        UnlockTimeline.begin(this, "display off engaged (" + (this.autoMode ? "auto" : "manual/grip/orientation") + ", overKeyguard=" + this.overKeyguard + ", keyguardLocked=" + this.wasKeyguardLocked + ", sleptPref=" + this.slept + ")");
        registerKeyguardListener();
        registerScreenReceiver();
        frameLayout.postDelayed(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.this.disableDisplay();
            }
        }, 350L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        if (this.unavailable) {
            finish();
        } else if (!this.slept) {
            this.promptDismissed = false;
            showBiometric();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        boolean z = keyguardManager != null && keyguardManager.isKeyguardLocked();
        UnlockTimeline.event(this, "DisplayLock onResume keyguardLocked=" + z + " slept=" + this.slept + " wasKeyguardLocked=" + this.wasKeyguardLocked);
        if (z) {
            this.wasKeyguardLocked = true;
        }
        if (!z && (this.slept || this.wasKeyguardLocked || (this.autoMode && this.overKeyguard))) {
            enableDisplay("unlock");
            return;
        }
        if (z && !this.unavailable && !this.slept) {
            if (this.autoMode) {
                armNoFingerprintSleep();
            } else {
                sleepNow("phone locked");
            }
        }
        applyBlackWindow();
        holdManualBrightness();
        hideNavBarByOverscan();
        if (!z) {
            engageKiosk();
        }
        if (!this.unavailable && isInMultiWindowMode()) {
            OwnLog.log(this, "Display lock", "Multiwindow engaged during display lock; relaunching fullscreen");
            openFullscreen(this);
        } else {
            maybePromptAfterUnlock();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
            this.wasKeyguardLocked = true;
            cancelBiometric("paused, keyguard locked");
        }
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        if (!z || finishIfKeyguardUnlocked()) {
            return;
        }
        applyBlackWindow();
        maybePromptAfterUnlock();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean finishIfKeyguardUnlocked() {
        if (isFinishing()) {
            return false;
        }
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
            this.wasKeyguardLocked = true;
            return false;
        }
        if (!this.slept && !this.wasKeyguardLocked && (!this.autoMode || !this.overKeyguard)) {
            return false;
        }
        enableDisplay("keyguard unlock (one scan)");
        return true;
    }

    private void registerKeyguardListener() {
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }
        try {
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
            if (keyguardManager == null) {
                return;
            }
            KeyguardManager.KeyguardLockedStateListener keyguardLockedStateListener = new KeyguardManager.KeyguardLockedStateListener() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda11
                @Override // android.app.KeyguardManager.KeyguardLockedStateListener
                public final void onKeyguardLockedStateChanged(boolean z) {
                    DisplayLockActivity.this.lambda$registerKeyguardListener$5(z);
                }
            };
            this.keyguardListener = keyguardLockedStateListener;
            keyguardManager.addKeyguardLockedStateListener(getMainExecutor(), keyguardLockedStateListener);
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$registerKeyguardListener$5(boolean z) {
        UnlockTimeline.event(this, "keyguard -> " + (z ? "LOCKED" : "UNLOCKED"));
        if (z) {
            this.wasKeyguardLocked = true;
            cancelBiometric("keyguard locked");
        } else {
            finishIfKeyguardUnlocked();
        }
    }

    private void unregisterKeyguardListener() {
        if (Build.VERSION.SDK_INT < 33 || this.keyguardListener == null) {
            return;
        }
        try {
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
            if (keyguardManager != null) {
                keyguardManager.removeKeyguardLockedStateListener((KeyguardManager.KeyguardLockedStateListener) this.keyguardListener);
            }
        } catch (Throwable th) {
        }
        this.keyguardListener = null;
    }

    void recordUnlockRoad(String str) {
        try {
            Prefs.get(this).edit().putString(Prefs.KEY_LAST_UNLOCK_ROAD, str + " at " + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date())).apply();
            OwnLog.log(this, "Display lock", "Unlock road: " + str);
        } catch (Throwable th) {
        }
    }

    private void maybePromptAfterUnlock() {
        if (finishIfKeyguardUnlocked() || !this.started || this.slept || this.unavailable || this.promptDismissed || isFinishing()) {
            return;
        }
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
            this.wasKeyguardLocked = true;
        } else {
            getWindow().getDecorView().post(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    DisplayLockActivity.this.showBiometric();
                }
            });
        }
    }

    @Override // android.app.Activity
    public void onMultiWindowModeChanged(boolean z) {
        super.onMultiWindowModeChanged(z);
        if (z && !this.unavailable && !isFinishing()) {
            OwnLog.log(this, "Display lock", "Multiwindow engaged during display lock; relaunching fullscreen");
            openFullscreen(this);
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        UnlockTimeline.event(this, "DisplayLock onDestroy");
        unregisterScreenReceiver();
        unregisterKeyguardListener();
        cancelBiometric("destroy");
        exitKiosk();
        if (liveInstance == this) {
            liveInstance = null;
        }
        ACTIVE = false;
        RecentsKeyService.refreshForDisplayLock();
        this.lockHandler.removeCallbacks(this.noFingerprintSleep);
        if (liveInstance == null) {
            restoreBrightness("destroy");
        } else {
            UnlockTimeline.event(this, "brightness restore skipped on destroy: newer display lock owns it");
        }
        restoreOverscan();
        super.onDestroy();
    }

    private void hideNavBarByOverscan() {
        if (this.overscanApplied || this.overscanInFlight || this.overscanRestored) {
            return;
        }
        this.overscanInFlight = true;
        new Thread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.this.lambda$hideNavBarByOverscan$6();
            }
        }, "display-lock-overscan").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hideNavBarByOverscan$6() {
        BridgeOps.WmState wmState;
        try {
            int iNavigationBarHeight = InstalledApps.navigationBarHeight(this);
            if (iNavigationBarHeight > 0) {
                for (int i = 0; i < 4 && !this.overscanApplied; i++) {
                    try {
                        ShellBridgeClient.Response responseWmGet = ShellBridgeClient.wmGet(this);
                        if (responseWmGet == null || !responseWmGet.ok) {
                            wmState = null;
                        } else {
                            wmState = BridgeOps.parseWmState(responseWmGet.text);
                        }
                        if (wmState == null || wmState.overscan == null) {
                            throw new Exception("overscan unreadable");
                        }
                        int[] overscanTuple = parseOverscanTuple(wmState.overscan);
                        if (overscanTuple == null) {
                            throw new Exception("overscan unparsable");
                        }
                        SharedPreferences sharedPreferences = Prefs.get(this);
                        if (sharedPreferences.getString(Prefs.KEY_DISPLAY_LOCK_SAVED_OVERSCAN, null) == null) {
                            sharedPreferences.edit().putString(Prefs.KEY_DISPLAY_LOCK_SAVED_OVERSCAN, wmState.overscan).apply();
                        }
                        int iMax = Math.max(-500, overscanTuple[3] - iNavigationBarHeight);
                        ShellBridgeClient.Response responseWmSetOverscan = ShellBridgeClient.wmSetOverscan(this, overscanTuple[0], overscanTuple[1], overscanTuple[2], iMax);
                        if (responseWmSetOverscan != null && responseWmSetOverscan.ok) {
                            this.overscanApplied = true;
                            OwnLog.log(this, "Display lock", "Navbar removed by overscan bottom=" + iMax);
                        } else {
                            throw new Exception(responseWmSetOverscan == null ? "no bridge reply" : responseWmSetOverscan.error);
                        }
                    } catch (Exception e) {
                        if (i == 3) {
                            OwnLog.log(this, "Display lock", "Overscan navbar removal failed: " + e.getClass().getSimpleName() + "; immersive hide only");
                        } else {
                            try {
                                Thread.sleep(1500L);
                            } catch (InterruptedException e2) {
                            }
                        }
                    }
                }
                this.overscanInFlight = false;
                return;
            }
            this.overscanInFlight = false;
        } catch (Throwable th) {
            this.overscanInFlight = false;
            throw th;
        }
    }

    private void restoreOverscan() {
        if (this.overscanRestored) {
            return;
        }
        this.overscanRestored = true;
        final Context applicationContext = getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.lambda$restoreOverscan$7(applicationContext);
            }
        }, "display-lock-overscan-restore").start();
    }

    static /* synthetic */ void lambda$restoreOverscan$7(Context context) {
        try {
            SharedPreferences sharedPreferences = Prefs.get(context);
            int[] overscanTuple = parseOverscanTuple(sharedPreferences.getString(Prefs.KEY_DISPLAY_LOCK_SAVED_OVERSCAN, null));
            if (overscanTuple == null) {
                return;
            }
            ShellBridgeClient.Response responseWmSetOverscan = ShellBridgeClient.wmSetOverscan(context, overscanTuple[0], overscanTuple[1], overscanTuple[2], overscanTuple[3]);
            if (responseWmSetOverscan != null && responseWmSetOverscan.ok) {
                sharedPreferences.edit().remove(Prefs.KEY_DISPLAY_LOCK_SAVED_OVERSCAN).apply();
                OwnLog.log(context, "Display lock", "Overscan restored after display lock");
            } else {
                OwnLog.log(context, "Display lock", "Overscan restore failed; saved value kept");
            }
        } catch (Exception e) {
            OwnLog.log(context, "Display lock", "Overscan restore failed: " + e.getClass().getSimpleName());
        }
    }

    private static int[] parseOverscanTuple(String str) {
        if (str == null) {
            return null;
        }
        String[] strArrSplit = str.split(",");
        if (strArrSplit.length != 4) {
            return null;
        }
        try {
            return new int[]{Integer.parseInt(strArrSplit[0].trim()), Integer.parseInt(strArrSplit[1].trim()), Integer.parseInt(strArrSplit[2].trim()), Integer.parseInt(strArrSplit[3].trim())};
        } catch (Exception e) {
            return null;
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.unavailable) {
            finish();
        }
    }

    private void holdManualBrightness() {
        if (this.brightnessHoldOk || this.brightnessHoldInFlight || this.brightnessRestored) {
            return;
        }
        this.brightnessHoldInFlight = true;
        final Context applicationContext = getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.this.lambda$holdManualBrightness$8(applicationContext);
            }
        }, "display-lock-brightness").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$holdManualBrightness$8(Context context) {
        synchronized (BRIGHTNESS_RESTORE_LOCK) {
            try {
                try {
                    if (!this.brightnessRestored && !isFinishing()) {
                        boolean z = true;
                        int i = Settings.System.getInt(context.getContentResolver(), "screen_brightness_mode", 1);
                        int i2 = Settings.System.getInt(context.getContentResolver(), "screen_brightness", 128);
                        float f = Settings.System.getFloat(context.getContentResolver(), "screen_brightness_float", -1.0f);
                        SharedPreferences sharedPreferences = Prefs.get(context);
                        boolean z2 = sharedPreferences.getInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_MODE, -1) >= 0 && (i == 0 && i2 == 0 && (f > SkyCycle.ICE_SOLID_C ? 1 : (f == SkyCycle.ICE_SOLID_C ? 0 : -1)) >= 0 && (f > 0.001f ? 1 : (f == 0.001f ? 0 : -1)) <= 0);
                        if (!z2) {
                            sharedPreferences.edit().putInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_MODE, i).putInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS, i2).putString(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_FLOAT, String.valueOf(f)).commit();
                        }
                        UnlockTimeline.event(context, "brightness before hold: " + brightnessState(context) + (z2 ? " (reusing crashed-lock snapshot)" : " (snapshot saved)"));
                        if (!this.brightnessRestored && !isFinishing()) {
                            boolean zPutBrightnessSetting = putBrightnessSetting(context, "screen_brightness_mode", "0");
                            boolean zPutBrightnessSetting2 = putBrightnessSetting(context, "screen_brightness_float", "0.0");
                            boolean zPutBrightnessSetting3 = putBrightnessSetting(context, "screen_brightness", "0");
                            if (!zPutBrightnessSetting || (!zPutBrightnessSetting2 && !zPutBrightnessSetting3)) {
                                z = false;
                            }
                            this.brightnessHoldOk = z;
                            UnlockTimeline.event(context, "brightness during hold: " + brightnessState(context) + " holdOk=" + this.brightnessHoldOk);
                            OwnLog.log(context, "Display lock", "Brightness hold mode=" + zPutBrightnessSetting + " float=" + zPutBrightnessSetting2 + " int=" + zPutBrightnessSetting3 + " state=" + brightnessState(context));
                            this.brightnessHoldInFlight = false;
                            return;
                        }
                        this.brightnessHoldInFlight = false;
                        return;
                    }
                    this.brightnessHoldInFlight = false;
                } catch (Exception e) {
                    OwnLog.log(context, "Display lock", "Brightness hold failed: " + e.getClass().getSimpleName());
                }
            } catch (Throwable th) {
                this.brightnessHoldInFlight = false;
                throw th;
            }
        }
    }

    private void restoreBrightness() {
        restoreBrightness("exit");
    }

    private void restoreBrightness(final String str) {
        if (this.brightnessRestored) {
            return;
        }
        this.brightnessRestored = true;
        final Context applicationContext = getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.restoreSavedBrightness(applicationContext, str);
            }
        }, "display-lock-brightness-restore").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void restoreSavedBrightness(Context context, String str) {
        float f;
        float f2;
        String str2;
        synchronized (BRIGHTNESS_RESTORE_LOCK) {
            try {
                SharedPreferences sharedPreferences = Prefs.get(context);
                int i = -1;
                int i2 = sharedPreferences.getInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_MODE, -1);
                int iRound = sharedPreferences.getInt(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS, -1);
                String string = sharedPreferences.getString(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_FLOAT, null);
                if (i2 < 0 && iRound < 0 && string == null) {
                    UnlockTimeline.event(context, "brightness restore (" + str + "): no snapshot, current " + brightnessState(context));
                    return;
                }
                if (string == null) {
                    f = -1.0f;
                } else {
                    try {
                        f = Float.parseFloat(string);
                    } catch (NumberFormatException e) {
                        f = -1.0f;
                    }
                }
                if (f < SkyCycle.ICE_SOLID_C && iRound >= 0) {
                    f2 = iRound / 255.0f;
                } else {
                    f2 = f;
                }
                if (iRound < 0 && f2 >= SkyCycle.ICE_SOLID_C) {
                    iRound = Math.round(255.0f * f2);
                }
                if (i2 < 0) {
                    i2 = 1;
                }
                String strBrightnessState = brightnessState(context);
                int i3 = 1;
                boolean z = false;
                while (i3 <= 5 && !z) {
                    putBrightnessSetting(context, "screen_brightness_mode", "0");
                    if (iRound >= 0) {
                        putBrightnessSetting(context, "screen_brightness", String.valueOf(iRound));
                    }
                    if (f2 >= SkyCycle.ICE_SOLID_C) {
                        putBrightnessSetting(context, "screen_brightness_float", String.valueOf(f2));
                    }
                    putBrightnessSetting(context, "screen_brightness_mode", String.valueOf(i2));
                    int i4 = Settings.System.getInt(context.getContentResolver(), "screen_brightness_mode", i);
                    int i5 = Settings.System.getInt(context.getContentResolver(), "screen_brightness", i);
                    float f3 = Settings.System.getFloat(context.getContentResolver(), "screen_brightness_float", -1.0f);
                    boolean z2 = i4 == i2 && (iRound < 0 || Math.abs(i5 - iRound) <= 2 || i2 == 1) && (f2 < SkyCycle.ICE_SOLID_C || Math.abs(f3 - f2) <= 0.02f || (i2 == 1 && f3 > 0.001f));
                    if (!z2 && i3 < 5) {
                        try {
                            Thread.sleep(400L);
                        } catch (InterruptedException e2) {
                        }
                    }
                    i3++;
                    z = z2;
                    i = -1;
                }
                if (z) {
                    sharedPreferences.edit().remove(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_MODE).remove(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS).remove(Prefs.KEY_DISPLAY_LOCK_SAVED_BRIGHTNESS_FLOAT).commit();
                }
                UnlockTimeline.event(context, "brightness after restore (" + str + "): before=" + strBrightnessState + " target mode=" + i2 + " int=" + iRound + " float=" + f2 + " after=" + brightnessState(context) + " ok=" + z + " attempts=" + i3 + " powerSaver=" + PowerSaver.isActive(context));
                if (z) {
                    str2 = "Brightness restored exactly after display lock (" + str + ")";
                } else {
                    str2 = "Brightness restore failed; saved values kept (" + str + ")";
                }
                OwnLog.log(context, "Display lock", str2);
            } catch (Exception e3) {
                OwnLog.log(context, "Display lock", "Brightness restore failed: " + e3.getClass().getSimpleName());
            }
        }
    }

    private String readBrightnessSetting(String str) {
        try {
            ShellBridgeClient.Response response = ShellBridgeClient.settingGet(this, "system", str);
            return (response == null || !response.ok || response.text == null) ? "?" : response.text.trim();
        } catch (Exception e) {
            return "?";
        }
    }

    private boolean putBrightnessSetting(String str, String str2) {
        return putBrightnessSetting(this, str, str2);
    }

    private static boolean putBrightnessSetting(Context context, String str, String str2) {
        try {
            ShellBridgeClient.Response response = ShellBridgeClient.settingPut(context, "system", str, str2);
            if (response != null && response.ok) {
                return true;
            }
        } catch (Exception e) {
        }
        try {
            if (Settings.System.canWrite(context)) {
                if (str.endsWith("_float")) {
                    return Settings.System.putFloat(context.getContentResolver(), str, Float.parseFloat(str2));
                }
                return Settings.System.putInt(context.getContentResolver(), str, Integer.parseInt(str2));
            }
            return false;
        } catch (Exception e2) {
            return false;
        }
    }

    private void applyBlackWindow() {
        try {
            Window window = getWindow();
            if (window == null) {
                return;
            }
            window.setStatusBarColor(-16777216);
            window.setNavigationBarColor(-16777216);
            window.clearFlags(128);
            window.addFlags(1792);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.screenBrightness = this.unavailable ? 0.01f : SkyCycle.ICE_SOLID_C;
            window.setAttributes(attributes);
            View decorView = window.getDecorView();
            if (Build.VERSION.SDK_INT >= 30) {
                window.setDecorFitsSystemWindows(false);
            }
            hideSystemBars();
            if (!this.systemBarsListenerInstalled) {
                this.systemBarsListenerInstalled = true;
                decorView.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda4
                    @Override // android.view.View.OnApplyWindowInsetsListener
                    public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                        return DisplayLockActivity.this.lambda$applyBlackWindow$10(view, windowInsets);
                    }
                });
            }
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ WindowInsets lambda$applyBlackWindow$10(View view, WindowInsets windowInsets) {
        if (Build.VERSION.SDK_INT >= 30 && windowInsets.isVisible(WindowInsets.Type.systemBars())) {
            view.post(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    DisplayLockActivity.this.hideSystemBars();
                }
            });
        }
        return windowInsets;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideSystemBars() {
        WindowInsetsController insetsController;
        try {
            Window window = getWindow();
            if (window == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 30 && (insetsController = window.getInsetsController()) != null) {
                insetsController.setSystemBarsBehavior(2);
                insetsController.hide(WindowInsets.Type.systemBars());
            }
            window.getDecorView().setSystemUiVisibility(5894);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void disableDisplay() {
        if (this.started || isFinishing()) {
            return;
        }
        this.started = true;
        OwnLog.log(this, "Display lock", "Display disable requested");
        if (this.status != null) {
            this.status.setText("Display disabled\nTouch the fingerprint sensor");
        }
        if (!fingerprintReady(this)) {
            showBiometric();
            return;
        }
        if (this.autoMode) {
            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
            if (keyguardManager == null || !keyguardManager.isKeyguardLocked()) {
                showBiometric();
            }
            armNoFingerprintSleep();
            return;
        }
        sleepNow("display off");
    }

    private void sleepNow(final String str) {
        if (this.sleeping || isFinishing()) {
            return;
        }
        this.sleeping = true;
        cancelBiometric("panel sleep: " + str);
        UnlockTimeline.event(this, "sleep requested (" + str + ")");
        try {
            getWindow().clearFlags(128);
        } catch (Exception e) {
        }
        new Thread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.this.lambda$sleepNow$12(str);
            }
        }, "display-lock-sleep").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sleepNow$12(final String str) {
        String simpleName = "";
        boolean z = false;
        for (int i = 0; i < 4 && !z; i++) {
            try {
                ShellBridgeClient.Response responseInputKey = ShellBridgeClient.inputKey(this, 223);
                z = responseInputKey != null && responseInputKey.ok;
                if (!z && responseInputKey != null) {
                    simpleName = responseInputKey.error;
                }
            } catch (Exception e) {
                simpleName = e.getClass().getSimpleName();
            }
            if (!z) {
                try {
                    Thread.sleep(1500L);
                } catch (InterruptedException e2) {
                }
            }
        }
        if (!z) {
            OwnLog.log(this, "Display lock", "Sleep keyevent refused: " + simpleName);
        }
        final boolean zSleep = z; // M2: capture copy; z is reassigned in the retry loop
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                DisplayLockActivity.this.lambda$sleepNow$11(zSleep, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sleepNow$11(boolean z, String str) {
        this.sleeping = false;
        UnlockTimeline.event(this, "sleep " + (z ? "OK, panel off" : "FAILED, black lock"));
        if (!z) {
            OwnLog.log(this, "Display lock", "No sleep road; Control black lock at minimum brightness");
            applyBlackWindow();
            showBiometric();
            armNoFingerprintSleep();
            return;
        }
        this.slept = true;
        Prefs.get(this).edit().putBoolean(Prefs.KEY_DISPLAY_LOCK_SLEPT, true).apply();
        OwnLog.log(this, "Display lock", "Backlight off via bridge sleep keyevent (" + str + ")");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void armNoFingerprintSleep() {
        this.lockHandler.removeCallbacks(this.noFingerprintSleep);
        this.lockHandler.postDelayed(this.noFingerprintSleep, 10000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showBiometric() {
        if (this.authenticating || isFinishing() || this.slept) {
            return;
        }
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KeyguardManager.class);
        if (keyguardManager != null && keyguardManager.isKeyguardLocked()) {
            this.wasKeyguardLocked = true;
            return;
        }
        if (!fingerprintReady(this)) {
            showUnavailable("No fingerprint is ready.\nTap to exit, then Add fingerprint in Settings.");
            return;
        }
        try {
            FingerprintManager fingerprintManager = (FingerprintManager) getSystemService(FingerprintManager.class);
            if (fingerprintManager != null && fingerprintManager.isHardwareDetected() && fingerprintManager.hasEnrolledFingerprints()) {
                this.authenticating = true;
                UnlockTimeline.event(this, "silent fingerprint listener ARMED (keyguard unlocked)");
                this.signal = new CancellationSignal();
                if (this.status != null) {
                    this.status.setText("");
                }
                armNoFingerprintSleep();
                fingerprintManager.authenticate(null, this.signal, 0, new FingerprintManager.AuthenticationCallback() { // from class: app.control.launcher.DisplayLockActivity.1
                    @Override // android.hardware.fingerprint.FingerprintManager.AuthenticationCallback
                    public void onAuthenticationSucceeded(FingerprintManager.AuthenticationResult authenticationResult) {
                        DisplayLockActivity.this.authenticating = false;
                        UnlockTimeline.event(DisplayLockActivity.this, "silent fingerprint SUCCESS");
                        DisplayLockActivity.this.enableDisplay("fingerprint");
                    }

                    @Override // android.hardware.fingerprint.FingerprintManager.AuthenticationCallback
                    public void onAuthenticationFailed() {
                        UnlockTimeline.event(DisplayLockActivity.this, "silent fingerprint not recognized");
                        DisplayLockActivity.this.armNoFingerprintSleep();
                    }

                    @Override // android.hardware.fingerprint.FingerprintManager.AuthenticationCallback
                    public void onAuthenticationError(int i, CharSequence charSequence) {
                        DisplayLockActivity.this.authenticating = false;
                        UnlockTimeline.event(DisplayLockActivity.this, "silent fingerprint error " + i);
                        DisplayLockActivity.this.armNoFingerprintSleep();
                        if (i == 7 || i == 9) {
                            if (DisplayLockActivity.this.status != null) {
                                DisplayLockActivity.this.status.setText("Fingerprint locked out.\nTap to try again.");
                            }
                        } else if (i == 11 || i == 12 || i == 1) {
                            DisplayLockActivity.this.showUnavailable("No fingerprint is ready.\nTap to exit, then Add fingerprint in Settings.");
                        } else {
                            OwnLog.log(DisplayLockActivity.this, "Display lock", "Silent fingerprint error " + i + "; falling back to prompt");
                            DisplayLockActivity.this.showBiometricPrompt();
                        }
                    }
                }, this.lockHandler);
                return;
            }
        } catch (Exception e) {
        }
        showBiometricPrompt();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showBiometricPrompt() {
        if (this.authenticating || isFinishing() || this.slept) {
            return;
        }
        if (Build.VERSION.SDK_INT < 28) {
            showUnavailable("Fingerprint unlock needs Android 9 or newer.\nTap to exit.");
            return;
        }
        this.authenticating = true;
        this.signal = new CancellationSignal();
        BiometricPrompt.Builder negativeButton = new BiometricPrompt.Builder(this).setTitle("Enable display").setSubtitle("Touch the fingerprint sensor").setNegativeButton("Keep display off", getMainExecutor(), new DialogInterface.OnClickListener() { // from class: app.control.launcher.DisplayLockActivity$$ExternalSyntheticLambda13
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DisplayLockActivity.this.lambda$showBiometricPrompt$13(dialogInterface, i);
            }
        });
        if (Build.VERSION.SDK_INT >= 30) {
            negativeButton.setAllowedAuthenticators(255);
        }
        BiometricPrompt biometricPromptBuild = negativeButton.build();
        UnlockTimeline.event(this, "biometric prompt shown");
        armNoFingerprintSleep();
        biometricPromptBuild.authenticate(this.signal, getMainExecutor(), new BiometricPrompt.AuthenticationCallback() { // from class: app.control.launcher.DisplayLockActivity.2
            @Override // android.hardware.biometrics.BiometricPrompt.AuthenticationCallback
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult authenticationResult) {
                DisplayLockActivity.this.authenticating = false;
                UnlockTimeline.event(DisplayLockActivity.this, "biometric prompt SUCCESS");
                DisplayLockActivity.this.enableDisplay("fingerprint");
            }

            @Override // android.hardware.biometrics.BiometricPrompt.AuthenticationCallback
            public void onAuthenticationError(int i, CharSequence charSequence) {
                DisplayLockActivity.this.authenticating = false;
                DisplayLockActivity.this.promptDismissed = true;
                DisplayLockActivity.this.armNoFingerprintSleep();
                if (i == 11 || i == 12 || i == 1) {
                    DisplayLockActivity.this.showUnavailable("No fingerprint is ready.\nTap to exit, then Add fingerprint in Settings.");
                } else if ((i == 7 || i == 9) && DisplayLockActivity.this.status != null) {
                    DisplayLockActivity.this.status.setText("Fingerprint locked out.\nTap to try again.");
                }
            }

            @Override // android.hardware.biometrics.BiometricPrompt.AuthenticationCallback
            public void onAuthenticationFailed() {
                DisplayLockActivity.this.armNoFingerprintSleep();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showBiometricPrompt$13(DialogInterface dialogInterface, int i) {
        this.authenticating = false;
        this.promptDismissed = true;
        armNoFingerprintSleep();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showUnavailable(String str) {
        this.unavailable = true;
        this.authenticating = false;
        applyBlackWindow();
        if (this.status != null) {
            this.status.setText(str);
        }
        OwnLog.log(this, "Display lock", "Fingerprint unavailable");
    }

    private void engageKiosk() {
        if (this.kioskStartedByUs || isFinishing() || !Prefs.get(this).getBoolean(Prefs.KEY_DISPLAY_OFF_KIOSK, true)) {
            return;
        }
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService(ActivityManager.class);
            if (activityManager != null && activityManager.getLockTaskModeState() != 0) {
                return;
            }
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getSystemService(DevicePolicyManager.class);
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(getPackageName())) {
                if (!devicePolicyManager.isLockTaskPermitted(getPackageName())) {
                    String[] lockTaskPackages = devicePolicyManager.getLockTaskPackages(AdminControl.component(this));
                    ArrayList arrayList = new ArrayList();
                    if (lockTaskPackages != null) {
                        for (String str : lockTaskPackages) {
                            arrayList.add(str);
                        }
                    }
                    arrayList.add(getPackageName());
                    devicePolicyManager.setLockTaskPackages(AdminControl.component(this), (String[]) arrayList.toArray(new String[0]));
                }
                KioskLock277.apply(this);
                startLockTask();
                this.kioskStartedByUs = true;
                UnlockTimeline.event(this, "kiosk lock-task started");
                OwnLog.log(this, "Display lock", "Kiosk (lock task) started for display off");
                return;
            }
            if (!this.kioskFailureLogged) {
                this.kioskFailureLogged = true;
                OwnLog.log(this, "Display lock", "Kiosk while display off skipped: Control is not device owner");
            }
        } catch (Exception e) {
            if (!this.kioskFailureLogged) {
                this.kioskFailureLogged = true;
                OwnLog.log(this, "Display lock", "Kiosk start refused: " + e.getClass().getSimpleName() + "; display off proceeds unpinned");
            }
        }
    }

    private void exitKiosk() {
        if (this.kioskStartedByUs) {
            this.kioskStartedByUs = false;
            try {
                stopLockTask();
                KioskLock277.restore(this);
                UnlockTimeline.event(this, "kiosk lock-task stopped");
                OwnLog.log(this, "Display lock", "Kiosk (lock task) stopped");
            } catch (Exception e) {
                OwnLog.log(this, "Display lock", "Kiosk stop refused: " + e.getClass().getSimpleName());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelBiometric(String str) {
        if (this.signal != null) {
            try {
                this.signal.cancel();
            } catch (Throwable th) {
            }
            this.signal = null;
            if (this.authenticating) {
                UnlockTimeline.event(this, "fingerprint listener DISARMED (" + str + ")");
            }
        }
        this.authenticating = false;
    }

    private void registerScreenReceiver() {
        try {
            this.screenReceiver = new BroadcastReceiver() { // from class: app.control.launcher.DisplayLockActivity.3
                @Override // android.content.BroadcastReceiver
                public void onReceive(Context context, Intent intent) {
                    String action = intent.getAction();
                    KeyguardManager keyguardManager = (KeyguardManager) DisplayLockActivity.this.getSystemService(KeyguardManager.class);
                    UnlockTimeline.event(DisplayLockActivity.this, action + " keyguardLocked=" + (keyguardManager != null && keyguardManager.isKeyguardLocked()) + " slept=" + DisplayLockActivity.this.slept);
                    if ("android.intent.action.SCREEN_OFF".equals(action)) {
                        DisplayLockActivity.this.cancelBiometric("screen off");
                    }
                    if ("android.intent.action.USER_PRESENT".equals(action)) {
                        DisplayLockActivity.this.finishIfKeyguardUnlocked();
                    }
                }
            };
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction("android.intent.action.SCREEN_ON");
            intentFilter.addAction("android.intent.action.SCREEN_OFF");
            intentFilter.addAction("android.intent.action.USER_PRESENT");
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(this.screenReceiver, intentFilter, 4);
            } else {
                registerReceiver(this.screenReceiver, intentFilter);
            }
        } catch (Throwable th) {
        }
    }

    private void unregisterScreenReceiver() {
        if (this.screenReceiver == null) {
            return;
        }
        try {
            unregisterReceiver(this.screenReceiver);
        } catch (Throwable th) {
        }
        this.screenReceiver = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void enableDisplay(String str) {
        UnlockTimeline.event(this, "enableDisplay (" + str + ")");
        recordUnlockRoad(str);
        SkyIntroView.noteUnlocked(this, "display off exit: " + str);
        exitKiosk();
        ACTIVE = false;
        RecentsKeyService.refreshForDisplayLock();
        this.lockHandler.removeCallbacks(this.noFingerprintSleep);
        try {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.screenBrightness = -1.0f;
            getWindow().setAttributes(attributes);
        } catch (Throwable th) {
        }
        restoreBrightness(str);
        restoreOverscan();
        Prefs.get(this).edit().remove(Prefs.KEY_DISPLAY_LOCK_SLEPT).apply();
        if (isFinishing()) {
            return;
        }
        OwnLog.log(this, "Display lock", "Display enabled via " + str);
        finish();
    }
}
