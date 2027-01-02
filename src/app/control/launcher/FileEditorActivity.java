/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.compress.compressors.CompressorStreamFactory;
import org.apache.commons.compress.harmony.unpack200.AttributeLayout;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.EACTags;
import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

public class FileEditorActivity extends ThemedActivity {
    private static final String[][] CATEGORIES = {new String[]{"all", "▦", "All files"}, new String[]{"text", "≡", "Text"}, new String[]{"code", "⌘", AttributeLayout.ATTRIBUTE_CODE}, new String[]{"json", "{}", "JSON"}, new String[]{"xml", "<>", "XML"}, new String[]{"images", "▧", "Images"}, new String[]{AppInspectorActivity.MODE_DATABASES, "▦", "Databases"}, new String[]{"audio", "♪", "Audio"}, new String[]{"video", "▶", "Video"}, new String[]{"archives", "⬢", "Archives"}, new String[]{"apps", "⬡", "Apps"}, new String[]{"other", "•", WalletCards.NETWORK_OTHER}};
    private static final int CHUNK_CHARS = 131072;
    private static final int CHUNK_LINES = 1500;
    public static final String EXTRA_PATH = "control.editor_path";
    private static final int MAX_BYTES = 20000000;
    private int chunkIndex;
    private TextView chunkLabel;
    private LinearLayout chunkRow;
    private File currentDir;
    private EditText editor;
    private LinearLayout editorPane;
    private File file;
    private long fileBytes;
    private LinearLayout filesBody;
    private ScrollView filesScroll;
    private int highlightGen;
    private boolean loaded;
    private TextView pathLabel;
    private Runnable pendingHighlight;
    private boolean programmatic;
    private boolean showingFiles;
    private LinearLayout sidebarBody;
    private TextView status;
    private TextView titleLabel;
    private int totalLines;
    private boolean zoomed;
    private CodeEditor.Lang lang = CodeEditor.Lang.PLAIN;
    private List<String> originalChunks = new ArrayList();
    private List<String> chunks = new ArrayList();
    private List<CodeEditor.Fold> folds = new ArrayList();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String category = "all";
    private final Editor354.UndoStack undo354 = new Editor354.UndoStack();

