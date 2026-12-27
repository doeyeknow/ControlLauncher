/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.ThumbnailUtils;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.util.Size;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.bouncycastle.asn1.eac.EACTags;
import org.json.JSONArray;
import org.json.JSONObject;

public class FileManagerActivity extends ThemedActivity {
    public static final String EXTRA_PATH = "control.files_path";
    private static final String SURFACE = "files";
    private Button backButton;
    private File clipboard;
    private boolean clipboardCut;
    private LinearLayout columnBody;
    private HorizontalScrollView columnScroll;
    private FileCoverFlowView cover;
    private File current;
    private int focusIndex;
    private Button forwardButton;
    private LinearLayout galleryBody;
    private Button grantButton;
    private LinearLayout iconBody;
    private ScrollView iconScroll;
    private long lastTapAt;
    private LinearLayout listBody;
    private int listGeneration;
    private ScrollView listScroll;
    private LinearLayout pathBar;
    private int pendingFocus;
    private FinderChrome.IconView previewIcon;
    private ImageView previewImage;
    private TextView previewMeta;
    private LinearLayout previewPane;
    private TextView previewTitle;
    private EditText searchInput;
    private LinearLayout segmentedHolder;
    private LinearLayout sidebar;
    private LinearLayout sidebarBody;
    private FrameLayout stage;
    private TextView statusLabel;
    private TextView titleLabel;
    private boolean viaBridge;
    private boolean zoomed;
    private String query = "";
    private String mode = FinderChrome.VIEW_ICON;
    private boolean sidebarShown = true;
    private boolean previewShown = true;
    private List<Entry> allEntries = new ArrayList();
    private List<Entry> entries = new ArrayList();
    private int lastTapIndex = -1;
    private final Map<Integer, FinderChrome.IconView> iconViews = new HashMap();
    private final ArrayDeque<Crumb> history = new ArrayDeque<>();
    private final ArrayDeque<Crumb> forward = new ArrayDeque<>();
    private final LruCache<String, Bitmap> thumbs = new LruCache<>(48);
    private final ExecutorService thumbPool = Executors.newSingleThreadExecutor();
    private final Set<String> thumbsLoading = new HashSet();

    private void confirmDelete(File file) {
        lambda$confirmDelete$48(file, null, 0);
    }

