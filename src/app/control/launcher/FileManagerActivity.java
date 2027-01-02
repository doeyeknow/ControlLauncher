/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.inputmethod.InputMethodManager;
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
    private View backButton;
    private boolean plugin325;
    private LinearLayout previewInfo325;
    private TextView previewKind325;
    private File clipboard;
    private boolean clipboardCut;
    private LinearLayout columnBody;
    private HorizontalScrollView columnScroll;
    private FileCoverFlowView cover;
    private File current;
    private int focusIndex;
    private View forwardButton;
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
    private boolean searchOpen324;
    private View searchToggle324;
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
        this.plugin325 = FinderPlugin325.on(this);
        FinderPlugin324.applyLight324(this);
        this.mode = FinderChrome.viewMode(this, "files", this.plugin325 ? FinderChrome.VIEW_LIST : FinderChrome.VIEW_ICON);
        if (this.plugin325 && !Prefs.get(this).getBoolean("finder_photo_325_list_default", false)) {
            // One-time migration: Tim's first
            // reference is List view.  Later
            // user view-mode choices persist.
            this.mode = FinderChrome.VIEW_LIST;
            FinderChrome.setViewMode(this, "files", this.mode);
            Prefs.get(this).edit().putBoolean("finder_photo_325_list_default", true)
                    .putBoolean("finder_group_files", true)
                    .putString("finder_sort_files", FinderChrome.SORT_DATE)
                    .putBoolean("finder_sort_asc_files", false).apply();
        }
        this.sidebarShown = Prefs.get(this).getBoolean("finder_files_sidebar", true);
        this.previewShown = Prefs.get(this).getBoolean("finder_files_preview", true);
        float widthDp325 = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;
        float heightDp325 = getResources().getDisplayMetrics().heightPixels / getResources().getDisplayMetrics().density;
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : Ui.BG);
        if (this.plugin325) {
            // Photo geometry: sidebar is a full-
            // height left column; toolbar, tabs,
            // stage, preview sheet and breadcrumb
            // live only in the content column.
            linearLayoutColumn.setOrientation(0);
        }
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(this.plugin325 ? FinderPlugin325.TOOLBAR : FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout.setPadding(Ui.dp(this, this.plugin325 ? 8.0f : 12.0f), Ui.dp(this, this.plugin325 ? 7.0f : 8.0f), Ui.dp(this, this.plugin325 ? 8.0f : 12.0f), Ui.dp(this, this.plugin325 ? 3.0f : 8.0f));
        View traffic325 = FinderChrome.trafficLights(this, new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.finish();
            }
        }, new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$onCreate$0();
            }
        }, new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                FileManagerActivity.this.lambda$onCreate$1();
            }
        });
        if (!this.plugin325) {
            linearLayout.addView(traffic325);
        }
        if (this.plugin325) {
            this.backButton = FinderPlugin325.iconButton325(this, "back", "Back", false, new View.OnClickListener() { public void onClick(View v) { lambda$onCreate$2(v); } });
            linearLayout.addView(this.backButton, new LinearLayout.LayoutParams(Ui.dp(this, 30.0f), Ui.dp(this, 34.0f)));
            this.forwardButton = FinderPlugin325.iconButton325(this, "forward", "Forward", false, new View.OnClickListener() { public void onClick(View v) { lambda$onCreate$3(v); } });
            linearLayout.addView(this.forwardButton, new LinearLayout.LayoutParams(Ui.dp(this, 30.0f), Ui.dp(this, 34.0f)));
        } else {
            this.backButton = FinderChrome.toolbarButton(this, "‹", "Back");
            this.backButton.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$onCreate$2(view);
                }
            });
            linearLayout.addView(this.backButton);
            this.forwardButton = FinderChrome.toolbarButton(this, "›", "Forward");
            this.forwardButton.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$onCreate$3(view);
                }
            });
            linearLayout.addView(this.forwardButton);
            Button button = FinderChrome.toolbarButton(this, "◧", "Toggle sidebar");
            button.setOnClickListener(new View.OnClickListener() {
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FileManagerActivity.this.lambda$onCreate$4(view);
                }
            });
            linearLayout.addView(button);
        }
        this.titleLabel = this.plugin325 ? FinderPlugin325.text325(this, "Files", 17.0f, FinderPlugin325.TEXT, true) : Ui.text(this, "Files", 16.0f, Ui.TEXT);
        if (!this.plugin325) this.titleLabel.setTypeface(Ui.typeface(this, 1));
        this.titleLabel.setSingleLine(true);
        this.titleLabel.setEllipsize(TextUtils.TruncateAt.END);
        this.titleLabel.setPadding(Ui.dp(this, this.plugin325 ? 6.0f : 0.0f), 0, Ui.dp(this, 4.0f), 0);
        linearLayout.addView(this.titleLabel, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.segmentedHolder = new LinearLayout(this);
        if (!this.plugin325) {
            linearLayout.addView(this.segmentedHolder);
        }
        EditText editTextInput = Ui.input(this, "🔍 Search");
        this.searchInput = editTextInput;
        if (!this.plugin325) {
            CustomIcons291.decorateSearch292(editTextInput);
        }
        this.searchInput.setTextSize(this.plugin325 ? 13.0f : 14.0f);
        this.searchInput.addTextChangedListener(new TextWatcher() {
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
        if (this.plugin325) {
            this.searchInput.setHint("Search");
            this.searchInput.setHintTextColor(FinderPlugin325.FAINT);
            this.searchInput.setTextColor(FinderPlugin325.TEXT);
            this.searchInput.setSingleLine(true);
            this.searchInput.setBackground(FinderPlugin325.rounded325(this, FinderPlugin325.SEARCH_BG, 8.0f));
            this.searchInput.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 8.0f), Ui.dp(this, 6.0f));
            this.searchInput.setVisibility(View.GONE);
            this.searchInput.setHighlightColor(0);
            this.searchInput.setShadowLayer(0f, 0f, 0f, 0);
            this.searchInput.clearFocus();
            LinearLayout.LayoutParams searchLp325 = new LinearLayout.LayoutParams(0, Ui.dp(this, 32.0f));
            searchLp325.setMargins(Ui.dp(this, 4.0f), 0, Ui.dp(this, 2.0f), 0);
            linearLayout.addView(this.searchInput, searchLp325);
            this.searchToggle324 = FinderPlugin325.iconButton325(this, "search", "Search", false, new View.OnClickListener() { public void onClick(View v) { toggleSearch324(!FileManagerActivity.this.searchOpen324); } });
            linearLayout.addView(this.searchToggle324, new LinearLayout.LayoutParams(Ui.dp(this, 34.0f), Ui.dp(this, 34.0f)));
        }
        // Second toolbar row.  Plugin: segmented
        // view modes + group/share/tags/actions
        // pill groups exactly as the photos.
        // Legacy action buttons are still built
        // (same features) but hidden in plugin;
        // Actions menu invokes them.
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        linearLayout2.setGravity(16);
        linearLayout2.setBackgroundColor(this.plugin325 ? FinderPlugin325.TOOLBAR : FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout2.setPadding(Ui.dp(this, this.plugin325 ? 8.0f : 12.0f), Ui.dp(this, this.plugin325 ? 2.0f : 4.0f), Ui.dp(this, this.plugin325 ? 8.0f : 12.0f), Ui.dp(this, this.plugin325 ? 7.0f : 8.0f));
        LinearLayout hiddenActions325 = new LinearLayout(this);
        hiddenActions325.setOrientation(0);
        hiddenActions325.addView(actionButton("New Folder", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$5(view);
            }
        }));
        hiddenActions325.addView(actionButton("New File", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$6(view);
            }
        }));
        hiddenActions325.addView(actionButton("Paste", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$7(view);
            }
        }));
        hiddenActions325.addView(actionButton("Hotspot", new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$8(view);
            }
        }));
        Button button2 = FinderChrome.toolbarButton(this, "⇅ Sort", "Sort and group");
        button2.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$9(view);
            }
        });
        hiddenActions325.addView(button2);
        Button button3 = FinderChrome.toolbarButton(this, "◨", "Toggle preview pane");
        button3.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$10(view);
            }
        });
        hiddenActions325.addView(button3);
        if (this.plugin325) {
            linearLayout2.addView(this.segmentedHolder);
            View spacer325 = new View(this);
            linearLayout2.addView(spacer325, new LinearLayout.LayoutParams(0, 1, 1.0f));
            LinearLayout group325 = FinderPlugin325.pillGroup325(this);
            group325.addView(FinderPlugin325.iconButton325(this, "group", "Group and sort", false, new View.OnClickListener() { public void onClick(View v) { lambda$onCreate$9(v); } }), new LinearLayout.LayoutParams(Ui.dp(this, 34.0f), Ui.dp(this, 30.0f)));
            linearLayout2.addView(group325);
            LinearLayout tools325 = FinderPlugin325.pillGroup325(this);
            LinearLayout.LayoutParams toolsLp325 = new LinearLayout.LayoutParams(-2, -2);
            toolsLp325.setMargins(Ui.dp(this, 6.0f), 0, 0, 0);
            tools325.addView(FinderPlugin325.iconButton325(this, "share", "Sharing", false, new View.OnClickListener() { public void onClick(View v) { shareFocused324(); } }), new LinearLayout.LayoutParams(Ui.dp(this, 32.0f), Ui.dp(this, 30.0f)));
            tools325.addView(FinderPlugin325.iconButton325(this, "tag", "Tags", false, new View.OnClickListener() { public void onClick(View v) { tagsFocused324(); } }), new LinearLayout.LayoutParams(Ui.dp(this, 32.0f), Ui.dp(this, 30.0f)));
            tools325.addView(FinderPlugin325.iconButton325(this, "actions", "Actions", false, new View.OnClickListener() { public void onClick(View v) { actions325(); } }), new LinearLayout.LayoutParams(Ui.dp(this, 32.0f), Ui.dp(this, 30.0f)));
            linearLayout2.addView(tools325, toolsLp325);
            hiddenActions325.setVisibility(View.GONE);
        } else {
            linearLayout2.addView(hiddenActions325);
            this.searchInput.setHint("🔍 Search");
            linearLayout2.addView(this.searchInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        }
        Button button4 = Ui.button(this, "Allow access to all files", true);
        this.grantButton = button4;
        if (!this.plugin325) {
            CustomIcons291.decorateGrantButton292(button4);
        } else {
            this.grantButton.setTextSize(12.0f);
            this.grantButton.setTextColor(FinderPlugin325.SELECTION);
            this.grantButton.setBackground(FinderPlugin325.rounded325(this, 0xFFEAF3FE, 8.0f));
        }
        this.grantButton.setOnClickListener(new View.OnClickListener() {
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileManagerActivity.this.lambda$onCreate$11(view);
            }
        });
        LinearLayout linearLayout3 = new LinearLayout(this);
        linearLayout3.setOrientation(0);
        this.sidebar = new LinearLayout(this);
        this.sidebar.setOrientation(1);
        this.sidebar.setBackgroundColor(this.plugin325 ? FinderPlugin325.SIDEBAR : FinderChrome.sidebarColor(this));
        if (this.plugin325) {
            LinearLayout trafficRow325 = new LinearLayout(this);
            trafficRow325.setOrientation(0);
            trafficRow325.setGravity(16);
            trafficRow325.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 15.0f), Ui.dp(this, 8.0f), Ui.dp(this, 8.0f));
            trafficRow325.addView(traffic325);
            this.sidebar.addView(trafficRow325, new LinearLayout.LayoutParams(-1, Ui.dp(this, 46.0f)));
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setVerticalScrollBarEnabled(false);
        this.sidebarBody = new LinearLayout(this);
        this.sidebarBody.setOrientation(1);
        this.sidebarBody.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, this.plugin325 ? 2.0f : 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f));
        scrollView.addView(this.sidebarBody);
        this.sidebar.addView(scrollView, new LinearLayout.LayoutParams(-1, -1));
        this.stage = new FrameLayout(this);
        this.stage.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : Ui.BG);
        this.iconScroll = new ScrollView(this);
        this.iconBody = new LinearLayout(this);
        this.iconBody.setOrientation(1);
        this.iconBody.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f));
        this.iconScroll.addView(this.iconBody);
        this.stage.addView(this.iconScroll, new FrameLayout.LayoutParams(-1, -1));
        this.listScroll = new ScrollView(this);
        this.listBody = new LinearLayout(this);
        this.listBody.setOrientation(1);
        this.listBody.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : 0);
        this.listScroll.addView(this.listBody);
        this.stage.addView(this.listScroll, new FrameLayout.LayoutParams(-1, -1));
        this.columnScroll = new HorizontalScrollView(this);
        this.columnBody = new LinearLayout(this);
        this.columnBody.setOrientation(0);
        this.columnScroll.addView(this.columnBody);
        this.stage.addView(this.columnScroll, new FrameLayout.LayoutParams(-1, -1));
        this.galleryBody = new LinearLayout(this);
        this.galleryBody.setOrientation(1);
        this.galleryBody.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : 0);
        this.stage.addView(this.galleryBody, new FrameLayout.LayoutParams(-1, -1));
        this.cover = new FileCoverFlowView(this);
        this.cover.setListener(new FileCoverFlowView.Listener() {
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
        this.previewPane = buildPreviewPane();
        HorizontalScrollView horizontalScrollView = new HorizontalScrollView(this);
        horizontalScrollView.setHorizontalScrollBarEnabled(false);
        horizontalScrollView.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : FinderChrome.withAlpha(Ui.PANEL, 242));
        this.pathBar = new LinearLayout(this);
        this.pathBar.setOrientation(0);
        this.pathBar.setGravity(16);
        this.pathBar.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 4.0f));
        horizontalScrollView.addView(this.pathBar);
        this.statusLabel = this.plugin325 ? FinderPlugin325.text325(this, "", 11.0f, FinderPlugin325.DIM, false) : Ui.text(this, "", 12.0f, Ui.DIM);
        this.statusLabel.setSingleLine(true);
        this.statusLabel.setEllipsize(TextUtils.TruncateAt.END);
        this.statusLabel.setGravity(this.plugin325 ? 21 : 17);
        this.statusLabel.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 5.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f));
        if (this.plugin325) {
            // Content column.  Stage parent stays
            // a LinearLayout so FinderEmbed can
            // wrap it with the contained tab bar
            // without touching toolbar/sidebar.
            LinearLayout right325 = new LinearLayout(this);
            right325.setOrientation(1);
            right325.setBackgroundColor(FinderPlugin325.CONTENT);
            right325.addView(linearLayout);
            right325.addView(linearLayout2);
            right325.addView(hairline());
            right325.addView(this.grantButton, Ui.wrap(10, 6, 10, 2, this));
            right325.addView(hiddenActions325);
            right325.addView(this.stage, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            if (FinderPlugin325.previewSide325(widthDp325)) {
                // Wide window: preview is a side
                // pane inside a row under toolbar.
                // Portrait uses the sheet below.
                LinearLayout stageRow325 = new LinearLayout(this);
                stageRow325.setOrientation(0);
                right325.removeView(this.stage);
                stageRow325.addView(this.stage, new LinearLayout.LayoutParams(0, -1, 1.0f));
                stageRow325.addView(vHairline());
                stageRow325.addView(this.previewPane, new LinearLayout.LayoutParams(Ui.dp(this, 248.0f), -1));
                right325.addView(stageRow325, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            } else {
                right325.addView(hairline());
                right325.addView(this.previewPane, new LinearLayout.LayoutParams(-1, Ui.dp(this, FinderPlugin325.previewHeightDp325(heightDp325))));
            }
            right325.addView(hairline());
            LinearLayout bottom325 = new LinearLayout(this);
            bottom325.setOrientation(0);
            bottom325.setGravity(16);
            bottom325.setBackgroundColor(FinderPlugin325.CONTENT);
            bottom325.addView(horizontalScrollView, new LinearLayout.LayoutParams(0, Ui.dp(this, 30.0f), 1.0f));
            bottom325.addView(this.statusLabel, new LinearLayout.LayoutParams(Ui.dp(this, 92.0f), -2));
            right325.addView(bottom325, new LinearLayout.LayoutParams(-1, Ui.dp(this, 30.0f)));
            linearLayoutColumn.addView(this.sidebar, new LinearLayout.LayoutParams(Ui.dp(this, FinderPlugin325.sidebarWidthDp325(widthDp325)), -1));
            linearLayoutColumn.addView(vHairline());
            linearLayoutColumn.addView(right325, new LinearLayout.LayoutParams(0, -1, 1.0f));
        } else {
            linearLayoutColumn.addView(linearLayout);
            linearLayoutColumn.addView(hairline());
            linearLayoutColumn.addView(linearLayout2);
            linearLayoutColumn.addView(hairline());
            linearLayoutColumn.addView(this.grantButton, Ui.wrap(12, 8, 12, 0, this));
            linearLayout3.addView(this.sidebar, new LinearLayout.LayoutParams(Ui.dp(this, 168.0f), -1));
            linearLayout3.addView(vHairline());
            linearLayout3.addView(this.stage, new LinearLayout.LayoutParams(0, -1, 1.0f));
            linearLayout3.addView(vHairline());
            linearLayout3.addView(this.previewPane, new LinearLayout.LayoutParams(Ui.dp(this, 190.0f), -1));
            linearLayoutColumn.addView(linearLayout3, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            linearLayoutColumn.addView(hairline());
            linearLayoutColumn.addView(horizontalScrollView);
            linearLayoutColumn.addView(hairline());
            this.statusLabel.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
            linearLayoutColumn.addView(this.statusLabel);
        }
        rebuildSegmented();
        refreshAccessUi();
        applyChromeVisibility();
        if (this.plugin325) {
            FrameLayout window325 = new FrameLayout(this);
            window325.setBackgroundColor(FinderPlugin325.WINDOW_EDGE);
            window325.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 4.0f), Ui.dp(this, 4.0f), Ui.dp(this, 4.0f));
            linearLayoutColumn.setBackground(FinderPlugin325.rounded325(this, FinderPlugin325.CONTENT, 18.0f));
            linearLayoutColumn.setClipToOutline(true);
            window325.addView(linearLayoutColumn, new FrameLayout.LayoutParams(-1, -1));
            setContentView(window325);
        } else {
            setContentView(linearLayoutColumn);
        }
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
        view.setBackgroundColor(this.plugin325 ? FinderPlugin325.SEPARATOR : Ui.LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1.0f))));
        return view;
    }

    private View vHairline() {
        View view = new View(this);
        view.setBackgroundColor(this.plugin325 ? FinderPlugin325.SEPARATOR : Ui.LINE);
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
        if (this.plugin325) return buildPreviewPane325();
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setBackgroundColor(FinderPlugin324.on(this) ? FinderPlugin324.PREVIEW : FinderChrome.sidebarColor());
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
        if (FinderPlugin324.on(this)) {
            LinearLayout row324 = new LinearLayout(this);
            row324.setOrientation(0);
            Button rotate324 = Ui.button(this, "Rotate Left", false);
            rotate324.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { rotateFocused324(); } });
            row324.addView(rotate324, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button markup324 = Ui.button(this, "Markup", false);
            markup324.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { markupFocused324(); } });
            row324.addView(markup324, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button more324 = Ui.button(this, "More...", false);
            more324.setOnClickListener(v -> actions324());
            row324.addView(more324, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayout.addView(row324, Ui.wrap(0, 8, 0, 0, this));
        }
        return linearLayout;
    }

    private LinearLayout buildPreviewPane325() {
        LinearLayout pane = new LinearLayout(this);
        pane.setOrientation(1);
        pane.setBackgroundColor(FinderPlugin325.PREVIEW);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(1);
        body.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 12.0f), Ui.dp(this, 16.0f), Ui.dp(this, 8.0f));
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(0);
        head.setGravity(16);
        FrameLayout thumbBox = new FrameLayout(this);
        this.previewIcon = new FinderChrome.IconView(this, 0, "");
        thumbBox.addView(this.previewIcon, new FrameLayout.LayoutParams(Ui.dp(this, 46.0f), Ui.dp(this, 46.0f), 17));
        this.previewImage = new ImageView(this);
        this.previewImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.previewImage.setVisibility(8);
        thumbBox.addView(this.previewImage, new FrameLayout.LayoutParams(Ui.dp(this, 46.0f), Ui.dp(this, 46.0f), 17));
        head.addView(thumbBox, new LinearLayout.LayoutParams(Ui.dp(this, 50.0f), Ui.dp(this, 50.0f)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(1);
        this.previewTitle = FinderPlugin325.text325(this, "No selection", 15.0f, FinderPlugin325.TEXT, true);
        this.previewTitle.setSingleLine(true);
        this.previewTitle.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(this.previewTitle);
        this.previewKind325 = FinderPlugin325.text325(this, "", 12.0f, FinderPlugin325.DIM, false);
        this.previewKind325.setSingleLine(true);
        this.previewKind325.setEllipsize(TextUtils.TruncateAt.END);
        this.previewKind325.setPadding(0, Ui.dp(this, 3.0f), 0, 0);
        titles.addView(this.previewKind325);
        LinearLayout.LayoutParams titlesLp = new LinearLayout.LayoutParams(0, -2, 1.0f);
        titlesLp.setMargins(Ui.dp(this, 10.0f), 0, 0, 0);
        head.addView(titles, titlesLp);
        body.addView(head);
        LinearLayout infoHead = new LinearLayout(this);
        infoHead.setOrientation(0);
        infoHead.setGravity(16);
        infoHead.setPadding(0, Ui.dp(this, 14.0f), 0, Ui.dp(this, 4.0f));
        infoHead.addView(FinderPlugin325.text325(this, "Information", 13.5f, FinderPlugin325.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView showMore = FinderPlugin325.text325(this, "Show More", 12.0f, FinderPlugin325.SELECTION, false);
        showMore.setClickable(true);
        showMore.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Entry e = focused();
            if (e != null) showDetails(e);
        } });
        infoHead.addView(showMore);
        body.addView(infoHead);
        this.previewInfo325 = new LinearLayout(this);
        this.previewInfo325.setOrientation(1);
        body.addView(this.previewInfo325);
        this.previewMeta = FinderPlugin325.text325(this, "", 11.0f, FinderPlugin325.FAINT, false);
        this.previewMeta.setVisibility(8);
        body.addView(this.previewMeta);
        scroll.addView(body);
        pane.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        pane.addView(hairline());
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(0);
        actions.setGravity(17);
        actions.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 8.0f));
        actions.addView(previewAction325("rotate", "Rotate Left", new View.OnClickListener() { public void onClick(View v) { rotateFocused324(); } }), new LinearLayout.LayoutParams(0, -2, 1.0f));
        actions.addView(previewAction325("edit", "Markup", new View.OnClickListener() { public void onClick(View v) { markupFocused324(); } }), new LinearLayout.LayoutParams(0, -2, 1.0f));
        actions.addView(previewAction325("actions", "More...", new View.OnClickListener() { public void onClick(View v) { actions325(); } }), new LinearLayout.LayoutParams(0, -2, 1.0f));
        pane.addView(actions);
        return pane;
    }

    private View previewAction325(String icon, String label, View.OnClickListener click) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(1);
        col.setGravity(17);
        col.setClickable(true);
        col.setContentDescription(label);
        col.addView(new FinderPlugin325.Icon325(this, icon, FinderPlugin325.ICON), new LinearLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f)));
        TextView t = FinderPlugin325.text325(this, label, 11.5f, FinderPlugin325.DIM, false);
        t.setGravity(17);
        t.setPadding(0, Ui.dp(this, 3.0f), 0, 0);
        col.addView(t);
        col.setOnClickListener(click);
        return col;
    }

    private void previewInfoRow325(String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        row.setGravity(16);
        row.setPadding(0, Ui.dp(this, 5.0f), 0, Ui.dp(this, 5.0f));
        row.addView(FinderPlugin325.text325(this, label, 12.0f, FinderPlugin325.DIM, false), new LinearLayout.LayoutParams(Ui.dp(this, 86.0f), -2));
        TextView v = FinderPlugin325.text325(this, value, 12.0f, FinderPlugin325.TEXT, false);
        v.setGravity(21);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(v, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.previewInfo325.addView(row);
        View line = new View(this);
        line.setBackgroundColor(FinderPlugin325.SEPARATOR);
        this.previewInfo325.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 0.7f))));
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

    // ---- 3.324 Finder plugin actions ----
    private void toggleSearch324(boolean open) {
        this.searchOpen324 = open;
        if (this.searchInput == null) return;
        if (open) {
            this.searchInput.setVisibility(View.VISIBLE);
            ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(220L);
            anim.addUpdateListener(a -> {
                float f = (Float) a.getAnimatedValue();
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) this.searchInput.getLayoutParams();
                lp.width = Ui.dp(this, FinderPlugin325.searchWidthDp325(f, getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density));
                this.searchInput.setLayoutParams(lp);
            });
            anim.start();
            this.searchInput.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(this.searchInput, InputMethodManager.SHOW_IMPLICIT);
        } else {
            ValueAnimator anim = ValueAnimator.ofFloat(1f, 0f);
            anim.setDuration(180L);
            anim.addUpdateListener(a -> {
                float f = (Float) a.getAnimatedValue();
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) this.searchInput.getLayoutParams();
                lp.width = Ui.dp(this, FinderPlugin325.searchWidthDp325(f, getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density));
                this.searchInput.setLayoutParams(lp);
                if (f <= 0.01f) this.searchInput.setVisibility(View.GONE);
            });
            anim.start();
            this.searchInput.setText("");
            this.searchInput.clearFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(this.searchInput.getWindowToken(), 0);
        }
    }

    private void shareFocused324() {
        java.util.List<File> sel = FinderFix319.selectedFiles(this);
        if (sel != null && !sel.isEmpty()) {
            share(sel.get(0));
            return;
        }
        Entry e = focused();
        if (e != null) share(e.file);
        else toast("Select a file to share");
    }

    private void tagsFocused324() {
        Entry e = focused();
        if (e == null) { toast("Select a file to tag"); return; }
        EditText input = Ui.input(this, "Add Tags...");
        input.setText(FinderPlugin324.tags324(this, e.file));
        Ui.dialogBuilder(this).setTitle("Tags")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    FinderPlugin324.setTags324(this, e.file, input.getText().toString());
                    updatePreview();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void actions324() {
        Entry e = focused();
        if (e != null) showActions(e.file);
        else toast("Select a file");
    }

    /** Photo Actions ellipsis: every prior
     *  Finder feature stays reachable without
     *  a second text-button toolbar row. */
    private void actions325() {
        String[] items = new String[]{
                "New Folder", "New File", "Paste",
                "Share folder over hotspot",
                "Select multiple items",
                "Sort and group",
                this.sidebarShown ? "Hide sidebar" : "Show sidebar",
                this.previewShown ? "Hide preview pane" : "Show preview pane",
                "Cover Flow",
                "Open selected", "Get Info",
                "More actions for selected"};
        Ui.dialogBuilder(this).setTitle("Actions")
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0: promptNewFolder(); break;
                        case 1: promptNewFile(); break;
                        case 2: pasteHere(); break;
                        case 3:
                            if (this.current == null) toast("Open a folder first, then share it over hotspot.");
                            else shareOverHotspot(this.current);
                            break;
                        case 4: FinderFix319.enterSelection(this, -1); break;
                        case 5: lambda$onCreate$9(null); break;
                        case 6: lambda$onCreate$4(null); break;
                        case 7: lambda$onCreate$10(null); break;
                        case 8: lambda$rebuildSegmented$15(FinderChrome.VIEW_COVER); break;
                        case 9: {
                            Entry e = focused();
                            if (e != null) openEntry(e);
                            break;
                        }
                        case 10: {
                            Entry e = focused();
                            if (e != null) showDetails(e);
                            break;
                        }
                        default: actions324(); break;
                    }
                }).show();
    }

    private void markupFocused324() {
        Entry e = focused();
        if (e == null || e.dir) { toast("Select an image"); return; }
        try {
            Intent i = new Intent(this, ImageEditor319.class);
            i.setDataAndType(Uri.fromFile(e.file), "image/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivity(i);
        } catch (Throwable t) {
            toast("No editor for file");
        }
    }

    private void rotateFocused324() {
        Entry e = focused();
        if (e == null || e.dir) { toast("Select an image"); return; }
        new Thread(() -> {
            try {
                Bitmap bmp = BitmapFactory.decodeFile(e.file.getAbsolutePath());
                if (bmp == null) throw new IllegalStateException("not image");
                android.graphics.Matrix m = new android.graphics.Matrix();
                m.postRotate(-90f);
                Bitmap out = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                String name = e.file.getName();
                int dot = name.lastIndexOf('.');
                String base = dot > 0 ? name.substring(0, dot) : name;
                File dest = new File(e.file.getParentFile(), base + "-rotated.jpg");
                java.io.FileOutputStream fos = new java.io.FileOutputStream(dest);
                out.compress(Bitmap.CompressFormat.JPEG, 92, fos);
                fos.close();
                runOnUiThread(() -> { toast("Rotated copy saved"); if (this.current != null) show(this.current); });
            } catch (Throwable t) {
                runOnUiThread(() -> toast("Rotate failed"));
            }
        }, "finder-rotate-324").start();
    }

    private void rebuildSegmented() {
        this.segmentedHolder.removeAllViews();
        if (this.plugin325) {
            LinearLayout group = FinderPlugin325.pillGroup325(this);
            String[][] modes = new String[][]{
                    {FinderChrome.VIEW_ICON, "Icons"},
                    {FinderChrome.VIEW_LIST, "List"},
                    {FinderChrome.VIEW_COLUMN, "Columns"},
                    {FinderChrome.VIEW_GALLERY, "Gallery"}};
            for (String[] m : modes) {
                final String mode325 = m[0];
                group.addView(FinderPlugin325.iconButton325(this, mode325, m[1] + " view", mode325.equals(this.mode), new View.OnClickListener() { public void onClick(View v) { lambda$rebuildSegmented$15(mode325); } }), new LinearLayout.LayoutParams(Ui.dp(this, 34.0f), Ui.dp(this, 30.0f)));
            }
            this.segmentedHolder.addView(group);
            return;
        }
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
        boolean z = this.plugin325
                ? (this.previewShown && FinderChrome.VIEW_GALLERY.equals(this.mode))
                : (!this.previewShown || FinderChrome.VIEW_COVER.equals(this.mode) || (FinderChrome.VIEW_GALLERY.equals(this.mode) && !FinderPlugin324.on(this))) ? false : true;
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
        if (this.plugin325 && this.searchOpen324) {
            toggleSearch324(false);
        }
        FinderEmbed.onFinderResume(this);
        super.onResume();
        FinderPlugin324.applyLight324(this);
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
    protected void onPause() {
        if (this.plugin325 && this.searchOpen324) {
            toggleSearch324(false);
        }
        // Dark ring/home theme untouched.
        FinderPlugin324.restore324(this);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        FinderPlugin324.restore324(this);
        this.thumbPool.shutdownNow();
        super.onDestroy();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.plugin325 && this.searchOpen324) {
            toggleSearch324(false);
            return;
        }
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
        if (this.plugin325) {
            // Photo order: Favorites first
            // (Downloads/Documents/Pictures/
            // Music/Movies), Locations after.
            this.sidebarBody.addView(FinderPlugin325.sidebarHeader325(this, "Favorites"));
            java.util.Set<String> fav325 = new java.util.HashSet<>(java.util.Arrays.asList("Download", "Documents", "Pictures", "Music", "Movies"));
            for (Entry e : listPlaceEntries) {
                if (fav325.contains(e.label())) this.sidebarBody.addView(sidebarPlace(e));
            }
            FinderFiles.addControlFolders(this, this.sidebarBody);
            this.sidebarBody.addView(FinderPlugin325.sidebarHeader325(this, "Locations"));
            // Curated Locations (Tim photo):
            // no raw /system /vendor /apex
            // clutter in the Finder sidebar.
            java.util.Set<String> loc325 = new java.util.HashSet<>(java.util.Arrays.asList("Internal storage", "DCIM", "Control downloads"));
            for (Entry e : listPlaceEntries) {
                if (loc325.contains(e.label())) this.sidebarBody.addView(sidebarPlace(e));
            }
            return;
        }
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
        if (this.plugin325) {
            String label325 = "Download".equals(entry.label()) ? "Downloads" : "Internal storage".equals(entry.label()) ? "Internal" : entry.label();
            String kind325 = entry.label().toLowerCase(Locale.US);
            return FinderPlugin325.sidebarRow325(this, kind325, label325, z, new View.OnClickListener() { public void onClick(View v) { lambda$sidebarPlace$23(entry); } }, null);
        }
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
        if (this.plugin325) {
            // Clean breadcrumb: collapse
            // /storage/emulated/0 to
            // "Internal storage", plain
            // separators, no raw root glyphs.
            try {
                File ext325 = Environment.getExternalStorageDirectory();
                String cur325 = this.current.getCanonicalPath();
                String extPath325 = ext325.getCanonicalPath();
                if (cur325.equals(extPath325) || cur325.startsWith(extPath325 + "/")) {
                    arrayList.add(ext325);
                    String rel325 = cur325.substring(extPath325.length());
                    File walk325 = ext325;
                    for (String seg325 : rel325.split("/")) {
                        if (seg325.isEmpty()) continue;
                        walk325 = new File(walk325, seg325);
                        arrayList.add(walk325);
                    }
                }
            } catch (Throwable ignored325) {
                arrayList.clear();
            }
            if (arrayList.isEmpty()) {
                for (File parentFile = this.current; parentFile != null; parentFile = parentFile.getParentFile()) {
                    arrayList.add(0, parentFile);
                }
                while (arrayList.size() > 3) arrayList.remove(0);
            }
        } else {
            for (File parentFile = this.current; parentFile != null; parentFile = parentFile.getParentFile()) {
                arrayList.add(0, parentFile);
            }
        }
        for (final File file : arrayList) {
            TextView textViewText = this.plugin325 ? FinderPlugin325.text325(this, "›", 12.0f, FinderPlugin325.FAINT, false) : Ui.text(this, "›", 13.0f, Ui.DIM);
            textViewText.setPadding(Ui.dp(this, 3.0f), 0, Ui.dp(this, 3.0f), 0);
            this.pathBar.addView(textViewText);
            String absolutePath = this.plugin325 && file.equals(Environment.getExternalStorageDirectory()) ? "Internal storage" : (file.getName().isEmpty() ? file.getAbsolutePath() : file.getName());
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
        TextView textViewText = this.plugin325 ? FinderPlugin325.text325(this, str, 12.0f, z ? FinderPlugin325.TEXT : FinderPlugin325.DIM, z) : Ui.text(this, str, 13.0f, z ? Ui.TEXT : Ui.DIM);
        if (z) {
            textViewText.setTypeface(Ui.typeface(this, 1));
        }
        textViewText.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 3.0f), Ui.dp(this, 6.0f), Ui.dp(this, 3.0f));
        if (this.plugin325) {
            textViewText.setBackgroundColor(0);
            textViewText.setHighlightColor(0);
            textViewText.setShadowLayer(0f, 0f, 0f, 0);
        }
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
        if (this.plugin325) {
            this.statusLabel.setText(this.entries.size() + (this.entries.size() == 1 ? " item" : " items"));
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
            if (this.plugin325) {
                this.previewKind325.setText("");
                this.previewInfo325.removeAllViews();
            }
            this.previewMeta.setText("");
            this.previewImage.setVisibility(8);
            this.previewIcon.setVisibility(0);
            return;
        }
        this.previewTitle.setText(entryFocused.label());
        if (this.plugin325) {
            this.previewKind325.setText(kindName(entryFocused) + (entryFocused.dir ? "" : " - " + fmtBytes(entryFocused.size)));
            this.previewInfo325.removeAllViews();
            previewInfoRow325("Created", fmtDate(entryFocused.file.lastModified()));
            previewInfoRow325("Modified", fmtDate(entryFocused.modified));
            previewInfoRow325("Last opened", fmtDate(entryFocused.modified));
            try {
                BitmapFactory.Options opts325 = new BitmapFactory.Options();
                opts325.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(entryFocused.file.getAbsolutePath(), opts325);
                if (opts325.outWidth > 0) {
                    previewInfoRow325("Dimensions", opts325.outWidth + "x" + opts325.outHeight);
                    previewInfoRow325("Resolution", "72x72");
                }
            } catch (Throwable ignored) {
            }
            TextView tagsHead325 = FinderPlugin325.text325(this, "Tags", 13.5f, FinderPlugin325.TEXT, true);
            tagsHead325.setPadding(0, Ui.dp(this, 12.0f), 0, Ui.dp(this, 4.0f));
            this.previewInfo325.addView(tagsHead325);
            String tags325 = FinderPlugin324.tags324(this, entryFocused.file);
            TextView tags325View = FinderPlugin325.text325(this, tags325.isEmpty() ? "Add Tags..." : tags325, 12.5f, tags325.isEmpty() ? FinderPlugin325.FAINT : FinderPlugin325.TEXT, false);
            tags325View.setBackground(FinderPlugin325.rounded325(this, FinderPlugin325.CONTENT, 6.0f));
            tags325View.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 7.0f), Ui.dp(this, 8.0f), Ui.dp(this, 7.0f));
            tags325View.setClickable(true);
            tags325View.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tagsFocused324(); } });
            this.previewInfo325.addView(tags325View);
            this.previewMeta.setText(entryFocused.file.getAbsolutePath());
            Bitmap bmp325 = this.thumbs.get(entryFocused.file.getAbsolutePath() + "@" + entryFocused.modified);
            if (bmp325 != null) {
                this.previewImage.setImageBitmap(bmp325);
                this.previewImage.setVisibility(0);
                this.previewIcon.setVisibility(8);
            } else {
                this.previewImage.setVisibility(8);
                this.previewIcon.setVisibility(0);
                FrameLayout frame325 = (FrameLayout) this.previewIcon.getParent();
                frame325.removeView(this.previewIcon);
                this.previewIcon = new FinderChrome.IconView(this, iconKind(entryFocused), entryFocused.dir ? "" : FileKinds.extension(entryFocused.file).toUpperCase(Locale.US));
                frame325.addView(this.previewIcon, 0, new FrameLayout.LayoutParams(Ui.dp(this, 46.0f), Ui.dp(this, 46.0f), 17));
            }
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(kindName(entryFocused)).append('\n');
        if (!entryFocused.dir) {
            sb.append(fmtBytes(entryFocused.size)).append('\n');
        }
        sb.append("Modified ").append(fmtDate(entryFocused.modified)).append('\n');
        if (FinderPlugin324.on(this)) {
            sb.append("Information\n");
            try {
                BitmapFactory.Options opts324 = new BitmapFactory.Options();
                opts324.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(entryFocused.file.getAbsolutePath(), opts324);
                if (opts324.outWidth > 0) {
                    sb.append("Dimensions ").append(opts324.outWidth).append("x").append(opts324.outHeight).append('\n');
                }
            } catch (Throwable ignored) {
            }
            String tags324 = FinderPlugin324.tags324(this, entryFocused.file);
            sb.append("Tags ").append(tags324.isEmpty() ? "Add Tags..." : tags324).append('\n');
        }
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
                    TextView gh325 = this.plugin325 ? FinderPlugin325.text325(this, GroupName, 12.0f, FinderPlugin325.DIM, true) : FinderChrome.groupHeader(this, GroupName);
                    gh325.setPadding(Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 4.0f));
                    this.iconBody.addView(gh325);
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
        TextView textViewText = this.plugin325 ? FinderPlugin325.text325(this, entry.label(), 12.0f, i == this.focusIndex ? 0xFFFFFFFF : FinderPlugin325.TEXT, false) : Ui.text(this, entry.label(), 12.0f, Ui.TEXT);
        textViewText.setGravity(17);
        textViewText.setMaxLines(2);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        textViewText.setPadding(Ui.dp(this, 4.0f), Ui.dp(this, 3.0f), Ui.dp(this, 4.0f), Ui.dp(this, 2.0f));
        if (i == this.focusIndex) {
            textViewText.setBackground(this.plugin325 ? FinderPlugin325.rounded325(this, FinderPlugin325.SELECTION, 5.0f) : Ui.rounded(this, Ui.ACCENT, 4.0f));
            if (!this.plugin325) textViewText.setTextColor(Ui.ACCENT_INK);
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
        linearLayout.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayout.setPadding(Ui.dp(this, this.plugin325 ? 12.0f : 12.0f), Ui.dp(this, this.plugin325 ? 7.0f : 6.0f), Ui.dp(this, this.plugin325 ? 12.0f : 12.0f), Ui.dp(this, this.plugin325 ? 7.0f : 6.0f));
        if (this.plugin325) {
            int[] cols325 = FinderPlugin325.columns325(FinderPlugin325.contentWidthDp325(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density));
            String first325 = FinderChrome.grouping(this, "files") && !this.entries.isEmpty() ? groupName(this.entries.get(0)) : "Name";
            linearLayout.addView(listHeaderCell(first325, FinderChrome.SORT_NAME, Ui.dp(this, cols325[0] - 28.0f), 0.0f));
            linearLayout.addView(listHeaderCell("Size", FinderChrome.SORT_SIZE, Ui.dp(this, cols325[1]), 0.0f));
            linearLayout.addView(listHeaderCell("Kind", FinderChrome.SORT_TYPE, Ui.dp(this, cols325[2]), 0.0f));
            linearLayout.addView(listHeaderCell("Date Added", FinderChrome.SORT_DATE, Ui.dp(this, cols325[3]), 0.0f));
        } else {
            linearLayout.addView(listHeaderCell("Name", FinderChrome.SORT_NAME, 0, 1.0f));
            linearLayout.addView(listHeaderCell("Date Modified", FinderChrome.SORT_DATE, Ui.dp(this, 86.0f), SkyCycle.ICE_SOLID_C));
            linearLayout.addView(listHeaderCell("Size", FinderChrome.SORT_SIZE, Ui.dp(this, 64.0f), SkyCycle.ICE_SOLID_C));
            linearLayout.addView(listHeaderCell("Kind", FinderChrome.SORT_TYPE, Ui.dp(this, 86.0f), SkyCycle.ICE_SOLID_C));
        }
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
                    if (!(this.plugin325 && r3 == null)) {
                        TextView textViewGroupHeader = this.plugin325 ? FinderPlugin325.text325(this, GroupName, 12.0f, FinderPlugin325.DIM, true) : FinderChrome.groupHeader(this, GroupName);
                        textViewGroupHeader.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 3.0f));
                        this.listBody.addView(textViewGroupHeader);
                    }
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
        TextView textViewText = this.plugin325 ? FinderPlugin325.text325(this, str + str3, 11.5f, FinderPlugin325.DIM, true) : Ui.text(this, str + str3, 12.0f, Ui.DIM);
        if (!this.plugin325) textViewText.setTypeface(Ui.typeface(this, 1));
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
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
        linearLayout.setPadding(Ui.dp(this, this.plugin325 ? 8.0f : 12.0f), Ui.dp(this, this.plugin325 ? 6.0f : 5.0f), Ui.dp(this, this.plugin325 ? 8.0f : 12.0f), Ui.dp(this, this.plugin325 ? 6.0f : 5.0f));
        if (this.plugin325) {
            LinearLayout.LayoutParams rowLp325 = new LinearLayout.LayoutParams(-1, Ui.dp(this, 36.0f));
            rowLp325.setMargins(Ui.dp(this, 6.0f), Ui.dp(this, 1.0f), Ui.dp(this, 6.0f), Ui.dp(this, 1.0f));
            linearLayout.setLayoutParams(rowLp325);
            if (i == this.focusIndex) {
                linearLayout.setBackground(FinderPlugin325.rounded325(this, FinderPlugin325.SELECTION, 6.0f));
            } else if (i % 2 == 1) {
                linearLayout.setBackground(FinderPlugin325.rounded325(this, FinderPlugin325.ALT_ROW, 6.0f));
            } else {
                linearLayout.setBackground(FinderPlugin325.rounded325(this, FinderPlugin325.CONTENT, 6.0f));
            }
        } else if (i == this.focusIndex) {
            linearLayout.setBackgroundColor(Ui.ACCENT);
        } else if (i % 2 == 1) {
            linearLayout.setBackgroundColor(FinderChrome.withAlpha(Ui.SURFACE2, 102));
        }
        int i2 = i == this.focusIndex ? (this.plugin325 ? 0xFFFFFFFF : Ui.ACCENT_INK) : (this.plugin325 ? FinderPlugin325.TEXT : Ui.TEXT);
        int i3 = i == this.focusIndex ? (this.plugin325 ? 0xFFFFFFFF : Ui.ACCENT_INK) : (this.plugin325 ? FinderPlugin325.DIM : Ui.DIM);
        FinderChrome.IconView iconView = new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US));
        Bitmap bitmap = this.thumbs.get(entry.file.getAbsolutePath() + "@" + entry.modified);
        if (bitmap != null) {
            iconView.setThumb(bitmap);
        }
        this.iconViews.put(Integer.valueOf(i), iconView);
        linearLayout.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, this.plugin325 ? 22.0f : 26.0f), Ui.dp(this, this.plugin325 ? 22.0f : 26.0f)));
        TextView textViewText = this.plugin325 ? FinderPlugin325.text325(this, entry.label(), 13.0f, i2, false) : Ui.text(this, entry.label(), 14.0f, i2);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        textViewText.setPadding(Ui.dp(this, 8.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView kind324 = this.plugin325 ? FinderPlugin325.text325(this, kindName325(entry), 11.5f, i3, false) : Ui.text(this, kindName(entry), 12.0f, i3);
        kind324.setSingleLine(true);
        kind324.setEllipsize(TextUtils.TruncateAt.END);
        if (this.plugin325) {
            int[] cols325 = FinderPlugin325.columns325(FinderPlugin325.contentWidthDp325(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density));
            TextView size325 = FinderPlugin325.text325(this, entry.dir ? "--" : fmtBytes(entry.size), 11.5f, i3, false);
            size325.setSingleLine(true);
            linearLayout.addView(size325, new LinearLayout.LayoutParams(Ui.dp(this, cols325[1]), -2));
            linearLayout.addView(kind324, new LinearLayout.LayoutParams(Ui.dp(this, cols325[2]), -2));
            TextView date325 = FinderPlugin325.text325(this, fmtDate325(entry.modified), 11.5f, i3, false);
            date325.setSingleLine(true);
            date325.setEllipsize(TextUtils.TruncateAt.END);
            linearLayout.addView(date325, new LinearLayout.LayoutParams(Ui.dp(this, cols325[3]), -2));
        } else {
            linearLayout.addView(Ui.text(this, fmtDate(entry.modified), 12.0f, i3), new LinearLayout.LayoutParams(Ui.dp(this, 86.0f), -2));
            linearLayout.addView(Ui.text(this, entry.dir ? "—" : fmtBytes(entry.size), 12.0f, i3), new LinearLayout.LayoutParams(Ui.dp(this, 64.0f), -2));
            linearLayout.addView(kind324, new LinearLayout.LayoutParams(Ui.dp(this, 86.0f), -2));
        }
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

    private String kindName325(Entry entry) {
        if (entry.dir) return "Folder";
        String ext = FileKinds.extension(entry.file).toUpperCase(Locale.US);
        switch (iconKind(entry)) {
            case 2: return ext.isEmpty() ? "Image" : ext + " image";
            case 3: return ext.isEmpty() ? "Audio" : ext + " audio";
            case 4: return ext.isEmpty() ? "Movie" : ext + " movie";
            case 5: return "Archive";
            case 6: return "Application";
            case 7: return ext.isEmpty() ? "Text" : ext + " text";
            default: return ext.isEmpty() ? "Document" : ext + " document";
        }
    }

    private String fmtDate325(long j) {
        if (j <= 0) return "--";
        java.util.Calendar then = java.util.Calendar.getInstance();
        then.setTimeInMillis(j);
        java.util.Calendar now = java.util.Calendar.getInstance();
        boolean sameDay = then.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)
                && then.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR);
        if (sameDay) {
            return "Today, " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date(j));
        }
        now.add(java.util.Calendar.DAY_OF_YEAR, -1);
        boolean yesterday = then.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)
                && then.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR);
        if (yesterday) {
            return "Yesterday, " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date(j));
        }
        return new SimpleDateFormat("MMM d, yyyy", Locale.US).format(new Date(j));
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
        if (this.plugin325) linearLayout.setBackgroundColor(FinderPlugin325.CONTENT);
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
                linearLayout2.setBackground(this.plugin325 ? FinderPlugin325.rounded325(this, FinderPlugin325.SELECTION, 6.0f) : Ui.rounded(this, Ui.ACCENT, 6.0f));
            }
            linearLayout2.addView(new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US)), new LinearLayout.LayoutParams(Ui.dp(this, 22.0f), Ui.dp(this, 22.0f)));
            TextView textViewText = this.plugin325 ? FinderPlugin325.text325(this, entry.label(), 13.0f, z2 ? 0xFFFFFFFF : FinderPlugin325.TEXT, false) : Ui.text(this, entry.label(), 14.0f, z2 ? Ui.ACCENT_INK : Ui.TEXT);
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
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, this.plugin325 ? 196.0f : 230.0f), -1));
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
        if (this.plugin325) linearLayout.setBackgroundColor(FinderPlugin325.CONTENT);
        int i = 0;
        if (entryFocused == null) {
            linearLayout.addView(this.plugin325 ? FinderPlugin325.text325(this, "Empty folder.", 13.0f, FinderPlugin325.DIM, false) : Ui.body(this, "Empty folder."));
        } else {
            Bitmap bitmap = this.thumbs.get(entryFocused.file.getAbsolutePath() + "@" + entryFocused.modified);
            if (bitmap != null) {
                ImageView imageView = new ImageView(this);
                imageView.setImageBitmap(bitmap);
                imageView.setScaleType(this.plugin325 ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
                imageView.setAdjustViewBounds(false);
                if (this.plugin325) {
                    imageView.setPadding(Ui.dp(this, 18.0f), Ui.dp(this, 14.0f), Ui.dp(this, 18.0f), Ui.dp(this, 10.0f));
                    imageView.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { lambda$renderGallery$35(entryFocused, v); } });
                    imageView.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { lambda$renderGallery$36(entryFocused, v); return true; } });
                    linearLayout.addView(imageView, new LinearLayout.LayoutParams(-1, -1));
                } else {
                    linearLayout.addView(imageView, new LinearLayout.LayoutParams(-1, Ui.dp(this, 300.0f)));
                }
            } else {
                linearLayout.addView(new FinderChrome.IconView(this, iconKind(entryFocused), entryFocused.dir ? "" : FileKinds.extension(entryFocused.file).toUpperCase(Locale.US)), new LinearLayout.LayoutParams(Ui.dp(this, this.plugin325 ? 150.0f : 180.0f), Ui.dp(this, this.plugin325 ? 150.0f : 180.0f)));
            }
            TextView textViewText = Ui.text(this, entryFocused.label(), 17.0f, Ui.TEXT);
            if (this.plugin325) textViewText.setVisibility(8);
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
            if (this.plugin325) textViewBody.setVisibility(8);
            textViewBody.setGravity(17);
            linearLayout.addView(textViewBody);
            LinearLayout linearLayoutRow = Ui.row(this);
            if (this.plugin325) linearLayoutRow.setVisibility(8);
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
        horizontalScrollView.setBackgroundColor(this.plugin325 ? FinderPlugin325.CONTENT : FinderChrome.withAlpha(Ui.PANEL, 242));
        LinearLayout linearLayout2 = new LinearLayout(this);
        linearLayout2.setOrientation(0);
        float f = 8.0f;
        linearLayout2.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, this.plugin325 ? 6.0f : 8.0f), Ui.dp(this, 10.0f), Ui.dp(this, this.plugin325 ? 8.0f : 8.0f));
        while (i < this.entries.size()) {
            final Entry entry = this.entries.get(i);
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setOrientation(1);
            linearLayout3.setGravity(1);
            linearLayout3.setPadding(Ui.dp(this, this.plugin325 ? 3.0f : 6.0f), Ui.dp(this, 3.0f), Ui.dp(this, this.plugin325 ? 3.0f : 6.0f), Ui.dp(this, 3.0f));
            if (i == this.focusIndex) {
                linearLayout3.setBackground(this.plugin325 ? FinderPlugin325.roundedStroke325(this, FinderPlugin325.SEGMENT_BG, 8.0f, 0xFFB8B8BE) : Ui.roundedStroke(this, Ui.SURFACE2, f, Ui.ACCENT));
            }
            FinderChrome.IconView iconView = new FinderChrome.IconView(this, iconKind(entry), entry.dir ? "" : FileKinds.extension(entry.file).toUpperCase(Locale.US));
            Bitmap bitmap2 = this.thumbs.get(entry.file.getAbsolutePath() + "@" + entry.modified);
            if (bitmap2 != null) {
                iconView.setThumb(bitmap2);
            }
            this.iconViews.put(Integer.valueOf(i), iconView);
            linearLayout3.addView(iconView, new LinearLayout.LayoutParams(Ui.dp(this, this.plugin325 ? 58.0f : 52.0f), Ui.dp(this, this.plugin325 ? 44.0f : 52.0f)));
            TextView textViewText2 = Ui.text(this, entry.label(), 11.0f, Ui.TEXT);
            if (this.plugin325) textViewText2.setVisibility(8);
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
        // 3.354 editor-all-types-archive-jar-3.354
        if (!file.isDirectory()) arrayList.add("Edit / preview");
        if (!file.isDirectory() && Editor354.isArchive(file)) arrayList.add("Browse archive");
        if (!file.isDirectory() && Editor354.isJar(file)) arrayList.add("Run JAR");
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
        if ("Edit / preview".equals(str)) { openEditor(file); return; }
        if ("Browse archive".equals(str)) { Editor354.archiveBrowser(this, file); return; }
        if ("Run JAR".equals(str)) { Editor354.runJarPrompt(this, file); return; }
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