    @Override // app.control.launcher.ThemedActivity
    protected boolean finderTitleBar() {
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void toggleZoom() {
        this.zoomed = !this.zoomed;
        try {
            Window window = getWindow();
            if (this.zoomed) {
                window.addFlags(1024);
            } else {
                window.clearFlags(1024);
            }
        } catch (Throwable th) {
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        File parentFile = null;
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PATH);
        this.file = stringExtra == null ? null : new File(stringExtra);
        if (this.file != null) {
            parentFile = this.file.isDirectory() ? this.file : this.file.getParentFile();
        }
        this.currentDir = parentFile;
        if (this.file != null && !this.file.isDirectory()) {
            this.category = categoryOf(this.file);
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        linearLayoutColumn.addView(FinderChrome.titleBar(this, "Editor · " + (this.file == null ? "" : this.file.getName()), new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.onBackPressed();
            }
        }, new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$onCreate$0();
            }
        }, new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.toggleZoom();
            }
        }));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayoutRow.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f));
        this.titleLabel = Ui.text(this, this.file == null ? "Editor" : this.file.getName(), 16.0f, Ui.TEXT);
        this.titleLabel.setTypeface(Ui.typeface(this, 1));
        this.titleLabel.setSingleLine(true);
        this.titleLabel.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutRow.addView(this.titleLabel, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button buttonSmallButton = Ui.smallButton(this, "Files");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileEditorActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Editor");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FileEditorActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        linearLayoutColumn.addView(linearLayoutRow);
        this.status = Ui.body(this, "Loading…");
        this.status.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f), Ui.dp(this, 4.0f));
        linearLayoutColumn.addView(this.status);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn2.setBackgroundColor(FinderChrome.sidebarColor());
        ScrollView scrollView = new ScrollView(this);
        this.sidebarBody = Ui.column(this);
        this.sidebarBody.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f));
        scrollView.addView(this.sidebarBody);
        linearLayoutColumn2.addView(scrollView, new LinearLayout.LayoutParams(-1, -1));
        linearLayoutRow2.addView(linearLayoutColumn2, new LinearLayout.LayoutParams(Ui.dp(this, 156.0f), -1));
        View view = new View(this);
        view.setBackgroundColor(Ui.LINE);
        linearLayoutRow2.addView(view, new LinearLayout.LayoutParams(Math.max(1, Ui.dp(this, 1.0f)), -1));
        FrameLayout frameLayout = new FrameLayout(this);
        this.filesScroll = new ScrollView(this);
        this.filesBody = Ui.column(this);
        this.filesBody.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 12.0f));
        this.filesScroll.addView(this.filesBody);
        frameLayout.addView(this.filesScroll, new FrameLayout.LayoutParams(-1, -1));
        this.editorPane = Ui.column(this);
        this.editorPane.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        LinearLayout linearLayoutRow3 = Ui.row(this);
        Button buttonSmallButton3 = Ui.smallButton(this, "Save");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$3(view2);
            }
        });
        Button buttonSmallButton4 = Ui.smallButton(this, "Format");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$4(view2);
            }
        });
        Button buttonSmallButton5 = Ui.smallButton(this, "Validate");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$5(view2);
            }
        });
        Button buttonSmallButton6 = Ui.smallButton(this, "Folds…");
        buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$6(view2);
            }
        });
        Button buttonSmallButton7 = Ui.smallButton(this, "Revert");
        buttonSmallButton7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$7(view2);
            }
        });
        linearLayoutRow3.addView(buttonSmallButton3);
        linearLayoutRow3.addView(buttonSmallButton4);
        linearLayoutRow3.addView(buttonSmallButton5);
        linearLayoutRow3.addView(buttonSmallButton6);
        linearLayoutRow3.addView(buttonSmallButton7);
        this.editorPane.addView(linearLayoutRow3, Ui.wrap(0, 0, 0, 8, this));
        // 3.354 editor-all-types-archive-jar-3.354 toolbar
        LinearLayout row354 = Ui.row(this);
        String[] labels354 = {"Find/Replace", "Undo", "Save copy", "Hex", "Archive", "Run JAR"};
        for (String label354 : labels354) {
            Button b354 = Ui.smallButton(this, label354);
            b354.setOnClickListener(v -> editor354Action(label354));
            row354.addView(b354);
        }
        this.editorPane.addView(row354, Ui.wrap(0, 0, 0, 8, this));
        this.chunkRow = Ui.row(this);
        Button buttonSmallButton8 = Ui.smallButton(this, "‹ Chunk");
        buttonSmallButton8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$8(view2);
            }
        });
        Button buttonSmallButton9 = Ui.smallButton(this, "Chunk ›");
        buttonSmallButton9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FileEditorActivity.this.lambda$onCreate$9(view2);
            }
        });
        this.chunkLabel = Ui.body(this, "");
        this.chunkRow.addView(buttonSmallButton8);
        this.chunkRow.addView(buttonSmallButton9);
        this.chunkRow.addView(this.chunkLabel);
        this.chunkRow.setVisibility(8);
        this.editorPane.addView(this.chunkRow, Ui.wrap(0, 0, 0, 8, this));
        ScrollView scrollView2 = new ScrollView(this);
        this.editor = new EditText(this);
        this.editor.setTypeface(Typeface.MONOSPACE);
        this.editor.setTextSize(13.0f);
        this.editor.setTextColor(Ui.TEXT);
        this.editor.setHintTextColor(Ui.DIM);
        this.editor.setGravity(8388659);
        this.editor.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 12.0f, Ui.LINE));
        this.editor.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f), Ui.dp(this, 12.0f));
        this.editor.setMinLines(18);
        this.editor.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.FileEditorActivity.1
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                if (FileEditorActivity.this.programmatic || !FileEditorActivity.this.loaded) {
                    return;
                }
                CodeEditor.clearFolds(editable);
                FileEditorActivity.this.scheduleHighlight();
            }
        });
        this.undo354.attach(this.editor);
        scrollView2.addView(this.editor);
        this.editorPane.addView(scrollView2, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        frameLayout.addView(this.editorPane, new FrameLayout.LayoutParams(-1, -1));
        linearLayoutRow2.addView(frameLayout, new LinearLayout.LayoutParams(0, -1, 1.0f));
        linearLayoutColumn.addView(linearLayoutRow2, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.pathLabel = Ui.body(this, this.file != null ? this.file.getAbsolutePath() : "");
        this.pathLabel.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 5.0f), Ui.dp(this, 12.0f), Ui.dp(this, 7.0f));
        this.pathLabel.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        this.pathLabel.setSingleLine(true);
        this.pathLabel.setEllipsize(TextUtils.TruncateAt.START);
        linearLayoutColumn.addView(this.pathLabel);
        setContentView(linearLayoutColumn);
        renderSidebar();
        if (this.file != null && this.file.isDirectory()) {
            lambda$renderSidebar$13();
            this.status.setText("Pick a file type, then a file.");
        } else if (this.file != null && !Editor354.isText(this.file)
                && !FileKinds.isTextLike(this.file)
                && !"images".equals(this.category)
                && !AppInspectorActivity.MODE_DATABASES.equals(this.category)) {
            lambda$renderSidebar$13();
            this.status.setText(Editor354.MARKER);
            Editor354.open(this, this.file);
        } else {
            showEditorPane();
            load();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        moveTaskToBack(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        lambda$renderSidebar$13();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        showEditorPane();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        save();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        format();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        validate(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        showFolds();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        revert();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        gotoChunk(this.chunkIndex - 1);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        gotoChunk(this.chunkIndex + 1);
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:210:0x0341  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private String categoryOf(File file) {
        byte b;
        if (file.isDirectory()) {
            return "all";
        }
        String strExtension = FileKinds.extension(file);
        switch (strExtension.hashCode()) {
            case -1973182041:
                if (!strExtension.equals("sqlite3")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case -1237894073:
                if (!strExtension.equals("gradle")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_CHR;
                }
                break;
            case -926053069:
                if (!strExtension.equals("properties")) {
                    b = -1;
                } else {
                    b = 57;
                }
                break;
            case -894935028:
                if (!strExtension.equals("sqlite")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 99:
                if (!strExtension.equals("c")) {
                    b = -1;
                } else {
                    b = 38;
                }
                break;
            case 104:
                if (!strExtension.equals("h")) {
                    b = -1;
                } else {
                    b = 41;
                }
                break;
            case 1827:
                if (!strExtension.equals(ArchiveStreamFactory.SEVEN_Z)) {
                    b = -1;
                } else {
                    b = 30;
                }
                break;
            case 3168:
                if (!strExtension.equals("cc")) {
                    b = -1;
                } else {
                    b = 40;
                }
                break;
            case 3198:
                if (!strExtension.equals("db")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 3315:
                if (!strExtension.equals(CompressorStreamFactory.GZIP)) {
                    b = -1;
                } else {
                    b = 29;
                }
                break;
            case 3401:
                if (!strExtension.equals("js")) {
                    b = -1;
                } else {
                    b = 44;
                }
                break;
            case 3433:
                if (!strExtension.equals("kt")) {
                    b = -1;
                } else {
                    b = 36;
                }
                break;
            case 3479:
                if (!strExtension.equals("md")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_CONTIG;
                }
                break;
            case 3593:
                if (!strExtension.equals("py")) {
                    b = -1;
                } else {
                    b = 43;
                }
                break;
            case 3669:
                if (!strExtension.equals("sh")) {
                    b = -1;
                } else {
                    b = 46;
                }
                break;
            case 3711:
                if (!strExtension.equals("ts")) {
                    b = -1;
                } else {
                    b = 45;
                }
                break;
            case 3842:
                if (!strExtension.equals(CompressorStreamFactory.XZ)) {
                    b = -1;
                } else {
                    b = 32;
                }
                break;
            case 96323:
                if (!strExtension.equals("aac")) {
                    b = -1;
                } else {
                    b = 21;
                }
                break;
            case 96796:
                if (!strExtension.equals(ArchiveStreamFactory.APK)) {
                    b = -1;
                } else {
                    b = 34;
                }
                break;
            case 96980:
                if (!strExtension.equals("avi")) {
                    b = -1;
                } else {
                    b = 26;
                }
                break;
            case 97669:
                if (!strExtension.equals("bmp")) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case 98010:
                if (!strExtension.equals("bz2")) {
                    b = -1;
                } else {
                    b = 33;
                }
                break;
            case 98404:
                if (!strExtension.equals("cfg")) {
                    b = -1;
                } else {
                    b = 65;
                }
                break;
            case 98723:
                if (!strExtension.equals("cpp")) {
                    b = -1;
                } else {
                    b = 39;
                }
                break;
            case 98819:
                if (!strExtension.equals("css")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_NORMAL;
                }
                break;
            case 98822:
                if (!strExtension.equals("csv")) {
                    b = -1;
                } else {
                    b = 61;
                }
                break;
            case 99189:
                if (!strExtension.equals("db3")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 100589:
                if (!strExtension.equals("env")) {
                    b = -1;
                } else {
                    b = 63;
                }
                break;
            case 102340:
                if (!strExtension.equals("gif")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 103528:
                if (!strExtension.equals("hpp")) {
                    b = -1;
                } else {
                    b = 42;
                }
                break;
            case 103649:
                if (!strExtension.equals("htm")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_SYMLINK;
                }
                break;
            case 104085:
                if (!strExtension.equals("ico")) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 104420:
                if (!strExtension.equals("ini")) {
                    b = -1;
                } else {
                    b = 58;
                }
                break;
            case 105441:
                if (!strExtension.equals("jpg")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case 106458:
                if (!strExtension.equals("m4a")) {
                    b = -1;
                } else {
                    b = 19;
                }
                break;
            case 106538:
                if (!strExtension.equals("kts")) {
                    b = -1;
                } else {
                    b = 37;
                }
                break;
            case 107332:
                if (!strExtension.equals("log")) {
                    b = -1;
                } else {
                    b = 56;
                }
                break;
            case 108184:
                if (!strExtension.equals("mkv")) {
                    b = -1;
                } else {
                    b = 23;
                }
                break;
            case 108272:
                if (!strExtension.equals("mp3")) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case 108273:
                if (!strExtension.equals("mp4")) {
                    b = -1;
                } else {
                    b = 22;
                }
                break;
            case 108308:
                if (!strExtension.equals("mov")) {
                    b = -1;
                } else {
                    b = 25;
                }
                break;
            case 109967:
                if (!strExtension.equals("ogg")) {
                    b = -1;
                } else {
                    b = 18;
                }
                break;
            case 111145:
                if (!strExtension.equals("png")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case 111277:
                if (!strExtension.equals("pro")) {
                    b = -1;
                } else {
                    b = 66;
                }
                break;
            case 112675:
                if (!strExtension.equals("rar")) {
                    b = -1;
                } else {
                    b = 31;
                }
                break;
            case 114126:
                if (!strExtension.equals("sql")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_DIR;
                }
                break;
            case 114276:
                if (!strExtension.equals("svg")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 114597:
                if (!strExtension.equals(ArchiveStreamFactory.TAR)) {
                    b = -1;
                } else {
                    b = 28;
                }
                break;
            case 115312:
                if (!strExtension.equals("txt")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_FIFO;
                }
                break;
            case 117484:
                if (!strExtension.equals("wav")) {
                    b = -1;
                } else {
                    b = 17;
                }
                break;
            case 118807:
                if (!strExtension.equals("xml")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case 119768:
                if (!strExtension.equals("yml")) {
                    b = -1;
                } else {
                    b = 60;
                }
                break;
            case 120609:
                if (!strExtension.equals(ArchiveStreamFactory.ZIP)) {
                    b = -1;
                } else {
                    b = 27;
                }
                break;
            case 3016404:
                if (!strExtension.equals("bash")) {
                    b = -1;
                } else {
                    b = 47;
                }
                break;
            case 3059492:
                if (!strExtension.equals("conf")) {
                    b = -1;
                } else {
                    b = 64;
                }
                break;
            case 3145576:
                if (!strExtension.equals("flac")) {
                    b = -1;
                } else {
                    b = 20;
                }
                break;
            case 3213227:
                if (!strExtension.equals("html")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_LINK;
                }
                break;
            case 3254818:
                if (!strExtension.equals("java")) {
                    b = -1;
                } else {
                    b = 35;
                }
                break;
            case 3268712:
                if (!strExtension.equals("jpeg")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case 3271912:
                if (!strExtension.equals("json")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 3565914:
                if (!strExtension.equals("toml")) {
                    b = -1;
                } else {
                    b = 62;
                }
                break;
            case 3645337:
                if (!strExtension.equals("webm")) {
                    b = -1;
                } else {
                    b = 24;
                }
                break;
            case 3645340:
                if (!strExtension.equals("webp")) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 3701415:
                if (!strExtension.equals("yaml")) {
                    b = -1;
                } else {
                    b = 59;
                }
                break;
            case 106756366:
                if (!strExtension.equals("plist")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 109548804:
                if (!strExtension.equals("smali")) {
                    b = -1;
                } else {
                    b = TarConstants.LF_BLK;
                }
                break;
            case 114035747:
                if (!strExtension.equals("xhtml")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return "json";
            case 1:
            case 2:
            case 3:
            case 4:
                return "xml";
            case 5:
            case 6:
            case 7:
            case 8:
                return AppInspectorActivity.MODE_DATABASES;
            case 9:
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
                return "images";
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
                return "audio";
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
                return "video";
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
                return "archives";
            case 34:
                return "apps";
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
            case 48:
            case 49:
            case 50:
            case EACTags.TRANSACTION_DATE /* 51 */:
            case EACTags.CARD_SEQUENCE_NUMBER /* 52 */:
            case 53:
                return "code";
            case 54:
            case 55:
            case 56:
            case 57:
            case EACTags.DYNAMIC_INTERNAL_AUTHENTIFICATION /* 58 */:
            case EACTags.DYNAMIC_EXTERNAL_AUTHENTIFICATION /* 59 */:
            case 60:
            case 61:
            case 62:
            case 63:
            case 64:
            case EACTags.ELEMENT_LIST /* 65 */:
            case EACTags.ADDRESS /* 66 */:
                return "text";
            default:
                return "other";
        }
    }

    private List<File> dirEntries() {
        File[] fileArrListFiles;
        ArrayList arrayList = new ArrayList();
        if (this.currentDir == null || (fileArrListFiles = this.currentDir.listFiles()) == null) {
            return arrayList;
        }
        arrayList.addAll(Arrays.asList(fileArrListFiles));
        arrayList.sort(Comparator.comparing(new Function() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda29
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return Boolean.valueOf(!((File) obj).isDirectory());
            }
        }).thenComparing(new Function() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda30
            @Override // java.util.function.Function
            public final Object apply(Object obj) {
                return ((File) obj).getName().toLowerCase(Locale.US);
            }
        }));
        return arrayList;
    }

    private void renderSidebar() {
        if (this.sidebarBody == null) {
            return;
        }
        this.sidebarBody.removeAllViews();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        for (File file : dirEntries()) {
            if (!file.isDirectory()) {
                linkedHashMap.merge(categoryOf(file), 1, new BiFunction() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda22
                    @Override // java.util.function.BiFunction
                    public final Object apply(Object obj, Object obj2) {
                        return Integer.valueOf(Integer.sum(((Integer) obj).intValue(), ((Integer) obj2).intValue()));
                    }
                });
                linkedHashMap.merge("all", 1, new BiFunction() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda22
                    @Override // java.util.function.BiFunction
                    public final Object apply(Object obj, Object obj2) {
                        return Integer.valueOf(Integer.sum(((Integer) obj).intValue(), ((Integer) obj2).intValue()));
                    }
                });
            }
        }
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "File types"));
        for (String[] strArr : CATEGORIES) {
            final String str = strArr[0];
            this.sidebarBody.addView(FinderChrome.sidebarRow(this, strArr[1], strArr[2], linkedHashMap.containsKey(str) ? ((Integer) linkedHashMap.get(str)).intValue() : 0, str.equals(this.category), new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda23
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$renderSidebar$12(str);
                }
            }));
        }
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Folder"));
        this.sidebarBody.addView(FinderChrome.sidebarRow(this, "📁", this.currentDir == null ? "—" : this.currentDir.getName(), 0, false, new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$renderSidebar$13();
            }
        }));
        if (this.currentDir != null && this.currentDir.getParentFile() != null) {
            this.sidebarBody.addView(FinderChrome.sidebarRow(this, "‹", "Parent folder", 0, false, new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda25
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$renderSidebar$14();
                }
            }));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSidebar$12(String str) {
        this.category = str;
        renderSidebar();
        lambda$renderSidebar$13();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSidebar$14() {
        this.currentDir = this.currentDir.getParentFile();
        renderSidebar();
        lambda$renderSidebar$13();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: showFilesPane, reason: merged with bridge method [inline-methods] */
    public void lambda$renderSidebar$13() {
        this.showingFiles = true;
        if (this.filesScroll != null) {
            this.filesScroll.setVisibility(0);
        }
        if (this.editorPane != null) {
            this.editorPane.setVisibility(8);
        }
        renderFiles();
    }

    private void showEditorPane() {
        this.showingFiles = false;
        if (this.filesScroll != null) {
            this.filesScroll.setVisibility(8);
        }
        if (this.editorPane != null) {
            this.editorPane.setVisibility(0);
        }
    }

    private void renderFiles() {
        if (this.filesBody == null) {
            return;
        }
        this.filesBody.removeAllViews();
        String str = this.category;
        boolean z = false;
        for (String[] strArr : CATEGORIES) {
            if (strArr[0].equals(this.category)) {
                str = strArr[2];
            }
        }
        this.filesBody.addView(Ui.text(this, str + " · " + (this.currentDir == null ? "" : this.currentDir.getAbsolutePath()), 14.0f, Ui.TEXT));
        int i = 0;
        for (final File file : dirEntries()) {
            boolean zIsDirectory = file.isDirectory();
            if ("all".equals(this.category) || (!zIsDirectory && this.category.equals(categoryOf(file)))) {
                i++;
                boolean z2 = (this.file == null || zIsDirectory || !file.getAbsolutePath().equals(this.file.getAbsolutePath())) ? z : true;
                LinearLayout linearLayoutRow = Ui.row(this);
                linearLayoutRow.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 7.0f), Ui.dp(this, 8.0f), Ui.dp(this, 7.0f));
                if (z2) {
                    linearLayoutRow.setBackground(Ui.rounded(this, Ui.SURFACE2, 8.0f));
                }
                linearLayoutRow.addView(Ui.text(this, zIsDirectory ? "📁" : glyphFor(categoryOf(file)), 15.0f, Ui.ACCENT), new LinearLayout.LayoutParams(Ui.dp(this, 30.0f), -2));
                LinearLayout linearLayoutColumn = Ui.column(this);
                TextView textViewText = Ui.text(this, file.getName() + (z2 ? "  · open" : ""), 14.0f, Ui.TEXT);
                textViewText.setSingleLine(true);
                textViewText.setEllipsize(TextUtils.TruncateAt.END);
                linearLayoutColumn.addView(textViewText);
                linearLayoutColumn.addView(Ui.body(this, zIsDirectory ? "Folder" : categoryOf(file) + " · " + size(file.length())));
                linearLayoutRow.addView(linearLayoutColumn, new LinearLayout.LayoutParams(0, -2, 1.0f));
                linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda39
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        FileEditorActivity.this.lambda$renderFiles$15(file, view);
                    }
                });
                this.filesBody.addView(linearLayoutRow);
                this.filesBody.addView(Ui.divider(this));
                z = false;
            }
        }
        if (i == 0) {
            this.filesBody.addView(Ui.body(this, "No " + str.toLowerCase(Locale.US) + " files in this folder."));
        }
        if (this.pathLabel != null && this.currentDir != null) {
            this.pathLabel.setText(this.currentDir.getAbsolutePath());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderFiles$15(File file, View view) {
        openEntry(file);
    }

    private String glyphFor(String str) {
        for (String[] strArr : CATEGORIES) {
            if (strArr[0].equals(str)) {
                return strArr[1];
            }
        }
        return "•";
    }

    private void openEntry(File file) {
        if (file.isDirectory()) {
            this.currentDir = file;
            renderSidebar();
            lambda$renderSidebar$13();
            return;
        }
        String strCategoryOf = categoryOf(file);
        if (AppInspectorActivity.MODE_DATABASES.equals(strCategoryOf)) {
            Intent intent = new Intent(this, (Class<?>) DatabaseViewerActivity.class);
            intent.putExtra(DatabaseViewerActivity.EXTRA_PATH, file.getAbsolutePath());
            startActivity(intent);
        } else {
            if ("images".equals(strCategoryOf)) {
                previewImage(file);
                return;
            }
            if ("text".equals(strCategoryOf) || "code".equals(strCategoryOf) || "json".equals(strCategoryOf) || "xml".equals(strCategoryOf) || FileKinds.isTextLike(file) || Editor354.isText(file)) {
                switchFile(file);
                return;
            }
            if (Editor354.open(this, file)) {
                return;
            }
            Ui.dialogBuilder(this).setTitle(file.getName()).setMessage(strCategoryOf + " · " + size(file.length()) + StringUtils.LF + file.getAbsolutePath() + "\n\nNot a text file — the editor edits text/code/JSON/XML; images preview and databases open the database editor from this pane.").setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
        }
    }

    private void editor354Action(String label) {
        try {
            if ("Find/Replace".equals(label)) { Editor354.findReplace(this, this.editor); return; }
            if ("Undo".equals(label)) {
                this.status.setText(this.undo354.undo(this.editor) ? "Undone" : "Nothing to undo");
                return;
            }
            if (this.file == null || this.file.isDirectory()) {
                this.status.setText("Open a file first");
                return;
            }
            if ("Save copy".equals(label)) {
                stashChunk();
                StringBuilder sb = new StringBuilder();
                for (String c : this.chunks) sb.append(c);
                File copy = Editor354.saveCopy(this.file, sb.toString());
                this.status.setText("Saved copy " + copy.getName());
                return;
            }
            if ("Hex".equals(label)) { Editor354.hexEditor(this, this.file); return; }
            if ("Archive".equals(label)) {
                if (Editor354.isArchive(this.file)) Editor354.archiveBrowser(this, this.file);
                else this.status.setText("Not an archive: " + this.file.getName());
                return;
            }
            if ("Run JAR".equals(label)) {
                if (Editor354.isJar(this.file)) Editor354.runJarPrompt(this, this.file);
                else this.status.setText("Not a JAR: " + this.file.getName());
            }
        } catch (Exception e) {
            this.status.setText("Failed: " + e.getMessage());
        }
    }

    private void previewImage(File file) {
        ImageView imageView = new ImageView(this);
        imageView.setAdjustViewBounds(true);
        imageView.setImageBitmap(BitmapFactory.decodeFile(file.getAbsolutePath()));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(imageView);
        Ui.dialogBuilder(this).setTitle(file.getName() + " · " + size(file.length())).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void switchFile(final File file) {
        if (this.file != null && file.getAbsolutePath().equals(this.file.getAbsolutePath())) {
            showEditorPane();
            return;
        }
        if (dirty()) {
            Ui.dialogBuilder(this).setTitle("Unsaved changes").setMessage("Save changes to " + this.file.getName() + " before opening " + file.getName() + "?").setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda36
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    FileEditorActivity.this.lambda$switchFile$16(file, dialogInterface, i);
                }
            }).setNegativeButton("Discard", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda37
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    FileEditorActivity.this.lambda$switchFile$17(file, dialogInterface, i);
                }
            }).setNeutralButton("Stay", (DialogInterface.OnClickListener) null).show();
            return;
        }
        doSwitchFile(file);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchFile$16(File file, DialogInterface dialogInterface, int i) {
        save();
        doSwitchFile(file);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$switchFile$17(File file, DialogInterface dialogInterface, int i) {
        doSwitchFile(file);
    }

    private void doSwitchFile(File file) {
        this.file = file;
        this.currentDir = file.getParentFile();
        this.category = categoryOf(file);
        this.loaded = false;
        this.chunks = new ArrayList();
        this.originalChunks = new ArrayList();
        this.chunkIndex = 0;
        if (this.titleLabel != null) {
            this.titleLabel.setText(file.getName());
        }
        if (this.pathLabel != null) {
            this.pathLabel.setText(file.getAbsolutePath());
        }
        this.status.setText("Loading…");
        renderSidebar();
        showEditorPane();
        load();
    }

    private void stashChunk() {
        if (this.loaded && this.chunkIndex < this.chunks.size()) {
            this.chunks.set(this.chunkIndex, this.editor.getText().toString());
        }
    }

    private boolean dirty() {
        if (!this.loaded) {
            return false;
        }
        stashChunk();
        return !this.chunks.equals(this.originalChunks);
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.showingFiles && this.file != null && !this.file.isDirectory()) {
            showEditorPane();
        } else {
            if (!dirty()) {
                super.onBackPressed();
                return;
            }
            Ui.dialogBuilder(this).setTitle("Unsaved changes").setMessage("Save changes to " + this.file.getName() + " before leaving?").setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda27
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    FileEditorActivity.this.lambda$onBackPressed$18(dialogInterface, i);
                }
            }).setNegativeButton("Discard", new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda28
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    FileEditorActivity.this.lambda$onBackPressed$19(dialogInterface, i);
                }
            }).setNeutralButton("Stay", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onBackPressed$18(DialogInterface dialogInterface, int i) {
        save();
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onBackPressed$19(DialogInterface dialogInterface, int i) {
        finish();
    }

    private void load() {
        if (this.file == null) {
            this.status.setText("No file was given to the editor.");
        } else {
            new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda18
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$load$22();
                }
            }, "control-editor-load").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$22() {
        try {
            this.fileBytes = this.file.length();
            if (this.fileBytes > 20000000) {
                throw new IllegalStateException("This file is " + size(this.fileBytes) + " — over the editor's 20 MB cap. It is not loaded, so nothing freezes; open it in chunks with a hex/text viewer or split it.");
            }
            FileInputStream fileInputStream = new FileInputStream(this.file);
            try {
                byte[] allBytes = fileInputStream.readAllBytes();
                fileInputStream.close();
                for (byte b : allBytes) {
                    if (b == 0) {
                        throw new IllegalStateException("This looks like a binary file, not text.");
                    }
                }
                String str = new String(allBytes, StandardCharsets.UTF_8);
                this.lang = CodeEditor.langFor(this.file.getName(), str.substring(0, Math.min(256, str.length())));
                final List<String> listSplitChunks = splitChunks(str);
                int i = 1;
                for (int i2 = 0; i2 < str.length(); i2++) {
                    if (str.charAt(i2) == '\n') {
                        i++;
                    }
                }
                final int iCapture = i; // M2: capture copy; i is mutated by the counting loop
                runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda31
                    @Override // java.lang.Runnable
                    public final void run() {
                        FileEditorActivity.this.lambda$load$20(listSplitChunks, iCapture);
                    }
                });
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda32
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$load$21(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$20(List list, int i) {
        this.originalChunks = new ArrayList(list);
        this.chunks = new ArrayList(list);
        this.chunkIndex = 0;
        this.totalLines = i;
        this.loaded = true;
        showChunk();
        this.status.setText(loadNotice());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$load$21(Exception exc) {
        this.status.setText("Could not open this file: " + exc.getMessage());
    }

    private String loadNotice() {
        String str = String.valueOf(this.lang) + " · " + size(this.fileBytes) + " · " + this.totalLines + " lines. ";
        if (this.chunks.size() > 1) {
            return str + "Large file: chunked into " + this.chunks.size() + " chunks (~1500 lines each), one rendered at a time so it cannot freeze. Highlighting/folding run per chunk off-thread. Save joins all chunks.";
        }
        return str + "Highlighting/folding on (Folds… to collapse functions/blocks). Save writes back to the same file.";
    }

    private static List<String> splitChunks(String str) {
        ArrayList arrayList = new ArrayList();
        int i = 0;
        int i2 = 0;
        for (int i3 = 0; i3 < str.length(); i3++) {
            if (str.charAt(i3) == '\n') {
                i2++;
            }
            if ((i2 >= 1500 || i3 - i >= 131072) && str.charAt(i3) == '\n') {
                int i4 = i3 + 1;
                arrayList.add(str.substring(i, i4));
                i = i4;
                i2 = 0;
            }
        }
        arrayList.add(str.substring(i));
        return arrayList;
    }

    private void gotoChunk(int i) {
        if (!this.loaded || i < 0 || i >= this.chunks.size()) {
            return;
        }
        stashChunk();
        this.chunkIndex = i;
        showChunk();
    }

    private void showChunk() {
        this.programmatic = true;
        this.editor.setText(this.chunks.get(this.chunkIndex));
        this.editor.setSelection(0);
        this.programmatic = false;
        this.chunkRow.setVisibility(this.chunks.size() <= 1 ? 8 : 0);
        this.chunkLabel.setText(" Chunk " + (this.chunkIndex + 1) + SharePayload.PAGE_PATH + this.chunks.size());
        scheduleHighlight();
        computeFoldsAsync();
    }

    private void revert() {
        if (this.loaded) {
            this.chunks = new ArrayList(this.originalChunks);
            this.chunkIndex = Math.min(this.chunkIndex, this.chunks.size() - 1);
            showChunk();
            this.status.setText("Reverted to the saved file.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void scheduleHighlight() {
        if (this.pendingHighlight != null) {
            this.handler.removeCallbacks(this.pendingHighlight);
        }
        this.pendingHighlight = new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.highlightAsync();
            }
        };
        this.handler.postDelayed(this.pendingHighlight, 350L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void highlightAsync() {
        if (!this.loaded || this.lang == CodeEditor.Lang.PLAIN) {
            return;
        }
        final String string = this.editor.getText().toString();
        final int i = this.highlightGen + 1;
        this.highlightGen = i;
        new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda40
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$highlightAsync$24(string, i);
            }
        }, "control-editor-highlight").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$highlightAsync$24(final String str, final int i) {
        final List<CodeEditor.Hl> listComputeHighlight = CodeEditor.computeHighlight(str, this.lang);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$highlightAsync$23(i, str, listComputeHighlight);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$highlightAsync$23(int i, String str, List list) {
        if (i != this.highlightGen || isFinishing() || !this.editor.getText().toString().equals(str)) {
            return;
        }
        this.programmatic = true;
        CodeEditor.applyHighlight(this.editor.getText(), list);
        this.programmatic = false;
    }

    private void computeFoldsAsync() {
        this.folds = new ArrayList();
        if (!this.loaded || this.lang == CodeEditor.Lang.PLAIN) {
            return;
        }
        final String string = this.editor.getText().toString();
        new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda34
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$computeFoldsAsync$26(string);
            }
        }, "control-editor-folds").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$computeFoldsAsync$26(final String str) {
        final List<CodeEditor.Fold> listComputeFolds = CodeEditor.computeFolds(str, this.lang);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$computeFoldsAsync$25(str, listComputeFolds);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$computeFoldsAsync$25(String str, List list) {
        if (!isFinishing() && this.editor.getText().toString().equals(str)) {
            this.folds = list;
        }
    }

    private void showFolds() {
        if (this.loaded) {
            final String string = this.editor.getText().toString();
            this.status.setText("Scanning fold regions…");
            new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda19
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$showFolds$29(string);
                }
            }, "control-editor-foldscan").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showFolds$29(final String str) {
        final List<CodeEditor.Fold> listComputeFolds = CodeEditor.computeFolds(str, this.lang);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$showFolds$28(str, listComputeFolds);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showFolds$28(String str, List list) {
        if (isFinishing()) {
            return;
        }
        if (!this.editor.getText().toString().equals(str)) {
            this.status.setText("Text changed while scanning folds — tap Folds… again.");
            return;
        }
        this.folds = list;
        if (this.folds.isEmpty()) {
            this.status.setText("No collapsible blocks in this" + (this.chunks.size() > 1 ? " chunk" : " file") + " (" + String.valueOf(this.lang) + ").");
            return;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add("Fold all (" + this.folds.size() + " blocks)");
        arrayList.add("Unfold all");
        int iMin = Math.min(this.folds.size(), 200);
        for (int i = 0; i < iMin; i++) {
            CodeEditor.Fold fold = this.folds.get(i);
            arrayList.add((CodeEditor.isFolded(this.editor.getText(), fold) ? "▸ " : "▾ ") + "line " + fold.line + " · " + fold.label + "  (" + fold.lines + " lines)");
        }
        Ui.dialogBuilder(this).setTitle("Fold / unfold" + (this.folds.size() > iMin ? " (first " + iMin + " of " + this.folds.size() + ")" : "")).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda38
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                FileEditorActivity.this.lambda$showFolds$27(dialogInterface, i2);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showFolds$27(DialogInterface dialogInterface, int i) {
        this.programmatic = true;
        if (i == 0) {
            Iterator<CodeEditor.Fold> it = this.folds.iterator();
            while (it.hasNext()) {
                CodeEditor.setFold(this.editor.getText(), it.next(), true);
            }
        } else if (i == 1) {
            CodeEditor.clearFolds(this.editor.getText());
        } else {
            CodeEditor.Fold fold = this.folds.get(i - 2);
            CodeEditor.setFold(this.editor.getText(), fold, true ^ CodeEditor.isFolded(this.editor.getText(), fold));
        }
        this.programmatic = false;
        this.status.setText("Folded text is hidden by span only — Save writes the full file.");
    }

    private String fullText() {
        stashChunk();
        return String.join("", this.chunks);
    }

    private void save() {
        if (this.file == null || !this.loaded) {
            return;
        }
        final String strFullText = fullText();
        this.status.setText("Saving…");
        new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$save$32(strFullText);
            }
        }, "control-editor-save").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$save$32(final String str) {
        File file;
        try {
            Editor354.backup(this.file); // 3.354 .bak before overwrite
            File parentFile = this.file.getParentFile();
            if (parentFile == null) {
                file = null;
            } else {
                file = new File(parentFile, "." + this.file.getName() + ".control-tmp");
            }
            if (file != null) {
                FileOutputStream fileOutputStream = new FileOutputStream(file);
                try {
                    fileOutputStream.write(str.getBytes(StandardCharsets.UTF_8));
                    fileOutputStream.close();
                    if (!file.renameTo(this.file)) {
                        FileOutputStream fileOutputStream2 = new FileOutputStream(this.file);
                        try {
                            fileOutputStream2.write(str.getBytes(StandardCharsets.UTF_8));
                            fileOutputStream2.close();
                            file.delete();
                        } catch (Throwable th) {
                            try {
                                fileOutputStream2.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                            throw th;
                        }
                    }
                } catch (Throwable th3) {
                    try {
                        fileOutputStream.close();
                    } catch (Throwable th4) {
                        th3.addSuppressed(th4);
                    }
                    throw th3;
                }
            } else {
                FileOutputStream fileOutputStream3 = new FileOutputStream(this.file);
                try {
                    fileOutputStream3.write(str.getBytes(StandardCharsets.UTF_8));
                    fileOutputStream3.close();
                } catch (Throwable th5) {
                    try {
                        fileOutputStream3.close();
                    } catch (Throwable th6) {
                        th5.addSuppressed(th6);
                    }
                    throw th5;
                }
            }
            runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$save$30(str);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    FileEditorActivity.this.lambda$save$31(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$save$30(String str) {
        this.originalChunks = new ArrayList(this.chunks);
        this.fileBytes = str.getBytes(StandardCharsets.UTF_8).length;
        this.status.setText("Saved " + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date()) + " (" + size(this.fileBytes) + ").");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$save$31(Exception exc) {
        this.status.setText("Save failed: " + exc.getMessage());
    }

    private void format() {
        if (this.loaded) {
            if (this.chunks.size() > 1) {
                this.status.setText("Format applies to single-chunk files; this file is chunked (" + this.chunks.size() + " chunks) — formatting would reflow chunk boundaries. Edit chunks as-is.");
            } else {
                final String string = this.editor.getText().toString();
                new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda26
                    @Override // java.lang.Runnable
                    public final void run() {
                        FileEditorActivity.this.lambda$format$34(string);
                    }
                }, "control-editor-format").start();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$format$34(String str) {
        String str2 = null;
        String xmlText = null;
        try {
            if (this.lang == CodeEditor.Lang.XML) {
                xmlText = formatXmlText(str);
            } else if (this.lang == CodeEditor.Lang.JSON) {
                String strTrim = str.trim();
                String string = strTrim.startsWith("[")
                        ? new JSONArray(strTrim).toString(2)
                        : new JSONObject(strTrim).toString(2);
                xmlText = string + StringUtils.LF;
            } else {
                str2 = "Format applies to XML and JSON files (this is " + String.valueOf(this.lang) + ").";
            }
        } catch (Exception e) {
            str2 = "Could not format: " + e.getMessage();
        }
        final String err = str2;
        final String out = xmlText;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$format$33(err, out);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$format$33(String str, String str2) {
        if (str != null) {
            this.status.setText(str);
            return;
        }
        this.chunks.set(0, str2);
        showChunk();
        this.status.setText("Formatted. Save to keep it.");
    }

    private boolean validate(boolean z) {
        if (!this.loaded) {
            return false;
        }
        if (this.lang != CodeEditor.Lang.XML && this.lang != CodeEditor.Lang.JSON) {
            if (z) {
                this.status.setText("Validate applies to XML and JSON (this is " + String.valueOf(this.lang) + ").");
            }
            return false;
        }
        final String strFullText = fullText();
        new Thread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$validate$36(strFullText);
            }
        }, "control-editor-validate").start();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$validate$36(String str) {
        String str2; // M2: blank final assigned in both try and catch is illegal; capture copy below
        try {
            if (this.lang == CodeEditor.Lang.XML) {
                while (newParser(str).next() != 1) {
                }
                str2 = "XML is valid.";
            } else {
                String strTrim = str.trim();
                if (strTrim.startsWith("[")) {
                    new JSONArray(strTrim);
                } else {
                    new JSONObject(strTrim);
                }
                str2 = "JSON is valid.";
            }
        } catch (Exception e) {
            str2 = String.valueOf(this.lang) + " error: " + e.getMessage();
        }
        final String str2Capture = str2;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.FileEditorActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                FileEditorActivity.this.lambda$validate$35(str2Capture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$validate$35(String str) {
        this.status.setText(str);
    }

    private XmlPullParser newParser(String str) throws Exception {
        XmlPullParserFactory xmlPullParserFactoryNewInstance = XmlPullParserFactory.newInstance();
        xmlPullParserFactoryNewInstance.setNamespaceAware(false);
        XmlPullParser xmlPullParserNewPullParser = xmlPullParserFactoryNewInstance.newPullParser();
        xmlPullParserNewPullParser.setInput(new StringReader(str));
        return xmlPullParserNewPullParser;
    }

    private String formatXmlText(String str) throws Exception {
        XmlPullParser xmlPullParserNewParser = newParser(str);
        StringBuilder sb = new StringBuilder();
        int iMax = 0;
        for (int eventType = xmlPullParserNewParser.getEventType(); eventType != 1; eventType = xmlPullParserNewParser.next()) {
            if (eventType == 2) {
                sb.append(spaces(iMax)).append('<').append(xmlPullParserNewParser.getName());
                for (int i = 0; i < xmlPullParserNewParser.getAttributeCount(); i++) {
                    sb.append(' ').append(xmlPullParserNewParser.getAttributeName(i)).append("=\"").append(escape(xmlPullParserNewParser.getAttributeValue(i))).append('\"');
                }
                if (xmlPullParserNewParser.isEmptyElementTag()) {
                    sb.append("/>\n");
                } else {
                    sb.append(">\n");
                    iMax++;
                }
            } else if (eventType == 3) {
                if (!xmlPullParserNewParser.isEmptyElementTag()) {
                    iMax = Math.max(0, iMax - 1);
                    sb.append(spaces(iMax)).append("</").append(xmlPullParserNewParser.getName()).append(">\n");
                }
            } else if (eventType == 4) {
                String strTrim = xmlPullParserNewParser.getText() != null ? xmlPullParserNewParser.getText().trim() : "";
                if (!strTrim.isEmpty()) {
                    sb.append(spaces(iMax)).append(escape(strTrim)).append('\n');
                }
            } else if (eventType == 9) {
                sb.append(spaces(iMax)).append("<!--").append(xmlPullParserNewParser.getText() != null ? xmlPullParserNewParser.getText().trim() : "").append("-->\n");
            } else if (eventType == 8) {
                sb.append(spaces(iMax)).append("<?").append(xmlPullParserNewParser.getText() != null ? xmlPullParserNewParser.getText().trim() : "").append("?>\n");
            }
        }
        return sb.toString();
    }

    private String spaces(int i) {
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < i; i2++) {
            sb.append("  ");
        }
        return sb.toString();
    }

    private String escape(String str) {
        return str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String size(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
    }
}