    @Override // android.app.Activity, android.view.Window.Callback
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        if (LongPressRingMenu.onActivityTouch(this, motionEvent)) {
            return true;
        }
        return super.dispatchTouchEvent(motionEvent);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        FinderEmbed.onNewIntent(this, intent);
    }

    public static Intent intent(Context context, String str) {
        Intent intent = new Intent(context, (Class<?>) FileManagerActivity.class);
        if (str != null) {
            intent.putExtra(EXTRA_PATH, str);
        }
        return intent;
    }

    public static void openFloating(Context context, String str) {
        openFloating(context, intent(context, str));
    }

    public static void openFloating(Context context, Intent intent) {
        InstalledApps.startFloatingWindow(context, intent);
    }

    public static boolean isFileManagerIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !FileManagerActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    private static final class Crumb {
        final File dir;
        final int focus;

        Crumb(File file, int i) {
            this.dir = file;
            this.focus = i;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Entry {
        final boolean dir;
        final File file;
        final long modified;
        final String name;
        final long size;

        Entry(File file, boolean z, long j, long j2) {
            this(file, z, j, j2, null);
        }

        Entry(File file, boolean z, long j, long j2, String str) {
            this.file = file;
            this.dir = z;
            this.size = j;
            this.modified = j2;
            this.name = str;
        }

        String label() {
            if (this.name != null) {
                return this.name;
            }
            String name = this.file.getName();
            return name.isEmpty() ? this.file.getAbsolutePath() : name;
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.mode = FinderChrome.viewMode(this, "files", FinderChrome.VIEW_ICON);
        this.sidebarShown = Prefs.get(this).getBoolean("finder_files_sidebar", true);
        this.previewShown = Prefs.get(this).getBoolean("finder_files_preview", true);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f), Ui.dp(this, 8.0f));
        linearLayout.addView(FinderChrome.trafficLights(this, new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.finish();
            }
        }, new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$onCreate$0();
            }
        }, new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$onCreate$1();
            }
        }));
        this.backButton = FinderChrome.toolbarButton(this, "‹", "Back");
        this.backButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayout.addView(this.backButton);
        this.forwardButton = FinderChrome.toolbarButton(this, "›", "Forward");
        this.forwardButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayout.addView(this.forwardButton);
        Button button = FinderChrome.toolbarButton(this, "◧", "Toggle sidebar");
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$4(view);
            }
        });
        linearLayout.addView(button);
        this.titleLabel = Ui.text(this, "Files", 16.0f, Ui.TEXT);
        this.titleLabel.setTypeface(Ui.typeface(this, 1));
        this.titleLabel.setSingleLine(true);
        this.titleLabel.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(this.titleLabel, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.segmentedHolder = new LinearLayout(this);
        linearLayout.addView(this.segmentedHolder);
        linearLayoutColumn.addView(linearLayout);
        linearLayoutColumn.addView(hairline());
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout2.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 4.0f), Ui.dp(this, 12.0f), Ui.dp(this, 8.0f));
        linearLayout2.addView(actionButton("New Folder", new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$5(view);
            }
        }));
        linearLayout2.addView(actionButton("New File", new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$6(view);
            }
        }));
        linearLayout2.addView(actionButton("Paste", new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$7(view);
            }
        }));
        linearLayout2.addView(actionButton("Hotspot", new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$8(view);
            }
        }));
        Button button2 = FinderChrome.toolbarButton(this, "⇅ Sort", "Sort and group");
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$9(view);
            }
        });
        linearLayout2.addView(button2);
        Button button3 = FinderChrome.toolbarButton(this, "◨", "Toggle preview pane");
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$10(view);
            }
        });
        linearLayout2.addView(button3);
        EditText editTextInput = Ui.input(this, "🔍 Search");
        this.searchInput = editTextInput;
        CustomIcons291.decorateSearch292(editTextInput);
        this.searchInput.setTextSize(14.0f);
        this.searchInput.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.FileManagerActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
                FileManagerActivity.this.query = charSequence == null ? "" : charSequence.toString().trim().toLowerCase(Locale.US);
                FileManagerActivity.this.applyFilterSortRender();
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
            }
        });
        linearLayout2.addView(this.searchInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutColumn.addView(linearLayout2);
        linearLayoutColumn.addView(hairline());
        Button button4 = Ui.button(this, "Allow access to all files", true);
        this.grantButton = button4;
        CustomIcons291.decorateGrantButton292(button4);
        this.grantButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$11(view);
            }
        });
        linearLayoutColumn.addView(this.grantButton, Ui.wrap(12, 8, 12, 0, this));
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
        linearLayout3.addView(this.sidebar, new LinearLayout.LayoutParams(Ui.dp(this, 168.0f), -1));
        linearLayout3.addView(vHairline());
        this.stage = new FrameLayout(this);
        this.stage.setBackgroundColor(Ui.BG);
        this.iconScroll = new ScrollView(this);
        this.iconBody = new LinearLayout(this);
        this.iconBody.setOrientation(1);
        this.iconBody.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f));
        this.iconScroll.addView(this.iconBody);
        this.stage.addView(this.iconScroll, new FrameLayout.LayoutParams(-1, -1));
        this.listScroll = new ScrollView(this);
        this.listBody = new LinearLayout(this);
        this.listBody.setOrientation(1);
        this.listScroll.addView(this.listBody);
        this.stage.addView(this.listScroll, new FrameLayout.LayoutParams(-1, -1));
        this.columnScroll = new HorizontalScrollView(this);
        this.columnBody = new LinearLayout(this);
        this.columnBody.setOrientation(0);
        this.columnScroll.addView(this.columnBody);
        this.stage.addView(this.columnScroll, new FrameLayout.LayoutParams(-1, -1));
        this.galleryBody = new LinearLayout(this);
        this.galleryBody.setOrientation(1);
        this.stage.addView(this.galleryBody, new FrameLayout.LayoutParams(-1, -1));
        this.cover = new FileCoverFlowView(this);
        this.cover.setListener(new FileCoverFlowView.Listener() { // from class: app.control.launcher.FileManagerActivity.2
            @Override // app.control.launcher.FileCoverFlowView.Listener
            public void onOpen(int i) {
                if (i >= 0 && i < FileManagerActivity.this.entries.size()) {
                    FileManagerActivity.this.openEntry((Entry) FileManagerActivity.this.entries.get(i));
                }
            }

            @Override // app.control.launcher.FileCoverFlowView.Listener
            public void onLongPress(int i) {
                if (i >= 0 && i < FileManagerActivity.this.entries.size()) {
                    FileManagerActivity.this.showActions(((Entry) FileManagerActivity.this.entries.get(i)).file);
                }
            }

            @Override // app.control.launcher.FileCoverFlowView.Listener
            public void onFocus(int i) {
                FileManagerActivity.this.focusIndex = Math.max(0, i);
                FileManagerActivity.this.updateStatus();
                FileManagerActivity.this.updatePreview();
                FileManagerActivity.this.loadThumbsAround(FileManagerActivity.this.focusIndex);
            }

            @Override // app.control.launcher.FileCoverFlowView.Listener
            public void onUpLevel() {
                FileManagerActivity.this.goBack();
            }
        });
        this.stage.addView(this.cover, new FrameLayout.LayoutParams(-1, -1));
        linearLayout3.addView(this.stage, new LinearLayout.LayoutParams(0, -1, 1.0f));
        this.previewPane = buildPreviewPane();
        linearLayout3.addView(vHairline());
        linearLayout3.addView(this.previewPane, new LinearLayout.LayoutParams(Ui.dp(this, 190.0f), -1));
        linearLayoutColumn.addView(linearLayout3, new LinearLayout.LayoutParams(-1, 0, 1.0f));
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
        rebuildSegmented();
        refreshAccessUi();
        applyChromeVisibility();
        setContentView(linearLayoutColumn);
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PATH);
        File file = stringExtra != null ? new File(stringExtra) : null;
        if (file != null && file.isDirectory()) {
            show(file);
        } else {
            showPlaces();
        }
        FinderEmbed.maybeShowFromIntent(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        moveTaskToBack(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1() {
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
    public /* synthetic */ void lambda$onCreate$2(View view) {
        FinderEmbed.handleToolbarBack(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        goForward();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        this.sidebarShown = !this.sidebarShown;
        Prefs.get(this).edit().putBoolean("finder_files_sidebar", this.sidebarShown).apply();
        applyChromeVisibility();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        promptNewFolder();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        promptNewFile();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        pasteHere();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        if (this.current == null) {
            toast("Open a folder first, then tap Hotspot to share it.");
        } else {
            shareOverHotspot(this.current);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        FinderChrome.showSortMenu(this, "files", new FinderChrome.SortListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda35
            @Override // app.control.launcher.FinderChrome.SortListener
            public final void onSortChanged() {
                FileManagerActivity.this.applyFilterSortRender();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        this.previewShown = !this.previewShown;
        Prefs.get(this).edit().putBoolean("finder_files_preview", this.previewShown).apply();
        applyChromeVisibility();
        updatePreview();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(View view) {
        try {
            startActivity(new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            try {
                startActivity(new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION"));
            } catch (Exception e2) {
            }
        }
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

    private Button actionButton(String str, View.OnClickListener onClickListener) {
        Button button = FinderChrome.toolbarButton(this, str, str);
        button.setTextSize(13.0f);
        button.setOnClickListener(onClickListener);
        CustomIcons291.decorateActionButton292(button);
        return button;
    }

    private LinearLayout buildPreviewPane() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(FinderChrome.sidebarColor());
        linearLayout.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f), Ui.dp(this, 14.0f));
        FrameLayout frameLayout = new FrameLayout(this);
        this.previewIcon = new FinderChrome.IconView(this, 0, "");
        frameLayout.addView(this.previewIcon, new FrameLayout.LayoutParams(Ui.dp(this, 110.0f), Ui.dp(this, 110.0f), 17));
        this.previewImage = new ImageView(this);
        this.previewImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.previewImage.setVisibility(8);
        frameLayout.addView(this.previewImage, new FrameLayout.LayoutParams(-1, Ui.dp(this, 140.0f)));
        linearLayout.addView(frameLayout);
        this.previewTitle = Ui.text(this, "", 15.0f, Ui.TEXT);
        this.previewTitle.setTypeface(Ui.typeface(this, 1));
        this.previewTitle.setGravity(17);
        this.previewTitle.setPadding(0, Ui.dp(this, 10.0f), 0, Ui.dp(this, 4.0f));
        linearLayout.addView(this.previewTitle);
        this.previewMeta = Ui.body(this, "");
        this.previewMeta.setTextSize(12.0f);
        this.previewMeta.setGravity(17);
        linearLayout.addView(this.previewMeta);
        Button button = Ui.button(this, "Open", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda32
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$buildPreviewPane$12(view);
            }
        });
        CustomIcons291.decoratePreviewButton292(button);
        linearLayout.addView(button, Ui.wrap(0, 12, 0, 0, this));
        Button button2 = Ui.button(this, "Get Info", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda33
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$buildPreviewPane$13(view);
            }
        });
        CustomIcons291.decoratePreviewButton292(button2);
        linearLayout.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Actions", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda34
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$buildPreviewPane$14(view);
            }
        });
        CustomIcons291.decoratePreviewButton292(button3);
        linearLayout.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPreviewPane$12(View view) {
        Entry entryFocused = focused();
        if (entryFocused != null) {
            openEntry(entryFocused);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPreviewPane$13(View view) {
        Entry entryFocused = focused();
        if (entryFocused != null) {
            showDetails(entryFocused);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildPreviewPane$14(View view) {
        Entry entryFocused = focused();
        if (entryFocused != null) {
            showActions(entryFocused.file);
        }
    }

    private void rebuildSegmented() {
        this.segmentedHolder.removeAllViews();
        this.segmentedHolder.addView(FinderChrome.segmented(this, new String[][]{new String[]{FinderChrome.VIEW_ICON, "⊞"}, new String[]{FinderChrome.VIEW_LIST, "☰"}, new String[]{FinderChrome.VIEW_COLUMN, "▥"}, new String[]{FinderChrome.VIEW_GALLERY, "▦"}, new String[]{FinderChrome.VIEW_COVER, "3D"}}, this.mode, new FinderChrome.ModeListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda44
            @Override // app.control.launcher.FinderChrome.ModeListener
            public final void onMode(String str) {
                FileManagerActivity.this.lambda$rebuildSegmented$15(str);
            }
        }));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$rebuildSegmented$15(String str) {
        FinderEmbed.onFinderViewMode(this, str);
        this.mode = str;
        FinderChrome.setViewMode(this, "files", str);
        rebuildSegmented();
        applyChromeVisibility();
        renderMode();
    }

    private void applyChromeVisibility() {
        if (this.sidebar != null) {
            this.sidebar.setVisibility(this.sidebarShown ? 0 : 8);
        }
        boolean z = (!this.previewShown || FinderChrome.VIEW_GALLERY.equals(this.mode) || FinderChrome.VIEW_COVER.equals(this.mode)) ? false : true;
        if (this.previewPane != null) {
            this.previewPane.setVisibility(z ? 0 : 8);
        }
        if (this.iconScroll != null) {
            this.iconScroll.setVisibility(FinderChrome.VIEW_ICON.equals(this.mode) ? 0 : 8);
            this.listScroll.setVisibility(FinderChrome.VIEW_LIST.equals(this.mode) ? 0 : 8);
            this.columnScroll.setVisibility(FinderChrome.VIEW_COLUMN.equals(this.mode) ? 0 : 8);
            this.galleryBody.setVisibility(FinderChrome.VIEW_GALLERY.equals(this.mode) ? 0 : 8);
            this.cover.setVisibility(FinderChrome.VIEW_COVER.equals(this.mode) ? 0 : 8);
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        FinderEmbed.onFinderResume(this);
        super.onResume();
        refreshAccessUi();
        this.pendingFocus = this.focusIndex;
        if (this.current == null) {
            if (!this.allEntries.isEmpty()) {
                showPlaces();
                return;
            }
            return;
        }
        show(this.current);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.thumbPool.shutdownNow();
        super.onDestroy();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (FinderEmbed.handleBack(this)) {
            return;
        }
        if (!this.history.isEmpty() || this.current != null) {
            goBack();
        } else {
            super.onBackPressed();
        }
    }

    private void refreshAccessUi() {
        if (this.grantButton != null) {
            this.grantButton.setVisibility(Environment.isExternalStorageManager() ? 8 : 0);
        }
    }

    private Entry focused() {
        if (this.entries.isEmpty()) {
            return null;
        }
        return this.entries.get(Math.max(0, Math.min(this.focusIndex, this.entries.size() - 1)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openEntry(Entry entry) {
        if (entry.dir) {
            this.history.push(new Crumb(this.current, this.focusIndex));
            this.forward.clear();
            this.pendingFocus = 0;
            show(entry.file);
            return;
        }
        openFile(entry.file);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void goBack() {
        if (!this.history.isEmpty()) {
            this.forward.push(new Crumb(this.current, this.focusIndex));
            Crumb crumbPop = this.history.pop();
            this.pendingFocus = crumbPop.focus;
            if (crumbPop.dir != null) {
                show(crumbPop.dir);
                return;
            } else {
                showPlaces();
                return;
            }
        }
        if (this.current != null) {
            this.forward.push(new Crumb(this.current, this.focusIndex));
            File parentFile = this.current.getParentFile();
            this.pendingFocus = 0;
            if (parentFile != null && !isPlacesRoot(this.current)) {
                show(parentFile);
            } else {
                showPlaces();
            }
        }
    }

    private void goForward() {
        if (this.forward.isEmpty()) {
            return;
        }
        this.history.push(new Crumb(this.current, this.focusIndex));
        Crumb crumbPop = this.forward.pop();
        this.pendingFocus = crumbPop.focus;
        if (crumbPop.dir != null) {
            show(crumbPop.dir);
        } else {
            showPlaces();
        }
    }

    private boolean isPlacesRoot(File file) {
        Iterator<Entry> it = placeEntries().iterator();
        while (it.hasNext()) {
            if (it.next().file.getAbsolutePath().equals(file.getAbsolutePath())) {
                return true;
            }
        }
        return false;
    }

    private List<Entry> placeEntries() {
        ArrayList arrayList = new ArrayList();
        HashSet hashSet = new HashSet();
        addPlace(arrayList, hashSet, "Download", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS));
        addPlace(arrayList, hashSet, "Documents", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS));
        addPlace(arrayList, hashSet, "Pictures", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES));
        addPlace(arrayList, hashSet, "DCIM", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM));
        addPlace(arrayList, hashSet, "Music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC));
        addPlace(arrayList, hashSet, "Movies", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES));
        addPlace(arrayList, hashSet, "Internal storage", Environment.getExternalStorageDirectory());
        addPlace(arrayList, hashSet, "Control downloads", getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS));
        addPlace(arrayList, hashSet, "Control private files", getFilesDir());
        String[] strArr = {"/storage", "/data/local/tmp", "/sdcard", "/system", "/vendor", "/product", "/apex", SharePayload.PAGE_PATH};
        for (int i = 0; i < 8; i++) {
            String str = strArr[i];
            addPlace(arrayList, hashSet, str, new File(str));
        }
        return arrayList;
    }

    private void addPlace(List<Entry> list, Set<String> set, String str, File file) {
        String absolutePath;
        if (file == null) {
            return;
        }
        try {
            absolutePath = file.getCanonicalPath();
        } catch (Exception e) {
            absolutePath = file.getAbsolutePath();
        }
        if (set.add(absolutePath)) {
            if (file.exists() || !str.startsWith(SharePayload.PAGE_PATH)) {
                list.add(new Entry(file, true, 0L, file.lastModified(), str));
            }
        }
    }

    private void showPlaces() {
        this.current = null;
        this.viaBridge = false;
        this.listGeneration++;
        this.titleLabel.setText("Places");
        renderEntries(placeEntries());
    }

    private void show(final File file) {
        FinderEmbed.onFinderDir(this, file);
        if (this.current != null && file.getAbsolutePath().equals(this.current.getAbsolutePath())) {
            this.pendingFocus = this.focusIndex;
        }
        this.current = file;
        int i = this.listGeneration + 1;
        this.listGeneration = i;
        this.titleLabel.setText(file.getName().isEmpty() ? file.getAbsolutePath() : file.getName());
        this.allEntries = new ArrayList();
        this.entries = new ArrayList();
        renderMode();
        updateStatus("Listing…");
        new Thread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda31
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$show$17(file, i);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$show$17(final File file, final int i) {
        List<Entry> listBridgeList = bridgeList(file);
        final boolean z = listBridgeList != null;
        if (listBridgeList == null) {
            listBridgeList = directList(file);
        }
        final List<Entry> list = listBridgeList;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$show$16(i, z, list, file);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$show$16(int i, boolean z, List list, File file) {
        String str;
        if (i != this.listGeneration || isFinishing()) {
            return;
        }
        this.viaBridge = z;
        if (list == null) {
            this.allEntries = new ArrayList();
            this.entries = new ArrayList();
            if (!file.exists() && Environment.isExternalStorageManager()) {
                str = "This folder does not exist on this phone yet.";
            } else {
                str = "Neither Control nor the shell bridge can list this folder. All-files access opens shared storage; other apps' private folders stay closed.";
            }
            renderMode();
            updateStatus(str);
            return;
        }
        renderEntries(list);
    }

    private List<Entry> bridgeList(File file) {
        ShellBridgeClient.Response responseListDir = ShellBridgeClient.listDir(this, file.getAbsolutePath());
        if (!responseListDir.ok) {
            return null;
        }
        try {
            JSONArray jSONArrayOptJSONArray = new JSONObject(responseListDir.text).optJSONArray("entries");
            if (jSONArrayOptJSONArray == null) {
                return null;
            }
            ArrayList arrayList = new ArrayList();
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    String strOptString = jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "");
                    if (!strOptString.isEmpty()) {
                        arrayList.add(new Entry(new File(file, strOptString), jSONObjectOptJSONObject.optBoolean("dir"), jSONObjectOptJSONObject.optLong(FinderChrome.SORT_SIZE), jSONObjectOptJSONObject.optLong("modified")));
                    }
                }
            }
            return arrayList;
        } catch (Exception e) {
            return null;
        }
    }

    private List<Entry> directList(File file) {
        File[] fileArrListFiles = file.listFiles();
        if (fileArrListFiles == null) {
            return null;
        }
        ArrayList arrayList = new ArrayList();
        for (File file2 : fileArrListFiles) {
            arrayList.add(new Entry(file2, file2.isDirectory(), file2.length(), file2.lastModified()));
        }
        return arrayList;
    }

    private void renderEntries(List<Entry> list) {
        this.allEntries = list;
        applyFilterSortRender();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:23:0x0069  */
    public void applyFilterSortRender() {
        Comparator comparatorComparingLong;
        ArrayList arrayList = new ArrayList();
        for (Entry entry : this.allEntries) {
            if (this.query.isEmpty() || entry.label().toLowerCase(Locale.US).contains(this.query)) {
                arrayList.add(entry);
            }
        }
        String strSortKey = FinderChrome.sortKey(this, "files");
        boolean zSortAscending = FinderChrome.sortAscending(this, "files");
        switch (strSortKey) {
            case "date":
                comparatorComparingLong = Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda25
                    @Override // java.util.function.ToLongFunction
                    public final long applyAsLong(Object obj) {
                        return ((FileManagerActivity.Entry) obj).modified;
                    }
                });
                break;
            case "size":
                comparatorComparingLong = Comparator.comparingLong(new ToLongFunction() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda26
                    @Override // java.util.function.ToLongFunction
                    public final long applyAsLong(Object obj) {
                        return ((FileManagerActivity.Entry) obj).size;
                    }
                });
                break;
            case "type":
                comparatorComparingLong = Comparator.comparing(new Function() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda27
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return FileManagerActivity.this.lambda$applyFilterSortRender$20((FileManagerActivity.Entry) obj);
                    }
                });
                break;
            default:
                comparatorComparingLong = Comparator.comparing(new Function() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda28
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return ((FileManagerActivity.Entry) obj).label().toLowerCase(Locale.US);
                    }
                });
                break;
        }
        if (!zSortAscending) {
            comparatorComparingLong = comparatorComparingLong.reversed();
        }
        arrayList.sort(Comparator.comparing(new Function() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda29
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(!((FileManagerActivity.Entry) obj).dir);
            }
        }).thenComparing(comparatorComparingLong));
        this.entries = arrayList;
        this.focusIndex = Math.max(0, Math.min(this.pendingFocus, Math.max(0, this.entries.size() - 1)));
        this.pendingFocus = 0;
        renderSidebar();
        renderPathBar();
        renderMode();
        updateStatus();
        updatePreview();
        loadThumbsAround(this.focusIndex);
        this.backButton.setAlpha((this.history.isEmpty() && this.current == null) ? 0.35f : 1.0f);
        this.forwardButton.setAlpha(this.forward.isEmpty() ? 0.35f : 1.0f);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ String lambda$applyFilterSortRender$20(Entry entry) {
        return kindName(entry).toLowerCase(Locale.US);
    }

    private String groupName(Entry entry) {
        if (FinderChrome.SORT_TYPE.equals(FinderChrome.sortKey(this, "files"))) {
            return kindName(entry);
        }
        if (entry.dir) {
            return "Folders";
        }
        long jCurrentTimeMillis = System.currentTimeMillis() - entry.modified;
        if (jCurrentTimeMillis < DateUtils.MILLIS_PER_DAY) {
            return "Today";
        }
        if (jCurrentTimeMillis < 604800000) {
            return "Previous 7 Days";
        }
        return jCurrentTimeMillis < 2592000000L ? "Previous 30 Days" : "Earlier";
    }

    private String kindName(Entry entry) {
        if (entry.dir) {
            return "Folder";
        }
        switch (iconKind(entry)) {
            case 2:
                return "Image";
            case 3:
                return "Audio";
            case 4:
                return "Movie";
            case 5:
                return "Archive";
            case 6:
                return "App";
            case 7:
                return "Text";
            default:
                String strExtension = FileKinds.extension(entry.file);
                if (strExtension.isEmpty()) {
                    return "Document";
                }
                return strExtension.toUpperCase(Locale.US) + " Document";
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:152:0x0259  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private int iconKind(Entry entry) {
        byte b = 0;
        if (entry.dir) {
            return 0;
        }
        String strExtension = FileKinds.extension(entry.file);
        switch (strExtension.hashCode()) {
            case 99:
                if (!strExtension.equals("c")) {
                    b = -1;
                } else {
                    b = 39;
                }
                break;
            case 1827:
                if (!strExtension.equals(ArchiveStreamFactory.SEVEN_Z)) {
                    b = -1;
                } else {
                    b = 21;
                }
                break;
            case 3315:
                if (!strExtension.equals(CompressorStreamFactory.GZIP)) {
                    b = -1;
                } else {
                    b = 23;
                }
                break;
            case 3401:
                if (!strExtension.equals("js")) {
                    b = -1;
                } else {
                    b = 36;
                }
                break;
            case 3433:
                if (!strExtension.equals("kt")) {
                    b = -1;
                } else {
                    b = 38;
                }
                break;
            case 3479:
                if (!strExtension.equals("md")) {
                    b = -1;
                } else {
                    b = 29;
                }
                break;
            case 3593:
                if (!strExtension.equals("py")) {
                    b = -1;
                } else {
                    b = 41;
                }
                break;
            case 3669:
                if (!strExtension.equals("sh")) {
                    b = -1;
                } else {
                    b = 42;
                }
                break;
            case 3842:
                if (!strExtension.equals(CompressorStreamFactory.XZ)) {
                    b = -1;
                } else {
                    b = 25;
                }
                break;
            case 52316:
                if (!strExtension.equals("3gp")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 96323:
                if (!strExtension.equals("aac")) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case 96796:
                if (!strExtension.equals(ArchiveStreamFactory.APK)) {
                    b = -1;
                } else {
                    b = 27;
                }
                break;
            case 96980:
                if (!strExtension.equals("avi")) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 97669:
                if (!strExtension.equals("bmp")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 98010:
                if (!strExtension.equals("bz2")) {
                    b = -1;
                } else {
                    b = 24;
                }
                break;
            case 98723:
                if (!strExtension.equals("cpp")) {
                    b = -1;
                } else {
                    b = 40;
                }
                break;
            case 98819:
                if (!strExtension.equals("css")) {
                    b = -1;
                } else {
                    b = 35;
                }
                break;
            case 98822:
                if (!strExtension.equals("csv")) {
                    b = -1;
                } else {
                    b = 43;
                }
                break;
            case 102340:
                if (!strExtension.equals("gif")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 103649:
                if (!strExtension.equals("htm")) {
                    b = -1;
                } else {
                    b = 34;
                }
                break;
            case 104420:
                if (!strExtension.equals("ini")) {
                    b = -1;
                } else {
                    b = 46;
                }
                break;
            case 105441:
                if (!strExtension.equals("jpg")) {
                    b = -1;
                }
                break;
            case 106458:
                if (!strExtension.equals("m4a")) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 107332:
                if (!strExtension.equals("log")) {
                    b = -1;
                } else {
                    b = 30;
                }
                break;
            case 108184:
                if (!strExtension.equals("mkv")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case 108272:
                if (!strExtension.equals("mp3")) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case 108273:
                if (!strExtension.equals("mp4")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 108308:
                if (!strExtension.equals("mov")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case 109967:
                if (!strExtension.equals("ogg")) {
                    b = -1;
                } else {
                    b = 17;
                }
                break;
            case 111145:
                if (!strExtension.equals("png")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 112675:
                if (!strExtension.equals("rar")) {
                    b = -1;
                } else {
                    b = 26;
                }
                break;
            case 114126:
                if (!strExtension.equals("sql")) {
                    b = -1;
                } else {
                    b = 47;
                }
                break;
            case 114597:
                if (!strExtension.equals(ArchiveStreamFactory.TAR)) {
                    b = -1;
                } else {
                    b = 22;
                }
                break;
            case 115312:
                if (!strExtension.equals("txt")) {
                    b = -1;
                } else {
                    b = 28;
                }
                break;
            case 117484:
                if (!strExtension.equals("wav")) {
                    b = -1;
                } else {
                    b = 18;
                }
                break;
            case 118807:
                if (!strExtension.equals("xml")) {
                    b = -1;
                } else {
                    b = 32;
                }
                break;
            case 119768:
                if (!strExtension.equals("yml")) {
                    b = -1;
                } else {
                    b = 45;
                }
                break;
            case 120609:
                if (!strExtension.equals(ArchiveStreamFactory.ZIP)) {
                    b = -1;
                } else {
                    b = 20;
                }
                break;
            case 3145576:
                if (!strExtension.equals("flac")) {
                    b = -1;
                } else {
                    b = 19;
                }
                break;
            case 3198679:
                if (!strExtension.equals("heic")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 3198682:
                if (!strExtension.equals("heif")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 3213227:
                if (!strExtension.equals("html")) {
                    b = -1;
                } else {
                    b = 33;
                }
                break;
            case 3254818:
                if (!strExtension.equals("java")) {
                    b = -1;
                } else {
                    b = 37;
                }
                break;
            case 3268712:
                if (!strExtension.equals("jpeg")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case 3271912:
                if (!strExtension.equals("json")) {
                    b = -1;
                } else {
                    b = 31;
                }
                break;
            case 3645337:
                if (!strExtension.equals("webm")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case 3645340:
                if (!strExtension.equals("webp")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 3701415:
                if (!strExtension.equals("yaml")) {
                    b = -1;
                } else {
                    b = 44;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
                return 2;
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
            case 13:
                return 4;
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
                return 3;
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
                return 5;
            case 27:
                return 6;
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
            case EACTags.APPLICATION_EFFECTIVE_DATE /* 37 */:
            case EACTags.CARD_EFFECTIVE_DATE /* 38 */:
            case EACTags.INTERCHANGE_CONTROL /* 39 */:
            case 40:
            case EACTags.INTERCHANGE_PROFILE /* 41 */:
            case EACTags.CURRENCY_CODE /* 42 */:
            case EACTags.DATE_OF_BIRTH /* 43 */:
            case EACTags.CARDHOLDER_NATIONALITY /* 44 */:
            case EACTags.LANGUAGE_PREFERENCES /* 45 */:
            case 46:
            case 47:
                return 7;
            default:
                return 1;
        }
    }

    private void renderSidebar() {
        this.sidebarBody.removeAllViews();
        List<Entry> listPlaceEntries = placeEntries();
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Favorites"));
        int iMin = Math.min(6, listPlaceEntries.size());
        for (int i = 0; i < iMin; i++) {
            this.sidebarBody.addView(sidebarPlace(listPlaceEntries.get(i)));
        }
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Locations"));
        while (iMin < listPlaceEntries.size()) {
            this.sidebarBody.addView(sidebarPlace(listPlaceEntries.get(iMin)));
            iMin++;
        }
        FinderFiles.addControlFolders(this, this.sidebarBody);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:32:0x006d  */
    private View sidebarPlace(final Entry entry) {
        String str;
        boolean z = this.current != null && this.current.getAbsolutePath().equals(entry.file.getAbsolutePath());
        switch (entry.label()) {
            case "Download":
                str = "⬇";
                break;
            case "Documents":
                str = "📄";
                break;
            case "Pictures":
            case "DCIM":
                str = "🖼";
                break;
            case "Music":
                str = "♪";
                break;
            case "Movies":
                str = "🎬";
                break;
            case "Internal storage":
                str = "💾";
                break;
            default:
                str = "📁";
                break;
        }
        return FinderChrome.sidebarRow(this, str, entry.label(), 0, z, new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda43
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$sidebarPlace$23(entry);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$sidebarPlace$23(Entry entry) {
        this.history.push(new Crumb(this.current, this.focusIndex));
        this.forward.clear();
        this.pendingFocus = 0;
        show(entry.file);
    }

    private void renderPathBar() {
        this.pathBar.removeAllViews();
        this.pathBar.addView(pathChip("Places", this.current == null, new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda50
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$renderPathBar$24();
            }
        }));
        if (this.current == null) {
            return;
        }
        ArrayList<File> arrayList = new ArrayList();
        for (File parentFile = this.current; parentFile != null; parentFile = parentFile.getParentFile()) {
            arrayList.add(0, parentFile);
        }
        for (final File file : arrayList) {
            TextView textViewText = Ui.text(this, "›", 13.0f, Ui.DIM);
            textViewText.setPadding(Ui.dp(this, 3.0f), 0, Ui.dp(this, 3.0f), 0);
            this.pathBar.addView(textViewText);
            String absolutePath = file.getName().isEmpty() ? file.getAbsolutePath() : file.getName();
            final boolean zEquals = file.getAbsolutePath().equals(this.current.getAbsolutePath());
            this.pathBar.addView(pathChip(absolutePath, zEquals, new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda51
                @Override // java.lang.Runnable
                public final void run() {
                    FileManagerActivity.this.lambda$renderPathBar$25(zEquals, file);
                }
            }));
        }
        if (this.viaBridge) {
            this.pathBar.addView(Ui.text(this, "  · via bridge", 12.0f, Ui.DIM));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderPathBar$24() {
        this.history.push(new Crumb(this.current, this.focusIndex));
        this.forward.clear();
        showPlaces();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderPathBar$25(boolean z, File file) {
        if (!z) {
            this.history.push(new Crumb(this.current, this.focusIndex));
            this.forward.clear();
            this.pendingFocus = 0;
            show(file);
        }
    }

    private TextView pathChip(String str, boolean z, final Runnable runnable) {
        TextView textViewText = Ui.text(this, str, 13.0f, z ? Ui.TEXT : Ui.DIM);
        if (z) {
            textViewText.setTypeface(Ui.typeface(this, 1));
        }
        textViewText.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 3.0f), Ui.dp(this, 6.0f), Ui.dp(this, 3.0f));
        textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda52
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                runnable.run();
            }
        });
        return textViewText;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateStatus() {
        updateStatus(null);
    }

    private void updateStatus(String str) {
        if (this.statusLabel == null) {
            return;
        }
        if (str != null) {
            this.statusLabel.setText(str);
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(this.entries.size()).append(this.entries.size() == 1 ? " item" : " items");
        Entry entryFocused = focused();
        if (entryFocused != null) {
            sb.append("  ·  ").append(entryFocused.label());
            if (!entryFocused.dir) {
                sb.append("  ·  ").append(fmtBytes(entryFocused.size));
            }
        }
        if (!this.query.isEmpty()) {
            sb.append("  ·  matching “").append(this.query).append("”");
        }
        if (!Environment.isExternalStorageManager()) {
            sb.append("  ·  limited view (no all-files access)");
        }
        this.statusLabel.setText(sb.toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePreview() {
        if (this.previewTitle == null) {
            return;
        }
        Entry entryFocused = focused();
        String upperCase = "";
        if (entryFocused == null) {
            this.previewTitle.setText("No selection");
            this.previewMeta.setText("");
            this.previewImage.setVisibility(8);
            this.previewIcon.setVisibility(0);
            return;
        }
        this.previewTitle.setText(entryFocused.label());
        StringBuilder sb = new StringBuilder();
        sb.append(kindName(entryFocused)).append('\n');
        if (!entryFocused.dir) {
            sb.append(fmtBytes(entryFocused.size)).append('\n');
        }
        sb.append("Modified ").append(fmtDate(entryFocused.modified)).append('\n');
        sb.append(entryFocused.file.getAbsolutePath());
        this.previewMeta.setText(sb.toString());
        Bitmap bitmap = this.thumbs.get(entryFocused.file.getAbsolutePath() + "@" + entryFocused.modified);
        if (bitmap != null) {
            this.previewImage.setImageBitmap(bitmap);
            this.previewImage.setVisibility(0);
            this.previewIcon.setVisibility(8);
            return;
        }
        this.previewImage.setVisibility(8);
        this.previewIcon.setVisibility(0);
        this.previewPane.indexOfChild((View) this.previewIcon.getParent());
        FrameLayout frameLayout = (FrameLayout) this.previewIcon.getParent();
        frameLayout.removeView(this.previewIcon);
        int iIconKind = iconKind(entryFocused);
        if (!entryFocused.dir) {
            upperCase = FileKinds.extension(entryFocused.file).toUpperCase(Locale.US);
        }
        this.previewIcon = new FinderChrome.IconView(this, iIconKind, upperCase);
        frameLayout.addView(this.previewIcon, 0, new FrameLayout.LayoutParams(Ui.dp(this, 110.0f), Ui.dp(this, 110.0f), 17));
    }

    private void select(int i, boolean z) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        boolean z2 = z && i == this.lastTapIndex && jCurrentTimeMillis - this.lastTapAt < 450;
        this.lastTapAt = jCurrentTimeMillis;
        this.lastTapIndex = i;
        this.focusIndex = i;
        if (z2 && i >= 0 && i < this.entries.size()) {
            this.lastTapIndex = -1;
            openEntry(this.entries.get(i));
        } else {
            renderMode();
            updateStatus();
            updatePreview();
            loadThumbsAround(this.focusIndex);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:17:0x003a  */
    private void renderMode() {
        applyChromeVisibility();
        this.iconViews.clear();
        switch (this.mode) {
            case "list":
                renderList();
                break;
            case "column":
                renderColumns();
                break;
            case "gallery":
                renderGallery();
                break;
            case "cover":
                renderCover();
                break;
            default:
                renderIcons();
                break;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r11v1, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r4v0 */
    /* JADX WARN: Type inference failed for: r4v1, types: [java.lang.Object] */
    /* JADX WARN: Type inference failed for: r4v2 */
    /* JADX WARN: Type inference failed for: r4v4 */
    /* JADX WARN: Type inference failed for: r4v5 */
    /* JADX WARN: Type inference failed for: r4v6 */
    /* JADX WARN: Type inference failed for: r4v7 */
    private void renderIcons() {
        String str;
        this.iconBody.removeAllViews();
        if (this.entries.isEmpty()) {
            LinearLayout linearLayout = this.iconBody;
            if (this.query.isEmpty()) {
                str = "Empty folder.";
            } else {
                str = "Nothing matches “" + this.query + "”.";
            }
            linearLayout.addView(Ui.body(this, str));
            return;
        }
        boolean zGrouping = FinderChrome.grouping(this, "files");
        String r4 = null;
        LinearLayout linearLayout2 = null;
        int i = 0;
        int i2 = 0;
        while (i < this.entries.size()) {
            Entry entry = this.entries.get(i);
            var r5 = r4;
            if (zGrouping) {
                var GroupName = groupName(entry);
                boolean zEquals = GroupName.equals(r4);
                r5 = r4;
                if (!zEquals) {
                    this.iconBody.addView(FinderChrome.groupHeader(this, GroupName));
                    linearLayout2 = null;
                    i2 = 0;
                    r5 = GroupName;
                }
            }
            if (linearLayout2 == null || i2 >= 4) {
                linearLayout2 = new LinearLayout(this);
                linearLayout2.setOrientation(0);
                this.iconBody.addView(linearLayout2);
                i2 = 0;
            }
            linearLayout2.addView(iconCell(entry, i), new LinearLayout.LayoutParams(0, -2, 1.0f));
            i2++;
            i++;
            r4 = r5;
        }
        while (linearLayout2 != null && i2 < 4 && i2 > 0) {
            linearLayout2.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
            i2++;
        }
    }

    private View iconCell(final Entry entry, final int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(1);
        linearLayout.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 10.0f), Ui.dp(this, 4.0f), Ui.dp(this, 10.0f));
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US));
        Bitmap bitmap = this.thumbs.get(entry.file.getAbsolutePath() + "@" + entry.modified);
        if (bitmap != null) {
            iconView.setThumb(bitmap);
        }
        this.iconViews.put(Integer.valueOf(i), iconView);
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 62.0f), Ui.dp(this, 62.0f)));
        TextView textViewText = Ui.text(this, entry.label(), 12.0f, Ui.TEXT);
        textViewText.setGravity(17);
        textViewText.setMaxLines(2);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        textViewText.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 3.0f), Ui.dp(this, 4.0f), Ui.dp(this, 2.0f));
        if (i == this.focusIndex) {
            textViewText.setBackground(Ui.rounded(this, Ui.ACCENT, 4.0f));
            textViewText.setTextColor(Ui.ACCENT_INK);
        }
        linearLayout.addView(textViewText);
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$iconCell$27(i, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda42
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return FileManagerActivity.this.lambda$iconCell$28(i, entry, view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$iconCell$27(int i, View view) {
        select(i, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$iconCell$28(int i, Entry entry, View view) {
        this.focusIndex = i;
        showActions(entry.file);
        return true;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r3v15 */
    /* JADX WARN: Type inference failed for: r3v16, types: [java.lang.Object] */
    /* JADX WARN: Type inference failed for: r3v17 */
    /* JADX WARN: Type inference failed for: r3v19 */
    /* JADX WARN: Type inference failed for: r3v22 */
    /* JADX WARN: Type inference failed for: r5v6, types: [java.lang.String] */
    private void renderList() {
        String str;
        this.listBody.removeAllViews();
        LinearLayout linearLayout = new LinearLayout(this);
        int i = 0;
        linearLayout.setOrientation(0);
        linearLayout.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f), Ui.dp(this, 6.0f));
        linearLayout.addView(listHeaderCell("Name", FinderChrome.SORT_NAME, 0, 1.0f));
        linearLayout.addView(listHeaderCell("Date Modified", FinderChrome.SORT_DATE, Ui.dp(this, 86.0f), SkyCycle.ICE_SOLID_C));
        linearLayout.addView(listHeaderCell("Size", FinderChrome.SORT_SIZE, Ui.dp(this, SkyCycle.ICE_SOLID_C), SkyCycle.ICE_SOLID_C));
        linearLayout.addView(listHeaderCell("Kind", FinderChrome.SORT_TYPE, Ui.dp(this, SkyCycle.ICE_SOLID_C), SkyCycle.ICE_SOLID_C));
        this.listBody.addView(linearLayout);
        this.listBody.addView(hairline());
        if (this.entries.isEmpty()) {
            if (this.query.isEmpty()) {
                str = "Empty folder.";
            } else {
                str = "Nothing matches “" + this.query + "”.";
            }
            TextView textViewBody = Ui.body(this, str);
            textViewBody.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f));
            this.listBody.addView(textViewBody);
            return;
        }
        boolean zGrouping = FinderChrome.grouping(this, "files");
        String r3 = null;
        while (i < this.entries.size()) {
            Entry entry = this.entries.get(i);
            if (zGrouping) {
                var GroupName = groupName(entry);
                if (!GroupName.equals(r3)) {
                    TextView textViewGroupHeader = FinderChrome.groupHeader(this, GroupName);
                    textViewGroupHeader.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 2.0f));
                    this.listBody.addView(textViewGroupHeader);
                    r3 = GroupName;
                }
            }
            this.listBody.addView(listRow(entry, i));
            int i2 = i % 2;
            i++;
            r3 = r3;
        }
    }

    private TextView listHeaderCell(String str, final String str2, int i, float f) {
        String str3;
        final String strSortKey = FinderChrome.sortKey(this, "files");
        final boolean zSortAscending = FinderChrome.sortAscending(this, "files");
        if (str2.equals(strSortKey)) {
            str3 = zSortAscending ? "  ▲" : "  ▼";
        } else {
            str3 = "";
        }
        TextView textViewText = Ui.text(this, str + str3, 12.0f, Ui.DIM);
        textViewText.setTypeface(Ui.typeface(this, 1));
        textViewText.setLayoutParams(new LinearLayout.LayoutParams(i, -2, f));
        textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda39
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$listHeaderCell$29(str2, strSortKey, zSortAscending, view);
            }
        });
        return textViewText;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$listHeaderCell$29(String str, String str2, boolean z, View view) {
        if (str.equals(str2)) {
            Prefs.get(this).edit().putBoolean("finder_sort_asc_files", !z).apply();
        } else {
            Prefs.get(this).edit().putString("finder_sort_files", str).apply();
        }
        applyFilterSortRender();
    }

    private View listRow(final Entry entry, final int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 5.0f), Ui.dp(this, 12.0f), Ui.dp(this, 5.0f));
        if (i == this.focusIndex) {
            linearLayout.setBackgroundColor(Ui.ACCENT);
        } else if (i % 2 == 1) {
            linearLayout.setBackgroundColor(FinderChrome.withAlpha(Ui.SURFACE2, 102));
        }
        int i2 = i == this.focusIndex ? Ui.ACCENT_INK : Ui.TEXT;
        int i3 = i == this.focusIndex ? Ui.ACCENT_INK : Ui.DIM;
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US));
        Bitmap bitmap = this.thumbs.get(entry.file.getAbsolutePath() + "@" + entry.modified);
        if (bitmap != null) {
            iconView.setThumb(bitmap);
        }
        this.iconViews.put(Integer.valueOf(i), iconView);
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 26.0f), Ui.dp(this, 26.0f)));
        TextView textViewText = Ui.text(this, entry.label(), 14.0f, i2);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        textViewText.setPadding(Ui.dp(this, 8.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(Ui.text(this, fmtDate(entry.modified), 12.0f, i3), new LinearLayout.LayoutParams(Ui.dp(this, 86.0f), -2));
        linearLayout.addView(Ui.text(this, entry.dir ? "—" : fmtBytes(entry.size), 12.0f, i3), new LinearLayout.LayoutParams(Ui.dp(this, SkyCycle.ICE_SOLID_C), -2));
        TextView textViewText2 = Ui.text(this, kindName(entry), 12.0f, i3);
        textViewText2.setSingleLine(true);
        textViewText2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(textViewText2, new LinearLayout.LayoutParams(Ui.dp(this, SkyCycle.ICE_SOLID_C), -2));
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$listRow$30(i, view);
            }
        });
        linearLayout.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda47
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return FileManagerActivity.this.lambda$listRow$31(i, entry, view);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$listRow$30(int i, View view) {
        select(i, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$listRow$31(int i, Entry entry, View view) {
        this.focusIndex = i;
        showActions(entry.file);
        return true;
    }

    private void renderColumns() {
        List<Entry> listDirectList;
        String absolutePath;
        this.columnBody.removeAllViews();
        ArrayList arrayList = new ArrayList();
        if (this.current != null) {
            for (File parentFile = this.current; parentFile != null; parentFile = parentFile.getParentFile()) {
                arrayList.add(0, parentFile);
            }
        }
        if (arrayList.isEmpty()) {
            this.columnBody.addView(columnView(placeEntries(), null, true));
            return;
        }
        int i = 0;
        while (i < arrayList.size()) {
            File file = (File) arrayList.get(i);
            boolean z = i == arrayList.size() - 1;
            if (z) {
                listDirectList = this.entries;
                Entry entryFocused = focused();
                absolutePath = entryFocused == null ? null : entryFocused.file.getAbsolutePath();
            } else {
                listDirectList = directList(file);
                if (listDirectList == null) {
                    listDirectList = new ArrayList<>();
                }
                absolutePath = ((File) arrayList.get(i + 1)).getAbsolutePath();
            }
            this.columnBody.addView(columnView(listDirectList, absolutePath, z));
            this.columnBody.addView(vHairline());
            i++;
        }
        this.columnScroll.post(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda37
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$renderColumns$32();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderColumns$32() {
        this.columnScroll.fullScroll(66);
    }

    private View columnView(List<Entry> list, String str, final boolean z) {
        boolean z2;
        ScrollView scrollView = new ScrollView(this);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f));
        if (list.isEmpty()) {
            linearLayout.addView(Ui.body(this, "Empty"));
        }
        for (int i = 0; i < list.size(); i++) {
            final int fi = i;
            final Entry entry = list.get(i);
            if (str != null && str.equals(entry.file.getAbsolutePath())) {
                z2 = true;
            } else {
                z2 = false;
            }
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setOrientation(0);
            linearLayout2.setGravity(16);
            linearLayout2.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f));
            if (z2) {
                linearLayout2.setBackground(Ui.rounded(this, Ui.ACCENT, 6.0f));
            }
            linearLayout2.addView(new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US)), new LinearLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f)));
            TextView textViewText = Ui.text(this, entry.label(), 14.0f, z2 ? Ui.ACCENT_INK : Ui.TEXT);
            textViewText.setSingleLine(true);
            textViewText.setEllipsize(TextUtils.TruncateAt.END);
            textViewText.setPadding(Ui.dp(this, 7.0f), 0, Ui.dp(this, 4.0f), 0);
            linearLayout2.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
            if (entry.dir) {
                linearLayout2.addView(Ui.text(this, "›", 15.0f, z2 ? Ui.ACCENT_INK : Ui.DIM));
            }
            linearLayout2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda48
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$columnView$33(z, fi, entry, view);
                }
            });
            linearLayout2.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda49
                @Override // android.view.View.OnLongClickListener
                public final boolean onLongClick(View view) {
                    return FileManagerActivity.this.lambda$columnView$34(entry, view);
                }
            });
            linearLayout.addView(linearLayout2);
        }
        scrollView.addView(linearLayout);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 230.0f), -1));
        return scrollView;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$columnView$33(boolean z, int i, Entry entry, View view) {
        if (z) {
            select(i, true);
        } else if (entry.dir) {
            this.history.push(new Crumb(this.current, this.focusIndex));
            this.forward.clear();
            this.pendingFocus = 0;
            show(entry.file);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$columnView$34(Entry entry, View view) {
        showActions(entry.file);
        return true;
    }

    private void renderGallery() {
        String str;
        this.galleryBody.removeAllViews();
        final Entry entryFocused = focused();
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        int i = 0;
        if (entryFocused == null) {
            linearLayout.addView(Ui.body(this, "Empty folder."));
        } else {
            Bitmap bitmap = this.thumbs.get(entryFocused.file.getAbsolutePath() + "@" + entryFocused.modified);
            if (bitmap != null) {
                ImageView imageView = new ImageView(this);
                imageView.setImageBitmap(bitmap);
                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                linearLayout.addView(imageView, new LinearLayout.LayoutParams(-1, Ui.dp(this, 300.0f)));
            } else {
                linearLayout.addView(new FinderChrome.IconView(this, iconKind(entryFocused), entryFocused.dir ? "" : FileKinds.extension(entryFocused.file).toUpperCase(Locale.US)), new LinearLayout.LayoutParams(Ui.dp(this, 180.0f), Ui.dp(this, 180.0f)));
            }
            TextView textViewText = Ui.text(this, entryFocused.label(), 17.0f, Ui.TEXT);
            textViewText.setTypeface(Ui.typeface(this, 1));
            textViewText.setGravity(17);
            textViewText.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 2.0f));
            linearLayout.addView(textViewText);
            String strKindName = kindName(entryFocused);
            if (entryFocused.dir) {
                str = "";
            } else {
                str = "  ·  " + fmtBytes(entryFocused.size);
            }
            TextView textViewBody = Ui.body(this, strKindName + str + "  ·  " + fmtDate(entryFocused.modified));
            textViewBody.setGravity(17);
            linearLayout.addView(textViewBody);
            LinearLayout linearLayoutRow = Ui.row(this);
            linearLayoutRow.setGravity(17);
            Button button = Ui.button(this, "Open", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$renderGallery$35(entryFocused, view);
                }
            });
            linearLayoutRow.addView(button);
            Button button2 = Ui.button(this, "Actions", false);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda3
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$renderGallery$36(entryFocused, view);
                }
            });
            linearLayoutRow.addView(button2);
            linearLayout.addView(linearLayoutRow, Ui.wrap(16, 10, 16, 0, this));
        }
        this.galleryBody.addView(linearLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        float f = 8.0f;
        linearLayout2.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 8.0f), Ui.dp(this, 10.0f), Ui.dp(this, 8.0f));
        while (i < this.entries.size()) {
            final Entry entry = this.entries.get(i);
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(1);
            linearLayout3.setGravity(1);
            linearLayout3.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 4.0f), Ui.dp(this, 6.0f), Ui.dp(this, 4.0f));
            if (i == this.focusIndex) {
                linearLayout3.setBackground(Ui.roundedStroke(this, Ui.SURFACE2, f, Ui.ACCENT));
            }
            FinderChrome.IconView iconView = new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US));
            Bitmap bitmap2 = this.thumbs.get(entry.file.getAbsolutePath() + "@" + entry.modified);
            if (bitmap2 != null) {
                iconView.setThumb(bitmap2);
            }
            this.iconViews.put(Integer.valueOf(i), iconView);
            linearLayout3.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, 52.0f), Ui.dp(this, 52.0f)));
            TextView textViewText2 = Ui.text(this, entry.label(), 11.0f, Ui.TEXT);
            textViewText2.setSingleLine(true);
            textViewText2.setEllipsize(TextUtils.TruncateAt.END);
            textViewText2.setGravity(17);
            linearLayout3.addView(textViewText2, new LinearLayout.LayoutParams(Ui.dp(this, 76.0f), -2));
            final int iCapture = i; // M2: capture copy; i is the mutated loop variable
            linearLayout3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$renderGallery$37(iCapture, view);
                }
            });
            linearLayout3.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda5
                @Override // android.view.View.OnLongClickListener
                public final boolean onLongClick(View view) {
                    return FileManagerActivity.this.lambda$renderGallery$38(iCapture, entry, view);
                }
            });
            linearLayout2.addView(linearLayout3);
            i++;
            f = 8.0f;
        }
        horizontalScrollView.addView(linearLayout2);
        this.galleryBody.addView(hairline());
        this.galleryBody.addView(horizontalScrollView);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderGallery$35(Entry entry, View view) {
        openEntry(entry);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderGallery$36(Entry entry, View view) {
        showActions(entry.file);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderGallery$37(int i, View view) {
        select(i, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$renderGallery$38(int i, Entry entry, View view) {
        this.focusIndex = i;
        showActions(entry.file);
        return true;
    }

    private void renderCover() {
        ArrayList arrayList = new ArrayList();
        for (Entry entry : this.entries) {
            arrayList.add(new FileCoverFlowView.Card(entry.label(), cardSubtitle(entry), badge(entry), coverKind(entry)));
        }
        this.cover.setEmptyText(this.entries.isEmpty() ? "Empty folder." : "");
        this.cover.setCards(arrayList, this.focusIndex);
        loadThumbsAround(this.focusIndex);
    }

    private String cardSubtitle(Entry entry) {
        if (this.current == null) {
            return entry.file.getAbsolutePath();
        }
        if (entry.dir) {
            return "Folder";
        }
        return fmtBytes(entry.size) + " · " + fmtDate(entry.modified);
    }

    private String badge(Entry entry) {
        if (entry.dir) {
            return "FOLDER";
        }
        String strExtension = FileKinds.extension(entry.file);
        return strExtension.isEmpty() ? "FILE" : strExtension.toUpperCase(Locale.US);
    }

    private int coverKind(Entry entry) {
        switch (iconKind(entry)) {
            case 0:
                return 0;
            case 1:
            default:
                return 8;
            case 2:
                return 1;
            case 3:
                return 3;
            case 4:
                return 2;
            case 5:
                return 5;
            case 6:
                return 6;
            case 7:
                return 4;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadThumbsAround(int i) {
        final int i2 = this.listGeneration;
        for (int iMax = Math.max(0, i - 6); iMax <= Math.min(this.entries.size() - 1, i + 6); iMax++) {
            Entry entry = this.entries.get(iMax);
            int iIconKind = iconKind(entry);
            if (iIconKind == 2 || iIconKind == 4) {
                final String str = entry.file.getAbsolutePath() + "@" + entry.modified;
                Bitmap bitmap = this.thumbs.get(str);
                if (bitmap != null) {
                    applyThumb(iMax, bitmap);
                } else {
                    synchronized (this.thumbsLoading) {
                        if (this.thumbsLoading.add(str)) {
                            final File file = entry.file;
                            final boolean z = iIconKind == 4;
                            final int i3 = iMax;
                            this.thumbPool.execute(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda45
                                @Override // java.lang.Runnable
                                public final void run() {
                                    FileManagerActivity.this.lambda$loadThumbsAround$40(z, file, str, i2, i3);
                                }
                            });
                        }
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadThumbsAround$40(boolean z, final File file, String str, final int i, final int i2) {
        Bitmap bitmapVideoThumb; // M2: blank final assigned in both try and catch is illegal; capture copy below
        try {
            bitmapVideoThumb = z ? videoThumb(file) : imageThumb(file);
        } catch (Throwable th) {
            bitmapVideoThumb = null;
        }
        synchronized (this.thumbsLoading) {
            this.thumbsLoading.remove(str);
        }
        if (bitmapVideoThumb == null) {
            return;
        }
        this.thumbs.put(str, bitmapVideoThumb);
        final Bitmap bitmapCapture = bitmapVideoThumb;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda40
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$loadThumbsAround$39(i, i2, file, bitmapCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadThumbsAround$39(int i, int i2, File file, Bitmap bitmap) {
        if (i == this.listGeneration && !isFinishing() && i2 < this.entries.size() && this.entries.get(i2).file.equals(file)) {
            applyThumb(i2, bitmap);
            if (i2 == this.focusIndex) {
                updatePreview();
                if (FinderChrome.VIEW_GALLERY.equals(this.mode)) {
                    renderGallery();
                }
            }
        }
    }

    private void applyThumb(int i, Bitmap bitmap) {
        FinderChrome.IconView iconView = this.iconViews.get(Integer.valueOf(i));
        if (iconView != null) {
            iconView.setThumb(bitmap);
        }
        if (FinderChrome.VIEW_COVER.equals(this.mode)) {
            this.cover.setThumb(i, bitmap);
        }
    }

    private Bitmap imageThumb(File file) {
        if (!file.canRead() || file.length() == 0) {
            return null;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        int i = 1;
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            return null;
        }
        while (true) {
            int i2 = i * 2;
            if (options.outWidth / i2 < 512 || options.outHeight / i2 < 512) {
                break;
            }
            i = i2;
        }
        BitmapFactory.Options options2 = new BitmapFactory.Options();
        options2.inSampleSize = i;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options2);
    }

    private Bitmap videoThumb(File file) {
        if (!file.canRead() || file.length() == 0 || Build.VERSION.SDK_INT < 29) {
            return null;
        }
        try {
            return ThumbnailUtils.createVideoThumbnail(file, new Size(512, 512), null);
        } catch (Exception e) {
            return null;
        }
    }

    private String fmtBytes(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        if (j < 1073741824) {
            return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return String.format(Locale.US, "%.2f GB", Double.valueOf(j / 1.073741824E9d));
    }

    private String fmtDate(long j) {
        return j <= 0 ? "—" : new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(new Date(j));
    }

    private void openFile(File file) {
        if (FileKinds.isDatabase(file)) {
            openDatabase(file);
            return;
        }
        if (FileKinds.isTextLike(file)) {
            openEditor(file);
            return;
        }
        Uri uriUriFor = DownloadsProvider.uriFor(this, file);
        String type = getContentResolver().getType(uriUriFor);
        try {
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setDataAndType(uriUriFor, type);
            intent.addFlags(1);
            startActivity(intent);
        } catch (Exception e) {
            try {
                Intent intent2 = new Intent("android.intent.action.VIEW");
                intent2.setDataAndType(uriUriFor, "*/*");
                intent2.addFlags(1);
                startActivity(Intent.createChooser(intent2, "Open " + file.getName() + " with"));
            } catch (Exception e2) {
                Toast.makeText(this, "No app found to open that file. Long-press for more actions.", 1).show();
            }
        }
    }

    private void showDetails(Entry entry) {
        String str;
        File file = entry.file;
        StringBuilder sb = new StringBuilder();
        sb.append("Path: ").append(file.getAbsolutePath()).append('\n');
        StringBuilder sbAppend = sb.append("Type: ");
        if (entry.dir) {
            str = "Folder";
        } else {
            str = badge(entry) + " file";
        }
        sbAppend.append(str).append('\n');
        if (!entry.dir) {
            sb.append("Size: ").append(fmtBytes(entry.size)).append(" (").append(entry.size).append(" bytes)\n");
        }
        sb.append("Modified: ").append(fmtDate(entry.modified)).append('\n');
        StringBuilder sbAppend2 = sb.append("Readable: ");
        boolean zCanRead = file.canRead();
        String str2 = BooleanUtils.YES;
        StringBuilder sbAppend3 = sbAppend2.append(zCanRead ? BooleanUtils.YES : BooleanUtils.NO).append(" · Writable: ");
        if (!file.canWrite()) {
            str2 = BooleanUtils.NO;
        }
        sbAppend3.append(str2);
        if (!Environment.isExternalStorageManager() && !file.canRead()) {
            sb.append("\n\nWithout all-files access Android may be hiding this from Control.");
        }
        Ui.dialogBuilder(this).setTitle(entry.label()).setMessage(sb.toString()).setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void showActions(final File file) {
        if (LongPressRingMenu.showFinderActions(this, file)) {
            return;
        }
        final ArrayList arrayList = new ArrayList();
        if (!file.isDirectory()) {
            arrayList.add("Open");
        }
        if (!file.isDirectory() && FileKinds.isTextLike(file)) {
            arrayList.add("Edit");
        }
        if (!file.isDirectory() && FileKinds.isDatabase(file)) {
            arrayList.add("View database");
        }
        if (!file.isDirectory() && FileKinds.isRunnable(file)) {
            arrayList.add("Run");
        }
        if (!file.isDirectory() && ArchiveExtractor.isArchive(file)) {
            arrayList.add("Extract here");
        }
        arrayList.add("Copy");
        arrayList.add("Cut");
        arrayList.add("Rename");
        arrayList.add("Share");
        arrayList.add("Share over hotspot");
        arrayList.add("Details");
        arrayList.add("Delete");
        Ui.dialogBuilder(this).setTitle(file.getName()).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda36
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FileManagerActivity.this.lambda$showActions$41(arrayList, file, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:41:0x008f  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public /* synthetic */ void lambda$showActions$41(List list, File file, DialogInterface dialogInterface, int i) {
        byte b;
        String str = (String) list.get(i);
        switch (str.hashCode()) {
            case -2051104188:
                if (!str.equals("Share over hotspot")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case -2022305674:
                if (!str.equals("View database")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case -1850727586:
                if (!str.equals("Rename")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case -1072592350:
                if (!str.equals("Details")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case 68130:
                if (!str.equals("Cut")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 82539:
                if (!str.equals("Run")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 2106261:
                if (!str.equals("Copy")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 2155050:
                if (!str.equals("Edit")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case 2464362:
                if (!str.equals("Open")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 79847359:
                if (!str.equals("Share")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 790028367:
                if (!str.equals("Extract here")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 2043376075:
                if (!str.equals("Delete")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                openFile(file);
                break;
            case 1:
                openEditor(file);
                break;
            case 2:
                openDatabase(file);
                break;
            case 3:
                openRunner(file);
                break;
            case 4:
                extract(file);
                break;
            case 5:
                this.clipboard = file;
                this.clipboardCut = false;
                toast("Copied — open a folder and tap Paste.");
                break;
            case 6:
                this.clipboard = file;
                this.clipboardCut = true;
                toast("Cut — open a folder and tap Paste.");
                break;
            case 7:
                promptRename(file);
                break;
            case 8:
                share(file);
                break;
            case 9:
                shareOverHotspot(file);
                break;
            case 10:
                showDetails(new Entry(file, file.isDirectory(), file.length(), file.lastModified()));
                break;
            case 11:
                confirmDelete(file);
                break;
        }
    }

    private void openEditor(File file) {
        Intent intent = new Intent(this, (Class<?>) FileEditorActivity.class);
        intent.putExtra(FileEditorActivity.EXTRA_PATH, file.getAbsolutePath());
        startActivity(intent);
    }

    private void openDatabase(File file) {
        Intent intent = new Intent(this, (Class<?>) DatabaseViewerActivity.class);
        intent.putExtra(DatabaseViewerActivity.EXTRA_PATH, file.getAbsolutePath());
        startActivity(intent);
    }

    private void openRunner(File file) {
        Intent intent = new Intent(this, (Class<?>) BinaryRunActivity.class);
        intent.putExtra(BinaryRunActivity.EXTRA_PATH, file.getAbsolutePath());
        startActivity(intent);
    }

    private void promptNewFile() {
        if (this.current == null) {
            toast("Open a folder first.");
            return;
        }
        final EditText editText = new EditText(this);
        editText.setHint("File name");
        Ui.dialogBuilder(this).setTitle("New file").setView(editText).setPositiveButton("Create", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda30
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FileManagerActivity.this.lambda$promptNewFile$42(editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$promptNewFile$42(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        File file = new File(this.current, strTrim);
        try {
            if (file.exists() || file.createNewFile()) {
                show(this.current);
                openEditor(file);
            } else {
                toast("Couldn't create that file here.");
            }
        } catch (Exception e) {
            toast("Couldn't create that file here.");
        }
    }

    private void extract(final File file) {
        final File file2 = new File(file.getParentFile(), ArchiveExtractor.baseName(file));
        toast("Extracting…");
        new Thread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda21
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$extract$45(file, file2);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$extract$45(File file, final File file2) {
        try {
            final int iExtract = ArchiveExtractor.extract(file, file2);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda22
                @Override // java.lang.Runnable
                public final void run() {
                    FileManagerActivity.this.lambda$extract$43(iExtract, file2);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda23
                @Override // java.lang.Runnable
                public final void run() {
                    FileManagerActivity.this.lambda$extract$44(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$extract$43(int i, File file) {
        toast("Extracted " + i + " file" + (i == 1 ? "" : "s") + " to " + file.getName());
        if (this.current != null) {
            show(this.current);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$extract$44(Exception exc) {
        toast("Extraction failed: " + exc.getMessage());
    }

    private void promptRename(final File file) {
        final EditText editText = new EditText(this);
        editText.setText(file.getName());
        Ui.dialogBuilder(this).setTitle("Rename").setView(editText).setPositiveButton("Rename", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda6
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FileManagerActivity.this.lambda$promptRename$46(editText, file, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$promptRename$46(EditText editText, File file, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        if (file.renameTo(new File(file.getParentFile(), strTrim))) {
            if (this.current != null) {
                show(this.current);
                return;
            }
            return;
        }
        toast("Rename failed — this folder may be read-only.");
    }

    private void promptNewFolder() {
        if (this.current == null) {
            toast("Open a folder first.");
            return;
        }
        final EditText editText = new EditText(this);
        editText.setHint("Folder name");
        Ui.dialogBuilder(this).setTitle("New folder").setView(editText).setPositiveButton("Create", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FileManagerActivity.this.lambda$promptNewFolder$47(editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$promptNewFolder$47(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        if (!new File(this.current, strTrim).mkdirs()) {
            toast("Couldn't create that folder here.");
        } else {
            show(this.current);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmDelete$48(File file, DialogInterface dialogInterface, int i) {
        if (deleteTree(file)) {
            if (this.current != null) {
                show(this.current);
                return;
            }
            return;
        }
        toast("Delete failed — this folder may be read-only.");
    }

    private boolean deleteTree(File file) {
        boolean z;
        File[] fileArrListFiles;
        if (!file.isDirectory() || (fileArrListFiles = file.listFiles()) == null) {
            z = true;
        } else {
            z = true;
            for (File file2 : fileArrListFiles) {
                z = deleteTree(file2) && z;
            }
        }
        return file.delete() && z;
    }

    private void pasteHere() {
        if (this.clipboard == null || this.current == null) {
            toast("Copy or cut a file first, then open a folder and tap Paste.");
        } else {
            final File file = new File(this.current, this.clipboard.getName());
            new Thread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda24
                @Override // java.lang.Runnable
                public final void run() {
                    FileManagerActivity.this.lambda$pasteHere$50(file);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pasteHere$50(final File file) {
        final boolean zCopyTree = copyTree(this.clipboard, file);
        if (zCopyTree && this.clipboardCut) {
            deleteTree(this.clipboard);
        }
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileManagerActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$pasteHere$49(zCopyTree, file);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pasteHere$49(boolean z, File file) {
        String str;
        if (z) {
            str = "Pasted " + file.getName();
        } else {
            str = "Paste failed — this folder may be read-only.";
        }
        toast(str);
        if (z) {
            this.clipboard = null;
        }
        show(this.current);
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    private boolean copyTree(File file, File file2) {
        try {
            if (file.isDirectory()) {
                file2.mkdirs();
                File[] fileArrListFiles = file.listFiles();
                if (fileArrListFiles == null) {
                    return false;
                }
                boolean z = true;
                for (File file3 : fileArrListFiles) {
                    z = copyTree(file3, new File(file2, file3.getName())) && z;
                }
                return z;
            }
            try (FileInputStream fileInputStream = new FileInputStream(file);
                 FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
                byte[] bArr = new byte[65536];
                int i;
                while ((i = fileInputStream.read(bArr)) > 0) {
                    fileOutputStream.write(bArr, 0, i);
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void share(File file) {
        try {
            Uri uriUriFor = DownloadsProvider.uriFor(this, file);
            Intent intent = new Intent("android.intent.action.SEND");
            intent.setType(getContentResolver().getType(uriUriFor));
            intent.putExtra("android.intent.extra.STREAM", uriUriFor);
            intent.addFlags(1);
            startActivity(Intent.createChooser(intent, "Share " + file.getName()));
        } catch (Exception e) {
            toast("Couldn't share that file.");
        }
    }

    private void shareOverHotspot(File file) {
        Intent intent = new Intent(this, (Class<?>) FileHotspotShareActivity.class);
        intent.putExtra(FileHotspotShareActivity.EXTRA_PATH, file.getAbsolutePath());
        startActivity(intent);
    }

    private void toast(String str) {
        Toast.makeText(this, str, 1).show();
    }
}
