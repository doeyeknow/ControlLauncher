/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.text.Editable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public class MessagesPage extends LinearLayout implements PagerLayout.PagerPage {
    private static final long AUTO_ADVANCE_IDLE_MS = 6000;
    private static final long AUTO_ADVANCE_INTERVAL_MS = 5000;
    private List<Msg> all;
    private List<Folder> allFolders;
    private final Runnable archiveCheck;
    private final Handler archiveHandler;
    private boolean archiveWatcherRunning;
    private boolean archivedDuringOpen;
    private final Handler autoAdvanceHandler;
    private boolean autoAdvanceRunning;
    private final Runnable autoAdvanceTick;
    private volatile String cachedDefaultSmsPackage;
    private View chatFallback;
    private ChatPage chatPage;
    private boolean chatShown;
    private boolean chatThreadOpen;
    private CloseListener closeListener;
    private boolean composeFocusPending;
    private volatile Map<String, String> contactNamesByEmail;
    private volatile Map<String, String> contactNamesByPhone;
    private volatile Map<String, String> contactNamesByRelayKey;
    private List<Folder> currentFolders;
    private Button filterButton;
    private int filterMode;
    private boolean folderOpen;
    private final Map<String, Long> inViewSince;
    private long lastUserInteractionMs;
    private final ExecutorService loadExecutor;
    private final Handler mainHandler;
    private LinearLayout openedBox;
    private final List<CardRef> openedCards;
    private TextView openedCountView;
    private Folder openedFolder;
    private int openedRenderLimit;
    private ScrollView openedScroll;
    private boolean pageShown;
    private boolean pendingRefresh;
    private final List<Runnable> refreshCallbacks;
    private boolean refreshing;
    private boolean replyComposing;
    private final Map<String, String> replyDrafts;
    private final Handler searchHandler;
    private EditText searchInput;
    private String searchQuery;
    private final Runnable searchRebuild;
    private Button setupBanner;
    private ContentObserver smsObserver;
    private final Runnable smsRefreshDebounce;
    private final Runnable stackArchiveCheck;
    private final Handler stackArchiveHandler;
    private boolean stackArchiveWatcherRunning;
    private String stackFrontKey;
    private long stackFrontSinceMs;
    private FolderStackView stackView;
    private final FrameLayout stage;
    private boolean swipeCloseArmed;
    private boolean swipeCloseFired;
    private float swipeDownX;
    private float swipeDownY;
    private LinearLayout topBar;
    private final Runnable touchWatchdog;
    private boolean transparentBackground;
    private long watchdogExpectedMs;
    private static final String[] MSG_PKGS = {"com.facebook.orca", "com.facebook.katana", "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.thoughtcrime.securesms", "com.google.android.apps.messaging", "com.samsung.android.messaging", "com.enflick.android.TextNow", "com.pinger.textfree", "com.google.android.gm", "com.microsoft.office.outlook", "com.yahoo.mobile.client.android.mail", "com.google.android.apps.inbox", "com.google.android.googlequicksearchbox", "com.google.android.apps.bard", "com.openai.chatgpt", "com.microsoft.copilot", "com.amazon.dee.app", "com.discord", "com.instagram.android", "com.snapchat.android", "com.skype.raider", "com.viber.voip", "jp.naver.line.android", "com.tencent.mm", "org.thoughtcrime.securesms"};
    private static final String[] FILTER_LABELS = {"All", "Starred", "Texts", "Control", "Apps", "Email", "Spam/codes"};

    public interface CloseListener {
        void onRequestClose();
    }

    public void setCloseListener(CloseListener closeListener) {
        this.closeListener = closeListener;
    }

    // 3.374 tilt/pressure stack control.
    private boolean touchDown374;

    public boolean touchDown374() {
        return this.touchDown374;
    }

    public boolean stackFolderOpen374() {
        return this.folderOpen
                || this.chatThreadOpen;
    }

    /** Tilt moves the stack (cards). */
    public boolean tiltStack374(
            double deltaCards, boolean snap) {
        if (this.folderOpen
                || this.chatThreadOpen
                || this.stackView == null) {
            return false;
        }
        return this.stackView.tiltBy374(
                deltaCards, snap);
    }

    /** Pressure raise selects front folder. */
    public boolean openFrontStack374() {
        if (this.folderOpen
                || this.chatThreadOpen
                || this.stackView == null) {
            return false;
        }
        Folder f = this.stackView.frontFolder();
        if (f == null) return false;
        lambda$showThreadOptions$10(f);
        return true;
    }

    public void setTransparentBackground(boolean z) {
        this.transparentBackground = z;
        applyBackgroundMode();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public int translucentGround(int i) {
        return Color.argb(i, Color.red(Ui.BG), Color.green(Ui.BG), Color.blue(Ui.BG));
    }

    private void applyBackgroundMode() {
        setBackgroundColor(this.transparentBackground ? 0 : Color.BLACK);
        if (this.topBar != null) {
            // 3.374 (Tim): no background at all
            // in the ring activity -- no panel
            // behind the toolbar either.
            this.topBar.setBackgroundColor(this.transparentBackground ? 0 : Color.BLACK);
        }
        if (this.stage != null) {
            this.stage.setBackgroundColor(this.transparentBackground ? 0 : Color.BLACK);
        }
        if (this.stackView != null) {
            this.stackView.setBackgroundColor(this.transparentBackground ? 0 : Color.BLACK);
            this.stackView.invalidate();
        }
        if (this.openedScroll != null) {
            this.openedScroll.setBackgroundColor(this.transparentBackground ? 0 : Color.BLACK);
        }
        if (this.chatPage != null) {
            this.chatPage.setTransparentBackground(this.transparentBackground);
        }
    }

    @Override // android.view.ViewGroup, android.view.View
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        noteUserInteraction();
        // 3.374: touch/tap open/select in the
        // stack resets pressure (3.373 road).
        try {
            int act374 = motionEvent.getActionMasked();
            if (act374 == MotionEvent.ACTION_DOWN) {
                this.touchDown374 = true;
            } else if (act374
                    == MotionEvent.ACTION_UP
                    || act374
                            == MotionEvent
                                    .ACTION_CANCEL) {
                this.touchDown374 = false;
            }
            if (act374 == MotionEvent.ACTION_DOWN
                    || act374 == MotionEvent.ACTION_UP) {
                RingZoom.resetPressureTouch373(
                        this, "messages-stack");
            }
        } catch (Throwable ignored) {
        }
        if (handleSwipeDownClose(motionEvent)) {
            return true;
        }
        return super.dispatchTouchEvent(motionEvent);
    }

    private boolean handleSwipeDownClose(MotionEvent motionEvent) {
        if (this.swipeCloseFired) {
            return true;
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                this.swipeDownX = motionEvent.getX();
                this.swipeDownY = motionEvent.getY();
                float width = getWidth();
                this.swipeCloseArmed = ((width > SkyCycle.ICE_SOLID_C ? 1 : (width == SkyCycle.ICE_SOLID_C ? 0 : -1)) > 0 && (Math.abs(this.swipeDownX - (width / 2.0f)) > (width / 6.0f) ? 1 : (Math.abs(this.swipeDownX - (width / 2.0f)) == (width / 6.0f) ? 0 : -1)) <= 0) && (this.topBar == null || this.topBar.getVisibility() != 0 || (this.swipeDownY > ((float) this.topBar.getBottom()) ? 1 : (this.swipeDownY == ((float) this.topBar.getBottom()) ? 0 : -1)) > 0) && !(!this.folderOpen && !this.chatThreadOpen && this.stage != null && (this.swipeDownY > ((float) this.stage.getTop()) ? 1 : (this.swipeDownY == ((float) this.stage.getTop()) ? 0 : -1)) >= 0);
                return false;
            case 1:
            case 3:
                this.swipeCloseArmed = false;
                this.swipeCloseFired = false;
                return false;
            case 2:
                if (!this.swipeCloseArmed) {
                    return false;
                }
                float y = motionEvent.getY() - this.swipeDownY;
                float x = motionEvent.getX() - this.swipeDownX;
                if (y < (-Ui.dp(getContext(), 20.0f)) || Math.abs(x) > Ui.dp(getContext(), 90.0f)) {
                    this.swipeCloseArmed = false;
                    return false;
                }
                if (y <= Ui.dp(getContext(), 90.0f) || Math.abs(y) <= Math.abs(x) || this.closeListener == null) {
                    return false;
                }
                this.swipeCloseArmed = false;
                this.swipeCloseFired = true;
                MotionEvent motionEventObtain = MotionEvent.obtain(motionEvent);
                motionEventObtain.setAction(3);
                super.dispatchTouchEvent(motionEventObtain);
                motionEventObtain.recycle();
                this.closeListener.onRequestClose();
                return true;
            default:
                return false;
        }
    }

    private void startAutoAdvance() {
        if (this.autoAdvanceRunning) {
            return;
        }
        this.autoAdvanceRunning = true;
        this.lastUserInteractionMs = SystemClock.uptimeMillis();
        this.autoAdvanceHandler.removeCallbacks(this.autoAdvanceTick);
        this.autoAdvanceHandler.postDelayed(this.autoAdvanceTick, 5000L);
    }

    private void stopAutoAdvance() {
        this.autoAdvanceRunning = false;
        this.autoAdvanceHandler.removeCallbacks(this.autoAdvanceTick);
    }

    private void noteUserInteraction() {
        this.lastUserInteractionMs = SystemClock.uptimeMillis();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class Msg {
        String address;
        String appKey;
        String appName;
        String body;
        boolean byo;
        String category;
        String contact;
        boolean hasReply;
        long localId;
        boolean mine;
        String notifKey;
        String pkg;
        String sendError;
        String sendState;
        String gatewayStatus387;
        long time;

        private Msg() {
        }
    }

    public MessagesPage(Context context) {
        super(context);
        this.autoAdvanceHandler = new Handler(Looper.getMainLooper());
        this.autoAdvanceTick = new Runnable() { // from class: app.control.launcher.MessagesPage.1
            @Override // java.lang.Runnable
            public void run() {
                if (MessagesPage.this.autoAdvanceRunning) {
                    if (SystemClock.uptimeMillis() - MessagesPage.this.lastUserInteractionMs < MessagesPage.AUTO_ADVANCE_IDLE_MS) {
                        MessagesPage.this.autoAdvanceHandler.postDelayed(this, 1000L);
                        return;
                    }
                    if (MessagesPage.this.folderOpen || MessagesPage.this.chatThreadOpen || (MessagesPage.this.searchInput != null && MessagesPage.this.searchInput.hasFocus())) {
                        MessagesPage.this.autoAdvanceHandler.postDelayed(this, 1000L);
                        return;
                    }
                    if (MessagesPage.this.cleanupArchiveSeenOn() && MessagesPage.this.stackView != null && MessagesPage.this.isArchivableFront(MessagesPage.this.stackView.frontFolder())) {
                        MessagesPage.this.autoAdvanceHandler.postDelayed(this, 1000L);
                        return;
                    }
                    if (MessagesPage.this.stackView != null) {
                        MessagesPage.this.stackView.advance();
                    }
                    MessagesPage.this.autoAdvanceHandler.postDelayed(this, 5000L);
                }
            }
        };
        this.all = new ArrayList();
        this.contactNamesByPhone = new HashMap();
        this.contactNamesByEmail = new HashMap();
        this.contactNamesByRelayKey = new HashMap();
        this.touchWatchdog = new AnonymousClass3();
        this.loadExecutor = Executors.newSingleThreadExecutor(new ThreadFactory() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda40
            @Override // java.util.concurrent.ThreadFactory
            public final Thread newThread(Runnable runnable) {
                return MessagesPage.lambda$new$14(runnable);
            }
        });
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.searchHandler = new Handler(Looper.getMainLooper());
        this.searchRebuild = new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda41
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.rebuildStack();
            }
        };
        this.smsRefreshDebounce = new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda42
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$new$15();
            }
        };
        this.refreshCallbacks = new ArrayList();
        this.searchQuery = "";
        this.filterMode = 0;
        this.allFolders = new ArrayList();
        this.currentFolders = new ArrayList();
        this.archiveHandler = new Handler(Looper.getMainLooper());
        this.openedCards = new ArrayList();
        this.inViewSince = new HashMap();
        this.archiveCheck = new Runnable() { // from class: app.control.launcher.MessagesPage.5
            @Override // java.lang.Runnable
            public void run() {
                if (MessagesPage.this.archiveWatcherRunning) {
                    MessagesPage.this.checkVisibleMessages();
                    if (MessagesPage.this.archiveWatcherRunning) {
                        MessagesPage.this.archiveHandler.postDelayed(this, 500L);
                    }
                }
            }
        };
        this.openedRenderLimit = 60;
        this.stackArchiveHandler = new Handler(Looper.getMainLooper());
        this.stackArchiveCheck = new Runnable() { // from class: app.control.launcher.MessagesPage.8
            @Override // java.lang.Runnable
            public void run() {
                if (MessagesPage.this.stackArchiveWatcherRunning) {
                    MessagesPage.this.checkStackFrontArchive();
                    if (MessagesPage.this.stackArchiveWatcherRunning) {
                        MessagesPage.this.stackArchiveHandler.postDelayed(this, 250L);
                    }
                }
            }
        };
        this.replyDrafts = new HashMap();
        setOrientation(1);
        setPadding(0, 0, 0, 0);
        setBackgroundColor(Ui.BG);
        this.topBar = Ui.row(context);
        this.topBar.setBackgroundColor(Ui.BG);
        int iDp = Ui.dp(context, 10.0f);
        this.topBar.setPadding(iDp, iDp, iDp, Ui.dp(context, 6.0f));
        this.searchInput = Ui.input(context, "Search messages");
        this.searchInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.MessagesPage.2
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                MessagesPage.this.searchQuery = charSequence == null ? "" : charSequence.toString().trim().toLowerCase(Locale.US);
                if (MessagesPage.this.folderOpen) {
                    MessagesPage.this.closeFolder();
                }
                MessagesPage.this.searchHandler.removeCallbacks(MessagesPage.this.searchRebuild);
                MessagesPage.this.searchHandler.postDelayed(MessagesPage.this.searchRebuild, 150L);
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        this.topBar.addView(this.searchInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.filterButton = Ui.smallButton(context, "Filter: All");
        this.filterButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda43
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$new$0(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.setMargins(Ui.dp(context, 8.0f), 0, 0, 0);
        this.topBar.addView(this.filterButton, layoutParams);
        Button buttonSmallButton = Ui.smallButton(context, "✎ New");
        buttonSmallButton.setContentDescription("New message");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda44
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$new$1(view);
            }
        });
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams2.setMargins(Ui.dp(context, 8.0f), 0, 0, 0);
        this.topBar.addView(buttonSmallButton, layoutParams2);
        Button buttonSmallButton2 = Ui.smallButton(context, "Finder");
        buttonSmallButton2.setContentDescription("Open Messages Finder window");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda45
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$new$2(view);
            }
        });
        LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-2, -2);
        layoutParams3.setMargins(Ui.dp(context, 8.0f), 0, 0, 0);
        this.topBar.addView(buttonSmallButton2, layoutParams3);
        Button sort348 = Ui.smallButton(context, "\u21c5 Sort");
        sort348.setContentDescription("Sort messages");
        sort348.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (getContext() instanceof Activity) {
                    MessagesViews348.showSortPicker(
                            (Activity) getContext(),
                            new Runnable() {
                                @Override public void run() {
                                    rebuildStack();
                                }
                            });
                }
            }
        });
        LinearLayout.LayoutParams layoutParams348 =
                new LinearLayout.LayoutParams(-2, -2);
        layoutParams348.setMargins(Ui.dp(context, 8.0f), 0, 0, 0);
        this.topBar.addView(sort348, layoutParams348);
        CleanupEntry.addButton(context, this.topBar);
        addView(this.topBar, new LinearLayout.LayoutParams(-1, -2));
        this.setupBanner = Ui.smallButton(context, "");
        this.setupBanner.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$new$3(view);
            }
        });
        addView(this.setupBanner, new LinearLayout.LayoutParams(-1, -2));
        refreshSetupBanner();
        this.stage = new FrameLayout(context);
        this.stage.setBackgroundColor(Ui.BG);
        this.stackView = new FolderStackView(context);
        addView(this.stage, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view) {
        this.filterMode = (this.filterMode + 1) % FILTER_LABELS.length;
        this.filterButton.setText("Filter: " + FILTER_LABELS[this.filterMode]);
        if (this.folderOpen) {
            closeFolder();
        }
        rebuildStack();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(View view) {
        showNewMessagePicker();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2(View view) {
        try {
            getContext().startActivity(FinderMessagesActivity.intent(getContext()));
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3(View view) {
        if (!SmsRole.isDefault(getContext()) && (getContext() instanceof Activity)) {
            Toast.makeText(getContext(), SmsRole.request((Activity) getContext()), 1).show();
        } else if (!SmsRole.notificationAccess(getContext())) {
            try {
                getContext().startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
            } catch (Exception e) {
            }
        }
        refreshSetupBanner();
    }

    private void updateTabUi() {
        if (this.folderOpen || this.chatThreadOpen) {
            return;
        }
        if (this.topBar != null) {
            this.topBar.setVisibility(0);
        }
        if (this.stackView != null) {
            this.stackView.setVisibility(0);
        }
        if (this.chatPage != null) {
            this.chatPage.setVisibility(8);
        }
        if (this.chatFallback != null) {
            this.chatFallback.setVisibility(8);
        }
    }

    private void ensureChatPage() {
        if (this.chatPage != null || this.chatFallback != null) {
            return;
        }
        final Context context = getContext();
        if (context instanceof Activity) {
            this.chatPage = new ChatPage((Activity) context);
            this.chatPage.setTransparentBackground(this.transparentBackground);
            this.chatPage.setConvosChangedListener(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$ensureChatPage$4();
                }
            });
            this.chatPage.setThreadClosedListener(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$ensureChatPage$5();
                }
            });
            this.chatPage.setVisibility(8);
            this.stage.addView(this.chatPage, new FrameLayout.LayoutParams(-1, -1));
            if (this.openedScroll != null) {
                this.openedScroll.bringToFront();
                return;
            }
            return;
        }
        Button button = Ui.button(context, "Open chat", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ChatActivity.openFloating(context);
            }
        });
        this.chatFallback = button;
        this.chatFallback.setVisibility(8);
        this.stage.addView(this.chatFallback, new FrameLayout.LayoutParams(-1, -2));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensureChatPage$4() {
        if (this.pageShown && !this.folderOpen && !this.chatThreadOpen && !this.refreshing) {
            refresh();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ensureChatPage$5() {
        this.chatThreadOpen = false;
        if (this.chatPage != null) {
            this.chatPage.setVisibility(8);
        }
        updateTabUi();
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rebuildStack() {
        applyFolderFilter();
        if (this.stackView != null) {
            this.stackView.setFolders(this.currentFolders);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isUtility(Folder folder) {
        return folder.archivedFolder || folder.permissionFolder;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String folderBadge(Folder folder) {
        if (folder.chatFolder) {
            return "locked".equals(folder.chatKind) ? "LOCKED CHAT" : "CHAT";
        }
        if (folder.archivedFolder) {
            return "ARCHIVED";
        }
        if (folder.permissionFolder) {
            return "TEXT";
        }
        if (folder.latest != null) {
            if (isTextMessage(folder.latest)) {
                return "TEXT";
            }
            if (isEmailMessage(folder.latest)) {
                return "EMAIL";
            }
            String str = folder.latest.appName;
            if (str != null && !str.trim().isEmpty()) {
                return str.trim().toUpperCase(Locale.US);
            }
        }
        return folder.smsAddress != null ? "TEXT" : "MESSAGE";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String folderMeta(Folder folder) {
        if (folder.chatFolder) {
            if ("locked".equals(folder.chatKind)) {
                return "chat · key not on this phone";
            }
            if ("dm".equals(folder.chatKind)) {
                return "chat · direct message";
            }
            return "chat · channel";
        }
        if (folder.archivedFolder) {
            return (folder.threadDesc.size() + folder.archivedChatCount) + " archived messages";
        }
        if (folder.permissionFolder) {
            return "SMS access needed";
        }
        String strFolderDisplayName = folderDisplayName(folder);
        if (folder.smsAddress != null && !strFolderDisplayName.equals(folder.smsAddress)) {
            return folder.threadDesc.size() + " messages · " + folder.smsAddress;
        }
        return folder.threadDesc.size() + " messages";
    }

    private void rebuildContactNames() {
        rebuildContactNames(true);
    }

    private Map<String, String>[] buildContactNameMaps() {
        Map<String, String>[] mapArr = new Map[]{new HashMap<>(), new HashMap<>(), new HashMap<>()};
        try {
            for (SystemContacts.Contact contact : RingPreload.contacts(getContext())) {
                indexContactName(mapArr, contact.name, contact.phone, null, null);
            }
            for (JSONObject jSONObject : Profile.contactList(getContext())) {
                if (jSONObject != null) {
                    indexContactName(mapArr, jSONObject.optString(FinderChrome.SORT_NAME, ""), jSONObject.optString("phone", ""), jSONObject.optString("email", ""), jSONObject.optString("relayKey", ""));
                }
            }
        } catch (Exception e) {
        }
        return mapArr;
    }

    private void applyContactNameMaps(Map<String, String>[] mapArr) {
        if (mapArr == null || mapArr.length < 3) {
            return;
        }
        this.contactNamesByPhone = mapArr[0];
        this.contactNamesByEmail = mapArr[1];
        this.contactNamesByRelayKey = mapArr[2];
    }

    private void rebuildContactNames(boolean z) {
        this.loadExecutor.execute(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$rebuildContactNames$8();
            }
        });
        if (z) {
            RingPreload.refreshAsync(getContext(), new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda34
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$rebuildContactNames$9();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rebuildContactNames$8() {
        final Map<String, String>[] mapArrBuildContactNameMaps = buildContactNameMaps();
        this.mainHandler.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda32
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$rebuildContactNames$7(mapArrBuildContactNameMaps);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rebuildContactNames$7(Map[] mapArr) {
        applyContactNameMaps(mapArr);
        if (this.stackView != null) {
            this.stackView.invalidate();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rebuildContactNames$9() {
        rebuildContactNames(false);
        if (this.stackView != null) {
            this.stackView.invalidate();
        }
    }

    private void indexContactName(Map<String, String>[] mapArr, String str, String str2, String str3, String str4) {
        if (str == null) {
            return;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty() || "Unnamed".equals(strTrim) || "Unnamed user".equals(strTrim)) {
            return;
        }
        String strPhoneKey = Profile.phoneKey(str2);
        if (strPhoneKey.length() >= 7) {
            mapArr[0].putIfAbsent(strPhoneKey, strTrim);
        }
        if (str3 != null && str3.contains("@")) {
            mapArr[1].putIfAbsent(str3.trim().toLowerCase(Locale.US), strTrim);
        }
        if (str4 != null && !str4.isEmpty()) {
            mapArr[2].putIfAbsent(str4, strTrim);
        }
    }

    private static boolean looksLikePhone(String str) {
        if (str == null) {
            return false;
        }
        int i = 0;
        for (int i2 = 0; i2 < str.length(); i2++) {
            char cCharAt = str.charAt(i2);
            if (cCharAt >= '0' && cCharAt <= '9') {
                i++;
            } else if ("+()-. ".indexOf(cCharAt) < 0) {
                return false;
            }
        }
        return i >= 7;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String folderDisplayName(Folder folder) {
        String str;
        String str2;
        String str3;
        String str4 = folder.contact == null ? "" : folder.contact;
        if (folder.chatFolder && folder.chatPeerPub != null && !folder.chatPeerPub.isEmpty() && (str3 = this.contactNamesByRelayKey.get(folder.chatPeerPub)) != null) {
            return str3;
        }
        if (folder.smsAddress != null && !folder.smsAddress.isEmpty() && (str4.isEmpty() || looksLikePhone(str4))) {
            String strPhoneKey = Profile.phoneKey(folder.smsAddress);
            String str5 = strPhoneKey.length() >= 7 ? this.contactNamesByPhone.get(strPhoneKey) : null;
            if (str5 != null) {
                return str5;
            }
        }
        if (!looksLikePhone(str4) || (str2 = this.contactNamesByPhone.get(Profile.phoneKey(str4))) == null) {
            return (!str4.contains("@") || (str = this.contactNamesByEmail.get(str4.trim().toLowerCase(Locale.US))) == null) ? str4 : str;
        }
        return str2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean showFolderSubmenu(Folder folder) {
        SystemContacts.Contact contactForPhone;
        SystemContacts.Contact contactForRelayKey;
        Context context = getContext();
        if (folder == null || isUtility(folder) || !(context instanceof Activity)) {
            return false;
        }
        if (folder.chatFolder) {
            if (!"dm".equals(folder.chatKind) || (contactForRelayKey = ContactSubmenu.forRelayKey(context, folder.chatPeerPub, folder.contact)) == null) {
                return false;
            }
            showThreadOptions(folder, contactForRelayKey);
            return true;
        }
        if (folder.smsAddress != null && !folder.smsAddress.isEmpty()) {
            contactForPhone = ContactSubmenu.forPhone(context, folderDisplayName(folder), folder.smsAddress);
        } else {
            if (folder.contact == null || folder.contact.trim().isEmpty()) {
                return false;
            }
            contactForPhone = ContactSubmenu.forPhone(context, folder.contact, "");
        }
        showThreadOptions(folder, contactForPhone);
        return true;
    }

    private void showThreadOptions(final Folder folder, final SystemContacts.Contact contact) {
        String str;
        String str2;
        final String packageName;
        final Context context = getContext();
        if (folder.threadDesc != null) {
            Iterator<Msg> it = folder.threadDesc.iterator();
            while (true) {
                if (it.hasNext()) {
                    Msg next = it.next();
                    if (next.pkg != null && !next.pkg.isEmpty()) {
                        str = next.pkg;
                        str2 = next.appName;
                        break;
                    }
                } else {
                    str = null;
                    str2 = null;
                    break;
                }
            }
        } else {
            str = null;
            str2 = null;
        }
        if (str != null) {
            packageName = str;
        } else {
            str2 = "Control";
            packageName = context.getPackageName();
        }
        final String str3 = str2 == null ? packageName : str2;
        Ui.dialogBuilder(context).setTitle(folderDisplayName(folder)).setItems(new CharSequence[]{"Open thread", "View app activities (" + str3 + ")", "Contact options"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda17
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MessagesPage.this.lambda$showThreadOptions$11(folder, context, packageName, str3, contact, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showThreadOptions$11(final Folder folder, Context context, String str, String str2, SystemContacts.Contact contact, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            lambda$showThreadOptions$10(folder);
            return;
        }
        if (i == 1) {
            Intent intent = new Intent(context, (Class<?>) AppActivitiesActivity.class);
            intent.putExtra(AppActivitiesActivity.EXTRA_PACKAGE, str);
            intent.putExtra(AppActivitiesActivity.EXTRA_LABEL, str2);
            context.startActivity(intent);
            return;
        }
        ContactSubmenu.show((Activity) context, contact, new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda31
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$showThreadOptions$10(folder);
            }
        });
    }

    public boolean openSearchThread(final String str, final String str2, final String str3) {
        try {
            if (this.folderOpen) {
                closeFolder();
            }
            this.searchQuery = "";
            this.filterMode = 0;
            if (this.searchInput != null && this.searchInput.getText().length() > 0) {
                this.searchInput.setText("");
            }
            if (this.filterButton != null) {
                this.filterButton.setText("Filter: All");
            }
            lambda$refreshThen$16(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$openSearchThread$12(str2, str, str3);
                }
            });
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openSearchThread$12(String str, String str2, String str3) {
        String strPhoneKey = Profile.phoneKey(str);
        Folder folder = null;
        for (Folder folder2 : this.allFolders) {
            if (!isUtility(folder2)) {
                if (!strPhoneKey.isEmpty() && folder2.smsAddress != null && strPhoneKey.equals(Profile.phoneKey(folder2.smsAddress))) {
                    lambda$showThreadOptions$10(folder2);
                    return;
                }
                String strFolderDisplayName = folderDisplayName(folder2);
                if (str2 != null && !str2.trim().isEmpty() && (str2.equalsIgnoreCase(strFolderDisplayName) || str2.equalsIgnoreCase(folder2.contact))) {
                    if (str3 == null || str3.isEmpty()) {
                        lambda$showThreadOptions$10(folder2);
                        return;
                    }
                    Iterator<AppIcon> it = folder2.apps.iterator();
                    while (it.hasNext()) {
                        if (str3.equalsIgnoreCase(it.next().name)) {
                            lambda$showThreadOptions$10(folder2);
                            return;
                        }
                    }
                    if (folder == null) {
                        folder = folder2;
                    }
                }
            }
        }
        if (folder != null) {
            lambda$showThreadOptions$10(folder);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String folderTimeText(Folder folder) {
        if (folder.chatFolder) {
            if (folder.sortTime <= 0) {
                return "New";
            }
        } else if (isUtility(folder) || folder.latest == null || folder.latest.time <= 0) {
            return "";
        }
        long j = folder.chatFolder ? folder.sortTime : folder.latest.time;
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        Calendar calendar2 = Calendar.getInstance();
        if (calendar.get(1) == calendar2.get(1) && calendar.get(6) == calendar2.get(6)) {
            return new SimpleDateFormat("h:mm a", Locale.US).format(new Date(j));
        }
        Calendar calendar3 = (Calendar) calendar2.clone();
        calendar3.add(6, -1);
        if (calendar.get(1) == calendar3.get(1) && calendar.get(6) == calendar3.get(6)) {
            return "Yesterday";
        }
        if (calendar2.getTimeInMillis() - j < 604800000) {
            return new SimpleDateFormat("EEE", Locale.US).format(new Date(j));
        }
        return new SimpleDateFormat("MMM d", Locale.US).format(new Date(j));
    }

    /* JADX INFO: Access modifiers changed from: private */
    class FolderStackView extends View {
        static final String MARKER_361 = "messages-stack-snapshot-3.361";
        private final Handler animHandler;
        private boolean animRunning;
        private final Runnable animTick;
        private long downTime;
        private float downX;
        private float downY;
        private boolean dragging;
        private final Paint fill;
        private List<Folder> folders;
        private int lastFrontSeen;
        private final Runnable longPress;
        private boolean longPressFired;
        private final LinkedHashSet<Folder> scrolledThrough;
        private boolean sliderDrag;
        private final RingMath.Spin spin;
        private Folder starTapFolder;
        private final Paint stroke;
        private final TextPaint text;

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$new$0() {
            this.longPressFired = true;
            int iHitFolder = hitFolder(this.downX, this.downY);
            if (iHitFolder >= 0 && iHitFolder != frontIndex()) {
                this.spin.snapTo(iHitFolder, SystemClock.uptimeMillis());
                startAnim();
                return;
            }
            Folder folderFrontFolder = frontFolder();
            if (folderFrontFolder != null && !MessagesPage.this.showFolderSubmenu(folderFrontFolder)) {
                MessagesPage.this.lambda$showThreadOptions$10(folderFrontFolder);
            }
        }

        FolderStackView(Context context) {
            super(context);
            this.spin = new RingMath.Spin();
            this.folders = new ArrayList();
            this.fill = new Paint(1);
            this.stroke = new Paint(1);
            this.text = new TextPaint(1);
            this.animHandler = new Handler(Looper.getMainLooper());
            this.scrolledThrough = new LinkedHashSet<>();
            this.lastFrontSeen = -1;
            this.longPress = new Runnable() { // from class: app.control.launcher.MessagesPage$FolderStackView$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    FolderStackView.this.lambda$new$0();
                }
            };
            this.animTick = new Runnable() { // from class: app.control.launcher.MessagesPage.FolderStackView.1
                @Override // java.lang.Runnable
                public void run() {
                    boolean zStep = FolderStackView.this.spin.step(SystemClock.uptimeMillis());
                    FolderStackView.this.invalidate();
                    if (zStep) {
                        FolderStackView.this.animHandler.postDelayed(this, 16L);
                    } else {
                        FolderStackView.this.animRunning = false;
                    }
                }
            };
            setBackgroundColor(Ui.BG);
            this.stroke.setStyle(Paint.Style.STROKE);
        }

        @Override // android.view.View
        protected void onSizeChanged(int i, int i2, int i3, int i4) {
            super.onSizeChanged(i, i2, i3, i4);
            if (Build.VERSION.SDK_INT >= 29 && i > 0 && i2 > 0) {
                int iDp = Ui.dp(getContext(), 28.0f);
                setSystemGestureExclusionRects(Collections.singletonList(new Rect(iDp, i2 - Ui.dp(getContext(), 64.0f), i - iDp, i2)));
            }
        }

        void setFolders(List<Folder> list) {
            Folder folderFrontFolder = frontFolder();
            int iFrontIndex = frontIndex();
            this.folders = Collections.unmodifiableList(list == null ? new ArrayList<Folder>() : new ArrayList<Folder>(list));
            int iClampIndex = clampIndex(iFrontIndex);
            if (folderFrontFolder != null) {
                for (int i = 0; i < this.folders.size(); i++) {
                    Folder folder = this.folders.get(i);
                    if (folder == folderFrontFolder || (folder.contact != null && folder.contact.equals(folderFrontFolder.contact) && folder.archivedFolder == folderFrontFolder.archivedFolder)) {
                        iClampIndex = i;
                        break;
                    }
                }
            }
            this.spin.setOffset(clampIndex(iClampIndex));
            this.lastFrontSeen = this.folders.isEmpty() ? -1 : clampIndex(this.lastFrontSeen);
            this.scrolledThrough.retainAll(this.folders);
            if (this.starTapFolder != null && !this.folders.contains(this.starTapFolder)) {
                this.starTapFolder = null;
            }
            invalidate();
        }

        private int clampIndex(int i) {
            if (this.folders.isEmpty()) {
                return 0;
            }
            return Math.max(0, Math.min(this.folders.size() - 1, i));
        }

        int frontIndex() {
            return clampIndex((int) Math.round(this.spin.offset()));
        }

        Folder frontFolder() {
            if (this.folders.isEmpty()) {
                return null;
            }
            return this.folders.get(frontIndex());
        }

        void advance() {
            if (this.folders.size() < 2) {
                return;
            }
            this.spin.snapTo((frontIndex() + 1) % this.folders.size(), SystemClock.uptimeMillis());
            startAnim();
        }

        private void startAnim() {
            if (this.animRunning) {
                return;
            }
            this.animRunning = true;
            this.animHandler.postDelayed(this.animTick, 16L);
        }

        private double offsetForY(float f) {
            if (this.folders.size() < 2 || getHeight() <= 0) {
                return 0.0d;
            }
            double height = ((double) f) / ((double) getHeight());
            double d = height >= 0.0d ? height : 0.0d;
            if (d > 1.0d) {
                d = 1.0d;
            }
            return d * ((double) (this.folders.size() - 1));
        }

        private double offsetForSliderX(float f) {
            if (this.folders.size() < 2) {
                return 0.0d;
            }
            float fDp = Ui.dp(getContext(), 28.0f);
            float width = getWidth() - Ui.dp(getContext(), 28.0f);
            double d = width <= fDp ? 0.0d : ((double) (f - fDp)) / ((double) (width - fDp));
            double d2 = d >= 0.0d ? d : 0.0d;
            if (d2 > 1.0d) {
                d2 = 1.0d;
            }
            return d2 * ((double) (this.folders.size() - 1));
        }

        boolean tiltBy374(double deltaCards,
                boolean snap) {
            if (this.folders.isEmpty()) {
                return false;
            }
            if (snap) {
                this.spin.snapTo(frontIndex(),
                        SystemClock.uptimeMillis());
                startAnim();
                invalidate();
                return true;
            }
            double next = Math.max(0.0d,
                    Math.min(
                            this.folders.size() - 1.0d,
                            this.spin.offset()
                                    + deltaCards));
            this.spin.setOffset(next);
            noteScrolledThrough();
            invalidate();
            return true;
        }

        @Override // android.view.View
        public boolean onTouchEvent(MotionEvent motionEvent) {
            float x = motionEvent.getX();
            float y = motionEvent.getY();
            long jUptimeMillis = SystemClock.uptimeMillis();
            switch (motionEvent.getActionMasked()) {
                case 0:
                    this.downX = x;
                    this.downY = y;
                    this.downTime = jUptimeMillis;
                    this.dragging = false;
                    this.longPressFired = false;
                    this.scrolledThrough.clear();
                    this.lastFrontSeen = frontIndex();
                    if (frontFolder() != null) {
                        this.scrolledThrough.add(frontFolder());
                    }
                    this.starTapFolder = starFolderAt(x, y);
                    if (this.starTapFolder == null) {
                        if (!MessagesPage.this.transparentBackground && this.folders.size() > 1 && y >= getHeight() - Ui.dp(getContext(), 64.0f)) {
                            this.sliderDrag = true;
                            this.spin.beginDrag(jUptimeMillis);
                            this.spin.dragTo(offsetForSliderX(x), jUptimeMillis);
                            invalidate();
                        } else {
                            this.spin.beginDrag(jUptimeMillis);
                            this.animHandler.removeCallbacks(this.longPress);
                            this.animHandler.postDelayed(this.longPress, 650L);
                        }
                        break;
                    }
                    break;
                case 1:
                    this.animHandler.removeCallbacks(this.longPress);
                    if (this.sliderDrag) {
                        this.sliderDrag = false;
                        int iClampIndex = clampIndex((int) Math.round(RingMath.snapTarget(this.spin.offset(), this.spin.velocity())));
                        this.spin.snapTo(iClampIndex, jUptimeMillis);
                        startAnim();
                        if (!this.folders.isEmpty()) {
                            Folder folder = this.folders.get(iClampIndex);
                            archiveScrolledThrough(folder);
                            MessagesPage.this.lambda$showThreadOptions$10(folder);
                        }
                        break;
                    } else if (this.starTapFolder != null) {
                        Folder folder2 = this.starTapFolder;
                        this.starTapFolder = null;
                        int iIndexOf = this.folders.indexOf(folder2);
                        if (starFolderAt(x, y) == folder2 || (iIndexOf >= 0 && starRect(iIndexOf).contains(x, y))) {
                            MessagesPage.this.setConversationStarred(folder2, !folder2.starred);
                            MessagesPage.this.rebuildStack();
                            invalidate();
                        }
                        break;
                    } else if (!this.longPressFired) {
                        if (!this.dragging && Math.abs(x - this.downX) + Math.abs(y - this.downY) < ((float) Ui.dp(getContext(), 24.0f)) && jUptimeMillis - this.downTime < 650) {
                            this.spin.setOffset(frontIndex());
                            int iHitFolder = hitFolder(x, y);
                            if (iHitFolder >= 0 && iHitFolder != frontIndex()) {
                                int iFrontIndex = frontIndex();
                                ArrayList arrayList = new ArrayList();
                                int i = iHitFolder >= iFrontIndex ? 1 : -1;
                                while (iFrontIndex != iHitFolder) {
                                    arrayList.add(this.folders.get(iFrontIndex));
                                    iFrontIndex += i;
                                }
                                Folder folderTarget = this.folders.get(clampIndex(iHitFolder));
                                this.spin.setOffset(iHitFolder);
                                MessagesPage.this.archivePassedFolders(arrayList);
                                MessagesPage.this.lambda$showThreadOptions$10(folderTarget);
                                invalidate();
                            } else {
                                Folder folderFrontFolder = frontFolder();
                                if (folderFrontFolder != null) {
                                    MessagesPage.this.lambda$showThreadOptions$10(folderFrontFolder);
                                }
                            }
                            invalidate();
                        } else if (this.dragging) {
                            this.dragging = false;
                            int iClampIndex2 = clampIndex((int) Math.round(RingMath.snapTarget(this.spin.offset(), this.spin.velocity())));
                            this.spin.snapTo(iClampIndex2, jUptimeMillis);
                            startAnim();
                            if (!this.folders.isEmpty()) {
                                Folder folder3 = this.folders.get(iClampIndex2);
                                archiveScrolledThrough(folder3);
                                MessagesPage.this.lambda$showThreadOptions$10(folder3);
                            }
                        } else {
                            this.spin.setOffset(frontIndex());
                            invalidate();
                        }
                        break;
                    }
                    break;
                case 2:
                    if (this.sliderDrag) {
                        this.spin.dragTo(offsetForSliderX(x), jUptimeMillis);
                        noteScrolledThrough();
                        invalidate();
                        break;
                    } else if (this.starTapFolder == null) {
                        if (Math.abs(x - this.downX) + Math.abs(y - this.downY) > Ui.dp(getContext(), 14.0f)) {
                            this.animHandler.removeCallbacks(this.longPress);
                        }
                        if (!this.dragging && Math.abs(y - this.downY) > Ui.dp(getContext(), 24.0f) && Math.abs(y - this.downY) > Math.abs(x - this.downX)) {
                            this.dragging = true;
                        }
                        if (this.dragging) {
                            this.spin.dragTo(offsetForY(y), jUptimeMillis);
                            noteScrolledThrough();
                            invalidate();
                        }
                        break;
                    }
                    break;
                case 3:
                    this.animHandler.removeCallbacks(this.longPress);
                    this.scrolledThrough.clear();
                    this.sliderDrag = false;
                    this.starTapFolder = null;
                    this.dragging = false;
                    this.spin.setOffset(frontIndex());
                    invalidate();
                    break;
            }
            return true;
        }

        private void noteScrolledThrough() {
            if (this.folders.isEmpty()) { this.lastFrontSeen = -1; return; }
            this.lastFrontSeen = this.lastFrontSeen < 0 ? -1 : clampIndex(this.lastFrontSeen);
            int iFrontIndex = frontIndex();
            if (this.lastFrontSeen < 0) {
                this.lastFrontSeen = iFrontIndex;
            }
            int i = iFrontIndex >= this.lastFrontSeen ? 1 : -1;
            int i2 = this.lastFrontSeen;
            while (true) {
                if (i2 >= 0 && i2 < this.folders.size()) {
                    this.scrolledThrough.add(this.folders.get(i2));
                }
                if (i2 != iFrontIndex) {
                    i2 += i;
                } else {
                    this.lastFrontSeen = iFrontIndex;
                    return;
                }
            }
        }

        private void archiveScrolledThrough(Folder folder) {
            ArrayList arrayList = new ArrayList(this.scrolledThrough);
            this.scrolledThrough.clear();
            arrayList.remove(folder);
            MessagesPage.this.archivePassedFolders(arrayList);
        }

        private RectF starRect(int i) {
            RectF rectFFolderRect = folderRect(i);
            float fDp = Ui.dp(getContext(), 48.0f);
            return new RectF(rectFFolderRect.right - fDp, rectFFolderRect.top, rectFFolderRect.right, rectFFolderRect.top + fDp);
        }

        private Folder starFolderAt(float f, float f2) {
            ArrayList arrayList = new ArrayList();
            for (int i = 0; i < this.folders.size(); i++) {
                arrayList.add(Integer.valueOf(i));
            }
            arrayList.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$FolderStackView$$ExternalSyntheticLambda2
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return FolderStackView.this.lambda$starFolderAt$1((Integer) obj, (Integer) obj2);
                }
            });
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                int iIntValue = ((Integer) it.next()).intValue();
                if (folderRect(iIntValue).contains(f, f2)) {
                    if (iIntValue < 0 || iIntValue >= this.folders.size()) continue;
                    Folder folder = this.folders.get(iIntValue);
                    if (!MessagesPage.this.isUtility(folder) && starRect(iIntValue).contains(f, f2)) {
                        return folder;
                    }
                    return null;
                }
            }
            return null;
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ int lambda$starFolderAt$1(Integer num, Integer num2) {
            return Double.compare(Math.abs(((double) num.intValue()) - this.spin.offset()), Math.abs(((double) num2.intValue()) - this.spin.offset()));
        }

        private int hitFolder(float f, float f2) {
            int iFrontIndex = frontIndex();
            for (int i = 0; i < this.folders.size(); i++) {
                for (int i2 = 0; i2 < this.folders.size(); i2++) {
                    if (Math.abs(i2 - iFrontIndex) == i && folderRect(i2).contains(f, f2)) {
                        return i2;
                    }
                }
            }
            return -1;
        }

        private RectF folderRect(int i) {
            float width = getWidth();
            float height = getHeight();
            double dOffset = ((double) i) - this.spin.offset();
            float fMin = (float) (1.0d - (Math.min(Math.abs(dOffset), 4.0d) * 0.03d));
            float fMax = Math.max(1.0f, height - Ui.dp(getContext(), 64.0f));
            float f = 0.92f * width * fMin;
            float f2 = 0.36f * fMax * fMin;
            float f3 = width * 0.5f;
            float f4 = (fMax / 2.0f) + (((float) dOffset) * 0.115f * fMax);
            float f5 = f / 2.0f;
            float f6 = f2 / 2.0f;
            return new RectF(f3 - f5, f4 - f6, f3 + f5, f4 + f6);
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            String str;
            super.onDraw(canvas);
            if (!MessagesPage.this.transparentBackground) {
                canvas.drawColor(Ui.BG);
            }
            if (this.folders.isEmpty()) {
                this.text.setColor(Ui.DIM);
                this.text.setTextSize(Ui.dp(getContext(), 15.0f));
                this.text.setTextAlign(Paint.Align.CENTER);
                this.text.setTypeface(Ui.typeface(getContext(), 0));
                if (MessagesPage.this.searchQuery.isEmpty()) {
                    str = "No conversations yet — exchange contact cards or start a chat";
                } else {
                    str = "No messages match";
                }
                if (false) {
                    // 3.374: no pill background
                    // behind empty-state text.
                    float fMin = Math.min(getWidth() - Ui.dp(getContext(), 32.0f), this.text.measureText(str) + Ui.dp(getContext(), 36.0f));
                    float fDp = Ui.dp(getContext(), 46.0f);
                    this.fill.setColor(MessagesPage.this.translucentGround(WalkieLayout.CHANNEL_RING_MIN_DP));
                    this.fill.setAlpha(WalkieLayout.CHANNEL_RING_MIN_DP);
                    float f = fMin / 2.0f;
                    float f2 = fDp / 2.0f;
                    canvas.drawRoundRect(new RectF((getWidth() / 2.0f) - f, (getHeight() / 2.0f) - f2, (getWidth() / 2.0f) + f, (getHeight() / 2.0f) + f2), f2, f2, this.fill);
                    this.fill.setAlpha(255);
                }
                canvas.drawText(str, getWidth() / 2.0f, getHeight() / 2.0f, this.text);
                return;
            }
            ArrayList arrayList = new ArrayList();
            for (int i = 0; i < this.folders.size(); i++) {
                if (Math.abs(((double) i) - this.spin.offset()) <= 4.5d) {
                    arrayList.add(Integer.valueOf(i));
                }
            }
            arrayList.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$FolderStackView$$ExternalSyntheticLambda0
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return FolderStackView.this.lambda$onDraw$2((Integer) obj, (Integer) obj2);
                }
            });
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                drawFolder(canvas, ((Integer) it.next()).intValue());
            }
            // 3.374 (Tim): just stack + top
            // buttons in ring activity -- no
            // slider, no window decorations.
            if (!MessagesPage.this
                    .transparentBackground) {
                drawBottomSlider(canvas);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ int lambda$onDraw$2(Integer num, Integer num2) {
            return Double.compare(Math.abs(((double) num2.intValue()) - this.spin.offset()), Math.abs(((double) num.intValue()) - this.spin.offset()));
        }

        private void drawBottomSlider(Canvas canvas) {
            float width = getWidth();
            float height = getHeight();
            float fDp = Ui.dp(getContext(), 28.0f);
            float fDp2 = width - Ui.dp(getContext(), 28.0f);
            float fDp3 = height - Ui.dp(getContext(), 30.0f);
            if (!MessagesPage.this.transparentBackground) {
                this.fill.setColor(MessagesPage.this.translucentGround(150));
                this.fill.setAlpha(150);
                canvas.drawRoundRect(new RectF(Ui.dp(getContext(), 12.0f), height - Ui.dp(getContext(), 58.0f), width - Ui.dp(getContext(), 12.0f), height - Ui.dp(getContext(), 8.0f)), Ui.dp(getContext(), 16.0f), Ui.dp(getContext(), 16.0f), this.fill);
                this.fill.setAlpha(255);
            }
            this.stroke.setColor(Ui.LINE);
            this.stroke.setAlpha(200);
            this.stroke.setStrokeWidth(Ui.dp(getContext(), 4.0f));
            this.stroke.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(fDp, fDp3, fDp2, fDp3, this.stroke);
            float fMax = fDp + (((float) Math.max(0.0d, Math.min(1.0d, this.folders.size() < 2 ? 0.0d : this.spin.offset() / ((double) (this.folders.size() - 1))))) * (fDp2 - fDp));
            this.stroke.setColor(Ui.ACCENT);
            canvas.drawLine(fDp, fDp3, fMax, fDp3, this.stroke);
            this.fill.setColor(Ui.ACCENT);
            this.fill.setAlpha(255);
            canvas.drawCircle(fMax, fDp3, Ui.dp(getContext(), 10.0f), this.fill);
            this.text.setColor(Ui.DIM);
            this.text.setAlpha(255);
            this.text.setTextSize(Ui.dp(getContext(), 11.0f));
            this.text.setTextAlign(Paint.Align.CENTER);
            this.text.setTypeface(Typeface.MONOSPACE);
            canvas.drawText((frontIndex() + 1) + " / " + this.folders.size(), width / 2.0f, height - Ui.dp(getContext(), 44.0f), this.text);
            this.stroke.setAlpha(255);
        }

        private void drawFolder(Canvas canvas, int i) {
            Folder folder;
            String str;
            if (i < 0 || i >= this.folders.size()) return;
            Folder folder2 = this.folders.get(i);
            double dOffset = ((double) i) - this.spin.offset();
            double dMin = Math.min(Math.abs(dOffset), 4.0d);
            boolean z = i == frontIndex() && Math.abs(dOffset) < 0.5d;
            RectF rectFFolderRect = folderRect(i);
            int i2 = (int) ((1.0d - (dMin * 0.11d)) * 255.0d);
            canvas.save();
            canvas.rotate((float) ((-1.1d) * dOffset), rectFFolderRect.centerX(), rectFFolderRect.centerY());
            float fDp = Ui.dp(getContext(), 16.0f);
            String strFolderDisplayName = MessagesPage.this.folderDisplayName(folder2);
            this.fill.setColor(MessagesPage.this.isUtility(folder2) ? Ui.PANEL : Ui.SURFACE2);
            this.fill.setAlpha(i2);
            float fWidth = rectFFolderRect.width() * 0.38f;
            float fDp2 = Ui.dp(getContext(), 18.0f);
            float f = 0.55f * fDp2;
            float f2 = 0.6f * fDp;
            canvas.drawRoundRect(new RectF(rectFFolderRect.left, rectFFolderRect.top - f, rectFFolderRect.left + fWidth, rectFFolderRect.top + (fDp2 * 0.45f)), f2, f2, this.fill);
            this.text.setTextAlign(Paint.Align.LEFT);
            this.text.setColor(Ui.TEXT);
            this.text.setAlpha(i2);
            this.text.setTextSize(Ui.dp(getContext(), 11.0f));
            this.text.setTypeface(Ui.typeface(getContext(), 1));
            canvas.drawText(ellipsize(strFolderDisplayName, fWidth - Ui.dp(getContext(), 20.0f)), rectFFolderRect.left + Ui.dp(getContext(), 10.0f), (rectFFolderRect.top - f) + Ui.dp(getContext(), 13.0f), this.text);
            this.fill.setColor(MessagesPage.this.isUtility(folder2) ? Ui.PANEL : Ui.SURFACE);
            this.fill.setAlpha(i2);
            canvas.drawRoundRect(rectFFolderRect, fDp, fDp, this.fill);
            this.stroke.setColor(z ? Ui.ACCENT : Ui.LINE);
            this.stroke.setAlpha(i2);
            this.stroke.setStrokeWidth(Ui.dp(getContext(), z ? 2.0f : 1.0f));
            canvas.drawRoundRect(rectFFolderRect, fDp, fDp, this.stroke);
            float fDp3 = Ui.dp(getContext(), 18.0f);
            float f3 = rectFFolderRect.left + fDp3;
            float fWidth2 = rectFFolderRect.width() - (fDp3 * 2.0f);
            float fDp4 = rectFFolderRect.top + fDp3 + Ui.dp(getContext(), 14.0f);
            if (!MessagesPage.this.isUtility(folder2)) {
                this.text.setTextAlign(Paint.Align.CENTER);
                this.text.setColor(folder2.starred ? Ui.ACCENT : Ui.DIM);
                this.text.setAlpha(i2);
                this.text.setTextSize(Ui.dp(getContext(), 26.0f));
                this.text.setTypeface(Ui.typeface(getContext(), 0));
                canvas.drawText(folder2.starred ? "★" : "☆", rectFFolderRect.right - Ui.dp(getContext(), 24.0f), rectFFolderRect.top + Ui.dp(getContext(), 34.0f), this.text);
            }
            float fDp5 = Ui.dp(getContext(), 26.0f);
            float fDp6 = ((rectFFolderRect.right - fDp3) - fDp5) - (MessagesPage.this.isUtility(folder2) ? 0 : Ui.dp(getContext(), 40.0f));
            Iterator<AppIcon> it = folder2.apps.iterator();
            while (true) {
                if (!it.hasNext()) {
                    f3 = f3;
                    z = z;
                    break;
                }
                Drawable drawableIconFor = InstalledApps.iconFor(getContext(), it.next().pkg);
                if (drawableIconFor != null && fDp6 > f3) {
                    drawableIconFor.setBounds((int) fDp6, (int) (rectFFolderRect.top + fDp3), (int) (fDp6 + fDp5), (int) (rectFFolderRect.top + fDp3 + fDp5));
                    drawableIconFor.setAlpha(i2);
                    drawableIconFor.draw(canvas);
                    drawableIconFor.setAlpha(255);
                }
                fDp6 -= Ui.dp(getContext(), 6.0f) + fDp5;
                if (fDp6 < rectFFolderRect.left + fDp3) {
                    break;
                }
                it = it;
                z = z;
                f3 = f3;
            }
            this.text.setTextAlign(Paint.Align.LEFT);
            this.text.setColor(Ui.TEXT);
            this.text.setAlpha(i2);
            this.text.setTextSize(Ui.dp(getContext(), 21.0f));
            this.text.setTypeface(Ui.typeface(getContext(), 1));
            float f4 = f3;
            canvas.drawText(ellipsize(strFolderDisplayName, (fWidth2 - (fDp5 * 2.0f)) - (MessagesPage.this.isUtility(folder2) ? 0 : Ui.dp(getContext(), 40.0f))), f4, fDp4, this.text);
            float fDp7 = fDp4 + Ui.dp(getContext(), 24.0f);
            this.text.setColor(Ui.ACCENT);
            this.text.setTextSize(Ui.dp(getContext(), 12.0f));
            this.text.setTypeface(Ui.typeface(getContext(), 1));
            String strFolderBadge = MessagesPage.this.folderBadge(folder2);
            String strFolderTimeText = MessagesPage.this.folderTimeText(folder2);
            if (!strFolderTimeText.isEmpty()) {
                strFolderBadge = strFolderBadge + "  ·  " + strFolderTimeText;
            }
            canvas.drawText(ellipsize(strFolderBadge, fWidth2), f4, fDp7, this.text);
            float fDp8 = fDp7 + Ui.dp(getContext(), 26.0f);
            this.text.setColor(Ui.TEXT);
            this.text.setTextSize(Ui.dp(getContext(), 15.0f));
            this.text.setTypeface(Ui.typeface(getContext(), 0));
            String strTrim = folder2.snippet == null ? "" : folder2.snippet;
            int iMax = Math.max(2, Math.min(6, (int) ((rectFFolderRect.height() - Ui.dp(getContext(), 160.0f)) / Ui.dp(getContext(), 21.0f))));
            float fDp9 = fDp8;
            int i3 = 0;
            while (true) {
                if (i3 >= iMax || strTrim.isEmpty()) {
                    folder = folder2;
                    break;
                }
                folder = folder2;
                int iBreakText = this.text.breakText(strTrim, true, fWidth2, null);
                if (iBreakText <= 0) {
                    break;
                }
                String strSubstring = strTrim.substring(0, iBreakText);
                strTrim = strTrim.substring(iBreakText).trim();
                if (i3 == iMax - 1 && !strTrim.isEmpty()) {
                    strSubstring = ellipsize(strSubstring + "…", fWidth2);
                }
                canvas.drawText(strSubstring, f4, fDp9, this.text);
                fDp9 += Ui.dp(getContext(), 21.0f);
                i3++;
                folder2 = folder;
            }
            if (dOffset > 0.5d) {
                this.text.setColor(Ui.TEXT);
                this.text.setAlpha(i2);
                this.text.setTextSize(Ui.dp(getContext(), 16.0f));
                this.text.setTypeface(Ui.typeface(getContext(), 1));
                canvas.drawText(ellipsize(strFolderDisplayName, fWidth2), f4, (rectFFolderRect.bottom - fDp3) - Ui.dp(getContext(), 18.0f), this.text);
                this.text.setColor(Ui.ACCENT);
                this.text.setTextSize(Ui.dp(getContext(), 11.0f));
                canvas.drawText(ellipsize(strFolderBadge, fWidth2), f4, rectFFolderRect.bottom - fDp3, this.text);
                this.text.setAlpha(255);
                this.fill.setAlpha(255);
                this.stroke.setAlpha(255);
                canvas.restore();
                return;
            }
            this.text.setColor(Ui.DIM);
            this.text.setTextSize(Ui.dp(getContext(), 12.0f));
            this.text.setTypeface(Typeface.MONOSPACE);
            Folder folder3 = folder;
            canvas.drawText(ellipsize(MessagesPage.this.folderMeta(folder3), fWidth2), f4, (rectFFolderRect.bottom - fDp3) - Ui.dp(getContext(), 20.0f), this.text);
            if (z) {
                this.text.setColor(Ui.DIM);
                this.text.setTypeface(Ui.typeface(getContext(), 0));
                if (MessagesPage.this.isUtility(folder3)) {
                    str = "Tap or release to open";
                } else {
                    str = "Tap or release to open · hold for contact menu";
                }
                canvas.drawText(str, f4, rectFFolderRect.bottom - fDp3, this.text);
            }
            this.text.setAlpha(255);
            this.fill.setAlpha(255);
            this.stroke.setAlpha(255);
            canvas.restore();
        }

        private String ellipsize(String str, float f) {
            return str == null ? "" : TextUtils.ellipsize(str, this.text, f, TextUtils.TruncateAt.END).toString();
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.MessagesPage$3, reason: invalid class name */
    class AnonymousClass3 implements Runnable {
        AnonymousClass3() {
        }

        @Override // java.lang.Runnable
        public void run() {
            if (MessagesPage.this.pageShown) {
                long jUptimeMillis = SystemClock.uptimeMillis();
                long j = jUptimeMillis - MessagesPage.this.watchdogExpectedMs;
                if (MessagesPage.this.watchdogExpectedMs > 0 && j > 300) {
                    final String str = "main thread stalled ~" + j + "ms while Messages shown (refreshing=" + MessagesPage.this.refreshing + " folderOpen=" + MessagesPage.this.folderOpen + ")";
                    MessagesPage.this.loadExecutor.execute(new Runnable() { // from class: app.control.launcher.MessagesPage$3$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            AnonymousClass3.this.lambda$run$0(str);
                        }
                    });
                }
                MessagesPage.this.watchdogExpectedMs = jUptimeMillis + 500;
                MessagesPage.this.mainHandler.postDelayed(this, 500L);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$run$0(String str) {
            OwnLog.log(MessagesPage.this.getContext(), "Messages perf", str);
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageShown() {
        this.pageShown = true;
        this.watchdogExpectedMs = SystemClock.uptimeMillis() + 500;
        this.mainHandler.removeCallbacks(this.touchWatchdog);
        this.mainHandler.postDelayed(this.touchWatchdog, 500L);
        ensureChatPage();
        if (this.chatPage != null && !this.chatShown) {
            this.chatShown = true;
            this.chatPage.onPageShown();
        }
        refresh();
        updateTabUi();
        startAutoAdvance();
        startStackArchiveWatcher();
        SmsGateway386.pollQuiet(getContext());
        MmscIms.syncQuiet(getContext(), new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$onPageShown$13();
            }
        });
        registerSmsObserver();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onPageShown$13() {
        if (this.pageShown && !this.folderOpen && !this.chatThreadOpen && !this.refreshing) {
            refresh();
        }
    }

    private void registerSmsObserver() {
        if (this.smsObserver != null) {
            return;
        }
        this.smsObserver = new ContentObserver(new Handler(Looper.getMainLooper())) { // from class: app.control.launcher.MessagesPage.4
            @Override // android.database.ContentObserver
            public void onChange(boolean z) {
                MessagesPage.this.mainHandler.removeCallbacks(MessagesPage.this.smsRefreshDebounce);
                MessagesPage.this.mainHandler.postDelayed(MessagesPage.this.smsRefreshDebounce, 800L);
            }
        };
        try {
            getContext().getContentResolver().registerContentObserver(Telephony.Sms.CONTENT_URI, true, this.smsObserver);
            getContext().getContentResolver().registerContentObserver(Telephony.Mms.CONTENT_URI, true, this.smsObserver);
        } catch (Exception e) {
        }
    }

    private void unregisterSmsObserver() {
        if (this.smsObserver == null) {
            return;
        }
        try {
            getContext().getContentResolver().unregisterContentObserver(this.smsObserver);
        } catch (Exception e) {
        }
        this.smsObserver = null;
    }

    public boolean onBackPressed() {
        if (!this.folderOpen) {
            return this.chatThreadOpen && this.chatPage != null && this.chatPage.onBackPressed();
        }
        closeFolder();
        return true;
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageHidden() {
        this.pageShown = false;
        this.mainHandler.removeCallbacks(this.touchWatchdog);
        unregisterSmsObserver();
        stopAutoAdvance();
        stopStackArchiveWatcher();
        stopArchiveWatcher();
        this.inViewSince.clear();
        if (this.chatPage != null && this.chatShown) {
            this.chatShown = false;
            this.chatPage.onPageHidden();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageDestroy() {
        this.pageShown = false;
        this.chatShown = false;
        unregisterSmsObserver();
        stopAutoAdvance();
        stopStackArchiveWatcher();
        stopArchiveWatcher();
        if (this.chatPage != null) {
            this.chatPage.onPageDestroy();
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsHorizontalGesture(float f, float f2) {
        return (this.folderOpen || this.chatThreadOpen || f2 < ((float) (getHeight() - Ui.dp(getContext(), 72.0f)))) ? false : true;
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsBottomSliderBand(float f, float f2) {
        return ownsHorizontalGesture(f, f2);
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsChromeLongPress(float f, float f2) {
        return true;
    }

    private boolean smsAllowed() {
        return getContext().checkSelfPermission("android.permission.READ_SMS") == 0 || SmsRole.isDefault(getContext());
    }

    private void refreshSetupBanner() {
        String str;
        if (this.setupBanner == null) {
            return;
        }
        boolean zIsDefault = SmsRole.isDefault(getContext());
        boolean zNotificationAccess = SmsRole.notificationAccess(getContext());
        if (zIsDefault && zNotificationAccess) {
            this.setupBanner.setVisibility(8);
            return;
        }
        this.setupBanner.setVisibility(0);
        Button button = this.setupBanner;
        if (!zIsDefault) {
            str = "Make Control your SMS app — tap to set up unified messages";
        } else {
            str = "Allow notification access so other apps' messages appear here";
        }
        button.setText(str);
    }

    static /* synthetic */ Thread lambda$new$14(Runnable runnable) {
        Thread thread = new Thread(runnable, "messages-load");
        thread.setPriority(4);
        return thread;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$15() {
        if (!this.pageShown || isFolderOpen() || this.chatThreadOpen) {
            return;
        }
        refresh();
    }

    private boolean isFolderOpen() {
        return this.folderOpen;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class LoadResult {
        List<Msg> all;
        List<Folder> folders;
        Map<String, String>[] nameMaps;
        String timing;

        private LoadResult() {
        }
    }

    private void refresh() {
        lambda$refreshThen$16(null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: refreshThen, reason: merged with bridge method [inline-methods] */
    public void lambda$refreshThen$16(final Runnable runnable) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            this.mainHandler.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda18
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$refreshThen$16(runnable);
                }
            });
            return;
        }
        if (runnable != null) {
            this.refreshCallbacks.add(runnable);
        }
        if (this.refreshing) {
            this.pendingRefresh = true;
            return;
        }
        this.refreshing = true;
        refreshSetupBanner();
        ensureChatPage();
        final boolean zSmsAllowed = smsAllowed();
        final List<ChatPage.Convo> arrayList = this.chatPage == null ? new ArrayList<>() : this.chatPage.ringConvos();
        this.loadExecutor.execute(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$refreshThen$18(zSmsAllowed, arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshThen$18(boolean z, List list) {
        LoadResult loadResultLoadData; // M2: blank final assigned in both try and catch is illegal; capture copy below
        try {
            loadResultLoadData = loadData(z, list);
        } catch (Exception e) {
            loadResultLoadData = null;
        }
        final LoadResult loadResultCapture = loadResultLoadData;
        this.mainHandler.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$refreshThen$17(loadResultCapture);
            }
        });
    }

    private LoadResult loadData(boolean z, List<ChatPage.Convo> list) {
        long jUptimeMillis = SystemClock.uptimeMillis();
        StringBuilder sb = new StringBuilder();
        this.cachedDefaultSmsPackage = queryDefaultSmsPackage();
        ArrayList arrayList = new ArrayList();
        long jUptimeMillis2 = SystemClock.uptimeMillis();
        if (z) {
            arrayList.addAll(readSms());
            arrayList.addAll(readMms());
        }
        sb.append(" sms/mms=").append(SystemClock.uptimeMillis() - jUptimeMillis2);
        long jUptimeMillis3 = SystemClock.uptimeMillis();
        arrayList.addAll(readNotifications());
        dedupeNotificationVsSms(arrayList);
        arrayList.addAll(readByoSms());
        arrayList.addAll(readRelayNumberMessages());
        arrayList.addAll(readSentReplies(arrayList));
        NotificationReplyActions.refreshFromActive();
        sb.append(" stores=").append(SystemClock.uptimeMillis() - jUptimeMillis3);
        arrayList.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda5
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((MessagesPage.Msg) obj2).time, ((MessagesPage.Msg) obj).time);
            }
        });
        long jUptimeMillis4 = SystemClock.uptimeMillis();
        applyCleanup(arrayList);
        Map<String, String>[] mapArrBuildContactNameMaps = buildContactNameMaps();
        sb.append(" cleanup/names=").append(SystemClock.uptimeMillis() - jUptimeMillis4);
        long jUptimeMillis5 = SystemClock.uptimeMillis();
        List<Folder> listBuildFolders = buildFolders(arrayList, z, list);
        sb.append(" folders=").append(SystemClock.uptimeMillis() - jUptimeMillis5);
        LoadResult loadResult = new LoadResult();
        loadResult.all = arrayList;
        loadResult.folders = listBuildFolders;
        loadResult.nameMaps = mapArrBuildContactNameMaps;
        loadResult.timing = "load=" + (SystemClock.uptimeMillis() - jUptimeMillis) + "ms" + String.valueOf(sb) + " msgs=" + arrayList.size() + " folders=" + listBuildFolders.size();
        return loadResult;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: applyLoad, reason: merged with bridge method [inline-methods] */
    public void lambda$refreshThen$17(LoadResult loadResult) {
        long jUptimeMillis = SystemClock.uptimeMillis();
        if (loadResult != null) {
            this.all = loadResult.all;
            this.allFolders = loadResult.folders;
            applyContactNameMaps(loadResult.nameMaps);
            ensureOpenedScroll();
            if (this.stackView != null && this.stackView.getParent() == null) {
                this.stage.addView(this.stackView, 0, new FrameLayout.LayoutParams(-1, -1));
            }
            if (!this.folderOpen && !this.chatThreadOpen) {
                this.openedFolder = null;
                if (this.chatPage != null) {
                    this.chatPage.setVisibility(8);
                }
                if (this.openedScroll != null) {
                    this.openedScroll.setVisibility(8);
                }
            }
            rebuildStack();
            updateTabUi();
            refreshSetupBanner();
            final String str = loadResult.timing + " apply=" + (SystemClock.uptimeMillis() - jUptimeMillis) + "ms";
            this.loadExecutor.execute(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda50
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$applyLoad$20(str);
                }
            });
        }
        this.refreshing = false;
        ArrayList arrayList = new ArrayList(this.refreshCallbacks);
        this.refreshCallbacks.clear();
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            try {
                ((Runnable) it.next()).run();
            } catch (Exception e) {
            }
        }
        if (this.pendingRefresh) {
            this.pendingRefresh = false;
            refresh();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyLoad$20(String str) {
        OwnLog.log(getContext(), "Messages perf", str);
    }

    private void ensureOpenedScroll() {
        if (this.openedScroll != null) {
            return;
        }
        this.openedScroll = new ScrollView(getContext());
        this.openedScroll.setBackgroundColor(this.transparentBackground ? 0 : Color.BLACK);
        this.openedBox = Ui.column(getContext());
        int iDp = Ui.dp(getContext(), 14.0f);
        this.openedBox.setPadding(iDp, iDp, iDp, iDp);
        this.openedScroll.addView(this.openedBox);
        this.openedScroll.setVisibility(8);
        this.stage.addView(this.openedScroll, new FrameLayout.LayoutParams(-1, -1));
    }

    private static class CardRef {
        final Msg msg;
        final View view;

        CardRef(Msg msg, View view) {
            this.msg = msg;
            this.view = view;
        }
    }

    private List<Folder> buildFolders(List<Msg> list, boolean z, List<ChatPage.Convo> list2) {
        boolean z2;
        int i;
        String str;
        boolean z3;
        Msg msg;
        boolean z4;
        String str2;
        boolean z5;
        Set<String> setArchivedKeys = archivedKeys();
        Set<String> setDeletedKeys = deletedKeys();
        Set<String> setStarredConversations = starredConversations();
        ArrayList<Msg> arrayList = new ArrayList();
        ArrayList<Msg> arrayList2 = new ArrayList();
        for (Msg msg2 : list) {
            String strMessageKey = messageKey(msg2);
            if (!setDeletedKeys.contains(strMessageKey)) {
                if (setArchivedKeys.contains(strMessageKey)) {
                    arrayList2.add(msg2);
                } else {
                    arrayList.add(msg2);
                }
            }
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (Msg msg3 : arrayList) {
            ((List) linkedHashMap.computeIfAbsent(((msg3.contact == null || msg3.contact.trim().isEmpty()) ? msg3.appName : msg3.contact.trim()).toLowerCase(Locale.US), new Function() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda7
                @Override // java.util.function.Function
                public final Object apply(Object obj) {
                    return MessagesPage.lambda$buildFolders$21((String) obj);
                }
            })).add(msg3);
        }
        ArrayList<Folder> arrayList3 = new ArrayList();
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MMM d, h:mm a", Locale.US);
        Iterator it = linkedHashMap.values().iterator();
        while (true) {
            z2 = true;
            if (!it.hasNext()) {
                break;
            }
            List list3 = (List) it.next();
            if (!list3.isEmpty()) {
                ArrayList<Msg> arrayList4 = new ArrayList(list3);
                arrayList4.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda8
                    @Override // java.util.Comparator
                    public final int compare(Object obj, Object obj2) {
                        return Long.compare(((MessagesPage.Msg) obj2).time, ((MessagesPage.Msg) obj).time);
                    }
                });
                Folder folder = new Folder();
                folder.latest = (Msg) arrayList4.get(0);
                folder.contact = (folder.latest.contact == null || folder.latest.contact.trim().isEmpty()) ? folder.latest.appName : folder.latest.contact.trim();
                folder.starred = setStarredConversations.contains(conversationKey(folder.contact));
                folder.threadDesc = arrayList4;
                folder.snippet = snippet(folder.latest.body);
                folder.timeText = simpleDateFormat.format(new Date(folder.latest.time));
                for (Msg msg4 : arrayList4) {
                    if (folder.smsAddress == null && msg4.address != null && !msg4.byo) {
                        folder.smsAddress = msg4.address;
                    }
                    if (folder.byoAddress == null && msg4.byo && msg4.address != null) {
                        folder.byoAddress = msg4.address;
                    }
                    String strDefaultSmsPackage = msg4.pkg != null ? msg4.pkg : defaultSmsPackage();
                    String str3 = (msg4.appName == null || msg4.appName.isEmpty()) ? strDefaultSmsPackage : msg4.appName;
                    Iterator<AppIcon> it2 = folder.apps.iterator();
                    while (true) {
                        if (!it2.hasNext()) {
                            z5 = false;
                            break;
                        }
                        AppIcon next = it2.next();
                        if ((next.pkg == null && strDefaultSmsPackage == null) || (next.pkg != null && next.pkg.equals(strDefaultSmsPackage))) {
                            z5 = true;
                            break;
                        }
                    }
                    if (!z5) {
                        folder.apps.add(new AppIcon(strDefaultSmsPackage, str3));
                    }
                }
                folder.sortTime = folder.latest.time;
                arrayList3.add(folder);
            }
        }
        if (list2 == null) {
            i = 0;
        } else {
            i = 0;
            for (ChatPage.Convo convo : list2) {
                if (setArchivedKeys.contains(chatArchiveKey(convo.channelId))) {
                    i++;
                } else {
                    Folder folder2 = new Folder();
                    folder2.chatFolder = z2;
                    folder2.chatChannelId = convo.channelId;
                    folder2.chatKey = convo.keyB64;
                    folder2.chatKind = convo.kind;
                    folder2.chatPeerPub = convo.peerPub;
                    folder2.contact = convo.title;
                    folder2.snippet = convo.note == null ? "" : convo.note;
                    folder2.starred = setStarredConversations.contains(conversationKey(folder2.contact));
                    JSONObject jSONObjectLastEntry = ChatStore.lastEntry(getContext(), convo.channelId);
                    folder2.sortTime = jSONObjectLastEntry == null ? 0L : jSONObjectLastEntry.optLong("ts", 0L);
                    if (folder2.sortTime <= 0) {
                        str2 = "";
                    } else {
                        str2 = simpleDateFormat.format(new Date(folder2.sortTime));
                    }
                    folder2.timeText = str2;
                    arrayList3.add(folder2);
                    i = i;
                    z2 = true;
                }
            }
        }
        for (Folder folder3 : arrayList3) {
            folder3.searchText = buildSearchText(folder3);
        }
        arrayList3.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda9
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return Long.compare(((MessagesPage.Folder) obj2).sortTime, ((MessagesPage.Folder) obj).sortTime);
            }
        });
        if (!arrayList2.isEmpty() || i > 0) {
            arrayList2.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda10
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return Long.compare(((MessagesPage.Msg) obj2).time, ((MessagesPage.Msg) obj).time);
                }
            });
            Folder folder4 = new Folder();
            folder4.contact = "Archived";
            folder4.snippet = "Seen messages kept out of the main folders.";
            if (arrayList2.isEmpty()) {
                str = "";
            } else {
                str = simpleDateFormat.format(new Date(((Msg) arrayList2.get(0)).time));
            }
            folder4.timeText = str;
            if (arrayList2.isEmpty()) {
                msg = null;
                z3 = false;
            } else {
                z3 = false;
                msg = (Msg) arrayList2.get(0);
            }
            folder4.latest = msg;
            folder4.threadDesc = arrayList2;
            folder4.archivedChatCount = i;
            folder4.archivedFolder = true;
            folder4.sortTime = -2L;
            for (Msg msg5 : arrayList2) {
                String strDefaultSmsPackage2 = msg5.pkg != null ? msg5.pkg : defaultSmsPackage();
                String str4 = (msg5.appName == null || msg5.appName.isEmpty()) ? strDefaultSmsPackage2 : msg5.appName;
                Iterator<AppIcon> it3 = folder4.apps.iterator();
                while (true) {
                    if (!it3.hasNext()) {
                        z4 = z3;
                        break;
                    }
                    AppIcon next2 = it3.next();
                    if ((next2.pkg == null && strDefaultSmsPackage2 == null) || (next2.pkg != null && next2.pkg.equals(strDefaultSmsPackage2))) {
                        z4 = true;
                        break;
                    }
                }
                if (!z4) {
                    folder4.apps.add(new AppIcon(strDefaultSmsPackage2, str4));
                }
            }
            arrayList3.add(folder4);
        }
        if (!z) {
            Folder folder5 = new Folder();
            folder5.contact = "Text messages";
            folder5.snippet = "Allow SMS access to include text messages.";
            folder5.timeText = "";
            folder5.permissionFolder = true;
            folder5.sortTime = -3L;
            folder5.apps.add(new AppIcon(defaultSmsPackage(), "Text messages"));
            arrayList3.add(folder5);
        }
        return arrayList3;
    }

    static /* synthetic */ List lambda$buildFolders$21(String str) {
        return new ArrayList();
    }

    private void applyFolderFilter() {
        ArrayList arrayList = new ArrayList();
        for (Folder folder : this.allFolders) {
            if (folderMatchesFilter(folder) && folderMatchesSearch(folder)) {
                arrayList.add(folder);
            }
        }
        // 3.348 shared sort mode (all views);
        // utility folders stay last.
        String sort348 = MessagesViews348.sortMode(getContext());
        arrayList.sort((a, b) -> {
            Folder fa = (Folder) a;
            Folder fb = (Folder) b;
            boolean ua = isUtility(fa);
            boolean ub = isUtility(fb);
            if (ua != ub) return ua ? 1 : -1;
            if ("oldest".equals(sort348)) {
                return Long.compare(fa.sortTime, fb.sortTime);
            }
            if ("name".equals(sort348)) {
                int c = MessagesViews348.cmpStr(fa.contact, fb.contact);
                return c != 0 ? c
                        : Long.compare(fb.sortTime, fa.sortTime);
            }
            if ("source".equals(sort348)) {
                String sa = fa.apps.isEmpty() ? ""
                        : fa.apps.get(0).name;
                String sb2 = fb.apps.isEmpty() ? ""
                        : fb.apps.get(0).name;
                int c = MessagesViews348.cmpStr(sa, sb2);
                return c != 0 ? c
                        : Long.compare(fb.sortTime, fa.sortTime);
            }
            return Long.compare(fb.sortTime, fa.sortTime);
        });
        this.currentFolders = arrayList;
    }

    private boolean folderMatchesFilter(Folder folder) {
        if (this.filterMode == 0) {
            return true;
        }
        if (folder.archivedFolder || folder.permissionFolder) {
            return false;
        }
        switch (this.filterMode) {
            case 1:
                return folder.starred;
            case 2:
                Iterator<Msg> it = folder.threadDesc.iterator();
                while (it.hasNext()) {
                    if (isTextMessage(it.next())) {
                        return true;
                    }
                }
                return false;
            case 3:
                if (folder.chatFolder) {
                    return true;
                }
                for (Msg msg : folder.threadDesc) {
                    if (msg.byo || "mmsc".equals(msg.appKey) || "ims".equals(msg.appKey) || "sms5".equals(msg.appKey)) {
                        return true;
                    }
                }
                return false;
            case 4:
                for (Msg msg2 : folder.threadDesc) {
                    if (msg2.pkg != null && !isEmailMessage(msg2)) {
                        return true;
                    }
                }
                return false;
            case 5:
                Iterator<Msg> it2 = folder.threadDesc.iterator();
                while (it2.hasNext()) {
                    if (isEmailMessage(it2.next())) {
                        return true;
                    }
                }
                return false;
            case 6:
                for (Msg msg3 : folder.threadDesc) {
                    if (isSpam(msg3) || isOneTimeCode(msg3) || isSmsSubscription(msg3) || isEmailMailingList(msg3)) {
                        return true;
                    }
                }
                return false;
            default:
                return true;
        }
    }

    private String buildSearchText(Folder folder) {
        StringBuilder sb = new StringBuilder();
        sb.append(folder.contact == null ? "" : folder.contact).append(' ');
        sb.append(folder.snippet == null ? "" : folder.snippet).append(' ');
        sb.append(folder.timeText == null ? "" : folder.timeText).append(' ');
        if (folder.chatFolder) {
            sb.append("chat ").append(folder.chatKind == null ? "" : folder.chatKind).append(' ');
        }
        for (AppIcon appIcon : folder.apps) {
            sb.append(appIcon.name == null ? "" : appIcon.name).append(' ');
            sb.append(appIcon.pkg == null ? "" : appIcon.pkg).append(' ');
        }
        for (Msg msg : folder.threadDesc) {
            sb.append(msg.contact == null ? "" : msg.contact).append(' ');
            sb.append(msg.appName == null ? "" : msg.appName).append(' ');
            sb.append(msg.body == null ? "" : msg.body).append(' ');
            sb.append(msg.address == null ? "" : msg.address).append(' ');
            sb.append(msg.category == null ? "" : msg.category).append(' ');
            sb.append(msg.appKey == null ? "" : msg.appKey).append(' ');
        }
        return sb.toString().toLowerCase(Locale.US);
    }

    private boolean folderMatchesSearch(Folder folder) {
        if (this.searchQuery.isEmpty()) {
            return true;
        }
        String str = folder.searchText == null ? "" : folder.searchText;
        String strFolderDisplayName = folderDisplayName(folder);
        if (strFolderDisplayName != null && !strFolderDisplayName.isEmpty()) {
            str = str + StringUtils.SPACE + strFolderDisplayName.toLowerCase(Locale.US);
        }
        for (String str2 : this.searchQuery.split("\\s+")) {
            if (!str2.isEmpty() && !str.contains(str2)) {
                return false;
            }
        }
        return true;
    }

    private boolean isTextMessage(Msg msg) {
        return "sms".equals(msg.appKey) || "mms".equals(msg.appKey) || "byo-sms".equals(msg.appKey) || msg.address != null;
    }

    private boolean isEmailMessage(Msg msg) {
        return "email".equals(msg.category) || "com.google.android.gm".equals(msg.pkg) || "com.microsoft.office.outlook".equals(msg.pkg) || "com.yahoo.mobile.client.android.mail".equals(msg.pkg) || "com.google.android.apps.inbox".equals(msg.pkg);
    }

    private String defaultSmsPackage() {
        String str = this.cachedDefaultSmsPackage;
        if (str != null) {
            return str;
        }
        String strQueryDefaultSmsPackage = queryDefaultSmsPackage();
        this.cachedDefaultSmsPackage = strQueryDefaultSmsPackage;
        return strQueryDefaultSmsPackage;
    }

    private String queryDefaultSmsPackage() {
        try {
            String defaultSmsPackage = Telephony.Sms.getDefaultSmsPackage(getContext());
            if (defaultSmsPackage == null || defaultSmsPackage.isEmpty()) {
                return "com.google.android.apps.messaging";
            }
            return defaultSmsPackage;
        } catch (Exception e) {
            return "com.google.android.apps.messaging";
        }
    }

    private void openChatFolder(Folder folder) {
        ensureChatPage();
        if (this.chatPage == null) {
            if (this.chatFallback != null) {
                this.chatFallback.setVisibility(0);
            }
        } else {
            if ("locked".equals(folder.chatKind)) {
                Toast.makeText(getContext(), folder.snippet, 1).show();
                return;
            }
            this.chatThreadOpen = true;
            if (this.topBar != null) {
                this.topBar.setVisibility(8);
            }
            if (this.stackView != null) {
                this.stackView.setVisibility(8);
            }
            if (this.openedScroll != null) {
                this.openedScroll.setVisibility(8);
            }
            this.chatPage.setVisibility(0);
            this.chatPage.bringToFront();
            this.chatPage.openConversation(folder.chatChannelId, folder.chatKey, folder.contact, folder.chatPeerPub);
        }
    }

    private void showNewMessagePicker() {
        // 3.392: stack compose road -- failure
        // must toast + breadcrumb, never silent
        // nothing in the embedded ring host.
        try {
        showNewMessagePicker392();
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(getContext(),
                        MessagesViews348.MARKER392
                        + " stack picker FAILED " + t);
            } catch (Throwable ignored) {
            }
            try {
                android.widget.Toast.makeText(
                        getContext(),
                        "Compose could not open: " + t,
                        android.widget.Toast.LENGTH_LONG)
                        .show();
            } catch (Throwable ignored) {
            }
        }
    }

    private void showNewMessagePicker392() {
        final Context context = getContext();
        LinearLayout linearLayoutColumn = Ui.column(context);
        int iDp = Ui.dp(context, 16.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        final EditText editTextInput = Ui.input(context, "Search contacts or type a number");
        editTextInput.setInputType(1);
        linearLayoutColumn.addView(editTextInput);
        ListView listView = new ListView(context);
        listView.setDivider(null);
        linearLayoutColumn.addView(listView, new LinearLayout.LayoutParams(-1, Ui.dp(context, 360.0f)));
        final ArrayList<SystemContacts.Contact> arrayList = new ArrayList<>();
        try {
            for (SystemContacts.Contact contact : RingPreload.contacts(context)) {
                if (contact.phone != null && !contact.phone.trim().isEmpty()) {
                    arrayList.add(contact);
                }
            }
        } catch (Exception e) {
        }
        final ArrayList arrayList2 = new ArrayList(arrayList);
        final BaseAdapter baseAdapter = new BaseAdapter() { // from class: app.control.launcher.MessagesPage.6
            @Override // android.widget.Adapter
            public int getCount() {
                return arrayList2.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return arrayList2.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                SystemContacts.Contact contact2 = (SystemContacts.Contact) arrayList2.get(i);
                TextView textViewText = Ui.text(context, contact2.name + "  ·  " + contact2.phone, 16.0f, Ui.TEXT);
                textViewText.setPadding(Ui.dp(context, 8.0f), Ui.dp(context, 12.0f), Ui.dp(context, 8.0f), Ui.dp(context, 12.0f));
                return textViewText;
            }
        };
        listView.setAdapter((ListAdapter) baseAdapter);
        editTextInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.MessagesPage.7
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                String lowerCase;
                if (charSequence == null) {
                    lowerCase = "";
                } else {
                    lowerCase = charSequence.toString().trim().toLowerCase(Locale.US);
                }
                String strReplaceAll = lowerCase.replaceAll("[^0-9]", "");
                arrayList2.clear();
                for (SystemContacts.Contact contact2 : arrayList) {
                    if (lowerCase.isEmpty() || contact2.name.toLowerCase(Locale.US).contains(lowerCase) || (!strReplaceAll.isEmpty() && contact2.phone.replaceAll("[^0-9]", "").contains(strReplaceAll))) {
                        arrayList2.add(contact2);
                    }
                }
                baseAdapter.notifyDataSetChanged();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(context).setTitle("New message").setView(linearLayoutColumn).setPositiveButton("Compose to number", new DialogInterface.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda12
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                MessagesPage.this.lambda$showNewMessagePicker$25(editTextInput, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).create();
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda13
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                MessagesPage.this.lambda$showNewMessagePicker$26(arrayList2, alertDialogCreate, adapterView, view, i, j);
            }
        });
        alertDialogCreate.show();
        if (!alertDialogCreate.isShowing()) {
            throw new IllegalStateException(
                    "stack compose picker not showing");
        }
        try {
            StartupGuard.breadcrumb(context,
                    MessagesViews348.MARKER392
                    + " stack picker open");
        } catch (Throwable ignored) {
        }
        editTextInput.requestFocus();
        editTextInput.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.lambda$showNewMessagePicker$27(context, editTextInput);
            }
        });
        RingPreload.refreshAsync(context, new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.lambda$showNewMessagePicker$28(alertDialogCreate, arrayList, context, editTextInput);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showNewMessagePicker$25(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            openCompose("", "", "");
        } else {
            openCompose(strTrim, "", "");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showNewMessagePicker$26(List list, AlertDialog alertDialog, AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= list.size()) {
            return;
        }
        SystemContacts.Contact contact = (SystemContacts.Contact) list.get(i);
        alertDialog.dismiss();
        openCompose(contact.phone, contact.name, "");
    }

    static /* synthetic */ void lambda$showNewMessagePicker$27(Context context, EditText editText) {
        InputMethodManager inputMethodManager = (InputMethodManager) context.getSystemService("input_method");
        if (inputMethodManager != null) {
            inputMethodManager.showSoftInput(editText, 1);
        }
    }

    static /* synthetic */ void lambda$showNewMessagePicker$28(AlertDialog alertDialog, List list, Context context, EditText editText) {
        if (alertDialog.isShowing()) {
            list.clear();
            try {
                for (SystemContacts.Contact contact : RingPreload.contacts(context)) {
                    if (contact.phone != null && !contact.phone.trim().isEmpty()) {
                        list.add(contact);
                    }
                }
            } catch (Exception e) {
            }
            editText.setText(editText.getText());
        }
    }

    public void openCompose(String str, final String str2, final String str3) {
        final String strTrim = str == null ? "" : str.trim();
        lambda$refreshThen$16(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda48
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$openCompose$29(strTrim, str2, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: openComposeLoaded, reason: merged with bridge method [inline-methods] */
    public void lambda$openCompose$29(String str, String str2, String str3) {
        Folder folder;
        String strTrim;
        String strPhoneKey = Profile.phoneKey(str);
        Iterator<Folder> it = this.allFolders.iterator();
        while (true) {
            if (!it.hasNext()) {
                folder = null;
                break;
            }
            folder = it.next();
            if (!folder.chatFolder && !folder.archivedFolder && !folder.permissionFolder && ((!str.isEmpty() && folder.smsAddress != null && strPhoneKey.length() >= 5 && strPhoneKey.equals(Profile.phoneKey(folder.smsAddress))) || (str.isEmpty() && str2 != null && !str2.isEmpty() && str2.equalsIgnoreCase(folder.contact)))) {
                break;
            }
        }
        if (folder == null) {
            folder = new Folder();
            if (str2 != null && !str2.trim().isEmpty()) {
                strTrim = str2.trim();
            } else {
                strTrim = str.isEmpty() ? "New message" : str;
            }
            folder.contact = strTrim;
            folder.smsAddress = str;
            folder.snippet = "";
            folder.timeText = "";
            folder.apps.add(new AppIcon(defaultSmsPackage(), "Text messages"));
        }
        folder.compose = true;
        if (str3 != null && !str3.isEmpty()) {
            this.replyDrafts.put(draftKey(folder), str3);
        }
        this.composeFocusPending = true;
        lambda$showThreadOptions$10(folder);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: openFolder, reason: merged with bridge method [inline-methods] */
    public void lambda$showThreadOptions$10(Folder folder) {
        if (folder == null) {
            return;
        }
        if (folder.chatFolder) {
            openChatFolder(folder);
            return;
        }
        ensureOpenedScroll();
        this.openedFolder = folder;
        this.openedRenderLimit = 60;
        this.folderOpen = true;
        if (this.topBar != null) {
            this.topBar.setVisibility(8);
        }
        if (this.stackView != null) {
            this.stackView.setVisibility(8);
        }
        if (this.chatPage != null) {
            this.chatPage.setVisibility(8);
        }
        if (this.chatFallback != null) {
            this.chatFallback.setVisibility(8);
        }
        if (this.searchInput != null) {
            this.searchInput.clearFocus();
            InputMethodManager inputMethodManager = (InputMethodManager) getContext().getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(this.searchInput.getWindowToken(), 0);
            }
        }
        renderOpenedFolder();
        if (this.openedScroll != null) {
            this.openedScroll.bringToFront();
            this.openedScroll.setVisibility(0);
            this.openedScroll.setAlpha(SkyCycle.ICE_SOLID_C);
            this.openedScroll.setScaleX(0.86f);
            this.openedScroll.setScaleY(0.86f);
            this.openedScroll.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda35
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$openFolder$30();
                }
            });
            final ScrollView scrollView = this.openedScroll;
            this.openedScroll.postDelayed(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda36
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$openFolder$31(scrollView);
                }
            }, 450L);
        }
        if (this.openedScroll != null && !folder.permissionFolder) {
            this.openedScroll.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda37
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$openFolder$32();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openFolder$30() {
        this.openedScroll.setPivotX(this.openedScroll.getWidth() / 2.0f);
        this.openedScroll.setPivotY(this.openedScroll.getHeight() / 2.0f);
        this.openedScroll.animate().alpha(1.0f).scaleX(1.0f).scaleY(1.0f).setDuration(260L).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openFolder$31(ScrollView scrollView) {
        if (this.folderOpen && this.openedScroll == scrollView) {
            scrollView.setAlpha(1.0f);
            scrollView.setScaleX(1.0f);
            scrollView.setScaleY(1.0f);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openFolder$32() {
        if (this.folderOpen) {
            this.openedScroll.fullScroll(130);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void closeFolder() {
        stopArchiveWatcher();
        boolean z = this.archivedDuringOpen;
        this.folderOpen = false;
        this.openedFolder = null;
        this.openedCards.clear();
        this.inViewSince.clear();
        this.archivedDuringOpen = false;
        this.openedCountView = null;
        if (z) {
            refresh();
            return;
        }
        if (this.openedBox != null) {
            this.openedBox.removeAllViews();
        }
        if (this.openedScroll != null) {
            this.openedScroll.setVisibility(8);
        }
        updateTabUi();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean cleanupArchiveSeenOn() {
        return Prefs.get(getContext()).getBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, false);
    }

    private Set<String> archivedKeys() {
        Set<String> stringSet = Prefs.get(getContext()).getStringSet(Prefs.KEY_MESSAGES_ARCHIVED_KEYS, null);
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    private void saveArchivedKeys(Set<String> set) {
        Prefs.get(getContext()).edit().putStringSet(Prefs.KEY_MESSAGES_ARCHIVED_KEYS, set).apply();
    }

    private Set<String> deletedKeys() {
        Set<String> stringSet = Prefs.get(getContext()).getStringSet(Prefs.KEY_MESSAGES_DELETED_KEYS, null);
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    private void saveDeletedKeys(Set<String> set) {
        Prefs.get(getContext()).edit().putStringSet(Prefs.KEY_MESSAGES_DELETED_KEYS, set).apply();
    }

    private boolean prefOn(String str) {
        return Prefs.get(getContext()).getBoolean(str, false);
    }

    private Set<String> smsUnsubscribed() {
        Set<String> stringSet = Prefs.get(getContext()).getStringSet(Prefs.KEY_MESSAGES_SMS_UNSUBSCRIBED, null);
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    private boolean sendSmsAllowed() {
        return getContext().checkSelfPermission("android.permission.SEND_SMS") == 0;
    }

    private String cleanupText(Msg msg) {
        return ((msg.contact == null ? "" : msg.contact) + StringUtils.SPACE + (msg.appName == null ? "" : msg.appName) + StringUtils.SPACE + (msg.body != null ? msg.body : "")).toLowerCase(Locale.US);
    }

    private boolean isOneTimeCode(Msg msg) {
        if (msg.mine) {
            return false;
        }
        String strCleanupText = cleanupText(msg);
        return (strCleanupText.contains("code") || strCleanupText.contains("passcode") || strCleanupText.contains("otp") || strCleanupText.contains("verification") || strCleanupText.contains("verify") || strCleanupText.contains("one-time") || strCleanupText.contains("one time") || strCleanupText.contains("security code") || strCleanupText.contains("login code")) && (Pattern.compile("\\b\\d{4,8}\\b").matcher(strCleanupText).find() || Pattern.compile("\\b\\d[ -]\\d[ -]\\d[ -]\\d\\b").matcher(strCleanupText).find());
    }

    private boolean isSmsSubscription(Msg msg) {
        if (msg.mine || msg.address == null) {
            return false;
        }
        String strCleanupText = cleanupText(msg);
        return strCleanupText.contains("reply stop") || strCleanupText.contains("text stop") || strCleanupText.contains("stop to unsubscribe") || strCleanupText.contains("unsubscribe") || strCleanupText.contains("subscription") || strCleanupText.contains("msg&data rates") || strCleanupText.contains("message and data rates");
    }

    private boolean isSpam(Msg msg) {
        if (msg.mine) {
            return false;
        }
        String strCleanupText = cleanupText(msg);
        int i = isSmsSubscription(msg) ? 2 : 0;
        if (strCleanupText.contains("http://") || strCleanupText.contains("https://") || strCleanupText.contains("bit.ly") || strCleanupText.contains(".com/")) {
            i++;
        }
        if (strCleanupText.contains("free") || strCleanupText.contains("winner") || strCleanupText.contains("won ") || strCleanupText.contains("claim") || strCleanupText.contains("limited time") || strCleanupText.contains("act now") || strCleanupText.contains("discount") || strCleanupText.contains("% off") || strCleanupText.contains("gift card") || strCleanupText.contains("offer") || strCleanupText.contains("sale") || strCleanupText.contains("loan") || strCleanupText.contains("crypto")) {
            i++;
        }
        if (msg.address != null && msg.address.replaceAll("[^0-9]", "").length() <= 6) {
            i++;
        }
        if ("email".equals(msg.category)) {
            i++;
        }
        return i >= 2;
    }

    private boolean isEmailMailingList(Msg msg) {
        if (msg.mine) {
            return false;
        }
        if (!("email".equals(msg.category) || "com.google.android.gm".equals(msg.pkg) || "com.microsoft.office.outlook".equals(msg.pkg) || "com.yahoo.mobile.client.android.mail".equals(msg.pkg))) {
            return false;
        }
        String strCleanupText = cleanupText(msg);
        return strCleanupText.contains("unsubscribe") || strCleanupText.contains("newsletter") || strCleanupText.contains("mailing list") || strCleanupText.contains("view in browser") || strCleanupText.contains("email preferences") || strCleanupText.contains("manage preferences") || strCleanupText.contains("promotion") || strCleanupText.contains("sale") || strCleanupText.contains("offer") || strCleanupText.contains("discount");
    }

    private void applyCleanup(List<Msg> list) {
        boolean zPrefOn = prefOn(Prefs.KEY_MESSAGES_AUTO_DELETE_SPAM);
        boolean zPrefOn2 = prefOn(Prefs.KEY_MESSAGES_AUTO_DELETE_OTP);
        boolean zPrefOn3 = prefOn(Prefs.KEY_MESSAGES_AUTO_UNSUB_SMS);
        if (zPrefOn || zPrefOn2 || zPrefOn3) {
            Set<String> setStarredConversations = starredConversations();
            Set<String> setDeletedKeys = deletedKeys();
            Set<String> setSmsUnsubscribed = smsUnsubscribed();
            boolean z = false;
            boolean z2 = false;
            for (Msg msg : new ArrayList<>(list)) {
                if (!setStarredConversations.contains(conversationKey(msg.contact))) {
                    String strMessageKey = messageKey(msg);
                    if (zPrefOn3 && isSmsSubscription(msg) && !setSmsUnsubscribed.contains(msg.address) && sendSmsAllowed()) {
                        try {
                            SmsManager.getDefault().sendTextMessage(msg.address, null, "STOP", null, null);
                            setSmsUnsubscribed.add(msg.address);
                            z2 = true;
                        } catch (Exception e) {
                        }
                    }
                    if (((zPrefOn2 && isOneTimeCode(msg)) || (zPrefOn && isSpam(msg))) && setDeletedKeys.add(strMessageKey)) {
                        if (msg.notifKey != null && !msg.notifKey.isEmpty()) {
                            NotificationFeedStore.deleteByKey(getContext(), msg.notifKey);
                        }
                        z = true;
                    }
                }
            }
            if (z) {
                saveDeletedKeys(setDeletedKeys);
            }
            if (z2) {
                Prefs.get(getContext()).edit().putStringSet(Prefs.KEY_MESSAGES_SMS_UNSUBSCRIBED, setSmsUnsubscribed).apply();
            }
        }
    }

    private String messageKey(Msg msg) {
        String str = msg.body == null ? "" : msg.body;
        return msg.time + "|" + (msg.appKey == null ? "" : msg.appKey) + "|" + (msg.contact == null ? "" : msg.contact) + "|" + (msg.address != null ? msg.address : "") + "|" + str.hashCode();
    }

    private String conversationKey(String str) {
        return str == null ? "" : str.trim().toLowerCase(Locale.US);
    }

    private Set<String> starredConversations() {
        Set<String> stringSet = Prefs.get(getContext()).getStringSet(Prefs.KEY_MESSAGES_STARRED_CONVERSATIONS, null);
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setConversationStarred(Folder folder, boolean z) {
        Set<String> setStarredConversations = starredConversations();
        if (z) {
            setStarredConversations.add(conversationKey(folder.contact));
        } else {
            setStarredConversations.remove(conversationKey(folder.contact));
        }
        Prefs.get(getContext()).edit().putStringSet(Prefs.KEY_MESSAGES_STARRED_CONVERSATIONS, setStarredConversations).apply();
        folder.starred = z;
    }

    private void startStackArchiveWatcher() {
        if (this.stackArchiveWatcherRunning) {
            return;
        }
        this.stackArchiveWatcherRunning = true;
        this.stackFrontKey = null;
        this.stackArchiveHandler.removeCallbacks(this.stackArchiveCheck);
        this.stackArchiveHandler.postDelayed(this.stackArchiveCheck, 250L);
    }

    private void stopStackArchiveWatcher() {
        this.stackArchiveWatcherRunning = false;
        this.stackFrontKey = null;
        this.stackArchiveHandler.removeCallbacks(this.stackArchiveCheck);
    }

    private String chatArchiveKey(String str) {
        if (str == null) {
            str = "";
        }
        return "chat|" + str;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isArchivableFront(Folder folder) {
        return (folder == null || isUtility(folder) || folder.starred || (!folder.chatFolder && folder.threadDesc.isEmpty())) ? false : true;
    }

    private String stackFrontIdentity(Folder folder) {
        if (folder.chatFolder) {
            return chatArchiveKey(folder.chatChannelId);
        }
        return "folder|" + conversationKey(folder.contact);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkStackFrontArchive() {
        Folder folderFrontFolder = this.stackView == null ? null : this.stackView.frontFolder();
        if (!(this.pageShown && !this.folderOpen && !this.chatThreadOpen && this.stackView != null && this.stackView.getVisibility() == 0 && this.searchQuery.isEmpty() && (this.searchInput == null || !this.searchInput.hasFocus())) || !cleanupArchiveSeenOn() || !isArchivableFront(folderFrontFolder)) {
            this.stackFrontKey = null;
            return;
        }
        long jUptimeMillis = SystemClock.uptimeMillis();
        String strStackFrontIdentity = stackFrontIdentity(folderFrontFolder);
        if (!strStackFrontIdentity.equals(this.stackFrontKey)) {
            this.stackFrontKey = strStackFrontIdentity;
            this.stackFrontSinceMs = jUptimeMillis;
        } else if (jUptimeMillis - this.stackFrontSinceMs >= 5000) {
            this.stackFrontKey = null;
            archiveStackFront(folderFrontFolder);
        }
    }

    private boolean archiveFolderKeys(Folder folder, Set<String> set) {
        if (folder.chatFolder) {
            return set.add(chatArchiveKey(folder.chatChannelId));
        }
        Iterator<Msg> it = folder.threadDesc.iterator();
        boolean z = false;
        while (it.hasNext()) {
            if (set.add(messageKey(it.next()))) {
                z = true;
            }
        }
        return z;
    }

    private void archiveStackFront(Folder folder) {
        Set<String> setArchivedKeys = archivedKeys();
        if (archiveFolderKeys(folder, setArchivedKeys)) {
            saveArchivedKeys(setArchivedKeys);
            Toast.makeText(getContext(), "Archived seen conversation", 0).show();
            refresh();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void archivePassedFolders(List<Folder> list) {
        if (!cleanupArchiveSeenOn() || list == null || list.isEmpty()) {
            return;
        }
        Set<String> setArchivedKeys = archivedKeys();
        boolean z = false;
        int i = 0;
        for (Folder folder : list) {
            if (isArchivableFront(folder) && archiveFolderKeys(folder, setArchivedKeys)) {
                i++;
                this.allFolders.remove(folder);
                z = true;
            }
        }
        if (z) {
            saveArchivedKeys(setArchivedKeys);
            rebuildStack();
            Toast.makeText(getContext(), i == 1 ? "Archived scrolled message" : "Archived " + i + " scrolled messages", 0).show();
        }
    }

    private void startArchiveWatcher() {
        stopArchiveWatcher();
        if (!this.folderOpen || this.openedFolder == null || this.openedFolder.permissionFolder || this.openedFolder.archivedFolder || this.openedFolder.starred || !cleanupArchiveSeenOn()) {
            return;
        }
        this.archiveWatcherRunning = true;
        this.archiveHandler.postDelayed(this.archiveCheck, 250L);
    }

    private void stopArchiveWatcher() {
        this.archiveWatcherRunning = false;
        this.archiveHandler.removeCallbacks(this.archiveCheck);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkVisibleMessages() {
        String str;
        if (this.replyComposing) {
            return;
        }
        if (this.openedFolder == null || (str = this.replyDrafts.get(draftKey(this.openedFolder))) == null || str.trim().isEmpty()) {
            if (!this.folderOpen || this.openedFolder == null || this.openedScroll == null || this.openedFolder.permissionFolder || this.openedFolder.archivedFolder || this.openedFolder.starred || !cleanupArchiveSeenOn()) {
                stopArchiveWatcher();
                return;
            }
            long jUptimeMillis = SystemClock.uptimeMillis();
            int scrollY = this.openedScroll.getScrollY();
            int height = this.openedScroll.getHeight() + scrollY;
            ArrayList<CardRef> arrayList = new ArrayList<>();
            for (CardRef cardRef : new ArrayList<>(this.openedCards)) {
                View view = cardRef.view;
                String strMessageKey = messageKey(cardRef.msg);
                if (!(view.getParent() != null && view.getBottom() > scrollY && view.getTop() < height)) {
                    this.inViewSince.remove(strMessageKey);
                } else {
                    Long l = this.inViewSince.get(strMessageKey);
                    if (l == null) {
                        this.inViewSince.put(strMessageKey, Long.valueOf(jUptimeMillis));
                    } else if (jUptimeMillis - l.longValue() >= 5000) {
                        arrayList.add(cardRef);
                    }
                }
            }
            if (!arrayList.isEmpty()) {
                archiveMessages(arrayList);
            }
        }
    }

    private void archiveMessages(List<CardRef> list) {
        Set<String> setArchivedKeys = archivedKeys();
        boolean z = false;
        for (CardRef cardRef : list) {
            String strMessageKey = messageKey(cardRef.msg);
            if (setArchivedKeys.add(strMessageKey)) {
                z = true;
            }
            this.openedCards.remove(cardRef);
            this.inViewSince.remove(strMessageKey);
            if (this.openedBox != null) {
                this.openedBox.removeView(cardRef.view);
            }
            if (this.openedFolder != null) {
                this.openedFolder.threadDesc.remove(cardRef.msg);
            }
            this.all.remove(cardRef.msg);
        }
        if (z) {
            saveArchivedKeys(setArchivedKeys);
            this.archivedDuringOpen = true;
            updateOpenedCount();
            Toast.makeText(getContext(), list.size() == 1 ? "Archived seen message" : "Archived seen messages", 0).show();
            if (this.openedFolder == null || !this.openedFolder.threadDesc.isEmpty()) {
                return;
            }
            ArchiveAdvance.messagesAdvance(this);
        }
    }

    private String openedAppsText(Folder folder) {
        StringBuilder sb = new StringBuilder();
        for (AppIcon appIcon : folder.apps) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(appIcon.name);
        }
        return sb.toString();
    }

    private void updateOpenedCount() {
        if (this.openedCountView != null && this.openedFolder != null) {
            this.openedCountView.setText(openedAppsText(this.openedFolder) + " · " + this.openedFolder.threadDesc.size() + " messages");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String draftKey(Folder folder) {
        return conversationKey(folder.contact) + "|" + (folder.smsAddress == null ? "" : folder.smsAddress);
    }

    private void buildReplySection(Context context, final Folder folder, List<Msg> list) {
        NotificationReplyActions.Held reply;
        String str;
        EditText editText;
        boolean z;
        String str2;
        if (folder.archivedFolder || folder.permissionFolder) {
            return;
        }
        Msg msg = null;
        Msg msg2 = null;
        for (Msg msg3 : list) {
            if (msg3.pkg != null && msg3.localId == 0 && !msg3.mine) {
                if (msg3.hasReply) {
                    msg = msg3;
                    msg2 = msg;
                } else {
                    msg2 = msg3;
                }
            }
        }
        if (msg == null) {
            reply = null;
        } else {
            reply = NotificationReplyActions.getReply(msg.notifKey);
        }
        if (folder.smsAddress == null && folder.byoAddress == null && msg2 == null) {
            return;
        }
        boolean z2 = folder.byoAddress != null;
        boolean z3 = folder.smsAddress != null || z2;
        if (z2) {
            str = "Reply from your number " + ByoSms.number(context);
        } else if (z3) {
            str = "Reply by text to " + folderDisplayName(folder);
        } else {
            str = "Reply via " + ((msg2 == null || msg2.appName == null || msg2.appName.isEmpty()) ? "the app" : msg2.appName);
        }
        final EditText editTextInput = Ui.input(context, str);
        String str3 = this.replyDrafts.get(draftKey(folder));
        if (str3 != null && !str3.isEmpty()) {
            editTextInput.setText(str3);
        }
        editTextInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.MessagesPage.9
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                MessagesPage.this.replyDrafts.put(MessagesPage.this.draftKey(folder), charSequence == null ? "" : charSequence.toString());
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        final boolean[] zArr = {false};
        if (folder.compose) {
            EditText editTextInput2 = Ui.input(context, "To: phone or Control number");
            editTextInput2.setText(folder.smsAddress == null ? "" : folder.smsAddress);
            editTextInput2.setInputType(3);
            this.openedBox.addView(Ui.body(context, "New message to " + folderDisplayName(folder)), Ui.wrap(0, 10, 0, 0, context));
            this.openedBox.addView(editTextInput2, Ui.wrap(0, 6, 0, 0, context));
            String strReplaceAll = (folder.smsAddress == null ? "" : folder.smsAddress).replaceAll("[^0-9]", "");
            zArr[0] = strReplaceAll.length() == 5;
            if (strReplaceAll.length() == 5 || strReplaceAll.length() == 7) {
                final Button buttonSmallButton = Ui.smallButton(context, "");
                final Runnable runnable = new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda26
                    @Override // java.lang.Runnable
                    public final void run() {
                        MessagesPage.lambda$buildReplySection$33(buttonSmallButton, zArr);
                    }
                };
                runnable.run();
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda27
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MessagesPage.lambda$buildReplySection$34(zArr, runnable, view);
                    }
                });
                this.openedBox.addView(buttonSmallButton, Ui.wrap(0, 6, 0, 0, context));
            }
            editText = editTextInput2;
        } else {
            editText = null;
        }
        editTextInput.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda28
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z4) {
                MessagesPage.this.lambda$buildReplySection$35(view, z4);
            }
        });
        this.openedBox.addView(editTextInput, Ui.wrap(0, 10, 0, 0, context));
        final TextView textViewBody = Ui.body(context, "");
        textViewBody.setVisibility(8);
        Button button = Ui.button(context, "Send reply", true);
        NotificationReplyActions.Held held = reply;
        final EditText editText2 = editText;
        final boolean z4 = z2;
        final boolean z5 = z3;
        final Msg msg4 = msg2;
        final Msg msgCapture = msg; // M2: capture copy; msg is assigned in the scan loop above
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda29
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$buildReplySection$36(editTextInput, folder, editText2, textViewBody, zArr, z4, z5, msgCapture, msg4, view);
            }
        });
        this.openedBox.addView(button, Ui.wrap(0, 8, 0, 0, context));
        this.openedBox.addView(textViewBody, Ui.wrap(0, 6, 0, 0, context));
        if (z2) {
            this.openedBox.addView(Ui.body(context, "Sends from your own number via your provider account."), Ui.wrap(0, 6, 0, 0, context));
        } else if (z3 && !getContext().getPackageName().equals(defaultSmsPackage())) {
            this.openedBox.addView(Ui.body(context, "Control isn't your default texting app, so replies sent here show in this thread but may not appear in your other texting app."), Ui.wrap(0, 6, 0, 0, context));
        }
        if (z3) {
            z = false;
        } else {
            if (held != null) {
                str2 = "via notification reply";
            } else if (InstalledApps.hasSecondaryDisplay(context)) {
                str2 = "via accessibility reply — second-display workspace, minimizes after send";
            } else {
                str2 = "via accessibility reply — pop-up workspace, minimizes after send";
            }
            TextView textViewBody2 = Ui.body(context, str2);
            textViewBody2.setTextSize(11.0f);
            textViewBody2.setAlpha(0.65f);
            z = false;
            this.openedBox.addView(textViewBody2, Ui.wrap(0, 4, 0, 0, context));
            addPopupButton(context, msg2);
        }
        if (this.composeFocusPending) {
            this.composeFocusPending = z;
            editTextInput.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda30
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$buildReplySection$37(editTextInput);
                }
            });
        }
    }

    static /* synthetic */ void lambda$buildReplySection$33(Button button, boolean[] zArr) {
        String str;
        if (zArr[0]) {
            str = "Send via: Control number (tap for text)";
        } else {
            str = "Send via: text message (tap for Control)";
        }
        button.setText(str);
    }

    static /* synthetic */ void lambda$buildReplySection$34(boolean[] zArr, Runnable runnable, View view) {
        zArr[0] = !zArr[0];
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildReplySection$35(View view, boolean z) {
        this.replyComposing = z;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildReplySection$36(EditText editText, Folder folder, EditText editText2, TextView textView, boolean[] zArr, boolean z, boolean z2, Msg msg, Msg msg2, View view) {
        NotificationReplyActions.Held reply;
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        if (folder.compose && editText2 != null) {
            String strTrim2 = editText2.getText().toString().trim();
            if (strTrim2.isEmpty()) {
                showReplyStatus(textView, "Enter a number to send to.");
                editText2.requestFocus();
                return;
            }
            folder.smsAddress = strTrim2;
            if (zArr[0]) {
                sendControlNumber(folder, strTrim2, strTrim, editText, textView);
                return;
            } else {
                sendSmsReply(folder, strTrim, editText, textView);
                return;
            }
        }
        if (z) {
            sendByoReply(folder, strTrim, editText, textView);
            return;
        }
        if (z2) {
            sendSmsReply(folder, strTrim, editText, textView);
            return;
        }
        // 3.348 injected reply handler first for
        // debuggable repacks (send in place).
        String pkg348 = msg2 != null ? msg2.pkg
                : (msg != null ? msg.pkg : null);
        if (pkg348 != null
                && MessagesViews348.injectedHandlerArmed(
                        getContext(), pkg348)) {
            showReplyStatus(textView,
                    "Sending via injected handler…");
            MessagesViews348.sendInjectedReply(
                    getContext(), pkg348, folder.contact,
                    strTrim, (ok, message) -> {
                        showReplyStatus(textView, message);
                        if (ok) {
                            editText.setText("");
                            refresh();
                        }
                    });
            return;
        }
        if (msg == null) {
            reply = null;
        } else {
            reply = NotificationReplyActions.getReply(msg.notifKey);
        }
        if (reply != null) {
            sendNotifReply(folder, msg, reply, strTrim, editText, textView);
        } else {
            sendA11yReply(folder, msg2, strTrim, editText, textView);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildReplySection$37(EditText editText) {
        editText.requestFocus();
        editText.setSelection(editText.getText().length());
        InputMethodManager inputMethodManager = (InputMethodManager) getContext().getSystemService("input_method");
        if (inputMethodManager != null) {
            inputMethodManager.showSoftInput(editText, 1);
        }
        if (this.openedScroll != null) {
            this.openedScroll.fullScroll(130);
        }
    }

    private void sendControlNumber(final Folder folder, String str, final String str2, final EditText editText, final TextView textView) {
        final Context context = getContext();
        final String strReplaceAll = str.replaceAll("[^0-9]", "");
        if (strReplaceAll.length() != 5 && strReplaceAll.length() != 7) {
            showReplyStatus(textView, "Control numbers are 5 digits (old 7-digit aliases still work) — check the To field, or switch to text message.");
        } else {
            showReplyStatus(textView, "Sending to Control number " + strReplaceAll + "…");
            new Thread(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda38
                @Override // java.lang.Runnable
                public final void run() {
                    MessagesPage.this.lambda$sendControlNumber$39(context, strReplaceAll, str2, editText, textView, folder);
                }
            }, "compose-control-send").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendControlNumber$39(final Context context, final String str, final String str2, final EditText editText, final TextView textView, final Folder folder) {
        String message;
        String str3; // M2: blank finals assigned in both try and catch are illegal; capture copies below
        boolean z;
        boolean z2 = false;
        // M2: 3.294 smali has one catch-all covering core()/register() and
        // sms5Send(); jadx nested it and dropped the outer tail, leaving
        // str3/z unassigned when core/register throws. z stays true only if
        // sms5Send already returned (z2 set before building the sent string).
        try {
            RelayCore relayCoreCore = RelayClient.core(context);
            relayCoreCore.register();
            relayCoreCore.sms5Send(str, str2);
            z2 = true;
            str3 = "Sent to Control number " + str + ".";
            z = true;
        } catch (Throwable th) {
            if (th.getMessage() == null) {
                message = th.getClass().getSimpleName();
            } else {
                message = th.getMessage();
            }
            str3 = "Not sent: " + message;
            z = z2;
        }
        final String str3Capture = str3;
        final boolean zCapture = z;
        editText.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda47
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$sendControlNumber$38(textView, str3Capture, zCapture, context, str, folder, str2, editText);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendControlNumber$38(TextView textView, String str, boolean z, Context context, String str2, Folder folder, String str3, EditText editText) {
        showReplyStatus(textView, str);
        if (z) {
            SentReplies.add(context, "sms", str2, "", "Control number", folder.contact, "", str3, SentReplies.SENT, 1);
            editText.setText("");
            this.replyDrafts.remove(draftKey(folder));
            reopenSameFolder(folder);
        }
    }

    private void sendA11yReply(final Folder folder, final Msg msg, final String str, final EditText editText, final TextView textView) {
        final Context context = getContext();
        if (msg == null || msg.pkg == null) {
            showReplyStatus(textView, "No reply road for this thread.");
            return;
        }
        final String str2 = msg.pkg;
        final String str3 = (msg.appName == null || msg.appName.isEmpty()) ? str2 : msg.appName;
        final String str4 = str3;
        final Runnable runnable = new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$sendA11yReply$41(textView, str4, context, str2, folder, str, msg, editText);
            }
        };
        if (A11yReply.enabled(context, str2)) {
            runnable.run();
        } else {
            Ui.dialogBuilder(context).setTitle("Reply via accessibility?").setMessage("The notification reply for " + str3 + " has expired, so Control can send this by driving " + str3 + "'s screen. " + A11yReply.warning() + " Allow it for " + str3 + " from now on?").setPositiveButton("Allow and send", new DialogInterface.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda24
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MessagesPage.lambda$sendA11yReply$42(context, str2, runnable, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda25
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    MessagesPage.this.lambda$sendA11yReply$43(textView, str3, dialogInterface, i);
                }
            }).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendA11yReply$41(final TextView textView, String str, Context context, String str2, final Folder folder, String str3, Msg msg, final EditText editText) {
        showReplyStatus(textView, "Opening " + str + "…");
        A11yReply.reply(context, str2, str, folder.contact, str3, msg.notifKey, new A11yReply.Cb() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda4
            @Override // app.control.launcher.A11yReply.Cb
            public final void done(String str4) {
                MessagesPage.this.lambda$sendA11yReply$40(textView, editText, folder, str4);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendA11yReply$40(TextView textView, EditText editText, Folder folder, String str) {
        showReplyStatus(textView, str);
        if (str.startsWith("Sent")) {
            editText.setText("");
            this.replyDrafts.remove(draftKey(folder));
            reopenSameFolder(folder);
        }
    }

    static /* synthetic */ void lambda$sendA11yReply$42(Context context, String str, Runnable runnable, DialogInterface dialogInterface, int i) {
        A11yReply.setEnabled(context, str, true);
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendA11yReply$43(TextView textView, String str, DialogInterface dialogInterface, int i) {
        showReplyStatus(textView, "Not sent — accessibility reply not allowed for " + str + ". Draft kept.");
    }

    private void addPopupButton(final Context context, Msg msg) {
        if (msg == null || msg.pkg == null) {
            return;
        }
        final String str = (msg.appName == null || msg.appName.isEmpty()) ? "the app" : msg.appName;
        Button button = Ui.button(context, "Open " + str + " in pop-up", false);
        final String str2 = msg.pkg;
        final String str3 = msg.notifKey;
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.lambda$addPopupButton$44(str3, context, str2, str, view);
            }
        });
        this.openedBox.addView(button, Ui.wrap(0, 8, 0, 0, context));
        this.openedBox.addView(Ui.body(context, "Android won't let Control embed another app's screen inside this view, so the conversation floats over Messages in a pop-up instead."), Ui.wrap(0, 6, 0, 0, context));
    }

    static /* synthetic */ void lambda$addPopupButton$44(String str, Context context, String str2, String str3, View view) {
        boolean zLaunchWithOptions;
        String strOpenInPopup = NotificationReplyActions.openInPopup(context, NotificationReplyActions.get(str), InstalledApps.threadPopupOptions(context));
        if (strOpenInPopup == null) {
            return;
        }
        try {
            zLaunchWithOptions = InstalledApps.launchWithOptions(context, str2, InstalledApps.threadPopupOptions(context));
        } catch (Exception e) {
            zLaunchWithOptions = false;
        }
        if (!zLaunchWithOptions) {
            Toast.makeText(context, strOpenInPopup + " — opening " + str3 + " normally.", 1).show();
            InstalledApps.launch(context, str2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showReplyStatus(TextView textView, String str) {
        if (textView == null) {
            return;
        }
        textView.setText(str);
        textView.setVisibility(0);
    }

    private void sendSmsReply(Folder folder, String str, EditText editText, TextView textView) {
        Context context = getContext();
        String str2 = folder.smsAddress;
        if (str2 == null || str2.trim().isEmpty()) {
            return;
        }
        if (str2.contains(";") || str2.contains(",")) {
            showReplyStatus(textView, "This thread lists several numbers, and Control can't tell who a group reply should go to. Open your texting app for this one.");
            return;
        }
        boolean gwThread386 = false;
        if (folder != null && folder.threadDesc != null) {
            for (Msg m386 : folder.threadDesc) {
                if (SmsGateway386.KIND.equals(m386.appKey)) { gwThread386 = true; break; }
            }
        }
        if (SmsGateway386.shouldUse(context, str2, gwThread386 || SmsGateway386.isGatewayThread(context, str2))) {
            showReplyStatus(textView, "Sending via SMS gateway…");
            SmsGateway386.send(context, str2, str, result -> {
                showReplyStatus(textView, result);
                if (result != null && result.startsWith("Sending")) {
                    editText.setText("");
                    this.replyDrafts.remove(draftKey(folder));
                    reopenSameFolder(folder);
                }
            });
            return;
        }
        if (!sendSmsAllowed()) {
            showReplyStatus(textView, "Control needs SMS permission to send this reply as a text. Allow it, then tap Send reply again — your draft is kept.");
            if (context instanceof Activity) {
                ((Activity) context).requestPermissions(new String[]{"android.permission.SEND_SMS"}, 78);
                return;
            }
            return;
        }
        dispatchSms(folder, str2, str);
        editText.setText("");
        this.replyDrafts.remove(draftKey(folder));
        reopenSameFolder(folder);
    }

    private void dispatchSms(Folder folder, String str, String str2) {
        ArrayList<String> arrayList;
        Context context = getContext();
        SmsManager smsManager = SmsManager.getDefault();
        ArrayList<String> arrayListDivideMessage = smsManager.divideMessage(str2);
        if (arrayListDivideMessage == null || arrayListDivideMessage.isEmpty()) {
            ArrayList<String> arrayList2 = new ArrayList<>();
            arrayList2.add(str2);
            arrayList = arrayList2;
        } else {
            arrayList = arrayListDivideMessage;
        }
        SentReplies.Entry entryAdd = SentReplies.add(context, "sms", str, "", "Text messages", folder == null ? str : folder.contact, "", str2, SentReplies.PENDING, arrayList.size());
        try {
            ArrayList<PendingIntent> arrayList3 = new ArrayList<>();
            for (int i = 0; i < arrayList.size(); i++) {
                Intent intent = new Intent(context, (Class<?>) SmsSentReceiver.class);
                intent.setAction(SmsSentReceiver.ACTION);
                intent.putExtra(SmsSentReceiver.EXTRA_ID, entryAdd.id);
                arrayList3.add(PendingIntent.getBroadcast(context, (((int) (entryAdd.id % 100000)) * 10) + i, intent, 201326592));
            }
            if (arrayList.size() == 1) {
                smsManager.sendTextMessage(str, null, str2, arrayList3.get(0), null);
            } else {
                smsManager.sendMultipartTextMessage(str, null, arrayList, arrayList3, null);
            }
        } catch (Exception e) {
            SentReplies.setState(context, entryAdd.id, SentReplies.FAILED, e instanceof SecurityException ? "SMS permission not granted" : "Send failed: " + e.getClass().getSimpleName());
        }
    }

    private void sendNotifReply(Folder folder, Msg msg, NotificationReplyActions.Held held, String str, EditText editText, TextView textView) {
        Context context = getContext();
        String strSend = NotificationReplyActions.send(context, held, str);
        SentReplies.Entry entryAdd = SentReplies.add(context, "notif", "", msg == null ? "" : msg.pkg, msg == null ? "" : msg.appName, folder.contact, msg == null ? "" : msg.notifKey, str, strSend == null ? SentReplies.SENT : SentReplies.FAILED, 0);
        if (strSend != null) {
            SentReplies.setState(context, entryAdd.id, SentReplies.FAILED, strSend);
            showReplyStatus(textView, strSend + ". Your draft is kept — open the app to reply there.");
            reopenSameFolder(folder);
        } else {
            editText.setText("");
            this.replyDrafts.remove(draftKey(folder));
            reopenSameFolder(folder);
        }
    }

    private void retryLocalReply(Msg msg) {
        SentReplies.Entry next;
        String strSend;
        Context context = getContext();
        Iterator<SentReplies.Entry> it = SentReplies.list(context).iterator();
        do {
            if (!it.hasNext()) {
                next = null;
                break;
            }
            next = it.next();
        } while (next.id != msg.localId);
        if (next == null) {
            return;
        }
        Folder folder = this.openedFolder;
        if ("sms".equals(next.kind)) {
            if (!sendSmsAllowed()) {
                Toast.makeText(context, "Control needs SMS permission to send this reply.", 1).show();
                if (context instanceof Activity) {
                    ((Activity) context).requestPermissions(new String[]{"android.permission.SEND_SMS"}, 78);
                    return;
                }
                return;
            }
            SentReplies.setState(context, next.id, SentReplies.FAILED, "Retried below");
            dispatchSms(folder, next.address, next.body);
        } else {
            NotificationReplyActions.Held reply = NotificationReplyActions.getReply(next.notifKey);
            if (reply == null) {
                strSend = "Reply action expired — the notification is gone";
            } else {
                strSend = NotificationReplyActions.send(context, reply, next.body);
            }
            if (strSend == null) {
                SentReplies.setState(context, next.id, SentReplies.SENT, "");
            } else {
                SentReplies.setState(context, next.id, SentReplies.FAILED, strSend);
                Toast.makeText(context, strSend, 1).show();
            }
        }
        if (folder != null) {
            reopenSameFolder(folder);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void reopenSameFolder(Folder folder) {
        final String str = folder.smsAddress;
        final String str2 = folder.byoAddress;
        final String str3 = folder.contact;
        lambda$refreshThen$16(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                MessagesPage.this.lambda$reopenSameFolder$46(str2, str, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reopenSameFolder$46(String str, String str2, String str3) {
        boolean zEquals;
        for (Folder folder : this.allFolders) {
            if (str != null) {
                zEquals = str.equals(folder.byoAddress);
            } else if (str2 != null) {
                zEquals = str2.equals(folder.smsAddress);
            } else {
                zEquals = (str3 == null || !str3.equals(folder.contact) || folder.chatFolder) ? false : true;
            }
            if (zEquals) {
                lambda$showThreadOptions$10(folder);
                if (this.openedScroll != null) {
                    this.openedScroll.post(new Runnable() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda49
                        @Override // java.lang.Runnable
                        public final void run() {
                            MessagesPage.this.lambda$reopenSameFolder$45();
                        }
                    });
                    return;
                }
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reopenSameFolder$45() {
        if (this.folderOpen) {
            this.openedScroll.fullScroll(130);
        }
    }

    private List<Msg> readSentReplies(List<Msg> list) {
        boolean z;
        ArrayList arrayList = new ArrayList();
        HashMap map = new HashMap();
        for (Msg msg : list) {
            if (msg.mine && msg.address != null && msg.body != null) {
                ((List) map.computeIfAbsent(msg.address + StringUtils.LF + msg.body, new Function() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda6
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return MessagesPage.lambda$readSentReplies$47((String) obj);
                    }
                })).add(Long.valueOf(msg.time));
            }
        }
        for (SentReplies.Entry entry : SentReplies.list(getContext())) {
            if ("sms".equals(entry.kind)) {
                List list2 = (List) map.get(entry.address + StringUtils.LF + entry.body);
                if (list2 != null) {
                    Iterator it = list2.iterator();
                    while (true) {
                        if (!it.hasNext()) {
                            z = false;
                            break;
                        }
                        if (Math.abs(((Long) it.next()).longValue() - entry.time) < WatchdogPolicy.PING_INTERVAL_MS) {
                            z = true;
                            break;
                        }
                    }
                } else {
                    z = false;
                    break;
                }
                if (z) {
                }
            }
            Msg msg2 = new Msg();
            msg2.time = entry.time;
            msg2.mine = true;
            msg2.body = entry.body;
            msg2.localId = entry.id;
            msg2.sendState = SentReplies.effectiveState(entry);
            msg2.sendError = SentReplies.effectiveError(entry);
            if ("sms".equals(entry.kind)) {
                msg2.appKey = "sms";
                msg2.appName = "Text messages";
                msg2.address = entry.address;
                msg2.contact = entry.address;
            } else {
                msg2.appKey = entry.pkg;
                msg2.appName = entry.appName;
                msg2.pkg = entry.pkg;
                msg2.notifKey = entry.notifKey;
                msg2.contact = entry.contact;
                msg2.category = "msg";
            }
            arrayList.add(msg2);
        }
        return arrayList;
    }

    static /* synthetic */ List lambda$readSentReplies$47(String str) {
        return new ArrayList();
    }

    private void renderOpenedFolder() {
        String strFolderDisplayName;
        String str;
        String str2;
        if (this.openedBox == null) {
            return;
        }
        stopArchiveWatcher();
        this.openedCards.clear();
        this.inViewSince.clear();
        this.openedBox.removeAllViews();
        if (!this.folderOpen || this.openedFolder == null) {
            if (this.openedScroll != null) {
                this.openedScroll.setVisibility(8);
                return;
            }
            return;
        }
        final Context context = getContext();
        final Folder folder = this.openedFolder;
        LinearLayout linearLayoutRow = Ui.row(context);
        linearLayoutRow.setGravity(16);
        TextView textViewText = Ui.text(context, folderDisplayName(folder), 20.0f, Ui.TEXT);
        boolean z = true;
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutRow.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        for (AppIcon appIcon : folder.apps) {
            ImageView imageView = new ImageView(context);
            imageView.setImageDrawable(InstalledApps.iconFor(context, appIcon.pkg));
            int iDp = Ui.dp(context, 28.0f);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
            layoutParams.setMargins(Ui.dp(context, 6.0f), 0, 0, 0);
            linearLayoutRow.addView(imageView, layoutParams);
        }
        if (!isUtility(folder)) {
            TextView textViewText2 = Ui.text(context, folder.starred ? "★" : "☆", 26.0f, folder.starred ? Ui.ACCENT : Ui.DIM);
            textViewText2.setGravity(17);
            if (folder.starred) {
                str2 = "Starred — tap to unstar";
            } else {
                str2 = "Not starred — tap to star";
            }
            textViewText2.setContentDescription(str2);
            int iDp2 = Ui.dp(context, 48.0f);
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(iDp2, iDp2);
            layoutParams2.setMargins(Ui.dp(context, 6.0f), 0, 0, 0);
            textViewText2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda51
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MessagesPage.this.lambda$renderOpenedFolder$48(folder, view);
                }
            });
            linearLayoutRow.addView(textViewText2, layoutParams2);
        }
        this.openedBox.addView(linearLayoutRow);
        String str3 = " · ";
        this.openedCountView = Ui.body(context, openedAppsText(folder) + " · " + folder.threadDesc.size() + " messages");
        this.openedBox.addView(this.openedCountView);
        if (!folder.permissionFolder && folder.archivedFolder) {
            Button button = Ui.button(context, "Restore archived messages", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda52
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MessagesPage.this.lambda$renderOpenedFolder$49(context, view);
                }
            });
            this.openedBox.addView(button, Ui.wrap(0, 8, 0, 0, context));
        }
        if (folder.permissionFolder) {
            this.openedBox.addView(Ui.body(context, "Text messages need SMS access before they can appear as folders."));
            Button button2 = Ui.button(context, "Allow SMS access", true);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda53
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    MessagesPage.this.lambda$renderOpenedFolder$50(view);
                }
            });
            this.openedBox.addView(button2, Ui.wrap(0, 10, 0, 0, context));
        } else {
            ArrayList<Msg> arrayList = new ArrayList<>(folder.threadDesc);
            arrayList.sort(new Comparator() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda54
                @Override // java.util.Comparator
                public final int compare(Object obj, Object obj2) {
                    return Long.compare(((MessagesPage.Msg) obj).time, ((MessagesPage.Msg) obj2).time);
                }
            });
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("MMM d, h:mm a", Locale.US);
            int iDp3 = Ui.dp(context, 12.0f);
            int iMax = Math.max(0, arrayList.size() - this.openedRenderLimit);
            if (iMax > 0) {
                Button buttonSmallButton = Ui.smallButton(context, "Show earlier messages (" + iMax + " more)");
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda55
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        MessagesPage.this.lambda$renderOpenedFolder$52(view);
                    }
                });
                this.openedBox.addView(buttonSmallButton, Ui.wrap(0, 6, 0, 0, context));
            }
            for (final Msg msg : arrayList.subList(iMax, arrayList.size())) {
                LinearLayout linearLayoutCard = Ui.card(context);
                linearLayoutCard.setPadding(iDp3, iDp3, iDp3, iDp3);
                if (msg.mine) {
                    strFolderDisplayName = "You";
                } else if (msg.contact == null || msg.contact.isEmpty()) {
                    strFolderDisplayName = folderDisplayName(folder);
                } else {
                    strFolderDisplayName = msg.contact;
                }
                int i = iDp3;
                TextView textViewText3 = Ui.text(context, strFolderDisplayName + str3 + msg.appName + str3 + simpleDateFormat.format(new Date(msg.time)), 12.0f, Ui.DIM);
                textViewText3.setSingleLine(z);
                textViewText3.setEllipsize(TextUtils.TruncateAt.END);
                linearLayoutCard.addView(textViewText3);
                String str4 = "";
                linearLayoutCard.addView(Ui.text(context, msg.body == null ? "" : msg.body, 15.0f, Ui.TEXT), Ui.wrap(0, 4, 0, 0, context));
                String str5 = str3;
                if (SmsGateway386.KIND.equals(msg.appKey) && msg.gatewayStatus387 != null && !msg.gatewayStatus387.isEmpty() && (msg.mine || msg.gatewayStatus387.contains("—") || msg.gatewayStatus387.contains("route"))) {
                    String gw386 = msg.gatewayStatus387;
                    linearLayoutCard.addView(Ui.text(context, gw386, 12.0f, "failed".equals(msg.sendState) ? Ui.ACCENT : Ui.DIM), Ui.wrap(0, 4, 0, 0, context));
                }
                if (msg.localId != 0 && msg.sendState != null) {
                    if (SentReplies.PENDING.equals(msg.sendState)) {
                        str = "Sending…";
                    } else if (SentReplies.SENT.equals(msg.sendState)) {
                        str = "Sent";
                    } else {
                        if (msg.sendError != null && !msg.sendError.isEmpty()) {
                            str4 = " — " + msg.sendError;
                        }
                        str = "Not sent" + str4;
                    }
                    linearLayoutCard.addView(Ui.text(context, str, 12.0f, SentReplies.FAILED.equals(msg.sendState) ? Ui.ACCENT : Ui.DIM), Ui.wrap(0, 4, 0, 0, context));
                    if (SentReplies.FAILED.equals(msg.sendState)) {
                        Button buttonSmallButton2 = Ui.smallButton(context, "Retry send");
                        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda56
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                MessagesPage.this.lambda$renderOpenedFolder$53(msg, view);
                            }
                        });
                        linearLayoutCard.addView(buttonSmallButton2, Ui.wrap(0, 6, 0, 0, context));
                    }
                }
                if (msg.pkg != null && msg.localId == 0) {
                    linearLayoutCard.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda57
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            InstalledApps.launch(context, msg.pkg);
                        }
                    });
                }
                this.openedBox.addView(linearLayoutCard, Ui.wrap(0, 6, 0, 0, context));
                this.openedCards.add(new CardRef(msg, linearLayoutCard));
                iDp3 = i;
                z = true;
                str3 = str5;
            }
            buildReplySection(context, folder, arrayList);
            for (final AppIcon appIcon2 : folder.apps) {
                if (appIcon2.pkg != null && !appIcon2.pkg.equals(defaultSmsPackage())) {
                    Button button3 = Ui.button(context, "Open " + appIcon2.name, false);
                    button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda58
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            InstalledApps.launch(context, appIcon2.pkg);
                        }
                    });
                    this.openedBox.addView(button3, Ui.wrap(0, 8, 0, 0, context));
                }
            }
        }
        Button buttonSmallButton3 = Ui.smallButton(context, "Refresh");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda59
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$renderOpenedFolder$56(view);
            }
        });
        this.openedBox.addView(buttonSmallButton3, Ui.wrap(0, 10, 0, 0, context));
        Button buttonSmallButton4 = Ui.smallButton(context, "Close folder");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda60
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                MessagesPage.this.lambda$renderOpenedFolder$57(view);
            }
        });
        this.openedBox.addView(buttonSmallButton4, Ui.wrap(0, 8, 0, 0, context));
        startArchiveWatcher();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$48(Folder folder, View view) {
        setConversationStarred(folder, !folder.starred);
        rebuildStack();
        renderOpenedFolder();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$49(Context context, View view) {
        saveArchivedKeys(new HashSet());
        Toast.makeText(context, "Archived messages restored", 0).show();
        closeFolder();
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$50(View view) {
        if (getContext() instanceof Activity) {
            ((Activity) getContext()).requestPermissions(new String[]{"android.permission.READ_SMS"}, 77);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$52(View view) {
        this.openedRenderLimit += Voicemail.MAX_SECONDS;
        renderOpenedFolder();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$53(Msg msg, View view) {
        retryLocalReply(msg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$56(View view) {
        refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderOpenedFolder$57(View view) {
        closeFolder();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class AppIcon {
        final String name;
        final String pkg;

        AppIcon(String str, String str2) {
            this.pkg = str;
            this.name = str2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static class Folder {
        List<AppIcon> apps;
        int archivedChatCount;
        boolean archivedFolder;
        String byoAddress;
        String chatChannelId;
        boolean chatFolder;
        String chatKey;
        String chatKind;
        String chatPeerPub;
        boolean compose;
        String contact;
        Msg latest;
        boolean permissionFolder;
        String searchText;
        String smsAddress;
        String snippet;
        long sortTime;
        boolean starred;
        List<Msg> threadDesc;
        String timeText;

        private Folder() {
            this.searchText = "";
            this.threadDesc = new ArrayList();
            this.apps = new ArrayList();
        }
    }

    private String snippet(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.replace('\n', ' ').trim();
        if (strTrim.length() <= 90) {
            return strTrim;
        }
        return strTrim.substring(0, 90) + "…";
    }

    private List<Msg> readByoSms() {
        ArrayList arrayList = new ArrayList();
        for (ByoSms.Entry entry : ByoSms.entries(getContext())) {
            Msg msg = new Msg();
            msg.appKey = "byo-sms";
            msg.appName = "Your number";
            msg.byo = true;
            msg.address = entry.mine ? entry.to : entry.from;
            msg.contact = msg.address;
            msg.body = entry.body;
            msg.time = entry.time;
            msg.mine = entry.mine;
            arrayList.add(msg);
        }
        return arrayList;
    }

    private void sendByoReply(final Folder folder, String str, final EditText editText, final TextView textView) {
        showReplyStatus(textView, "Sending from your number…");
        ByoSms.send(getContext(), folder.byoAddress, str, new ByoSms.Cb<String>() { // from class: app.control.launcher.MessagesPage.10
            @Override // app.control.launcher.ByoSms.Cb
            public void ok(String str2) {
                editText.setText("");
                MessagesPage.this.replyDrafts.remove(MessagesPage.this.draftKey(folder));
                MessagesPage.this.reopenSameFolder(folder);
            }

            @Override // app.control.launcher.ByoSms.Cb
            public void err(String str2) {
                MessagesPage.this.showReplyStatus(textView, str2 + " Your draft is kept.");
            }
        });
    }

    private void dedupeNotificationVsSms(List<Msg> list) {
        final HashMap map = new HashMap();
        for (Msg msg : list) {
            if ("sms".equals(msg.appKey) && msg.body != null) {
                ((List) map.computeIfAbsent(msg.body.trim(), new Function() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda21
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return MessagesPage.lambda$dedupeNotificationVsSms$58((String) obj);
                    }
                })).add(Long.valueOf(msg.time));
            }
        }
        if (map.isEmpty()) {
            return;
        }
        list.removeIf(new Predicate() { // from class: app.control.launcher.MessagesPage$$ExternalSyntheticLambda22
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return MessagesPage.lambda$dedupeNotificationVsSms$59(map, (MessagesPage.Msg) obj);
            }
        });
    }

    static /* synthetic */ List lambda$dedupeNotificationVsSms$58(String str) {
        return new ArrayList();
    }

    static /* synthetic */ boolean lambda$dedupeNotificationVsSms$59(Map map, Msg msg) {
        List list;
        if (msg.pkg == null || msg.body == null || (list = (List) map.get(msg.body.trim())) == null) {
            return false;
        }
        Iterator it = list.iterator();
        while (it.hasNext()) {
            if (Math.abs(((Long) it.next()).longValue() - msg.time) < 180000) {
                return true;
            }
        }
        return false;
    }

    private Cursor queryCapped(Uri uri, String[] strArr, String str, int i) {
        try {
            Bundle bundle = new Bundle();
            bundle.putString("android:query-arg-sql-sort-order", str);
            bundle.putInt("android:query-arg-limit", i);
            Cursor cursorQuery = getContext().getContentResolver().query(uri, strArr, bundle, null);
            if (cursorQuery != null) {
                return cursorQuery;
            }
        } catch (Exception e) {
        }
        return getContext().getContentResolver().query(uri, strArr, null, null, str);
    }

    private List<Msg> readRelayNumberMessages() {
        String str;
        ArrayList arrayList = new ArrayList();
        for (MmscIms.Stored stored : MmscIms.storedMessages(getContext())) {
            Msg msg = new Msg();
            msg.appKey = stored.kind;
            if ("ims".equals(stored.kind)) {
                str = "SIP message";
            } else if (SmsGateway386.KIND.equals(stored.kind)) {
                // 3.386 thread-as-SMS: normal
                // text thread from the texter
                // number, merged by contact with
                // carrier SMS; status in thread.
                str = "Text messages";
            } else {
                str = "mmsc".equals(stored.kind) ? "Control MMS" : "Control SMS";
            }
            msg.appName = str;
            msg.contact = (stored.from == null || stored.from.isEmpty()) ? msg.appName : stored.from;
            msg.body = stored.body;
            msg.time = stored.time;
            if (SmsGateway386.KIND.equals(stored.kind)) {
                msg.address = stored.from;
                msg.mine = stored.mine;
                msg.sendState = stored.status;
                msg.sendError = stored.error;
                msg.gatewayStatus387 = SmsGateway386.bubbleStatus(stored);
            }
            arrayList.add(msg);
        }
        return arrayList;
    }

    private List<Msg> readMms() {
        String string;
        ArrayList arrayList = new ArrayList();
        try {
            Cursor cursorQueryCapped = queryCapped(Telephony.Mms.CONTENT_URI, new String[]{"_id", "sub", FinderChrome.SORT_DATE, "msg_box"}, "date DESC", 100);
            if (cursorQueryCapped != null) {
                while (cursorQueryCapped.moveToNext() && arrayList.size() < 100) {
                    try {
                        Msg msg = new Msg();
                        msg.appKey = "mms";
                        msg.appName = "Picture messages";
                        msg.contact = "MMS";
                        boolean z = true;
                        if (cursorQueryCapped.getString(1) != null) {
                            string = cursorQueryCapped.getString(1);
                        } else {
                            string = "Picture/group message";
                        }
                        msg.body = string;
                        msg.time = cursorQueryCapped.getLong(2) * 1000;
                        if (cursorQueryCapped.getInt(3) != 2) {
                            z = false;
                        }
                        msg.mine = z;
                        arrayList.add(msg);
                    } catch (Throwable th) {
                        if (cursorQueryCapped != null) {
                            try {
                                cursorQueryCapped.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                        }
                        throw th;
                    }
                }
                if (cursorQueryCapped != null) {
                    cursorQueryCapped.close();
                }
            } else {
                if (cursorQueryCapped != null) {
                    cursorQueryCapped.close();
                }
                return arrayList;
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private List<Msg> readSms() {
        ArrayList arrayList = new ArrayList();
        try {
            Cursor cursorQueryCapped = queryCapped(Telephony.Sms.CONTENT_URI, new String[]{"address", SceneStats.EL_BODY, FinderChrome.SORT_DATE, FinderChrome.SORT_TYPE}, "date DESC", 200);
            if (cursorQueryCapped != null) {
                while (cursorQueryCapped.moveToNext() && arrayList.size() < 200) {
                    try {
                        Msg msg = new Msg();
                        msg.appKey = "sms";
                        msg.appName = "Text messages";
                        boolean z = false;
                        msg.address = cursorQueryCapped.getString(0);
                        msg.contact = msg.address == null ? "" : msg.address;
                        msg.body = cursorQueryCapped.getString(1);
                        msg.time = cursorQueryCapped.getLong(2);
                        if (cursorQueryCapped.getInt(3) == 2) {
                            z = true;
                        }
                        msg.mine = z;
                        arrayList.add(msg);
                    } catch (Throwable th) {
                        if (cursorQueryCapped != null) {
                            try {
                                cursorQueryCapped.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                        }
                        throw th;
                    }
                }
                if (cursorQueryCapped != null) {
                    cursorQueryCapped.close();
                }
            } else {
                if (cursorQueryCapped != null) {
                    cursorQueryCapped.close();
                }
                return arrayList;
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private List<Msg> readNotifications() {
        ArrayList arrayList = new ArrayList();
        for (NotificationFeedStore.Entry entry : NotificationFeedStore.list(getContext())) {
            if (("msg".equals(entry.category) || "email".equals(entry.category)) || isMessagePkg(entry.pkg)) {
                if ((entry.title != null && !entry.title.isEmpty()) || (entry.text != null && !entry.text.isEmpty())) {
                    Msg msg = new Msg();
                    msg.time = entry.time;
                    msg.appKey = entry.pkg;
                    msg.appName = (entry.f11app == null || entry.f11app.isEmpty()) ? entry.pkg : entry.f11app;
                    msg.contact = (entry.title == null || entry.title.isEmpty()) ? msg.appName : entry.title;
                    msg.body = entry.text == null ? "" : entry.text;
                    msg.pkg = entry.pkg;
                    msg.notifKey = entry.key;
                    msg.category = entry.category;
                    msg.hasReply = entry.hasReply;
                    arrayList.add(msg);
                }
            }
        }
        return arrayList;
    }

    private boolean isMessagePkg(String str) {
        if (str == null) {
            return false;
        }
        for (String str2 : MSG_PKGS) {
            if (str2.equals(str)) {
                return true;
            }
        }
        return false;
    }
}
