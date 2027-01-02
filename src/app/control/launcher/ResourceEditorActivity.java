/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.app.usage.NetworkStats;
import android.app.usage.NetworkStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.content.pm.ProviderInfo;
import android.graphics.Typeface;
import android.net.TrafficStats;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class ResourceEditorActivity extends ThemedActivity {
    public static final String EXTRA_AUTO_CONVERT = "control.resedit_auto_convert";
    public static final String EXTRA_INSTALL_KIND = "control.resedit_install_kind";
    public static final String EXTRA_INSTALL_TARGET = "control.resedit_install_target";
    public static final String EXTRA_LABEL = "control.resedit_label";
    public static final String EXTRA_MAKE_DEBUGGABLE = "control.resedit_debuggable";
    public static final String EXTRA_MODE = "control.resedit_mode";
    public static final String EXTRA_PKG = "control.resedit_pkg";
    public static final String EXTRA_SEARCH = "control.resedit_search";
    private static final int REQ_PICK_FILE = 9101;
    private static final int REQ_RESTORE_INSTALL = 9104;
    private static final int REQ_SWAP_INSTALL = 9103;
    private static final int REQ_SWAP_UNINSTALL = 9102;
    private String apkPath;
    private Arsc arsc;
    private byte[] arscBytes;
    private File backupOut;
    private String clonePkg;
    private Button convertBtn;
    private long debugNetLastAt;
    private boolean debugNetLoading;
    private String debugNetText;
    private boolean debugNetWatching;
    private boolean debugProcLoading;
    private String debugProcText;
    private boolean destroyed;
    private String label;
    private LinearLayout listBox;
    private boolean liveEditBrowser;
    private String loadError;
    private BinXml manifest;
    private byte[] manifestBytes;
    private TextView pathLabel;
    private String pendingConvert;
    private String pendingReplaceEntry;
    private String pkg;
    private File repackedOut;
    private boolean restoreAwaitingInstall;
    private String runAsError;
    private String runAsListing;
    private boolean runAsLoading;
    private EditText search;
    private Button searchGo;
    private LinearLayout sidebarBox;
    private ElfSo soElf;
    private String soEntry;
    private String soError;
    private boolean splitApk;
    private TextView status;
    private TextView injectStatus352;
    private boolean swapAwaitingInstall;
    private boolean swapAwaitingUninstall;
    private boolean swapIsRestore;
    private String mode = "values";
    private final List<String> fileEntries = new ArrayList();
    private final Map<String, Long> fileSizes = new LinkedHashMap();
    private final List<Change> changes = new ArrayList();
    private final Map<Integer, Arsc.Value> arscEdits = new LinkedHashMap();
    private final Map<String, byte[]> fileReplacements = new LinkedHashMap();
    private final List<String> splitPaths = new ArrayList();
    private String debugSection = "all";
    private String runAsDir = ".";
    private long debugNetLastRx = -1;
    private long debugNetLastTx = -1;
    private final Handler debugNetHandler = new Handler(Looper.getMainLooper());
    private final Runnable netWatchTick = new Runnable() { // from class: app.control.launcher.ResourceEditorActivity.2
        @Override // java.lang.Runnable
        public void run() {
            String str;
            if (!ResourceEditorActivity.this.debugNetWatching || ResourceEditorActivity.this.destroyed) {
                return;
            }
            InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(ResourceEditorActivity.this, ResourceEditorActivity.this.pkg);
            long uidRxBytes = TrafficStats.getUidRxBytes(installedAppTruthOf.uid);
            long uidTxBytes = TrafficStats.getUidTxBytes(installedAppTruthOf.uid);
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (ResourceEditorActivity.this.debugNetLastRx >= 0 && uidRxBytes >= 0 && uidTxBytes >= 0 && jCurrentTimeMillis > ResourceEditorActivity.this.debugNetLastAt) {
                double d = (jCurrentTimeMillis - ResourceEditorActivity.this.debugNetLastAt) / 1000.0d;
                str = String.format(Locale.US, " · ↓ %.1f KB/s ↑ %.1f KB/s", Double.valueOf(((uidRxBytes - ResourceEditorActivity.this.debugNetLastRx) / d) / 1024.0d), Double.valueOf(((uidTxBytes - ResourceEditorActivity.this.debugNetLastTx) / d) / 1024.0d));
            } else {
                str = "";
            }
            ResourceEditorActivity.this.debugNetLastRx = uidRxBytes;
            ResourceEditorActivity.this.debugNetLastTx = uidTxBytes;
            ResourceEditorActivity.this.debugNetLastAt = jCurrentTimeMillis;
            ResourceEditorActivity.this.debugNetText = "Watching uid " + installedAppTruthOf.uid + " · rx " + ResourceEditorActivity.this.size(Math.max(0L, uidRxBytes)) + " · tx " + ResourceEditorActivity.this.size(Math.max(0L, uidTxBytes)) + str + (uidRxBytes < 0 ? "\nTrafficStats returned UNSUPPORTED for this uid on this build; use Network snapshot (NetworkStats needs usage access)." : "");
            if ("debug".equals(ResourceEditorActivity.this.mode)) {
                ResourceEditorActivity.this.render();
            }
            ResourceEditorActivity.this.debugNetHandler.postDelayed(this, CamProxy.ANNOUNCE_INTERVAL_MS);
        }
    };

    private void loadApk() {
        ResEditLoad.load(this);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Change {
        String after;
        Arsc.Value arscValue;
        int arscValueOffset;
        String before;
        String desc;
        String entry;
        int kind;
        byte[] prevBytes;

        private Change() {
        }
    }

    public static Intent intent(Context context, String str, String str2) {
        // 3.341: Beta decompiler default ON — every decompile
        // road (swipe-down app menu, badge, inspector) opens
        // the new debugger; Developer switch OFF = old exactly.
        if (Debugger341.betaOn(context) && str != null
                && !str.equals(context.getPackageName())) {
            return Debugger341.intent(context, str, str2);
        }
        Intent intent = new Intent(context, (Class<?>) ResourceEditorActivity.class);
        intent.putExtra(EXTRA_PKG, str);
        intent.putExtra(EXTRA_LABEL, str2);
        return intent;
    }

    public static Intent debugIntent(Context context, String str, String str2) {
        Intent intent = new Intent(context, (Class<?>) ResourceEditorActivity.class);
        intent.putExtra(EXTRA_PKG, str);
        intent.putExtra(EXTRA_LABEL, str2);
        intent.putExtra(EXTRA_MODE, "debug");
        return intent;
    }

    public static Intent autoConvertIntent(Context context, String str, String str2) {
        Intent intent = intent(context, str, str2);
        intent.putExtra(EXTRA_AUTO_CONVERT, true);
        return intent;
    }

    public static Intent debuggableIntent(Context context, String str, String str2) {
        Intent intent = intent(context, str, str2);
        intent.putExtra(EXTRA_MAKE_DEBUGGABLE, true);
        return intent;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.pkg = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PKG);
        this.label = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_LABEL);
        if (this.label == null || this.label.isEmpty()) {
            this.label = this.pkg;
        }
        String stringExtra = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_MODE);
        if (stringExtra != null && !stringExtra.isEmpty()) {
            this.mode = stringExtra;
        }
        // 3.353 Finder decompiler workspace opens a
        // named Debug section directly.
        String debugSection353 = getIntent() == null
                ? null : getIntent().getStringExtra(
                        "control.resedit_debug_section");
        if (debugSection353 != null
                && !debugSection353.isEmpty()) {
            this.debugSection = debugSection353;
            this.mode = "debug";
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.BG);
        linearLayoutColumn.addView(FinderChrome.titleBar(this, "Decompiler · " + this.label, new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda192
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.finish();
            }
        }, new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda193
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$onCreate$0();
            }
        }, null));
        // 3.352 (Tim repeated): Inject helper sticky
        // row directly under the title bar, first
        // visible, no toolbar scroll needed. The
        // toolbar chip + sidebar entry remain.
        StartupGuard.breadcrumb(this,
                "inject-helper-top-3.352 prior " + this.pkg);
        LinearLayout injectRow352 = Ui.row(this);
        injectRow352.setBackgroundColor(
                FinderChrome.withAlpha(Ui.PANEL, 242));
        injectRow352.setPadding(Ui.dp(this, 12.0f),
                Ui.dp(this, 6.0f), Ui.dp(this, 12.0f),
                Ui.dp(this, 6.0f));
        // 3.353: ONE primary button; tap actually
        // injects (conversion) or arms+launches+pings.
        Button injectBtn352 = Ui.smallButton(this,
                InjectedBridge.primaryLabel353(
                        this, this.pkg));
        injectBtn352.setOnClickListener(
                new View.OnClickListener() {
                    @Override public void onClick(
                            View v) {
                        InjectedBridge.activate353(
                            ResourceEditorActivity.this,
                            ResourceEditorActivity.this.pkg,
                            ResourceEditorActivity.this
                                .injectStatus352,
                            new Runnable() {
                                @Override public void run() {
                                    convertToDebuggable();
                                }
                            });
                    }
                });
        injectRow352.addView(injectBtn352);
        this.injectStatus352 = Ui.text(this,
                InjectedBridge.statusLine(this, this.pkg),
                12.0f, Ui.DIM);
        this.injectStatus352.setPadding(
                Ui.dp(this, 10.0f), 0, 0, 0);
        injectRow352.addView(this.injectStatus352,
                new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutColumn.addView(injectRow352);
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayoutRow.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f), Ui.dp(this, 6.0f));
        this.convertBtn = Ui.smallButton(this, "Make debuggable + receiver");
        this.convertBtn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda194
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow.addView(this.convertBtn);
        Button buttonSmallButton = Ui.smallButton(this, "Track");
        buttonSmallButton.setOnClickListener(new DecompilerExtras(this, 1));
        linearLayoutRow.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Network");
        buttonSmallButton2.setOnClickListener(new DecompilerExtras(this, 2));
        linearLayoutRow.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this, "Receivers");
        buttonSmallButton3.setOnClickListener(new DecompilerExtras(this, 3));
        linearLayoutRow.addView(buttonSmallButton3);
        Button buttonSmallButton4 = Ui.smallButton(this, "Make exported");
        buttonSmallButton4.setOnClickListener(new BulkExporter(this));
        linearLayoutRow.addView(buttonSmallButton4);
        Button buttonSmallButton5 = Ui.smallButton(this, "Permissions");
        buttonSmallButton5.setOnClickListener(new PermissionEditor(this));
        linearLayoutRow.addView(buttonSmallButton5);
        Button buttonSmallButton6 = Ui.smallButton(this, "Classes");
        buttonSmallButton6.setOnClickListener(new ClassEditorStaging(this));
        linearLayoutRow.addView(buttonSmallButton6);
        Button buttonSmallButton7 = Ui.smallButton(this, "Trace");
        buttonSmallButton7.setOnClickListener(new DecompilerExtras(this, 4));
        linearLayoutRow.addView(buttonSmallButton7);
        Button buttonSmallButton8 = Ui.smallButton(this, "Commands");
        buttonSmallButton8.setOnClickListener(new DecompilerExtras(this, 5));
        linearLayoutRow.addView(buttonSmallButton8);
        // 3.353: duplicate toolbar Inject chip removed;
        // the sticky primary above is the one button.
        Button buttonSmallButton10 = Ui.smallButton(this, "Functions");
        buttonSmallButton10.setOnClickListener(new DecompilerExtras(this, 7));
        linearLayoutRow.addView(buttonSmallButton10);
        Button buttonSearchAll344 = Ui.smallButton(this, "Search all");
        buttonSearchAll344.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                // 3.344 unified search: classes/methods/fields/
                // resources/strings/manifest/database.
                startActivity(DecompilerSearch344.intent(
                        ResourceEditorActivity.this,
                        ResourceEditorActivity.this.pkg,
                        ResourceEditorActivity.this.label,
                        ResourceEditorActivity.this.search == null
                                ? null
                                : ResourceEditorActivity.this.search
                                        .getText().toString()));
            }
        });
        linearLayoutRow.addView(buttonSearchAll344);
        this.search = Ui.input(this, "Search");
        String initialSearch344 = getIntent() == null ? null
                : getIntent().getStringExtra(EXTRA_SEARCH);
        if (initialSearch344 != null) {
            this.search.setText(initialSearch344);
        }
        linearLayoutRow.addView(this.search, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.searchGo = Ui.smallButton(this, "Search");
        this.searchGo.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda195
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(this.searchGo);
        linearLayoutColumn.addView(linearLayoutRow);
        linearLayoutColumn.addView(Ui.divider(this));
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(FinderChrome.sidebarColor());
        this.sidebarBox = Ui.column(this);
        this.sidebarBox.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 4.0f), Ui.dp(this, 8.0f), Ui.dp(this, 12.0f));
        scrollView.addView(this.sidebarBox);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(Ui.dp(this, 148.0f), -1));
        View view = new View(this);
        view.setBackgroundColor(Ui.LINE);
        linearLayout.addView(view, new LinearLayout.LayoutParams(Math.max(1, Ui.dp(this, 1.0f)), -1));
        ScrollView scrollView2 = new ScrollView(this);
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        int iDp = Ui.dp(this, 16.0f);
        linearLayoutColumn2.setPadding(iDp, Ui.dp(this, 12.0f), iDp, Ui.dp(this, 24.0f));
        scrollView2.addView(linearLayoutColumn2);
        linearLayout.addView(scrollView2, new LinearLayout.LayoutParams(0, -1, 1.0f));
        linearLayoutColumn.addView(linearLayout, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.pathLabel = Ui.text(this, this.pkg, 12.0f, Ui.DIM);
        this.pathLabel.setPadding(Ui.dp(this, 12.0f), Ui.dp(this, 6.0f), Ui.dp(this, 12.0f), Ui.dp(this, 6.0f));
        this.pathLabel.setBackgroundColor(FinderChrome.withAlpha(Ui.PANEL, 242));
        linearLayoutColumn.addView(this.pathLabel);
        setContentView(linearLayoutColumn);
        this.status = Ui.text(this, "Reading APK…", 13.0f, Ui.ACCENT);
        this.status.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn2.addView(this.status, Ui.wrap(0, 0, 0, 0, this));
        this.listBox = Ui.column(this);
        linearLayoutColumn2.addView(this.listBox, Ui.wrap(0, 6, 0, 0, this));
        // 3.332: decompiler must work again --
        // every onCreate stage guarded, a
        // failure renders in-window with the
        // stage named, never crash-closes.
        try {
            buildSidebar();
        } catch (Throwable t332) {
            this.status.setText("Decompiler sidebar failed: " + t332);
        }
        try {
            render();
        } catch (Throwable t332) {
            this.status.setText("Decompiler render failed: " + t332);
        }
        try {
            loadApk();
        } catch (Throwable t332) {
            this.status.setText("Decompiler load failed: " + t332);
        }
        try {
            handleInstallResultIntent(getIntent());
        } catch (Throwable ignored332) {
        }
        try {
            DecompilerExtras.makeTopRowScrollable(this);
        } catch (Throwable ignored332) {
        }
        try {
            DebugBadgeFix.maybeSwitch(this);
        } catch (Throwable ignored332) {
        }
        StartupGuard.breadcrumb(this,
                "inject-helper-top-3.352 decompiler-open " + this.pkg);
        // 3.353 repack wizard clone road: editable
        // clone package/name + exported-everything
        // chosen in the Beta wizard arrive here;
        // backup happens inside buildClone.
        try {
            String wizardClone = getIntent() == null
                    ? null : getIntent().getStringExtra(
                            "control.wizard_clone_pkg");
            if (wizardClone != null
                    && !wizardClone.isEmpty()
                    && this.manifest != null) {
                if (getIntent().getBooleanExtra(
                        "control.wizard_exported",
                        false)) {
                    java.util.List<BinXml.Element> apps =
                            this.manifest.root()
                            .childElements("application");
                    if (!apps.isEmpty()) {
                        String[] kinds = {"activity",
                                "activity-alias",
                                "service", "receiver",
                                "provider"};
                        int expSet = 0, expAlready = 0,
                                expFailed = 0;
                        for (String kind : kinds) {
                            for (BinXml.Element e : apps
                                    .get(0)
                                    .childElements(kind)) {
                                try {
                                    if ("true".equals(e
                                            .androidAttrString(
                                                    "exported"))) {
                                        expAlready++;
                                    } else {
                                        e.setAndroidAttr(
                                            "exported",
                                            Arsc.Value
                                                    .bool(true));
                                        expSet++;
                                    }
                                } catch (Throwable t) {
                                    expFailed++;
                                }
                            }
                        }
                        StartupGuard.breadcrumb(this,
                                "exported-all-3.353 set="
                                + expSet + " already="
                                + expAlready + " failed="
                                + expFailed);
                        String wizardName =
                                getIntent()
                                .getStringExtra(
                                    "control.wizard_"
                                    + "clone_name");
                        if (wizardName != null
                                && !wizardName.isEmpty()) {
                            apps.get(0)
                                .setAndroidAttrString(
                                    "label", wizardName);
                        }
                    }
                }
                makeDebuggable();
                this.status.setText(
                        "Repack wizard: building clone "
                        + wizardClone
                        + " (original kept installed, "
                        + "backup first)…");
                buildClone(wizardClone);
            }
        } catch (Throwable t353) {
            this.status.setText(
                    "Repack wizard clone failed: "
                    + t353);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        moveTaskToBack(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        convertToDebuggable();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        render();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleInstallResultIntent(intent);
        DebugBadgeFix.maybeSwitch(this);
    }

    private void handleInstallResultIntent(Intent intent) {
        if (intent == null || !intent.hasExtra("android.content.pm.extra.STATUS")) {
            return;
        }
        final int intExtra = intent.getIntExtra("android.content.pm.extra.STATUS", 1);
        String stringExtra = intent.getStringExtra("android.content.pm.extra.STATUS_MESSAGE");
        String stringExtra2 = intent.getStringExtra(EXTRA_INSTALL_KIND);
        String stringExtra3 = intent.getStringExtra(EXTRA_INSTALL_TARGET);
        if (stringExtra2 == null) {
            stringExtra2 = "install";
        }
        final String str = stringExtra2;
        final String str2 = stringExtra3 == null ? this.pkg : stringExtra3;
        if (intExtra == -1) {
            try {
                Intent intent2 = (Intent) intent.getParcelableExtra("android.intent.extra.INTENT");
                if (intent2 != null) {
                    startActivity(intent2);
                    return;
                }
            } catch (Exception e) {
                stringExtra = "confirm dialog failed: " + e.getMessage();
            }
        }
        final String str3 = installStatusName(intExtra) + ((stringExtra == null || stringExtra.isEmpty()) ? "" : " — " + stringExtra);
        getSharedPreferences("resedit_install", 0).edit().putString("last", str + StringUtils.SPACE + str2 + ": " + str3 + " at " + String.valueOf(new Date())).apply();
        this.status.postDelayed(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda69
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$handleInstallResultIntent$7(intExtra, str, str2, str3);
            }
        }, 600L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleInstallResultIntent$7(int i, String str, final String str2, String str3) {
        String str4;
        String str5;
        String str6;
        if (this.destroyed) {
            return;
        }
        final boolean z = i == 0 && ("modified".equals(str) || "clone".equals(str)) && InstalledAppTruth.of(this, str2).debuggable;
        this.mode = (z && str2.equals(this.pkg)) ? "debug" : "repackage";
        boolean z2 = i == 0;
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, str2);
        String string = getSharedPreferences("resedit_chain", 0).getString("expected_signer", "");
        boolean z3 = (installedAppTruthOf.signerShort == null || string == null || !string.startsWith(installedAppTruthOf.signerShort.replace("…", ""))) ? false : true;
        if (!z2) {
            str4 = "";
        } else if (!installedAppTruthOf.installed) {
            str4 = "\nStage verdict: session said success but package not installed — install stage broke.";
        } else if (!z3) {
            str4 = "\nStage verdict: installed signer " + installedAppTruthOf.signerShort + " != install-set signer " + shortFp(string) + " — a DIFFERENT set than the one recorded is installed (wrong set / restore road).";
        } else if (installedAppTruthOf.debuggable) {
            str4 = "\nStage verdict: chain verified end to end — set signer matches installed, FLAG_DEBUGGABLE=true.";
        } else {
            str4 = "\nStage verdict: set signer matches installed, but FLAG_DEBUGGABLE=false — the set that installed was not debuggable in its merged manifest (see install-set chain line).";
        }
        recordChain("post-install", str + " → " + str2 + StringUtils.SPACE + str3 + StringUtils.SPACE + installedAppTruthOf.line(str2) + str4.replace(StringUtils.LF, StringUtils.SPACE));
        if (z2) {
            String strLine = installedAppTruthOf.line(str2);
            if (installedAppTruthOf.installed && !installedAppTruthOf.debuggable && ("modified".equals(str) || "clone".equals(str))) {
                str6 = "\n⚠ Installed, but NOT debuggable — run-as will refuse. Use Make debuggable + repackage + swap; the output manifest is now verified before install.";
            } else {
                str6 = "";
            }
            str5 = "\n\nPost-install verification: " + strLine + str6;
        } else {
            str5 = "";
        }
        this.status.setText((z2 ? "Installed ✓ " : "Install FAILED: ") + str + StringUtils.SPACE + str2 + StringUtils.LF + str3 + str5);
        if (!z2) {
            this.status.setTextColor(Ui.SIGNAL);
        }
        AlertDialog.Builder negativeButton = Ui.dialogBuilder(this).setTitle(z2 ? "Installed — FLAG_DEBUGGABLE=" + installedAppTruthOf.debuggable : "Install failed — exact error").setMessage(str + " → " + str2 + "\n\n" + str3 + str5 + str4 + "\n\nManual files are in\n" + repackDir().getAbsolutePath() + "\n(base + every split must install together in one session; a lone base APK of a split app is refused by Android.)").setPositiveButton(z ? "Open Debug menu" : "Diagnostics", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda122
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ResourceEditorActivity.this.lambda$handleInstallResultIntent$3(z, str2, dialogInterface, i2);
            }
        }).setNegativeButton("Close", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda123
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ResourceEditorActivity.this.lambda$handleInstallResultIntent$4(z, str2, dialogInterface, i2);
            }
        });
        if (!z2 && !"restore".equals(str) && backupFile().isFile()) {
            negativeButton.setNeutralButton("Reinstall backup (base+splits)", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda124
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    ResourceEditorActivity.this.lambda$handleInstallResultIntent$5(dialogInterface, i2);
                }
            });
        }
        if (!z2 && "clone".equals(str)) {
            negativeButton.setNeutralButton("Re-enable original", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda125
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i2) {
                    ResourceEditorActivity.this.lambda$handleInstallResultIntent$6(dialogInterface, i2);
                }
            });
        }
        negativeButton.show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleInstallResultIntent$3(boolean z, String str, DialogInterface dialogInterface, int i) {
        if (!z) {
            showDiagnostics();
        } else {
            openDebugFor(str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleInstallResultIntent$4(boolean z, String str, DialogInterface dialogInterface, int i) {
        if (!z) {
            render();
        } else {
            openDebugFor(str);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleInstallResultIntent$5(DialogInterface dialogInterface, int i) {
        launchInstallSet(backupSet(), "restore", this.pkg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleInstallResultIntent$6(DialogInterface dialogInterface, int i) {
        setOriginalEnabled(true);
    }

    static String installStatusName(int i) {
        switch (i) {
            case -1:
                return "STATUS_PENDING_USER_ACTION";
            case 0:
                return "STATUS_SUCCESS";
            case 1:
            default:
                return "STATUS_FAILURE (" + i + ")";
            case 2:
                return "STATUS_FAILURE_BLOCKED";
            case 3:
                return "STATUS_FAILURE_ABORTED";
            case 4:
                return "STATUS_FAILURE_INVALID";
            case 5:
                return "STATUS_FAILURE_CONFLICT";
            case 6:
                return "STATUS_FAILURE_STORAGE";
            case 7:
                return "STATUS_FAILURE_INCOMPATIBLE";
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        this.debugNetWatching = false;
        this.debugNetHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void addMode(LinearLayout linearLayout, String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda191
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$addMode$8(str2, view);
            }
        });
        linearLayout.addView(buttonSmallButton);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addMode$8(String str, View view) {
        this.mode = str;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadApk$13() {
        String str = null; // M2: was blank final assigned in try+catch; capture copy below
        try {
            try {
                ApplicationInfo applicationInfo = getPackageManager().getApplicationInfo(this.pkg, 0);
                this.apkPath = applicationInfo.sourceDir;
                if (applicationInfo.splitSourceDirs != null) {
                    for (String str2 : applicationInfo.splitSourceDirs) {
                        this.splitPaths.add(str2);
                    }
                }
            } catch (Exception e) {
                File fileBackupFile = backupFile();
                if (!fileBackupFile.isFile()) {
                    throw e;
                }
                this.apkPath = fileBackupFile.getAbsolutePath();
                File[] fileArrListFiles = new File(repackDir(), this.pkg + "-original-splits").listFiles(new FilenameFilter() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda3
                    @Override // java.io.FilenameFilter
                    public final boolean accept(File file, String str3) {
                        return str3.endsWith(".apk");
                    }
                });
                if (fileArrListFiles != null) {
                    Arrays.sort(fileArrListFiles);
                    for (File file : fileArrListFiles) {
                        this.splitPaths.add(file.getAbsolutePath());
                    }
                }
            }
            this.splitApk = this.splitPaths.isEmpty() ? false : true;
            ZipFile zipFile = new ZipFile(this.apkPath);
            try {
                Enumeration<? extends ZipEntry> enumerationEntries = zipFile.entries();
                while (enumerationEntries.hasMoreElements()) {
                    ZipEntry zipEntryNextElement = enumerationEntries.nextElement();
                    if (!zipEntryNextElement.isDirectory()) {
                        this.fileEntries.add(zipEntryNextElement.getName());
                        this.fileSizes.put(zipEntryNextElement.getName(), Long.valueOf(zipEntryNextElement.getSize()));
                    }
                }
                this.arscBytes = readEntry(zipFile, "resources.arsc");
                this.manifestBytes = readEntry(zipFile, "AndroidManifest.xml");
                zipFile.close();
                if (this.arscBytes != null) {
                    this.arsc = Arsc.parse(this.arscBytes);
                }
                if (this.manifestBytes != null) {
                    this.manifest = BinXml.parse(this.manifestBytes);
                }
                str = null;
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable e2) {
            str = "Could not read this app: " + e2;
        }
        final String strCapture = str;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$loadApk$12(strCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadApk$12(String str) {
        try {
            loadComplete333(str);
        } catch (Throwable t333) {
            try {
                if (this.status != null) {
                    this.status.setText("Decompiler stage failed: " + t333 + " — view stays open, Back returns to Finder.");
                }
            } catch (Throwable ignored333) {
            }
        }
    }

    private void loadComplete333(String str) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            this.loadError = str;
            render();
            return;
        }
        SharedPreferences sharedPreferences = getSharedPreferences("resedit_swap", 0);
        String string = sharedPreferences.getString("pkg", "");
        String string2 = sharedPreferences.getString("modified", "");
        if (this.pkg != null && this.pkg.equals(string) && !isInstalled() && string2 != null && new File(string2).isFile()) {
            this.repackedOut = new File(string2);
            this.mode = "repackage";
            render();
            Ui.dialogBuilder(this).setTitle("Finish the swap?").setMessage("The original was uninstalled and the modified copy is not installed yet. Backup is at\n" + backupFile().getAbsolutePath()).setPositiveButton("Install modified", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda127
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$loadApk$10(dialogInterface, i);
                }
            }).setNeutralButton("Reinstall backup", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda128
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$loadApk$11(dialogInterface, i);
                }
            }).setNegativeButton("Later", (DialogInterface.OnClickListener) null).show();
            return;
        }
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_AUTO_CONVERT, false)) {
            try {
                autoConvertOnDecompile();
            } catch (Throwable t330) {
                // 3.330: never close the window
                // on decompile failure.
                render();
                this.status.setText("Decompile failed: " + t330 + " — pick a road below or Back.");
            }
        } else if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_MAKE_DEBUGGABLE, false)) {
            makeDebuggable();
        } else {
            render();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadApk$10(DialogInterface dialogInterface, int i) {
        launchInstall(this.repackedOut, REQ_SWAP_INSTALL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadApk$11(DialogInterface dialogInterface, int i) {
        launchInstall(backupFile(), REQ_RESTORE_INSTALL);
    }

    private byte[] readEntry(ZipFile zipFile, String str) throws Exception {
        ZipEntry entry = zipFile.getEntry(str);
        if (entry == null) {
            return null;
        }
        InputStream inputStream = zipFile.getInputStream(entry);
        try {
            byte[] all = readAll(inputStream, 134217728);
            if (inputStream != null) {
                inputStream.close();
            }
            return all;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private byte[] readEntry(String str) throws Exception {
        ZipFile zipFile = new ZipFile(this.apkPath);
        try {
            byte[] entry = readEntry(zipFile, str);
            zipFile.close();
            return entry;
        } catch (Throwable th) {
            try {
                zipFile.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static byte[] readAll(InputStream inputStream, int i) throws Exception {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[65536];
        while (true) {
            int i2 = inputStream.read(bArr);
            if (i2 > 0) {
                if (byteArrayOutputStream.size() + i2 > i) {
                    throw new IllegalStateException("entry too large");
                }
                byteArrayOutputStream.write(bArr, 0, i2);
            } else {
                return byteArrayOutputStream.toByteArray();
            }
        }
    }

    private String query() {
        return this.search.getText().toString().trim().toLowerCase(Locale.US);
    }

    private boolean debugSectionShow(String str) {
        return "all".equals(this.debugSection) || str.equals(this.debugSection);
    }

    private void buildSidebar() {
        int size;
        if (this.sidebarBox == null) {
            return;
        }
        this.sidebarBox.removeAllViews();
        this.sidebarBox.addView(FinderChrome.sidebarHeader(this, "App"));
        this.sidebarBox.addView(FinderChrome.sidebarRow(this, "◆", this.label, 0, false, new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda66
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$buildSidebar$14();
            }
        }));
        this.sidebarBox.addView(FinderChrome.sidebarHeader(this, "Debug"));
        String str = "Files";
        String[][] strArr = {new String[]{"all", "◉", "Debug menu"}, new String[]{"processes", "⚙", "Processes"}, new String[]{"database", "▦", "Database"}, new String[]{"network", "◎", "Network"}, new String[]{"tracing", "∿", "Tracing"}, new String[]{"components", "⬡", "Components"}, new String[]{AppInspectorActivity.MODE_FILES, "▧", "Files"}};
        int i = 0;
        while (i < 7) {
            String[] strArr2 = strArr[i];
            final String str2 = strArr2[0];
            this.sidebarBox.addView(FinderChrome.sidebarRow(this, strArr2[1], strArr2[2], 0, "debug".equals(this.mode) && str2.equals(this.debugSection), new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda67
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$buildSidebar$15(str2);
                }
            }));
            i++;
            str = str;
        }
        this.sidebarBox.addView(FinderChrome.sidebarHeader(this, "Decompiler"));
        String[][] strArr3 = {new String[]{AppInspectorActivity.MODE_ACTIVITIES, "▤", "Activities"}, new String[]{AppInspectorActivity.MODE_FILES, "▧", str}, new String[]{"runas", "⌘", "Run-as"}, new String[]{"values", "≡", "Values"}, new String[]{"changes", "✎", "Changes"}, new String[]{"repackage", "⬢", "Repackage"}};
        for (int i2 = 0; i2 < 6; i2++) {
            String[] strArr4 = strArr3[i2];
            final String str3 = strArr4[0];
            LinearLayout linearLayout = this.sidebarBox;
            String str4 = strArr4[1];
            String str5 = strArr4[2];
            if ("changes".equals(str3)) {
                size = this.changes.size();
            } else {
                size = 0;
            }
            linearLayout.addView(FinderChrome.sidebarRow(this, str4, str5, size, str3.equals(this.mode), new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda68
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$buildSidebar$16(str3);
                }
            }));
        }
        if (this.pathLabel != null) {
            this.pathLabel.setText(this.pkg + "  ›  " + ("debug".equals(this.mode) ? "Debug › " + this.debugSection : this.mode) + (this.changes.isEmpty() ? "" : "  ·  " + this.changes.size() + " change(s) staged"));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSidebar$14() {
        this.mode = "debug";
        this.debugSection = "all";
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSidebar$15(String str) {
        this.mode = "debug";
        this.debugSection = str;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildSidebar$16(String str) {
        this.mode = str;
        if ("runas".equals(str)) {
            this.liveEditBrowser = false;
            if (this.runAsListing == null && !this.runAsLoading) {
                runAsList(this.runAsDir);
                return;
            }
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:67:0x0175  */
    public void render() {
        String str;
        int i;
        this.listBox.removeAllViews();
        if (this.apkPath == null) {
            buildSidebar();
            if (this.loadError != null) {
                this.status.setText(this.loadError);
                this.status.setTextColor(Ui.SIGNAL);
                cell("Could not read " + this.pkg, this.loadError + "\n\n" + InstalledAppTruth.of(this, this.pkg).line(this.pkg) + "\nTap a sidebar tool to retry the read, or Convert/Repackage from the toolbar once the APK loads.");
                Button buttonSmallButton = Ui.smallButton(this, "Retry reading APK");
                buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda78
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        ResourceEditorActivity.this.lambda$render$17(view);
                    }
                });
                this.listBox.addView(buttonSmallButton, Ui.wrap(0, 6, 0, 0, this));
                return;
            }
            this.status.setText("Reading APK…");
            cell("Loading " + this.label, "Reading " + this.pkg + " — Debug tools (Processes, Database, Network, Tracing, Components, Files) populate as soon as the APK manifest is parsed.");
        }
        boolean z = "values".equals(this.mode) || AppInspectorActivity.MODE_FILES.equals(this.mode) || AppInspectorActivity.MODE_ACTIVITIES.equals(this.mode) || "debug".equals(this.mode);
        if (this.search != null) {
            EditText editText = this.search;
            if (z) {
                i = 0;
            } else {
                i = 8;
            }
            editText.setVisibility(i);
        }
        if (this.searchGo != null) {
            this.searchGo.setVisibility(z ? 0 : 8);
        }
        buildSidebar();
        if (this.convertBtn != null) {
            InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
            Button button = this.convertBtn;
            if (installedAppTruthOf.installed && installedAppTruthOf.debuggable) {
                str = "✓ Debuggable — open Debug menu";
            } else {
                str = "Make debuggable + receiver";
            }
            button.setText(str);
        }
        this.status.setTextColor(Ui.ACCENT);
        switch (this.mode) {
            case "activities":
                renderActivities();
                break;
            case "files":
                renderFiles();
                break;
            case "changes":
                renderChanges();
                break;
            case "repackage":
                renderRepackage();
                break;
            case "runas":
                renderRunAs();
                break;
            case "debug":
                renderDebug();
                break;
            case "so":
                renderSo();
                break;
            default:
                renderValues();
                break;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$render$17(View view) {
        this.loadError = null;
        this.status.setText("Reading APK…");
        loadApk();
    }

    private LinearLayout cell(String str, String str2) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 9.0f);
        linearLayoutColumn.setPadding(0, iDp, 0, iDp);
        TextView textViewText = Ui.text(this, str, 15.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        linearLayoutColumn.addView(textViewText);
        if (str2 != null && !str2.isEmpty()) {
            TextView textViewText2 = Ui.text(this, str2, 12.0f, Ui.DIM);
            textViewText2.setTypeface(Typeface.MONOSPACE);
            linearLayoutColumn.addView(textViewText2, Ui.wrap(0, 3, 0, 0, this));
        }
        this.listBox.addView(linearLayoutColumn);
        this.listBox.addView(Ui.divider(this));
        return linearLayoutColumn;
    }

    private void renderValues() {
        String str;
        if (this.arsc == null) {
            this.status.setText("No resources.arsc in this APK.");
            return;
        }
        String strQuery = query();
        Iterator<Arsc.Entry> it = this.arsc.entries().iterator();
        int i = 0;
        int i2 = 0;
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            final Arsc.Entry next = it.next();
            String lowerCase = (next.typeName + SharePayload.PAGE_PATH + next.key + StringUtils.SPACE + next.displayValue).toLowerCase(Locale.US);
            if (strQuery.isEmpty() || lowerCase.contains(strQuery)) {
                i++;
                if (i2 < 300) {
                    i2++;
                    Arsc.Value value = this.arscEdits.get(Integer.valueOf(next.valueOffset));
                    String strDisplay = value != null ? value.display() : next.displayValue;
                    String str2 = next.configDescription;
                    String strTypeNameOfValue = next.typeNameOfValue();
                    if (next.complex) {
                        str = " · view-only (complex/bag)";
                    } else {
                        str = next.editable ? " · tap to edit" : " · view-only";
                    }
                    cell(next.typeName + SharePayload.PAGE_PATH + next.key, str2 + " · " + strTypeNameOfValue + str + (value != null ? " · EDITED" : "") + "\n= " + strDisplay).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda184
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ResourceEditorActivity.this.lambda$renderValues$18(next, view);
                        }
                    });
                }
            }
        }
        this.status.setText("Values · " + i + " entries" + (i > i2 ? " (showing " + i2 + ", search to narrow)" : "") + " · " + this.changes.size() + " change(s)");
        if (i == 0) {
            cell("Nothing matches", "Try another search.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderValues$18(Arsc.Entry entry, View view) {
        editValue(entry);
    }

    private void editValue(final Arsc.Entry entry) {
        String str;
        if (entry.complex || !entry.editable) {
            StringBuilder sb = new StringBuilder();
            StringBuilder sbAppend = sb.append(entry.typeName).append(IOUtils.DIR_SEPARATOR_UNIX).append(entry.key).append(" (").append(entry.configDescription).append(")\n").append("View-only: ");
            if (entry.complex) {
                str = "complex/bag resource (style, array, plural, attr).";
            } else {
                str = entry.typeNameOfValue() + " values are not edited here.";
            }
            sbAppend.append(str).append("\n\n= ").append(entry.displayValue);
            Iterator<Arsc.BagItem> it = entry.bagItems.iterator();
            while (it.hasNext()) {
                sb.append("\n  ").append(it.next().displayValue);
            }
            showText(entry.typeName + SharePayload.PAGE_PATH + entry.key, sb.toString());
            return;
        }
        Arsc.Value value = this.arscEdits.get(Integer.valueOf(entry.valueOffset));
        final String strDisplay = value != null ? value.display() : entry.displayValue;
        final EditText editText = new EditText(this);
        editText.setText(strDisplay);
        editText.setSelection(editText.getText().length());
        if (entry.dataType != 3) {
            editText.setInputType(1);
        }
        Ui.dialogBuilder(this).setTitle(entry.typeName + SharePayload.PAGE_PATH + entry.key).setMessage(entry.configDescription + " · " + entry.typeNameOfValue() + "\nBefore: " + entry.displayValue).setView(editText).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda38
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editValue$19(editText, entry, strDisplay, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editValue$19(EditText editText, Arsc.Entry entry, String str, DialogInterface dialogInterface, int i) {
        Arsc.ParseResult userValue = Arsc.parseUserValue(entry, editText.getText().toString());
        if (!userValue.ok()) {
            Toast.makeText(this, userValue.error, 1).show();
            return;
        }
        Change change = new Change();
        change.kind = 0;
        change.arscValueOffset = entry.valueOffset;
        change.arscValue = userValue.value;
        change.desc = entry.typeName + SharePayload.PAGE_PATH + entry.key + " (" + entry.configDescription + ")";
        change.before = str;
        change.after = userValue.value.display();
        this.changes.add(change);
        this.arscEdits.put(Integer.valueOf(entry.valueOffset), userValue.value);
        render();
    }

    private boolean isLauncher(BinXml.Element element) {
        Iterator<BinXml.Element> it = element.childElements("intent-filter").iterator();
        while (true) {
            boolean z = false;
            if (!it.hasNext()) {
                return false;
            }
            BinXml.Element next = it.next();
            Iterator<BinXml.Element> it2 = next.childElements("action").iterator();
            boolean z2 = false;
            while (it2.hasNext()) {
                if ("android.intent.action.MAIN".equals(it2.next().androidAttrString(FinderChrome.SORT_NAME))) {
                    z2 = true;
                }
            }
            Iterator<BinXml.Element> it3 = next.childElements("category").iterator();
            while (it3.hasNext()) {
                if ("android.intent.category.LAUNCHER".equals(it3.next().androidAttrString(FinderChrome.SORT_NAME))) {
                    z = true;
                }
            }
            if (z2 && z) {
                return true;
            }
        }
    }

    private String attrSummary(BinXml.Element element) {
        StringBuilder sb = new StringBuilder();
        String[] strArr = {"exported", "enabled", AnnotatedPrivateKey.LABEL, "launchMode", "theme", "targetActivity"};
        for (int i = 0; i < 6; i++) {
            String str = strArr[i];
            BinXml.Attr attrAndroidAttr = element.androidAttr(str);
            if (attrAndroidAttr != null) {
                if (sb.length() > 0) {
                    sb.append(" · ");
                }
                sb.append(str).append('=').append(attrAndroidAttr.displayValue());
            }
        }
        int size = element.childElements("intent-filter").size();
        if (sb.length() > 0) {
            sb.append(" · ");
        }
        sb.append(size).append(" intent-filter(s)");
        return sb.toString();
    }

    private void renderActivities() {
        if (this.manifest == null) {
            this.status.setText("No binary AndroidManifest.xml parsed.");
            return;
        }
        String strQuery = query();
        List<BinXml.Element> listActivities = this.manifest.activities();
        this.status.setText("Activities · " + listActivities.size() + " declared · " + this.changes.size() + " change(s)");
        cell("View / edit manifest XML", "Decoded AndroidManifest.xml as text — attribute values apply back to the binary manifest").setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda30
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderActivities$20(view);
            }
        });
        for (final BinXml.Element element : listActivities) {
            String strAndroidAttrStringRaw = element.androidAttrString(FinderChrome.SORT_NAME);
            final String strAndroidAttrString = strAndroidAttrStringRaw == null ? "(unnamed)" : strAndroidAttrStringRaw; // M2: final for capture
            if (strQuery.isEmpty() || strAndroidAttrString.toLowerCase(Locale.US).contains(strQuery)) {
                cell((isLauncher(element) ? "★ " : "") + strAndroidAttrString, element.name + " · " + attrSummary(element) + "\nTap to edit / bypass").setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda31
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        ResourceEditorActivity.this.lambda$renderActivities$21(element, strAndroidAttrString, view);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderActivities$20(View view) {
        editXmlAsText("AndroidManifest.xml");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderActivities$21(BinXml.Element element, String str, View view) {
        activityMenu(element, str);
    }

    private byte[] manifestSnapshot() {
        return this.manifest.encode();
    }

    private Boolean manifestDebuggable() {
        if (this.manifest == null || this.manifest.root() == null) {
            return null;
        }
        List<BinXml.Element> listChildElements = this.manifest.root().childElements("application");
        if (listChildElements.isEmpty()) {
            return null;
        }
        BinXml.Attr attrAndroidAttr = listChildElements.get(0).androidAttr("debuggable");
        return attrAndroidAttr == null ? Boolean.FALSE : attrBool(attrAndroidAttr, 0);
    }

    private Boolean attrBool(BinXml.Attr attr, int i) {
        String str;
        if (attr == null || i > 4) {
            return null;
        }
        switch (attr.dataType) {
            case 1:
            case 7:
                if (this.arsc == null) {
                    return null;
                }
                for (Arsc.Entry entry : this.arsc.find(attr.data)) {
                    if (!entry.complex) {
                        BinXml.Attr attr2 = new BinXml.Attr();
                        attr2.dataType = entry.dataType;
                        attr2.data = entry.data;
                        if (entry.dataType != 3) {
                            str = null;
                        } else {
                            str = entry.displayValue;
                        }
                        attr2.stringValue = str;
                        Boolean boolAttrBool = attrBool(attr2, i + 1);
                        if (boolAttrBool != null) {
                            return boolAttrBool;
                        }
                    }
                }
                return null;
            case 3:
                String str2 = attr.stringValue != null ? attr.stringValue : attr.rawValue;
                if (str2 == null) {
                    return null;
                }
                if ("true".equalsIgnoreCase(str2.trim())) {
                    return Boolean.TRUE;
                }
                if ("false".equalsIgnoreCase(str2.trim())) {
                    return Boolean.FALSE;
                }
                return null;
            case 16:
            case 17:
            case 18:
                return Boolean.valueOf(attr.data != 0);
            default:
                return null;
        }
    }

    private String manifestDebuggableDesc() {
        if (this.manifest == null || this.manifest.root() == null) {
            return "manifest not loaded";
        }
        List<BinXml.Element> listChildElements = this.manifest.root().childElements("application");
        if (listChildElements.isEmpty()) {
            return "no <application> element";
        }
        BinXml.Attr attrAndroidAttr = listChildElements.get(0).androidAttr("debuggable");
        if (attrAndroidAttr == null) {
            return "android:debuggable absent (= false)";
        }
        Boolean boolManifestDebuggable = manifestDebuggable();
        return "android:debuggable=" + attrAndroidAttr.displayValue() + " (" + Arsc.typeName(attrAndroidAttr.dataType) + ")" + (boolManifestDebuggable == null ? " — unresolved here" : " → " + boolManifestDebuggable);
    }

    private boolean stagedDebuggable() {
        for (Change change : this.changes) {
            if (change.desc != null && change.desc.startsWith("Make debuggable")) {
                return true;
            }
        }
        return false;
    }

    private Object[] apkDebuggable(File file) {
        try {
            byte[] entryFrom = readEntryFrom(file, "AndroidManifest.xml");
            if (entryFrom == null) {
                return new Object[]{null, "no AndroidManifest.xml in " + file.getName()};
            }
            List<BinXml.Element> listChildElements = BinXml.parse(entryFrom).root().childElements("application");
            if (listChildElements.isEmpty()) {
                return new Object[]{null, "no <application> in " + file.getName()};
            }
            BinXml.Attr attrAndroidAttr = listChildElements.get(0).androidAttr("debuggable");
            if (attrAndroidAttr == null) {
                return new Object[]{Boolean.FALSE, "android:debuggable absent (= false) in " + file.getName()};
            }
            boolean zAttrsSortedForApplyStyle = BinXml.attrsSortedForApplyStyle(listChildElements.get(0));
            boolean z = true;
            int iIndexOf = listChildElements.get(0).attrs.indexOf(attrAndroidAttr) + 1;
            if (attrAndroidAttr.dataType != 18 || attrAndroidAttr.data == 0 || attrAndroidAttr.resourceId != 16842767 || !zAttrsSortedForApplyStyle) {
                z = false;
            }
            return new Object[]{Boolean.valueOf(z), "android:debuggable=" + attrAndroidAttr.displayValue() + " (" + Arsc.typeName(attrAndroidAttr.dataType) + ", data=" + attrAndroidAttr.data + ", attrId=0x" + Integer.toHexString(attrAndroidAttr.resourceId) + (attrAndroidAttr.resourceId == 16842767 ? "" : " ⚠ WRONG attr id, PM ignores it") + ", attr " + iIndexOf + SharePayload.PAGE_PATH + listChildElements.get(0).attrs.size() + (zAttrsSortedForApplyStyle ? ", id-sorted ✓" : " ⚠ NOT id-sorted, PM merge skips it") + ") in " + file.getName()};
        } catch (Exception e) {
            return new Object[]{null, "could not parse manifest of " + file.getName() + ": " + e.getMessage()};
        }
    }

    private byte[] debuggableManifestBytes(byte[] bArr) throws Exception {
        if (bArr == null) {
            return null;
        }
        BinXml binXml = BinXml.parse(bArr);
        List<BinXml.Element> listChildElements = binXml.root().childElements("application");
        if (listChildElements.isEmpty()) {
            return null;
        }
        listChildElements.get(0).setAndroidAttr("debuggable", Arsc.Value.bool(true));
        byte[] bArrEncode = binXml.encode();
        BinXml.parse(bArrEncode);
        return bArrEncode;
    }

    private boolean manifestHasApplication(File file) {
        try {
            byte[] entryFrom = readEntryFrom(file, "AndroidManifest.xml");
            if (entryFrom == null) {
                return false;
            }
            return !BinXml.parse(entryFrom).root().childElements("application").isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private void recordChain(String str, String str2) {
        try {
            SharedPreferences sharedPreferences = getSharedPreferences("resedit_chain", 0);
            String string = sharedPreferences.getString("chain", "");
            sharedPreferences.edit().putString("chain", (string.isEmpty() ? "" : string + StringUtils.LF) + (str + ": " + str2 + " @ " + String.valueOf(new Date()))).commit();
        } catch (Exception e) {
        }
    }

    private String chainText() {
        return getSharedPreferences("resedit_chain", 0).getString("chain", "(no chain recorded)");
    }

    private void convertToDebuggable() {
        // 3.341 Beta decompiler switch (Developer options,
        // default ON): clean same-package debugger workflow.
        // OFF: prior decompiler exactly (below, untouched).
        if (Debugger341.betaOn(this)
                && this.pkg != null
                && !this.pkg.equals(getPackageName())) {
            startActivity(Debugger341.intent(
                    this, this.pkg, this.label));
            return;
        }
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        if (installedAppTruthOf.installed && installedAppTruthOf.debuggable) {
            this.mode = "debug";
            render();
        } else {
            if (this.manifest == null) {
                Toast.makeText(this, "APK still loading or no manifest", 1).show();
                return;
            }
            Ui.dialogBuilder(this).setTitle("Convert " + this.label + " to debuggable").setMessage("One flow: back up the original (base + splits, hash-verified), stage android:debuggable=true, repackage + sign with Control's key, verify the output manifest, install, verify FLAG_DEBUGGABLE on the installed copy, then open its Debug menu.\n\nSwap — replace original (backup first, data lost).\nClone — side-by-side " + this.pkg + ".clone (original disabled, data kept). This is the automatic default when you select Decompile.\n\nSignature/Play Integrity checks in the app may still refuse the modified build — exact errors are shown, and the backup restore road stays open.").setPositiveButton("Swap (data lost)", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda171
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$convertToDebuggable$22(dialogInterface, i);
                }
            }).setNeutralButton("Clone (data kept)", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda172
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$convertToDebuggable$23(dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$convertToDebuggable$22(DialogInterface dialogInterface, int i) {
        startConvert("swap");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$convertToDebuggable$23(DialogInterface dialogInterface, int i) {
        startConvert("clone");
    }

    private void startConvert(String str) {
        this.pendingConvert = str;
        makeDebuggable();
        if (!stagedDebuggable()) {
            this.pendingConvert = null;
            return;
        }
        this.status.setText("Converting (" + str + "): debuggable staged, repackaging…");
        if ("clone".equals(this.pendingConvert)) {
            this.pendingConvert = null;
            buildClone(this.pkg + ".clone");
            return;
        }
        repackage();
    }

    private void autoConvertOnDecompile() {
        String str;
        // 3.341: Beta decompiler ON routes Decompile select
        // to the clean same-package debugger; OFF keeps the
        // prior clone auto-convert exactly.
        if (Debugger341.betaOn(this)
                && this.pkg != null
                && !this.pkg.equals(getPackageName())
                && !InstalledAppTruth.of(this, this.pkg)
                        .debuggable) {
            startActivity(Debugger341.intent(
                    this, this.pkg, this.label));
            return;
        }
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        if (installedAppTruthOf.installed && installedAppTruthOf.debuggable) {
            this.mode = "debug";
            render();
            this.status.setText("Already debuggable ✓ — Debug menu for " + this.label + ".");
            return;
        }
        InstalledAppTruth installedAppTruthOf2 = InstalledAppTruth.of(this, this.pkg + ".clone");
        if (installedAppTruthOf2.installed && installedAppTruthOf2.debuggable) {
            this.status.setText("Debuggable clone already installed ✓ — opening its Debug menu…");
            openDebugFor(this.pkg + ".clone");
            return;
        }
        if (this.pkg != null && this.pkg.equals(getPackageName())) {
            render();
            this.status.setText("Control itself is not auto-converted.");
            return;
        }
        if (!installedAppTruthOf.installed || this.manifest == null) {
            render();
            TextView textView = this.status;
            if (!installedAppTruthOf.installed) {
                str = "app not installed (backup road only).";
            } else {
                str = "no manifest to stage debuggable on.";
            }
            textView.setText("Auto-convert skipped: " + str + StringUtils.SPACE + installedAppTruthOf.line(this.pkg));
            return;
        }
        render();
        this.status.setText("Decompile selected — automatically converting " + this.label + " to debuggable. Default: Clone side-by-side (" + this.pkg + ".clone, original disabled, data kept). Backing up, staging, repackaging…");
        Toast.makeText(this, "Auto-converting to debuggable (clone, data kept)…", 1).show();
        startConvert("clone");
    }

    private void openDebugFor(String str) {
        if (str != null && str.equals(this.pkg)) {
            this.mode = "debug";
            render();
            this.status.setText("Debuggable ✓ — Debug menu for " + this.label + ". Run-as roads are open.");
            return;
        }
        startActivity(debugIntent(this, str, this.label + " (clone)"));
        finish();
    }

    private void makeDebuggable() {
        String str;
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        if (installedAppTruthOf.installed && installedAppTruthOf.debuggable) {
            this.mode = "repackage";
            render();
            this.status.setText("Already debuggable — " + installedAppTruthOf.line(this.pkg) + " Run-as works on the installed copy as-is; repackage only to re-sign.");
            return;
        }
        if (this.manifest == null || this.manifest.root() == null) {
            this.status.setText("No manifest to edit in this APK. " + installedAppTruthOf.line(this.pkg));
            this.status.setTextColor(Ui.SIGNAL);
            render();
            return;
        }
        List<BinXml.Element> listChildElements = this.manifest.root().childElements("application");
        if (listChildElements.isEmpty()) {
            this.status.setText("Manifest has no <application> element. " + installedAppTruthOf.line(this.pkg));
            this.status.setTextColor(Ui.SIGNAL);
            render();
            return;
        }
        BinXml.Element element = listChildElements.get(0);
        String strManifestDebuggableDesc = manifestDebuggableDesc();
        Boolean boolManifestDebuggable = manifestDebuggable();
        if (stagedDebuggable()) {
            element.setAndroidAttr("debuggable", Arsc.Value.bool(true));
            this.mode = "repackage";
            render();
            this.status.setText("debuggable=true already staged — tap Repackage + sign; the output APK's manifest is re-parsed and verified before install. " + installedAppTruthOf.line(this.pkg));
            return;
        }
        byte[] bArrManifestSnapshot = manifestSnapshot();
        element.setAndroidAttr("debuggable", Arsc.Value.bool(true));
        recordChain("staged", this.pkg + " debuggable=true literal (was " + strManifestDebuggableDesc + "); source=" + this.apkPath + " splits=" + this.splitPaths.size() + "; " + installedAppTruthOf.line(this.pkg));
        recordManifest("Make debuggable (application)", strManifestDebuggableDesc, "android:debuggable=true (literal boolean)", bArrManifestSnapshot);
        this.mode = "repackage";
        render();
        TextView textView = this.status;
        String strLine = installedAppTruthOf.line(this.pkg);
        if (Boolean.TRUE.equals(boolManifestDebuggable)) {
            str = " Note: the file attribute read true (" + strManifestDebuggableDesc + ") yet the installed copy is not debuggable — the literal boolean replaces it.";
        } else {
            str = " After installing the modified copy, run-as activity/database roads unlock.";
        }
        textView.setText("debuggable=true staged — tap Repackage + sign, then Backup + swap install. " + strLine + str);
    }

    private void recordManifest(String str, String str2, String str3, byte[] bArr) {
        Change change = new Change();
        change.kind = 2;
        change.desc = str;
        change.before = str2;
        change.after = str3;
        change.prevBytes = bArr;
        this.changes.add(change);
    }

    private void activityMenu(final BinXml.Element element, final String str) {
        Ui.dialogBuilder(this).setTitle(str).setMessage(attrSummary(element) + StringUtils.LF + InstalledAppTruth.of(this, this.pkg).line(this.pkg)).setItems(new String[]{"Start as app (run-as, debuggable)", "Start (all roads, exact outcomes)", "Edit attributes (exported/enabled/label/launchMode/theme)", "Intent-filters (add/remove)", "Make this the launcher activity", "Bypass: route entry past this activity…", "Disable in manifest (staged, repackage)", "Enable in manifest (staged, repackage)", "Disable now (live, shell)", "Enable now (live, shell)"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda8
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$activityMenu$24(str, element, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$activityMenu$24(String str, BinXml.Element element, DialogInterface dialogInterface, int i) {
        switch (i) {
            case 0:
                startActivityAsApp(str);
                break;
            case 1:
                startActivityAllRoads(str);
                break;
            case 2:
                editActivityAttrs(element, str);
                break;
            case 3:
                intentFiltersMenu(element, str);
                break;
            case 4:
                makeLauncher(element, str);
                break;
            case 5:
                bypassMenu(element, str);
                break;
            case 6:
                setEnabled(element, str, false);
                break;
            case 7:
                setEnabled(element, str, true);
                break;
            case 8:
                setComponentEnabledLive(str, false);
                break;
            case 9:
                setComponentEnabledLive(str, true);
                break;
        }
    }

    private void setEnabled(BinXml.Element element, String str, boolean z) {
        byte[] bArrManifestSnapshot = manifestSnapshot();
        String strAttrSummary = attrSummary(element);
        element.setAndroidAttr("enabled", Arsc.Value.bool(z));
        recordManifest((z ? "Enable " : "Disable ") + str, strAttrSummary, attrSummary(element), bArrManifestSnapshot);
        render();
    }

    private void editActivityAttrs(final BinXml.Element element, final String str) {
        final String[] strArr = {"exported", "enabled", AnnotatedPrivateKey.LABEL, "launchMode", "theme"};
        Ui.dialogBuilder(this).setTitle("Edit attribute · " + str).setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda132
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editActivityAttrs$25(element, str, strArr, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editActivityAttrs$25(BinXml.Element element, String str, String[] strArr, DialogInterface dialogInterface, int i) {
        editOneAttr(element, str, strArr[i]);
    }

    private void editOneAttr(final BinXml.Element element, final String str, final String str2) {
        BinXml.Attr attrAndroidAttr = element.androidAttr(str2);
        String strDisplayValue = attrAndroidAttr == null ? "" : attrAndroidAttr.displayValue();
        if (str2.equals("exported") || str2.equals("enabled")) {
            final String str3 = strDisplayValue;
            Ui.dialogBuilder(this).setTitle(str2 + " · " + str).setMessage("Current: " + (attrAndroidAttr == null ? "(unset)" : strDisplayValue)).setItems(new String[]{"true", "false", "Remove attribute"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda138
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$editOneAttr$26(element, str2, str, str3, dialogInterface, i);
                }
            }).show();
        } else if (str2.equals("launchMode")) {
            final String[] strArr = {"standard", "singleTop", "singleTask", "singleInstance", "singleInstancePerTask"};
            final String str4 = strDisplayValue;
            Ui.dialogBuilder(this).setTitle("launchMode · " + str).setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda139
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$editOneAttr$27(element, str2, str, str4, strArr, dialogInterface, i);
                }
            }).show();
        } else {
            final EditText editText = new EditText(this);
            editText.setText(strDisplayValue);
            editText.setHint(str2.equals("theme") ? "@style/ThemeName or @android:style/…" : "Text or @string/…");
            final String str5 = strDisplayValue;
            Ui.dialogBuilder(this).setTitle(str2 + " · " + str).setMessage("Plain text, or a reference like @string/app_name (resolved against this app's resources).").setView(editText).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda140
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$editOneAttr$28(editText, element, str2, str, str5, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editOneAttr$26(BinXml.Element element, String str, String str2, String str3, DialogInterface dialogInterface, int i) {
        String strValueOf;
        byte[] bArrManifestSnapshot = manifestSnapshot();
        if (i == 2) {
            element.removeAttr(BinXml.ANDROID_NS, str);
        } else {
            element.setAndroidAttr(str, Arsc.Value.bool(i == 0));
        }
        String str4 = str2 + StringUtils.SPACE + str;
        if (i == 2) {
            strValueOf = "(removed)";
        } else {
            strValueOf = String.valueOf(i == 0);
        }
        recordManifest(str4, str3, strValueOf, bArrManifestSnapshot);
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editOneAttr$27(BinXml.Element element, String str, String str2, String str3, String[] strArr, DialogInterface dialogInterface, int i) {
        byte[] bArrManifestSnapshot = manifestSnapshot();
        element.setAndroidAttr(str, Arsc.Value.intDec(i));
        recordManifest(str2 + " launchMode", str3, strArr[i], bArrManifestSnapshot);
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editOneAttr$28(EditText editText, BinXml.Element element, String str, String str2, String str3, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        byte[] bArrManifestSnapshot = manifestSnapshot();
        String attrTextOrRef = setAttrTextOrRef(element, str, strTrim);
        if (attrTextOrRef != null) {
            Toast.makeText(this, attrTextOrRef, 1).show();
        } else {
            recordManifest(str2 + StringUtils.SPACE + str, str3, strTrim, bArrManifestSnapshot);
            render();
        }
    }

    private String setAttrTextOrRef(BinXml.Element element, String str, String str2) {
        if (str2.startsWith("@")) {
            String strSubstring = str2.substring(1);
            if (strSubstring.startsWith("android:")) {
                return "android: framework references need their numeric id; use a plain value or an app @type/name reference.";
            }
            int iIndexOf = strSubstring.indexOf(47);
            if (iIndexOf <= 0 || this.arsc == null) {
                return "Reference must look like @type/name.";
            }
            List<Arsc.Entry> listFind = this.arsc.find(strSubstring.substring(0, iIndexOf), strSubstring.substring(iIndexOf + 1));
            if (listFind.isEmpty()) {
                return "No resource " + str2 + " in this app.";
            }
            element.setAndroidAttr(str, Arsc.Value.reference(listFind.get(0).id));
            return null;
        }
        element.setAndroidAttrString(str, str2);
        return null;
    }

    private void intentFiltersMenu(final BinXml.Element element, final String str) {
        final List<BinXml.Element> listChildElements = element.childElements("intent-filter");
        final ArrayList arrayList = new ArrayList();
        for (BinXml.Element element2 : listChildElements) {
            StringBuilder sb = new StringBuilder("Remove filter: ");
            Iterator<BinXml.Element> it = element2.childElements("action").iterator();
            while (it.hasNext()) {
                sb.append(it.next().androidAttrString(FinderChrome.SORT_NAME)).append(' ');
            }
            Iterator<BinXml.Element> it2 = element2.childElements("category").iterator();
            while (it2.hasNext()) {
                sb.append('[').append(it2.next().androidAttrString(FinderChrome.SORT_NAME)).append("] ");
            }
            arrayList.add(sb.toString().trim());
        }
        arrayList.add("Add MAIN + LAUNCHER filter");
        arrayList.add("Add custom action filter…");
        Ui.dialogBuilder(this).setTitle("Intent-filters · " + str).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda118
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$intentFiltersMenu$30(listChildElements, element, str, arrayList, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$intentFiltersMenu$30(List list, final BinXml.Element element, final String str, List list2, DialogInterface dialogInterface, int i) {
        if (i < list.size()) {
            byte[] bArrManifestSnapshot = manifestSnapshot();
            this.manifest.removeIntentFilter(element, (BinXml.Element) list.get(i));
            recordManifest(str + " intent-filter removed", (String) list2.get(i), "(removed)", bArrManifestSnapshot);
            render();
            return;
        }
        if (i == list.size()) {
            byte[] bArrManifestSnapshot2 = manifestSnapshot();
            BinXml.Element elementAddIntentFilter = this.manifest.addIntentFilter(element);
            this.manifest.addAction(elementAddIntentFilter, "android.intent.action.MAIN");
            this.manifest.addCategory(elementAddIntentFilter, "android.intent.category.LAUNCHER");
            element.setAndroidAttr("exported", Arsc.Value.bool(true));
            recordManifest(str + " + MAIN/LAUNCHER filter", "", "launcher entry, exported=true", bArrManifestSnapshot2);
            render();
            return;
        }
        final EditText editText = new EditText(this);
        editText.setHint("com.example.ACTION");
        Ui.dialogBuilder(this).setTitle("Custom action").setView(editText).setPositiveButton("Add", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda189
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                ResourceEditorActivity.this.lambda$intentFiltersMenu$29(editText, element, str, dialogInterface2, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$intentFiltersMenu$29(EditText editText, BinXml.Element element, String str, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            return;
        }
        byte[] bArrManifestSnapshot = manifestSnapshot();
        BinXml.Element elementAddIntentFilter = this.manifest.addIntentFilter(element);
        this.manifest.addAction(elementAddIntentFilter, strTrim);
        this.manifest.addCategory(elementAddIntentFilter, "android.intent.category.DEFAULT");
        recordManifest(str + " + filter " + strTrim, "", strTrim, bArrManifestSnapshot);
        render();
    }

    private void makeLauncher(BinXml.Element element, String str) {
        byte[] bArrManifestSnapshot = manifestSnapshot();
        for (BinXml.Element element2 : this.manifest.activities()) {
            if (element2 != element) {
                for (BinXml.Element element3 : new ArrayList<BinXml.Element>(element2.childElements("intent-filter"))) {
                    Iterator<BinXml.Element> it = element3.childElements("action").iterator();
                    boolean z = false;
                    boolean z2 = false;
                    while (it.hasNext()) {
                        if ("android.intent.action.MAIN".equals(it.next().androidAttrString(FinderChrome.SORT_NAME))) {
                            z2 = true;
                        }
                    }
                    Iterator<BinXml.Element> it2 = element3.childElements("category").iterator();
                    while (it2.hasNext()) {
                        if ("android.intent.category.LAUNCHER".equals(it2.next().androidAttrString(FinderChrome.SORT_NAME))) {
                            z = true;
                        }
                    }
                    if (z2 && z) {
                        this.manifest.removeIntentFilter(element2, element3);
                    }
                }
            }
        }
        if (!isLauncher(element)) {
            BinXml.Element elementAddIntentFilter = this.manifest.addIntentFilter(element);
            this.manifest.addAction(elementAddIntentFilter, "android.intent.action.MAIN");
            this.manifest.addCategory(elementAddIntentFilter, "android.intent.category.LAUNCHER");
        }
        element.setAndroidAttr("exported", Arsc.Value.bool(true));
        element.setAndroidAttr("enabled", Arsc.Value.bool(true));
        recordManifest("Launcher activity → " + str, "", str, bArrManifestSnapshot);
        render();
    }

    private void bypassMenu(final BinXml.Element element, final String str) {
        String strAndroidAttrString;
        final ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        for (BinXml.Element element2 : this.manifest.activities()) {
            if (element2 != element && (strAndroidAttrString = element2.androidAttrString(FinderChrome.SORT_NAME)) != null) {
                arrayList.add(element2);
                arrayList2.add(strAndroidAttrString);
            }
        }
        if (arrayList.isEmpty()) {
            Toast.makeText(this, "No other activity to route to.", 1).show();
        } else {
            Ui.dialogBuilder(this).setTitle("Bypass " + str).setMessage("Move all its intent-filters (including the launcher entry) to the chosen activity and disable this one, so entry skips it. Works where navigation is manifest/entry-driven; hardcoded in-code navigation to this activity still needs a code edit.").setItems((CharSequence[]) arrayList2.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda164
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$bypassMenu$31(arrayList, element, str, arrayList2, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bypassMenu$31(List list, BinXml.Element element, String str, List list2, DialogInterface dialogInterface, int i) {
        BinXml.Element element2 = (BinXml.Element) list.get(i);
        byte[] bArrManifestSnapshot = manifestSnapshot();
        ArrayList<BinXml.Element> arrayList = new ArrayList(element.childElements("intent-filter"));
        for (BinXml.Element element3 : arrayList) {
            element.removeChild(element3);
            element3.parent = element2;
            element2.children.add(element3);
        }
        element.setAndroidAttr("enabled", Arsc.Value.bool(false));
        element2.setAndroidAttr("enabled", Arsc.Value.bool(true));
        if (!arrayList.isEmpty()) {
            element2.setAndroidAttr("exported", Arsc.Value.bool(true));
        }
        recordManifest("Bypass " + str + " → " + ((String) list2.get(i)), str + " (" + arrayList.size() + " filter(s))", ((String) list2.get(i)) + "; " + str + " disabled", bArrManifestSnapshot);
        render();
    }

    private void renderFiles() {
        String str;
        String strQuery = query();
        Iterator<String> it = this.fileEntries.iterator();
        int i = 0;
        int i2 = 0;
        while (true) {
            if (!it.hasNext()) {
                break;
            }
            final String next = it.next();
            if (strQuery.isEmpty() || next.toLowerCase(Locale.US).contains(strQuery)) {
                i++;
                if (i2 < 300) {
                    i2++;
                    boolean z = this.fileReplacements.containsKey(next) || (next.equals("resources.arsc") && !this.arscEdits.isEmpty()) || (next.equals("AndroidManifest.xml") && manifestDirty());
                    if (next.equals("resources.arsc")) {
                        str = "resource table · Values tab edits it";
                    } else if (next.equals("AndroidManifest.xml")) {
                        str = "binary XML · Activities tab edits it";
                    } else if (next.endsWith(".so")) {
                        str = "native library · tap for hex/strings editor";
                    } else if (next.endsWith(".xml")) {
                        str = "XML · tap to edit decoded text or attributes";
                    } else {
                        str = isText(next) ? "text · tap to edit" : "tap to replace with a file";
                    }
                    cell(next, size(this.fileSizes.getOrDefault(next, 0L).longValue()) + " · " + str + (z ? " · EDITED" : "")).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda101
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ResourceEditorActivity.this.lambda$renderFiles$32(next, view);
                        }
                    });
                }
            }
        }
        this.status.setText("Files · " + i + " entries" + (i > i2 ? " (showing " + i2 + ")" : "") + " · " + this.changes.size() + " change(s)");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderFiles$32(String str, View view) {
        fileMenu(str);
    }

    private boolean manifestDirty() {
        Iterator<Change> it = this.changes.iterator();
        while (it.hasNext()) {
            if (it.next().kind == 2) {
                return true;
            }
        }
        return false;
    }

    private boolean isText(String str) {
        String lowerCase = str.toLowerCase(Locale.US);
        return lowerCase.endsWith(".txt") || lowerCase.endsWith(".json") || lowerCase.endsWith(".html") || lowerCase.endsWith(".js") || lowerCase.endsWith(".css") || lowerCase.endsWith(".md") || lowerCase.endsWith(".properties") || lowerCase.endsWith(".cfg") || lowerCase.endsWith(".ini") || lowerCase.endsWith(".csv") || lowerCase.endsWith(".svg");
    }

    private void fileMenu(final String str) {
        final ArrayList arrayList = new ArrayList();
        if (str.endsWith(".so")) {
            arrayList.add("Hex / strings editor (.so)");
        }
        if (str.endsWith(".xml")) {
            arrayList.add("Edit decoded XML as text");
            if (!str.equals("AndroidManifest.xml")) {
                arrayList.add("Decode binary XML / edit attributes");
            }
        }
        if (isText(str)) {
            arrayList.add("Edit as text");
        }
        arrayList.add("Replace with a file…");
        if (this.fileReplacements.containsKey(str)) {
            arrayList.add("Undo replacement");
        }
        Ui.dialogBuilder(this).setTitle(str).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda178
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$fileMenu$33(arrayList, str, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$fileMenu$33(List list, String str, DialogInterface dialogInterface, int i) {
        String str2 = (String) list.get(i);
        if (!str2.startsWith("Hex")) {
            if (!str2.startsWith("Edit decoded")) {
                if (!str2.startsWith("Decode")) {
                    if (!str2.startsWith("Edit as text")) {
                        if (str2.startsWith("Replace")) {
                            this.pendingReplaceEntry = str;
                            Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
                            intent.setType("*/*");
                            intent.addCategory("android.intent.category.OPENABLE");
                            startActivityForResult(intent, REQ_PICK_FILE);
                            return;
                        }
                        if (str2.startsWith("Undo")) {
                            for (int size = this.changes.size() - 1; size >= 0; size--) {
                                Change change = this.changes.get(size);
                                if (change.kind == 1 && str.equals(change.entry)) {
                                    undoChange(size);
                                    break;
                                }
                            }
                            render();
                            return;
                        }
                        return;
                    }
                    editTextFile(str);
                    return;
                }
                editBinXmlFile(str);
                return;
            }
            editXmlAsText(str);
            return;
        }
        openSoEditor(str);
    }

    private void highlightEditor(final EditText editText, String str) {
        final String string = editText.getText().toString();
        if (string.length() > 262144) {
            Toast.makeText(this, "Highlighting off: " + size(string.length()) + " over the 256 KB highlight cap", 1).show();
        } else {
            final CodeEditor.Lang langLangFor = CodeEditor.langFor(str, string.substring(0, Math.min(256, string.length())));
            if (langLangFor == CodeEditor.Lang.PLAIN) {
                return;
            }
            new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda175
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$highlightEditor$35(string, langLangFor, editText);
                }
            }, "control-resedit-highlight").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$highlightEditor$35(final String str, CodeEditor.Lang lang, final EditText editText) {
        final List<CodeEditor.Hl> listComputeHighlight = CodeEditor.computeHighlight(str, lang);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$highlightEditor$34(editText, str, listComputeHighlight);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$highlightEditor$34(EditText editText, String str, List list) {
        if (!this.destroyed && editText.getText().toString().equals(str)) {
            CodeEditor.applyHighlight(editText.getText(), list);
        }
    }

    private void foldDialog(final EditText editText, String str) {
        final String string = editText.getText().toString();
        if (string.length() > 262144) {
            Toast.makeText(this, "Folding off: " + size(string.length()) + " over the 256 KB fold cap", 1).show();
        } else {
            final CodeEditor.Lang langLangFor = CodeEditor.langFor(str, string.substring(0, Math.min(256, string.length())));
            new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda99
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$foldDialog$38(string, langLangFor, editText);
                }
            }, "control-resedit-folds").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$foldDialog$38(String str, final CodeEditor.Lang lang, final EditText editText) {
        final List<CodeEditor.Fold> listComputeFolds = CodeEditor.computeFolds(str, lang);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda120
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$foldDialog$37(listComputeFolds, lang, editText);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$foldDialog$37(final List list, CodeEditor.Lang lang, final EditText editText) {
        if (this.destroyed) {
            return;
        }
        if (list.isEmpty()) {
            Toast.makeText(this, "No collapsible blocks (" + String.valueOf(lang) + ")", 1).show();
            return;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add("Fold all (" + list.size() + ")");
        arrayList.add("Unfold all");
        int iMin = Math.min(list.size(), 200);
        for (int i = 0; i < iMin; i++) {
            CodeEditor.Fold fold = (CodeEditor.Fold) list.get(i);
            arrayList.add("line " + fold.line + " · " + fold.label + " (" + fold.lines + " lines)");
        }
        Ui.dialogBuilder(this).setTitle("Fold / unfold").setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda13
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ResourceEditorActivity.lambda$foldDialog$36(list, editText, dialogInterface, i2);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    static /* synthetic */ void lambda$foldDialog$36(List list, EditText editText, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            Iterator it = list.iterator();
            while (it.hasNext()) {
                CodeEditor.setFold(editText.getText(), (CodeEditor.Fold) it.next(), true);
            }
            return;
        }
        if (i == 1) {
            CodeEditor.clearFolds(editText.getText());
        } else {
            CodeEditor.Fold fold = (CodeEditor.Fold) list.get(i - 2);
            CodeEditor.setFold(editText.getText(), fold, !CodeEditor.isFolded(editText.getText(), fold));
        }
    }

    private void editTextFile(final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda130
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$editTextFile$42(str);
            }
        }, "control-resedit-text").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editTextFile$42(final String str) {
        String str2 = null; // M2: was blank final assigned in try+catch; capture copies below
        String message = null;
        try {
            byte[] entry = this.fileReplacements.get(str);
            if (entry == null) {
                entry = readEntry(str);
            }
            if (entry.length > 524288) {
                str2 = null;
                message = "Too large to edit as text here (" + size(entry.length) + "). Replace it instead.";
            } else {
                str2 = new String(entry, StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            str2 = null;
            message = e.getMessage();
        }
        final String messageCapture = message;
        final String str2Capture = str2;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda169
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$editTextFile$41(messageCapture, str2Capture, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editTextFile$41(String str, final String str2, final String str3) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            Toast.makeText(this, str, 1).show();
            return;
        }
        final EditText editText = new EditText(this);
        editText.setText(str2);
        editText.setTypeface(Typeface.MONOSPACE);
        editText.setTextSize(12.0f);
        highlightEditor(editText, str3);
        EditorSaveBar.guard(Ui.dialogBuilder(this).setTitle(str3).setView(EditorSaveBar.wrapTextEditor(this, editText, str3, str2)).setNeutralButton("Folds…", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda64
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editTextFile$39(editText, str3, dialogInterface, i);
            }
        }).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda65
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editTextFile$40(editText, str3, str2, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show(), editText);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editTextFile$39(EditText editText, String str, DialogInterface dialogInterface, int i) {
        foldDialog(editText, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editTextFile$40(EditText editText, String str, String str2, DialogInterface dialogInterface, int i) {
        byte[] bytes = editText.getText().toString().getBytes(StandardCharsets.UTF_8);
        recordFileChange(str, bytes, "Edit " + str, size(str2.length()), size(bytes.length));
        render();
    }

    private void editBinXmlFile(final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda92
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$editBinXmlFile$44(str);
            }
        }, "control-resedit-binxml").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editBinXmlFile$44(final String str) {
        BinXml binXml = null; // M2: was blank final assigned in try+catch; capture copies below
        String str2 = null;
        try {
            byte[] entry = this.fileReplacements.get(str);
            if (entry == null) {
                entry = readEntry(str);
            }
            binXml = BinXml.parse(entry);
        } catch (Exception e) {
            String str3 = "Not decodable binary XML: " + e.getMessage();
            binXml = null;
            str2 = str3;
        }
        final String str2Capture = str2;
        final BinXml binXmlCapture = binXml;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda91
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$editBinXmlFile$43(str2Capture, str, binXmlCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editBinXmlFile$43(String str, String str2, BinXml binXml) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            Toast.makeText(this, str, 1).show();
        } else {
            binXmlMenu(str2, binXml);
        }
    }

    private void binXmlMenu(final String str, final BinXml binXml) {
        final ArrayList<BinXml.Element> arrayList = new ArrayList<>();
        collectElements(binXml.root(), arrayList);
        ArrayList arrayList2 = new ArrayList();
        arrayList2.add("View decoded XML");
        for (BinXml.Element element : arrayList) {
            for (BinXml.Attr attr : element.attrs) {
                arrayList2.add("<" + element.name + "> " + attr.name + " = " + attr.displayValue());
            }
        }
        Ui.dialogBuilder(this).setTitle(str).setItems((CharSequence[]) arrayList2.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda41
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$binXmlMenu$45(str, binXml, arrayList, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$binXmlMenu$45(String str, BinXml binXml, List list, DialogInterface dialogInterface, int i) {
        if (i == 0) {
            showText(str, binXml.toXml());
            return;
        }
        int i2 = i - 1;
        Iterator it = list.iterator();
        while (it.hasNext()) {
            BinXml.Element element = (BinXml.Element) it.next();
            for (BinXml.Attr attr : element.attrs) {
                int i3 = i2 - 1;
                if (i2 == 0) {
                    editBinXmlAttr(str, binXml, element, attr);
                    return;
                }
                i2 = i3;
            }
        }
    }

    private void collectElements(BinXml.Element element, List<BinXml.Element> list) {
        if (element == null) {
            return;
        }
        list.add(element);
        Iterator<BinXml.Element> it = element.childElements().iterator();
        while (it.hasNext()) {
            collectElements(it.next(), list);
        }
    }

    private void editBinXmlAttr(final String str, final BinXml binXml, final BinXml.Element element, final BinXml.Attr attr) {
        if (!(attr.dataType == 3 || Arsc.isEditableType(attr.dataType))) {
            Toast.makeText(this, "View-only attribute type " + Arsc.typeName(attr.dataType), 1).show();
            return;
        }
        final EditText editText = new EditText(this);
        editText.setText(attr.displayValue());
        Ui.dialogBuilder(this).setTitle("<" + element.name + "> " + attr.name).setMessage("Type: " + Arsc.typeName(attr.dataType)).setView(editText).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda190
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editBinXmlAttr$46(editText, attr, element, binXml, str, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editBinXmlAttr$46(EditText editText, BinXml.Attr attr, BinXml.Element element, BinXml binXml, String str, DialogInterface dialogInterface, int i) {
        Arsc.ParseResult userValue = Arsc.parseUserValue(attr.dataType, editText.getText().toString());
        if (!userValue.ok()) {
            Toast.makeText(this, userValue.error, 1).show();
            return;
        }
        String strDisplayValue = attr.displayValue();
        element.setAttr(attr.nsUri, attr.name, userValue.value);
        byte[] bArrEncode = binXml.encode();
        try {
            BinXml.parse(bArrEncode);
            recordFileChange(str, bArrEncode, str + " <" + element.name + "> " + attr.name, strDisplayValue, userValue.value.display());
            render();
        } catch (Exception e) {
            Toast.makeText(this, "Re-encode failed verification: " + e.getMessage(), 1).show();
        }
    }

    private void recordFileChange(String str, byte[] bArr, String str2, String str3, String str4) {
        Change change = new Change();
        change.kind = 1;
        change.entry = str;
        change.desc = str2;
        change.before = str3;
        change.after = str4;
        change.prevBytes = this.fileReplacements.get(str);
        this.changes.add(change);
        this.fileReplacements.put(str, bArr);
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        Throwable e = null; // 3.340 widened: VerifyError audit
        String str;
        if (ClassEditorStaging.consume(this, i, i2, intent)) {
            return;
        }
        super.onActivityResult(i, i2, intent);
        if (i == REQ_SWAP_UNINSTALL) {
            this.swapAwaitingUninstall = false;
            if (isInstalled()) {
                clearSwapState();
                this.status.setText("Uninstall cancelled — original kept. Backup is at " + backupFile().getAbsolutePath());
                Toast.makeText(this, "Swap cancelled, original kept", 1).show();
                render();
                return;
            }
            this.status.setText("Original uninstalled — installing modified…");
            launchInstall(this.repackedOut, REQ_SWAP_INSTALL);
            return;
        }
        String str2 = "Original restored from backup.";
        if (i == REQ_SWAP_INSTALL) {
            this.swapAwaitingInstall = false;
            if (isInstalled()) {
                clearSwapState();
                InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
                final boolean z = installedAppTruthOf.debuggable;
                TextView textView = this.status;
                if (!this.swapIsRestore) {
                    str2 = "Modified copy installed" + (z ? " and debuggable — run-as roads unlocked." : " but NOT debuggable — run-as will refuse.");
                }
                textView.setText(str2);
                AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle(this.swapIsRestore ? "Original restored" : "Modified copy installed — FLAG_DEBUGGABLE=" + z);
                String str3 = this.label;
                if (z) {
                    str = " with debuggable=true; run-as activity/database roads now work.";
                } else {
                    str = ".\n\n⚠ Post-install verification: " + installedAppTruthOf.line(this.pkg) + "\nThe modified copy that just installed is a release build. Make debuggable + repackage + swap again — the output manifest is verified before install now.";
                }
                AlertDialog.Builder positiveButton = title.setMessage(str3 + " is installed" + str + "\n\nOriginal backup kept at\n" + backupFile().getAbsolutePath() + "\nRestore it any time from the Repackage screen.").setPositiveButton((this.swapIsRestore || !z) ? "Done" : "Open Debug menu", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda74
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i3) {
                        ResourceEditorActivity.this.lambda$onActivityResult$47(z, dialogInterface, i3);
                    }
                });
                if (!this.swapIsRestore && !z) {
                    positiveButton.setNeutralButton("Make debuggable + repackage", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda75
                        @Override // android.content.DialogInterface.OnClickListener
                        public final void onClick(DialogInterface dialogInterface, int i3) {
                            ResourceEditorActivity.this.lambda$onActivityResult$48(dialogInterface, i3);
                        }
                    });
                }
                positiveButton.show();
                render();
                return;
            }
            if (this.swapIsRestore) {
                this.status.setText("Restore did not complete — backup kept at " + backupFile().getAbsolutePath());
                render();
                return;
            } else {
                offerRollback("Modified install did not complete.");
                return;
            }
        }
        if (i == REQ_RESTORE_INSTALL) {
            this.restoreAwaitingInstall = false;
            clearSwapState();
            TextView textView2 = this.status;
            if (!isInstalled()) {
                str2 = "Restore did not complete — backup kept at " + backupFile().getAbsolutePath();
            }
            textView2.setText(str2);
            render();
            return;
        }
        if (i != REQ_PICK_FILE || i2 != -1 || intent == null || intent.getData() == null || this.pendingReplaceEntry == null) {
            return;
        }
        final String str4 = this.pendingReplaceEntry;
        this.pendingReplaceEntry = null;
        final Uri data = intent.getData();
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda76
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$onActivityResult$50(data, str4);
            }
        }, "control-resedit-pick").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$47(boolean z, DialogInterface dialogInterface, int i) {
        if (!this.swapIsRestore && z) {
            openDebugFor(this.pkg);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$48(DialogInterface dialogInterface, int i) {
        makeDebuggable();
        repackage();
    }

    /* JADX INFO: Access modifiers changed from: private */
    // M2: reconstructed from dex294 bytecode. jadx/M1 left a duplicate
    // out-of-order `message` declaration and split the single catch into
    // a close-catch (dropped variable e) plus an outer catch. Bytecode:
    // one try-with-resources + catch; if readAll succeeded but close
    // throws, `all` stays set and message carries the close error.
    public /* synthetic */ void lambda$onActivityResult$50(Uri uri, final String str) {
        byte[] all = null;
        String message = null;
        try (InputStream inputStreamOpenInputStream = getContentResolver().openInputStream(uri)) {
            if (inputStreamOpenInputStream == null) {
                throw new IllegalStateException("could not open file");
            }
            all = readAll(inputStreamOpenInputStream, 134217728);
        } catch (Exception e) {
            message = e.getMessage();
        }
        final byte[] bArrAll = all;
        final String strMessage = message;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$onActivityResult$49(strMessage, str, bArrAll);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResult$49(String str, String str2, byte[] bArr) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            Toast.makeText(this, "Replace failed: " + str, 1).show();
        } else {
            recordFileChange(str2, bArr, "Replace " + str2, size(this.fileSizes.getOrDefault(str2, 0L).longValue()), size(bArr.length));
            render();
        }
    }

    private void renderChanges() {
        this.status.setText("Changes · " + this.changes.size());
        if (this.changes.isEmpty()) {
            cell("No changes yet", "Edit a value, activity or file, then repackage.");
            return;
        }
        int i = 0;
        while (i < this.changes.size()) {
            final Change change = this.changes.get(i);
            final int iCapture = i; // M2: loop var capture copy
            int i2 = i + 1;
            cell(i2 + ". " + change.desc, "− " + change.before + "\n+ " + change.after + "\nTap to undo this change").setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda95
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderChanges$52(change, iCapture, view);
                }
            });
            i = i2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderChanges$52(Change change, final int i, View view) {
        String str;
        AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle("Undo this change?");
        String str2 = change.desc;
        String str3 = change.before;
        String str4 = change.after;
        if (change.kind == 2) {
            str = "\n\nManifest undo restores the manifest snapshot from before this change, which also undoes later manifest changes.";
        } else {
            str = "";
        }
        title.setMessage(str2 + "\n− " + str3 + "\n+ " + str4 + str).setPositiveButton("Undo", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda63
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ResourceEditorActivity.this.lambda$renderChanges$51(i, dialogInterface, i2);
            }
        }).setNegativeButton("Keep", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderChanges$51(int i, DialogInterface dialogInterface, int i2) {
        undoChange(i);
        render();
    }

    private void undoChange(int i) {
        Change change = this.changes.get(i);
        switch (change.kind) {
            case 0:
                this.changes.remove(i);
                this.arscEdits.clear();
                for (Change change2 : this.changes) {
                    if (change2.kind == 0 && change2.arscValue != null) {
                        this.arscEdits.put(Integer.valueOf(change2.arscValueOffset), change2.arscValue);
                    }
                }
                break;
            case 1:
                this.changes.remove(i);
                if (change.prevBytes == null) {
                    this.fileReplacements.remove(change.entry);
                } else {
                    this.fileReplacements.put(change.entry, change.prevBytes);
                }
                break;
            case 2:
                this.manifest = BinXml.parse(change.prevBytes);
                for (int size = this.changes.size() - 1; size >= i; size--) {
                    if (this.changes.get(size).kind == 2) {
                        this.changes.remove(size);
                    }
                }
                break;
            default:
                this.changes.remove(i);
                break;
        }
    }

    private void renderRepackage() {
        String str;
        this.status.setText("Repackage · " + this.changes.size() + " change(s)");
        StringBuilder sb = new StringBuilder();
        sb.append("Signature changes: signed with Control's on-device key. Android refuses it as an update over the original — uninstall the original first (data lost). Repacks from this phone update each other.\n");
        if (this.splitApk) {
            sb.append("\nSplit APK (" + this.splitPaths.size() + " splits): base + every split are re-signed with Control's key and installed together in one PackageInstaller session. A lone base APK is refused by Android (missing split) — that was the old failure.\n");
        }
        sb.append("\nObfuscated apps: names may be meaningless, and signature/Play Integrity checks may refuse the modified build. Complex/bag resources stayed view-only. Bypass only reroutes manifest entry; hardcoded navigation needs a code edit.");
        if (!InstalledAppTruth.of(this, this.pkg).debuggable) {
            Button button = Ui.button(this, "Convert to debuggable… (one flow)", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda145
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRepackage$53(view);
                }
            });
            this.listBox.addView(button, Ui.wrap(0, 6, 0, 6, this));
        }
        cell("Before you repackage", sb.toString());
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        Boolean boolManifestDebuggable = manifestDebuggable();
        StringBuilder sb2 = new StringBuilder(installedAppTruthOf.line(this.pkg));
        sb2.append("\nFile being edited: ").append(manifestDebuggableDesc()).append(".");
        if (installedAppTruthOf.installed && !installedAppTruthOf.debuggable && Boolean.TRUE.equals(boolManifestDebuggable)) {
            sb2.append("\n⚠ Contradiction resolved in favor of the installed copy: the file attribute reads true but FLAG_DEBUGGABLE=false, so run-as will refuse. Stage Make debuggable (literal boolean), repackage, and swap-install.");
        } else if (!installedAppTruthOf.installed && Boolean.TRUE.equals(boolManifestDebuggable)) {
            sb2.append("\nThe file is debuggable but not installed — install it before run-as can work.");
        }
        cell("Debuggable truth", sb2.toString());
        for (Change change : this.changes) {
            cell(change.desc, "− " + change.before + "\n+ " + change.after);
        }
        if (!installedAppTruthOf.debuggable) {
            if (stagedDebuggable()) {
                str = "debuggable=true staged ✓ (verified in output)";
            } else {
                str = "Make debuggable + repackage";
            }
            Button button2 = Ui.button(this, str, true);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda147
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRepackage$54(view);
                }
            });
            this.listBox.addView(button2, Ui.wrap(0, 10, 0, 0, this));
        }
        Button button3 = Ui.button(this, this.changes.isEmpty() ? "Repackage (no changes)" : "Repackage + sign", true);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda148
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRepackage$55(view);
            }
        });
        this.listBox.addView(button3, Ui.wrap(0, 10, 0, 0, this));
        if (this.repackedOut != null && this.repackedOut.isFile()) {
            cell("Repackaged APK", this.repackedOut.getAbsolutePath() + " · " + size(this.repackedOut.length()));
            Button button4 = Ui.button(this, "Backup original, uninstall + install modified", true);
            button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda149
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRepackage$56(view);
                }
            });
            this.listBox.addView(button4, Ui.wrap(0, 8, 0, 0, this));
            Button button5 = Ui.button(this, "Install repackaged APK only", false);
            button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda150
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRepackage$57(view);
                }
            });
            this.listBox.addView(button5, Ui.wrap(0, 8, 0, 0, this));
            File fileBackupFile = backupFile();
            if (fileBackupFile.isFile()) {
                cell("Original backup", fileBackupFile.getAbsolutePath() + " · " + size(fileBackupFile.length()) + "\nRestore uninstalls the modified copy first (Android asks), then installs this backup. App data does not come back with it.");
                Button button6 = Ui.button(this, "Restore original from backup", false);
                button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda151
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        ResourceEditorActivity.this.lambda$renderRepackage$58(view);
                    }
                });
                this.listBox.addView(button6, Ui.wrap(0, 8, 0, 0, this));
            }
            Button button7 = Ui.button(this, "Share / export APK", false);
            button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda152
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRepackage$59(view);
                }
            });
            this.listBox.addView(button7, Ui.wrap(0, 8, 0, 0, this));
        }
        if (backupFile().isFile()) {
            Button button8 = Ui.button(this, "Reinstall backup now (base + all splits)", true);
            button8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda153
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRepackage$60(view);
                }
            });
            this.listBox.addView(button8, Ui.wrap(0, 8, 0, 0, this));
        }
        Button button9 = Ui.button(this, "Clone side-by-side: rename package + disable original", true);
        button9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda154
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRepackage$61(view);
            }
        });
        this.listBox.addView(button9, Ui.wrap(0, 8, 0, 0, this));
        Button button10 = Ui.button(this, "Re-enable original app", false);
        button10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda155
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRepackage$62(view);
            }
        });
        this.listBox.addView(button10, Ui.wrap(0, 8, 0, 0, this));
        Button button11 = Ui.button(this, "Install diagnostics (read back)", false);
        button11.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda146
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRepackage$63(view);
            }
        });
        this.listBox.addView(button11, Ui.wrap(0, 8, 0, 0, this));
        cell("Manual install files", repackDir().getAbsolutePath() + "\nModified: " + this.pkg + "-modified.apk + " + this.pkg + "-modified-splits/\nBackup: " + this.pkg + "-original-backup.apk + " + this.pkg + "-original-splits/\nClone: " + this.pkg + "-clone.apk + " + this.pkg + "-clone-splits/\n\nSplit apps install ONLY as a set: base + every split together in one session. Tapping a lone split (or the lone base of a split app) in a file manager always fails -- that is Android, not a corrupt file. Use the install buttons above, Deep view > Install an APK file (pick the whole set), or: pm install-multiple -r -d <base.apk> <split1.apk> <split2.apk> ...");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$53(View view) {
        convertToDebuggable();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$54(View view) {
        makeDebuggable();
        repackage();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$55(View view) {
        repackage();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$56(View view) {
        confirmSwap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$57(View view) {
        installRepacked();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$58(View view) {
        confirmRestore();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$59(View view) {
        shareRepacked();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$60(View view) {
        launchInstallSet(backupSet(), "restore", this.pkg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$61(View view) {
        promptClone();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$62(View view) {
        setOriginalEnabled(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRepackage$63(View view) {
        showDiagnostics();
    }

    private void repackage() {
        this.status.setText("Repackaging…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda97
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$repackage$69();
            }
        }, "control-resedit-repack").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    // M2: reconstructed from dex294 bytecode. jadx duplicated the whole
    // tail into both arms of the arscEdits check (WARN B:16..B:99) and
    // inverted/mangled several conditions in the copies: it threw
    // "no <application>" when the list was non-empty, encoded the
    // manifest when !manifestDirty() || stagedDebuggable(), processed
    // only splits that are NOT files, gated split debuggable staging on
    // !stagedDebuggable(), dropped the !debuggable half of the base
    // verify throw, and made the same-signer test
    // `fp == null && fp.equals(...)`. It also dropped the catch variable
    // (e) and left error paths that posted twice or with unassigned
    // finals. Bytecode is a single straight-line try/catch (below) with
    // signerInfo/verify starting "", out null, debuggable false; every
    // failure posts lambda$repackage$68 once with
    // error = "<ExceptionClass>: <message>" and the values reached so far.
    public /* synthetic */ void lambda$repackage$69() {
        InjectedBridge.beforeRepackage(this);
        String signerInfo = "";
        String verify = "";
        File out = null;
        boolean debuggable = false;
        String error = null;
        try {
            LinkedHashMap replacements = new LinkedHashMap(this.fileReplacements);
            if (!this.arscEdits.isEmpty()) {
                ArrayList<Arsc.Edit> edits = new ArrayList<>();
                for (Map.Entry<Integer, Arsc.Value> entry : this.arscEdits.entrySet()) {
                    edits.add(new Arsc.Edit(entry.getKey().intValue(), entry.getValue()));
                }
                byte[] bArrApplyEdits = this.arsc.applyEdits(edits);
                Arsc.parse(bArrApplyEdits);
                replacements.put("resources.arsc", bArrApplyEdits);
            }
            if (stagedDebuggable()) {
                List<BinXml.Element> applications = this.manifest.root().childElements("application");
                if (applications.isEmpty()) {
                    throw new IllegalStateException("no <application> element to make debuggable");
                }
                applications.get(0).setAndroidAttr("debuggable", Arsc.Value.bool(true));
            }
            if (manifestDirty() || stagedDebuggable()) {
                byte[] bArrEncode = this.manifest.encode();
                BinXml.parse(bArrEncode);
                replacements.put("AndroidManifest.xml", bArrEncode);
            }
            File repackDir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Control Repack");
            repackDir.mkdirs();
            File unsigned = new File(getCacheDir(), this.pkg + "-unsigned.apk");
            out = new File(repackDir, this.pkg + "-modified.apk");
            ApkRepack.repackage(new File(this.apkPath), replacements, null, unsigned);
            ApkRepack.SigningKey signingKey = ApkRepack.getOrCreateSigningKey();
            ApkRepack.signV2(unsigned, out, signingKey);
            Object[] objArrApkDebuggable = apkDebuggable(out);
            debuggable = Boolean.TRUE.equals(objArrApkDebuggable[0]);
            verify = "Verified by re-parsing the signed output APK: " + String.valueOf(objArrApkDebuggable[1]) + ".";
            if (stagedDebuggable() && !debuggable) {
                throw new IllegalStateException("debuggable=true was staged but is NOT in the repackaged APK (" + String.valueOf(objArrApkDebuggable[1]) + "). Not offering install; the staged change did not reach the output manifest.");
            }
            File splitsDir = new File(repackDir, this.pkg + "-modified-splits");
            deleteApks(splitsDir);
            for (String splitPath : this.splitPaths) {
                File split = new File(splitPath);
                if (!split.isFile()) {
                    continue;
                }
                splitsDir.mkdirs();
                File splitUnsigned = new File(getCacheDir(), "split-unsigned-" + split.getName());
                File splitOut = new File(splitsDir, split.getName());
                LinkedHashMap splitReplacements = null;
                boolean stagedSplit = false;
                if (stagedDebuggable()) {
                    byte[] bArrDebuggableManifestBytes = debuggableManifestBytes(readEntryFrom(split, "AndroidManifest.xml"));
                    if (bArrDebuggableManifestBytes != null) {
                        splitReplacements = new LinkedHashMap();
                        splitReplacements.put("AndroidManifest.xml", bArrDebuggableManifestBytes);
                        stagedSplit = true;
                    }
                }
                ApkRepack.repackage(split, splitReplacements, null, splitUnsigned);
                ApkRepack.signV2(splitUnsigned, splitOut, signingKey);
                splitUnsigned.delete();
                if (stagedDebuggable()) {
                    Object[] objArrSplitDebuggable = apkDebuggable(splitOut);
                    verify = verify + "\nSplit " + splitOut.getName() + ": " + String.valueOf(stagedSplit ? objArrSplitDebuggable[1] : "no <application> element, nothing to stage");
                    if (stagedSplit && !Boolean.TRUE.equals(objArrSplitDebuggable[0])) {
                        throw new IllegalStateException("debuggable=true staged but NOT in split " + splitOut.getName() + " (" + String.valueOf(objArrSplitDebuggable[1]) + ")");
                    }
                }
            }
            recordChain("repackage-output", this.pkg + " stagedDebuggable=" + stagedDebuggable() + " base=" + out.getAbsolutePath() + " sha256=" + sha256(out).substring(0, 16) + " signer=" + shortFp(ApkRepack.signerCertFingerprint(out)) + StringUtils.SPACE + verify.replace(StringUtils.LF, " | "));
            unsigned.delete();
            String originalFingerprint = ApkRepack.signerCertFingerprint(new File(this.apkPath));
            String controlFingerprint = ApkRepack.certFingerprint(signingKey.certificate);
            signerInfo = "Original signer: " + shortFp(originalFingerprint) + "\nControl signer: " + shortFp(controlFingerprint) + ((controlFingerprint != null && controlFingerprint.equals(originalFingerprint)) ? "\nSame signer: installs as an update." : "\nDifferent signer: uninstall original first.");
        } catch (Throwable e) {
            // 3.333: OOM/Error must not kill
            // the process and close the view.
            error = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        final String strError = error;
        final File fileOut = out;
        final String strVerify = verify;
        final boolean zDebuggable = debuggable;
        final String strSignerInfo = signerInfo;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda188
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$repackage$68(strError, fileOut, strVerify, zDebuggable, strSignerInfo);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$repackage$68(String str, File file, String str2, boolean z, String str3) {
        String str4;
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            this.pendingConvert = null;
            this.status.setText("Repackage failed: " + str);
            this.status.setTextColor(Ui.SIGNAL);
            Ui.dialogBuilder(this).setTitle("Repackage failed — exact error").setMessage(str).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
            return;
        }
        this.repackedOut = file;
        if ("swap".equals(this.pendingConvert)) {
            this.pendingConvert = null;
            this.status.setText("Converted build verified debuggable — backing up original and swapping…\n" + str2);
            backupThenSwap();
            return;
        }
        boolean z2 = (z || InstalledAppTruth.of(this, this.pkg).debuggable) ? false : true;
        this.status.setText("Repackaged ✓ " + file.getAbsolutePath() + StringUtils.LF + str2);
        AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle("Repackaged + signed");
        String absolutePath = file.getAbsolutePath();
        String size = size(file.length());
        if (z2) {
            str4 = "\n\n⚠ This modified copy is NOT debuggable. Installing it will not unlock run-as. Stage Make debuggable and repackage again if that is what you wanted.";
        } else {
            str4 = "";
        }
        AlertDialog.Builder message = title.setMessage(absolutePath + StringUtils.LF + size + "\n\n" + str2 + str4 + "\n\n" + str3);
        if (z2) {
            message.setPositiveButton("Make debuggable + repackage", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda107
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$repackage$64(dialogInterface, i);
                }
            }).setNeutralButton("Swap anyway", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda108
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$repackage$65(dialogInterface, i);
                }
            }).setNegativeButton("Later", (DialogInterface.OnClickListener) null);
        } else {
            message.setPositiveButton("Backup + swap install", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda109
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$repackage$66(dialogInterface, i);
                }
            }).setNeutralButton("Share", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda110
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$repackage$67(dialogInterface, i);
                }
            }).setNegativeButton("Later", (DialogInterface.OnClickListener) null);
        }
        message.show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$repackage$64(DialogInterface dialogInterface, int i) {
        makeDebuggable();
        repackage();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$repackage$65(DialogInterface dialogInterface, int i) {
        confirmSwap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$repackage$66(DialogInterface dialogInterface, int i) {
        confirmSwap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$repackage$67(DialogInterface dialogInterface, int i) {
        shareRepacked();
    }

    private String shortFp(String str) {
        if (str == null) {
            return "(none found)";
        }
        if (str.length() <= 16) {
            return str;
        }
        return str.substring(0, 16) + "…";
    }

    private File repackDir() {
        File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Control Repack");
        file.mkdirs();
        return file;
    }

    private File backupFile() {
        return new File(repackDir(), this.pkg + "-original-backup.apk");
    }

    private boolean isInstalled() {
        try {
            getPackageManager().getApplicationInfo(this.pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isDebuggableInstalled() {
        return InstalledAppTruth.of(this, this.pkg).debuggable;
    }

    private void saveSwapState() {
        getSharedPreferences("resedit_swap", 0).edit().putString("pkg", this.pkg).putString("backup", backupFile().getAbsolutePath()).putString("modified", this.repackedOut == null ? "" : this.repackedOut.getAbsolutePath()).apply();
    }

    private void clearSwapState() {
        getSharedPreferences("resedit_swap", 0).edit().clear().apply();
    }

    private void confirmSwap() {
        String str;
        String str2;
        if (this.repackedOut == null || !this.repackedOut.isFile()) {
            Toast.makeText(this, "Repackage first", 0).show();
            return;
        }
        Object[] objArrApkDebuggable = apkDebuggable(this.repackedOut);
        boolean zEquals = Boolean.TRUE.equals(objArrApkDebuggable[0]);
        String strValueOf = String.valueOf(objArrApkDebuggable[1]);
        if (zEquals) {
            str = " Run-as unlocks after install.";
        } else {
            str = "\n⚠ The modified copy is NOT debuggable — installing it will not unlock run-as. Cancel and use Make debuggable + repackage if that is what you wanted.";
        }
        String absolutePath = backupFile().getAbsolutePath();
        if (this.splitApk) {
            str2 = "\n(split APKs are backed up beside it; modified base + " + modifiedSet().size() + " file(s) install together in one session)";
        } else {
            str2 = "";
        }
        Ui.dialogBuilder(this).setTitle("Backup, uninstall + install modified?").setMessage("Modified APK check (parsed just now): " + strValueOf + "." + str + "\n\n1. Back up the original APK to\n" + absolutePath + str2 + "\n2. Uninstall the original — Android asks you to confirm, and the app's data is lost. The backup is the APK only, not its data.\n3. Install the modified copy — Android asks again.\n\nIf the modified install fails, Control offers to reinstall the backup.").setPositiveButton("Back up + swap", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda183
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$confirmSwap$70(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmSwap$70(DialogInterface dialogInterface, int i) {
        backupThenSwap();
    }

    private void backupThenSwap() {
        this.status.setText("Backing up original APK…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda143
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$backupThenSwap$72();
            }
        }, "control-resedit-backup").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$backupThenSwap$72() {
        String str = null; // M2: was blank final assigned in try+catch; capture copies below
        boolean z = false;
        try {
            ApplicationInfo applicationInfo = getPackageManager().getApplicationInfo(this.pkg, 0);
            File file = new File(applicationInfo.sourceDir);
            File fileBackupFile = backupFile();
            copyVerified(file, fileBackupFile);
            if (applicationInfo.splitSourceDirs != null) {
                File file2 = new File(repackDir(), this.pkg + "-original-splits");
                file2.mkdirs();
                for (String str2 : applicationInfo.splitSourceDirs) {
                    File file3 = new File(str2);
                    copyVerified(file3, new File(file2, file3.getName()));
                }
            }
            this.backupOut = fileBackupFile;
            String strSignerCertFingerprint = ApkRepack.signerCertFingerprint(file);
            String strCertFingerprint = ApkRepack.certFingerprint(ApkRepack.getOrCreateSigningKey().certificate);
            if (strCertFingerprint != null && strCertFingerprint.equals(strSignerCertFingerprint)) {
                z = true;
            }
            str = null;
        } catch (Exception e) {
            str = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        final String strCapture = str;
        final boolean zCapture = z;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda133
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$backupThenSwap$71(strCapture, zCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$backupThenSwap$71(String str, boolean z) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            this.status.setText("Backup failed: " + str + " — nothing uninstalled.");
            this.status.setTextColor(Ui.SIGNAL);
            return;
        }
        saveSwapState();
        if (z) {
            this.status.setText("Backup saved. Same signer — installing modified as an update…");
            launchInstall(this.repackedOut, REQ_SWAP_INSTALL);
            return;
        }
        this.status.setText("Backup saved to " + backupFile().getAbsolutePath() + " — confirm uninstall…");
        this.swapAwaitingUninstall = true;
        Intent intent = new Intent("android.intent.action.DELETE", Uri.parse("package:" + this.pkg));
        intent.putExtra("android.intent.extra.RETURN_RESULT", true);
        startActivityForResult(intent, REQ_SWAP_UNINSTALL);
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    private void copyVerified(File file, File file2) throws Exception {
        String strSha256 = sha256(file);
        try (FileInputStream fileInputStream = new FileInputStream(file);
             FileOutputStream fileOutputStream = new FileOutputStream(file2)) {
            byte[] bArr = new byte[65536];
            int i;
            while ((i = fileInputStream.read(bArr)) > 0) {
                fileOutputStream.write(bArr, 0, i);
            }
        }
        if (file.length() != file2.length() || !strSha256.equals(sha256(file2))) {
            file2.delete();
            throw new IllegalStateException("backup copy did not verify for " + file.getName());
        }
    }

    private String sha256(File file) throws Exception {
        int i;
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int i2 = fileInputStream.read(bArr);
                if (i2 <= 0) {
                    break;
                }
                messageDigest.update(bArr, 0, i2);
            }
            fileInputStream.close();
            StringBuilder sb = new StringBuilder();
            for (byte b : messageDigest.digest()) {
                sb.append(String.format(Locale.US, "%02x", Integer.valueOf(b & 255)));
            }
            return sb.toString();
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private void launchInstall(File file, int i) {
        if (file != null && file.equals(backupFile())) {
            launchInstallSet(backupSet(), "restore", this.pkg);
        } else {
            launchInstallSet(modifiedSet(), "modified", this.pkg);
        }
    }

    private List<File> apkSet(File file, File file2) {
        ArrayList arrayList = new ArrayList();
        if (file != null && file.isFile()) {
            arrayList.add(file);
        }
        File[] fileArrListFiles = file2 == null ? null : file2.listFiles(new FilenameFilter() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda196
            @Override // java.io.FilenameFilter
            public final boolean accept(File file3, String str) {
                return str.endsWith(".apk");
            }
        });
        if (fileArrListFiles != null) {
            Arrays.sort(fileArrListFiles);
            for (File file3 : fileArrListFiles) {
                arrayList.add(file3);
            }
        }
        return arrayList;
    }

    private List<File> modifiedSet() {
        File file;
        if (this.repackedOut != null) {
            file = this.repackedOut;
        } else {
            file = new File(repackDir(), this.pkg + "-modified.apk");
        }
        return apkSet(file, new File(repackDir(), this.pkg + "-modified-splits"));
    }

    private List<File> backupSet() {
        return apkSet(backupFile(), new File(repackDir(), this.pkg + "-original-splits"));
    }

    private List<File> cloneSet(String str) {
        return apkSet(new File(repackDir(), this.pkg + "-clone.apk"), new File(repackDir(), this.pkg + "-clone-splits"));
    }

    private static void deleteApks(File file) {
        File[] fileArrListFiles = file == null ? null : file.listFiles(new FilenameFilter() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda12
            @Override // java.io.FilenameFilter
            public final boolean accept(File file2, String str) {
                return str.endsWith(".apk");
            }
        });
        if (fileArrListFiles != null) {
            for (File file2 : fileArrListFiles) {
                file2.delete();
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void recordInstall(String str, String str2, String str3) {
        try {
            getSharedPreferences("resedit_install", 0).edit().putString("last", str + StringUtils.SPACE + str2 + ": " + str3 + " at " + String.valueOf(new Date())).commit();
        } catch (Exception e) {
        }
    }

    private String[] manifestPackageSplit(File file) {
        try {
            ZipFile zipFile = new ZipFile(file);
            try {
                byte[] entry = readEntry(zipFile, "AndroidManifest.xml");
                if (entry == null) {
                    zipFile.close();
                    return null;
                }
                BinXml.Element elementRoot = BinXml.parse(entry).root();
                if (elementRoot == null) {
                    zipFile.close();
                    return null;
                }
                BinXml.Attr attr = elementRoot.attr("package");
                BinXml.Attr attr2 = elementRoot.attr("split");
                if (attr2 == null) {
                    attr2 = elementRoot.androidAttr("split");
                }
                String strDisplayValue = attr == null ? null : attr.displayValue();
                String strDisplayValue2 = attr2 == null ? null : attr2.displayValue();
                if (strDisplayValue != null && !strDisplayValue.isEmpty()) {
                    String[] strArr = {strDisplayValue, strDisplayValue2};
                    zipFile.close();
                    return strArr;
                }
                zipFile.close();
                return null;
            } catch (Throwable th) {
                try {
                    zipFile.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            return null;
        }
        // M2: removed jadx unreachable trailing return (try and catch both return)
    }

    private void installViaHelper(final List<File> list, final String str, final String str2) {
        this.status.setText("Installing " + str + " via helper (pm install-multiple, " + list.size() + " APKs)…");
        recordInstall(str, str2, "helper pm install-multiple started");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda89
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$installViaHelper$78(list, str, str2);
            }
        }, "control-resedit-helper-install").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installViaHelper$78(List list, final String str, final String str2) {
        final String str3;
        ArrayList arrayList = new ArrayList();
        Iterator it = list.iterator();
        while (it.hasNext()) {
            arrayList.add(((File) it.next()).getAbsolutePath());
        }
        final ShellBridgeClient.Response responseInstallMultiple = ShellBridgeClient.installMultiple(this, arrayList);
        if (responseInstallMultiple.ok) {
            str3 = "helper: " + responseInstallMultiple.text;
        } else {
            str3 = "helper FAILED: " + responseInstallMultiple.error;
        }
        recordInstall(str, str2, str3);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda185
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$installViaHelper$77(responseInstallMultiple, str2, str, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installViaHelper$77(ShellBridgeClient.Response response, final String str, String str2, String str3) {
        String str4;
        if (this.destroyed) {
            return;
        }
        final boolean z = response.ok && isInstalledPkg(str);
        this.status.setText((z ? "Installed ✓ " : "Install FAILED: ") + str2 + StringUtils.SPACE + str + StringUtils.LF + str3);
        if (!z) {
            this.status.setTextColor(Ui.SIGNAL);
        }
        AlertDialog.Builder message = Ui.dialogBuilder(this).setTitle(z ? "Installed via helper" : "Helper install failed — exact error").setMessage(str2 + " → " + str + "\n\n" + str3);
        if (z && InstalledAppTruth.of(this, str).debuggable) {
            str4 = "Open Debug menu";
        } else {
            str4 = "Diagnostics";
        }
        message.setPositiveButton(str4, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda79
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$installViaHelper$75(z, str, dialogInterface, i);
            }
        }).setNegativeButton("Close", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda80
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$installViaHelper$76(z, str, dialogInterface, i);
            }
        }).show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installViaHelper$75(boolean z, String str, DialogInterface dialogInterface, int i) {
        if (z && InstalledAppTruth.of(this, str).debuggable) {
            openDebugFor(str);
        } else {
            showDiagnostics();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$installViaHelper$76(boolean z, String str, DialogInterface dialogInterface, int i) {
        if (z && InstalledAppTruth.of(this, str).debuggable) {
            openDebugFor(str);
        } else {
            render();
        }
    }

    private void launchInstallSet(final List<File> list, final String str, final String str2) {
        if (list == null || list.isEmpty()) {
            offerRollback("No APK files found for " + str + " in " + repackDir().getAbsolutePath());
        } else {
            this.status.setText("Installing " + str + " (" + list.size() + " APK(s) in one session)…");
            new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda106
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$launchInstallSet$83(str, str2, list);
                }
            }, "control-resedit-install").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    // M2: reconstructed from dex294 bytecode. jadx expanded the
    // try-with-resources Session/streams into catch-Throwable blocks
    // (WARN B:139/B:157/B:179/B:181), duplicated the FAILED tail into
    // unreachable spots, swallowed commit/session errors in catches that
    // left the error string unassigned, and propagated `throws Throwable`
    // into Runnable.run(). Bytecode: one try/catch (Exception) around
    // pre-verify + session write/commit; error is set from the exception
    // and reported once after the try. Session close failure after a
    // successful commit therefore also lands in the error report, as in
    // the dex. The "session created, writing" recordInstall really does
    // come after the write loop, before registerSessionCallback/commit.
    public /* synthetic */ void lambda$launchInstallSet$83(final String str, final String str2, final List list) {
        String error = null;
        try {
            recordInstall(str, str2, "attempt started (" + list.size() + " APKs), pre-verifying");
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getSystemService("device_policy");
            boolean z = devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(getPackageName());
            if (!z && !getPackageManager().canRequestPackageInstalls()) {
                throw new IllegalStateException("Control lacks 'install unknown apps' permission (REQUEST_INSTALL_PACKAGES not granted) — grant it in Settings, or use the helper road");
            }
            HashSet<String> splitNames = new HashSet<>();
            boolean hasBase = false;
            String signer = null;
            for (Object obj : list) {
                File file = (File) obj;
                String[] strArrManifestPackageSplit = manifestPackageSplit(file);
                if (strArrManifestPackageSplit == null) {
                    throw new IllegalStateException("cannot read AndroidManifest.xml in " + file.getName() + " (corrupt/truncated?)");
                }
                if (!str2.equals(strArrManifestPackageSplit[0])) {
                    throw new IllegalStateException(file.getName() + " manifest package is " + strArrManifestPackageSplit[0] + ", expected " + str2);
                }
                if (strArrManifestPackageSplit[1] == null || strArrManifestPackageSplit[1].isEmpty()) {
                    if (hasBase) {
                        throw new IllegalStateException("two base APKs in install set for " + str2 + " (" + file.getName() + ") -- exactly one base plus splits");
                    }
                    hasBase = true;
                } else if (!splitNames.add(strArrManifestPackageSplit[1])) {
                    throw new IllegalStateException("duplicate split " + strArrManifestPackageSplit[1] + " in install set (" + file.getName() + ") -- Android refuses two APKs for one split");
                }
                String strSignerCertFingerprint = ApkRepack.signerCertFingerprint(file);
                if (strSignerCertFingerprint == null) {
                    throw new IllegalStateException(file.getName() + " has no v2 signer");
                }
                if (signer == null) {
                    signer = strSignerCertFingerprint;
                } else if (!signer.equals(strSignerCertFingerprint)) {
                    throw new IllegalStateException(file.getName() + " signer " + shortFp(strSignerCertFingerprint) + " != base signer " + shortFp(signer) + " — Android refuses mixed-signer splits");
                }
            }
            if (!hasBase) {
                throw new IllegalStateException("no base APK in set (only splits) for " + str2);
            }
            StringBuilder sb = new StringBuilder();
            for (Object obj2 : list) {
                File file2 = (File) obj2;
                sb.append(file2.getName()).append(" sha256=").append(sha256(file2).substring(0, 16)).append(StringUtils.SPACE).append(apkDebuggable(file2)[1]).append("; ");
            }
            recordChain("install-set", str + " → " + str2 + " signer=" + shortFp(signer) + " files: " + String.valueOf(sb));
            getSharedPreferences("resedit_chain", 0).edit().putString("expected_signer", signer).putString("expected_kind", str).putString("expected_target", str2).commit();
            final PackageInstaller packageInstaller = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams sessionParams = new PackageInstaller.SessionParams(1);
            sessionParams.setAppPackageName(str2);
            long length = 0;
            for (Object obj3 : list) {
                length += ((File) obj3).length();
            }
            sessionParams.setSize(length);
            if (Build.VERSION.SDK_INT >= 31) {
                sessionParams.setRequireUserAction(z ? 2 : 1);
            }
            try {
                Field declaredField = PackageInstaller.SessionParams.class.getDeclaredField("installFlags");
                declaredField.setAccessible(true);
                declaredField.setInt(sessionParams, declaredField.getInt(sessionParams) | 2 | 128);
            } catch (Exception e) {
            }
            final int iCreateSession = packageInstaller.createSession(sessionParams);
            try (PackageInstaller.Session session = packageInstaller.openSession(iCreateSession)) {
                for (Object obj4 : list) {
                    File file3 = (File) obj4;
                    try (FileInputStream fileInputStream = new FileInputStream(file3);
                         OutputStream outputStreamOpenWrite = session.openWrite(file3.getName(), 0L, file3.length())) {
                        byte[] bArr = new byte[65536];
                        while (true) {
                            int i = fileInputStream.read(bArr);
                            if (i <= 0) {
                                break;
                            }
                            outputStreamOpenWrite.write(bArr, 0, i);
                        }
                        session.fsync(outputStreamOpenWrite);
                    }
                }
                Intent intent = new Intent(this, (Class<?>) RepackInstallReceiver.class);
                intent.putExtra(EXTRA_PKG, this.pkg);
                intent.putExtra(EXTRA_LABEL, this.label);
                intent.putExtra(EXTRA_INSTALL_KIND, str);
                intent.putExtra(EXTRA_INSTALL_TARGET, str2);
                PendingIntent broadcast = PendingIntent.getBroadcast(this, iCreateSession, intent, 167772160);
                recordInstall(str, str2, "session " + iCreateSession + " created, writing " + list.size() + " APKs (deviceOwner=" + z + ")");
                try {
                    packageInstaller.registerSessionCallback(new PackageInstaller.SessionCallback() { // from class: app.control.launcher.ResourceEditorActivity.1
                        @Override // android.content.pm.PackageInstaller.SessionCallback
                        public void onCreated(int i2) {
                        }

                        @Override // android.content.pm.PackageInstaller.SessionCallback
                        public void onBadgingChanged(int i2) {
                        }

                        @Override // android.content.pm.PackageInstaller.SessionCallback
                        public void onActiveChanged(int i2, boolean z3) {
                        }

                        @Override // android.content.pm.PackageInstaller.SessionCallback
                        public void onProgressChanged(int i2, float f) {
                        }

                        @Override // android.content.pm.PackageInstaller.SessionCallback
                        public void onFinished(int i2, boolean z3) {
                            if (i2 == iCreateSession) {
                                ResourceEditorActivity.this.recordInstall(str, str2, "session " + i2 + " finished success=" + z3);
                                try {
                                    packageInstaller.unregisterSessionCallback(this);
                                } catch (Exception e2) {
                                }
                            }
                        }
                    }, new Handler(Looper.getMainLooper()));
                } catch (Exception e2) {
                }
                session.commit(broadcast.getIntentSender());
                recordInstall(str, str2, "session " + iCreateSession + " committed, awaiting Android result" + (z ? " (silent, device owner)" : " (confirm dialog)"));
            }
        } catch (Exception e) {
            error = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        if (error != null) {
            recordInstall(str, str2, "FAILED before/at commit: " + error);
            final String strError = error;
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda81
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$launchInstallSet$82(strError, str, str2, list);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchInstallSet$82(String str, final String str2, final String str3, final List list) {
        if (this.destroyed) {
            return;
        }
        this.status.setText("Install could not start: " + str);
        this.status.setTextColor(Ui.SIGNAL);
        AlertDialog.Builder negativeButton = Ui.dialogBuilder(this).setTitle("Install failed — exact error").setMessage(str2 + " → " + str3 + "\n\n" + str + "\n\nFiles in " + repackDir().getAbsolutePath()).setPositiveButton("Diagnostics", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda35
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$launchInstallSet$79(dialogInterface, i);
            }
        }).setNeutralButton("Helper: pm install-multiple", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda36
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$launchInstallSet$80(list, str2, str3, dialogInterface, i);
            }
        }).setNegativeButton("Close", (DialogInterface.OnClickListener) null);
        if (str.contains("install unknown apps")) {
            negativeButton.setPositiveButton("Grant install permission", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda37
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$launchInstallSet$81(dialogInterface, i);
                }
            });
        }
        negativeButton.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchInstallSet$79(DialogInterface dialogInterface, int i) {
        showDiagnostics();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchInstallSet$80(List list, String str, String str2, DialogInterface dialogInterface, int i) {
        installViaHelper(list, str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$launchInstallSet$81(DialogInterface dialogInterface, int i) {
        try {
            startActivity(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
        }
    }

    private void promptClone() {
        final EditText editTextInput = Ui.input(this, "New package name");
        editTextInput.setText(this.pkg + ".clone");
        editTextInput.setSelection(editTextInput.getText().length());
        Ui.dialogBuilder(this).setTitle("Clone side-by-side").setMessage("Renames the package in the manifest of base + every split (provider authorities and custom permissions renamed too), re-signs all with Control's key, backs up the original, disables the original, then installs the clone alongside.\n\nLimits, plainly: code that hardcodes the old package name (reflection, FileProvider paths, account types, Firebase/Play services config, signature checks) may crash or refuse — the exact install error is shown, and runtime crashes name the missing authority/class. Original stays installed, just disabled; Re-enable original undoes that.").setView(editTextInput).setPositiveButton("Build + install clone", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda135
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$promptClone$84(editTextInput, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$promptClone$84(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (!strTrim.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+")) {
            Toast.makeText(this, "Not a valid package name", 1).show();
        } else if (strTrim.equals(this.pkg)) {
            Toast.makeText(this, "Clone name must differ", 1).show();
        } else {
            buildClone(strTrim);
        }
    }

    private void buildClone(final String str) {
        this.clonePkg = str;
        this.status.setText("Building clone " + str + "…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda39
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$buildClone$88(str);
            }
        }, "control-resedit-clone").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildClone$88(final String str) {
        String str2 = null; // M2: was blank final reassigned in loop+catch; capture copy below
        byte[] bArrEncode;
        boolean z;
        boolean z2;
        byte[] bArrDebuggableManifestBytes;
        InjectedBridge.beforeRepackage(this);
        try {
            File file = new File(this.apkPath);
            ArrayList<File> arrayList = new ArrayList();
            Iterator<String> it = this.splitPaths.iterator();
            while (it.hasNext()) {
                File file2 = new File(it.next());
                if (file2.isFile()) {
                    arrayList.add(file2);
                }
            }
            if (!file.isFile()) {
                throw new IllegalStateException("original APK not found at " + this.apkPath);
            }
            if (isInstalled() && !backupFile().isFile()) {
                ApplicationInfo applicationInfo = getPackageManager().getApplicationInfo(this.pkg, 0);
                copyVerified(new File(applicationInfo.sourceDir), backupFile());
                if (applicationInfo.splitSourceDirs != null) {
                    File file3 = new File(repackDir(), this.pkg + "-original-splits");
                    file3.mkdirs();
                    for (String str3 : applicationInfo.splitSourceDirs) {
                        File file4 = new File(str3);
                        copyVerified(file4, new File(file3, file4.getName()));
                    }
                }
            }
            ApkRepack.SigningKey orCreateSigningKey = ApkRepack.getOrCreateSigningKey();
            File fileRepackDir = repackDir();
            LinkedHashMap linkedHashMap = new LinkedHashMap(this.fileReplacements);
            if (!this.arscEdits.isEmpty()) {
                ArrayList arrayList2 = new ArrayList();
                for (Map.Entry<Integer, Arsc.Value> entry : this.arscEdits.entrySet()) {
                    arrayList2.add(new Arsc.Edit(entry.getKey().intValue(), entry.getValue()));
                }
                linkedHashMap.put("resources.arsc", renameArscPackage(this.arsc.applyEdits(arrayList2), this.pkg, str));
            } else {
                byte[] entryFrom = readEntryFrom(file, "resources.arsc");
                if (entryFrom != null) {
                    linkedHashMap.put("resources.arsc", renameArscPackage(entryFrom, this.pkg, str));
                }
            }
            if (stagedDebuggable()) {
                List<BinXml.Element> listChildElements = this.manifest.root().childElements("application");
                if (!listChildElements.isEmpty()) {
                    listChildElements.get(0).setAndroidAttr("debuggable", Arsc.Value.bool(true));
                }
            }
            if (manifestDirty() || stagedDebuggable()) {
                bArrEncode = this.manifest.encode();
            } else {
                bArrEncode = readEntryFrom(file, "AndroidManifest.xml");
            }
            if (bArrEncode == null) {
                throw new IllegalStateException("no AndroidManifest.xml in base APK");
            }
            linkedHashMap.put("AndroidManifest.xml", renameManifestPackage(bArrEncode, this.pkg, str, this.arsc));
            File file5 = new File(getCacheDir(), this.pkg + "-clone-unsigned.apk");
            File file6 = new File(fileRepackDir, this.pkg + "-clone.apk");
            str2 = null;
            ApkRepack.repackage(file, linkedHashMap, null, file5);
            ApkRepack.signV2(file5, file6, orCreateSigningKey);
            if (stagedDebuggable()) {
                Object[] objArrApkDebuggable = apkDebuggable(file6);
                if (!Boolean.TRUE.equals(objArrApkDebuggable[0])) {
                    throw new IllegalStateException("debuggable=true staged but NOT in clone APK (" + String.valueOf(objArrApkDebuggable[1]) + ")");
                }
            }
            file5.delete();
            ArrayList arrayList3 = new ArrayList();
            arrayList3.add(file6);
            File file7 = new File(fileRepackDir, this.pkg + "-clone-splits");
            deleteApks(file7);
            for (File file8 : arrayList) {
                file7.mkdirs();
                LinkedHashMap linkedHashMap2 = new LinkedHashMap();
                byte[] entryFrom2 = readEntryFrom(file8, "resources.arsc");
                byte[] entryFrom3 = readEntryFrom(file8, "AndroidManifest.xml");
                if (entryFrom3 != null) {
                    byte[] bArrRenameManifestPackage = renameManifestPackage(entryFrom3, this.pkg, str, splitArsc(entryFrom2));
                    if (stagedDebuggable() && (bArrDebuggableManifestBytes = debuggableManifestBytes(bArrRenameManifestPackage)) != null) {
                        bArrRenameManifestPackage = bArrDebuggableManifestBytes;
                    }
                    linkedHashMap2.put("AndroidManifest.xml", bArrRenameManifestPackage);
                }
                if (entryFrom2 != null) {
                    linkedHashMap2.put("resources.arsc", renameArscPackage(entryFrom2, this.pkg, str));
                }
                File file9 = new File(getCacheDir(), "clone-split-unsigned-" + file8.getName());
                File file10 = new File(file7, file8.getName());
                str2 = null;
                ApkRepack.repackage(file8, linkedHashMap2, null, file9);
                ApkRepack.signV2(file9, file10, orCreateSigningKey);
                arrayList3.add(file10);
                file9.delete();
                if (!stagedDebuggable()) {
                    z = true;
                    z2 = false;
                } else if (!manifestHasApplication(file10)) {
                    z = true;
                    z2 = false;
                } else {
                    z2 = false;
                    if (!Boolean.TRUE.equals(apkDebuggable(file10)[0])) {
                        throw new IllegalStateException("debuggable=true staged but NOT in clone split " + file10.getName() + " (" + String.valueOf(apkDebuggable(file10)[1]) + ")");
                    }
                    z = true;
                }
            }
            verifyCloneNoConflicts(str, arrayList3);
        } catch (Throwable e) {
            // 3.333: OOM/Error in auto-convert
            // clone build reported in-window,
            // decompiler stays open.
            str2 = e.getClass().getSimpleName() + ": " + e.getMessage()
                    + " (decompiler stays open; try Swap road or a smaller app)";
        }
        // M2: jadx placed this callback inside the try, leaving the catch assignment
        // and lambda$buildClone$87's error branch dead; moved after catch (original shape)
        final String str2Capture = str2;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda197
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$buildClone$87(str2Capture, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildClone$87(String str, final String str2) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            this.status.setText("Clone build failed: " + str);
            this.status.setTextColor(Ui.SIGNAL);
            Ui.dialogBuilder(this).setTitle("Clone failed — exact error").setMessage(str).setPositiveButton("Diagnostics", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda115
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$buildClone$85(dialogInterface, i);
                }
            }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
        } else {
            this.status.setText("Clone built. Disabling original, then installing " + str2 + "…");
            setOriginalEnabled(false, new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda116
                @Override // java.lang.Runnable
                public final void run() {
                    ResourceEditorActivity.this.lambda$buildClone$86(str2);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildClone$85(DialogInterface dialogInterface, int i) {
        showDiagnostics();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildClone$86(String str) {
        launchInstallSet(cloneSet(str), "clone", str);
    }

    private byte[] readEntryFrom(File file, String str) throws Exception {
        ZipFile zipFile = new ZipFile(file);
        try {
            byte[] entry = readEntry(zipFile, str);
            zipFile.close();
            return entry;
        } catch (Throwable th) {
            try {
                zipFile.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private Arsc splitArsc(byte[] bArr) {
        if (bArr != null) {
            try {
                return Arsc.parse(bArr);
            } catch (Exception e) {
            }
        }
        return this.arsc;
    }

    private String resolveRefString(BinXml.Attr attr, Arsc arsc) {
        if (arsc == null || attr == null) {
            return null;
        }
        if (attr.dataType != 1 && attr.dataType != 7) {
            return null;
        }
        for (Arsc.Entry entry : arsc.find(attr.data)) {
            if ("string".equals(entry.typeName) && !entry.complex) {
                String str = entry.displayValue;
                if (str != null && str.length() >= 2 && str.startsWith("\"") && str.endsWith("\"")) {
                    return str.substring(1, str.length() - 1);
                }
                return str;
            }
        }
        return null;
    }

    private String renamedUnique(String str, String str2, String str3) {
        String strReplace = str.replace(str2, str3);
        if (strReplace.equals(str)) {
            return str + "." + str3.substring(str3.lastIndexOf(46) + 1);
        }
        return strReplace;
    }

    private byte[] renameManifestPackage(byte[] bArr, String str, String str2, Arsc arsc) throws Exception {
        BinXml binXml = BinXml.parse(bArr);
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        collectDefinedPermissions(binXml.root(), str, str2, arsc, linkedHashMap);
        renameElement(binXml.root(), str, str2, true, arsc, linkedHashMap);
        byte[] bArrEncode = binXml.encode();
        BinXml.parse(bArrEncode);
        return bArrEncode;
    }

    private void collectDefinedPermissions(BinXml.Element element, String str, String str2, Arsc arsc, Map<String, String> map) {
        String strResolveRefString;
        if ("permission".equals(element.name) || "permission-group".equals(element.name) || "permission-tree".equals(element.name)) {
            BinXml.Attr attrAndroidAttr = element.androidAttr(FinderChrome.SORT_NAME);
            if (attrAndroidAttr == null) {
                strResolveRefString = null;
            } else if (attrAndroidAttr.dataType == 3) {
                strResolveRefString = attrAndroidAttr.displayValue();
            } else {
                strResolveRefString = resolveRefString(attrAndroidAttr, arsc);
            }
            if (strResolveRefString != null && !strResolveRefString.isEmpty()) {
                map.put(strResolveRefString, renamedUnique(strResolveRefString, str, str2));
            }
        }
        for (Object obj : element.children) {
            if (obj instanceof BinXml.Element) {
                collectDefinedPermissions((BinXml.Element) obj, str, str2, arsc, map);
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:98:0x01c6  */
    private void renameElement(BinXml.Element element, String str, String str2, boolean z, Arsc arsc, Map<String, String> map) {
        String strResolveRefString;
        String strRenamedUnique;
        boolean z2 = "activity".equals(element.name) || "activity-alias".equals(element.name) || "service".equals(element.name) || "receiver".equals(element.name) || "provider".equals(element.name) || "application".equals(element.name);
        for (BinXml.Attr attr : new ArrayList<BinXml.Attr>(element.attrs)) {
            if (attr.dataType != 3) {
                strResolveRefString = resolveRefString(attr, arsc);
            } else {
                strResolveRefString = attr.displayValue();
            }
            if (strResolveRefString != null && !strResolveRefString.isEmpty()) {
                if (z && "package".equals(attr.name)) {
                    strRenamedUnique = str2;
                } else if ("authorities".equals(attr.name)) {
                    StringBuilder sb = new StringBuilder();
                    for (String str3 : strResolveRefString.split(";")) {
                        if (sb.length() > 0) {
                            sb.append(';');
                        }
                        sb.append(renamedUnique(str3.trim(), str, str2));
                    }
                    strRenamedUnique = sb.toString();
                } else if (("permission".equals(element.name) || "permission-group".equals(element.name) || "permission-tree".equals(element.name)) && FinderChrome.SORT_NAME.equals(attr.name)) {
                    if (map.containsKey(strResolveRefString)) {
                        strRenamedUnique = map.get(strResolveRefString);
                    } else {
                        strRenamedUnique = renamedUnique(strResolveRefString, str, str2);
                    }
                } else if (FinderChrome.SORT_NAME.equals(attr.name) && ("uses-permission".equals(element.name) || "uses-permission-sdk-23".equals(element.name) || "uses-permission-sdk-m".equals(element.name))) {
                    if (map.containsKey(strResolveRefString)) {
                        strRenamedUnique = map.get(strResolveRefString);
                    } else if (strResolveRefString.contains(str)) {
                        strRenamedUnique = strResolveRefString.replace(str, str2);
                    } else {
                        strRenamedUnique = null;
                    }
                } else if ("permission".equals(attr.name) || "readPermission".equals(attr.name) || "writePermission".equals(attr.name)) {
                    if (map.containsKey(strResolveRefString)) {
                        strRenamedUnique = map.get(strResolveRefString);
                    } else if (strResolveRefString.contains(str)) {
                        strRenamedUnique = strResolveRefString.replace(str, str2);
                    } else {
                        strRenamedUnique = null;
                    }
                } else if ("taskAffinity".equals(attr.name)) {
                    if (strResolveRefString.contains(str)) {
                        strRenamedUnique = strResolveRefString.replace(str, str2);
                    } else {
                        strRenamedUnique = null;
                    }
                } else if ((!z2 || (!FinderChrome.SORT_NAME.equals(attr.name) && !"targetActivity".equals(attr.name) && !"parentActivityName".equals(attr.name))) && strResolveRefString.contains(str)) {
                    strRenamedUnique = strResolveRefString.replace(str, str2);
                } else {
                    strRenamedUnique = null;
                }
                if (strRenamedUnique != null && !strRenamedUnique.equals(strResolveRefString)) {
                    element.setAttr(attr.nsUri, attr.name, Arsc.Value.string(strRenamedUnique));
                } else if (strRenamedUnique != null && attr.dataType != 3) {
                    element.setAttr(attr.nsUri, attr.name, Arsc.Value.string(strRenamedUnique));
                }
            }
        }
        for (Object obj : element.children) {
            if (obj instanceof BinXml.Element) {
                renameElement((BinXml.Element) obj, str, str2, false, arsc, map);
            }
        }
    }

    private void verifyCloneNoConflicts(String str, List<File> list) throws Exception {
        for (File file : list) {
            byte[] entryFrom = readEntryFrom(file, "AndroidManifest.xml");
            if (entryFrom != null) {
                BinXml binXml = BinXml.parse(entryFrom);
                ArrayList<String[]> arrayList = new ArrayList<>();
                collectDecls(binXml.root(), arrayList);
                for (String[] strArr : arrayList) {
                    if ("authority".equals(strArr[0])) {
                        ProviderInfo providerInfoResolveContentProvider = getPackageManager().resolveContentProvider(strArr[1], 0);
                        if (providerInfoResolveContentProvider != null && !str.equals(providerInfoResolveContentProvider.packageName)) {
                            throw new IllegalStateException("preflight: provider authority " + strArr[1] + " in " + file.getName() + " already belongs to " + providerInfoResolveContentProvider.packageName + " — install would fail with INSTALL_FAILED_CONFLICTING_PROVIDER");
                        }
                    } else {
                        try {
                            PermissionInfo permissionInfo = getPackageManager().getPermissionInfo(strArr[1], 0);
                            if (permissionInfo != null && !str.equals(permissionInfo.packageName)) {
                                throw new IllegalStateException("preflight: permission " + strArr[1] + " in " + file.getName() + " already belongs to " + permissionInfo.packageName + " — install would fail with INSTALL_FAILED_DUPLICATE_PERMISSION");
                            }
                        } catch (PackageManager.NameNotFoundException e) {
                        }
                    }
                }
            }
        }
    }

    private void collectDecls(BinXml.Element element, List<String[]> list) {
        String strAndroidAttrString;
        String strAndroidAttrString2;
        if ("provider".equals(element.name) && (strAndroidAttrString2 = element.androidAttrString("authorities")) != null) {
            for (String str : strAndroidAttrString2.split(";")) {
                if (!str.trim().isEmpty()) {
                    list.add(new String[]{"authority", str.trim()});
                }
            }
        }
        if (("permission".equals(element.name) || "permission-group".equals(element.name) || "permission-tree".equals(element.name)) && (strAndroidAttrString = element.androidAttrString(FinderChrome.SORT_NAME)) != null && !strAndroidAttrString.isEmpty()) {
            list.add(new String[]{"permission", strAndroidAttrString});
        }
        for (Object obj : element.children) {
            if (obj instanceof BinXml.Element) {
                collectDecls((BinXml.Element) obj, list);
            }
        }
    }

    private byte[] renameArscPackage(byte[] bArr, String str, String str2) {
        int i;
        if (bArr == null || str2.length() > 127) {
            return bArr;
        }
        byte[] bArr2 = (byte[]) bArr.clone();
        int i2 = 12;
        while (i2 + 8 <= bArr2.length) {
            int i3 = (bArr2[i2] & 255) | ((bArr2[i2 + 1] & 255) << 8);
            int i4 = (bArr2[i2 + 4] & 255) | ((bArr2[i2 + 5] & 255) << 8) | ((bArr2[i2 + 6] & 255) << 16) | ((bArr2[i2 + 7] & 255) << 24);
            if (i4 < 8 || (i = i2 + i4) > bArr2.length) {
                break;
            }
            if (i3 == 512 && i4 >= 288) {
                StringBuilder sb = new StringBuilder();
                for (int i5 = 0; i5 < 128; i5++) {
                    int i6 = i5 * 2;
                    int i7 = (bArr2[i2 + 12 + i6] & 255) | ((bArr2[(i2 + 13) + i6] & 255) << 8);
                    if (i7 == 0) {
                        break;
                    }
                    sb.append((char) i7);
                }
                if (sb.toString().equals(str)) {
                    int i8 = 0;
                    while (i8 < 128) {
                        char cCharAt = i8 < str2.length() ? str2.charAt(i8) : (char) 0;
                        int i9 = i8 * 2;
                        bArr2[i2 + 12 + i9] = (byte) (cCharAt & 255);
                        bArr2[i2 + 13 + i9] = (byte) ((cCharAt >> '\b') & 255);
                        i8++;
                    }
                }
            }
            i2 = i;
        }
        return bArr2;
    }

    private void setOriginalEnabled(boolean z) {
        setOriginalEnabled(z, null);
    }

    private void setOriginalEnabled(final boolean z, final Runnable runnable) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda93
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$setOriginalEnabled$90(z, runnable);
            }
        }, "control-resedit-enable").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setOriginalEnabled$90(final boolean z, final Runnable runnable) {
        StringBuilder sb = new StringBuilder();
        try {
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) getSystemService("device_policy");
            ComponentName componentNameComponent = AdminControl.component(this);
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(getPackageName())) {
                boolean z2 = true;
                boolean applicationHidden = devicePolicyManager.setApplicationHidden(componentNameComponent, this.pkg, !z);
                String[] packagesSuspended = devicePolicyManager.setPackagesSuspended(componentNameComponent, new String[]{this.pkg}, !z);
                StringBuilder sbAppend = sb.append("device owner: hidden=").append(!z).append(" (").append(applicationHidden).append("), suspended=");
                if (z) {
                    z2 = false;
                }
                sbAppend.append(z2).append(" failed=").append(Arrays.toString(packagesSuspended));
            } else {
                ShellBridgeClient.Response appEnabled = ShellBridgeClient.setAppEnabled(this, this.pkg, z);
                sb.append("bridge pm ").append(z ? "enable" : "disable-user").append(": ").append(appEnabled.ok ? appEnabled.text : appEnabled.error);
            }
        } catch (Exception e) {
            sb.append(e.getClass().getSimpleName()).append(": ").append(e.getMessage());
        }
        final String string = sb.toString();
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda71
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$setOriginalEnabled$89(z, string, runnable);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setOriginalEnabled$89(boolean z, String str, Runnable runnable) {
        if (this.destroyed) {
            return;
        }
        this.status.setText((z ? "Original enabled: " : "Original disabled: ") + str);
        Toast.makeText(this, (z ? "Original enabled" : "Original disabled") + " — " + str, 1).show();
        if (runnable != null) {
            runnable.run();
        }
        render();
    }

    private void showDiagnostics() {
        this.status.setText("Gathering diagnostics…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda72
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$showDiagnostics$92();
            }
        }, "control-resedit-diag").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDiagnostics$92() {
        StringBuilder sb = new StringBuilder();
        sb.append("Package: ").append(this.pkg).append("\nInstalled: ").append(isInstalled()).append(StringUtils.LF).append(InstalledAppTruth.of(this, this.pkg).line(this.pkg)).append("\nStaged debuggable: ").append(stagedDebuggable()).append("\nClone: ").append(this.clonePkg).append(" installed=").append(this.clonePkg != null && isInstalledPkg(this.clonePkg)).append("\nSplit APK: ").append(this.splitApk).append(" (").append(this.splitPaths.size()).append(" splits)").append("\nLast install result: ").append(getSharedPreferences("resedit_install", 0).getString("last", "(none recorded)")).append("\nManual files dir: ").append(repackDir().getAbsolutePath()).append(StringUtils.LF);
        diagSet(sb, "Modified", modifiedSet());
        diagSet(sb, "Backup", backupSet());
        diagSet(sb, "Clone", cloneSet(this.clonePkg));
        sb.append("\nEnd-to-end chain:\n").append(chainText()).append(StringUtils.LF);
        final String string = sb.toString();
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda77
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$showDiagnostics$91(string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showDiagnostics$91(String str) {
        if (!this.destroyed) {
            showText("Install diagnostics", str);
        }
    }

    private boolean isInstalledPkg(String str) {
        try {
            getPackageManager().getApplicationInfo(str, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void diagSet(StringBuilder sb, String str, List<File> list) {
        String str2;
        sb.append(StringUtils.LF).append(str).append(" set (").append(list.size()).append(" APK):\n");
        if (list.isEmpty()) {
            sb.append("  (none on disk)\n");
        }
        for (File file : list) {
            sb.append("  ").append(file.getAbsolutePath()).append("\n    ").append(size(file.length()));
            try {
                PackageInfo packageArchiveInfo = getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), 0);
                String[] strArrManifestPackageSplit = manifestPackageSplit(file);
                StringBuilder sbAppend = sb.append(" pkg=");
                if (packageArchiveInfo != null) {
                    str2 = packageArchiveInfo.packageName + " v" + packageArchiveInfo.versionName + " (" + packageArchiveInfo.getLongVersionCode() + ")";
                } else if (strArrManifestPackageSplit != null) {
                    str2 = strArrManifestPackageSplit[0] + (strArrManifestPackageSplit[1] != null ? " split=" + strArrManifestPackageSplit[1] + " (archive-info null for splits, expected)" : " (manifest)");
                } else {
                    str2 = "UNPARSEABLE (no manifest)";
                }
                sbAppend.append(str2).append(" signer=").append(shortFp(ApkRepack.signerCertFingerprint(file))).append(" sha256=").append(sha256(file).substring(0, 16)).append("…").append("\n    manifest ").append(apkDebuggable(file)[1]);
            } catch (Exception e) {
                sb.append(" error=").append(e.getMessage());
            }
            sb.append(StringUtils.LF);
        }
    }

    private void offerRollback(String str) {
        String str2;
        this.status.setText(str + " Backup kept at " + backupFile().getAbsolutePath());
        this.status.setTextColor(Ui.SIGNAL);
        AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle("Install the original back?");
        String absolutePath = backupFile().getAbsolutePath();
        if (this.splitApk) {
            str2 = "\nSplit APKs beside it in " + this.pkg + "-original-splits — a split app may need those installed together.";
        } else {
            str2 = "";
        }
        title.setMessage(str + "\n\nThe original APK backup is at\n" + absolutePath + str2 + "\nApp data was already lost at uninstall; the backup restores the app, not its data.").setPositiveButton("Reinstall backup", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda159
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$offerRollback$93(dialogInterface, i);
            }
        }).setNeutralButton("Retry modified", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda160
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$offerRollback$94(dialogInterface, i);
            }
        }).setNegativeButton("Later", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda161
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$offerRollback$95(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$offerRollback$93(DialogInterface dialogInterface, int i) {
        launchInstall(backupFile(), REQ_RESTORE_INSTALL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$offerRollback$94(DialogInterface dialogInterface, int i) {
        launchInstall(this.repackedOut, REQ_SWAP_INSTALL);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$offerRollback$95(DialogInterface dialogInterface, int i) {
        render();
    }

    private void confirmRestore() {
        final File fileBackupFile = backupFile();
        if (!fileBackupFile.isFile()) {
            Toast.makeText(this, "No backup found", 0).show();
            return;
        }
        Ui.dialogBuilder(this).setTitle("Restore original?").setMessage("Uninstalls the modified copy (Android asks; its data is lost), then installs the backup:\n" + fileBackupFile.getAbsolutePath()).setPositiveButton("Restore", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda14
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$confirmRestore$96(fileBackupFile, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$confirmRestore$96(File file, DialogInterface dialogInterface, int i) {
        if (!isInstalled()) {
            launchInstall(file, REQ_RESTORE_INSTALL);
            return;
        }
        this.swapIsRestore = true;
        this.repackedOut = file;
        saveSwapState();
        this.swapAwaitingUninstall = true;
        Intent intent = new Intent("android.intent.action.DELETE", Uri.parse("package:" + this.pkg));
        intent.putExtra("android.intent.extra.RETURN_RESULT", true);
        startActivityForResult(intent, REQ_SWAP_UNINSTALL);
    }

    private void installRepacked() {
        launchInstallSet(modifiedSet(), "modified", this.pkg);
    }

    private void shareRepacked() {
        if (this.repackedOut == null || !this.repackedOut.isFile()) {
            return;
        }
        if (modifiedSet().size() > 1) {
            Toast.makeText(this, "Split app: sharing sends only the base APK, which will NOT install alone. The splits are in " + this.pkg + "-modified-splits/ -- send those too and install as a set.", 1).show();
        }
        Uri uriRegister = ApkShareProvider.register(this.repackedOut, this.repackedOut.getName());
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType(SharePayload.APK_MIME);
        intent.putExtra("android.intent.extra.STREAM", uriRegister);
        intent.addFlags(1);
        startActivity(Intent.createChooser(intent, "Share repackaged APK"));
    }

    private void editXmlAsText(final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda179
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$editXmlAsText$99(str);
            }
        }, "control-resedit-xmltext").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editXmlAsText$99(final String str) {
        BinXml binXml = null; // M2: were blank finals assigned in try+catch; capture copies below
        boolean z = false;
        String message = null;
        BinXml binXml2;
        boolean z2 = false;
        try {
            if (str.equals("AndroidManifest.xml") && this.manifest != null) {
                binXml2 = this.manifest;
            } else {
                byte[] entry = this.fileReplacements.get(str);
                if (entry == null) {
                    entry = readEntry(str);
                }
                try {
                    binXml2 = BinXml.parse(entry);
                } catch (Exception e) {
                    z2 = true;
                    binXml2 = null;
                }
            }
            message = null;
            z = z2;
            binXml = binXml2;
        } catch (Exception e2) {
            binXml = null;
            z = false;
            message = e2.getMessage();
        }
        final String messageCapture = message;
        final boolean zCapture = z;
        final BinXml binXmlCapture = binXml;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda158
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$editXmlAsText$98(messageCapture, zCapture, str, binXmlCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editXmlAsText$98(String str, boolean z, final String str2, final BinXml binXml) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            Toast.makeText(this, str, 1).show();
            return;
        }
        if (z) {
            editTextFile(str2);
            return;
        }
        String xml = binXml.toXml();
        final EditText editText = new EditText(this);
        editText.setText(xml);
        editText.setTypeface(Typeface.MONOSPACE);
        editText.setTextSize(12.0f);
        EditorSaveBar.guard(Ui.dialogBuilder(this).setTitle(str2).setMessage("Decoded binary XML. Attribute values and text apply back to the binary file; adding/removing elements here is refused by name (use Activities / attribute editor for structure). Resource references (@…) edit on the Values tab.").setView(EditorSaveBar.wrapXmlEditor(this, editText, str2, binXml, xml)).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda32
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editXmlAsText$97(str2, binXml, editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show(), editText);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editXmlAsText$97(String str, BinXml binXml, EditText editText, DialogInterface dialogInterface, int i) {
        applyXmlTextEdit(str, binXml, editText.getText().toString());
    }

    private void applyXmlTextEdit(final String str, final BinXml binXml, final String str2) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda156
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$applyXmlTextEdit$101(binXml, str2, str);
            }
        }, "control-resedit-xmlapply").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyXmlTextEdit$101(BinXml binXml, String str, final String str2) {
        // M2: jadx nested-try tail assigned blank finals twice and left catch roads
        // uninitialized; restructured to single try/catch, same values on every road:
        // bArr=before-encode, binXml3=reparsed, i=change count, bArr2=after-encode,
        // str3=apply error or "XML did not apply: ..." (downstream ignores rest if str3!=null)
        byte[] bArr = null;
        byte[] bArr2 = null;
        String str3 = null;
        int i = 0;
        BinXml binXml3 = null;
        try {
            bArr = binXml.encode();
            binXml3 = BinXml.parse(bArr);
            DocumentBuilderFactory documentBuilderFactoryNewInstance = DocumentBuilderFactory.newInstance();
            documentBuilderFactoryNewInstance.setNamespaceAware(true);
            try {
                documentBuilderFactoryNewInstance.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            } catch (Exception e2) {
            }
            Document document = documentBuilderFactoryNewInstance.newDocumentBuilder().parse(new ByteArrayInputStream(str.getBytes(StandardCharsets.UTF_8)));
            int[] iArr = {0};
            String strApplyXmlNode = applyXmlNode(binXml3.root(), document.getDocumentElement(), iArr);
            if (strApplyXmlNode != null) {
                str3 = strApplyXmlNode;
            } else {
                i = iArr[0];
                bArr2 = binXml3.encode();
                BinXml.parse(bArr2);
            }
        } catch (Exception e) {
            str3 = "XML did not apply: " + e.getMessage();
        }
        final String str3Capture = str3;
        final int iCapture = i;
        final BinXml binXml3Capture = binXml3;
        final byte[] bArrCapture = bArr;
        final byte[] bArr2Capture = bArr2;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda40
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$applyXmlTextEdit$100(str3Capture, iCapture, str2, binXml3Capture, bArrCapture, bArr2Capture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$applyXmlTextEdit$100(String str, int i, String str2, BinXml binXml, byte[] bArr, byte[] bArr2) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            Ui.dialogBuilder(this).setTitle("Not applied").setMessage(str + "\n\nNothing was changed.").setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
            return;
        }
        if (i == 0) {
            Toast.makeText(this, "No changes detected", 1).show();
            return;
        }
        if (str2.equals("AndroidManifest.xml")) {
            this.manifest = binXml;
            recordManifest("Edit manifest XML text", "decoded XML", i + " attribute/text change(s)", bArr);
        } else {
            recordFileChange(str2, bArr2, "Edit XML " + str2, "decoded XML", i + " attribute/text change(s)");
        }
        this.status.setText("XML applied ✓ " + i + " change(s) in " + str2 + " — repackage to ship it.");
        render();
    }

    private String applyXmlNode(BinXml.Element element, Element element2, int[] iArr) {
        BinXml.Text text;
        String localName = element2.getLocalName() != null ? element2.getLocalName() : element2.getNodeName();
        if (!element.name.equals(localName)) {
            return "Element <" + element.name + "> became <" + localName + "> — structure changes are not applied from text mode.";
        }
        HashSet hashSet = new HashSet();
        NamedNodeMap attributes = element2.getAttributes();
        int i = 0;
        while (true) {
            if (i < attributes.getLength()) {
                Attr attr = (Attr) attributes.item(i);
                String localName2 = attr.getLocalName() != null ? attr.getLocalName() : attr.getNodeName();
                if (!localName2.startsWith("xmlns") && !"xmlns".equals(attr.getPrefix())) {
                    String namespaceURI = attr.getNamespaceURI();
                    String str = (namespaceURI == null || !namespaceURI.isEmpty()) ? namespaceURI : null;
                    hashSet.add((str != null ? str : "") + "|" + localName2);
                    BinXml.Attr attr2 = element.attr(str, localName2);
                    String value = attr.getValue();
                    if (attr2 == null) {
                        element.setAttr(str, localName2, guessValue(value));
                        iArr[0] = iArr[0] + 1;
                    } else if (value.equals(attr2.displayValue())) {
                        continue;
                    } else {
                        if (attr2.dataType != 3 && !Arsc.isEditableType(attr2.dataType)) {
                            return "Attribute " + localName2 + " on <" + element.name + "> is a " + Arsc.typeName(attr2.dataType) + " (" + attr2.displayValue() + ") — edit the resource on the Values tab instead.";
                        }
                        Arsc.ParseResult userValue = Arsc.parseUserValue(attr2.dataType, value);
                        if (!userValue.ok()) {
                            return "Attribute " + localName2 + " on <" + element.name + ">: " + userValue.error;
                        }
                        element.setAttr(str, localName2, userValue.value);
                        iArr[0] = iArr[0] + 1;
                    }
                }
                i++;
            } else {
                for (int size = element.attrs.size() - 1; size >= 0; size--) {
                    BinXml.Attr attr3 = element.attrs.get(size);
                    if (!hashSet.contains((attr3.nsUri == null ? "" : attr3.nsUri) + "|" + attr3.name)) {
                        element.removeAttr(attr3.nsUri, attr3.name);
                        iArr[0] = iArr[0] + 1;
                    }
                }
                List<BinXml.Element> listChildElements = element.childElements();
                ArrayList arrayList = new ArrayList();
                StringBuilder sb = new StringBuilder();
                NodeList childNodes = element2.getChildNodes();
                for (int i2 = 0; i2 < childNodes.getLength(); i2++) {
                    Node nodeItem = childNodes.item(i2);
                    if (nodeItem.getNodeType() == 1) {
                        arrayList.add((Element) nodeItem);
                    } else if (nodeItem.getNodeType() == 3 || nodeItem.getNodeType() == 4) {
                        sb.append(nodeItem.getNodeValue());
                    }
                }
                if (listChildElements.size() != arrayList.size()) {
                    return "<" + element.name + "> has " + listChildElements.size() + " child element(s), edited text has " + arrayList.size() + " — adding/removing elements is not applied from text mode.";
                }
                String strTrim = sb.toString().trim();
                Iterator<Object> it = element.children.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        text = null;
                        break;
                    }
                    Object next = it.next();
                    if (next instanceof BinXml.Text) {
                        text = (BinXml.Text) next;
                        if (!text.text.trim().isEmpty()) {
                            break;
                        }
                    }
                }
                if (text != null) {
                    if (!strTrim.equals(text.text.trim())) {
                        text.text = strTrim;
                        iArr[0] = iArr[0] + 1;
                    }
                } else if (!strTrim.isEmpty() && listChildElements.isEmpty()) {
                    BinXml.Text text2 = new BinXml.Text(strTrim, 0);
                    text2.parent = element;
                    element.children.add(text2);
                    iArr[0] = iArr[0] + 1;
                }
                for (int i3 = 0; i3 < listChildElements.size(); i3++) {
                    String strApplyXmlNode = applyXmlNode(listChildElements.get(i3), (Element) arrayList.get(i3), iArr);
                    if (strApplyXmlNode != null) {
                        return strApplyXmlNode;
                    }
                }
                return null;
            }
        }
    }

    private Arsc.Value guessValue(String str) {
        if ("true".equals(str) || "false".equals(str)) {
            return Arsc.Value.bool(Boolean.parseBoolean(str));
        }
        try {
            return Arsc.Value.intDec(Integer.parseInt(str.trim()));
        } catch (Exception e) {
            return Arsc.Value.string(str);
        }
    }

    private void openSoEditor(final String str) {
        this.soEntry = str;
        this.soElf = null;
        this.soError = null;
        this.mode = "so";
        render();
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda180
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$openSoEditor$103(str);
            }
        }, "control-resedit-so").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openSoEditor$103(String str) {
        String message;
        ElfSo elfSo = null;
        try {
            byte[] entry = this.fileReplacements.get(str);
            if (entry == null) {
                entry = readEntry(str);
            }
            elfSo = ElfSo.parse(entry);
            message = null;
        } catch (Exception e) {
            message = e.getMessage();
        }
        final ElfSo elfSoCapture = elfSo; // M2: capture copies (both reassigned in try/catch)
        final String messageCapture = message;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda131
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$openSoEditor$102(elfSoCapture, messageCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openSoEditor$102(ElfSo elfSo, String str) {
        if (this.destroyed) {
            return;
        }
        this.soElf = elfSo;
        this.soError = str;
        if ("so".equals(this.mode)) {
            render();
        }
    }

    private void renderSo() {
        if (this.soEntry == null) {
            this.status.setText("Pick a .so file on the Files tab.");
            return;
        }
        if (this.soError != null) {
            this.status.setText(this.soEntry + ": " + this.soError);
            this.status.setTextColor(Ui.SIGNAL);
            return;
        }
        if (this.soElf == null) {
            this.status.setText("Reading " + this.soEntry + "…");
            return;
        }
        this.status.setText(".so · " + this.soEntry + " · " + size(this.soElf.bytes.length) + " · " + this.changes.size() + " change(s)");
        cell(this.soEntry, this.soElf.machineName() + " · " + this.soElf.typeName() + " · " + (this.soElf.is64 ? "ELF64" : "ELF32") + " · " + (this.soElf.littleEndian ? "little-endian" : "big-endian") + "\nSame-length patches only: longer text would break headers/relocations and is refused. A patched library can crash the app or trip its integrity checks. Patches ship via Repackage (stored page-aligned, re-signed).");
        if (!this.soElf.sections.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (ElfSo.Section section : this.soElf.sections) {
                if (section.size != 0) {
                    sb.append(section.name).append("  @0x").append(Long.toHexString(section.offset)).append("  ").append(size(section.size)).append('\n');
                }
            }
            LinearLayout linearLayoutCell = cell("Sections", this.soElf.sections.size() + " sections · tap to view");
            final String string = sb.toString();
            linearLayoutCell.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda85
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderSo$104(string, view);
                }
            });
        }
        Button button = Ui.button(this, "Hex patch at offset…", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda86
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderSo$105(view);
            }
        });
        this.listBox.addView(button, Ui.wrap(0, 8, 0, 0, this));
        Button button2 = Ui.button(this, "Hex dump…", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda87
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderSo$106(view);
            }
        });
        this.listBox.addView(button2, Ui.wrap(0, 6, 0, 0, this));
        String strQuery = query();
        List<ElfSo.FoundString> listStrings = this.soElf.strings(strQuery, DeviceMeterReads.CPU_SAMPLE_DELAY_MS);
        cell("Strings", listStrings.size() + " shown" + (strQuery.isEmpty() ? " (search box filters)" : " matching \"" + strQuery + "\"") + " · tap a string to replace it same-or-shorter");
        for (final ElfSo.FoundString foundString : listStrings) {
            cell(foundString.text.length() > 120 ? foundString.text.substring(0, Voicemail.MAX_SECONDS) + "…" : foundString.text, "@0x" + Integer.toHexString(foundString.offset) + " · " + foundString.byteLength + " bytes" + (foundString.utf16 ? " · UTF-16LE" : "")).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda88
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderSo$107(foundString, view);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSo$104(String str, View view) {
        showText(this.soEntry + " sections", str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSo$105(View view) {
        soHexPatchDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSo$106(View view) {
        soHexDumpDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderSo$107(ElfSo.FoundString foundString, View view) {
        soStringDialog(foundString);
    }

    private void soApplyPatch(byte[] bArr, String str, String str2, String str3) {
        recordFileChange(this.soEntry, bArr, str, str2, str3);
        try {
            this.soElf = ElfSo.parse(bArr);
        } catch (Exception e) {
            this.soError = e.getMessage();
        }
        this.status.setText("Patched ✓ " + str + " — repackage to ship it.");
        render();
    }

    private void soStringDialog(final ElfSo.FoundString foundString) {
        final EditText editText = new EditText(this);
        editText.setText(foundString.text);
        editText.setTypeface(Typeface.MONOSPACE);
        Ui.dialogBuilder(this).setTitle("@0x" + Integer.toHexString(foundString.offset)).setMessage("Same-or-shorter only (slot is " + foundString.byteLength + " bytes" + (foundString.utf16 ? ", UTF-16LE" : "") + "); shorter is NUL-padded.").setView(editText).setPositiveButton("Patch", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda173
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$soStringDialog$108(foundString, editText, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$soStringDialog$108(ElfSo.FoundString foundString, EditText editText, DialogInterface dialogInterface, int i) {
        try {
            soApplyPatch(this.soElf.patchString(foundString, editText.getText().toString()), this.soEntry + " string @0x" + Integer.toHexString(foundString.offset), foundString.text, editText.getText().toString());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), 1).show();
        }
    }

    private void soHexPatchDialog() {
        LinearLayout linearLayoutColumn = Ui.column(this);
        final EditText editTextInput = Ui.input(this, "Offset (hex 0x… or decimal)");
        final EditText editTextInput2 = Ui.input(this, "Hex bytes, e.g. 1f 20 03 d5");
        linearLayoutColumn.addView(editTextInput);
        linearLayoutColumn.addView(editTextInput2, Ui.wrap(0, 6, 0, 0, this));
        Ui.dialogBuilder(this).setTitle("Hex patch · " + this.soEntry).setMessage("Writes raw bytes at the offset. Code patches can crash the app; the original stays in the backup set.").setView(linearLayoutColumn).setPositiveButton("Patch", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda126
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$soHexPatchDialog$109(editTextInput, editTextInput2, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$soHexPatchDialog$109(EditText editText, EditText editText2, DialogInterface dialogInterface, int i) {
        int i2;
        int i3;
        try {
            String strTrim = editText.getText().toString().trim();
            if (strTrim.toLowerCase(Locale.US).startsWith("0x")) {
                i2 = Integer.parseInt(strTrim.substring(2), 16);
            } else {
                i2 = Integer.parseInt(strTrim);
            }
            byte[] hex = ElfSo.parseHex(editText2.getText().toString());
            StringBuilder sb = new StringBuilder();
            for (int i4 = 0; i4 < hex.length && (i3 = i2 + i4) < this.soElf.bytes.length; i4++) {
                sb.append(String.format(Locale.US, "%02x ", Byte.valueOf(this.soElf.bytes[i3])));
            }
            soApplyPatch(this.soElf.patchHex(i2, hex), this.soEntry + " hex @0x" + Integer.toHexString(i2), sb.toString().trim(), editText2.getText().toString().trim());
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), 1).show();
        }
    }

    private void soHexDumpDialog() {
        final EditText editTextInput = Ui.input(this, "Offset (hex 0x… or decimal)");
        editTextInput.setText("0");
        Ui.dialogBuilder(this).setTitle("Hex dump · " + this.soEntry).setView(editTextInput).setPositiveButton("Show", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda177
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$soHexDumpDialog$110(editTextInput, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$soHexDumpDialog$110(EditText editText, DialogInterface dialogInterface, int i) {
        int i2;
        try {
            String strTrim = editText.getText().toString().trim();
            if (strTrim.toLowerCase(Locale.US).startsWith("0x")) {
                i2 = Integer.parseInt(strTrim.substring(2), 16);
            } else {
                i2 = Integer.parseInt(strTrim);
            }
            showText(this.soEntry + " @0x" + Integer.toHexString(i2), this.soElf.hexDump(i2, 512));
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), 1).show();
        }
    }

    private String resolveClass(String str) {
        if (str == null) {
            return null;
        }
        if (str.startsWith(".")) {
            return this.pkg + str;
        }
        if (!str.contains(".")) {
            return this.pkg + "." + str;
        }
        return str;
    }

    private void renderDebug() {
        String str;
        String str2;
        String str3;
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        TextView textView = this.status;
        String str4 = this.pkg;
        if (installedAppTruthOf.installed) {
            str = installedAppTruthOf.debuggable ? "debuggable ✓" : "release — run-as locked";
        } else {
            str = "not installed";
        }
        textView.setText("Debug · " + str4 + " · " + str);
        cell(("all".equals(this.debugSection) ? "Debug menu · " : "Debug › " + this.debugSection + " · ") + this.label, installedAppTruthOf.line(this.pkg) + "\nFile being edited: " + manifestDebuggableDesc() + "." + (installedAppTruthOf.debuggable ? "" : "\n\nStart-as-app, private files and run-as process view need a debuggable installed copy. Manifest bypass/enable and live component toggles work either way."));
        if (!installedAppTruthOf.debuggable) {
            Button button = Ui.button(this, "Make debuggable + receiver", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda42
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$111(view);
                }
            });
            this.listBox.addView(button, Ui.wrap(0, 6, 0, 0, this));
        }
        if (debugSectionShow("processes")) {
            if (this.debugProcLoading) {
                str3 = "Reading process state…";
            } else if (this.debugProcText == null) {
                str3 = "Tap Refresh for a process snapshot (bridge ps + dumpsys, run-as ps when debuggable).";
            } else {
                str3 = this.debugProcText;
            }
            cell("Processes", str3);
            LinearLayout linearLayoutRow = Ui.row(this);
            Button buttonSmallButton = Ui.smallButton(this, "Refresh processes");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda53
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$112(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
            Button buttonSmallButton2 = Ui.smallButton(this, "Force-stop app");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda55
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$115(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton2);
            this.listBox.addView(linearLayoutRow, Ui.wrap(0, 6, 0, 0, this));
            if (this.debugProcText == null && !this.debugProcLoading) {
                refreshDebugProcesses();
            }
        }
        if (debugSectionShow(AppInspectorActivity.MODE_FILES)) {
            cell("Modify app files", "Private data as the app itself (run-as), or the APK's own entries (XML, .so, values) staged for repackage.");
            LinearLayout linearLayoutRow2 = Ui.row(this);
            Button buttonSmallButton3 = Ui.smallButton(this, "Private files");
            buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda56
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$116(view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton3);
            Button buttonSmallButton4 = Ui.smallButton(this, "databases/");
            buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda57
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$117(view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton4);
            Button buttonSmallButton5 = Ui.smallButton(this, "shared_prefs/");
            buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda58
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$118(view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton5);
            this.listBox.addView(linearLayoutRow2, Ui.wrap(0, 6, 0, 0, this));
            LinearLayout linearLayoutRow3 = Ui.row(this);
            Button buttonSmallButton6 = Ui.smallButton(this, "APK files / XML / .so");
            buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda59
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$119(view);
                }
            });
            linearLayoutRow3.addView(buttonSmallButton6);
            Button buttonSmallButton7 = Ui.smallButton(this, "Values");
            buttonSmallButton7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda60
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$120(view);
                }
            });
            linearLayoutRow3.addView(buttonSmallButton7);
            Button buttonSmallButton8 = Ui.smallButton(this, "Run command as app…");
            buttonSmallButton8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda61
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$121(view);
                }
            });
            linearLayoutRow3.addView(buttonSmallButton8);
            this.listBox.addView(linearLayoutRow3, Ui.wrap(0, 6, 0, 0, this));
        }
        String strQuery = query();
        if (debugSectionShow("database")) {
            cell("Database editor", "Browse tables/rows, edit cells, run SQL on an editable copy; backup before write, then write back as the app (run-as).");
            LinearLayout linearLayoutRow4 = Ui.row(this);
            Button buttonSmallButton9 = Ui.smallButton(this, "Edit a database…");
            buttonSmallButton9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda62
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$122(view);
                }
            });
            linearLayoutRow4.addView(buttonSmallButton9);
            Button buttonSmallButton10 = Ui.smallButton(this, "Live-edit a file…");
            buttonSmallButton10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda43
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$123(view);
                }
            });
            linearLayoutRow4.addView(buttonSmallButton10);
            this.listBox.addView(linearLayoutRow4, Ui.wrap(0, 6, 0, 0, this));
        }
        if (debugSectionShow("network")) {
            if (this.debugNetLoading) {
                str2 = "Reading traffic counters and socket tables…";
            } else if (this.debugNetText == null) {
                str2 = "Per-uid byte counters, NetworkStats (usage access), and live sockets from /proc/net filtered to this app's uid. HTTPS payloads are not visible here — see the CA note in the snapshot.";
            } else {
                str2 = this.debugNetText;
            }
            cell("Network watch", str2);
            LinearLayout linearLayoutRow5 = Ui.row(this);
            Button buttonSmallButton11 = Ui.smallButton(this, "Network snapshot");
            buttonSmallButton11.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda44
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$124(view);
                }
            });
            linearLayoutRow5.addView(buttonSmallButton11);
            Button buttonSmallButton12 = Ui.smallButton(this, this.debugNetWatching ? "Stop watch" : "Watch rates (2s)");
            buttonSmallButton12.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda45
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$125(view);
                }
            });
            linearLayoutRow5.addView(buttonSmallButton12);
            Button buttonSmallButton13 = Ui.smallButton(this, "Add CA automatically");
            buttonSmallButton13.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda46
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$126(view);
                }
            });
            linearLayoutRow5.addView(buttonSmallButton13);
            Button buttonSmallButton14 = Ui.smallButton(this, "Export CA+key…");
            buttonSmallButton14.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda47
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$127(view);
                }
            });
            linearLayoutRow5.addView(buttonSmallButton14);
            this.listBox.addView(linearLayoutRow5, Ui.wrap(0, 6, 0, 0, this));
            cell("Monitoring CA", NetworkCa.statusLine(this) + "\nGenerated on-device, private key stays in Control's private storage. As device owner Control installs it silently; without device owner Android requires your confirmation + screen lock. Debuggable apps trust user CAs; release/API24+ apps do not; pinning refuses it. It only reads HTTPS with a MITM proxy signing with this CA.");
        }
        if (debugSectionShow("tracing")) {
            cell("Method tracing", "Shell road: am profile start/stop (helper/Shizuku). Android allows it only while the app runs and only for debuggable or profileable apps. Debug.startMethodTracing is in-process only — no road injects it into another app without root/instrumentation. Trace lands in Download/Control Repack (<pkg>.trace, open in Android Studio profiler / dmtracedump).");
            LinearLayout linearLayoutRow6 = Ui.row(this);
            Button buttonSmallButton15 = Ui.smallButton(this, "Start tracing");
            buttonSmallButton15.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda48
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$128(view);
                }
            });
            linearLayoutRow6.addView(buttonSmallButton15);
            Button buttonSmallButton16 = Ui.smallButton(this, "Stop + pull trace");
            buttonSmallButton16.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda49
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderDebug$129(view);
                }
            });
            linearLayoutRow6.addView(buttonSmallButton16);
            this.listBox.addView(linearLayoutRow6, Ui.wrap(0, 6, 0, 0, this));
        }
        if (debugSectionShow("components")) {
            if (this.manifest == null) {
                cell("Components", "No binary AndroidManifest.xml parsed.");
                return;
            }
            List<BinXml.Element> listActivities = this.manifest.activities();
            cell("Activities · " + listActivities.size(), "Tap: start as app (run-as), start all roads, bypass/reroute entry, enable/disable (manifest staged or live).");
            Iterator<BinXml.Element> it = listActivities.iterator();
            while (true) {
                if (!it.hasNext()) {
                    break;
                }
                final BinXml.Element next = it.next();
                String strAndroidAttrString = next.androidAttrString(FinderChrome.SORT_NAME);
                final String str5 = strAndroidAttrString != null ? strAndroidAttrString : "(unnamed)";
                if (strQuery.isEmpty() || str5.toLowerCase(Locale.US).contains(strQuery)) {
                    cell((isLauncher(next) ? "★ " : "") + str5, next.name + " · " + attrSummary(next)).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda50
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ResourceEditorActivity.this.lambda$renderDebug$130(next, str5, view);
                        }
                    });
                }
            }
            List<BinXml.Element> listManifestServices = manifestServices();
            cell("Services · " + listManifestServices.size(), "Tap: start/stop as app (run-as am), bypass/reroute intent-filters, enable/disable (manifest staged or live).");
            for (final BinXml.Element element : listManifestServices) {
                String strAndroidAttrString2Raw = element.androidAttrString(FinderChrome.SORT_NAME);
                final String strAndroidAttrString2 = strAndroidAttrString2Raw == null ? "(unnamed)" : strAndroidAttrString2Raw; // M2: final for capture
                if (strQuery.isEmpty() || strAndroidAttrString2.toLowerCase(Locale.US).contains(strQuery)) {
                    cell(strAndroidAttrString2, "service · " + attrSummary(element)).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda51
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ResourceEditorActivity.this.lambda$renderDebug$131(element, strAndroidAttrString2, view);
                        }
                    });
                }
            }
            List<BinXml.Element> listManifestComponents = manifestComponents("receiver");
            cell("Receivers · " + listManifestComponents.size(), "Component control: enable/disable live (shell) or staged in manifest, edit exported.");
            for (final BinXml.Element element2 : listManifestComponents) {
                String strAndroidAttrString3Raw = element2.androidAttrString(FinderChrome.SORT_NAME);
                final String strAndroidAttrString3 = strAndroidAttrString3Raw == null ? "(unnamed)" : strAndroidAttrString3Raw; // M2: final for capture
                if (strQuery.isEmpty() || strAndroidAttrString3.toLowerCase(Locale.US).contains(strQuery)) {
                    cell(strAndroidAttrString3, "receiver · " + attrSummary(element2)).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda52
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ResourceEditorActivity.this.lambda$renderDebug$132(element2, strAndroidAttrString3, view);
                        }
                    });
                }
            }
            List<BinXml.Element> listManifestComponents2 = manifestComponents("provider");
            cell("Providers · " + listManifestComponents2.size(), "Component control: enable/disable live (shell) or staged in manifest, edit exported. Disabling a provider other apps query can crash them — exact outcome shown.");
            for (final BinXml.Element element3 : listManifestComponents2) {
                String strAndroidAttrString4Raw = element3.androidAttrString(FinderChrome.SORT_NAME);
                final String strAndroidAttrString4 = strAndroidAttrString4Raw == null ? "(unnamed)" : strAndroidAttrString4Raw; // M2: final for capture
                if (strQuery.isEmpty() || strAndroidAttrString4.toLowerCase(Locale.US).contains(strQuery)) {
                    String strAndroidAttrString5 = element3.androidAttrString("authorities");
                    cell(strAndroidAttrString4, "provider · " + attrSummary(element3) + (strAndroidAttrString5 != null ? "\nauthorities=" + strAndroidAttrString5 : "")).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda54
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ResourceEditorActivity.this.lambda$renderDebug$133(element3, strAndroidAttrString4, view);
                        }
                    });
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$111(View view) {
        convertToDebuggable();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$112(View view) {
        refreshDebugProcesses();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$115(View view) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda174
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$renderDebug$114();
            }
        }, "control-debug-forcestop").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$114() {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result resultForceStop = PrivilegedHelperClient.forceStop(this.pkg);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda119
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$renderDebug$113(resultForceStop);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$113(PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        Toast.makeText(this, result.message, 1).show();
        refreshDebugProcesses();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$116(View view) {
        this.liveEditBrowser = false;
        this.mode = "runas";
        runAsList(this.runAsDir);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$117(View view) {
        this.liveEditBrowser = false;
        this.mode = "runas";
        runAsList(AppInspectorActivity.MODE_DATABASES);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$118(View view) {
        this.liveEditBrowser = false;
        this.mode = "runas";
        runAsList("shared_prefs");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$119(View view) {
        this.mode = AppInspectorActivity.MODE_FILES;
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$120(View view) {
        this.mode = "values";
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$121(View view) {
        runAsExecDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$122(View view) {
        databasePicker();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$123(View view) {
        liveEditBrowser();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$124(View view) {
        refreshDebugNetwork();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$125(View view) {
        toggleNetWatch();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$126(View view) {
        addCaAutomatically();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$127(View view) {
        exportCaBundle();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$128(View view) {
        amProfile(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$129(View view) {
        amProfile(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$130(BinXml.Element element, String str, View view) {
        activityMenu(element, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$131(BinXml.Element element, String str, View view) {
        serviceMenu(element, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$132(BinXml.Element element, String str, View view) {
        componentMenu(element, str, "receiver");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderDebug$133(BinXml.Element element, String str, View view) {
        componentMenu(element, str, "provider");
    }

    private List<BinXml.Element> manifestComponents(String str) {
        ArrayList arrayList = new ArrayList();
        if (this.manifest == null || this.manifest.root() == null) {
            return arrayList;
        }
        Iterator<BinXml.Element> it = this.manifest.root().childElements("application").iterator();
        while (it.hasNext()) {
            arrayList.addAll(it.next().childElements(str));
        }
        return arrayList;
    }

    private void componentMenu(final BinXml.Element element, final String str, String str2) {
        Ui.dialogBuilder(this).setTitle(str2 + " · " + str).setMessage(attrSummary(element) + StringUtils.LF + InstalledAppTruth.of(this, this.pkg).line(this.pkg)).setItems(new String[]{"Disable now (live, shell)", "Enable now (live, shell)", "Disable in manifest (staged, repackage)", "Enable in manifest (staged, repackage)", "Edit exported/enabled (staged)"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda102
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$componentMenu$134(str, element, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$componentMenu$134(String str, BinXml.Element element, DialogInterface dialogInterface, int i) {
        switch (i) {
            case 0:
                setComponentEnabledLive(str, false);
                break;
            case 1:
                setComponentEnabledLive(str, true);
                break;
            case 2:
                setEnabled(element, str, false);
                break;
            case 3:
                setEnabled(element, str, true);
                break;
            case 4:
                editServiceAttrs(element, str);
                break;
        }
    }

    private void databasePicker() {
        this.status.setText("Listing databases/ via run-as…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda96
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$databasePicker$137();
            }
        }, "control-debug-dblist").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$databasePicker$137() {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result resultRunAsList = PrivilegedHelperClient.runAsList(this.pkg, AppInspectorActivity.MODE_DATABASES);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda141
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$databasePicker$136(resultRunAsList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$databasePicker$136(PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        if (!result.ok) {
            showText("Databases", InstalledAppTruth.of(this, this.pkg).line(this.pkg) + "\n\n" + result.message);
            render();
            return;
        }
        final ArrayList arrayList = new ArrayList();
        for (String str : result.message.split(StringUtils.LF)) {
            String[] lsLine = parseLsLine(str);
            if (lsLine != null) {
                String str2 = lsLine[1];
                if (!lsLine[0].startsWith("d") && !str2.endsWith("-wal") && !str2.endsWith("-shm") && !str2.endsWith("-journal")) {
                    arrayList.add(str2);
                }
            }
        }
        if (arrayList.isEmpty()) {
            showText("Databases", "No database files in " + this.pkg + "/databases/.\n\n" + result.message);
            render();
            return;
        }
        Ui.dialogBuilder(this).setTitle("Edit database · " + this.pkg).setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda104
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$databasePicker$135(arrayList, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$databasePicker$135(List list, DialogInterface dialogInterface, int i) {
        openDatabaseEditor((String) list.get(i));
    }

    private void openDatabaseEditor(String str) {
        final String str2 = "databases/" + str;
        this.status.setText("Copying " + str2 + " out via run-as…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda181
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$openDatabaseEditor$139(str2);
            }
        }, "control-debug-dbopen").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openDatabaseEditor$139(final String str) {
        final PrivilegedHelperClient.Result resultRunAsRead = PrivilegedHelperClient.runAsRead(this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda129
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$openDatabaseEditor$138(resultRunAsRead, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$openDatabaseEditor$138(PrivilegedHelperClient.Result result, String str) {
        if (this.destroyed) {
            return;
        }
        if (!result.ok) {
            showText("Database copy-out", result.message);
            render();
            return;
        }
        Intent intent = new Intent(this, (Class<?>) DatabaseViewerActivity.class);
        intent.putExtra(DatabaseViewerActivity.EXTRA_PATH, result.message.trim());
        intent.putExtra(DatabaseViewerActivity.EXTRA_PKG, this.pkg);
        intent.putExtra(DatabaseViewerActivity.EXTRA_REL, str);
        startActivity(intent);
        render();
    }

    private void liveEditBrowser() {
        this.liveEditBrowser = true;
        this.mode = "runas";
        runAsList(this.runAsDir == null ? "." : this.runAsDir);
    }

    private void liveEditPathPrompt() {
        final EditText editTextInput = Ui.input(this, "e.g. shared_prefs/settings.xml");
        Ui.dialogBuilder(this).setTitle("Live-edit private file · " + this.pkg).setMessage(InstalledAppTruth.of(this, this.pkg).line(this.pkg) + "\n\nPath inside the app's private data. Write-back replaces it as the app; previous copy kept in Download/Control Repack. Some apps cache prefs in memory and overwrite on exit — force-stop after writing if the change reverts.").setView(editTextInput).setPositiveButton("Open editor", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda136
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$liveEditPathPrompt$140(editTextInput, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$liveEditPathPrompt$140(EditText editText, DialogInterface dialogInterface, int i) {
        String strTrim = editText.getText().toString().trim();
        if (!strTrim.isEmpty()) {
            runAsEditFile(strTrim);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:89:0x015f  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private boolean liveEditable(String str) {
        byte b;
        String lowerCase = str.toLowerCase(Locale.US);
        int iLastIndexOf = lowerCase.lastIndexOf(46);
        if (iLastIndexOf < 0) {
            return true;
        }
        String strSubstring = lowerCase.substring(iLastIndexOf + 1);
        switch (strSubstring.hashCode()) {
            case -926053069:
                if (!strSubstring.equals("properties")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 3401:
                if (!strSubstring.equals("js")) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case 3433:
                if (!strSubstring.equals("kt")) {
                    b = -1;
                } else {
                    b = 17;
                }
                break;
            case 3479:
                if (!strSubstring.equals("md")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case 3593:
                if (!strSubstring.equals("py")) {
                    b = -1;
                } else {
                    b = 18;
                }
                break;
            case 3669:
                if (!strSubstring.equals("sh")) {
                    b = -1;
                } else {
                    b = 19;
                }
                break;
            case 3711:
                if (!strSubstring.equals("ts")) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 97292:
                if (!strSubstring.equals("bak")) {
                    b = -1;
                } else {
                    b = 26;
                }
                break;
            case 98404:
                if (!strSubstring.equals("cfg")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 98819:
                if (!strSubstring.equals("css")) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 98822:
                if (!strSubstring.equals("csv")) {
                    b = -1;
                } else {
                    b = 23;
                }
                break;
            case 103649:
                if (!strSubstring.equals("htm")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 104420:
                if (!strSubstring.equals("ini")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 107332:
                if (!strSubstring.equals("log")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case 115159:
                if (!strSubstring.equals("tsv")) {
                    b = -1;
                } else {
                    b = 24;
                }
                break;
            case 115312:
                if (!strSubstring.equals("txt")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 118807:
                if (!strSubstring.equals("xml")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 119768:
                if (!strSubstring.equals("yml")) {
                    b = -1;
                } else {
                    b = 21;
                }
                break;
            case 3059492:
                if (!strSubstring.equals("conf")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 3213227:
                if (!strSubstring.equals("html")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case 3254818:
                if (!strSubstring.equals("java")) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case 3271912:
                if (!strSubstring.equals("json")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case 3449699:
                if (!strSubstring.equals("prop")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 3556653:
                if (!strSubstring.equals("text")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 3565914:
                if (!strSubstring.equals("toml")) {
                    b = -1;
                } else {
                    b = 22;
                }
                break;
            case 3701415:
                if (!strSubstring.equals("yaml")) {
                    b = -1;
                } else {
                    b = 20;
                }
                break;
            case 106930864:
                if (!strSubstring.equals("prefs")) {
                    b = -1;
                } else {
                    b = 25;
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
            case 8:
            case 9:
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
                return true;
            default:
                return false;
        }
    }

    private boolean liveDatabase(String str) {
        String lowerCase = str.toLowerCase(Locale.US);
        return lowerCase.endsWith(".db") || lowerCase.endsWith(".sqlite") || lowerCase.endsWith(".sqlite3");
    }

    private void amProfile(final boolean z) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$amProfile$142(z);
            }
        }, "control-debug-profile").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$amProfile$142(final boolean z) {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result resultAmProfile = PrivilegedHelperClient.amProfile(this.pkg, z);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$amProfile$141(z, resultAmProfile);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$amProfile$141(boolean z, PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        showText(z ? "Method tracing started" : "Method tracing stopped", InstalledAppTruth.of(this, this.pkg).line(this.pkg) + "\n\n" + result.message);
    }

    private void toggleNetWatch() {
        this.debugNetWatching = !this.debugNetWatching;
        this.debugNetLastRx = -1L;
        this.debugNetLastTx = -1L;
        if (this.debugNetWatching) {
            this.debugNetHandler.post(this.netWatchTick);
        } else {
            this.debugNetHandler.removeCallbacks(this.netWatchTick);
        }
        render();
    }

    private void addCaAutomatically() {
        this.status.setText("Generating/installing monitoring CA…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda94
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$addCaAutomatically$146();
            }
        }, "control-ca-add").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addCaAutomatically$146() {
        final NetworkCa.AddResult addResultAddAutomatically = NetworkCa.addAutomatically(this);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda144
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$addCaAutomatically$145(addResultAddAutomatically);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addCaAutomatically$145(final NetworkCa.AddResult addResult) {
        String str;
        if (this.destroyed) {
            return;
        }
        this.status.setText(addResult.message);
        AlertDialog.Builder builderDialogBuilder = Ui.dialogBuilder(this);
        if (addResult.installed) {
            str = "CA installed ✓";
        } else {
            str = "Monitoring CA";
        }
        builderDialogBuilder.setTitle(str).setMessage(addResult.message).setPositiveButton(addResult.needsUserConfirm ? "Open system install" : "OK", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda82
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$addCaAutomatically$143(addResult, dialogInterface, i);
            }
        }).setNegativeButton("Close", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda83
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$addCaAutomatically$144(dialogInterface, i);
            }
        }).show();
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addCaAutomatically$143(NetworkCa.AddResult addResult, DialogInterface dialogInterface, int i) {
        if (addResult.needsUserConfirm) {
            try {
                startActivity(NetworkCa.installIntent(this));
                return;
            } catch (Exception e) {
                Toast.makeText(this, e.getMessage(), 1).show();
                return;
            }
        }
        render();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addCaAutomatically$144(DialogInterface dialogInterface, int i) {
        render();
    }

    private void exportCaBundle() {
        Ui.dialogBuilder(this).setTitle("Export CA + private key?").setMessage("Writes cert+key PEM to Download/Control Repack for a MITM proxy (mitmproxy --certs). Anyone with that file can sign certificates this phone trusts — treat it like a password, delete it after use.").setPositiveButton("Export bundle", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda117
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$exportCaBundle$149(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$exportCaBundle$149(DialogInterface dialogInterface, int i) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda187
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$exportCaBundle$148();
            }
        }, "control-ca-export").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$exportCaBundle$148() {
        String str = null; // M2: was blank final assigned in try+catch; capture copy below
        try {
            NetworkCa.ensureGenerated(this);
            str = "Bundle: " + NetworkCa.exportBundlePem(this).getAbsolutePath();
        } catch (Exception e) {
            str = "Export failed: " + e.getMessage();
        }
        final String strCapture = str;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda111
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$exportCaBundle$147(strCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$exportCaBundle$147(String str) {
        if (!this.destroyed) {
            this.status.setText(str);
            Toast.makeText(this, str, 1).show();
        }
    }

    private void refreshDebugNetwork() {
        if (this.debugNetLoading) {
            return;
        }
        this.debugNetLoading = true;
        render();
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda113
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$refreshDebugNetwork$151();
            }
        }, "control-debug-network").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshDebugNetwork$151() {
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        StringBuilder sb = new StringBuilder();
        sb.append(installedAppTruthOf.line(this.pkg));
        long uidRxBytes = TrafficStats.getUidRxBytes(installedAppTruthOf.uid);
        long uidTxBytes = TrafficStats.getUidTxBytes(installedAppTruthOf.uid);
        sb.append("\n\n— TrafficStats uid ").append(installedAppTruthOf.uid).append(" (since boot) —\nrx ").append(uidRxBytes < 0 ? "UNSUPPORTED" : size(uidRxBytes)).append(" · tx ").append(uidTxBytes >= 0 ? size(uidTxBytes) : "UNSUPPORTED");
        sb.append("\n\n— NetworkStats last hour —\n").append(networkStatsSummary(installedAppTruthOf.uid));
        sb.append("\n\n— Live sockets (/proc/net, uid ").append(installedAppTruthOf.uid).append(") —\n");
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        PrivilegedHelperClient.Result resultProcNet = PrivilegedHelperClient.procNet();
        if (resultProcNet.ok) {
            String procNet = parseProcNet(resultProcNet.message, installedAppTruthOf.uid);
            if (procNet.isEmpty()) {
                procNet = "(no socket rows for this uid — app idle, or hidepid hides other uids from shell on this build)";
            }
            sb.append(procNet);
        } else {
            sb.append("REFUSED — ").append(resultProcNet.message);
        }
        sb.append("\n\n— HTTPS / CA trust (exact limits) —\n").append("Payloads are TLS-encrypted; counters and socket endpoints above are all Android exposes without interception. To read HTTPS you need a MITM proxy (e.g. mitmproxy on a PC, phone Wi-Fi proxy or VPN) plus its CA installed as a user CA (Add CA automatically above generates + installs Control's CA; Export CA+key gives the proxy its signing bundle). Trust: debuggable apps trust user CAs by default, so this road opens once the debuggable copy is installed — unless its networkSecurityConfig overrides trust anchors or it pins certificates (pinning refuses the MITM CA outright; no setting bypasses it). Release apps targeting API 24+ do not trust user CAs at all. Control's DNS VPN sees DNS names only, never payloads.");
        final String string = sb.toString();
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$refreshDebugNetwork$150(string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshDebugNetwork$150(String str) {
        if (this.destroyed) {
            return;
        }
        this.debugNetLoading = false;
        this.debugNetText = str;
        if ("debug".equals(this.mode)) {
            render();
        }
    }

    private String networkStatsSummary(int i) {
        try {
            NetworkStatsManager networkStatsManager = (NetworkStatsManager) getSystemService("netstats");
            if (networkStatsManager == null) {
                return "NetworkStatsManager unavailable.";
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            long j = jCurrentTimeMillis - 3600000;
            int[] iArr = {1, 0};
            long txBytes = 0;
            long rxBytes = 0;
            for (int i2 = 0; i2 < 2; i2++) {
                long j2 = txBytes;
                long j3 = rxBytes;
                NetworkStats networkStatsQueryDetailsForUid = networkStatsManager.queryDetailsForUid(iArr[i2], null, j, jCurrentTimeMillis, i);
                try {
                    NetworkStats.Bucket bucket = new NetworkStats.Bucket();
                    txBytes = j2;
                    rxBytes = j3;
                    while (networkStatsQueryDetailsForUid.hasNextBucket()) {
                        networkStatsQueryDetailsForUid.getNextBucket(bucket);
                        rxBytes += bucket.getRxBytes();
                        txBytes += bucket.getTxBytes();
                    }
                    if (networkStatsQueryDetailsForUid != null) {
                        networkStatsQueryDetailsForUid.close();
                    }
                } catch (Throwable th) {
                    if (networkStatsQueryDetailsForUid == null) {
                        throw th;
                    }
                    try {
                        networkStatsQueryDetailsForUid.close();
                        throw th;
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                        throw th;
                    }
                }
            }
            return "rx " + size(rxBytes) + " · tx " + size(txBytes) + " (Wi-Fi + mobile)";
        } catch (SecurityException e) {
            return "REFUSED — " + e.getMessage() + " (grant Usage access to Control in Settings → Special app access).";
        } catch (Exception e2) {
            return "Failed — " + e2.getClass().getSimpleName() + ": " + e2.getMessage();
        }
    }

    private static String parseProcNet(String str, int i) {
        StringBuilder sb = new StringBuilder();
        String strSubstring = "?";
        int i2 = 0;
        for (String str2 : str.split(StringUtils.LF)) {
            String strTrim = str2.trim();
            if (strTrim.startsWith("==")) {
                strSubstring = strTrim.substring(2);
            } else {
                String[] strArrSplit = strTrim.split("\\s+");
                if (strArrSplit.length >= 10 && strArrSplit[0].endsWith(":")) {
                    try {
                        if (Integer.parseInt(strArrSplit[7]) == i) {
                            i2++;
                            if (i2 <= 60) {
                                sb.append(strSubstring).append(' ').append(decodeProcAddr(strArrSplit[1])).append(" → ").append(decodeProcAddr(strArrSplit[2])).append(' ').append(tcpState(strArrSplit[3])).append(StringUtils.LF);
                            } else {
                                sb.append("… (truncated)\n");
                                break;
                            }
                        } else {
                            continue;
                        }
                    } catch (Exception e) {
                    }
                }
            }
        }
        return sb.toString().trim();
    }

    private static String decodeProcAddr(String str) {
        int iLastIndexOf = str.lastIndexOf(58);
        if (iLastIndexOf < 0) {
            return str;
        }
        String strSubstring = str.substring(0, iLastIndexOf);
        try {
            int i = Integer.parseInt(str.substring(iLastIndexOf + 1), 16);
            if (strSubstring.length() == 8) {
                try {
                    long j = Long.parseLong(strSubstring, 16);
                    return (j & 255) + "." + ((j >> 8) & 255) + "." + ((j >> 16) & 255) + "." + ((j >> 24) & 255) + ":" + i;
                } catch (Exception e) {
                    return str;
                }
            }
            return "[" + strSubstring.toLowerCase(Locale.US) + "]:" + i;
        } catch (Exception e2) {
            return str;
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:38:0x0081  */
    private static String tcpState(String str) {
        byte b;
        String upperCase = str.toUpperCase(Locale.US);
        switch (upperCase.hashCode()) {
            case 1537:
                if (!upperCase.equals("01")) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 1538:
                if (!upperCase.equals("02")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case 1539:
                if (!upperCase.equals("03")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 1540:
                if (!upperCase.equals("04")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 1541:
                if (!upperCase.equals("05")) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 1542:
                if (!upperCase.equals("06")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 1543:
                if (!upperCase.equals("07")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 1544:
                if (!upperCase.equals("08")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 1545:
                if (!upperCase.equals("09")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 1546:
            case 1547:
            case 1548:
            case 1549:
            case 1550:
            case 1551:
            case 1552:
            default:
                b = -1;
                break;
            case 1553:
                if (!upperCase.equals("0A")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case 1554:
                if (!upperCase.equals("0B")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
        }
        switch (b) {
            case 0:
                return "ESTABLISHED";
            case 1:
                return "SYN_SENT";
            case 2:
                return "SYN_RECV";
            case 3:
                return "FIN_WAIT1";
            case 4:
                return "FIN_WAIT2";
            case 5:
                return "TIME_WAIT";
            case 6:
                return "CLOSE";
            case 7:
                return "CLOSE_WAIT";
            case 8:
                return "LAST_ACK";
            case 9:
                return "LISTEN";
            case 10:
                return "CLOSING";
            default:
                return "state " + str;
        }
    }

    private List<BinXml.Element> manifestServices() {
        ArrayList arrayList = new ArrayList();
        if (this.manifest == null || this.manifest.root() == null) {
            return arrayList;
        }
        Iterator<BinXml.Element> it = this.manifest.root().childElements("application").iterator();
        while (it.hasNext()) {
            arrayList.addAll(it.next().childElements("service"));
        }
        return arrayList;
    }

    private void serviceMenu(final BinXml.Element element, final String str) {
        Ui.dialogBuilder(this).setTitle(str).setMessage(attrSummary(element) + StringUtils.LF + InstalledAppTruth.of(this, this.pkg).line(this.pkg)).setItems(new String[]{"Start service as app (run-as am startservice)", "Stop service as app (run-as am stopservice)", "Bypass: reroute intent-filters to another service…", "Disable in manifest (staged, repackage)", "Enable in manifest (staged, repackage)", "Disable now (live, shell)", "Enable now (live, shell)", "Edit exported/enabled (staged)"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda134
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$serviceMenu$152(str, element, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$serviceMenu$152(String str, BinXml.Element element, DialogInterface dialogInterface, int i) {
        switch (i) {
            case 0:
                serviceAsApp(str, true);
                break;
            case 1:
                serviceAsApp(str, false);
                break;
            case 2:
                bypassServiceMenu(element, str);
                break;
            case 3:
                setEnabled(element, str, false);
                break;
            case 4:
                setEnabled(element, str, true);
                break;
            case 5:
                setComponentEnabledLive(str, false);
                break;
            case 6:
                setComponentEnabledLive(str, true);
                break;
            case 7:
                editServiceAttrs(element, str);
                break;
        }
    }

    private void editServiceAttrs(final BinXml.Element element, final String str) {
        Ui.dialogBuilder(this).setTitle("Edit attribute · " + str).setItems(new String[]{"exported", "enabled"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda105
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$editServiceAttrs$153(element, str, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$editServiceAttrs$153(BinXml.Element element, String str, DialogInterface dialogInterface, int i) {
        editOneAttr(element, str, i == 0 ? "exported" : "enabled");
    }

    private void bypassServiceMenu(final BinXml.Element element, final String str) {
        String strAndroidAttrString;
        final ArrayList arrayList = new ArrayList();
        final ArrayList arrayList2 = new ArrayList();
        for (BinXml.Element element2 : manifestServices()) {
            if (element2 != element && (strAndroidAttrString = element2.androidAttrString(FinderChrome.SORT_NAME)) != null) {
                arrayList.add(element2);
                arrayList2.add(strAndroidAttrString);
            }
        }
        if (arrayList.isEmpty()) {
            Toast.makeText(this, "No other service to route to — disable this one instead.", 1).show();
        } else {
            Ui.dialogBuilder(this).setTitle("Bypass " + str).setMessage("Move all its intent-filters to the chosen service and disable this one (staged; repackage + install to apply, or Disable now for the live toggle).").setItems((CharSequence[]) arrayList2.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda103
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ResourceEditorActivity.this.lambda$bypassServiceMenu$154(arrayList, element, str, arrayList2, dialogInterface, i);
                }
            }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$bypassServiceMenu$154(List list, BinXml.Element element, String str, List list2, DialogInterface dialogInterface, int i) {
        BinXml.Element element2 = (BinXml.Element) list.get(i);
        byte[] bArrManifestSnapshot = manifestSnapshot();
        ArrayList<BinXml.Element> arrayList = new ArrayList(element.childElements("intent-filter"));
        for (BinXml.Element element3 : arrayList) {
            element.removeChild(element3);
            element3.parent = element2;
            element2.children.add(element3);
        }
        element.setAndroidAttr("enabled", Arsc.Value.bool(false));
        element2.setAndroidAttr("enabled", Arsc.Value.bool(true));
        recordManifest("Bypass service " + str + " → " + ((String) list2.get(i)), str + " (" + arrayList.size() + " filter(s))", ((String) list2.get(i)) + "; " + str + " disabled", bArrManifestSnapshot);
        render();
    }

    private void startActivityAsApp(String str) {
        final String strResolveClass = resolveClass(str);
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda165
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$startActivityAsApp$156(strResolveClass);
            }
        }, "control-debug-runas-act").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityAsApp$156(final String str) {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result resultStartActivityRunAs = PrivilegedHelperClient.startActivityRunAs(this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda182
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$startActivityAsApp$155(str, resultStartActivityRunAs);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityAsApp$155(String str, PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        showText("Start as app · " + str, InstalledAppTruth.of(this, this.pkg).line(this.pkg) + "\n\n" + result.message);
    }

    private void startActivityAllRoads(String str) {
        final String strResolveClass = resolveClass(str);
        this.status.setText("Trying every launch road for " + strResolveClass + "…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda84
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$startActivityAllRoads$158(strResolveClass);
            }
        }, "control-debug-launch").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityAllRoads$158(final String str) {
        final ShellBridgeClient.Response responseLaunchActivity = BridgeControl.launchActivity(this, BridgeControl.ORIGIN_UI, this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$startActivityAllRoads$157(str, responseLaunchActivity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startActivityAllRoads$157(String str, ShellBridgeClient.Response response) {
        if (this.destroyed) {
            return;
        }
        showText("Launch roads · " + str, response.ok ? response.text : response.error);
        render();
    }

    private void serviceAsApp(String str, boolean z) {
        final String str2 = (z ? "am startservice" : "am stopservice") + " -n " + this.pkg + SharePayload.PAGE_PATH + resolveClass(str);
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$serviceAsApp$160(str2);
            }
        }, "control-debug-service").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$serviceAsApp$160(final String str) {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result resultRunAsExec = PrivilegedHelperClient.runAsExec(this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda168
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$serviceAsApp$159(str, resultRunAsExec);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$serviceAsApp$159(String str, PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        showText(str, InstalledAppTruth.of(this, this.pkg).line(this.pkg) + "\n\n" + result.message);
    }

    private void setComponentEnabledLive(String str, final boolean z) {
        final String strResolveClass = resolveClass(str);
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda142
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$setComponentEnabledLive$162(strResolveClass, z);
            }
        }, "control-debug-component").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponentEnabledLive$162(final String str, final boolean z) {
        if (!PrivilegedHelperClient.isRunning()) {
            PrivilegedHelperClient.start(this);
        }
        final PrivilegedHelperClient.Result componentEnabled = PrivilegedHelperClient.setComponentEnabled(this.pkg, str, z);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda121
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$setComponentEnabledLive$161(z, str, componentEnabled);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setComponentEnabledLive$161(boolean z, String str, PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        Toast.makeText(this, (z ? "Enable " : "Disable ") + str + ": " + result.message, 1).show();
    }

    private void refreshDebugProcesses() {
        if (this.debugProcLoading) {
            return;
        }
        this.debugProcLoading = true;
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda73
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$refreshDebugProcesses$164();
            }
        }, "control-debug-processes").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r1v0, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r1v1 */
    /* JADX WARN: Type inference failed for: r1v10, types: [boolean] */
    /* JADX WARN: Unsupported multi-entry loop pattern (BACK_EDGE: B:13:0x0053 -> B:35:0x0061). Please report as a decompilation issue!!! */
    public /* synthetic */ void lambda$refreshDebugProcesses$164() {
        String str;
        var r1 = ") —\n";
        StringBuilder sb = new StringBuilder();
        sb.append(InstalledAppTruth.of(this, this.pkg).line(this.pkg));
        try {
            ShellBridgeClient.Response responseProcesses = ShellBridgeClient.processes(this);
            sb.append("\n\n— bridge ps -A (").append(this.pkg).append(") —\n");
            if (responseProcesses.ok) {
                String strFilterLines = filterLines(responseProcesses.text, this.pkg, 40);
                if (strFilterLines.isEmpty()) {
                    strFilterLines = "(no process line — app not running)";
                }
                sb.append(strFilterLines);
                str = r1;
            } else {
                sb.append("REFUSED — ").append(responseProcesses.error);
                str = r1;
            }
        } catch (Exception e) {
            sb.append("\nps failed: ").append(e.getMessage());
            str = r1;
        }
        try {
            ShellBridgeClient.Response responseProcessesDetail = ShellBridgeClient.processesDetail(this);
            sb.append("\n\n— dumpsys activity processes (").append(this.pkg).append(str);
            if (responseProcessesDetail.ok) {
                String strFilterLines2 = filterLines(responseProcessesDetail.text, this.pkg, 60);
                if (strFilterLines2.isEmpty()) {
                    strFilterLines2 = "(no dumpsys record — app not running)";
                }
                sb.append(strFilterLines2);
            } else {
                sb.append("REFUSED — ").append(responseProcessesDetail.error);
            }
        } catch (Exception e2) {
            sb.append("\ndumpsys failed: ").append(e2.getMessage());
        }
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        sb.append("\n\n— run-as ps —\n");
        if (installedAppTruthOf.debuggable) {
            if (!PrivilegedHelperClient.isRunning()) {
                PrivilegedHelperClient.start(this);
            }
            sb.append(PrivilegedHelperClient.runAsExec(this.pkg, "id; ps -A 2>/dev/null | grep -F " + this.pkg).message);
        } else {
            sb.append("locked — installed copy is not debuggable (FLAG_DEBUGGABLE=false).");
        }
        final String string = sb.toString();
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda167
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$refreshDebugProcesses$163(string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshDebugProcesses$163(String str) {
        if (this.destroyed) {
            return;
        }
        this.debugProcLoading = false;
        this.debugProcText = str;
        if ("debug".equals(this.mode)) {
            render();
        }
    }

    private static String filterLines(String str, String str2, int i) {
        if (str == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i2 = 0;
        for (String str3 : str.split(StringUtils.LF)) {
            if (str3.contains(str2)) {
                if (i2 < i) {
                    sb.append(str3.trim()).append(StringUtils.LF);
                    i2++;
                } else {
                    sb.append("… (truncated)\n");
                    break;
                }
            }
        }
        return sb.toString().trim();
    }

    private void renderRunAs() {
        String str;
        String str2;
        String str3;
        InstalledAppTruth installedAppTruthOf = InstalledAppTruth.of(this, this.pkg);
        boolean z = installedAppTruthOf.installed;
        boolean z2 = installedAppTruthOf.debuggable;
        TextView textView = this.status;
        String str4 = this.liveEditBrowser ? "Live-edit · " : "Run-as · ";
        String str5 = this.pkg;
        if (z) {
            str = z2 ? "debuggable ✓" : "release build — run-as will refuse";
        } else {
            str = "not installed";
        }
        textView.setText(str4 + str5 + " · " + str);
        cell((this.liveEditBrowser ? "Live-edit a file · " : "Run-as · ") + this.label, "Private data of the installed copy, as the app itself (Android's run-as door, debuggable apps only). Read files out, edit and write them back, run commands, start non-exported activities.\n\n" + installedAppTruthOf.line(this.pkg) + "\nFile being edited: " + manifestDebuggableDesc() + "." + (this.liveEditBrowser ? "\n\nBrowse the app's private files below — ✎ files tap straight into the editor, ▦ databases open the database editor, folders navigate. Current folder: " + this.runAsDir : "") + (z2 ? "" : "\n\nThis copy is not debuggable: Activities → Make debuggable + repackage, install the modified copy, then run-as unlocks."));
        LinearLayout linearLayoutRow = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "List " + this.runAsDir);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRunAs$165(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        if (!".".equals(this.runAsDir)) {
            Button buttonSmallButton2 = Ui.smallButton(this, "Up");
            buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda21
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRunAs$166(view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton2);
        }
        Button buttonSmallButton3 = Ui.smallButton(this, "databases/");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda22
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRunAs$167(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton3);
        Button buttonSmallButton4 = Ui.smallButton(this, "shared_prefs/");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda23
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRunAs$168(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton4);
        char c = 0;
        this.listBox.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton5 = Ui.smallButton(this, "Run command as app…");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda24
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRunAs$169(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton5);
        Button buttonSmallButton6 = Ui.smallButton(this, "Start activity (run-as)…");
        buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda25
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ResourceEditorActivity.this.lambda$renderRunAs$170(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton6);
        if (this.liveEditBrowser) {
            Button buttonSmallButton7 = Ui.smallButton(this, "Type a path…");
            buttonSmallButton7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda26
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRunAs$171(view);
                }
            });
            linearLayoutRow2.addView(buttonSmallButton7);
        }
        this.listBox.addView(linearLayoutRow2, Ui.wrap(0, 6, 0, 0, this));
        if (this.runAsLoading) {
            cell("Working…", "Talking to the helper (run-as " + this.pkg + ")");
            return;
        }
        if (this.runAsError != null) {
            cell("Run-as refused / failed", this.runAsError).setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda27
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ResourceEditorActivity.this.lambda$renderRunAs$172(view);
                }
            });
            return;
        }
        if (this.runAsListing == null) {
            cell("Nothing listed yet", "Tap List to browse " + this.pkg + "'s private data.");
            return;
        }
        String[] strArrSplit = this.runAsListing.split(StringUtils.LF);
        int length = strArrSplit.length;
        int i = 0;
        boolean z3 = false;
        while (i < length) {
            String[] lsLine = parseLsLine(strArrSplit[i]);
            if (lsLine != null) {
                String str6 = lsLine[c];
                final String str7 = lsLine[1];
                String str8 = lsLine[2];
                if (!str7.equals(".") && !str7.equals("..")) {
                    boolean zStartsWith = str6.startsWith("d");
                    final String str9 = ".".equals(this.runAsDir) ? str7 : this.runAsDir + SharePayload.PAGE_PATH + str7;
                    if (zStartsWith) {
                        str2 = "📁 ";
                    } else if (this.liveEditBrowser && liveDatabase(str7)) {
                        str2 = "▦ ";
                    } else {
                        str2 = (this.liveEditBrowser && liveEditable(str7)) ? "✎ " : "";
                    }
                    if (!this.liveEditBrowser || zStartsWith) {
                        str3 = "";
                    } else if (liveDatabase(str7)) {
                        str3 = " · tap: database editor";
                    } else if (liveEditable(str7)) {
                        str3 = " · tap: edit live";
                    } else {
                        str3 = " · tap: copy out / delete";
                    }
                    LinearLayout linearLayoutCell = cell(str2 + str7, str6 + " · " + str8 + str3);
                    if (zStartsWith) {
                        linearLayoutCell.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda28
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                ResourceEditorActivity.this.lambda$renderRunAs$173(str9, view);
                            }
                        });
                    } else if (this.liveEditBrowser && liveDatabase(str7) && AppInspectorActivity.MODE_DATABASES.equals(this.runAsDir)) {
                        linearLayoutCell.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda29
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                ResourceEditorActivity.this.lambda$renderRunAs$174(str7, view);
                            }
                        });
                    } else if (!this.liveEditBrowser || !liveEditable(str7) || liveDatabase(str7)) {
                        linearLayoutCell.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda20
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                ResourceEditorActivity.this.lambda$renderRunAs$176(str9, str7, view);
                            }
                        });
                    } else {
                        linearLayoutCell.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda19
                            @Override // android.view.View.OnClickListener
                            public final void onClick(View view) {
                                ResourceEditorActivity.this.lambda$renderRunAs$175(str9, view);
                            }
                        });
                    }
                    z3 = true;
                }
            }
            i++;
            c = 0;
        }
        if (!z3) {
            cell("Empty folder", this.runAsDir + " has no entries the app can see.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$165(View view) {
        runAsList(this.runAsDir);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$166(View view) {
        int iLastIndexOf = this.runAsDir.lastIndexOf(47);
        runAsList(iLastIndexOf > 0 ? this.runAsDir.substring(0, iLastIndexOf) : ".");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$167(View view) {
        runAsList(AppInspectorActivity.MODE_DATABASES);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$168(View view) {
        runAsList("shared_prefs");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$169(View view) {
        runAsExecDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$170(View view) {
        runAsActivityDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$171(View view) {
        liveEditPathPrompt();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$172(View view) {
        showText("Run-as", this.runAsError);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$173(String str, View view) {
        runAsList(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$174(String str, View view) {
        openDatabaseEditor(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$175(String str, View view) {
        runAsEditFile(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderRunAs$176(String str, String str2, View view) {
        runAsFileMenu(str, str2);
    }

    private String[] parseLsLine(String str) {
        if (str == null) {
            return null;
        }
        String strTrim = str.trim();
        if (strTrim.length() < 10 || strTrim.startsWith("total")) {
            return null;
        }
        String[] strArrSplit = strTrim.split("\\s+", 8);
        if (strArrSplit.length < 8) {
            return null;
        }
        String str2 = strArrSplit[0];
        if (str2.length() < 10) {
            return null;
        }
        String strSubstring = strArrSplit[7];
        int iIndexOf = strSubstring.indexOf(" -> ");
        if (iIndexOf > 0) {
            strSubstring = strSubstring.substring(0, iIndexOf);
        }
        return new String[]{str2, strSubstring, strArrSplit[4] + " bytes · " + strArrSplit[5] + StringUtils.SPACE + strArrSplit[6]};
    }

    private void runAsList(final String str) {
        this.runAsDir = str;
        this.runAsLoading = true;
        this.runAsError = null;
        render();
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda70
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsList$178(str);
            }
        }, "control-resedit-runas-list").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsList$178(String str) {
        final PrivilegedHelperClient.Result resultRunAsList = PrivilegedHelperClient.runAsList(this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsList$177(resultRunAsList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsList$177(PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        this.runAsLoading = false;
        if (result.ok) {
            this.runAsListing = result.message;
            this.runAsError = null;
        } else {
            this.runAsListing = null;
            this.runAsError = result.message;
        }
        if ("runas".equals(this.mode)) {
            render();
        }
    }

    private void runAsFileMenu(final String str, final String str2) {
        Ui.dialogBuilder(this).setTitle(str).setItems(new String[]{"View / edit as text (write back as app)", "Copy out to Download/Control Repack", "Delete (as app)"}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda6
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsFileMenu$179(str, str2, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsFileMenu$179(String str, String str2, DialogInterface dialogInterface, int i) {
        if (i != 0) {
            if (i != 1) {
                runAsDelete(str);
                return;
            } else {
                runAsCopyOut(str, str2);
                return;
            }
        }
        runAsEditFile(str);
    }

    private void runAsEditFile(final String str) {
        this.status.setText("Reading " + str + " via run-as…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsEditFile$183(str);
            }
        }, "control-resedit-runas-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsEditFile$183(final String str) {
        String str2 = null; // M2: was blank final assigned in branch+try+catch; capture copies below
        PrivilegedHelperClient.Result resultRunAsRead = PrivilegedHelperClient.runAsRead(this.pkg, str);
        String str3 = null;
        if (!resultRunAsRead.ok) {
            str2 = null;
            str3 = resultRunAsRead.message;
        } else {
            try {
                byte[] all = readAll(new FileInputStream(new File(resultRunAsRead.message.trim())), 2097152);
                for (int i = 0; i < Math.min(all.length, 8192); i++) {
                    if (all[i] == 0) {
                        throw new Exception("binary file (NUL bytes) — text editing would corrupt it; use Copy out, or the database editor for .db files");
                    }
                }
                str2 = new String(all, StandardCharsets.UTF_8);
            } catch (Exception e) {
                str2 = null;
                str3 = "Read copy failed: " + e.getMessage() + " (over 2 MB or binary — use Copy out)";
            }
        }
        final String str3Capture = str3;
        final String str2Capture = str2;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda198
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsEditFile$182(str3Capture, str2Capture, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsEditFile$182(String str, final String str2, final String str3) {
        if (this.destroyed) {
            return;
        }
        if (str != null) {
            Ui.dialogBuilder(this).setTitle("Run-as read failed").setMessage(str).setPositiveButton("OK", (DialogInterface.OnClickListener) null).show();
            render();
            return;
        }
        final EditText editText = new EditText(this);
        editText.setText(str2);
        editText.setTypeface(Typeface.MONOSPACE);
        editText.setTextSize(12.0f);
        highlightEditor(editText, str3);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(editText);
        Ui.dialogBuilder(this).setTitle(str3).setMessage("Writing back replaces the app's private file as the app itself. The current copy is kept in Download/Control Repack first.").setView(scrollView).setPositiveButton("Write back", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda162
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsEditFile$180(str3, editText, str2, dialogInterface, i);
            }
        }).setNeutralButton("Reload (live)", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda163
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsEditFile$181(str3, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsEditFile$180(String str, EditText editText, String str2, DialogInterface dialogInterface, int i) {
        runAsWriteBack(str, editText.getText().toString(), str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsEditFile$181(String str, DialogInterface dialogInterface, int i) {
        runAsEditFile(str);
    }

    private void runAsWriteBack(final String str, final String str2, final String str3) {
        this.status.setText("Writing " + str + " via run-as…");
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda90
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsWriteBack$186(str, str3, str2);
            }
        }, "control-resedit-runas-write").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsWriteBack$186(String str, String str2, String str3) {
        String str4 = null; // M2: was blank final assigned in try+catch; capture copies below
        String message = null;
        try {
            File fileRepackDir = repackDir();
            String strReplaceAll = (this.pkg + "-" + str).replaceAll("[^A-Za-z0-9._-]", "_");
            File file = new File(fileRepackDir, strReplaceAll + ".runas-backup");
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(str2.getBytes(StandardCharsets.UTF_8));
                fileOutputStream.close();
                File file2 = new File(fileRepackDir, strReplaceAll + ".runas-upload");
                FileOutputStream fileOutputStream2 = new FileOutputStream(file2);
                try {
                    fileOutputStream2.write(str3.getBytes(StandardCharsets.UTF_8));
                    fileOutputStream2.close();
                    PrivilegedHelperClient.Result resultRunAsWrite = PrivilegedHelperClient.runAsWrite(this.pkg, str, file2.getAbsolutePath());
                    if (resultRunAsWrite.ok) {
                        str4 = resultRunAsWrite.message + "\nBackup: " + file.getAbsolutePath();
                    } else {
                        message = resultRunAsWrite.message;
                        str4 = null;
                    }
                } catch (Throwable th) {
                    try {
                        fileOutputStream2.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        } catch (Exception e) {
            message = e.getMessage();
            str4 = null;
        }
        final String messageCapture = message;
        final String str4Capture = str4;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda34
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsWriteBack$185(messageCapture, str4Capture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsWriteBack$185(final String str, String str2) {
        if (this.destroyed) {
            return;
        }
        AlertDialog.Builder title = Ui.dialogBuilder(this).setTitle(str == null ? "Written as app ✓" : "Write failed");
        if (str != null) {
            str2 = str;
        }
        title.setMessage(str2).setPositiveButton("OK", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda137
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsWriteBack$184(str, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsWriteBack$184(String str, DialogInterface dialogInterface, int i) {
        if (str != null) {
            render();
        } else {
            runAsList(this.runAsDir);
        }
    }

    private void runAsCopyOut(final String str, final String str2) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda100
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsCopyOut$188(str, str2);
            }
        }, "control-resedit-runas-copy").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsCopyOut$188(String str, String str2) {
        String str3 = null; // M2: was blank final assigned in branch+try+catch; capture copy below
        PrivilegedHelperClient.Result resultRunAsRead = PrivilegedHelperClient.runAsRead(this.pkg, str);
        if (!resultRunAsRead.ok) {
            str3 = resultRunAsRead.message;
        } else {
            try {
                File file = new File(resultRunAsRead.message.trim());
                File file2 = new File(repackDir(), this.pkg + "-" + str2);
                copyVerified(file, file2);
                str3 = "Copied to " + file2.getAbsolutePath() + " (" + size(file2.length()) + ")";
            } catch (Exception e) {
                str3 = "Copy out failed: " + e.getMessage() + " (helper copy at " + resultRunAsRead.message + ")";
            }
        }
        final String str3Capture = str3;
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda176
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsCopyOut$187(str3Capture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsCopyOut$187(String str) {
        if (this.destroyed) {
            return;
        }
        Toast.makeText(this, str, 1).show();
        render();
    }

    private void runAsDelete(final String str) {
        Ui.dialogBuilder(this).setTitle("Delete " + str + "?").setMessage("Deleted as the app itself, inside its private data. No undo in the app; copy it out first if unsure.").setPositiveButton("Delete", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda15
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsDelete$191(str, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsDelete$191(final String str, DialogInterface dialogInterface, int i) {
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda166
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsDelete$190(str);
            }
        }, "control-resedit-runas-rm").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsDelete$190(String str) {
        final PrivilegedHelperClient.Result resultRunAsExec = PrivilegedHelperClient.runAsExec(this.pkg, "rm -f '" + str + "' && echo deleted");
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda112
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsDelete$189(resultRunAsExec);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsDelete$189(PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        Toast.makeText(this, result.message, 1).show();
        runAsList(this.runAsDir);
    }

    private void runAsExecDialog() {
        final EditText editTextInput = Ui.input(this, "e.g. ls -la databases");
        Ui.dialogBuilder(this).setTitle("Run as " + this.pkg).setMessage("Shell command inside the app's private data, as the app's own uid. Debuggable apps only.").setView(editTextInput).setPositiveButton("Run", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda170
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsExecDialog$194(editTextInput, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsExecDialog$194(EditText editText, DialogInterface dialogInterface, int i) {
        final String string = editText.getText().toString();
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsExecDialog$193(string);
            }
        }, "control-resedit-runas-exec").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsExecDialog$193(final String str) {
        final PrivilegedHelperClient.Result resultRunAsExec = PrivilegedHelperClient.runAsExec(this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda157
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsExecDialog$192(str, resultRunAsExec);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsExecDialog$192(String str, PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        showText("run-as " + this.pkg + " $ " + str, result.message);
    }

    private void runAsActivityDialog() {
        if (this.manifest == null) {
            Toast.makeText(this, "No manifest parsed", 1).show();
            return;
        }
        final ArrayList arrayList = new ArrayList();
        Iterator<BinXml.Element> it = this.manifest.activities().iterator();
        while (it.hasNext()) {
            String strAndroidAttrString = it.next().androidAttrString(FinderChrome.SORT_NAME);
            if (strAndroidAttrString != null) {
                if (strAndroidAttrString.startsWith(".")) {
                    strAndroidAttrString = this.pkg + strAndroidAttrString;
                } else if (!strAndroidAttrString.contains(".")) {
                    strAndroidAttrString = this.pkg + "." + strAndroidAttrString;
                }
                arrayList.add(strAndroidAttrString);
            }
        }
        Ui.dialogBuilder(this).setTitle("Start activity as app (run-as)").setItems((CharSequence[]) arrayList.toArray(new String[0]), new DialogInterface.OnClickListener() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda5
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ResourceEditorActivity.this.lambda$runAsActivityDialog$197(arrayList, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsActivityDialog$197(List list, DialogInterface dialogInterface, int i) {
        final String str = (String) list.get(i);
        new Thread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda186
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsActivityDialog$196(str);
            }
        }, "control-resedit-runas-act").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsActivityDialog$196(String str) {
        final PrivilegedHelperClient.Result resultStartActivityRunAs = PrivilegedHelperClient.startActivityRunAs(this.pkg, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ResourceEditorActivity$$ExternalSyntheticLambda98
            @Override // java.lang.Runnable
            public final void run() {
                ResourceEditorActivity.this.lambda$runAsActivityDialog$195(resultStartActivityRunAs);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runAsActivityDialog$195(PrivilegedHelperClient.Result result) {
        if (this.destroyed) {
            return;
        }
        Toast.makeText(this, result.message, 1).show();
    }

    private void showText(String str, String str2) {
        TextView textViewText = Ui.text(this, str2, 12.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setTextIsSelectable(true);
        int iDp = Ui.dp(this, 14.0f);
        textViewText.setPadding(iDp, iDp, iDp, iDp);
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(textViewText);
        Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String size(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " B";
        }
        if (j < FileUtils.ONE_MB) {
            return String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d));
        }
        return String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
    }
}
