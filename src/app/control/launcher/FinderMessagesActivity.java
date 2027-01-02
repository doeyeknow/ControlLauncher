/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Rect;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import org.apache.commons.lang3.StringUtils;

public class FinderMessagesActivity extends ThemedActivity {
    public static final String EXTRA_OPEN_ADDRESS = "openThreadAddress";
    public static final String EXTRA_OPEN_NAME = "openThreadName";
    public static final String EXTRA_OPEN_SOURCE = "openThreadSource";
    private static final String SURFACE = "messages_finder";
    private Button addPeopleButton;
    private Button archiveToggle;
    private boolean archivedMode;
    private LinearLayout attachChipRow;
    private Uri attachmentUri;
    private Button backButton;
    private LinearLayout columnBody;
    private HorizontalScrollView columnScroll;
    private EditText composeInput;
    private LinearLayout composeRow;
    private Button deleteButton;
    private LinearLayout mainBody;
    private ScrollView mainScroll;
    private Msg openMsg;
    private Thread openThread;
    private LinearLayout pathBar;
    private LinearLayout readerPane;
    private boolean resumed;
    private LinearLayout segmentedHolder;
    private LinearLayout sidebar;
    private LinearLayout sidebarBody;
    private FrameLayout stage;
    private Button starButton;
    private TextView statusLabel;
    private TextView titleLabel;
    private Button unarchiveButton;
    private LinearLayout undoBar;
    private TextView undoLabel;
    private boolean zoomed;
    private List<Thread> threads = new ArrayList();
    private String mode = FinderChrome.VIEW_ICON;
    private String query = "";
    private boolean sidebarShown = true;
    private String attachmentName = "";
    private String lastBubbleScrollKey = "";
    private String pendingComposeRecipient = "";
    private String pendingComposeName = "";
    private String pendingComposeBody = "";
    private String pendingOpenName = "";
    private String pendingOpenAddress = "";
    private String pendingOpenSource = "";
    private final Handler archiveHandler = new Handler(Looper.getMainLooper());
    private final List<View> bubbleViews = new ArrayList();
    private final Map<String, Long> bubbleSeenSince = new LinkedHashMap();
    private final List<String> lastArchivedKeys = new ArrayList();
    private final Runnable archiveCheck = new Runnable() { // from class: app.control.launcher.FinderMessagesActivity.1
        @Override // java.lang.Runnable
        public void run() {
            FinderMessagesActivity.this.checkSeenBubbles();
            FinderMessagesActivity.this.archiveHandler.postDelayed(this, 250L);
        }
    };
    private final Runnable hideUndo = new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda4
        @Override // java.lang.Runnable
        public final void run() {
            FinderMessagesActivity.this.lambda$new$0();
        }
    };

    private void confirmDelete() {
        Thread thread = this.openThread;
        if (thread == null) {
            return;
        }
        deleteThread(thread);
    }

    public static Intent intent(Context context) {
        return new Intent(context, (Class<?>) FinderMessagesActivity.class);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Msg {
        String archiveKey;
        boolean archived;
        String body;
        boolean mine;
        String notifKey;
        String source;
        long time;

        private Msg() {
            this.body = "";
            this.source = "";
            this.archiveKey = "";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Thread {
        String byoAddress;
        String key;
        final List<Msg> msgs;
        String name;
        final List<String> participantNames;
        final List<String> participantNumbers;
        String pkg;
        String relayKind;
        String relayTo;
        String smsAddress;
        String source;

        private Thread() {
            this.name = "";
            this.source = "";
            this.participantNames = new ArrayList();
            this.participantNumbers = new ArrayList();
            this.msgs = new ArrayList();
        }

        boolean group() {
            return this.participantNumbers.size() > 1;
        }

        long latest() {
            if (this.msgs.isEmpty()) {
                return 0L;
            }
            return this.msgs.get(this.msgs.size() - 1).time;
        }

        String snippet() {
            Msg msg = null;
            for (Msg msg2 : this.msgs) {
                if (!msg2.archived) {
                    msg = msg2;
                }
            }
            if (msg == null && !this.msgs.isEmpty()) {
                msg = this.msgs.get(this.msgs.size() - 1);
            }
            if (msg == null) {
                return "";
            }
            String strTrim = msg.body.replace('\n', ' ').trim();
            if (strTrim.length() <= 70) {
                return strTrim;
            }
            return strTrim.substring(0, 70) + "…";
        }

        int activeCount() {
            Iterator<Msg> it = this.msgs.iterator();
            int i = 0;
            while (it.hasNext()) {
                if (!it.next().archived) {
                    i++;
                }
            }
            return i;
        }

        int archivedCount() {
            Iterator<Msg> it = this.msgs.iterator();
            int i = 0;
            while (it.hasNext()) {
                if (it.next().archived) {
                    i++;
                }
            }
            return i;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        if (this.undoBar != null) {
            this.undoBar.setVisibility(8);
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.mode = FinderChrome.viewMode(this, SURFACE, FinderChrome.VIEW_ICON);
        this.sidebarShown = Prefs.get(this).getBoolean("finder_messages_sidebar", true);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f), Ui.dp(this, 8.0f));
        linearLayout.addView(FinderChrome.trafficLights(this, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda46
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.finish();
            }
        }, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda53
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$onCreate$1();
            }
        }, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda54
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$onCreate$2();
            }
        }));
        this.backButton = FinderChrome.toolbarButton(this, "‹", "Back");
        this.backButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda55
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayout.addView(this.backButton);
        Button button = FinderChrome.toolbarButton(this, "◧", "Toggle sidebar");
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda56
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayout.addView(button);
        this.titleLabel = Ui.text(this, "Messages", 16.0f, Ui.TEXT);
        this.titleLabel.setTypeface(Ui.typeface(this, 1));
        this.titleLabel.setSingleLine(true);
        this.titleLabel.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(this.titleLabel, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.starButton = FinderChrome.toolbarButton(this, "☆", "Star conversation");
        this.starButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda57
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayout.addView(this.starButton);
        this.deleteButton = FinderChrome.toolbarButton(this, "🗑", "Delete conversation");
        this.deleteButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda58
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayout.addView(this.deleteButton);
        this.addPeopleButton = FinderChrome.toolbarButton(this, "＋👤", "Add people to conversation");
        this.addPeopleButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda59
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayout.addView(this.addPeopleButton);
        this.unarchiveButton = FinderChrome.toolbarButton(this, "↩ Unarchive", "Restore this thread's archived messages");
        this.unarchiveButton.setTextSize(13.0f);
        this.unarchiveButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda60
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayout.addView(this.unarchiveButton);
        this.segmentedHolder = new LinearLayout(this);
        linearLayout.addView(this.segmentedHolder);
        linearLayoutColumn.addView(linearLayout);
        linearLayoutColumn.addView(hairline());
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 4.0f), Ui.dp(this, 12.0f), Ui.dp(this, 8.0f));
        Button button2 = FinderChrome.toolbarButton(this, "Stack view", "Open the Messages folder stack");
        button2.setTextSize(13.0f);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda61
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$9(view);
            }
        });
        linearLayout2.addView(button2);
        Button button3 = FinderChrome.toolbarButton(this, "⇅ Sort", "Sort and group");
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda47
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$10(view);
            }
        });
        linearLayout2.addView(button3);
        Button compose348 = FinderChrome.toolbarButton(
                this, "\u270e New", "Compose a new message");
        compose348.setTextSize(13.0f);
        compose348.setOnClickListener(v ->
                MessagesViews348.showCompose(this, null,
                        () -> loadThreads()));
        linearLayout2.addView(compose348);
        CleanupEntry.addButton(this, linearLayout2);
        if (!Prefs.get(this).getBoolean("finder_archive_defaulted", false)) {
            Prefs.get(this).edit().putBoolean("finder_archive_defaulted", true).putBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, true).apply();
        }
        this.archiveToggle = FinderChrome.toolbarButton(this, "", "Auto-archive messages seen for 5 seconds (starred exempt)");
        this.archiveToggle.setTextSize(13.0f);
        this.archiveToggle.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda48
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$11(view);
            }
        });
        linearLayout2.addView(this.archiveToggle);
        EditText editTextInput = Ui.input(this, "🔍 Search");
        editTextInput.setTextSize(14.0f);
        editTextInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.FinderMessagesActivity.2
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                FinderMessagesActivity.this.query = charSequence == null ? "" : charSequence.toString().trim().toLowerCase(Locale.US);
                FinderMessagesActivity.this.render();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        linearLayout2.addView(editTextInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutColumn.addView(linearLayout2);
        linearLayoutColumn.addView(hairline());
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        this.sidebar = new LinearLayout(this);
        this.sidebar.setOrientation(1);
        this.sidebar.setBackgroundColor(FinderChrome.sidebarColor());
        ScrollView scrollView = new ScrollView(this);
        this.sidebarBody = new LinearLayout(this);
        this.sidebarBody.setOrientation(1);
        this.sidebarBody.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f));
        scrollView.addView(this.sidebarBody);
        this.sidebar.addView(scrollView, new LinearLayout.LayoutParams(-1, -1));
        this.sidebar.setVisibility(this.sidebarShown ? 0 : 8);
        linearLayout3.addView(this.sidebar, new LinearLayout.LayoutParams(Ui.dp(this, 148.0f), -1));
        linearLayout3.addView(vHairline());
        this.stage = new FrameLayout(this);
        this.stage.setBackgroundColor(Ui.BG);
        this.mainScroll = new ScrollView(this);
        this.mainBody = new LinearLayout(this);
        this.mainBody.setOrientation(1);
        this.mainBody.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f));
        this.mainScroll.addView(this.mainBody);
        this.stage.addView(this.mainScroll, new FrameLayout.LayoutParams(-1, -1));
        this.columnScroll = new HorizontalScrollView(this);
        this.columnBody = new LinearLayout(this);
        this.columnBody.setOrientation(0);
        this.columnScroll.addView(this.columnBody);
        this.columnScroll.setVisibility(8);
        this.stage.addView(this.columnScroll, new FrameLayout.LayoutParams(-1, -1));
        linearLayout3.addView(this.stage, new LinearLayout.LayoutParams(0, -1, 1.0f));
        this.readerPane = new LinearLayout(this);
        this.readerPane.setOrientation(1);
        this.readerPane.setBackgroundColor(FinderChrome.sidebarColor());
        this.readerPane.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f));
        this.readerPane.setVisibility(8);
        linearLayout3.addView(vHairline());
        linearLayout3.addView(this.readerPane, new LinearLayout.LayoutParams(Ui.dp(this, 220.0f), -1));
        linearLayoutColumn.addView(linearLayout3, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.composeRow = new LinearLayout(this);
        this.composeRow.setOrientation(1);
        this.composeRow.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        this.composeRow.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        this.attachChipRow = new LinearLayout(this);
        this.attachChipRow.setOrientation(0);
        this.attachChipRow.setGravity(16);
        this.attachChipRow.setVisibility(8);
        this.composeRow.addView(this.attachChipRow);
        LinearLayout linearLayout4 = new LinearLayout(this);
        linearLayout4.setOrientation(0);
        linearLayout4.setGravity(16);
        Button button4 = FinderChrome.toolbarButton(this, "＋", "Add attachment, location, contact or emoji");
        button4.setTextSize(20.0f);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$12(view);
            }
        });
        linearLayout4.addView(button4);
        this.composeInput = Ui.input(this, "iMessage…");
        this.composeInput.setSingleLine(false);
        this.composeInput.setMaxLines(4);
        linearLayout4.addView(this.composeInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button5 = Ui.button(this, "↑", true);
        button5.setContentDescription("Send");
        button5.setTextSize(18.0f);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda50
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$13(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(this, 44.0f), Ui.dp(this, 44.0f));
        layoutParams.setMargins(Ui.dp(this, 8.0f), 0, 0, 0);
        linearLayout4.addView(button5, layoutParams);
        this.composeRow.addView(linearLayout4);
        this.composeRow.setVisibility(8);
        linearLayoutColumn.addView(hairline());
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        this.pathBar = new LinearLayout(this);
        this.pathBar.setOrientation(0);
        this.pathBar.setGravity(16);
        this.pathBar.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 5.0f), Ui.dp(this, 10.0f), Ui.dp(this, 5.0f));
        horizontalScrollView.addView(this.pathBar);
        linearLayoutColumn.addView(horizontalScrollView);
        linearLayoutColumn.addView(hairline());
        this.statusLabel = Ui.text(this, "", 12.0f, Ui.DIM);
        this.statusLabel.setGravity(17);
        this.statusLabel.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        this.statusLabel.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 5.0f), Ui.dp(this, 10.0f), Ui.dp(this, 7.0f));
        linearLayoutColumn.addView(this.statusLabel);
        this.undoBar = new LinearLayout(this);
        this.undoBar.setOrientation(0);
        this.undoBar.setGravity(16);
        this.undoBar.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        this.undoBar.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 4.0f));
        this.undoLabel = Ui.text(this, "", 13.0f, Ui.TEXT);
        this.undoBar.addView(this.undoLabel, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button button6 = FinderChrome.toolbarButton(this, "Undo", "Restore the just-archived messages");
        button6.setTextSize(13.0f);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda51
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$14(view);
            }
        });
        this.undoBar.addView(button6);
        Button button7 = FinderChrome.toolbarButton(this, "✕", "Dismiss");
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda52
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$onCreate$15(view);
            }
        });
        this.undoBar.addView(button7);
        this.undoBar.setVisibility(8);
        linearLayoutColumn.addView(this.undoBar);
        linearLayoutColumn.addView(hairline());
        linearLayoutColumn.addView(this.composeRow);
        String[] compose = MessagesActivity.parseCompose(getIntent());
        if (compose != null) {
            this.pendingComposeRecipient = compose[0];
            this.pendingComposeName = compose[1];
            this.pendingComposeBody = compose[2];
        }
        readOpenThreadExtras(getIntent());
        rebuildSegmented();
        setContentView(linearLayoutColumn);
        loadThreads();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
        moveTaskToBack(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2() {
        this.zoomed = !this.zoomed;
        try {
            if (this.zoomed) {
                getWindow().addFlags(1024);
            } else {
                getWindow().clearFlags(1024);
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        goBack();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        this.sidebarShown = !this.sidebarShown;
        Prefs.get(this).edit().putBoolean("finder_messages_sidebar", this.sidebarShown).apply();
        this.sidebar.setVisibility(this.sidebarShown ? 0 : 8);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        toggleStar();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        confirmDelete();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        addPeople();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        if (this.openThread != null) {
            unarchiveThread(this.openThread);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        Intent intent = new Intent(this, (Class<?>) MessagesActivity.class);
        intent.putExtra(MessagesActivity.EXTRA_STACK, true);
        startActivity(intent);
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        FinderChrome.showSortMenu(this, SURFACE, new FinderChrome.SortListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda34
            @Override // app.control.launcher.FinderChrome.SortListener
            public final void onSortChanged() {
                FinderMessagesActivity.this.render();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(View view) {
        String str;
        boolean zArchiveSeenOn = archiveSeenOn();
        Prefs.get(this).edit().putBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, !zArchiveSeenOn).apply();
        this.bubbleSeenSince.clear();
        if (!zArchiveSeenOn) {
            str = "Seen messages archive after 5s (starred exempt).";
        } else {
            str = "Auto-archive off.";
        }
        Toast.makeText(this, str, 0).show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12(View view) {
        showAddMenu();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$13(View view) {
        sendReply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$14(View view) {
        undoArchive();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$15(View view) {
        this.undoBar.setVisibility(8);
    }

    private View hairline() {
        View view = new View(this);
        view.setBackgroundColor(Ui.LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f))));
        return view;
    }

    private View vHairline() {
        View view = new View(this);
        view.setBackgroundColor(Ui.LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(Math.max(1, Ui.dp(this, 1.0f)), -1));
        return view;
    }

    private void rebuildSegmented() {
        this.segmentedHolder.removeAllViews();
        this.segmentedHolder.addView(FinderChrome.segmented(this, new String[][]{new String[]{FinderChrome.VIEW_ICON, "⊞"}, new String[]{FinderChrome.VIEW_LIST, "☰"}, new String[]{FinderChrome.VIEW_COLUMN, "▥"}, new String[]{FinderChrome.VIEW_GALLERY, "▦"}}, this.mode, new FinderChrome.ModeListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda7
            @Override // app.control.launcher.FinderChrome.ModeListener
            public final void onMode(String str) {
                FinderMessagesActivity.this.lambda$rebuildSegmented$16(str);
            }
        }));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rebuildSegmented$16(String str) {
        this.mode = str;
        FinderChrome.setViewMode(this, SURFACE, str);
        rebuildSegmented();
        render();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String[] compose = MessagesActivity.parseCompose(intent);
        if (compose != null) {
            this.pendingComposeRecipient = compose[0];
            this.pendingComposeName = compose[1];
            this.pendingComposeBody = compose[2];
        }
        readOpenThreadExtras(intent);
        loadThreads();
    }

    private void readOpenThreadExtras(Intent intent) {
        if (intent == null) {
            return;
        }
        String stringExtra = intent.getStringExtra(EXTRA_OPEN_NAME);
        String stringExtra2 = intent.getStringExtra(EXTRA_OPEN_ADDRESS);
        String stringExtra3 = intent.getStringExtra(EXTRA_OPEN_SOURCE);
        if (stringExtra != null) {
            this.pendingOpenName = stringExtra;
        }
        if (stringExtra2 != null) {
            this.pendingOpenAddress = stringExtra2;
        }
        if (stringExtra3 != null) {
            this.pendingOpenSource = stringExtra3;
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.resumed = true;
        this.bubbleSeenSince.clear();
        this.archiveHandler.removeCallbacks(this.archiveCheck);
        this.archiveHandler.postDelayed(this.archiveCheck, 250L);
        loadThreads();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.resumed = false;
        this.bubbleSeenSince.clear();
        this.archiveHandler.removeCallbacks(this.archiveCheck);
        super.onPause();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.openMsg != null || this.openThread != null) {
            goBack();
        } else {
            super.onBackPressed();
        }
    }

    private void goBack() {
        if (this.openMsg != null) {
            this.openMsg = null;
        } else if (this.openThread != null) {
            this.openThread = null;
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    private long imsSyncMs392;

    public void loadThreads() {
        SmsGateway386.pollQuiet(this);
        // 3.392: IMS/relay texts in every
        // view -- sync Control-number inbox
        // (IMS SIP MESSAGE included), reload
        // once when it lands.
        long now392 = System.currentTimeMillis();
        if (now392 - imsSyncMs392 > 60000) {
            imsSyncMs392 = now392;
            try {
                MmscIms.syncQuiet(this, () -> {
                    if (!isFinishing()) {
                        loadThreads();
                    }
                });
            } catch (Throwable ignored) {
            }
        }
        new java.lang.Thread(new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$loadThreads$18();
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadThreads$18() {
        final List<Thread> threads = readThreads();
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$loadThreads$17(threads);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadThreads$17(List list) {
        if (isFinishing()) {
            return;
        }
        String str = this.openThread == null ? null : this.openThread.key;
        this.threads = list;
        if (str != null) {
            this.openThread = null;
            for (Thread thread : this.threads) {
                if (str.equals(thread.key)) {
                    this.openThread = thread;
                    break;
                }
            }
        }
        if (!this.pendingComposeRecipient.isEmpty() || !this.pendingComposeName.isEmpty()) {
            openComposeThread();
        } else if (!this.pendingOpenName.isEmpty() || !this.pendingOpenAddress.isEmpty()) {
            for (Thread thread2 : this.threads) {
                boolean z = true;
                boolean z2 = !this.pendingOpenAddress.isEmpty() && (this.pendingOpenAddress.equals(thread2.smsAddress) || this.pendingOpenAddress.equals(thread2.byoAddress));
                if (this.pendingOpenName.isEmpty() || !this.pendingOpenName.equalsIgnoreCase(thread2.name) || (!this.pendingOpenSource.isEmpty() && !this.pendingOpenSource.equalsIgnoreCase(thread2.source))) {
                    z = false;
                }
                if (z2 || z) {
                    this.openThread = thread2;
                    this.openMsg = null;
                    break;
                }
            }
            this.pendingOpenName = "";
            this.pendingOpenAddress = "";
            this.pendingOpenSource = "";
        }
        render();
    }

    private void openComposeThread() {
        Thread thread;
        String str = this.pendingComposeRecipient;
        String str2 = this.pendingComposeName;
        Iterator<Thread> it = this.threads.iterator();
        while (true) {
            if (!it.hasNext()) {
                thread = null;
                break;
            }
            thread = it.next();
            if ((!str.isEmpty() && str.equals(thread.smsAddress)) || (str.isEmpty() && !str2.isEmpty() && str2.equalsIgnoreCase(thread.name))) {
                break;
            }
        }
        if (thread == null) {
            thread = new Thread();
            thread.key = "sms:" + str;
            if (str2.isEmpty()) {
                str2 = str;
            }
            thread.name = str2;
            thread.source = "Text messages";
            if (str.isEmpty()) {
                str = null;
            }
            thread.smsAddress = str;
            this.threads.add(0, thread);
        }
        this.openThread = thread;
        this.openMsg = null;
        if (!this.pendingComposeBody.isEmpty()) {
            this.composeInput.setText(this.pendingComposeBody);
        }
        this.pendingComposeRecipient = "";
        this.pendingComposeName = "";
        this.pendingComposeBody = "";
        this.composeInput.requestFocus();
    }

    private List<Thread> readThreads() {
        Thread thread;
        String str;
        Map<String, Thread> linkedHashMap = new LinkedHashMap<>();
        char c = 0;
        int i = 1;
        try {
            Cursor cursorQuery = getContentResolver().query(Telephony.Sms.CONTENT_URI, new String[]{"address", SceneStats.EL_BODY, FinderChrome.SORT_DATE, FinderChrome.SORT_TYPE}, null, null, "date DESC");
            int i2 = 0;
            while (cursorQuery != null) {
                try {
                    if (!cursorQuery.moveToNext()) {
                        break;
                    }
                    int i3 = i2 + 1;
                    if (i2 >= 300) {
                        break;
                    }
                    String string = cursorQuery.getString(0);
                    if (string != null) {
                        Thread thread2 = thread(linkedHashMap, "sms:" + string, string, "Text messages");
                        thread2.smsAddress = string;
                        Msg msg = new Msg();
                        msg.body = cursorQuery.getString(i) == null ? "" : cursorQuery.getString(i);
                        msg.time = cursorQuery.getLong(2);
                        msg.mine = cursorQuery.getInt(3) == 2;
                        msg.source = BridgeControl.ORIGIN_SMS;
                        msg.archiveKey = archiveKey(msg.time, "sms", string, string, msg.body);
                        thread2.msgs.add(msg);
                    }
                    i2 = i3;
                    i = 1;
                } catch (Throwable th) {
                    if (cursorQuery == null) {
                        throw th;
                    }
                    try {
                        cursorQuery.close();
                        throw th;
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                        throw th;
                    }
                }
            }
            if (cursorQuery != null) {
                cursorQuery.close();
            }
        } catch (Exception e) {
        }
        try {
            for (ByoSms.Entry entry : ByoSms.entries(this)) {
                String str2 = entry.mine ? entry.to : entry.from;
                Thread thread3 = thread(linkedHashMap, "byo:" + str2, str2, "Your number");
                thread3.byoAddress = str2;
                Msg msg2 = new Msg();
                msg2.body = entry.body;
                msg2.time = entry.time;
                msg2.mine = entry.mine;
                msg2.source = "Your number";
                msg2.archiveKey = archiveKey(msg2.time, "byo-sms", str2, str2, msg2.body);
                thread3.msgs.add(msg2);
            }
        } catch (Exception e2) {
        }
        try {
            for (MmscIms.Stored stored : MmscIms.storedMessages(this)) {
                String str3 = (stored.from == null || stored.from.isEmpty()) ? "Control" : stored.from;
                if ("ims".equals(stored.kind)) {
                    str = "SIP message";
                } else if (SmsGateway386.KIND.equals(stored.kind)) {
                    // 3.386 thread-as-SMS: normal
                    // text thread, sender = texter
                    // number, merged with carrier
                    // SMS for that number; thread
                    // source gateway routes replies
                    // back via sms_out.
                    str = "Text messages";
                } else {
                    str = "mmsc".equals(stored.kind) ? "Control MMS" : "Control SMS";
                }
                boolean gw386 = SmsGateway386.KIND.equals(stored.kind);
                String gwKey386 = gw386 && stored.conversation != null && stored.conversation.startsWith("sms:") ? stored.conversation : "sms:" + str3;
                Thread thread4 = thread(linkedHashMap, gw386 ? gwKey386 : "relay:" + stored.kind + ":" + str3, str3, str);
                thread4.relayKind = stored.kind;
                thread4.relayTo = str3;
                if (gw386) {
                    thread4.smsAddress = str3;
                    thread4.source = "Text messages";
                }
                Msg msg3 = new Msg();
                msg3.mine = stored.mine;
                msg3.body = stored.body;
                msg3.time = stored.time;
                msg3.source = gw386 ? SmsGateway386.bubbleStatus(stored) : str;
                long j = msg3.time;
                String str4 = stored.kind;
                if (stored.from != null && !stored.from.isEmpty()) {
                    str = stored.from;
                }
                msg3.archiveKey = archiveKey(j, str4, str, "", msg3.body);
                thread4.msgs.add(msg3);
            }
        } catch (Exception e3) {
        }
        try {
            for (NotificationFeedStore.Entry entry2 : NotificationFeedStore.list(this)) {
                if ("msg".equals(entry2.category) || "email".equals(entry2.category)) {
                    String str5 = (entry2.f11app == null || entry2.f11app.isEmpty()) ? entry2.pkg : entry2.f11app;
                    String str6 = (entry2.title == null || entry2.title.isEmpty()) ? str5 : entry2.title;
                    Thread thread5 = thread(linkedHashMap, "app:" + entry2.pkg + ":" + str6, str6, str5);
                    thread5.pkg = entry2.pkg;
                    Msg msg4 = new Msg();
                    msg4.body = entry2.text == null ? "" : entry2.text;
                    msg4.time = entry2.time;
                    msg4.source = str5;
                    msg4.notifKey = entry2.key;
                    msg4.archiveKey = archiveKey(msg4.time, entry2.pkg, str6, "", msg4.body);
                    thread5.msgs.add(msg4);
                }
            }
        } catch (Exception e4) {
        }
        try {
            Set<String> stringSet = Prefs.get(this).getStringSet("finder_group_threads", null);
            if (stringSet != null) {
                Iterator<String> it = stringSet.iterator();
                while (it.hasNext()) {
                    String[] strArrSplit = it.next().split("\t", -1);
                    if (strArrSplit.length >= 3) {
                        Thread thread6 = thread(linkedHashMap, strArrSplit[0], strArrSplit[1], "Group text");
                        for (String str7 : strArrSplit[1].split(", ")) {
                            thread6.participantNames.add(str7);
                        }
                        for (String str8 : strArrSplit[2].split(",")) {
                            if (!str8.isEmpty()) {
                                thread6.participantNumbers.add(str8);
                            }
                        }
                    }
                }
            }
            Set<String> stringSet2 = Prefs.get(this).getStringSet("finder_group_msgs", null);
            if (stringSet2 != null) {
                Iterator<String> it2 = stringSet2.iterator();
                while (it2.hasNext()) {
                    String[] strArrSplit2 = it2.next().split("\t", 3);
                    if (strArrSplit2.length >= 3 && (thread = linkedHashMap.get(strArrSplit2[c])) != null) {
                        Msg msg5 = new Msg();
                        try {
                            msg5.time = Long.parseLong(strArrSplit2[1]);
                        } catch (Exception e5) {
                        }
                        msg5.body = strArrSplit2[2];
                        msg5.mine = true;
                        msg5.source = "Group text";
                        msg5.archiveKey = "finder-group|" + strArrSplit2[c] + "|" + msg5.time + "|" + msg5.body.hashCode();
                        thread.msgs.add(msg5);
                        c = 0;
                    }
                }
            }
        } catch (Exception e6) {
        }
        Set<String> stringSet3 = Prefs.get(this).getStringSet("finder_deleted_threads", null);
        if (stringSet3 != null) {
            linkedHashMap.keySet().removeAll(stringSet3);
        }
        ArrayList<Thread> arrayList = new ArrayList(linkedHashMap.values());
        Set<String> setArchivedKeys = archivedKeys();
        for (Thread thread7 : arrayList) {
            thread7.msgs.sort(Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda0
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((FinderMessagesActivity.Msg) obj).time;
                }
            }));
            for (Msg msg6 : thread7.msgs) {
                msg6.archived = setArchivedKeys.contains(msg6.archiveKey);
            }
        }
        return arrayList;
    }

    private Thread thread(Map<String, Thread> map, String str, String str2, String str3) {
        Thread thread = map.get(str);
        if (thread == null) {
            Thread thread2 = new Thread();
            thread2.key = str;
            thread2.name = str2;
            thread2.source = str3;
            map.put(str, thread2);
            return thread2;
        }
        return thread;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:35:0x0092  */
    private List<Thread> visibleThreads() {
        Comparator comparatorComparing;
        ArrayList arrayList = new ArrayList();
        for (Thread thread : this.threads) {
            if (this.archivedMode) {
                if (thread.archivedCount() != 0) {
                    if (!this.query.isEmpty() || thread.name.toLowerCase(Locale.US).contains(this.query) || thread.snippet().toLowerCase(Locale.US).contains(this.query)) {
                        arrayList.add(thread);
                    }
                }
            } else if (thread.msgs.isEmpty() || thread.activeCount() != 0) {
                if (!this.query.isEmpty()) {
                }
                arrayList.add(thread);
            }
        }
        String strSortKey = FinderChrome.sortKey(this, SURFACE);
        boolean zSortAscending = FinderChrome.sortAscending(this, SURFACE);
        switch (strSortKey) {
            case "name":
                comparatorComparing = Comparator.comparing(new Function() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda19
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((FinderMessagesActivity.Thread) obj).name.toLowerCase(Locale.US);
                    }
                });
                break;
            case "size":
                comparatorComparing = Comparator.comparingInt(new ToIntFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda20
                    @Override // java.util.function.ToIntFunction
                    public final int applyAsInt(Object obj) {
                        return ((FinderMessagesActivity.Thread) obj).msgs.size();
                    }
                });
                break;
            case "type":
                comparatorComparing = Comparator.comparing(new Function() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda21
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((FinderMessagesActivity.Thread) obj).source.toLowerCase(Locale.US);
                    }
                });
                break;
            default:
                Comparator comparatorComparingLong = Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda22
                    @Override // java.util.function.ToLongFunction
                    public final long applyAsLong(Object obj) {
                        return ((FinderMessagesActivity.Thread) obj).latest();
                    }
                });
                if (zSortAscending) {
                    comparatorComparingLong = comparatorComparingLong.reversed();
                }
                arrayList.sort(comparatorComparingLong);
                return arrayList;
        }
        if (!zSortAscending) {
            comparatorComparing = comparatorComparing.reversed();
        }
        arrayList.sort(comparatorComparing);
        return arrayList;
    }

    private List<Msg> displayMsgs(Thread thread) {
        ArrayList arrayList = new ArrayList();
        for (Msg msg : thread.msgs) {
            if (msg.archived == this.archivedMode) {
                arrayList.add(msg);
            }
        }
        return arrayList;
    }

    private int displayCount(Thread thread) {
        return this.archivedMode ? thread.archivedCount() : thread.activeCount();
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:20:0x005b  */
    private List<Msg> visibleMsgs(Thread thread) {
        Comparator comparatorComparingInt;
        ArrayList arrayList = new ArrayList();
        for (Msg msg : thread.msgs) {
            if (this.query.isEmpty() || msg.body.toLowerCase(Locale.US).contains(this.query)) {
                arrayList.add(msg);
            }
        }
        String strSortKey = FinderChrome.sortKey(this, SURFACE);
        boolean zSortAscending = FinderChrome.sortAscending(this, SURFACE);
        switch (strSortKey) {
            case "size":
                comparatorComparingInt = Comparator.comparingInt(new ToIntFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda26
                    @Override // java.util.function.ToIntFunction
                    public final int applyAsInt(Object obj) {
                        return ((FinderMessagesActivity.Msg) obj).body.length();
                    }
                });
                break;
            case "name":
                comparatorComparingInt = Comparator.comparing(new Function() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda27
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return FinderMessagesActivity.this.lambda$visibleMsgs$24((FinderMessagesActivity.Msg) obj);
                    }
                });
                break;
            default:
                comparatorComparingInt = Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda28
                    @Override // java.util.function.ToLongFunction
                    public final long applyAsLong(Object obj) {
                        return ((FinderMessagesActivity.Msg) obj).time;
                    }
                });
                break;
        }
        if (!zSortAscending) {
            comparatorComparingInt = comparatorComparingInt.reversed();
        }
        arrayList.sort(comparatorComparingInt);
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$visibleMsgs$24(Msg msg) {
        return fileName(msg).toLowerCase(Locale.US);
    }

    private String fileName(Msg msg) {
        return (msg.mine ? "Sent " : "Received ") + new SimpleDateFormat("yyyy-MM-dd HH.mm", Locale.US).format(new Date(msg.time)) + ".txt";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void render() {
        String str;
        renderSidebar();
        renderPath();
        boolean zEquals = FinderChrome.VIEW_COLUMN.equals(this.mode);
        this.mainScroll.setVisibility(zEquals ? 8 : 0);
        this.columnScroll.setVisibility(zEquals ? 0 : 8);
        this.composeRow.setVisibility(this.openThread == null ? 8 : 0);
        if (this.openThread != null) {
            EditText editText = this.composeInput;
            if (this.openThread.group()) {
                str = "Group text…";
            } else if (this.openThread.smsAddress != null) {
                str = "Text reply…";
            } else if (this.openThread.byoAddress != null) {
                str = "Reply from your number…";
            } else {
                str = "Reply via " + this.openThread.source + "…";
            }
            editText.setHint(str);
        }
        this.backButton.setAlpha((this.openThread == null && this.openMsg == null) ? 0.35f : 1.0f);
        int i = this.openThread == null ? 8 : 0;
        this.starButton.setVisibility(i);
        this.deleteButton.setVisibility(i);
        this.addPeopleButton.setVisibility(i);
        this.unarchiveButton.setVisibility((!this.archivedMode || this.openThread == null) ? 8 : 0);
        if (this.archiveToggle != null) {
            this.archiveToggle.setText(archiveSeenOn() ? "🗄 5s: On" : "🗄 5s: Off");
        }
        this.segmentedHolder.setVisibility(this.openThread == null ? 0 : 8);
        if (this.openThread != null) {
            this.starButton.setText(isStarred(this.openThread) ? "★" : "☆");
            this.starButton.setTextColor(isStarred(this.openThread) ? Ui.ACCENT : Ui.TEXT);
        }
        if (zEquals) {
            renderColumns();
        } else if (this.openThread == null) {
            renderThreadGrid();
        } else {
            renderMsgFiles();
        }
        renderReader();
        updateStatus();
    }

    private void renderSidebar() {
        this.sidebarBody.removeAllViews();
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Favorites"));
        this.sidebarBody.addView(FinderChrome.sidebarRow(this, "💬", "All Messages", visibleThreadCount(false), !this.archivedMode && this.openThread == null, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda36
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$renderSidebar$26();
            }
        }));
        this.sidebarBody.addView(FinderChrome.sidebarRow(this, "🗄", "Archived", archivedTotal(), this.archivedMode && this.openThread == null, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda37
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$renderSidebar$27();
            }
        }));
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Threads"));
        Iterator<Thread> it = visibleThreads().iterator();
        while (it.hasNext()) {
            final Thread next = it.next();
            this.sidebarBody.addView(FinderChrome.sidebarRow(this, "📁", next.name, displayCount(next), this.openThread == next, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda38
                @Override // java.lang.Runnable
                public final void run() {
                    FinderMessagesActivity.this.lambda$renderSidebar$28(next);
                }
            }));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSidebar$26() {
        this.archivedMode = false;
        this.openThread = null;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSidebar$27() {
        this.archivedMode = true;
        this.openThread = null;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSidebar$28(Thread thread) {
        this.openThread = thread;
        this.openMsg = null;
        render();
    }

    private void renderPath() {
        this.pathBar.removeAllViews();
        String str = "Archived";
        this.pathBar.addView(pathChip(this.archivedMode ? "Archived" : "Messages", this.openThread == null, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda39
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$renderPath$29();
            }
        }));
        if (this.openThread != null) {
            this.pathBar.addView(sep());
            this.pathBar.addView(pathChip(this.openThread.name, this.openMsg == null, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda40
                @Override // java.lang.Runnable
                public final void run() {
                    FinderMessagesActivity.this.lambda$renderPath$30();
                }
            }));
        }
        if (this.openMsg != null) {
            this.pathBar.addView(sep());
            this.pathBar.addView(pathChip(fileName(this.openMsg), true, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda41
                @Override // java.lang.Runnable
                public final void run() {
                    FinderMessagesActivity.lambda$renderPath$31();
                }
            }));
        }
        TextView textView = this.titleLabel;
        if (this.openThread == null) {
            if (!this.archivedMode) {
                str = "Messages";
            }
        } else {
            str = this.openThread.name;
        }
        textView.setText(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderPath$29() {
        this.openThread = null;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderPath$30() {
        this.openMsg = null;
        render();
    }

    static /* synthetic */ void lambda$renderPath$31() {
    }

    private TextView sep() {
        TextView textViewText = Ui.text(this, "›", 13.0f, Ui.DIM);
        textViewText.setPadding(Ui.dp(this, 3.0f), 0, Ui.dp(this, 3.0f), 0);
        return textViewText;
    }

    private TextView pathChip(String str, boolean z, final Runnable runnable) {
        TextView textViewText = Ui.text(this, str, 13.0f, z ? Ui.TEXT : Ui.DIM);
        if (z) {
            textViewText.setTypeface(Ui.typeface(this, 1));
        }
        textViewText.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 3.0f), Ui.dp(this, 6.0f), Ui.dp(this, 3.0f));
        textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        return textViewText;
    }

    private void updateStatus() {
        String str = "";
        if (this.openThread == null) {
            Iterator<Thread> it = this.threads.iterator();
            int iDisplayCount = 0;
            while (it.hasNext()) {
                iDisplayCount += displayCount(it.next());
            }
            TextView textView = this.statusLabel;
            int size = visibleThreads().size();
            String str2 = this.archivedMode ? "  ·  Archived" : "";
            if (archiveSeenOn() && !this.archivedMode) {
                str = "  ·  seen archives after 5s";
            }
            textView.setText(size + " thread folders  ·  " + iDisplayCount + " messages" + str2 + str);
            return;
        }
        TextView textView2 = this.statusLabel;
        int iDisplayCount2 = displayCount(this.openThread);
        String str3 = this.openThread.source;
        String str4 = this.openThread.group() ? "  ·  sends to each person" : "";
        if (this.openMsg != null) {
            str = "  ·  " + fileName(this.openMsg);
        }
        textView2.setText(iDisplayCount2 + " messages  ·  " + str3 + str4 + str);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r11v1, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r5v0 */
    /* JADX WARN: Type inference failed for: r5v1, types: [java.lang.Object] */
    /* JADX WARN: Type inference failed for: r5v2 */
    /* JADX WARN: Type inference failed for: r5v4 */
    /* JADX WARN: Type inference failed for: r5v5 */
    /* JADX WARN: Type inference failed for: r5v6 */
    /* JADX WARN: Type inference failed for: r5v7 */
    private void renderThreadGrid() {
        String str;
        this.mainBody.removeAllViews();
        List<Thread> listVisibleThreads = visibleThreads();
        if (listVisibleThreads.isEmpty()) {
            LinearLayout linearLayout = this.mainBody;
            if (this.archivedMode) {
                str = "Nothing archived yet. Messages you see for 5 seconds in a thread land here (starred threads exempt).";
            } else {
                str = "No message threads yet. Texts, app messages and Control messages land here as folders.";
            }
            linearLayout.addView(Ui.body(this, str));
            return;
        }
        if (FinderChrome.VIEW_LIST.equals(this.mode)) {
            Iterator<Thread> it = listVisibleThreads.iterator();
            while (it.hasNext()) {
                this.mainBody.addView(threadRow(it.next()));
            }
            return;
        }
        boolean zGrouping = FinderChrome.grouping(this, SURFACE);
        int i = FinderChrome.VIEW_GALLERY.equals(this.mode) ? 3 : 4;
        String r5 = null;
        LinearLayout linearLayout2 = null;
        int i2 = 0;
        for (Thread thread : listVisibleThreads) {
            var r6 = r5;
            if (zGrouping) {
                var r11 = thread.source;
                boolean zEquals = r11.equals(r5);
                r6 = r5;
                if (!zEquals) {
                    this.mainBody.addView(FinderChrome.groupHeader(this, r11));
                    linearLayout2 = null;
                    i2 = 0;
                    r6 = r11;
                }
            }
            if (linearLayout2 == null || i2 >= i) {
                linearLayout2 = new LinearLayout(this);
                linearLayout2.setOrientation(0);
                this.mainBody.addView(linearLayout2);
                i2 = 0;
            }
            linearLayout2.addView(threadCell(thread), new LinearLayout.LayoutParams(0, -2, 1.0f));
            i2++;
            r5 = r6;
        }
        while (linearLayout2 != null && i2 < i && i2 > 0) {
            linearLayout2.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
            i2++;
        }
    }

    private View threadCell(final Thread thread) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        linearLayout.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f), Ui.dp(this, 10.0f));
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, 0, "");
        iconView.setBadgeCount(displayCount(thread));
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 64.0f), Ui.dp(this, 64.0f)));
        TextView textViewText = Ui.text(this, thread.name, 12.0f, Ui.TEXT);
        textViewText.setGravity(17);
        textViewText.setMaxLines(2);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(textViewText);
        TextView textViewText2 = Ui.text(this, thread.source, 11.0f, Ui.DIM);
        textViewText2.setGravity(17);
        linearLayout.addView(textViewText2);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda24
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$threadCell$33(thread, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda25
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return FinderMessagesActivity.this.lambda$threadCell$34(thread, view);
            }
        });
        FinderFiles.decorateThreadCell(this, linearLayout, thread);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$threadCell$33(Thread thread, View view) {
        this.openThread = thread;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$threadCell$34(Thread thread, View view) {
        showThreadPreview(thread);
        return true;
    }

    private View threadRow(final Thread thread) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f));
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, 0, "");
        iconView.setBadgeCount(displayCount(thread));
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 30.0f), Ui.dp(this, 30.0f)));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 9.0f), 0, Ui.dp(this, 8.0f), 0);
        TextView textViewText = Ui.text(this, thread.name, 14.0f, Ui.TEXT);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(textViewText);
        TextView textViewText2 = Ui.text(this, thread.snippet(), 12.0f, Ui.DIM);
        textViewText2.setSingleLine(true);
        textViewText2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(textViewText2);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView textViewText3 = Ui.text(this, fmtDate(thread.latest()) + StringUtils.LF + thread.source, 11.0f, Ui.DIM);
        textViewText3.setGravity(8388613);
        linearLayout.addView(textViewText3);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$threadRow$35(thread, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return FinderMessagesActivity.this.lambda$threadRow$36(thread, view);
            }
        });
        FinderFiles.decorateThreadRow(this, linearLayout, thread);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$threadRow$35(Thread thread, View view) {
        this.openThread = thread;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$threadRow$36(Thread thread, View view) {
        showThreadPreview(thread);
        return true;
    }

    private void renderMsgFiles() {
        String str;
        this.bubbleViews.clear();
        this.mainBody.removeAllViews();
        ArrayList<Msg> arrayList = new ArrayList();
        for (Msg msg : displayMsgs(this.openThread)) {
            if (this.query.isEmpty() || msg.body.toLowerCase(Locale.US).contains(this.query)) {
                arrayList.add(msg);
            }
        }
        arrayList.sort(Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda63
            @Override // java.util.function.ToLongFunction
            public final long applyAsLong(Object obj) {
                return ((FinderMessagesActivity.Msg) obj).time;
            }
        }));
        if (arrayList.isEmpty()) {
            LinearLayout linearLayout = this.mainBody;
            if (this.archivedMode) {
                str = "No archived messages in this thread.";
            } else {
                str = "No messages yet. Say hello below.";
            }
            linearLayout.addView(Ui.body(this, str));
            return;
        }
        String str2 = "";
        for (Msg msg2 : arrayList) {
            String str3 = new SimpleDateFormat("EEEE, MMM d", Locale.US).format(new Date(msg2.time));
            if (!str3.equals(str2)) {
                TextView textViewText = Ui.text(this, str3, 11.0f, Ui.DIM);
                textViewText.setGravity(17);
                textViewText.setPadding(0, Ui.dp(this, 10.0f), 0, Ui.dp(this, 6.0f));
                this.mainBody.addView(textViewText);
                str2 = str3;
            }
            this.mainBody.addView(bubbleRow(msg2));
        }
        String str4 = this.openThread.key + ":" + arrayList.size();
        if (!str4.equals(this.lastBubbleScrollKey)) {
            this.lastBubbleScrollKey = str4;
            this.mainScroll.post(new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda64
                @Override // java.lang.Runnable
                public final void run() {
                    FinderMessagesActivity.this.lambda$renderMsgFiles$38();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderMsgFiles$38() {
        this.mainScroll.fullScroll(130);
    }

    private View bubbleRow(final Msg msg) {
        String str;
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(msg.mine ? 8388613 : 8388611);
        linearLayout.setPadding(Ui.dp(this, 2.0f), Ui.dp(this, 2.0f), Ui.dp(this, 2.0f), Ui.dp(this, 2.0f));
        TextView textViewText = Ui.text(this, msg.body, 15.0f, msg.mine ? Ui.ACCENT_INK : Ui.TEXT);
        textViewText.setBackground(Ui.rounded(this, msg.mine ? Ui.ACCENT : Ui.PANEL, 18.0f));
        textViewText.setPadding(Ui.dp(this, 13.0f), Ui.dp(this, 9.0f), Ui.dp(this, 13.0f), Ui.dp(this, 9.0f));
        textViewText.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.25f);
        textViewText.setTextIsSelectable(true);
        textViewText.setMaxWidth((int) (getResources().getDisplayMetrics().widthPixels * 0.72f));
        textViewText.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda23
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return FinderMessagesActivity.this.lambda$bubbleRow$39(msg, view);
            }
        });
        linearLayout.addView(textViewText);
        String str2 = msg.mine ? "You" : this.openThread.name;
        String str3 = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(msg.time));
        if (msg.source.isEmpty()) {
            str = "";
        } else {
            str = " · " + msg.source;
        }
        TextView textViewText2 = Ui.text(this, str2 + " · " + str3 + str, 10.0f, Ui.DIM);
        textViewText2.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 2.0f), Ui.dp(this, 8.0f), 0);
        linearLayout.addView(textViewText2);
        linearLayout.setTag(msg);
        this.bubbleViews.add(linearLayout);
        FinderFiles.decorateBubble(this, linearLayout);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$bubbleRow$39(Msg msg, View view) {
        ClipboardManager clipboardManager = (ClipboardManager) getSystemService("clipboard");
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("message", msg.body));
        }
        Toast.makeText(this, "Message copied.", 0).show();
        return true;
    }

    private View msgCell(final Msg msg) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        linearLayout.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f), Ui.dp(this, 10.0f));
        linearLayout.addView(new FinderChrome.IconView(this, 7, "TXT"), new LinearLayout.LayoutParams(Ui.dp(this, 54.0f), Ui.dp(this, 54.0f)));
        TextView textViewText = Ui.text(this, fileName(msg), 11.0f, Ui.TEXT);
        textViewText.setGravity(17);
        textViewText.setMaxLines(2);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        if (msg == this.openMsg) {
            textViewText.setBackground(Ui.rounded(this, Ui.ACCENT, 4.0f));
            textViewText.setTextColor(Ui.ACCENT_INK);
        }
        linearLayout.addView(textViewText);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$msgCell$40(msg, view);
            }
        });
        FinderFiles.decorateMsgCell(this, linearLayout, msg);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$msgCell$40(Msg msg, View view) {
        this.openMsg = msg;
        render();
    }

    private View msgRow(final Msg msg) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f));
        if (msg == this.openMsg) {
            linearLayout.setBackgroundColor(Ui.ACCENT);
        }
        int i = msg == this.openMsg ? Ui.ACCENT_INK : Ui.TEXT;
        int i2 = msg == this.openMsg ? Ui.ACCENT_INK : Ui.DIM;
        linearLayout.addView(new FinderChrome.IconView(this, 7, "TXT"), new LinearLayout.LayoutParams(Ui.dp(this, 26.0f), Ui.dp(this, 26.0f)));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setPadding(Ui.dp(this, 9.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayout2.addView(Ui.text(this, fileName(msg), 13.0f, i));
        TextView textViewText = Ui.text(this, msg.body.replace('\n', ' '), 12.0f, i2);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout2.addView(textViewText);
        linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(Ui.text(this, msg.body.length() + " chars", 11.0f, i2));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$msgRow$41(msg, view);
            }
        });
        FinderFiles.decorateMsgCell(this, linearLayout, msg);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$msgRow$41(Msg msg, View view) {
        this.openMsg = msg;
        render();
    }

    private View readerCard(Msg msg) {
        String str;
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayoutCard.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 14.0f), Ui.dp(this, 16.0f), Ui.dp(this, 14.0f));
        TextView textViewText = Ui.text(this, fileName(msg), 15.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this, 1));
        linearLayoutCard.addView(textViewText);
        if (msg.mine) {
            str = "From you";
        } else {
            str = "From " + this.openThread.name;
        }
        linearLayoutCard.addView(Ui.body(this, str + "  ·  " + fmtDate(msg.time) + "  ·  " + msg.source));
        TextView textViewText2 = Ui.text(this, msg.body, 15.0f, Ui.TEXT);
        textViewText2.setTextIsSelectable(true);
        textViewText2.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.35f);
        textViewText2.setPadding(0, Ui.dp(this, 10.0f), 0, 0);
        linearLayoutCard.addView(textViewText2);
        return linearLayoutCard;
    }

    private void renderReader() {
        String str;
        this.readerPane.removeAllViews();
        if (this.openMsg == null) {
            this.readerPane.setVisibility(8);
            return;
        }
        this.readerPane.setVisibility(0);
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, 7, "TXT");
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setGravity(17);
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 84.0f), Ui.dp(this, 84.0f)));
        this.readerPane.addView(linearLayout);
        TextView textViewText = Ui.text(this, fileName(this.openMsg), 14.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this, 1));
        textViewText.setGravity(17);
        textViewText.setPadding(0, Ui.dp(this, 10.0f), 0, Ui.dp(this, 4.0f));
        this.readerPane.addView(textViewText);
        if (this.openMsg.mine) {
            str = "From you";
        } else {
            str = "From " + this.openThread.name;
        }
        TextView textViewBody = Ui.body(this, str + StringUtils.LF + fmtDate(this.openMsg.time) + StringUtils.LF + this.openMsg.source);
        textViewBody.setTextSize(12.0f);
        textViewBody.setGravity(17);
        this.readerPane.addView(textViewBody);
        ScrollView scrollView = new ScrollView(this);
        TextView textViewText2 = Ui.text(this, this.openMsg.body, 14.0f, Ui.TEXT);
        textViewText2.setTextIsSelectable(true);
        textViewText2.setLineSpacing(SkyCycle.ICE_SOLID_C, 1.35f);
        textViewText2.setPadding(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 12.0f));
        scrollView.addView(textViewText2);
        this.readerPane.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button = Ui.button(this, "Close", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$renderReader$42(view);
            }
        });
        this.readerPane.addView(button);
        FinderFiles.decorateReader(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderReader$42(View view) {
        this.openMsg = null;
        render();
    }

    private void renderColumns() {
        this.bubbleViews.clear();
        this.columnBody.removeAllViews();
        this.columnBody.addView(columnList(visibleThreads(), null));
        this.columnBody.addView(vHairline());
        if (this.openThread != null) {
            final ScrollView scrollView = new ScrollView(this);
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setOrientation(1);
            linearLayout.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 8.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f));
            List<Msg> listDisplayMsgs = displayMsgs(this.openThread);
            listDisplayMsgs.sort(Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda42
                @Override // java.util.function.ToLongFunction
                public final long applyAsLong(Object obj) {
                    return ((FinderMessagesActivity.Msg) obj).time;
                }
            }));
            Iterator<Msg> it = listDisplayMsgs.iterator();
            while (it.hasNext()) {
                linearLayout.addView(bubbleRow(it.next()));
            }
            scrollView.addView(linearLayout);
            scrollView.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 320.0f), -1));
            this.columnBody.addView(scrollView);
            this.columnBody.addView(vHairline());
            scrollView.post(new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda43
                @Override // java.lang.Runnable
                public final void run() {
                    scrollView.fullScroll(130);
                }
            });
        }
        if (this.openMsg != null) {
            ScrollView scrollView2 = new ScrollView(this);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(1);
            linearLayout2.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 12.0f), Ui.dp(this, 14.0f), Ui.dp(this, 12.0f));
            linearLayout2.addView(readerCard(this.openMsg));
            scrollView2.addView(linearLayout2);
            scrollView2.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 300.0f), -1));
            this.columnBody.addView(scrollView2);
        }
        this.columnScroll.post(new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda44
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$renderColumns$45();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderColumns$45() {
        this.columnScroll.fullScroll(66);
    }

    private View columnList(List<Thread> list, List<Msg> list2) {
        boolean z;
        boolean z2;
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f));
        if (list != null) {
            for (final Thread thread : list) {
                String str = thread.name;
                int iDisplayCount = displayCount(thread);
                if (this.openThread == thread) {
                    z2 = true;
                } else {
                    z2 = false;
                }
                linearLayout.addView(columnRow(0, "", str, iDisplayCount, z2, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda65
                    @Override // java.lang.Runnable
                    public final void run() {
                        FinderMessagesActivity.this.lambda$columnList$46(thread);
                    }
                }));
            }
        }
        if (list2 != null) {
            for (final Msg msg : list2) {
                String strFileName = fileName(msg);
                if (this.openMsg == msg) {
                    z = true;
                } else {
                    z = false;
                }
                linearLayout.addView(columnRow(7, "TXT", strFileName, 0, z, new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda66
                    @Override // java.lang.Runnable
                    public final void run() {
                        FinderMessagesActivity.this.lambda$columnList$47(msg);
                    }
                }));
            }
        }
        scrollView.addView(linearLayout);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 240.0f), -1));
        return scrollView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$columnList$46(Thread thread) {
        this.openThread = thread;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$columnList$47(Msg msg) {
        this.openMsg = msg;
        render();
    }

    private View columnRow(int i, String str, String str2, int i2, boolean z, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f));
        if (z) {
            linearLayout.setBackground(Ui.rounded(this, Ui.ACCENT, 6.0f));
        }
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, i, str);
        if (i2 > 0) {
            iconView.setBadgeCount(i2);
        }
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 24.0f), Ui.dp(this, 24.0f)));
        TextView textViewText = Ui.text(this, str2, 14.0f, z ? Ui.ACCENT_INK : Ui.TEXT);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        textViewText.setPadding(Ui.dp(this, 7.0f), 0, Ui.dp(this, 4.0f), 0);
        linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (i == 0) {
            linearLayout.addView(Ui.text(this, "›", 15.0f, z ? Ui.ACCENT_INK : Ui.DIM));
        }
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        return linearLayout;
    }

    private boolean archiveSeenOn() {
        return Prefs.get(this).getBoolean(Prefs.KEY_MESSAGES_ARCHIVE_SEEN_ON, false);
    }

    private Set<String> archivedKeys() {
        Set<String> stringSet = Prefs.get(this).getStringSet(Prefs.KEY_MESSAGES_ARCHIVED_KEYS, null);
        return stringSet == null ? new HashSet() : new HashSet(stringSet);
    }

    private void saveArchivedKeys(Set<String> set) {
        Prefs.get(this).edit().putStringSet(Prefs.KEY_MESSAGES_ARCHIVED_KEYS, set).apply();
    }

    private static String archiveKey(long j, String str, String str2, String str3, String str4) {
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        if (str3 == null) {
            str3 = "";
        }
        if (str4 == null) {
            str4 = "";
        }
        return j + "|" + str + "|" + str2 + "|" + str3 + "|" + str4.hashCode();
    }

    private int archivedTotal() {
        Iterator<Thread> it = this.threads.iterator();
        int iArchivedCount = 0;
        while (it.hasNext()) {
            iArchivedCount += it.next().archivedCount();
        }
        return iArchivedCount;
    }

    private int visibleThreadCount(boolean z) {
        int i = 0;
        for (Thread thread : this.threads) {
            if (z) {
                if (thread.archivedCount() > 0) {
                    i++;
                }
            } else if (thread.msgs.isEmpty() || thread.activeCount() > 0) {
                i++;
            }
        }
        return i;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void checkSeenBubbles() {
        if (!this.resumed || this.archivedMode || this.openThread == null || !archiveSeenOn() || isStarred(this.openThread) || (this.composeInput != null && this.composeInput.getText() != null && this.composeInput.getText().length() > 0)) {
            this.bubbleSeenSince.clear();
            return;
        }
        long jUptimeMillis = SystemClock.uptimeMillis();
        HashSet hashSet = new HashSet();
        ArrayList arrayList = new ArrayList();
        Rect rect = new Rect();
        for (View view : new ArrayList<>(this.bubbleViews)) {
            if (view.getTag() instanceof Msg) {
                Msg msg = (Msg) view.getTag();
                if (!msg.archived) {
                    if (view.isShown() && view.getGlobalVisibleRect(rect) && rect.height() >= Math.max(24, view.getHeight() / 2)) {
                        hashSet.add(msg.archiveKey);
                        Long l = this.bubbleSeenSince.get(msg.archiveKey);
                        if (l == null) {
                            this.bubbleSeenSince.put(msg.archiveKey, Long.valueOf(jUptimeMillis));
                        } else if (jUptimeMillis - l.longValue() >= NotifyPolicy.TALKING_REFRESH_MS) {
                            arrayList.add(msg);
                        }
                    }
                }
            }
        }
        this.bubbleSeenSince.keySet().retainAll(hashSet);
        if (!arrayList.isEmpty()) {
            archiveSeen(arrayList);
        }
    }

    private void archiveSeen(List<Msg> list) {
        Set<String> setArchivedKeys = archivedKeys();
        this.lastArchivedKeys.clear();
        for (Msg msg : list) {
            if (setArchivedKeys.add(msg.archiveKey)) {
                this.lastArchivedKeys.add(msg.archiveKey);
            }
            msg.archived = true;
            this.bubbleSeenSince.remove(msg.archiveKey);
        }
        if (this.lastArchivedKeys.isEmpty()) {
            return;
        }
        saveArchivedKeys(setArchivedKeys);
        this.undoLabel.setText("Archived " + this.lastArchivedKeys.size() + (this.lastArchivedKeys.size() == 1 ? " seen message" : " seen messages") + " · Archived in the sidebar");
        this.undoBar.setVisibility(0);
        this.archiveHandler.removeCallbacks(this.hideUndo);
        this.archiveHandler.postDelayed(this.hideUndo, SoundExchange.ACK_WINDOW_MS);
        if (this.openThread != null && this.openThread.activeCount() == 0 && !this.openThread.msgs.isEmpty()) {
            ArchiveAdvance.finderAdvance(this);
        }
        render();
    }

    private void undoArchive() {
        if (this.lastArchivedKeys.isEmpty()) {
            return;
        }
        Set<String> setArchivedKeys = archivedKeys();
        setArchivedKeys.removeAll(this.lastArchivedKeys);
        saveArchivedKeys(setArchivedKeys);
        Iterator<Thread> it = this.threads.iterator();
        while (it.hasNext()) {
            for (Msg msg : it.next().msgs) {
                if (this.lastArchivedKeys.contains(msg.archiveKey)) {
                    msg.archived = false;
                }
            }
        }
        this.lastArchivedKeys.clear();
        this.bubbleSeenSince.clear();
        this.undoBar.setVisibility(8);
        Toast.makeText(this, "Restored from Archived.", 0).show();
        render();
        ArchiveAdvance.finderUndoReturn(this);
    }

    private void unarchiveThread(Thread thread) {
        Set<String> setArchivedKeys = archivedKeys();
        int i = 0;
        for (Msg msg : thread.msgs) {
            if (msg.archived) {
                setArchivedKeys.remove(msg.archiveKey);
                msg.archived = false;
                i++;
            }
        }
        saveArchivedKeys(setArchivedKeys);
        this.bubbleSeenSince.clear();
        Toast.makeText(this, "Unarchived " + i + (i == 1 ? " message." : " messages."), 0).show();
        if (thread.archivedCount() == 0) {
            this.openThread = null;
            this.openMsg = null;
        }
        render();
    }

    private boolean isStarred(Thread thread) {
        Set<String> stringSet = Prefs.get(this).getStringSet(Prefs.KEY_MESSAGES_STARRED_CONVERSATIONS, null);
        return stringSet != null && stringSet.contains(thread.name.trim().toLowerCase(Locale.US));
    }

    private void toggleStar() {
        String str;
        if (this.openThread == null) {
            return;
        }
        HashSet hashSet = new HashSet();
        Set<String> stringSet = Prefs.get(this).getStringSet(Prefs.KEY_MESSAGES_STARRED_CONVERSATIONS, null);
        if (stringSet != null) {
            hashSet.addAll(stringSet);
        }
        String lowerCase = this.openThread.name.trim().toLowerCase(Locale.US);
        boolean zContains = hashSet.contains(lowerCase);
        if (zContains) {
            hashSet.remove(lowerCase);
        } else {
            hashSet.add(lowerCase);
        }
        Prefs.get(this).edit().putStringSet(Prefs.KEY_MESSAGES_STARRED_CONVERSATIONS, hashSet).apply();
        if (!zContains) {
            str = "Starred — exempt from cleanup.";
        } else {
            str = "Unstarred.";
        }
        Toast.makeText(this, str, 0).show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmDelete$49(Thread thread, DialogInterface dialogInterface, int i) {
        deleteThread(thread);
    }

    private void deleteThread(Thread thread) {
        int iDelete;
        if (thread.smsAddress != null) {
            try {
                iDelete = getContentResolver().delete(Telephony.Sms.CONTENT_URI, "address=?", new String[]{thread.smsAddress});
            } catch (Exception e) {
                iDelete = 0;
            }
        } else {
            iDelete = 0;
        }
        for (Msg msg : thread.msgs) {
            if (msg.notifKey != null) {
                try {
                    NotificationFeedStore.deleteByKey(this, msg.notifKey);
                    iDelete++;
                } catch (Exception e2) {
                }
            }
        }
        HashSet hashSet = new HashSet();
        Set<String> stringSet = Prefs.get(this).getStringSet("finder_deleted_threads", null);
        if (stringSet != null) {
            hashSet.addAll(stringSet);
        }
        hashSet.add(thread.key);
        HashSet hashSet2 = new HashSet();
        Set<String> stringSet2 = Prefs.get(this).getStringSet("finder_group_threads", null);
        if (stringSet2 != null) {
            for (String str : stringSet2) {
                if (!str.startsWith(thread.key + "\t")) {
                    hashSet2.add(str);
                }
            }
        }
        Prefs.get(this).edit().putStringSet("finder_deleted_threads", hashSet).putStringSet("finder_group_threads", hashSet2).apply();
        this.threads.remove(thread);
        if (this.openThread == thread) {
            this.openThread = null;
        }
        this.openMsg = null;
        Toast.makeText(this, "Conversation deleted (" + iDelete + " records removed).", 1).show();
        render();
    }

    private void addPeople() {
        final Thread thread = this.openThread;
        List<SystemContacts.Contact> listContacts = RingPreload.contacts(this);
        final ArrayList arrayList = new ArrayList();
        for (SystemContacts.Contact contact : listContacts) {
            if (contact.phone != null && !contact.phone.trim().isEmpty()) {
                arrayList.add(contact);
            }
        }
        if (arrayList.isEmpty()) {
            Toast.makeText(this, "No contacts with numbers found yet.", 1).show();
            return;
        }
        String[] strArr = new String[arrayList.size()];
        final boolean[] zArr = new boolean[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((SystemContacts.Contact) arrayList.get(i)).name + "  " + ((SystemContacts.Contact) arrayList.get(i)).phone;
            if (thread != null && thread.participantNumbers.contains(((SystemContacts.Contact) arrayList.get(i)).phone)) {
                zArr[i] = true;
            }
        }
        Ui.dialogBuilder(this).setTitle("Add people to conversation").setMultiChoiceItems(strArr, zArr, new DialogInterface.OnMultiChoiceClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda13
            @Override // android.content.DialogInterface.OnMultiChoiceClickListener
            public final void onClick(DialogInterface dialogInterface, int i2, boolean z) {
                FinderMessagesActivity.lambda$addPeople$50(zArr, dialogInterface, i2, z);
            }
        }).setPositiveButton("Create group", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda14
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                FinderMessagesActivity.this.lambda$addPeople$51(thread, arrayList, zArr, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    static /* synthetic */ void lambda$addPeople$50(boolean[] zArr, DialogInterface dialogInterface, int i, boolean z) {
        zArr[i] = z;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addPeople$51(Thread thread, List list, boolean[] zArr, DialogInterface dialogInterface, int i) {
        String str;
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        if (thread != null && thread.smsAddress != null) {
            arrayList.add(thread.name);
            arrayList2.add(thread.smsAddress);
        }
        for (int i2 = 0; i2 < list.size(); i2++) {
            if (zArr[i2]) {
                String str2 = ((SystemContacts.Contact) list.get(i2)).phone;
                if (!arrayList2.contains(str2)) {
                    arrayList.add(((SystemContacts.Contact) list.get(i2)).name);
                    arrayList2.add(str2);
                }
            }
        }
        if (arrayList2.size() < 2) {
            if (arrayList.isEmpty()) {
                str = "two people.";
            } else {
                str = "one more person.";
            }
            Toast.makeText(this, "Pick at least " + str, 1).show();
            return;
        }
        openGroupThread(arrayList, arrayList2);
    }

    private void openGroupThread(List<String> list, List<String> list2) {
        Thread thread;
        String str = "group:" + String.join(",", list2);
        String strJoin = String.join(", ", list);
        HashSet hashSet = new HashSet();
        Set<String> stringSet = Prefs.get(this).getStringSet("finder_group_threads", null);
        if (stringSet != null) {
            hashSet.addAll(stringSet);
        }
        hashSet.add(str + "\t" + strJoin + "\t" + String.join(",", list2));
        HashSet hashSet2 = new HashSet();
        Set<String> stringSet2 = Prefs.get(this).getStringSet("finder_deleted_threads", null);
        if (stringSet2 != null) {
            hashSet2.addAll(stringSet2);
        }
        hashSet2.remove(str);
        Prefs.get(this).edit().putStringSet("finder_group_threads", hashSet).putStringSet("finder_deleted_threads", hashSet2).apply();
        Iterator<Thread> it = this.threads.iterator();
        do {
            if (!it.hasNext()) {
                thread = null;
                break;
            }
            thread = it.next();
        } while (!str.equals(thread.key));
        if (thread == null) {
            thread = new Thread();
            thread.key = str;
            thread.name = strJoin;
            thread.source = "Group text";
            thread.participantNames.addAll(list);
            thread.participantNumbers.addAll(list2);
            this.threads.add(0, thread);
        }
        this.openThread = thread;
        this.openMsg = null;
        render();
        this.composeInput.requestFocus();
    }

    private void showThreadPreview(final Thread thread) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 8.0f), Ui.dp(this, 16.0f), Ui.dp(this, 8.0f));
        linearLayoutColumn.addView(Ui.body(this, thread.source + "  ·  " + thread.msgs.size() + " messages" + (thread.group() ? "  ·  " + String.join(", ", thread.participantNames) : "") + (isStarred(thread) ? "  ·  ★ starred" : "")));
        ArrayList arrayList = new ArrayList(thread.msgs);
        arrayList.sort(Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda29
            @Override // java.util.function.ToLongFunction
            public final long applyAsLong(Object obj) {
                return ((FinderMessagesActivity.Msg) obj).time;
            }
        }));
        Thread thread2 = this.openThread;
        this.openThread = thread;
        for (int iMax = Math.max(0, arrayList.size() - 4); iMax < arrayList.size(); iMax++) {
            linearLayoutColumn.addView(bubbleRow((Msg) arrayList.get(iMax)));
        }
        this.openThread = thread2;
        if (arrayList.isEmpty()) {
            linearLayoutColumn.addView(Ui.body(this, "No messages yet."));
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        Ui.dialogBuilder(this).setTitle("📁 " + thread.name).setView(scrollView).setPositiveButton("Open", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda30
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderMessagesActivity.this.lambda$showThreadPreview$53(thread, dialogInterface, i);
            }
        }).setNeutralButton(isStarred(thread) ? "Unstar" : "Star", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda31
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderMessagesActivity.this.lambda$showThreadPreview$54(thread, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showThreadPreview$53(Thread thread, DialogInterface dialogInterface, int i) {
        this.openThread = thread;
        this.openMsg = null;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showThreadPreview$54(Thread thread, DialogInterface dialogInterface, int i) {
        Thread thread2 = this.openThread;
        this.openThread = thread;
        toggleStar();
        this.openThread = thread2;
        render();
    }

    private void showAddMenu() {
        Ui.dialogBuilder(this).setTitle("Add").setItems(new String[]{"📷  Attach photo / file", "📍  Share location", "👤  Insert contact", "😀  Emoji"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda62
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderMessagesActivity.this.lambda$showAddMenu$55(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showAddMenu$55(DialogInterface dialogInterface, int i) {
        switch (i) {
            case 0:
                pickAttachment();
                break;
            case 1:
                insertLocation();
                break;
            case 2:
                insertContact();
                break;
            default:
                insertEmoji();
                break;
        }
    }

    private void pickAttachment() {
        Intent intent = new Intent("android.intent.action.GET_CONTENT");
        intent.setType("*/*");
        intent.putExtra("android.intent.extra.MIME_TYPES", new String[]{"image/*", "video/*", "application/pdf", "text/*"});
        intent.addCategory("android.intent.category.OPENABLE");
        try {
            startActivityForResult(Intent.createChooser(intent, "Attach photo / file"), 41);
        } catch (Exception e) {
            Toast.makeText(this, "No file picker available: " + e.getMessage(), 1).show();
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i != 41 || i2 != -1 || intent == null || intent.getData() == null) {
            return;
        }
        this.attachmentUri = intent.getData();
        this.attachmentName = this.attachmentUri.getLastPathSegment();
        if (this.attachmentName == null) {
            this.attachmentName = "file";
        }
        try {
            getContentResolver().takePersistableUriPermission(this.attachmentUri, 1);
        } catch (Exception e) {
        }
        renderAttachChip();
    }

    private void renderAttachChip() {
        this.attachChipRow.removeAllViews();
        if (this.attachmentUri == null) {
            this.attachChipRow.setVisibility(8);
            return;
        }
        this.attachChipRow.setVisibility(0);
        TextView textViewText = Ui.text(this, "📎 " + this.attachmentName, 13.0f, Ui.TEXT);
        textViewText.setBackground(Ui.rounded(this, Ui.PANEL, 12.0f));
        textViewText.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 5.0f), Ui.dp(this, 10.0f), Ui.dp(this, 5.0f));
        this.attachChipRow.addView(textViewText);
        Button button = FinderChrome.toolbarButton(this, "✕", "Remove attachment");
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda67
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderMessagesActivity.this.lambda$renderAttachChip$56(view);
            }
        });
        this.attachChipRow.addView(button);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderAttachChip$56(View view) {
        this.attachmentUri = null;
        this.attachmentName = "";
        renderAttachChip();
    }

    private void insertLocation() {
        try {
            LocationManager locationManager = (LocationManager) getSystemService("location");
            String[] strArr = {"gps", "network"};
            Location location = null;
            for (int i = 0; i < 2; i++) {
                try {
                    Location lastKnownLocation = locationManager.getLastKnownLocation(strArr[i]);
                    if (lastKnownLocation != null && (location == null || lastKnownLocation.getTime() > location.getTime())) {
                        location = lastKnownLocation;
                    }
                } catch (SecurityException e) {
                }
            }
            if (location == null) {
                Toast.makeText(this, "No location available — grant location permission or open Maps once, then retry.", 1).show();
                return;
            }
            appendToInput("📍 https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude());
        } catch (Exception e2) {
            Toast.makeText(this, "Location failed: " + e2.getMessage(), 1).show();
        }
    }

    private void insertContact() {
        List<SystemContacts.Contact> listContacts = RingPreload.contacts(this);
        final ArrayList arrayList = new ArrayList();
        for (SystemContacts.Contact contact : listContacts) {
            if (contact.phone != null && !contact.phone.trim().isEmpty()) {
                arrayList.add(contact);
            }
        }
        if (arrayList.isEmpty()) {
            Toast.makeText(this, "No contacts found yet.", 1).show();
            return;
        }
        String[] strArr = new String[arrayList.size()];
        for (int i = 0; i < arrayList.size(); i++) {
            strArr[i] = ((SystemContacts.Contact) arrayList.get(i)).name;
        }
        Ui.dialogBuilder(this).setTitle("Insert contact").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda12
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                FinderMessagesActivity.this.lambda$insertContact$57(arrayList, dialogInterface, i2);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$insertContact$57(List list, DialogInterface dialogInterface, int i) {
        SystemContacts.Contact contact = (SystemContacts.Contact) list.get(i);
        appendToInput(contact.name + ": " + contact.phone);
    }

    private void insertEmoji() {
        final String[] strArr = {"😀", "😂", "❤️", "👍", "🙏", "🔥", "🎉", "😎", "🤔", "👋", "💯", "⭐"};
        Ui.dialogBuilder(this).setTitle("Emoji").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda11
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderMessagesActivity.this.lambda$insertEmoji$58(strArr, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$insertEmoji$58(String[] strArr, DialogInterface dialogInterface, int i) {
        appendToInput(strArr[i]);
    }

    private void appendToInput(String str) {
        String string = this.composeInput.getText().toString();
        EditText editText = this.composeInput;
        if (!string.isEmpty()) {
            str = string + StringUtils.SPACE + str;
        }
        editText.setText(str);
        this.composeInput.setSelection(this.composeInput.getText().length());
        this.composeInput.requestFocus();
    }

    private void sendGroupText(String str) {
        try {
            SmsManager smsManager = (SmsManager) getSystemService(SmsManager.class);
            ArrayList<String> arrayListDivideMessage = smsManager.divideMessage(str);
            Iterator<String> it = this.openThread.participantNumbers.iterator();
            while (it.hasNext()) {
                smsManager.sendMultipartTextMessage(it.next(), null, arrayListDivideMessage, null, null);
            }
            HashSet hashSet = new HashSet();
            Set<String> stringSet = Prefs.get(this).getStringSet("finder_group_msgs", null);
            if (stringSet != null) {
                hashSet.addAll(stringSet);
            }
            hashSet.add(this.openThread.key + "\t" + System.currentTimeMillis() + "\t" + str);
            Prefs.get(this).edit().putStringSet("finder_group_msgs", hashSet).apply();
            this.composeInput.setText("");
            Toast.makeText(this, "Group text sent to " + this.openThread.participantNumbers.size() + " people.", 1).show();
            loadThreads();
        } catch (Exception e) {
            Toast.makeText(this, "Group text failed: " + e.getMessage() + " Draft kept.", 1).show();
        }
    }

    private void sendAttachment(String str) {
        try {
            String type = getContentResolver().getType(this.attachmentUri);
            Intent intent = new Intent("android.intent.action.SEND");
            if (type == null) {
                type = "*/*";
            }
            intent.setType(type);
            intent.putExtra("android.intent.extra.STREAM", this.attachmentUri);
            if (!str.isEmpty()) {
                intent.putExtra("android.intent.extra.TEXT", str);
                intent.putExtra("sms_body", str);
            }
            if (this.openThread.smsAddress != null) {
                intent.putExtra("address", this.openThread.smsAddress);
            } else if (this.openThread.group()) {
                intent.putExtra("address", String.join(";", this.openThread.participantNumbers));
            }
            intent.addFlags(1);
            startActivity(Intent.createChooser(intent, "Send attachment to " + this.openThread.name));
            this.attachmentUri = null;
            this.attachmentName = "";
            renderAttachChip();
            this.composeInput.setText("");
        } catch (Exception e) {
            Toast.makeText(this, "Attachment send failed: " + e.getMessage() + " Draft kept.", 1).show();
        }
    }

    private void sendReply() {
        if (this.openThread == null) {
            return;
        }
        String strTrim = this.composeInput.getText().toString().trim();
        if (this.attachmentUri != null) {
            sendAttachment(strTrim);
            return;
        }
        if (strTrim.isEmpty()) {
            return;
        }
        if (this.openThread.group()) {
            sendGroupText(strTrim);
            return;
        }
        String gwAddr386 = this.openThread.smsAddress != null ? this.openThread.smsAddress : this.openThread.relayTo;
        if (SmsGateway386.shouldUse(this, gwAddr386, SmsGateway386.KIND.equals(this.openThread.relayKind) || SmsGateway386.isGatewayThread(this, gwAddr386))) {
            Toast.makeText(this, "Sending via SMS gateway…", 0).show();
            SmsGateway386.send(this, gwAddr386, strTrim, result -> {
                if (result != null && result.startsWith("Sending")) {
                    this.composeInput.setText("");
                }
                Toast.makeText(this, result, 1).show();
                loadThreads();
            });
            return;
        }
        if (this.openThread.smsAddress != null) {
            try {
                SmsManager smsManager = (SmsManager) getSystemService(SmsManager.class);
                smsManager.sendMultipartTextMessage(this.openThread.smsAddress, null, smsManager.divideMessage(strTrim), null, null);
                this.composeInput.setText("");
                Toast.makeText(this, "Text sent to " + this.openThread.name, 1).show();
                loadThreads();
                return;
            } catch (Exception e) {
                Toast.makeText(this, "Text failed: " + e.getMessage() + " Draft kept.", 1).show();
                return;
            }
        }
        if (this.openThread.byoAddress != null) {
            ByoSms.send(this, this.openThread.byoAddress, strTrim, new ByoSms.Cb<String>() { // from class: app.control.launcher.FinderMessagesActivity.3
                @Override // app.control.launcher.ByoSms.Cb
                public void ok(String str) {
                    FinderMessagesActivity.this.composeInput.setText("");
                    Toast.makeText(FinderMessagesActivity.this, "Sent from your number.", 1).show();
                    FinderMessagesActivity.this.loadThreads();
                }

                @Override // app.control.launcher.ByoSms.Cb
                public void err(String str) {
                    Toast.makeText(FinderMessagesActivity.this, str + " Draft kept.", 1).show();
                }
            });
            return;
        }
        if (this.openThread.relayKind != null) {
            sendRelayReply(strTrim);
        } else if (this.openThread.pkg != null) {
            sendAppReply(strTrim);
        } else {
            Toast.makeText(this, "No reply road for " + this.openThread.source + " yet. Draft kept.", 1).show();
        }
    }

    private void sendRelayReply(String str) {
        Toast.makeText(this, "Sending…", 0).show();
        MmscIms.sendReply(this, this.openThread.relayKind, this.openThread.relayTo, str, new MmscIms.Cb() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda6
            @Override // app.control.launcher.MmscIms.Cb
            public final void done(String str2) {
                FinderMessagesActivity.this.lambda$sendRelayReply$60(str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendRelayReply$60(final String str) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$sendRelayReply$59(str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendRelayReply$59(String str) {
        if (str != null && str.startsWith("Sent")) {
            this.composeInput.setText("");
        }
        Toast.makeText(this, str, 1).show();
        loadThreads();
    }

    private void sendAppReply(final String str) {
        // 3.348 injected reply handler first when
        // this app is a debuggable repack carrying
        // Control's receiver: sends without leaving
        // Messages. Non-debuggable apps fall through
        // to notification / accessibility roads.
        if (this.openThread.pkg != null
                && MessagesViews348.injectedHandlerArmed(
                        this, this.openThread.pkg)) {
            String addr348 = this.openThread.smsAddress != null
                    ? this.openThread.smsAddress
                    : this.openThread.name;
            MessagesViews348.sendInjectedReply(this,
                    this.openThread.pkg, addr348, str,
                    (ok, msg) -> runOnUiThread(() -> {
                        Toast.makeText(this, msg, 1).show();
                        if (ok) {
                            this.composeInput.setText("");
                            loadThreads();
                        }
                    }));
            return;
        }
        final String str2;
        int size = this.openThread.msgs.size() - 1;
        while (true) {
            if (size < 0) {
                str2 = null;
                break;
            } else if (this.openThread.msgs.get(size).notifKey == null) {
                size--;
            } else {
                str2 = this.openThread.msgs.get(size).notifKey;
                break;
            }
        }
        NotificationReplyActions.Held reply = str2 != null ? NotificationReplyActions.getReply(str2) : null;
        if (reply != null) {
            String strSend = NotificationReplyActions.send(this, reply, str);
            SentReplies.Entry entryAdd = SentReplies.add(this, "notif", "", this.openThread.pkg, this.openThread.source, this.openThread.name, str2, str, strSend == null ? SentReplies.SENT : SentReplies.FAILED, 0);
            if (strSend != null) {
                SentReplies.setState(this, entryAdd.id, SentReplies.FAILED, strSend);
                Toast.makeText(this, strSend + ". Draft kept — send again to use the accessibility road.", 1).show();
                return;
            } else {
                this.composeInput.setText("");
                Toast.makeText(this, "Reply sent via " + this.openThread.source + ".", 1).show();
                loadThreads();
                return;
            }
        }
        final Runnable runnable = new Runnable() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                FinderMessagesActivity.this.lambda$sendAppReply$62(str, str2);
            }
        };
        if (A11yReply.enabled(this, this.openThread.pkg)) {
            runnable.run();
            return;
        }
        Ui.dialogBuilder(this).setTitle("Reply via accessibility?").setMessage("The notification reply for " + this.openThread.source + " has expired, so Control can send this by driving " + this.openThread.source + "'s screen. " + A11yReply.warning() + " Allow it for " + this.openThread.source + " from now on?").setPositiveButton("Allow and send", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda9
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderMessagesActivity.this.lambda$sendAppReply$63(runnable, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda10
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderMessagesActivity.this.lambda$sendAppReply$64(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendAppReply$62(String str, String str2) {
        Toast.makeText(this, "Opening " + this.openThread.source + "…", 0).show();
        Intent intent = intent(this);
        intent.putExtra(EXTRA_OPEN_NAME, this.openThread.name);
        intent.putExtra(EXTRA_OPEN_SOURCE, this.openThread.source);
        A11yReply.reply(this, this.openThread.pkg, this.openThread.source, this.openThread.name, str, str2, intent, new A11yReply.Cb() { // from class: app.control.launcher.FinderMessagesActivity$$ExternalSyntheticLambda45
            @Override // app.control.launcher.A11yReply.Cb
            public final void done(String str3) {
                FinderMessagesActivity.this.lambda$sendAppReply$61(str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendAppReply$61(String str) {
        Toast.makeText(this, str, 1).show();
        if (str != null && str.startsWith("Sent via")) {
            this.composeInput.setText("");
        }
        loadThreads();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendAppReply$63(Runnable runnable, DialogInterface dialogInterface, int i) {
        A11yReply.setEnabled(this, this.openThread.pkg, true);
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sendAppReply$64(DialogInterface dialogInterface, int i) {
        Toast.makeText(this, "Not sent — accessibility reply not allowed for " + this.openThread.source + ". Draft kept.", 1).show();
    }

    private String fmtDate(long j) {
        return j <= 0 ? "—" : new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(new Date(j));
    }
}
