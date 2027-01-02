/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class DatabaseViewerActivity extends ThemedActivity {
    public static final String EXTRA_PATH = "control.database_path";
    public static final String EXTRA_PKG = "control.database_pkg";
    public static final String EXTRA_REL = "control.database_rel";
    public static final String EXTRA_TABLE = "control.database_table";
    public static final String EXTRA_QUERY = "control.database_query";
    private File copy;
    private String currentTable;
    private SQLiteDatabase db;
    private boolean editable;
    private File file;
    private TextView output;
    private int page;
    private TextView pageLabel;
    private TextView pathLabel;
    private String pkg;
    private EditText query;
    private String rel;
    private String initialTable344;
    private String initialQuery344;
    private LinearLayout rowBox;
    private LinearLayout sidebarBody;
    private TextView status;
    private boolean zoomed;
    private final List<String[]> tableRows = new ArrayList();
    private final Map<String, Long> tableCounts = new LinkedHashMap();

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

    @Override // app.control.launcher.ThemedActivity
    protected boolean finderTitleBar() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        String str;
        super.onCreate(bundle);
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PATH);
        this.file = stringExtra == null ? null : new File(stringExtra);
        this.pkg = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PKG);
        this.rel = getIntent() != null ? getIntent().getStringExtra(EXTRA_REL) : null;
        this.initialTable344 = getIntent() != null ? getIntent().getStringExtra(EXTRA_TABLE) : null;
        this.initialQuery344 = getIntent() != null ? getIntent().getStringExtra(EXTRA_QUERY) : null;
        this.editable = (this.pkg == null || this.rel == null) ? false : true;
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        String str2 = "";
        linearLayoutColumn.addView(FinderChrome.titleBar(this, "Database · " + (this.file == null ? "" : this.file.getName()), new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.onBackPressed();
            }
        }, new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.lambda$onCreate$0();
            }
        }, new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.toggleZoom();
            }
        }));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayoutRow.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f));
        this.query = Ui.input(this, "SELECT …");
        this.query.setTypeface(Typeface.MONOSPACE);
        linearLayoutRow.addView(this.query, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button buttonSmallButton = Ui.smallButton(this, "Run query");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DatabaseViewerActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "‹");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DatabaseViewerActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this, "›");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DatabaseViewerActivity.this.lambda$onCreate$3(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        linearLayoutColumn.addView(linearLayoutRow);
        this.status = Ui.body(this, "Opening…");
        this.status.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f), Ui.dp(this, 2.0f));
        linearLayoutColumn.addView(this.status);
        this.pageLabel = Ui.body(this, "");
        this.pageLabel.setPadding(Ui.dp(this, 12.0f), 0, Ui.dp(this, 12.0f), Ui.dp(this, 4.0f));
        linearLayoutColumn.addView(this.pageLabel);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn2.setBackgroundColor(FinderChrome.sidebarColor());
        ScrollView scrollView = new ScrollView(this);
        this.sidebarBody = Ui.column(this);
        this.sidebarBody.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f));
        scrollView.addView(this.sidebarBody);
        linearLayoutColumn2.addView(scrollView, new LinearLayout.LayoutParams(-1, -1));
        linearLayoutRow2.addView(linearLayoutColumn2, new LinearLayout.LayoutParams(Ui.dp(this, 168.0f), -1));
        View view = new View(this);
        view.setBackgroundColor(Ui.LINE);
        linearLayoutRow2.addView(view, new LinearLayout.LayoutParams(Math.max(1, Ui.dp(this, 1.0f)), -1));
        LinearLayout linearLayoutColumn3 = Ui.column(this);
        linearLayoutColumn3.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f));
        if (this.editable) {
            LinearLayout linearLayoutRow3 = Ui.row(this);
            Button buttonSmallButton4 = Ui.smallButton(this, "Write back as app (backup first)");
            buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda12
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    DatabaseViewerActivity.this.lambda$onCreate$4(view2);
                }
            });
            linearLayoutRow3.addView(buttonSmallButton4);
            Button buttonSmallButton5 = Ui.smallButton(this, "Force-stop app");
            buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda13
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    DatabaseViewerActivity.this.lambda$onCreate$7(view2);
                }
            });
            linearLayoutRow3.addView(buttonSmallButton5);
            linearLayoutColumn3.addView(linearLayoutRow3, Ui.wrap(0, 0, 0, 8, this));
        }
        ScrollView scrollView2 = new ScrollView(this);
        this.rowBox = Ui.column(this);
        scrollView2.addView(this.rowBox);
        linearLayoutColumn3.addView(scrollView2, new LinearLayout.LayoutParams(-1, 0, 1.2f));
        ScrollView scrollView3 = new ScrollView(this);
        this.output = Ui.text(this, "", 12.0f, Ui.TEXT);
        this.output.setTypeface(Typeface.MONOSPACE);
        this.output.setTextIsSelectable(true);
        this.output.setPadding(Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f), Ui.dp(this, 10.0f));
        scrollView3.addView(this.output);
        linearLayoutColumn3.addView(scrollView3, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        linearLayoutRow2.addView(linearLayoutColumn3, new LinearLayout.LayoutParams(0, -1, 1.0f));
        linearLayoutColumn.addView(linearLayoutRow2, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        if (this.file != null) {
            String absolutePath = this.file.getAbsolutePath();
            if (this.editable) {
                str = "  ·  editable copy of " + this.pkg + SharePayload.PAGE_PATH + this.rel;
            } else {
                str = "  ·  read-only copy";
            }
            str2 = absolutePath + str;
        }
        this.pathLabel = Ui.body(this, str2);
        this.pathLabel.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 5.0f), Ui.dp(this, 12.0f), Ui.dp(this, 7.0f));
        this.pathLabel.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayoutColumn.addView(this.pathLabel);
        setContentView(linearLayoutColumn);
        open();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        moveTaskToBack(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        runQuery();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        if (this.currentTable != null && this.page > 0) {
            this.page--;
            showTable(this.currentTable);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(View view) {
        if (this.currentTable != null) {
            this.page++;
            showTable(this.currentTable);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        confirmWriteBack();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        new Thread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.lambda$onCreate$6();
            }
        }, "control-dbedit-stop").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6() {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result resultForceStop = PrivilegedHelperClient.forceStop(this.pkg);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.lambda$onCreate$5(resultForceStop);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(PrivilegedHelperClient.Result result) {
        Toast.makeText(this, result.message, 1).show();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.db != null) {
            this.db.close();
        }
        if (this.copy != null) {
            this.copy.delete();
            new File(this.copy.getAbsolutePath() + "-wal").delete();
            new File(this.copy.getAbsolutePath() + "-shm").delete();
        }
        super.onDestroy();
    }

    private void open() {
        if (this.file == null) {
            this.status.setText("No database file was given.");
        } else {
            new Thread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda16
                @Override // java.lang.Runnable
                public final void run() {
                    DatabaseViewerActivity.this.lambda$open$10();
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$open$10() {
        try {
            this.copy = new File(getCacheDir(), "dbview-" + System.currentTimeMillis() + ".sqlite");
            copyFile(this.file, this.copy);
            copySidecar("-wal");
            copySidecar("-shm");
            int i = 0;
            this.copy.setReadable(true, false);
            this.copy.setWritable(true, false);
            String[] strArr = {"-wal", "-shm"};
            for (int i2 = 0; i2 < 2; i2++) {
                File file = new File(this.copy.getAbsolutePath() + strArr[i2]);
                if (file.exists()) {
                    file.setReadable(true, false);
                    file.setWritable(true, false);
                }
            }
            String absolutePath = this.copy.getAbsolutePath();
            if (!this.editable) {
                i = 1;
            }
            this.db = SQLiteDatabase.openDatabase(absolutePath, null, i);
            runOnUiThread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    DatabaseViewerActivity.this.lambda$open$8();
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    DatabaseViewerActivity.this.lambda$open$9(e);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$open$8() {
        String str;
        TextView textView = this.status;
        if (this.editable) {
            str = "Editable copy of " + this.pkg + SharePayload.PAGE_PATH + this.rel + ". Tap a table, tap a row to edit cells, run SQL, then Write back as app. Force-stop the app first so its WAL cannot replay over your edit.";
        } else {
            str = "Opened read-only from a cache copy. Tap a table or run a SELECT query.";
        }
        textView.setText(str);
        loadTables();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$open$9(Exception exc) {
        String str;
        TextView textView = this.status;
        String absolutePath = this.file.getAbsolutePath();
        String message = exc.getMessage();
        if (this.editable) {
            str = " — copy-out staging or debuggable state; reopen via Debug → Database after updating Control.";
        } else {
            str = "";
        }
        textView.setText("Could not open this database (" + absolutePath + "): " + message + str);
    }

    private void copySidecar(String str) {
        File file = new File(this.file.getAbsolutePath() + str);
        if (file.exists()) {
            try {
                copyFile(file, new File(this.copy.getAbsolutePath() + str));
            } catch (Exception e) {
            }
        }
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    private void copyFile(File file, File file2) throws Exception {
        try (FileInputStream fileInputStream = new FileInputStream(file);
             FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
            byte[] bArr = new byte[65536];
            int i;
            while ((i = fileInputStream.read(bArr)) > 0) {
                fileOutputStream.write(bArr, 0, i);
            }
        }
    }

    private void loadTables() {
        String string;
        this.tableRows.clear();
        this.tableCounts.clear();
        try {
            Cursor cursorRawQuery = this.db.rawQuery("SELECT type, name, sql FROM sqlite_master WHERE type IN ('table','view') ORDER BY type, name", null);
            while (cursorRawQuery.moveToNext()) {
                try {
                    this.tableRows.add(new String[]{cursorRawQuery.getString(0), cursorRawQuery.getString(1), cursorRawQuery.getString(2)});
                } catch (Throwable th) {
                    if (cursorRawQuery != null) {
                        try {
                            cursorRawQuery.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            }
            if (cursorRawQuery != null) {
                cursorRawQuery.close();
            }
            StringBuilder sb = new StringBuilder();
            for (String[] strArr : this.tableRows) {
                long j = -1;
                try {
                    Cursor cursorRawQuery2 = this.db.rawQuery("SELECT COUNT(*) FROM " + quoteIdent(strArr[1]), null);
                    try {
                        if (cursorRawQuery2.moveToFirst()) {
                            j = cursorRawQuery2.getLong(0);
                        }
                        if (cursorRawQuery2 != null) {
                            cursorRawQuery2.close();
                        }
                    } catch (Throwable th3) {
                        if (cursorRawQuery2 != null) {
                            try {
                                cursorRawQuery2.close();
                            } catch (Throwable th4) {
                                th3.addSuppressed(th4);
                            }
                        }
                        throw th3;
                    }
                } catch (Exception e) {
                }
                this.tableCounts.put(strArr[1], Long.valueOf(j));
                sb.append(strArr[0]).append(' ').append(strArr[1]).append('\n');
                if (strArr[2] != null) {
                    sb.append(strArr[2]).append(";\n\n");
                }
            }
            renderSidebar();
            if (this.currentTable == null && this.initialTable344 != null) {
                this.page = 0;
                showTable(this.initialTable344);
                if (this.initialQuery344 != null && this.query != null) {
                    this.query.setText(this.initialQuery344);
                    runQuery();
                }
            } else if (this.currentTable == null && !this.tableRows.isEmpty()) {
                this.page = 0;
                showTable(this.tableRows.get(0)[1]);
            } else if (this.currentTable == null) {
                TextView textView = this.output;
                if (this.tableRows.isEmpty()) {
                    string = "No tables or views found.";
                } else {
                    string = sb.toString();
                }
                textView.setText(string);
            }
        } catch (Exception e2) {
            this.status.setText("Could not list tables: " + e2.getMessage());
        }
    }

    private void renderSidebar() {
        if (this.sidebarBody == null) {
            return;
        }
        this.sidebarBody.removeAllViews();
        this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Tables"));
        boolean z = false;
        boolean z2 = false;
        for (String[] strArr : this.tableRows) {
            boolean zEquals = "view".equals(strArr[0]);
            if (zEquals && !z2) {
                this.sidebarBody.addView(FinderChrome.sidebarHeader(this, "Views"));
                z2 = true;
            }
            if (!zEquals) {
                z = true;
            }
            final String str = strArr[1];
            long jLongValue = this.tableCounts.containsKey(str) ? this.tableCounts.get(str).longValue() : -1L;
            this.sidebarBody.addView(FinderChrome.sidebarRow(this, zEquals ? "◫" : "▦", str, jLongValue > 0 ? (int) Math.min(jLongValue, 2147483647L) : 0, str.equals(this.currentTable), new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    DatabaseViewerActivity.this.lambda$renderSidebar$11(str);
                }
            }));
        }
        if (!z && !z2) {
            this.sidebarBody.addView(Ui.body(this, "No tables"));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSidebar$11(String str) {
        this.page = 0;
        showTable(str);
    }

    private void showTable(String str) {
        if (this.db == null) {
            return;
        }
        this.currentTable = str;
        renderSidebar();
        String strQuoteIdent = quoteIdent(str);
        StringBuilder sb = new StringBuilder();
        try {
            Cursor cursorRawQuery = this.db.rawQuery("PRAGMA table_info(" + strQuoteIdent + ")", null);
            try {
                sb.append("Columns\n");
                while (cursorRawQuery.moveToNext()) {
                    sb.append(cursorRawQuery.getString(1)).append("  ").append(cursorRawQuery.getString(2));
                    if (cursorRawQuery.getInt(5) > 0) {
                        sb.append("  PK");
                    }
                    if (cursorRawQuery.getInt(3) > 0) {
                        sb.append("  NOT NULL");
                    }
                    sb.append('\n');
                }
                if (cursorRawQuery != null) {
                    cursorRawQuery.close();
                }
            } catch (Throwable th) {
                if (cursorRawQuery != null) {
                    try {
                        cursorRawQuery.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        } catch (Exception e) {
            sb.append("Schema error: ").append(e.getMessage()).append('\n');
        }
        sb.append("\nRows (page ").append(this.page + 1).append(", 100 per page)\n");
        try {
            Cursor cursorRawQuery2 = this.db.rawQuery("SELECT * FROM " + strQuoteIdent + " LIMIT 100 OFFSET " + (this.page * 100), null);
            try {
                sb.append(render(cursorRawQuery2, 100));
                if (cursorRawQuery2 != null) {
                    cursorRawQuery2.close();
                }
                loadRowButtons(str);
                this.pageLabel.setText(str + " · page " + (this.page + 1));
                this.output.setText(sb.toString());
            } catch (Throwable th3) {
                if (cursorRawQuery2 != null) {
                    try {
                        cursorRawQuery2.close();
                    } catch (Throwable th4) {
                        th3.addSuppressed(th4);
                    }
                }
                throw th3;
            }
        } catch (Exception e2) {
            sb.append("Row error: ").append(e2.getMessage());
        }
    }

    private void runQuery() {
        if (this.db == null) {
            return;
        }
        String strTrim = this.query.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        String upperCase = strTrim.split("\\s+", 2)[0].toUpperCase(Locale.US);
        boolean z = upperCase.equals("SELECT") || upperCase.equals("WITH") || upperCase.equals("PRAGMA") || upperCase.equals("EXPLAIN");
        if (!z && !this.editable) {
            this.status.setText("Read-only viewer: only SELECT, WITH, PRAGMA, or EXPLAIN queries run.");
            return;
        }
        if (strTrim.endsWith(";")) {
            strTrim = strTrim.substring(0, strTrim.length() - 1);
        }
        if (strTrim.contains(";")) {
            this.status.setText("One statement at a time.");
            return;
        }
        if (!z) {
            try {
                this.db.execSQL(strTrim);
                Cursor cursorRawQuery = this.db.rawQuery("SELECT changes()", null);
                try {
                    long j = cursorRawQuery.moveToFirst() ? cursorRawQuery.getLong(0) : -1L;
                    if (cursorRawQuery != null) {
                        cursorRawQuery.close();
                    }
                    this.status.setText("SQL ran on the editable copy" + (j >= 0 ? " · " + j + " row(s) changed" : "") + ". Write back as app to apply it.");
                    loadTables();
                    if (this.currentTable != null) {
                        showTable(this.currentTable);
                        return;
                    }
                    return;
                } catch (Throwable th) {
                    if (cursorRawQuery != null) {
                        try {
                            cursorRawQuery.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            } catch (Exception e) {
                this.status.setText("SQL error: " + e.getMessage());
                return;
            }
        }
        this.currentTable = null;
        this.pageLabel.setText("Query result");
        try {
            Cursor cursorRawQuery2 = this.db.rawQuery(strTrim, null);
            try {
                this.output.setText(render(cursorRawQuery2, 200));
                this.status.setText(this.editable ? "Query ran on the editable copy." : "Query ran read-only.");
                if (cursorRawQuery2 != null) {
                    cursorRawQuery2.close();
                }
            } catch (Throwable th3) {
                if (cursorRawQuery2 != null) {
                    try {
                        cursorRawQuery2.close();
                    } catch (Throwable th4) {
                        th3.addSuppressed(th4);
                    }
                }
                throw th3;
            }
        } catch (Exception e2) {
            this.status.setText("Query error: " + e2.getMessage());
        }
    }

    private String render(Cursor cursor, int i) {
        StringBuilder sb = new StringBuilder();
        String[] columnNames = cursor.getColumnNames();
        sb.append(String.join(" | ", columnNames)).append('\n');
        int i2 = 0;
        while (cursor.moveToNext() && i2 < i) {
            for (int i3 = 0; i3 < columnNames.length; i3++) {
                if (i3 > 0) {
                    sb.append(" | ");
                }
                sb.append(cell(cursor, i3));
            }
            sb.append('\n');
            i2++;
        }
        if (i2 == 0) {
            sb.append("(no rows)\n");
        }
        if (cursor.moveToNext()) {
            sb.append("… more rows not shown\n");
        }
        return sb.toString();
    }

    private String cell(Cursor cursor, int i) {
        if (cursor.isNull(i)) {
            return "NULL";
        }
        if (cursor.getType(i) == 4) {
            byte[] blob = cursor.getBlob(i);
            return "<blob " + (blob != null ? blob.length : 0) + " bytes>";
        }
        String string = cursor.getString(i);
        if (string == null) {
            return "";
        }
        String strReplace = string.replace(StringUtils.LF, "\\n");
        if (strReplace.length() > 200) {
            return strReplace.substring(0, 200) + "…";
        }
        return strReplace;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r14v0 */
    /* JADX WARN: Type inference failed for: r14v1, types: [boolean, int] */
    /* JADX WARN: Type inference failed for: r14v3 */
    private void loadRowButtons(final String str) {
        Cursor cursorRawQuery;
        boolean z;
        if (this.rowBox == null || this.db == null) {
            return;
        }
        this.rowBox.removeAllViews();
        final String strQuoteIdent = quoteIdent(str);
        String str2 = null;
        var r14 = 0;
        try {
            cursorRawQuery = this.db.rawQuery("SELECT rowid, * FROM " + strQuoteIdent + " LIMIT 100 OFFSET " + (this.page * 100), null);
            z = true;
        } catch (Exception e) {
            try {
                cursorRawQuery = this.db.rawQuery("SELECT * FROM " + strQuoteIdent + " LIMIT 100 OFFSET " + (this.page * 100), null);
                z = false;
            } catch (Exception e2) {
                this.status.setText("Row error: " + e2.getMessage());
                return;
            }
        }
        if (!this.editable) {
            this.rowBox.addView(Ui.body(this, "Rows of " + str + " (read-only — tap a row to view it; open via the debug menu to edit cells)"), Ui.wrap(0, 0, 0, 6, this));
        }
        Button button = Ui.button(this, "＋ Add row to " + str, true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DatabaseViewerActivity.this.lambda$loadRowButtons$12(strQuoteIdent, str, view);
            }
        });
        if (this.editable) {
            this.rowBox.addView(button, Ui.wrap(0, 0, 0, 6, this));
        }
        try {
            String[] columnNames = cursorRawQuery.getColumnNames();
            int i = z ? 1 : 0;
            while (cursorRawQuery.moveToNext()) {
                final long j = z ? cursorRawQuery.getLong(r14) : -1L;
                final String[] strArr = new String[columnNames.length];
                final boolean[] zArr = new boolean[columnNames.length];
                StringBuilder sb = new StringBuilder();
                if (z) {
                    sb.append("rowid ").append(j).append(" · ");
                }
                for (int i2 = i; i2 < columnNames.length; i2++) {
                    zArr[i2] = cursorRawQuery.isNull(i2);
                    strArr[i2] = zArr[i2] ? str2 : cursorRawQuery.getString(i2);
                    if (i2 > i) {
                        sb.append(" | ");
                    }
                    sb.append(columnNames[i2]).append("=").append(cell(cursorRawQuery, i2));
                }
                Button button2 = Ui.button(this, sb.toString(), false);
                button2.setGravity(8388627);
                button2.setTypeface(Typeface.MONOSPACE);
                button2.setTextSize(12.0f);
                final String[] strArr2 = (String[]) columnNames.clone();
                final boolean z2 = z;
                final int i3 = i;
                button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda1
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        DatabaseViewerActivity.this.lambda$loadRowButtons$13(str, strArr2, strArr, zArr, z2, j, i3, view);
                    }
                });
                this.rowBox.addView(button2, Ui.wrap(0, 0, 0, 4, this));
                r14 = 0;
                i = i3;
                columnNames = columnNames;
                str2 = null;
            }
            if (this.rowBox.getChildCount() == 0) {
                this.rowBox.addView(Ui.body(this, "(no rows on this page)"));
            }
            if (cursorRawQuery != null) {
                cursorRawQuery.close();
            }
        } catch (Throwable th) {
            if (cursorRawQuery == null) {
                throw th;
            }
            try {
                cursorRawQuery.close();
                throw th;
            } catch (Throwable th2) {
                th.addSuppressed(th2);
                throw th;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRowButtons$12(String str, String str2, View view) {
        try {
            new ContentValues();
            this.db.execSQL("INSERT INTO " + str + " DEFAULT VALUES");
            this.status.setText("Row added to " + str2 + " — tap it to edit, Write back to save.");
            showTable(str2);
        } catch (Exception e) {
            this.status.setText("Add row failed (table may have NOT NULL columns without defaults — use SQL INSERT): " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRowButtons$13(String str, String[] strArr, String[] strArr2, boolean[] zArr, boolean z, long j, int i, View view) {
        if (this.editable) {
            editRow(str, strArr, strArr2, zArr, z, j, i);
        } else {
            viewRow(str, strArr, strArr2, zArr, i);
        }
    }

    private void viewRow(String str, String[] strArr, String[] strArr2, boolean[] zArr, int i) {
        StringBuilder sb = new StringBuilder();
        while (i < strArr.length) {
            sb.append(strArr[i]).append(" = ").append(zArr[i] ? "NULL" : strArr2[i]).append('\n');
            i++;
        }
        TextView textViewText = Ui.text(this, sb.toString(), 13.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        int iDp = Ui.dp(this, 16.0f);
        textViewText.setPadding(iDp, iDp, iDp, iDp);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textViewText);
        Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void editRow(final String str, final String[] strArr, final String[] strArr2, final boolean[] zArr, final boolean z, final long j, int i) {
        String str2;
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setPadding(Ui.dp(this, 16.0f), Ui.dp(this, 8.0f), Ui.dp(this, 16.0f), Ui.dp(this, 8.0f));
        final ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        int i2 = i;
        while (true) {
            str2 = "";
            if (i2 >= strArr.length) {
                break;
            }
            linearLayoutColumn.addView(Ui.text(this, strArr[i2] + (zArr[i2] ? "  (NULL)" : ""), 12.0f, Ui.DIM));
            EditText editTextInput = Ui.input(this, strArr[i2]);
            editTextInput.setText(zArr[i2] ? "\\N" : strArr2[i2]);
            editTextInput.setTypeface(Typeface.MONOSPACE);
            linearLayoutColumn.addView(editTextInput, Ui.wrap(0, 2, 0, 8, this));
            arrayList.add(editTextInput);
            arrayList2.add(Integer.valueOf(i2));
            i2++;
        }
        linearLayoutColumn.addView(Ui.body(this, "\\N = NULL. Applies to the editable copy; Write back as app to save into " + this.pkg + "."));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        AlertDialog.Builder builderDialogBuilder = Ui.dialogBuilder(this);
        if (z) {
            str2 = " · rowid " + j;
        }
        builderDialogBuilder.setTitle("Edit row · " + str + str2).setView(scrollView).setPositiveButton("Save row", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda18
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                DatabaseViewerActivity.this.lambda$editRow$14(arrayList, strArr, arrayList2, str, strArr2, zArr, z, j, dialogInterface, i3);
            }
        }).setNeutralButton("Delete row", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda19
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                DatabaseViewerActivity.this.lambda$editRow$15(str, strArr, strArr2, zArr, z, j, dialogInterface, i3);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editRow$14(List list, String[] strArr, List list2, String str, String[] strArr2, boolean[] zArr, boolean z, long j, DialogInterface dialogInterface, int i) {
        ContentValues contentValues = new ContentValues();
        for (int i2 = 0; i2 < list.size(); i2++) {
            String string = ((EditText) list.get(i2)).getText().toString();
            if ("\\N".equals(string)) {
                contentValues.putNull(strArr[((Integer) list2.get(i2)).intValue()]);
            } else {
                contentValues.put(strArr[((Integer) list2.get(i2)).intValue()], string);
            }
        }
        applyRowChange(str, strArr, strArr2, zArr, z, j, contentValues, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editRow$15(String str, String[] strArr, String[] strArr2, boolean[] zArr, boolean z, long j, DialogInterface dialogInterface, int i) {
        applyRowChange(str, strArr, strArr2, zArr, z, j, null, true);
    }

    private void applyRowChange(String str, String[] strArr, String[] strArr2, boolean[] zArr, boolean z, long j, ContentValues contentValues, boolean z2) {
        String string;
        String[] strArr3;
        try {
            if (z) {
                string = "rowid=?";
                strArr3 = new String[]{String.valueOf(j)};
            } else {
                StringBuilder sb = new StringBuilder();
                ArrayList arrayList = new ArrayList();
                for (int i = 0; i < strArr.length; i++) {
                    if (sb.length() > 0) {
                        sb.append(" AND ");
                    }
                    if (zArr[i]) {
                        sb.append(quoteIdent(strArr[i])).append(" IS NULL");
                    } else {
                        sb.append(quoteIdent(strArr[i])).append("=?");
                        arrayList.add(strArr2[i]);
                    }
                }
                string = sb.toString();
                strArr3 = (String[]) arrayList.toArray(new String[0]);
            }
            this.status.setText((z2 ? "Row deleted" : "Row saved") + " on the editable copy (" + (z2 ? this.db.delete(str, string, strArr3) : this.db.update(str, contentValues, string, strArr3)) + " row matched). Write back as app to apply.");
            showTable(str);
        } catch (Exception e) {
            this.status.setText((z2 ? "Delete" : "Update") + " error: " + e.getMessage());
        }
    }

    private void confirmWriteBack() {
        Ui.dialogBuilder(this).setTitle("Write back as app?").setMessage("Backs up the current " + this.rel + " to Download/Control Repack, checkpoints the edited copy, writes it into " + this.pkg + "'s private data as the app itself (run-as), and removes stale -wal/-shm so old journal pages cannot replay over your edit.\n\nForce-stop the app first if it is running.").setPositiveButton("Backup + write back", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda21
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DatabaseViewerActivity.this.lambda$confirmWriteBack$16(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmWriteBack$16(DialogInterface dialogInterface, int i) {
        writeBack();
    }

    private void writeBack() {
        this.status.setText("Backing up and writing back as app…");
        new Thread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.lambda$writeBack$19();
            }
        }, "control-dbedit-writeback").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$writeBack$19() {
        String str; // M2: non-final; copyFile after assignment can throw into the catch, which reassigns
        File externalFilesDir;
        try {
            File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Control Repack");
            file.mkdirs();
            if (!file.canWrite() && (externalFilesDir = getExternalFilesDir(null)) != null) {
                externalFilesDir.mkdirs();
                if (externalFilesDir.canWrite()) {
                    file = externalFilesDir;
                }
            }
            String strReplaceAll = (this.pkg + "-" + this.rel).replaceAll("[^A-Za-z0-9._-]", "_");
            File file2 = new File(file, strReplaceAll + ".db-backup-" + System.currentTimeMillis());
            copyFile(this.file, file2);
            try {
                Cursor cursorRawQuery = this.db.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null);
                try {
                    cursorRawQuery.moveToFirst();
                    if (cursorRawQuery != null) {
                        cursorRawQuery.close();
                    }
                } catch (Throwable th) {
                    if (cursorRawQuery != null) {
                        try {
                            cursorRawQuery.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                    }
                    throw th;
                }
            } catch (Exception e) {
            }
            this.db.close();
            this.db = null;
            File file3 = new File(file, strReplaceAll + ".db-upload");
            copyFile(this.copy, file3);
            if (!PrivilegedHelperClient.isRunning()) {
                PrivilegedHelperClient.start(this);
            }
            PrivilegedHelperClient.Result resultRunAsWrite = PrivilegedHelperClient.runAsWrite(this.pkg, this.rel, file3.getAbsolutePath());
            if (!resultRunAsWrite.ok) {
                str = "Write back refused/failed: " + resultRunAsWrite.message + "\nBackup kept at " + file2.getAbsolutePath();
            } else {
                PrivilegedHelperClient.Result resultRunAsExec = PrivilegedHelperClient.runAsExec(this.pkg, "rm -f '" + this.rel + "-wal' '" + this.rel + "-shm'; ls -l '" + this.rel + "'");
                str = "Written back as app ✓\n" + resultRunAsWrite.message + "\nBackup: " + file2.getAbsolutePath() + "\nStale WAL/SHM cleared: " + resultRunAsExec.message;
                copyFile(file3, this.file);
            }
        } catch (Exception e2) {
            str = "Write back failed: " + e2.getMessage();
        }
        final String strResult = str; // M2: capture copy
        runOnUiThread(new Runnable() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                DatabaseViewerActivity.this.lambda$writeBack$18(strResult);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$writeBack$18(String str) {
        if (destroyedFinishing()) {
            return;
        }
        Ui.dialogBuilder(this).setTitle("Database write-back").setMessage(str).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DatabaseViewerActivity$$ExternalSyntheticLambda3
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DatabaseViewerActivity.this.lambda$writeBack$17(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$writeBack$17(DialogInterface dialogInterface, int i) {
        open();
    }

    private boolean destroyedFinishing() {
        return isFinishing() || isDestroyed();
    }

    private String quoteIdent(String str) {
        return "\"" + str.replace("\"", "\"\"") + "\"";
    }
}
