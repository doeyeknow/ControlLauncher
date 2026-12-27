/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.IsoDep;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public class ThemedActivity extends Activity {
    private static final AtomicBoolean NFC_EXCHANGE_RUNNING = new AtomicBoolean(false);
    private int appliedDensity;
    private boolean appliedFinder;
    private String appliedFont;
    private boolean finderZoomed;
    private NfcAdapter nfcAdapter;
    private boolean nfcDispatchArmed;

    @Override // android.app.Activity, android.view.ContextThemeWrapper, android.content.ContextWrapper
    protected void attachBaseContext(Context context) {
        IntegrityGuard.check(context);
        CrashGuard.install(context);
        StartupGuard.breadcrumb(context, "attachBaseContext-3.172");
        try {
            int iStoredDisplayDensity = Ui.storedDisplayDensity(context);
            this.appliedDensity = iStoredDisplayDensity;
            if (iStoredDisplayDensity > 0) {
                Configuration configuration = new Configuration(context.getResources().getConfiguration());
                configuration.densityDpi = iStoredDisplayDensity;
                super.attachBaseContext(context.createConfigurationContext(configuration));
                return;
            }
        } catch (Throwable th) {
            this.appliedDensity = 0;
        }
        super.attachBaseContext(context);
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        Ui.applyThemeStyle(this);
        Ui.refreshTheme(this);
        this.appliedFont = Ui.fontFamily(this);
        this.appliedFinder = Ui.finderStyle(this);
        super.onCreate(bundle);
        WindowIcons.apply(this);
    }

    protected boolean finderTitleBar() {
        return (settingsEmbedded() || (this instanceof MainActivity) || (this instanceof FileManagerActivity) || (this instanceof FinderMessagesActivity) || (this instanceof ResourceEditorActivity)) ? false : true;
    }

    public boolean settingsEmbedded() {
        try {
            Intent intent = getIntent();
            return intent != null && intent.getBooleanExtra(InstalledApps.EXTRA_SETTINGS_EMBED, false);
        } catch (Throwable th) {
            return false;
        }
    }

    protected Rect settingsEmbedBounds() {
        int[] intArrayExtra;
        try {
            if (getIntent() == null) {
                intArrayExtra = null;
            } else {
                intArrayExtra = getIntent().getIntArrayExtra(InstalledApps.EXTRA_EMBED_BOUNDS);
            }
            if (intArrayExtra != null && intArrayExtra.length == 4 && intArrayExtra[2] > intArrayExtra[0] && intArrayExtra[3] > intArrayExtra[1]) {
                return new Rect(intArrayExtra[0], intArrayExtra[1], intArrayExtra[2], intArrayExtra[3]);
            }
        } catch (Throwable th) {
        }
        return null;
    }

    protected Rect submenuEmbedBounds() {
        if (settingsEmbedded()) {
            return settingsEmbedBounds();
        }
        return null;
    }

    private boolean embedExcluded(String str) {
        return str == null || str.equals(SettingsAdminActivity.class.getName()) || str.equals(DisplayLockActivity.class.getName()) || str.equals(SettingsActivity.class.getName()) || str.equals(MainActivity.class.getName()) || str.equals(getClass().getName());
    }

    @Override // android.app.Activity
    public void startActivityForResult(Intent intent, int i, Bundle bundle) {
        try {
            Rect rectSubmenuEmbedBounds = submenuEmbedBounds();
            if (rectSubmenuEmbedBounds != null && intent != null && intent.getComponent() != null && getPackageName().equals(intent.getComponent().getPackageName()) && !embedExcluded(intent.getComponent().getClassName())) {
                intent.putExtra(InstalledApps.EXTRA_SETTINGS_EMBED, true);
                intent.putExtra(InstalledApps.EXTRA_EMBED_BOUNDS, new int[]{rectSubmenuEmbedBounds.left, rectSubmenuEmbedBounds.top, rectSubmenuEmbedBounds.right, rectSubmenuEmbedBounds.bottom});
                intent.setFlags((intent.getFlags() & (-268435457) & (-32769)) | 65536);
                super.startActivityForResult(intent, i, InstalledApps.embedOptions(rectSubmenuEmbedBounds));
                return;
            }
        } catch (Throwable th) {
        }
        super.startActivityForResult(intent, i, bundle);
    }

    private LinearLayout embedBreadcrumb() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(Ui.SURFACE);
        int iDp = Ui.dp(this, 12.0f);
        linearLayout.setPadding(iDp, Ui.dp(this, 8.0f), iDp, Ui.dp(this, 8.0f));
        linearLayout.addView(Ui.text(this, "‹ Settings", 15.0f, Ui.ACCENT));
        String string = getTitle() == null ? "" : getTitle().toString();
        if (string.isEmpty() || "Control".equals(string)) {
            try {
                string = getPackageManager().getActivityInfo(getComponentName(), 0).loadLabel(getPackageManager()).toString();
            } catch (Exception e) {
                string = "Control";
            }
        }
        TextView textViewText = Ui.text(this, "  ›  " + string, 15.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.DEFAULT_BOLD);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemedActivity.this.lambda$embedBreadcrumb$0(view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$embedBreadcrumb$0(View view) {
        onBackPressed();
    }

    @Override // android.app.Activity
    public void setContentView(View view) {
        if (view != null) {
            ViewParent parent = view.getParent();
            if (parent instanceof ViewGroup) {
                ((ViewGroup) parent).removeView(view);
            }
        }
        if (view != null && settingsEmbedded()) {
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setBackgroundColor(Ui.BG);
            linearLayout.addView(embedBreadcrumb());
            View view2 = new View(this);
            view2.setBackgroundColor(Ui.LINE);
            linearLayout.addView(view2, new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f))));
            linearLayout.addView(view, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            view = linearLayout;
        } else if (view != null && Ui.finderStyle(this) && finderTitleBar()) {
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setBackgroundColor(Ui.BG);
            String string = getTitle() == null ? "" : getTitle().toString();
            if (string.isEmpty() || "Control".equals(string)) {
                try {
                    string = getPackageManager().getActivityInfo(getComponentName(), 0).loadLabel(getPackageManager()).toString();
                } catch (Exception e) {
                    string = "Control";
                }
            }
            linearLayout2.addView(FinderChrome.titleBar(this, string, new Runnable() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ThemedActivity.this.finish();
                }
            }, new Runnable() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    ThemedActivity.this.lambda$setContentView$1();
                }
            }, new Runnable() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    ThemedActivity.this.lambda$setContentView$2();
                }
            }));
            View view3 = new View(this);
            view3.setBackgroundColor(Ui.LINE);
            linearLayout2.addView(view3, new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f))));
            linearLayout2.addView(view, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            view = linearLayout2;
        }
        super.setContentView(view);
        Ui.applyWindowChrome(this);
        RingZoom.blackChrome(this);
        if (view == null || settingsEmbedded() || !padContentForSystemBars()) {
            return;
        }
        final int paddingLeft = view.getPaddingLeft();
        final int paddingTop = view.getPaddingTop();
        final int paddingRight = view.getPaddingRight();
        final int paddingBottom = view.getPaddingBottom();
        view.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view4, WindowInsets windowInsets) {
                return ThemedActivity.lambda$setContentView$3(paddingLeft, paddingTop, paddingRight, paddingBottom, view4, windowInsets);
            }
        });
        view.requestApplyInsets();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setContentView$1() {
        moveTaskToBack(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setContentView$2() {
        this.finderZoomed = !this.finderZoomed;
        try {
            Window window = getWindow();
            if (this.finderZoomed) {
                window.addFlags(1024);
            } else {
                window.clearFlags(1024);
            }
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ WindowInsets lambda$setContentView$3(int i, int i2, int i3, int i4, View view, WindowInsets windowInsets) {
        int systemWindowInsetTop;
        int systemWindowInsetBottom;
        try {
            if (Ui.transparentNavbar(view.getContext()) || Ui.transparentStatusBar(view.getContext())) {
                systemWindowInsetTop = windowInsets.getSystemWindowInsetTop();
                systemWindowInsetBottom = windowInsets.getSystemWindowInsetBottom();
            } else {
                systemWindowInsetTop = 0;
                systemWindowInsetBottom = 0;
            }
            view.setPadding(i, i2 + systemWindowInsetTop, i3, i4 + systemWindowInsetBottom);
        } catch (Throwable th) {
        }
        return windowInsets;
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        WindowIcons.apply(this);
        OverlayRingService.controlUiResumed();
        boolean zRefreshTheme = Ui.refreshTheme(this);
        boolean zEquals = Ui.fontFamily(this).equals(this.appliedFont);
        boolean z = Ui.storedDisplayDensity(this) != this.appliedDensity;
        boolean z2 = Ui.finderStyle(this) != this.appliedFinder;
        if (recreateOnThemeChange() && (zRefreshTheme || !zEquals || z || z2)) {
            recreate();
            return;
        }
        Ui.applyWindowChrome(this);
        RingZoom.blackChrome(this);
        PowerSaver.applyWindow(this);
        Ui.applyFontFamily(findViewById(android.R.id.content));
        this.appliedFont = Ui.fontFamily(this);
        this.appliedFinder = Ui.finderStyle(this);
        enableNfcDispatch();
        RelayJoinQueue.flush(this);
    }

    @Override // android.app.Activity
    protected void onPause() {
        disableNfcDispatch();
        OverlayRingService.controlUiPaused();
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onNewIntent(Intent intent) {
        Tag tag;
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && (tag = (Tag) intent.getParcelableExtra("android.nfc.extra.TAG")) != null) {
            onNfcTagDiscovered(tag);
        }
    }

    private void enableNfcDispatch() {
        if (Profile.exists(this)) {
            if (this.nfcAdapter == null) {
                this.nfcAdapter = NfcAdapter.getDefaultAdapter(this);
            }
            if (this.nfcAdapter == null || !this.nfcAdapter.isEnabled()) {
                return;
            }
            try {
                this.nfcAdapter.enableForegroundDispatch(this, PendingIntent.getActivity(this, 0, new Intent(this, getClass()).addFlags(PKIFailureInfo.duplicateCertReq), 167772160), null, new String[][]{new String[]{IsoDep.class.getName()}});
                this.nfcDispatchArmed = true;
            } catch (Exception e) {
                this.nfcDispatchArmed = false;
            }
        }
    }

    private void disableNfcDispatch() {
        if (this.nfcAdapter == null || !this.nfcDispatchArmed) {
            return;
        }
        this.nfcDispatchArmed = false;
        try {
            this.nfcAdapter.disableForegroundDispatch(this);
        } catch (Exception e) {
        }
    }

    protected boolean nfcContactExchangeEnabled() {
        return true;
    }

    protected void onNfcTagDiscovered(Tag tag) {
        final IsoDep isoDep;
        if (nfcContactExchangeEnabled() && (isoDep = IsoDep.get(tag)) != null && NFC_EXCHANGE_RUNNING.compareAndSet(false, true)) {
            new Thread(new Runnable() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    ThemedActivity.this.lambda$onNfcTagDiscovered$5(isoDep);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onNfcTagDiscovered$5(IsoDep isoDep) {
        NfcExchangeClient.Result result; // M2: try/catch assign, final copy below
        try {
            try {
                isoDep.setTimeout(2000);
                isoDep.connect();
                result = NfcExchangeClient.exchange(isoDep, this);
                try {
                    isoDep.close();
                } catch (Exception e) {
                }
            } catch (Exception e2) {
                result = new NfcExchangeClient.Result(0, null, null, null);
                try {
                    isoDep.close();
                } catch (Exception e3) {
                }
            }
            NFC_EXCHANGE_RUNNING.set(false);
            final NfcExchangeClient.Result resultFinal = result;
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ThemedActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    ThemedActivity.this.lambda$onNfcTagDiscovered$4(resultFinal);
                }
            });
        } catch (Throwable th) {
            try {
                isoDep.close();
            } catch (Exception e4) {
            }
            NFC_EXCHANGE_RUNNING.set(false);
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: protected */
    /* JADX INFO: renamed from: onNfcExchangeResult, reason: merged with bridge method [inline-methods] */
    public void lambda$onNfcTagDiscovered$4(NfcExchangeClient.Result result) {
        if (result == null || result.status == 3) {
            return;
        }
        if (result.status == 2) {
            Toast.makeText(this, "Tap heard — the other phone needs a Control profile to exchange.", 1).show();
            return;
        }
        if (result.status != 1 || result.presenterPayload == null) {
            Toast.makeText(this, "Tap didn't exchange — keep the backs together and try again.", 1).show();
            return;
        }
        NfcExchangeApplier.ApplyResult applyResultApplyReceived = NfcExchangeApplier.applyReceived(this, result.presenterPayload, result.receivedChannels, result.receivedDetails);
        AudioKeyPayload.Decoded decodedDecode = AudioKeyPayload.decode(result.presenterPayload);
        NfcExchangeApplier.senderSideAfterSuccess(this, decodedDecode, result.sentChannels);
        if (result.detailsDeferred && decodedDecode != null && decodedDecode.pub != null) {
            CardSync.enqueue(this, RelayKeys.b64Url(decodedDecode.pub));
        }
        String str = applyResultApplyReceived.contactMessage;
        String str2 = "";
        if (applyResultApplyReceived.channelsAdded > 0) {
            str2 = StringUtils.SPACE + applyResultApplyReceived.channelsAdded + " private channel" + (applyResultApplyReceived.channelsAdded != 1 ? "s" : "") + " added.";
        }
        Toast.makeText(this, str + str2, 1).show();
    }

    protected boolean recreateOnThemeChange() {
        return true;
    }

    protected boolean padContentForSystemBars() {
        return true;
    }
}
