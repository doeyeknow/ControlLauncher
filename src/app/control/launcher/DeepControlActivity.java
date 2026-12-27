/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.i18n.ErrorBundle;

public class DeepControlActivity extends ThemedActivity {
    private static final String APK_MIME = "application/vnd.android.package-archive";
    private static final int MAX_PROC_ROWS = 300;
    private static final String[] METER_LABELS = {"Memory", "Battery", "Storage", "Data", "Processing"};
    private static final int REQ_PICK_APK = 4101;
    private EditText batteryLevelInput;
    private TextView batteryStatus;
    private TextView bridgeStatus;
    private boolean bugreportPolling;
    private TextView bugreportStatus;
    private Button bugreportStopButton;
    private EditText dcKeyInput;
    private EditText dcNamespaceInput;
    private EditText dcValueInput;
    private TextView dcValueView;
    private EditText dnsInput;
    private TextView dozeStatus;
    private TextView dumpsysOutput;
    private Button filterAll;
    private Button filterControllable;
    private Button filterSystem;
    private ArrayAdapter<String> flagNamespaceAdapter;
    private Spinner flagNamespaceSpinner;
    private TextView flagNote;
    private TextView flagRaw;
    private LinearLayout flagRows;
    private TextView flagStatus;
    private LinearLayout historyRows;
    private TextView historyStatus;
    private TextView hubProtectedLine;
    private ScrollView hubScroll;
    private boolean initialLoadDone;
    private TextView inputBounds;
    private EditText jobIdInput;
    private ChangeJournal journal;
    private File lastScreenshot;
    private BridgeOps.WmState lastWmState;
    private ProgressBar[] meterBars;
    private TextView[] meterNumbers;
    private TextView nightStatus;
    private TextView output;
    private EditText packageInput;
    private LinearLayout pageHolder;
    private ScrollView pageScroll;
    private TextView pageTitleView;
    private boolean populatingNamespaces;
    private ProcessRules.Group procFilter;
    private List<ProcessRules.Row> procLoaded;
    private boolean procLoading;
    private LinearLayout procRows;
    private TextView procStatus;
    private TextView protectedHeader;
    private TextView protectedStatus;
    private Switch protectedSwitch;
    private boolean recordPolling;
    private TextView recordStatus;
    private Button recordStopButton;
    private LinearLayout removedRows;
    private TextView removedStatus;
    private Button resetFlagsButton;
    private Button restoreAllButton;
    private LinearLayout resultCard;
    private Button[] settingRestoreButtons;
    private TextView[] settingValues;
    private Button shotShareButton;
    private TextView shotStatus;
    private Button shotViewButton;
    private String stagedApkPath;
    private String stagedApkPkg;
    private Uri stagedApkUri;
    private File stagedCacheFile;
    private List<String> stagedSetPaths;
    private LinearLayout staleRow;
    private TextView standbyStatus;
    private EditText swipeMsInput;
    private EditText swipeX1Input;
    private EditText swipeX2Input;
    private EditText swipeY1Input;
    private EditText swipeY2Input;
    private boolean syncingProtectedSwitch;
    private boolean syncingTargetSwitch;
    private EditText tapXInput;
    private EditText tapYInput;
    private Switch targetEnabledSwitch;
    private TextView targetStatus;
    private EditText typeTextInput;
    private EditText userNameInput;
    private LinearLayout userRows;
    private TextView userStatus;
    private TextView wifiRaw;
    private LinearLayout wifiRows;
    private TextView wifiStatus;
    private TextView wmOriginals;
    private Button wmResetButton;
    private TextView wmStatus;
    private int currentPage = -1;
    private final List<LinearLayout> pageCards = new ArrayList();
    private final List<String> pageTitles = new ArrayList();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private BridgeGate.State lastBridgeState = BridgeGate.State.UNKNOWN;
    private final List<Uri> stagedSetUris = new ArrayList();
    private final List<File> stagedSetCache = new ArrayList();
    private final Runnable recordPoller = new DeepControlActivity$$ExternalSyntheticLambda74(this);
    private String currentFlagNamespace = "";
    private String dumpsysFull = "";
    private final Runnable bugreportPoller = new DeepControlActivity$$ExternalSyntheticLambda17(this);

    /* JADX INFO: Access modifiers changed from: private */
    interface BridgeCall {
        ShellBridgeClient.Response run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface ResultCallback {
        void onResult(boolean z, String str, String str2);
    }

    private LinearLayout addGroup(String str, String str2) {
        return addGroup(str, str2, null);
    }

    private LinearLayout addGroup(final String str, final String str2, TextView[] textViewArr) {
        LinearLayout linearLayoutCard = Ui.card(this);
        int iDp = Ui.dp(this, 12.0f);
        linearLayoutCard.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, str, 17.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutRow.addView(textViewText);
        if (textViewArr != null && textViewArr.length > 0) {
            textViewArr[0] = textViewText;
        }
        if (str2 != null) {
            TextView textViewText2 = Ui.text(this, "", 15.0f, Ui.TEXT);
            textViewText2.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutRow.addView(textViewText2);
            Button buttonSmallButton = Ui.smallButton(this, "?");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda264
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$addGroup$0(str, str2, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
        }
        linearLayoutCard.addView(linearLayoutRow);
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.SURFACE);
        linearLayoutCard.addView(linearLayoutColumn);
        this.pageCards.add(linearLayoutCard);
        this.pageTitles.add(str);
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addGroup$0(String str, String str2, View view) {
        showInfo(str, str2);
    }

    private void showInfo(String str, String str2) {
        Ui.dialogBuilder(this).setTitle(str).setMessage(str2).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    private void scrollToResult() {
        if (this.currentPage < 0 || this.pageScroll == null || this.output == null) {
            return;
        }
        this.pageScroll.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda205
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$scrollToResult$1();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$scrollToResult$1() {
        int[] iArr = new int[2];
        this.output.getLocationOnScreen(iArr);
        int[] iArr2 = new int[2];
        this.pageScroll.getLocationOnScreen(iArr2);
        this.pageScroll.smoothScrollTo(0, Math.max(0, ((this.pageScroll.getScrollY() + iArr[1]) - iArr2[1]) - Ui.dp(this, 12.0f)));
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        this.journal = new ChangeJournal(new File(getFilesDir(), ChangeJournal.FILE_NAME));
        this.hubScroll = new ScrollView(this);
        this.hubScroll.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        this.hubScroll.addView(linearLayoutColumn);
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(Ui.screenTitle(this, "Deep controls"));
        TextView textViewText = Ui.text(this, "", 15.0f, Ui.TEXT);
        textViewText.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(textViewText);
        Button buttonSmallButton = Ui.smallButton(this, "?");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda93
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        linearLayoutColumn.addView(linearLayoutRow);
        linearLayoutColumn.addView(buildMetersCard(), Ui.wrap(0, 10, 0, 10, this));
        LinearLayout linearLayoutHubCard = hubCard();
        linearLayoutColumn.addView(linearLayoutHubCard, Ui.wrap(0, 0, 0, 10, this));
        this.bridgeStatus = hubStatusRow(linearLayoutHubCard, 5, "Bridge", "Checking the bridge…");
        addHubDivider(linearLayoutHubCard);
        LinearLayout linearLayoutHubRowShell = hubRowShell(10);
        LinearLayout linearLayoutHubRowTexts = hubRowTexts(linearLayoutHubRowShell, "Protected packages");
        this.hubProtectedLine = Ui.text(this, "", 12.0f, Ui.DIM);
        this.hubProtectedLine.setSingleLine(true);
        this.hubProtectedLine.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutHubRowTexts.addView(this.hubProtectedLine);
        this.protectedSwitch = new Switch(this);
        this.protectedSwitch.setChecked(overrideOn());
        this.protectedSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda104
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DeepControlActivity.this.lambda$onCreate$3(compoundButton, z);
            }
        });
        linearLayoutHubRowShell.addView(this.protectedSwitch);
        linearLayoutHubCard.addView(linearLayoutHubRowShell);
        this.staleRow = Ui.column(this);
        this.staleRow.setBackgroundColor(Ui.SURFACE);
        this.staleRow.setVisibility(8);
        addHubDivider(this.staleRow);
        LinearLayout linearLayoutHubRowShell2 = hubRowShell(6);
        LinearLayout linearLayoutHubRowTexts2 = hubRowTexts(linearLayoutHubRowShell2, "Restart bridge");
        TextView textViewText2 = Ui.text(this, "Restart it once to get the current version.", 12.0f, Ui.DIM);
        textViewText2.setSingleLine(true);
        textViewText2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutHubRowTexts2.addView(textViewText2);
        linearLayoutHubRowShell2.addView(Ui.text(this, "›", 22.0f, Ui.DIM));
        linearLayoutHubRowShell2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda115
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$4(view);
            }
        });
        this.staleRow.addView(linearLayoutHubRowShell2);
        linearLayoutHubCard.addView(this.staleRow);
        TextView[] textViewArr = new TextView[1];
        LinearLayout linearLayoutAddGroup = addGroup("Protected packages", "System-critical packages — System UI, Settings, Phone, Google Play services, and the rest of the refuse-list — are refused by default. This switch allows disable and enable on them, one strong confirmation per action. Force-stop, clear-data, uninstall, and suspend stay refused either way. Control itself can never be disabled.", textViewArr);
        this.protectedHeader = textViewArr[0];
        linearLayoutAddGroup.addView(Ui.body(this, "The switch lives on the Deep controls hub."));
        this.protectedStatus = Ui.body(this, "");
        linearLayoutAddGroup.addView(this.protectedStatus);
        refreshProtectedSwitch();
        LinearLayout linearLayoutAddGroup2 = addGroup("Target app", "The app the package-scoped controls act on. Pick a launchable app, or type a package name and use it.");
        this.packageInput = Ui.input(this, "Package name, e.g. com.example.app");
        linearLayoutAddGroup2.addView(this.packageInput);
        LinearLayout linearLayoutRow2 = Ui.row(this);
        Button buttonSmallButton2 = Ui.smallButton(this, "Pick a launchable app");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda126
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this, "Use typed package");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda137
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutRow2.addView(buttonSmallButton3);
        linearLayoutAddGroup2.addView(linearLayoutRow2);
        this.targetStatus = Ui.body(this, "No target selected.");
        linearLayoutAddGroup2.addView(this.targetStatus);
        LinearLayout linearLayoutAddGroup3 = addGroup("Running processes", "Live processes from the bridge. Tap one for details; long-press for commands on it. The list loads on demand and on Refresh — it never polls. Kill force-stops the whole app: Android gives the shell user no per-process kill.");
        LinearLayout linearLayoutRow3 = Ui.row(this);
        this.filterAll = Ui.smallButton(this, "All");
        this.filterAll.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda148
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutRow3.addView(this.filterAll);
        this.filterControllable = Ui.smallButton(this, "Can control");
        this.filterControllable.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda159
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayoutRow3.addView(this.filterControllable);
        this.filterSystem = Ui.smallButton(this, "System");
        this.filterSystem.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda166
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$9(view);
            }
        });
        linearLayoutRow3.addView(this.filterSystem);
        linearLayoutAddGroup3.addView(linearLayoutRow3);
        updateFilterButtons();
        LinearLayout linearLayoutRow4 = Ui.row(this);
        Button buttonSmallButton4 = Ui.smallButton(this, "Refresh");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda167
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$10(view);
            }
        });
        linearLayoutRow4.addView(buttonSmallButton4);
        this.procStatus = Ui.body(this, "Not loaded yet.");
        linearLayoutRow4.addView(this.procStatus);
        linearLayoutAddGroup3.addView(linearLayoutRow4);
        this.procRows = Ui.column(this);
        this.procRows.setBackgroundColor(Ui.SURFACE);
        linearLayoutAddGroup3.addView(this.procRows);
        LinearLayout linearLayoutAddGroup4 = addGroup("Permissions", "Grant or revoke one permission for the target app, through the package manager. The current state is read first, so the change can be restored from Change history.");
        LinearLayout linearLayoutRow5 = Ui.row(this);
        Button buttonSmallButton5 = Ui.smallButton(this, "Grant…");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda168
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$11(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton5);
        Button buttonSmallButton6 = Ui.smallButton(this, "Revoke…");
        buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda94
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$12(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton6);
        linearLayoutAddGroup4.addView(linearLayoutRow5);
        LinearLayout linearLayoutAddGroup5 = addGroup("AppOps", "AppOps is Android's per-capability policy layer: camera, mic, location, notifications, and more can be allowed, ignored, or denied.");
        Button button = Ui.button(this, "Set an AppOp…", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda95
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$13(view);
            }
        });
        linearLayoutAddGroup5.addView(button, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutAddGroup6 = addGroup("App state", "Force-stop ends the app now. Disable / enable is reversible and recorded in Change history. Clear data is destructive and cannot be undone.");
        LinearLayout linearLayoutRow6 = Ui.row(this);
        Button buttonSmallButton7 = Ui.smallButton(this, "Force-stop");
        buttonSmallButton7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda96
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$15(view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton7);
        Button buttonSmallButton8 = Ui.smallButton(this, "Disable / enable…");
        buttonSmallButton8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda97
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$16(view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton8);
        this.targetEnabledSwitch = new Switch(this);
        this.targetEnabledSwitch.setContentDescription("Target app enabled");
        this.targetEnabledSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda98
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                DeepControlActivity.this.lambda$onCreate$17(compoundButton, z);
            }
        });
        linearLayoutRow6.addView(this.targetEnabledSwitch);
        linearLayoutAddGroup6.addView(linearLayoutRow6);
        Button button2 = Ui.button(this, "Clear app data…", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda99
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$19(view);
            }
        });
        linearLayoutAddGroup6.addView(button2, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutAddGroup7 = addGroup("Background policy", "Restrict background data through Android's netpolicy, and Doze exemptions through the device-idle whitelist. The current policy cannot be read back, so these changes are recorded without a restore — use the opposite action here to undo one.");
        LinearLayout linearLayoutRow7 = Ui.row(this);
        Button buttonSmallButton9 = Ui.smallButton(this, "Restrict background data");
        buttonSmallButton9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda100
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$21(view);
            }
        });
        linearLayoutRow7.addView(buttonSmallButton9);
        Button buttonSmallButton10 = Ui.smallButton(this, "Allow background data");
        buttonSmallButton10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda101
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$23(view);
            }
        });
        linearLayoutRow7.addView(buttonSmallButton10);
        linearLayoutAddGroup7.addView(linearLayoutRow7);
        LinearLayout linearLayoutRow8 = Ui.row(this);
        Button buttonSmallButton11 = Ui.smallButton(this, "Exempt from Doze");
        buttonSmallButton11.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda102
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$25(view);
            }
        });
        linearLayoutRow8.addView(buttonSmallButton11);
        Button buttonSmallButton12 = Ui.smallButton(this, "Remove Doze exemption");
        buttonSmallButton12.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda103
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$27(view);
            }
        });
        linearLayoutRow8.addView(buttonSmallButton12);
        linearLayoutAddGroup7.addView(linearLayoutRow8);
        LinearLayout linearLayoutAddGroup8 = addGroup("Private DNS", "Writes Android's global Private DNS mode and hostname directly. The current mode is read first, so the change can be restored from Change history.");
        this.dnsInput = Ui.input(this, "Filtering resolver hostname");
        this.dnsInput.setText(BridgeControl.FILTER_DNS_HOSTNAME);
        linearLayoutAddGroup8.addView(this.dnsInput);
        LinearLayout linearLayoutRow9 = Ui.row(this);
        Button buttonSmallButton13 = Ui.smallButton(this, "Set filtered DNS");
        buttonSmallButton13.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda105
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$28(view);
            }
        });
        linearLayoutRow9.addView(buttonSmallButton13);
        Button buttonSmallButton14 = Ui.smallButton(this, "Automatic");
        buttonSmallButton14.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda106
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$29(view);
            }
        });
        linearLayoutRow9.addView(buttonSmallButton14);
        Button buttonSmallButton15 = Ui.smallButton(this, "Off");
        buttonSmallButton15.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda107
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$30(view);
            }
        });
        linearLayoutRow9.addView(buttonSmallButton15);
        linearLayoutAddGroup8.addView(linearLayoutRow9);
        LinearLayout linearLayoutAddGroup9 = addGroup("Launcher system setting", "Screen timeout is also in the Display group's settings editor, which covers eight governed keys with fixed choices — font scale, animation speeds, brightness, auto-rotate, and this one. There is no arbitrary settings endpoint.");
        Button button3 = Ui.button(this, "Set screen timeout…", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda108
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$31(view);
            }
        });
        linearLayoutAddGroup9.addView(button3, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutAddGroup10 = addGroup("Apps", "Uninstalling for user 0 removes the app for the owner only — its files stay on the phone, and Restore below brings it back. Suspending stops an app from running until it is unsuspended; some builds refuse it, and a refusal is reported with Android's own words. Trim caches frees up to 1 GB of cached files; no app data is deleted and it cannot be undone.");
        LinearLayout linearLayoutRow10 = Ui.row(this);
        Button buttonSmallButton16 = Ui.smallButton(this, "Uninstall for user 0…");
        buttonSmallButton16.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda109
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$32(view);
            }
        });
        linearLayoutRow10.addView(buttonSmallButton16);
        Button buttonSmallButton17 = Ui.smallButton(this, "Suspend…");
        buttonSmallButton17.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda110
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$33(view);
            }
        });
        linearLayoutRow10.addView(buttonSmallButton17);
        Button buttonSmallButton18 = Ui.smallButton(this, "Unsuspend…");
        buttonSmallButton18.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda111
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$34(view);
            }
        });
        linearLayoutRow10.addView(buttonSmallButton18);
        linearLayoutAddGroup10.addView(linearLayoutRow10);
        LinearLayout linearLayoutRow11 = Ui.row(this);
        Button buttonSmallButton19 = Ui.smallButton(this, "Free 1 GB of caches…");
        buttonSmallButton19.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda112
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$36(view);
            }
        });
        linearLayoutRow11.addView(buttonSmallButton19);
        Button buttonSmallButton20 = Ui.smallButton(this, "Install an APK file…");
        buttonSmallButton20.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda113
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$37(view);
            }
        });
        linearLayoutRow11.addView(buttonSmallButton20);
        linearLayoutAddGroup10.addView(linearLayoutRow11);
        LinearLayout linearLayoutRow12 = Ui.row(this);
        Button buttonSmallButton21 = Ui.smallButton(this, "Refresh removed apps");
        buttonSmallButton21.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda114
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$38(view);
            }
        });
        linearLayoutRow12.addView(buttonSmallButton21);
        this.removedStatus = Ui.body(this, "Not loaded yet.");
        linearLayoutRow12.addView(this.removedStatus);
        linearLayoutAddGroup10.addView(linearLayoutRow12);
        this.removedRows = Ui.column(this);
        this.removedRows.setBackgroundColor(Ui.SURFACE);
        linearLayoutAddGroup10.addView(this.removedRows);
        LinearLayout linearLayoutAddGroup11 = addGroup("Display", "Window size, density, and overscan. The first time this screen loads, the phone's current values are recorded as the originals — Reset restores exactly those, in one tap. System settings — eight governed keys only, each with fixed choices. There is no free-form settings endpoint. Every change here is recorded in Change history.");
        LinearLayout linearLayoutRow13 = Ui.row(this);
        Button buttonSmallButton22 = Ui.smallButton(this, "Refresh");
        buttonSmallButton22.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda116
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$39(view);
            }
        });
        linearLayoutRow13.addView(buttonSmallButton22);
        this.wmResetButton = Ui.smallButton(this, "Reset to originals");
        this.wmResetButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda117
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$40(view);
            }
        });
        this.wmResetButton.setEnabled(false);
        linearLayoutRow13.addView(this.wmResetButton);
        linearLayoutAddGroup11.addView(linearLayoutRow13);
        this.wmStatus = Ui.body(this, "Not loaded yet.");
        linearLayoutAddGroup11.addView(this.wmStatus);
        this.wmOriginals = Ui.body(this, "");
        linearLayoutAddGroup11.addView(this.wmOriginals);
        LinearLayout linearLayoutRow14 = Ui.row(this);
        Button buttonSmallButton23 = Ui.smallButton(this, "Set size…");
        buttonSmallButton23.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda118
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$41(view);
            }
        });
        linearLayoutRow14.addView(buttonSmallButton23);
        Button buttonSmallButton24 = Ui.smallButton(this, "Set density…");
        buttonSmallButton24.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda119
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$42(view);
            }
        });
        linearLayoutRow14.addView(buttonSmallButton24);
        Button buttonSmallButton25 = Ui.smallButton(this, "Set overscan…");
        buttonSmallButton25.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda120
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$43(view);
            }
        });
        linearLayoutRow14.addView(buttonSmallButton25);
        linearLayoutAddGroup11.addView(linearLayoutRow14);
        this.settingValues = new TextView[BridgeOps.SETTINGS.length];
        this.settingRestoreButtons = new Button[BridgeOps.SETTINGS.length];
        for (int i = 0; i < BridgeOps.SETTINGS.length; i++) {
            final BridgeOps.SettingDef settingDef = BridgeOps.SETTINGS[i];
            LinearLayout linearLayoutRow15 = Ui.row(this);
            linearLayoutRow15.addView(Ui.body(this, settingDef.label));
            this.settingValues[i] = Ui.body(this, "…");
            linearLayoutRow15.addView(this.settingValues[i]);
            Button buttonSmallButton26 = Ui.smallButton(this, "Change…");
            buttonSmallButton26.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda121
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$onCreate$44(settingDef, view);
                }
            });
            linearLayoutRow15.addView(buttonSmallButton26);
            Button buttonSmallButton27 = Ui.smallButton(this, "Restore");
            buttonSmallButton27.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda122
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$onCreate$45(settingDef, view);
                }
            });
            buttonSmallButton27.setVisibility(8);
            linearLayoutRow15.addView(buttonSmallButton27);
            this.settingRestoreButtons[i] = buttonSmallButton27;
            linearLayoutAddGroup11.addView(linearLayoutRow15);
        }
        LinearLayout linearLayoutRow16 = Ui.row(this);
        this.nightStatus = Ui.body(this, "Night mode: not loaded yet.");
        linearLayoutRow16.addView(this.nightStatus);
        linearLayoutAddGroup11.addView(linearLayoutRow16);
        LinearLayout linearLayoutRow17 = Ui.row(this);
        Button buttonSmallButton28 = Ui.smallButton(this, "Day");
        buttonSmallButton28.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda123
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$46(view);
            }
        });
        linearLayoutRow17.addView(buttonSmallButton28);
        Button buttonSmallButton29 = Ui.smallButton(this, "Night");
        buttonSmallButton29.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda124
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$47(view);
            }
        });
        linearLayoutRow17.addView(buttonSmallButton29);
        Button buttonSmallButton30 = Ui.smallButton(this, "Automatic");
        buttonSmallButton30.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda125
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$48(view);
            }
        });
        linearLayoutRow17.addView(buttonSmallButton30);
        linearLayoutAddGroup11.addView(linearLayoutRow17);
        LinearLayout linearLayoutAddGroup12 = addGroup("Input", "These act as your own touches and key presses, on whatever is on screen. There is no confirm per press — that would make them unusable — but every injection is written to the audit log. Typed text is never logged: only its length.");
        LinearLayout linearLayoutRow18 = null;
        for (int i2 = 0; i2 < BridgeOps.KEY_CODES.length; i2++) {
            if (i2 % 4 == 0) {
                linearLayoutRow18 = Ui.row(this);
                linearLayoutAddGroup12.addView(linearLayoutRow18);
            }
            final int i3 = Integer.parseInt(BridgeOps.KEY_CODES[i2][1]);
            final String str = BridgeOps.KEY_CODES[i2][0];
            Button buttonSmallButton31 = Ui.smallButton(this, str);
            buttonSmallButton31.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda127
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$onCreate$49(i3, str, view);
                }
            });
            linearLayoutRow18.addView(buttonSmallButton31);
        }
        this.inputBounds = Ui.body(this, "");
        linearLayoutAddGroup12.addView(this.inputBounds);
        LinearLayout linearLayoutRow19 = Ui.row(this);
        this.tapXInput = Ui.input(this, "X");
        this.tapXInput.setInputType(2);
        linearLayoutRow19.addView(this.tapXInput);
        this.tapYInput = Ui.input(this, "Y");
        this.tapYInput.setInputType(2);
        linearLayoutRow19.addView(this.tapYInput);
        Button buttonSmallButton32 = Ui.smallButton(this, "Tap");
        buttonSmallButton32.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda128
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$50(view);
            }
        });
        linearLayoutRow19.addView(buttonSmallButton32);
        linearLayoutAddGroup12.addView(linearLayoutRow19);
        LinearLayout linearLayoutRow20 = Ui.row(this);
        this.swipeX1Input = Ui.input(this, "From X");
        this.swipeX1Input.setInputType(2);
        linearLayoutRow20.addView(this.swipeX1Input);
        this.swipeY1Input = Ui.input(this, "From Y");
        this.swipeY1Input.setInputType(2);
        linearLayoutRow20.addView(this.swipeY1Input);
        this.swipeX2Input = Ui.input(this, "To X");
        this.swipeX2Input.setInputType(2);
        linearLayoutRow20.addView(this.swipeX2Input);
        this.swipeY2Input = Ui.input(this, "To Y");
        this.swipeY2Input.setInputType(2);
        linearLayoutRow20.addView(this.swipeY2Input);
        linearLayoutAddGroup12.addView(linearLayoutRow20);
        LinearLayout linearLayoutRow21 = Ui.row(this);
        this.swipeMsInput = Ui.input(this, "Duration ms (100–5000)");
        this.swipeMsInput.setInputType(2);
        this.swipeMsInput.setText("300");
        linearLayoutRow21.addView(this.swipeMsInput);
        Button buttonSmallButton33 = Ui.smallButton(this, "Swipe");
        buttonSmallButton33.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda129
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$51(view);
            }
        });
        linearLayoutRow21.addView(buttonSmallButton33);
        linearLayoutAddGroup12.addView(linearLayoutRow21);
        this.typeTextInput = Ui.input(this, "Text to type into the focused field");
        linearLayoutAddGroup12.addView(this.typeTextInput);
        Button button4 = Ui.button(this, "Type it", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda130
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$52(view);
            }
        });
        linearLayoutAddGroup12.addView(button4, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutAddGroup13 = addGroup("Capture", "Screenshots stay in Control's private storage — only the latest is kept — and open or share from there. Recordings go to Movies, where the gallery shows them; that is how you get them back.");
        Button button5 = Ui.button(this, "Take a screenshot", false);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda131
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$53(view);
            }
        });
        linearLayoutAddGroup13.addView(button5, Ui.wrap(0, 6, 0, 0, this));
        this.shotStatus = Ui.body(this, "No screenshot taken yet.");
        linearLayoutAddGroup13.addView(this.shotStatus);
        LinearLayout linearLayoutRow22 = Ui.row(this);
        this.shotViewButton = Ui.smallButton(this, "View");
        this.shotViewButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda132
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$54(view);
            }
        });
        this.shotViewButton.setEnabled(false);
        linearLayoutRow22.addView(this.shotViewButton);
        this.shotShareButton = Ui.smallButton(this, "Share");
        this.shotShareButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda133
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$55(view);
            }
        });
        this.shotShareButton.setEnabled(false);
        linearLayoutRow22.addView(this.shotShareButton);
        linearLayoutAddGroup13.addView(linearLayoutRow22);
        LinearLayout linearLayoutRow23 = Ui.row(this);
        Button buttonSmallButton34 = Ui.smallButton(this, "Record screen…");
        buttonSmallButton34.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda134
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$56(view);
            }
        });
        linearLayoutRow23.addView(buttonSmallButton34);
        this.recordStopButton = Ui.smallButton(this, "Stop");
        this.recordStopButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda135
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$57(view);
            }
        });
        this.recordStopButton.setEnabled(false);
        linearLayoutRow23.addView(this.recordStopButton);
        Button buttonSmallButton35 = Ui.smallButton(this, "Check status");
        buttonSmallButton35.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda136
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$58(view);
            }
        });
        linearLayoutRow23.addView(buttonSmallButton35);
        linearLayoutAddGroup13.addView(linearLayoutRow23);
        this.recordStatus = Ui.body(this, "No recording running.");
        linearLayoutAddGroup13.addView(this.recordStatus);
        LinearLayout linearLayoutAddGroup14 = addGroup("Power & scheduling", "Doze and battery simulation are testing tools: they change what Android reports and when it sleeps. Reset returns everything to normal. Find job ids in Inspect → dumpsys → jobscheduler. The job runs immediately, ignoring its schedule and constraints.");
        LinearLayout linearLayoutRow24 = Ui.row(this);
        Button buttonSmallButton36 = Ui.smallButton(this, "Refresh state");
        buttonSmallButton36.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda138
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$59(view);
            }
        });
        linearLayoutRow24.addView(buttonSmallButton36);
        this.dozeStatus = Ui.body(this, "Doze state: not loaded yet.");
        linearLayoutRow24.addView(this.dozeStatus);
        linearLayoutAddGroup14.addView(linearLayoutRow24);
        LinearLayout linearLayoutRow25 = Ui.row(this);
        Button buttonSmallButton37 = Ui.smallButton(this, "Force idle");
        buttonSmallButton37.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda139
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$60(view);
            }
        });
        linearLayoutRow25.addView(buttonSmallButton37);
        Button buttonSmallButton38 = Ui.smallButton(this, "Force inactive");
        buttonSmallButton38.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda140
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$61(view);
            }
        });
        linearLayoutRow25.addView(buttonSmallButton38);
        Button buttonSmallButton39 = Ui.smallButton(this, "Step");
        buttonSmallButton39.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda141
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$62(view);
            }
        });
        linearLayoutRow25.addView(buttonSmallButton39);
        Button buttonSmallButton40 = Ui.smallButton(this, "Return to normal");
        buttonSmallButton40.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda142
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$64(view);
            }
        });
        linearLayoutRow25.addView(buttonSmallButton40);
        linearLayoutAddGroup14.addView(linearLayoutRow25);
        this.batteryStatus = Ui.body(this, "Battery: not loaded yet.");
        linearLayoutAddGroup14.addView(this.batteryStatus);
        LinearLayout linearLayoutRow26 = Ui.row(this);
        this.batteryLevelInput = Ui.input(this, "Level 0–100");
        this.batteryLevelInput.setInputType(2);
        linearLayoutRow26.addView(this.batteryLevelInput);
        Button buttonSmallButton41 = Ui.smallButton(this, "Simulate level");
        buttonSmallButton41.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda143
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$65(view);
            }
        });
        linearLayoutRow26.addView(buttonSmallButton41);
        linearLayoutAddGroup14.addView(linearLayoutRow26);
        LinearLayout linearLayoutRow27 = Ui.row(this);
        Button buttonSmallButton42 = Ui.smallButton(this, "Simulate unplug");
        buttonSmallButton42.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda144
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$66(view);
            }
        });
        linearLayoutRow27.addView(buttonSmallButton42);
        Button buttonSmallButton43 = Ui.smallButton(this, "Reset battery");
        buttonSmallButton43.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda145
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$68(view);
            }
        });
        linearLayoutRow27.addView(buttonSmallButton43);
        linearLayoutAddGroup14.addView(linearLayoutRow27);
        this.standbyStatus = Ui.body(this, "Standby bucket: not loaded yet.");
        linearLayoutAddGroup14.addView(this.standbyStatus);
        Button button6 = Ui.button(this, "Set standby bucket for the target app…", false);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda146
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$69(view);
            }
        });
        linearLayoutAddGroup14.addView(button6, Ui.wrap(0, 6, 0, 0, this));
        this.jobIdInput = Ui.input(this, "Job id (a whole number)");
        this.jobIdInput.setInputType(2);
        linearLayoutAddGroup14.addView(this.jobIdInput);
        Button button7 = Ui.button(this, "Run the target app's job now…", false);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda147
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$70(view);
            }
        });
        linearLayoutAddGroup14.addView(button7, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutAddGroup15 = addGroup("System config", "System behavior flags (device_config), saved Wi-Fi networks, and users. The picker shows one flag namespace at a time; switches appear only on flags whose value is exactly true or false, and flipping one takes the same strong confirmation, journaling, and re-read verification as changing a value. Other flags show their value with the long-press menu (Change value / Reset to recorded default). Tap a flag to fill the form below with it. Flag writes are strong-confirmed and verified by re-reading. \"Defaults\" means the values recorded before this app first changed each flag; flags the app never changed are untouched, and flags changed outside the app can't be known. Saved Wi-Fi networks: forgetting one removes it from the phone; there is no add-network here — joining a network stays in Settings. Users: user 0 (the owner) and the currently-running user can never be removed.");
        this.flagNamespaceSpinner = new Spinner(this);
        this.flagNamespaceAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new ArrayList());
        this.flagNamespaceSpinner.setAdapter((SpinnerAdapter) this.flagNamespaceAdapter);
        this.flagNamespaceSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() { // from class: app.control.launcher.DeepControlActivity.1
            @Override // android.widget.AdapterView.OnItemSelectedListener
            public void onItemSelected(AdapterView<?> adapterView, View view, int i4, long j) {
                String str2;
                if (DeepControlActivity.this.populatingNamespaces || (str2 = (String) DeepControlActivity.this.flagNamespaceAdapter.getItem(i4)) == null || str2.equals(DeepControlActivity.this.currentFlagNamespace)) {
                    return;
                }
                DeepControlActivity.this.currentFlagNamespace = str2;
                Prefs.get(DeepControlActivity.this).edit().putString(Prefs.KEY_LAST_FLAG_NAMESPACE, str2).apply();
                DeepControlActivity.this.dcNamespaceInput.setText(str2);
                DeepControlActivity.this.loadFlags();
            }

            @Override // android.widget.AdapterView.OnItemSelectedListener
            public void onNothingSelected(AdapterView<?> adapterView) {
            }
        });
        linearLayoutAddGroup15.addView(this.flagNamespaceSpinner);
        this.flagNote = Ui.text(this, "", 13.0f, Ui.DIM);
        linearLayoutAddGroup15.addView(this.flagNote);
        this.dcNamespaceInput = Ui.input(this, "Namespace, e.g. activity_manager");
        linearLayoutAddGroup15.addView(this.dcNamespaceInput);
        LinearLayout linearLayoutRow28 = Ui.row(this);
        Button buttonSmallButton44 = Ui.smallButton(this, "List flags");
        buttonSmallButton44.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda149
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$71(view);
            }
        });
        linearLayoutRow28.addView(buttonSmallButton44);
        this.resetFlagsButton = Ui.smallButton(this, "Reset all flags to defaults");
        this.resetFlagsButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda150
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$72(view);
            }
        });
        linearLayoutRow28.addView(this.resetFlagsButton);
        linearLayoutAddGroup15.addView(linearLayoutRow28);
        this.flagStatus = Ui.body(this, "No flags listed yet.");
        linearLayoutAddGroup15.addView(this.flagStatus);
        this.flagRows = Ui.column(this);
        this.flagRows.setBackgroundColor(Ui.SURFACE);
        linearLayoutAddGroup15.addView(this.flagRows);
        this.flagRaw = Ui.body(this, "");
        this.flagRaw.setTypeface(Typeface.MONOSPACE);
        this.flagRaw.setTextIsSelectable(true);
        linearLayoutAddGroup15.addView(this.flagRaw);
        this.dcKeyInput = Ui.input(this, "Flag key");
        linearLayoutAddGroup15.addView(this.dcKeyInput);
        LinearLayout linearLayoutRow29 = Ui.row(this);
        Button buttonSmallButton45 = Ui.smallButton(this, "Read flag");
        buttonSmallButton45.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda151
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$73(view);
            }
        });
        linearLayoutRow29.addView(buttonSmallButton45);
        this.dcValueView = Ui.body(this, "");
        linearLayoutRow29.addView(this.dcValueView);
        linearLayoutAddGroup15.addView(linearLayoutRow29);
        this.dcValueInput = Ui.input(this, "New value (blank clears the flag)");
        linearLayoutAddGroup15.addView(this.dcValueInput);
        Button button8 = Ui.button(this, "Set flag…", false);
        button8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda152
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$74(view);
            }
        });
        linearLayoutAddGroup15.addView(button8, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutRow30 = Ui.row(this);
        Button buttonSmallButton46 = Ui.smallButton(this, "Refresh networks");
        buttonSmallButton46.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda153
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$75(view);
            }
        });
        linearLayoutRow30.addView(buttonSmallButton46);
        this.wifiStatus = Ui.body(this, "Not loaded yet.");
        linearLayoutRow30.addView(this.wifiStatus);
        linearLayoutAddGroup15.addView(linearLayoutRow30);
        this.wifiRows = Ui.column(this);
        this.wifiRows.setBackgroundColor(Ui.SURFACE);
        linearLayoutAddGroup15.addView(this.wifiRows);
        this.wifiRaw = Ui.body(this, "");
        this.wifiRaw.setTypeface(Typeface.MONOSPACE);
        this.wifiRaw.setTextIsSelectable(true);
        linearLayoutAddGroup15.addView(this.wifiRaw);
        LinearLayout linearLayoutRow31 = Ui.row(this);
        Button buttonSmallButton47 = Ui.smallButton(this, "Refresh users");
        buttonSmallButton47.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda154
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$76(view);
            }
        });
        linearLayoutRow31.addView(buttonSmallButton47);
        this.userStatus = Ui.body(this, "Not loaded yet.");
        linearLayoutRow31.addView(this.userStatus);
        linearLayoutAddGroup15.addView(linearLayoutRow31);
        this.userRows = Ui.column(this);
        this.userRows.setBackgroundColor(Ui.SURFACE);
        linearLayoutAddGroup15.addView(this.userRows);
        this.userNameInput = Ui.input(this, "New user name");
        linearLayoutAddGroup15.addView(this.userNameInput);
        Button button9 = Ui.button(this, "Create user…", false);
        button9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda155
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$77(view);
            }
        });
        linearLayoutAddGroup15.addView(button9, Ui.wrap(0, 6, 0, 0, this));
        LinearLayout linearLayoutAddGroup16 = addGroup("Inspect", "Fixed reads from Android's service dumps, plus a full bugreport. Dumpsys is a fixed menu — never the whole dump, which is far too large for the screen. Bugreport takes minutes and produces a large file. The bridge writes it to Downloads, where the Files app shows it, and reports the exact path.");
        Button button10 = Ui.button(this, "Run dumpsys…", false);
        button10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda156
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$78(view);
            }
        });
        linearLayoutAddGroup16.addView(button10, Ui.wrap(0, 6, 0, 0, this));
        this.dumpsysOutput = Ui.body(this, "No dump yet.");
        this.dumpsysOutput.setTypeface(Typeface.MONOSPACE);
        this.dumpsysOutput.setTextIsSelectable(true);
        linearLayoutAddGroup16.addView(this.dumpsysOutput);
        LinearLayout linearLayoutRow32 = Ui.row(this);
        Button buttonSmallButton48 = Ui.smallButton(this, "Copy");
        buttonSmallButton48.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda157
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$79(view);
            }
        });
        linearLayoutRow32.addView(buttonSmallButton48);
        Button buttonSmallButton49 = Ui.smallButton(this, "Share");
        buttonSmallButton49.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda158
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$80(view);
            }
        });
        linearLayoutRow32.addView(buttonSmallButton49);
        linearLayoutAddGroup16.addView(linearLayoutRow32);
        LinearLayout linearLayoutRow33 = Ui.row(this);
        Button buttonSmallButton50 = Ui.smallButton(this, "Start bugreport");
        buttonSmallButton50.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda160
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$81(view);
            }
        });
        linearLayoutRow33.addView(buttonSmallButton50);
        this.bugreportStopButton = Ui.smallButton(this, "Stop");
        this.bugreportStopButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda161
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$82(view);
            }
        });
        this.bugreportStopButton.setEnabled(false);
        linearLayoutRow33.addView(this.bugreportStopButton);
        Button buttonSmallButton51 = Ui.smallButton(this, "Check status");
        buttonSmallButton51.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda162
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$83(view);
            }
        });
        linearLayoutRow33.addView(buttonSmallButton51);
        linearLayoutAddGroup16.addView(linearLayoutRow33);
        this.bugreportStatus = Ui.body(this, "No bugreport running.");
        linearLayoutAddGroup16.addView(this.bugreportStatus);
        LinearLayout linearLayoutAddGroup17 = addGroup("Change history", "Every persistent change this screen makes is recorded here before it is applied, with the value that was there before. Restore writes that value back through the same governed control. Entries that cannot be undone say so plainly. The history lives only on this phone — it is never part of the portable profile export.");
        LinearLayout linearLayoutRow34 = Ui.row(this);
        this.restoreAllButton = Ui.smallButton(this, "Restore all changes");
        this.restoreAllButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda163
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$84(view);
            }
        });
        linearLayoutRow34.addView(this.restoreAllButton);
        this.historyStatus = Ui.body(this, "");
        linearLayoutRow34.addView(this.historyStatus);
        linearLayoutAddGroup17.addView(linearLayoutRow34);
        this.historyRows = Ui.column(this);
        this.historyRows.setBackgroundColor(Ui.SURFACE);
        linearLayoutAddGroup17.addView(this.historyRows);
        refreshHistory();
        LinearLayout linearLayoutAddGroup18 = addGroup("Result", null);
        this.output = Ui.body(this, "No control has been run yet.");
        linearLayoutAddGroup18.addView(this.output);
        this.resultCard = this.pageCards.get(this.pageCards.size() - 1);
        LinearLayout linearLayoutHubCard2 = hubCard();
        linearLayoutColumn.addView(linearLayoutHubCard2);
        for (int i4 = 0; i4 < this.pageTitles.size(); i4++) {
            final int pageIndex = i4; // M2: per-iteration copy for the click listener (jadx made the loop var final)
            if (i4 > 0) {
                addHubDivider(linearLayoutHubCard2);
            }
            LinearLayout linearLayoutHubRowShell3 = hubRowShell(DeepHub.glyphForGroup(i4));
            TextView textViewText3 = Ui.text(this, this.pageTitles.get(i4), 15.0f, Ui.TEXT);
            textViewText3.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
            textViewText3.setPadding(Ui.dp(this, 14.0f), 0, Ui.dp(this, 8.0f), 0);
            linearLayoutHubRowShell3.addView(textViewText3);
            linearLayoutHubRowShell3.addView(Ui.text(this, "›", 22.0f, Ui.DIM));
            linearLayoutHubRowShell3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda164
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$onCreate$85(pageIndex, view);
                }
            });
            linearLayoutHubCard2.addView(linearLayoutHubRowShell3);
        }
        this.pageScroll = new ScrollView(this);
        this.pageScroll.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn2.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        this.pageScroll.addView(linearLayoutColumn2);
        LinearLayout linearLayoutRow35 = Ui.row(this);
        Button buttonSmallButton52 = Ui.smallButton(this, "‹ Deep controls");
        buttonSmallButton52.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda165
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$onCreate$86(view);
            }
        });
        linearLayoutRow35.addView(buttonSmallButton52);
        this.pageTitleView = Ui.text(this, "", 17.0f, Ui.TEXT);
        this.pageTitleView.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutRow35.addView(this.pageTitleView);
        linearLayoutColumn2.addView(linearLayoutRow35, Ui.wrap(0, 0, 0, 10, this));
        this.pageHolder = Ui.column(this);
        linearLayoutColumn2.addView(this.pageHolder);
        refreshProtectedSwitch();
        setContentView(this.hubScroll);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        showInfo("About these controls", "These are governed writes, not a shell. Each one asks first, names its target, is checked against a refuse-list, and is written to the audit log. If the bridge is off, attempts are still audited and nothing changes. Protected system packages stay refused unless the Protected packages switch is on.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(CompoundButton compoundButton, boolean z) {
        if (this.syncingProtectedSwitch) {
            return;
        }
        onProtectedToggle(z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        restartStaleBridge();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        pickApp();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        refreshTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        setProcFilter(null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        setProcFilter(ProcessRules.Group.CONTROLLABLE);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        setProcFilter(ProcessRules.Group.SYSTEM);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        loadProcesses();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(View view) {
        choosePermission(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12(View view) {
        choosePermission(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$13(View view) {
        chooseAppOp();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$15(View view) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirm(false, "Force-stop " + targetName(strTargetPackage) + "?", "This stops the app now. It can be opened again normally.", "Force-stop", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda194
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$14(strTargetPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$14(String str) {
        return BridgeControl.forceStop(this, BridgeControl.ORIGIN_UI, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$16(View view) {
        toggleEnabled();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$17(CompoundButton compoundButton, boolean z) {
        if (this.syncingTargetSwitch) {
            return;
        }
        String strTargetPackage = targetPackage();
        syncTargetSwitch();
        if (strTargetPackage != null) {
            enableDisableFlow(strTargetPackage, z, null);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$19(View view) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirmJournaled(true, "Clear all data for " + targetName(strTargetPackage) + "?", "DESTRUCTIVE: this deletes the app's accounts, settings, files, and sign-ins stored on this phone. It cannot be undone.", "Clear data", cannotUndoDraft("CLEAR_APP_DATA", targetName(strTargetPackage), "Deleted app data cannot be restored.", strTargetPackage, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda232
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$18(strTargetPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$18(String str) {
        return BridgeControl.clearAppData(this, BridgeControl.ORIGIN_UI, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$21(View view) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirmJournaled(false, "Restrict background data for " + targetName(strTargetPackage) + "?", "Android netpolicy will put this app's UID on the restrict-background blacklist.", "Restrict", cannotUndoDraft("SET_BACKGROUND_DATA", targetName(strTargetPackage), "The previous policy could not be read — to undo, use Allow background data here.", strTargetPackage, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda263
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$20(strTargetPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$20(String str) {
        return BridgeControl.setBackgroundData(this, BridgeControl.ORIGIN_UI, str, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$23(View view) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirmJournaled(false, "Allow background data for " + targetName(strTargetPackage) + "?", "Android netpolicy will remove this app's UID from the restrict-background blacklist.", "Allow", cannotUndoDraft("SET_BACKGROUND_DATA", targetName(strTargetPackage), "The previous policy could not be read — to undo, use Restrict background data here.", strTargetPackage, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda27
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$22(strTargetPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$22(String str) {
        return BridgeControl.setBackgroundData(this, BridgeControl.ORIGIN_UI, str, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$25(View view) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirmJournaled(false, "Exempt " + targetName(strTargetPackage) + " from Doze battery limits?", "The app is added to Android's device-idle whitelist.", "Exempt", cannotUndoDraft("SET_DEVICE_IDLE_WHITELIST", targetName(strTargetPackage), "The previous whitelist state could not be read — to undo, use Remove Doze exemption here.", strTargetPackage, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda57
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$24(strTargetPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$24(String str) {
        return BridgeControl.setDeviceIdleWhitelist(this, BridgeControl.ORIGIN_UI, str, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$27(View view) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirmJournaled(false, "Remove the Doze exemption for " + targetName(strTargetPackage) + "?", "Normal Android battery optimization will apply again.", "Remove", cannotUndoDraft("SET_DEVICE_IDLE_WHITELIST", targetName(strTargetPackage), "The previous whitelist state could not be read — to undo, use Exempt from Doze here.", strTargetPackage, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda170
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$26(strTargetPackage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$26(String str) {
        return BridgeControl.setDeviceIdleWhitelist(this, BridgeControl.ORIGIN_UI, str, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$28(View view) {
        String strTrim = this.dnsInput.getText().toString().trim();
        setPrivateDnsFlow("hostname", strTrim, "Set Private DNS to " + strTrim + "?", "The bridge writes Android's global Private DNS mode and hostname directly.", "Set DNS");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$29(View view) {
        setPrivateDnsFlow("opportunistic", "", "Set Private DNS to Automatic?", "Android will use opportunistic Private DNS where the network offers it.", "Set automatic");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$30(View view) {
        setPrivateDnsFlow("off", "", "Turn Private DNS off?", "Lookups return to the network's normal resolvers.", "Turn off");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$31(View view) {
        chooseTimeout();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$32(View view) {
        uninstallTarget();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$33(View view) {
        suspendTarget(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$34(View view) {
        suspendTarget(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$36(View view) {
        confirmJournaled(false, "Free up to 1 GB of app caches?", "Android trims cached files across apps until 1 GB is free or nothing more can be trimmed. No app data is deleted.", "Trim caches", cannotUndoDraft("TRIM_CACHES", "Device caches", "Freed cache space cannot be restored.", null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda71
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$35();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$35() {
        return BridgeControl.trimCaches(this, BridgeControl.ORIGIN_UI);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$37(View view) {
        pickApk();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$38(View view) {
        loadRemoved();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$39(View view) {
        loadDisplay();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$40(View view) {
        resetDisplay();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$41(View view) {
        setWmSize();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$42(View view) {
        setWmDensity();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$43(View view) {
        setWmOverscan();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$44(BridgeOps.SettingDef settingDef, View view) {
        chooseSetting(settingDef);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$45(BridgeOps.SettingDef settingDef, View view) {
        restoreSetting(settingDef);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$46(View view) {
        setNightMode(BooleanUtils.NO);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$47(View view) {
        setNightMode(BooleanUtils.YES);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$48(View view) {
        setNightMode("auto");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$49(int i, String str, View view) {
        sendKey(i, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$50(View view) {
        sendTap();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$51(View view) {
        sendSwipe();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$52(View view) {
        sendText();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$53(View view) {
        captureScreenshot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$54(View view) {
        viewScreenshot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$55(View view) {
        shareScreenshot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$56(View view) {
        startRecording();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$57(View view) {
        stopRecording();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$58(View view) {
        pollRecordStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$59(View view) {
        loadPower();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$60(View view) {
        dozeAction("force-idle");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$61(View view) {
        dozeAction("force-inactive");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$62(View view) {
        dozeAction("step");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$64(View view) {
        lambda$confirm$204("Doze: return to normal", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda46
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$63();
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda19(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$63() {
        return BridgeControl.doze(this, BridgeControl.ORIGIN_UI, "unforce");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$65(View view) {
        setBatteryLevel();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$66(View view) {
        batteryUnplugFlow();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$68(View view) {
        lambda$confirm$204("Battery: reset to real state", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda239
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$onCreate$67();
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda19(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$onCreate$67() {
        return BridgeControl.batteryReset(this, BridgeControl.ORIGIN_UI);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$69(View view) {
        chooseStandbyBucket();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$70(View view) {
        runJob();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$71(View view) {
        loadFlagNamespaces();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$72(View view) {
        resetAllFlags();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$73(View view) {
        readDeviceConfig();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$74(View view) {
        setDeviceConfig();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$75(View view) {
        loadWifi();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$76(View view) {
        loadUsers();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$77(View view) {
        createUser();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$78(View view) {
        chooseDumpsys();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$79(View view) {
        copyDumpsys();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$80(View view) {
        shareDumpsys();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$81(View view) {
        startBugreport();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$82(View view) {
        stopBugreport();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$83(View view) {
        pollBugreportStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$84(View view) {
        restoreAllChanges();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$85(int i, View view) {
        showPage(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$86(View view) {
        showHub();
    }

    private void showHub() {
        this.currentPage = -1;
        setContentView(this.hubScroll);
    }

    private void showPage(int i) {
        this.currentPage = i;
        this.pageTitleView.setText(this.pageTitles.get(i));
        this.pageHolder.removeAllViews();
        LinearLayout linearLayout = this.pageCards.get(i);
        detach(linearLayout);
        this.pageHolder.addView(linearLayout, Ui.wrap(0, 0, 0, 10, this));
        if (linearLayout != this.resultCard) {
            detach(this.resultCard);
            this.pageHolder.addView(this.resultCard, Ui.wrap(0, 0, 0, 10, this));
        }
        this.pageScroll.scrollTo(0, 0);
        setContentView(this.pageScroll);
    }

    private LinearLayout hubCard() {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 16.0f, Ui.LINE));
        return linearLayoutColumn;
    }

    private ImageView glyphIcon(int i) {
        int iDp = Ui.dp(this, 24.0f);
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Paint paint = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Ui.DIM);
        float f = iDp;
        paint.setStrokeWidth(0.09f * f);
        float f2 = f / 2.0f;
        PageGlyphs.draw(canvas, i, f2, f2, f * 0.92f, paint);
        ImageView imageView = new ImageView(this);
        imageView.setImageBitmap(bitmapCreateBitmap);
        return imageView;
    }

    private LinearLayout hubRowShell(int i) {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setMinimumHeight(Ui.dp(this, 56.0f));
        linearLayout.setPadding(Ui.dp(this, 14.0f), Ui.dp(this, 6.0f), Ui.dp(this, 10.0f), Ui.dp(this, 6.0f));
        linearLayout.addView(glyphIcon(i), new LinearLayout.LayoutParams(Ui.dp(this, 24.0f), Ui.dp(this, 24.0f)));
        return linearLayout;
    }

    private LinearLayout hubRowTexts(LinearLayout linearLayout, String str) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setBackgroundColor(Ui.SURFACE);
        linearLayoutColumn.addView(Ui.text(this, str, 15.0f, Ui.TEXT));
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 14.0f), 0, Ui.dp(this, 8.0f), 0);
        linearLayout.addView(linearLayoutColumn, layoutParams);
        return linearLayoutColumn;
    }

    private TextView hubStatusRow(LinearLayout linearLayout, int i, String str, String str2) {
        LinearLayout linearLayoutHubRowShell = hubRowShell(i);
        LinearLayout linearLayoutHubRowTexts = hubRowTexts(linearLayoutHubRowShell, str);
        TextView textViewText = Ui.text(this, str2, 12.0f, Ui.DIM);
        textViewText.setMaxLines(2);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayoutHubRowTexts.addView(textViewText);
        linearLayout.addView(linearLayoutHubRowShell);
        return textViewText;
    }

    private void addHubDivider(LinearLayout linearLayout) {
        View view = new View(this);
        view.setBackgroundColor(Ui.LINE);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, 1);
        layoutParams.setMargins(Ui.dp(this, 52.0f), 0, Ui.dp(this, 12.0f), 0);
        linearLayout.addView(view, layoutParams);
    }

    private LinearLayout buildMetersCard() {
        LinearLayout linearLayoutHubCard = hubCard();
        int iDp = Ui.dp(this, 14.0f);
        linearLayoutHubCard.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 12.0f));
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, "Status", 17.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.create("sans-serif", 1));
        linearLayoutRow.addView(textViewText);
        TextView textViewText2 = Ui.text(this, "", 15.0f, Ui.TEXT);
        textViewText2.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(textViewText2);
        Button buttonSmallButton = Ui.smallButton(this, "Refresh");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda84
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$buildMetersCard$87(view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        linearLayoutHubCard.addView(linearLayoutRow);
        this.meterBars = new ProgressBar[METER_LABELS.length];
        this.meterNumbers = new TextView[METER_LABELS.length];
        for (int i = 0; i < METER_LABELS.length; i++) {
            LinearLayout linearLayoutRow2 = Ui.row(this);
            linearLayoutRow2.addView(Ui.text(this, METER_LABELS[i], 14.0f, Ui.TEXT));
            TextView textViewText3 = Ui.text(this, "…", 13.0f, Ui.DIM);
            Ui.mono(textViewText3);
            textViewText3.setGravity(8388613);
            textViewText3.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutRow2.addView(textViewText3);
            linearLayoutHubCard.addView(linearLayoutRow2, Ui.wrap(0, 8, 0, 2, this));
            ProgressBar progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            progressBar.setMax(1000);
            progressBar.setProgress(0);
            progressBar.setProgressTintList(ColorStateList.valueOf(Ui.ACCENT));
            progressBar.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.LINE));
            linearLayoutHubCard.addView(progressBar, new LinearLayout.LayoutParams(-1, Ui.dp(this, 6.0f)));
            this.meterBars[i] = progressBar;
            this.meterNumbers[i] = textViewText3;
        }
        return linearLayoutHubCard;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildMetersCard$87(View view) {
        refreshMeters();
    }

    private void refreshMeters() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$refreshMeters$89();
            }
        }, "deep-meters").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$refreshMeters$89() {
        final DeviceMeters.Reading[] readingArr = {DeviceMeterReads.readMemory(this), DeviceMeterReads.readBattery(this), DeviceMeterReads.readStorage(), DeviceMeterReads.readData(), DeviceMeterReads.readCpu()};
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$refreshMeters$88(readingArr);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: bindMeters, reason: merged with bridge method [inline-methods] */
    public void lambda$refreshMeters$88(DeviceMeters.Reading[] readingArr) {
        if (this.meterBars == null || this.meterNumbers == null) {
            return;
        }
        for (int i = 0; i < METER_LABELS.length && i < readingArr.length; i++) {
            DeviceMeters.Reading readingUnavailable = readingArr[i];
            if (readingUnavailable == null) {
                readingUnavailable = DeviceMeters.Reading.unavailable();
            }
            this.meterNumbers[i].setText(readingUnavailable.numbers);
            ProgressBar progressBar = this.meterBars[i];
            if (!readingUnavailable.available || Double.isNaN(readingUnavailable.fraction)) {
                progressBar.setProgress(0);
            } else {
                progressBar.setProgress((int) Math.round(Math.max(0.0d, Math.min(1.0d, readingUnavailable.fraction)) * 1000.0d));
            }
            progressBar.setProgressTintList(ColorStateList.valueOf(readingUnavailable.warn ? Ui.SIGNAL : Ui.ACCENT));
        }
    }

    private static void detach(View view) {
        ViewGroup viewGroup = (ViewGroup) view.getParent();
        if (viewGroup != null) {
            viewGroup.removeView(view);
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.currentPage >= 0) {
            showHub();
        } else {
            super.onBackPressed();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        ping();
        refreshMeters();
        refreshTarget();
        refreshInputBounds();
        if (!this.initialLoadDone) {
            this.initialLoadDone = true;
            loadProcesses();
            loadRemoved();
            loadDisplay();
            loadPower();
            loadSystemConfig();
            loadFlagNamespaces();
            refreshSettingRestoreButtons();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.recordPolling = false;
        this.bugreportPolling = false;
        this.ui.removeCallbacks(this.recordPoller);
        this.ui.removeCallbacks(this.bugreportPoller);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.recordPolling = false;
        this.bugreportPolling = false;
        this.ui.removeCallbacks(this.recordPoller);
        this.ui.removeCallbacks(this.bugreportPoller);
        discardStagedApk();
        super.onDestroy();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void ping() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$ping$91();
            }
        }, "control-ping").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ping$91() {
        final ShellBridgeClient.Response responsePing = ShellBridgeClient.ping(this);
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda234
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$ping$90(responsePing);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$ping$90(ShellBridgeClient.Response response) {
        BridgeGate.State stateClassify = BridgeGate.classify(response.ok, response.bridgeVersion);
        this.lastBridgeState = stateClassify;
        refreshProtectedSwitch();
        if (stateClassify == BridgeGate.State.CURRENT) {
            this.bridgeStatus.setText("Bridge on — shell UID " + response.bridgeUid + ", governed allowlist " + BridgeGate.versionName(response.bridgeVersion) + ".");
            this.staleRow.setVisibility(8);
            return;
        }
        if (stateClassify == BridgeGate.State.STALE) {
            this.bridgeStatus.setText("Bridge is running old code (" + BridgeGate.versionName(response.bridgeVersion) + ").");
            this.staleRow.setVisibility(0);
            return;
        }
        this.bridgeStatus.setText("Deep view is off — restart after each reboot.");
        this.staleRow.setVisibility(8);
    }

    private void restartStaleBridge() {
        this.bridgeStatus.setText("Restarting the bridge…");
        this.staleRow.setVisibility(8);
        AdbStarter.restartStaleBridge(this, new AnonymousClass2());
    }

    /* JADX INFO: renamed from: app.control.launcher.DeepControlActivity$2, reason: invalid class name */
    class AnonymousClass2 implements AdbStarter.Callback {
        AnonymousClass2() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            DeepControlActivity.this.bridgeStatus.setText(str);
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onStatus(final String str) {
            DeepControlActivity.this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onStatus$0(str);
                }
            });
        }

        @Override // app.control.launcher.AdbStarter.Callback
        public void onDone(boolean z, final String str) {
            DeepControlActivity.this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$2$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onDone$1(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(String str) {
            DeepControlActivity.this.bridgeStatus.setText(str);
            DeepControlActivity.this.ping();
            DeepControlActivity.this.refreshTarget();
        }
    }

    private void pickApp() {
        final List<InstalledApps.Entry> listAll = InstalledApps.all(this);
        String[] strArr = new String[listAll.size()];
        for (int i = 0; i < listAll.size(); i++) {
            strArr[i] = listAll.get(i).label + " · " + listAll.get(i).pkg;
        }
        Ui.dialogBuilder(this).setTitle("Choose target app").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda56
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                DeepControlActivity.this.lambda$pickApp$92(listAll, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pickApp$92(List list, DialogInterface dialogInterface, int i) {
        this.packageInput.setText(((InstalledApps.Entry) list.get(i)).pkg);
        refreshTarget();
    }

    private boolean overrideOn() {
        return Prefs.get(this).getBoolean(Prefs.KEY_PROTECTED_OVERRIDE, false);
    }

    private void refreshProtectedSwitch() {
        String str;
        if (this.protectedHeader == null || this.protectedSwitch == null || this.protectedStatus == null) {
            return;
        }
        boolean zOverrideOn = overrideOn();
        this.protectedHeader.setText("Protected packages — " + (zOverrideOn ? "ON" : "OFF"));
        boolean z = true;
        this.syncingProtectedSwitch = true;
        this.protectedSwitch.setChecked(zOverrideOn);
        this.syncingProtectedSwitch = false;
        if (this.lastBridgeState != BridgeGate.State.CURRENT) {
            z = false;
        }
        this.protectedSwitch.setEnabled(z);
        if (this.lastBridgeState == BridgeGate.State.STALE) {
            this.protectedStatus.setText("Needs the current bridge (v20).");
            str = "Needs the current bridge";
        } else if (this.lastBridgeState == BridgeGate.State.NOT_RUNNING) {
            this.protectedStatus.setText("Needs the bridge running.");
            str = "Needs the bridge running";
        } else if (this.lastBridgeState == BridgeGate.State.UNKNOWN) {
            this.protectedStatus.setText("Checking the bridge…");
            str = "Checking the bridge…";
        } else {
            this.protectedStatus.setText(zOverrideOn ? ProtectedOverride.switchOnText() : ProtectedOverride.switchOffText());
            str = zOverrideOn ? "On" : "Off";
        }
        if (this.hubProtectedLine != null) {
            this.hubProtectedLine.setText(str);
        }
    }

    private void onProtectedToggle(boolean z) {
        if (!z) {
            Prefs.get(this).edit().putBoolean(Prefs.KEY_PROTECTED_OVERRIDE, false).apply();
            BridgeControl.logOverrideToggle(this, BridgeControl.ORIGIN_UI, false);
            refreshProtectedSwitch();
        } else {
            this.syncingProtectedSwitch = true;
            this.protectedSwitch.setChecked(false);
            this.syncingProtectedSwitch = false;
            strongConfirm(ProtectedOverride.switchConfirmTitle(), ProtectedOverride.switchConfirmBody(), "Allow protected disables", new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda199
                @Override // java.lang.Runnable
                public final void run() {
                    DeepControlActivity.this.lambda$onProtectedToggle$93();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onProtectedToggle$93() {
        Prefs.get(this).edit().putBoolean(Prefs.KEY_PROTECTED_OVERRIDE, true).apply();
        BridgeControl.logOverrideToggle(this, BridgeControl.ORIGIN_UI, true);
        refreshProtectedSwitch();
    }

    private String targetPackage() {
        String strTrim = this.packageInput.getText().toString().trim();
        if (strTrim.isEmpty()) {
            Toast.makeText(this, "Choose or type a target package first.", 1).show();
            return null;
        }
        return strTrim;
    }

    private String targetName(String str) {
        return InstalledApps.label(this, str) + " (" + str + ")";
    }

    /* JADX WARN: Code duplicated, block: B:17:0x003b A[Catch: Exception -> 0x0046, TRY_LEAVE, TryCatch #0 {Exception -> 0x0046, blocks: (B:11:0x001f, B:13:0x0025, B:16:0x002c, B:17:0x003b), top: B:24:0x001f }] */
    private void syncTargetSwitch() {
        if (this.targetEnabledSwitch == null) {
            return;
        }
        String strTrim = this.packageInput == null ? null : this.packageInput.getText().toString().trim();
        this.syncingTargetSwitch = true;
        if (strTrim == null) {
            this.targetEnabledSwitch.setChecked(true);
            this.targetEnabledSwitch.setEnabled(false);
        } else {
            try {
                if (strTrim.isEmpty() || ProtectedOverride.isOwnPackage(strTrim)) {
                    this.targetEnabledSwitch.setChecked(true);
                    this.targetEnabledSwitch.setEnabled(false);
                } else {
                    this.targetEnabledSwitch.setChecked(packageEnabled(strTrim));
                    this.targetEnabledSwitch.setEnabled(true);
                }
            } catch (Exception e) {
                this.targetEnabledSwitch.setChecked(true);
                this.targetEnabledSwitch.setEnabled(false);
            }
        }
        this.syncingTargetSwitch = false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void refreshTarget() {
        syncTargetSwitch();
        String strTrim = this.packageInput.getText().toString().trim();
        if (strTrim.isEmpty()) {
            this.targetStatus.setText("No target selected.");
            return;
        }
        try {
            ApplicationInfo applicationInfo = getPackageManager().getApplicationInfo(strTrim, 0);
            boolean zPackageEnabled = packageEnabled(strTrim);
            this.targetStatus.setText(targetName(strTrim) + StringUtils.LF + ((applicationInfo.flags & 1) != 0 ? "System app" : "User app") + " · currently " + (zPackageEnabled ? "enabled" : "disabled") + (BridgeControl.REFUSE_ALL.contains(strTrim) ? "\nProtected by the bridge refuse-list." : ""));
        } catch (Exception e) {
            this.targetStatus.setText("That package is not installed on this phone.");
        }
    }

    private boolean packageEnabled(String str) throws Exception {
        int applicationEnabledSetting = getPackageManager().getApplicationEnabledSetting(str);
        return (applicationEnabledSetting == 2 || applicationEnabledSetting == 3 || applicationEnabledSetting == 4) ? false : true;
    }

    private boolean isSystemApp(String str) {
        try {
            return (getPackageManager().getApplicationInfo(str, 0).flags & 1) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void choosePermission(final boolean z) {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        Ui.dialogBuilder(this).setTitle((z ? "Grant" : "Revoke") + " which permission?").setItems(BridgeControl.PERMISSION_LABELS, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda52
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$choosePermission$95(strTargetPackage, z, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$choosePermission$95(final String str, final boolean z, DialogInterface dialogInterface, int i) {
        String str2;
        final String str3 = BridgeControl.PERMISSIONS[i];
        String str4 = BridgeControl.PERMISSION_LABELS[i];
        try {
            str2 = getPackageManager().checkPermission(str3, str) == 0 ? "granted" : "denied";
        } catch (Exception e) {
            str2 = null;
        }
        confirmJournaled(false, (z ? "Grant " : "Revoke ") + str4 + (z ? " to " : " from ") + targetName(str) + "?", "The bridge will ask Android's package manager to " + (z ? "grant" : "revoke") + StringUtils.SPACE + str3 + ".", z ? "Grant" : "Revoke", draft(z ? "GRANT_PERMISSION" : "REVOKE_PERMISSION", targetName(str), str2, z ? "granted" : "denied", str, null, null, str3), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda34
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$choosePermission$94(z, str, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$choosePermission$94(boolean z, String str, String str2) {
        if (z) {
            return BridgeControl.grantPermission(this, BridgeControl.ORIGIN_UI, str, str2);
        }
        return BridgeControl.revokePermission(this, BridgeControl.ORIGIN_UI, str, str2);
    }

    private void chooseAppOp() {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        Ui.dialogBuilder(this).setTitle("Set which AppOp for " + targetName(strTargetPackage) + "?").setItems(BridgeControl.APP_OP_LABELS, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda64
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$chooseAppOp$100(strTargetPackage, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseAppOp$100(final String str, DialogInterface dialogInterface, final int i) {
        final String str2 = BridgeControl.APP_OPS[i];
        Ui.dialogBuilder(this).setTitle("Mode for " + BridgeControl.APP_OP_LABELS[i]).setItems(BridgeControl.APP_OP_MODES, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda4
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                DeepControlActivity.this.lambda$chooseAppOp$99(str, str2, i, dialogInterface2, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseAppOp$99(final String str, final String str2, final int i, DialogInterface dialogInterface, int i2) {
        final String str3 = BridgeControl.APP_OP_MODES[i2];
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda228
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseAppOp$98(str, str2, str3, i);
            }
        }, "bridge-appops").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseAppOp$98(final String str, final String str2, final String str3, final int i) {
        ShellBridgeClient.Response responseAppOps = ShellBridgeClient.appOps(this, str);
        final String appOpMode = responseAppOps.ok ? BridgeOps.parseAppOpMode(responseAppOps.text, str2) : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda226
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseAppOp$97(str, appOpMode, str3, str2, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseAppOp$97(final String str, String str2, final String str3, final String str4, int i) {
        confirmJournaled(false, "Set " + BridgeControl.APP_OP_LABELS[i] + " to " + str3 + " for " + targetName(str) + "?", "The bridge writes this one AppOp policy only.", "Set AppOp", draft("SET_APP_OP", targetName(str), str2, str3, str, null, null, str4), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda192
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$chooseAppOp$96(str, str4, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$chooseAppOp$96(String str, String str2, String str3) {
        return BridgeControl.setAppOp(this, BridgeControl.ORIGIN_UI, str, str2, str3);
    }

    private void toggleEnabled() {
        String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        toggleEnabledFor(strTargetPackage);
    }

    private void toggleEnabledFor(String str) {
        try {
            enableDisableFlow(str, !packageEnabled(str), null);
        } catch (Exception e) {
            Toast.makeText(this, "That package is not installed.", 1).show();
        }
    }

    private void enableDisableFlow(final String str, final boolean z, ChangeJournal.Entry entry) {
        boolean z2;
        String str2;
        String strDisableConfirmBody;
        try {
            boolean zPackageEnabled = packageEnabled(str);
            String str3 = (z ? "Enable " : "Disable ") + targetName(str) + "?";
            if (ProtectedOverride.isOwnPackage(str)) {
                runCall(str3, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda90
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$enableDisableFlow$101(str, z);
                    }
                });
                return;
            }
            boolean zIsProtected = ProtectedOverride.isProtected(str);
            boolean z3 = false;
            boolean z4 = zIsProtected && overrideOn();
            if (!z && (isSystemApp(str) || BridgeControl.REFUSE_DESTRUCTIVE.contains(str))) {
                z3 = true;
            }
            if (zIsProtected && z4) {
                if (z) {
                    strDisableConfirmBody = ProtectedOverride.enableConfirmBody(str);
                } else {
                    strDisableConfirmBody = ProtectedOverride.disableConfirmBody(str);
                }
                str2 = strDisableConfirmBody;
                z2 = true;
            } else {
                String str4 = "The app becomes available to open and run again.";
                if (zIsProtected) {
                    String strRefuseReason = ProcessRules.refuseReason(str);
                    if (!z) {
                        str4 = "The app is disabled: it cannot run until re-enabled. Its data is not deleted.";
                    }
                    str2 = "The bridge will refuse this — " + strRefuseReason + " Turn on the Protected packages switch to allow disabling protected packages.\n\n" + str4;
                    z2 = z3;
                } else {
                    if (!z) {
                        str4 = "The app is disabled: it cannot run until re-enabled. Its data is not deleted.";
                    }
                    z2 = z3;
                    str2 = str4;
                }
            }
            BridgeCall bridgeCall = new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda91
                @Override // app.control.launcher.DeepControlActivity.BridgeCall
                public final ShellBridgeClient.Response run() {
                    return DeepControlActivity.this.lambda$enableDisableFlow$102(str, z);
                }
            };
            if (entry != null) {
                confirmRestore(z2, str3, str2, z ? "Enable" : "Disable", entry, bridgeCall, null);
            } else {
                confirmJournaled(z2, str3, str2, z ? "Enable" : "Disable", draft(ProtectedOverride.OVERRIDE_OP, targetName(str), String.valueOf(zPackageEnabled), String.valueOf(z), str, null, null, null), bridgeCall);
            }
        } catch (Exception e) {
            Toast.makeText(this, "That package is not installed.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$enableDisableFlow$101(String str, boolean z) {
        return BridgeControl.setAppEnabled(this, BridgeControl.ORIGIN_UI, str, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$enableDisableFlow$102(String str, boolean z) {
        return BridgeControl.setAppEnabled(this, BridgeControl.ORIGIN_UI, str, z);
    }

    private void chooseTimeout() {
        final String[] strArr = {"30 seconds", "1 minute", "2 minutes", "5 minutes", "10 minutes", "30 minutes"};
        final String[] strArr2 = {"30000", "60000", "120000", "300000", "600000", "1800000"};
        Ui.dialogBuilder(this).setTitle("Screen timeout").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda10
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$chooseTimeout$106(strArr2, strArr, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseTimeout$106(String[] strArr, final String[] strArr2, DialogInterface dialogInterface, final int i) {
        final String str = strArr[i];
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda31
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseTimeout$105(str, strArr2, i);
            }
        }, "bridge-setting-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseTimeout$105(final String str, final String[] strArr, final int i) {
        ShellBridgeClient.Response response = ShellBridgeClient.settingGet(this, "system", "screen_off_timeout");
        final String strTrim = response.ok ? response.text.trim() : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda200
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseTimeout$104(strTrim, str, strArr, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseTimeout$104(String str, final String str2, String[] strArr, int i) {
        String str3;
        String str4 = (str == null || "null".equals(str)) ? null : str;
        if (str == null) {
            str3 = "The previous value could not be read.";
        } else {
            str3 = "The setting was not set before this app changed it — restoring it would need a delete the bridge does not offer.";
        }
        confirmJournaled(false, "Set the screen timeout to " + strArr[i] + "?", "This is the one named system setting exposed on this screen.", "Set timeout", draft(ChangeJournal.OP_LAUNCHER_SETTING, "Screen timeout", str4, str2, str3, null, "system", "screen_off_timeout", null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda72
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$chooseTimeout$103(str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$chooseTimeout$103(String str) {
        return BridgeControl.setLauncherSetting(this, BridgeControl.ORIGIN_UI, "screen_off_timeout", str);
    }

    private void uninstallTarget() {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        confirmJournaled(isSystemApp(strTargetPackage) || BridgeControl.REFUSE_DESTRUCTIVE.contains(strTargetPackage), "Uninstall " + targetName(strTargetPackage) + " for user 0?", "This removes the app for the owner user only. Its files stay on the phone, and Restore (below) brings it back. The app's data for user 0 is removed.", "Uninstall", draft("UNINSTALL_USER", targetName(strTargetPackage), "installed", "removed", strTargetPackage, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda12
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$uninstallTarget$107(strTargetPackage);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda13(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$uninstallTarget$107(String str) {
        return BridgeControl.uninstallUser(this, BridgeControl.ORIGIN_UI, str);
    }

    private void suspendTarget(final boolean z) {
        String str;
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        Draft draft = draft(z ? "SUSPEND_APP" : "UNSUSPEND_APP", targetName(strTargetPackage), null, z ? "suspended" : "unsuspended", "Whether the app was suspended before could not be read — use Suspend / Unsuspend here to change it.", strTargetPackage, null, null, null);
        String str2 = (z ? "Suspend " : "Unsuspend ") + targetName(strTargetPackage) + "?";
        if (z) {
            str = "A suspended app cannot run until it is unsuspended. Some builds refuse suspending — a refusal is reported with Android's own words.";
        } else {
            str = "The app can run again.";
        }
        confirmJournaled(false, str2, str, z ? "Suspend" : "Unsuspend", draft, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda219
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$suspendTarget$108(strTargetPackage, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$suspendTarget$108(String str, boolean z) {
        return BridgeControl.suspendApp(this, BridgeControl.ORIGIN_UI, str, z);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadRemoved() {
        this.removedStatus.setText("Loading…");
        this.removedRows.removeAllViews();
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda89
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadRemoved$110();
            }
        }, "bridge-removed").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRemoved$110() {
        final String str;
        ShellBridgeClient.Response responseListRemoved = ShellBridgeClient.listRemoved(this);
        final ArrayList arrayList = new ArrayList();
        if (!responseListRemoved.ok) {
            str = responseListRemoved.error;
        } else {
            if (!responseListRemoved.text.trim().isEmpty()) {
                for (String str2 : responseListRemoved.text.split("\\n")) {
                    String strTrim = str2.trim();
                    if (!strTrim.isEmpty()) {
                        arrayList.add(strTrim);
                    }
                }
            }
            str = null;
        }
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda198
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadRemoved$109(str, arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadRemoved$109(String str, List list) {
        if (str != null) {
            this.removedStatus.setText("Removed apps are unavailable.\n" + str);
            return;
        }
        if (list.isEmpty()) {
            this.removedStatus.setText("No apps are removed for user 0.");
            return;
        }
        this.removedStatus.setText(list.size() + " removed app" + (list.size() == 1 ? "" : "s") + " — Restore brings one back.");
        Iterator it = list.iterator();
        while (it.hasNext()) {
            this.removedRows.addView(removedRowView((String) it.next()));
        }
    }

    private View removedRowView(final String str) {
        LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, InstalledApps.label(this, str) + StringUtils.LF + str, 14.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        linearLayoutRow.addView(textViewText);
        Button buttonSmallButton = Ui.smallButton(this, "Restore");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda207
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$removedRowView$112(str, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$removedRowView$112(final String str, View view) {
        confirm(false, "Restore " + str + " for user 0?", "The app becomes available to open and run again.", "Restore", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda55
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$removedRowView$111(str);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda13(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$removedRowView$111(String str) {
        return BridgeControl.installExisting(this, BridgeControl.ORIGIN_UI, str);
    }

    private void pickApk() {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("application/vnd.android.package-archive");
        intent.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        try {
            startActivityForResult(intent, REQ_PICK_APK);
        } catch (Exception e) {
            Toast.makeText(this, "No file picker is available on this phone.", 1).show();
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i != REQ_PICK_APK || i2 != -1 || intent == null) {
            return;
        }
        ArrayList<Uri> arrayList = new ArrayList<>();
        if (intent.getClipData() != null) {
            for (int i3 = 0; i3 < intent.getClipData().getItemCount(); i3++) {
                Uri uri = intent.getClipData().getItemAt(i3).getUri();
                if (uri != null) {
                    arrayList.add(uri);
                }
            }
        }
        if (arrayList.isEmpty() && intent.getData() != null) {
            arrayList.add(intent.getData());
        }
        if (arrayList.isEmpty()) {
            return;
        }
        if (arrayList.size() != 1) {
            prepareStagedApkSet(arrayList);
        } else {
            prepareStagedApk(arrayList.get(0));
        }
    }

    private void prepareStagedApk(final Uri uri) {
        scrollToResult();
        this.output.setText("Install an APK file\n\nReading the picked file…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda35
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$prepareStagedApk$117(uri);
            }
        }, "bridge-stage-apk").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    // M2: reconstructed from dex294 bytecode. jadx duplicated the common
    // error/post tail into the try-with-resources catch blocks (WARN
    // B:104/B:105/B:112/B:132 EXC_TOP_SPLITTER, multi-variable type
    // inference failed), dropping the catch variable (e) and leaving the
    // e3/e4/e6 error paths with no UI post at all. Bytecode is one
    // try/catch around the whole staging, then a single post: on success
    // error=null and stage/path are set; on error the staged Uri is
    // deleted best-effort, the cache file is deleted, stage/path are
    // null, and pkg/version keep whatever was read before the failure.
    public /* synthetic */ void lambda$prepareStagedApk$117(Uri uri) {
        File file = null;
        String pkg = null;
        String version = null;
        String stageName = null;
        String path = null;
        Uri stagedUri = null;
        String error = null;
        try {
            file = new File(getCacheDir(), "inspect-" + System.currentTimeMillis() + ".apk");
            try (InputStream inputStreamOpenInputStream = getContentResolver().openInputStream(uri);
                 FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                if (inputStreamOpenInputStream == null) {
                    throw new Exception("The picked file could not be opened.");
                }
                byte[] bArr = new byte[8192];
                while (true) {
                    int i = inputStreamOpenInputStream.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    fileOutputStream.write(bArr, 0, i);
                }
            }
            String[] strArrManifestPackageSplit = manifestPackageSplit(file);
            if (strArrManifestPackageSplit != null && strArrManifestPackageSplit[1] != null && !strArrManifestPackageSplit[1].isEmpty()) {
                throw new Exception("That file is a split APK (" + strArrManifestPackageSplit[0] + ", split " + strArrManifestPackageSplit[1] + "). A lone split cannot install -- Android needs the base APK + every split together in one session. Pick the whole set at once (long-press to multi-select), or use the Repackage screen's install buttons, which always send base+splits together.");
            }
            PackageInfo packageArchiveInfo = getPackageManager().getPackageArchiveInfo(file.getAbsolutePath(), 0);
            if (packageArchiveInfo == null || packageArchiveInfo.packageName == null) {
                throw new Exception("That file is not an Android package (APK).");
            }
            pkg = packageArchiveInfo.packageName;
            version = packageArchiveInfo.versionName;
            byte[] bArr2 = new byte[8];
            new SecureRandom().nextBytes(bArr2);
            StringBuilder sb = new StringBuilder(16);
            for (int i2 = 0; i2 < 8; i2++) {
                sb.append(String.format("%02x", Integer.valueOf(bArr2[i2] & 255)));
            }
            stageName = BridgeOps.stageFileName(sb.toString());
            ContentValues contentValues = new ContentValues();
            contentValues.put("_display_name", stageName);
            contentValues.put("mime_type", "application/vnd.android.package-archive");
            contentValues.put("relative_path", Environment.DIRECTORY_DOWNLOADS);
            stagedUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
            if (stagedUri == null) {
                throw new Exception("The staged copy could not be created.");
            }
            try (FileInputStream fileInputStream = new FileInputStream(file);
                 OutputStream outputStreamOpenOutputStream = getContentResolver().openOutputStream(stagedUri)) {
                if (outputStreamOpenOutputStream == null) {
                    throw new Exception("The staged copy could not be written.");
                }
                byte[] bArr3 = new byte[8192];
                while (true) {
                    int i3 = fileInputStream.read(bArr3);
                    if (i3 <= 0) {
                        break;
                    }
                    outputStreamOpenOutputStream.write(bArr3, 0, i3);
                }
            }
            path = "/sdcard/Download/" + stageName;
        } catch (Exception e) {
            error = e.getMessage() == null ? "The file could not be prepared." : e.getMessage();
            if (stagedUri != null) {
                try {
                    getContentResolver().delete(stagedUri, null, null);
                } catch (Exception ignored) {
                }
            }
            if (file != null) {
                file.delete();
            }
            stageName = null;
            path = null;
        }
        final String strError = error;
        final Uri uriStaged = stagedUri;
        final File fileCache = file;
        final String strPath = path;
        final String strPkg = pkg;
        final String strStageName = stageName;
        final String strVersion = version;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda197
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$prepareStagedApk$116(strError, uriStaged, fileCache, strPath, strPkg, strStageName, strVersion);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApk$116(String str, Uri uri, File file, String str2, String str3, String str4, String str5) {
        if (str != null) {
            this.output.setText("Install an APK file\n\nRefused / failed: " + str);
            return;
        }
        this.stagedApkUri = uri;
        this.stagedCacheFile = file;
        this.stagedApkPath = str2;
        this.stagedApkPkg = str3;
        Ui.dialogBuilder(this).setTitle("Install this APK?").setMessage("File: " + str4 + "\nPackage: " + str3 + (str5 == null ? "" : "\nVersion: " + str5) + "\n\nThe bridge will install it with `pm install -r`. An existing install of the same package is replaced. This attempt will be written to the audit log.").setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda80
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$prepareStagedApk$113(dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda81
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                DeepControlActivity.this.lambda$prepareStagedApk$114(dialogInterface);
            }
        }).setPositiveButton("Install", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda82
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$prepareStagedApk$115(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApk$113(DialogInterface dialogInterface, int i) {
        discardStagedApk();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApk$114(DialogInterface dialogInterface) {
        discardStagedApk();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApk$115(DialogInterface dialogInterface, int i) {
        installStagedApk();
    }

    // M2: try-with-resources restored from dex294 bytecode (jadx WARN
    // B:69 EXC_TOP_SPLITTER left a misplaced close/throw inside the copy
    // loop, an unreported `throw Throwable`, and an unreachable return).
    // Any Exception anywhere -> null.
    private String[] manifestPackageSplit(File file) {
        try (ZipFile zipFile = new ZipFile(file)) {
            ZipEntry entry = zipFile.getEntry("AndroidManifest.xml");
            if (entry == null) {
                return null;
            }
            byte[] byteArray;
            try (InputStream inputStream = zipFile.getInputStream(entry);
                 ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                byte[] bArr = new byte[16384];
                while (true) {
                    int i = inputStream.read(bArr);
                    if (i <= 0) {
                        break;
                    }
                    byteArrayOutputStream.write(bArr, 0, i);
                }
                byteArray = byteArrayOutputStream.toByteArray();
            }
            BinXml.Element elementRoot = BinXml.parse(byteArray).root();
            if (elementRoot == null) {
                return null;
            }
            BinXml.Attr attr = elementRoot.attr("package");
            BinXml.Attr attr2 = elementRoot.attr("split");
            if (attr2 == null) {
                attr2 = elementRoot.androidAttr("split");
            }
            if (attr != null && !attr.displayValue().isEmpty()) {
                return new String[]{attr.displayValue(), attr2 == null ? null : attr2.displayValue()};
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void prepareStagedApkSet(final List<Uri> list) {
        scrollToResult();
        this.output.setText("Install APK set (base + splits)\n\nReading " + list.size() + " picked files…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda68
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$prepareStagedApkSet$122(list);
            }
        }, "bridge-stage-apk-set").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    // M2: reconstructed from dex294 bytecode. jadx duplicated the common
    // error tail into the try-with-resources catch blocks (WARN
    // B:126/B:127/B:131/B:144), dropping the catch variable (e), leaving
    // one copy of the tail in the success path of the copy loop, and
    // swallowing errors in the validation/staging catches with no post.
    // Bytecode is one try/catch around copy+validate+stage, then a single
    // post: on error every staged Uri is deleted best-effort, the cache
    // files are deleted, all three lists are cleared, and pkg/setDesc
    // keep whatever was computed before the failure (null if earlier).
    public /* synthetic */ void lambda$prepareStagedApkSet$122(List list) {
        final ArrayList<File> cacheFiles = new ArrayList<>();
        final ArrayList<Uri> stagedUris = new ArrayList<>();
        final ArrayList<String> stagedPaths = new ArrayList<>();
        String pkg = null;
        String setDesc = null;
        String error = null;
        try {
            ArrayList<String[]> manifests = new ArrayList<>();
            for (int i = 0; i < list.size(); i++) {
                File file = new File(getCacheDir(), "inspect-set-" + System.currentTimeMillis() + "-" + i + ".apk");
                try (InputStream inputStreamOpenInputStream = getContentResolver().openInputStream((Uri) list.get(i));
                     FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                    if (inputStreamOpenInputStream == null) {
                        throw new Exception("Picked file " + (i + 1) + " could not be opened.");
                    }
                    byte[] bArr = new byte[8192];
                    while (true) {
                        int i3 = inputStreamOpenInputStream.read(bArr);
                        if (i3 <= 0) {
                            break;
                        }
                        fileOutputStream.write(bArr, 0, i3);
                    }
                }
                cacheFiles.add(file);
                String[] strArrManifestPackageSplit = manifestPackageSplit(file);
                if (strArrManifestPackageSplit == null) {
                    throw new Exception("Picked file " + (i + 1) + " is not an Android package (no readable AndroidManifest.xml).");
                }
                manifests.add(strArrManifestPackageSplit);
            }
            HashSet<String> splitNames = new HashSet<>();
            StringBuilder sb = new StringBuilder();
            int bases = 0;
            for (String[] strArr : manifests) {
                if (pkg == null) {
                    pkg = strArr[0];
                } else if (!pkg.equals(strArr[0])) {
                    throw new Exception("Mixed packages in set: " + pkg + " and " + strArr[0] + " -- one session installs one app (base + its splits).");
                }
                if (strArr[1] == null || strArr[1].isEmpty()) {
                    bases++;
                    sb.append("base ");
                } else {
                    if (!splitNames.add(strArr[1])) {
                        throw new Exception("Duplicate split " + strArr[1] + " in set -- Android refuses two APKs for one split.");
                    }
                    sb.append(strArr[1]).append(' ');
                }
            }
            if (bases == 0) {
                throw new Exception("No base APK in the picked set (only splits of " + pkg + "). A lone split cannot install; include the base APK with its splits.");
            }
            if (bases > 1) {
                throw new Exception(bases + " base APKs in the picked set for " + pkg + " -- exactly one base plus its splits.");
            }
            setDesc = sb.toString().trim();
            byte[] bArr2 = new byte[8];
            new SecureRandom().nextBytes(bArr2);
            StringBuilder sb2 = new StringBuilder(16);
            for (int i5 = 0; i5 < 8; i5++) {
                sb2.append(String.format("%02x", Integer.valueOf(bArr2[i5] & 255)));
            }
            String relativePath = Environment.DIRECTORY_DOWNLOADS + "/Control Repack/stage-" + String.valueOf(sb2);
            for (int i6 = 0; i6 < cacheFiles.size(); i6++) {
                String stagedName = ArchiveStreamFactory.APK + i6 + ".apk";
                ContentValues contentValues = new ContentValues();
                contentValues.put("_display_name", stagedName);
                contentValues.put("mime_type", "application/vnd.android.package-archive");
                contentValues.put("relative_path", relativePath);
                Uri uriInsert = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues);
                if (uriInsert == null) {
                    throw new Exception("Staged copy " + (i6 + 1) + " could not be created.");
                }
                stagedUris.add(uriInsert);
                try (FileInputStream fileInputStream = new FileInputStream(cacheFiles.get(i6));
                     OutputStream outputStreamOpenOutputStream = getContentResolver().openOutputStream(uriInsert)) {
                    if (outputStreamOpenOutputStream == null) {
                        throw new Exception("Staged copy " + (i6 + 1) + " could not be written.");
                    }
                    byte[] bArr3 = new byte[8192];
                    while (true) {
                        int i7 = fileInputStream.read(bArr3);
                        if (i7 <= 0) {
                            break;
                        }
                        outputStreamOpenOutputStream.write(bArr3, 0, i7);
                    }
                }
                stagedPaths.add("/sdcard/Download/Control Repack/stage-" + String.valueOf(sb2) + SharePayload.PAGE_PATH + stagedName);
            }
        } catch (Exception e) {
            error = e.getMessage() == null ? "The set could not be prepared." : e.getMessage();
            for (Uri stagedUri : stagedUris) {
                try {
                    getContentResolver().delete(stagedUri, null, null);
                } catch (Exception ignored) {
                }
            }
            for (File cacheFile : cacheFiles) {
                cacheFile.delete();
            }
            stagedUris.clear();
            cacheFiles.clear();
            stagedPaths.clear();
        }
        final String strError = error;
        final String strPkg = pkg;
        final String strSetDesc = setDesc;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda230
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$prepareStagedApkSet$121(strError, stagedUris, cacheFiles, stagedPaths, strPkg, strSetDesc);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApkSet$121(String str, List list, List list2, List list3, String str2, String str3) {
        if (str != null) {
            this.output.setText("Install APK set\n\nRefused / failed: " + str);
            return;
        }
        this.stagedSetUris.clear();
        this.stagedSetUris.addAll(list);
        this.stagedSetCache.clear();
        this.stagedSetCache.addAll(list2);
        this.stagedSetPaths = list3;
        this.stagedApkPkg = str2;
        Ui.dialogBuilder(this).setTitle("Install this APK set?").setMessage("Package: " + str2 + "\nSet: " + str3 + "\n\nThe bridge installs base + splits together in one `pm install-multiple -r -d` session. An existing install of the same package is replaced. This attempt will be written to the audit log.").setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda47
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$prepareStagedApkSet$118(dialogInterface, i);
            }
        }).setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda48
            @Override // android.content.DialogInterface.OnCancelListener
            public final void onCancel(DialogInterface dialogInterface) {
                DeepControlActivity.this.lambda$prepareStagedApkSet$119(dialogInterface);
            }
        }).setPositiveButton("Install set", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda49
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$prepareStagedApkSet$120(dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApkSet$118(DialogInterface dialogInterface, int i) {
        discardStagedSet();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApkSet$119(DialogInterface dialogInterface) {
        discardStagedSet();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$prepareStagedApkSet$120(DialogInterface dialogInterface, int i) {
        installStagedSet();
    }

    private void installStagedSet() {
        final List<String> list = this.stagedSetPaths;
        final String str = this.stagedApkPkg;
        if (list == null || list.isEmpty()) {
            return;
        }
        lambda$confirmJournaled$206("Install " + str + " (base+splits)", cannotUndoDraft("INSTALL_MULTIPLE", str, "An installed app can only be removed with Uninstall — there is no undo that restores the previous state.", str, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda267
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$installStagedSet$123(list, str);
            }
        }, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda268
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.discardStagedSet();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$installStagedSet$123(List list, String str) {
        return BridgeControl.installMultiple(this, BridgeControl.ORIGIN_UI, list, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void discardStagedSet() {
        Iterator<Uri> it = this.stagedSetUris.iterator();
        while (it.hasNext()) {
            try {
                getContentResolver().delete(it.next(), null, null);
            } catch (Exception e) {
            }
        }
        this.stagedSetUris.clear();
        Iterator<File> it2 = this.stagedSetCache.iterator();
        while (it2.hasNext()) {
            it2.next().delete();
        }
        this.stagedSetCache.clear();
        this.stagedSetPaths = null;
    }

    private void installStagedApk() {
        final String str = this.stagedApkPath;
        final String str2 = this.stagedApkPkg;
        lambda$confirmJournaled$206("Install " + str2, cannotUndoDraft("INSTALL_APK", str2, "An installed app can only be removed with Uninstall — there is no undo that restores the previous state.", str2, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda43
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$installStagedApk$124(str, str2);
            }
        }, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda44
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.discardStagedApk();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$installStagedApk$124(String str, String str2) {
        return BridgeControl.installApk(this, BridgeControl.ORIGIN_UI, str, str2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void discardStagedApk() {
        if (this.stagedApkUri != null) {
            try {
                getContentResolver().delete(this.stagedApkUri, null, null);
            } catch (Exception e) {
            }
            this.stagedApkUri = null;
        }
        if (this.stagedCacheFile != null) {
            this.stagedCacheFile.delete();
            this.stagedCacheFile = null;
        }
        this.stagedApkPath = null;
        this.stagedApkPkg = null;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadDisplay() {
        this.wmStatus.setText("Loading…");
        this.nightStatus.setText("Night mode: loading…");
        for (TextView textView : this.settingValues) {
            textView.setText("…");
        }
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda257
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadDisplay$128();
            }
        }, "bridge-display").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadDisplay$128() {
        ShellBridgeClient.Response responseWmGet = ShellBridgeClient.wmGet(this);
        final BridgeOps.WmState wmState = responseWmGet.ok ? BridgeOps.parseWmState(responseWmGet.text) : null;
        final String str = responseWmGet.ok ? null : responseWmGet.error;
        if (wmState != null) {
            recordOriginals(wmState);
        }
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda37
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadDisplay$125(wmState, str);
            }
        });
        // M2: jadx merged the per-iteration display string and the night-mode
        // string into one final variable and captured the loop counter;
        // split into per-iteration finals (same posts, same order).
        for (int i = 0; i < BridgeOps.SETTINGS.length; i++) {
            BridgeOps.SettingDef settingDef = BridgeOps.SETTINGS[i];
            ShellBridgeClient.Response response = ShellBridgeClient.settingGet(this, settingDef.namespace, settingDef.key);
            final String strSettingDisplay = response.ok ? BridgeOps.settingDisplay(settingDef, response.text) : "unavailable";
            final int index = i;
            this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda38
                @Override // java.lang.Runnable
                public final void run() {
                    DeepControlActivity.this.lambda$loadDisplay$126(index, strSettingDisplay);
                }
            });
        }
        ShellBridgeClient.Response responseNightGet = ShellBridgeClient.nightGet(this);
        final String strNightModeDisplay = responseNightGet.ok ? BridgeOps.nightModeDisplay(responseNightGet.text.trim()) : "unavailable";
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda39
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadDisplay$127(strNightModeDisplay);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadDisplay$125(BridgeOps.WmState wmState, String str) {
        this.lastWmState = wmState;
        if (wmState == null) {
            this.wmStatus.setText("Display state is unavailable.\n" + str);
        } else {
            this.wmStatus.setText("Size: " + BridgeOps.wmDisplay(new BridgeOps.WmValue(wmState.sizePhysical, wmState.sizeOverride, ""), "could not be read") + "\nDensity: " + BridgeOps.wmDisplay(new BridgeOps.WmValue(wmState.densityPhysical, wmState.densityOverride, ""), "could not be read") + "\nOverscan: " + (wmState.overscan != null ? wmState.overscan : "could not be read"));
        }
        updateOriginalsLine();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadDisplay$126(int i, String str) {
        this.settingValues[i].setText(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadDisplay$127(String str) {
        this.nightStatus.setText("Night mode: " + str);
    }

    private void recordOriginals(BridgeOps.WmState wmState) {
        SharedPreferences sharedPreferences = Prefs.get(this);
        if (sharedPreferences.contains(Prefs.KEY_WM_ORIGINAL_SIZE)) {
            return;
        }
        String str = wmState.sizeOverride != null ? wmState.sizeOverride : wmState.sizePhysical;
        String str2 = wmState.densityOverride != null ? wmState.densityOverride : wmState.densityPhysical;
        SharedPreferences.Editor editorEdit = sharedPreferences.edit();
        if (str != null) {
            editorEdit.putString(Prefs.KEY_WM_ORIGINAL_SIZE, str);
        }
        if (str2 != null) {
            editorEdit.putString(Prefs.KEY_WM_ORIGINAL_DENSITY, str2);
        }
        if (wmState.overscan != null) {
            editorEdit.putString(Prefs.KEY_WM_ORIGINAL_OVERSCAN, wmState.overscan);
        }
        editorEdit.apply();
    }

    private void updateOriginalsLine() {
        String str;
        SharedPreferences sharedPreferences = Prefs.get(this);
        String string = sharedPreferences.getString(Prefs.KEY_WM_ORIGINAL_SIZE, null);
        String string2 = sharedPreferences.getString(Prefs.KEY_WM_ORIGINAL_DENSITY, null);
        String string3 = sharedPreferences.getString(Prefs.KEY_WM_ORIGINAL_OVERSCAN, null);
        boolean z = (string == null && string2 == null && string3 == null) ? false : true;
        this.wmResetButton.setEnabled(z);
        TextView textView = this.wmOriginals;
        if (z) {
            if (string == null) {
                string = "?";
            }
            if (string2 == null) {
                string2 = "?";
            }
            if (string3 == null) {
                string3 = "?";
            }
            str = "Originals: size " + string + " · density " + string2 + " · overscan " + string3;
        } else {
            str = "No originals recorded yet — they are recorded on the first successful read.";
        }
        textView.setText(str);
    }

    private void resetDisplay() {
        SharedPreferences sharedPreferences = Prefs.get(this);
        final String string = sharedPreferences.getString(Prefs.KEY_WM_ORIGINAL_SIZE, null);
        final String string2 = sharedPreferences.getString(Prefs.KEY_WM_ORIGINAL_DENSITY, null);
        final String string3 = sharedPreferences.getString(Prefs.KEY_WM_ORIGINAL_OVERSCAN, null);
        scrollToResult();
        this.output.setText("Reset display to originals\n\nWorking…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda256
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$resetDisplay$130(string, string2, string3);
            }
        }, "bridge-control").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetDisplay$130(String str, String str2, String str3) {
        ShellBridgeClient.Response responseWmSetDensity;
        String str4;
        ShellBridgeClient.Response responseWmSetSize;
        String str5;
        StringBuilder sb = new StringBuilder();
        String str6 = "recorded value unreadable";
        ShellBridgeClient.Response responseWmSetOverscan = null;
        if (str != null) {
            String[] strArrSplit = str.split("x");
            try {
                responseWmSetSize = BridgeControl.wmSetSize(this, BridgeControl.ORIGIN_UI, Integer.parseInt(strArrSplit[0]), Integer.parseInt(strArrSplit[1]));
            } catch (Exception e) {
                responseWmSetSize = null;
            }
            StringBuilder sbAppend = sb.append("Size: ");
            if (responseWmSetSize == null) {
                str5 = "recorded value unreadable";
            } else if (responseWmSetSize.ok) {
                str5 = responseWmSetSize.text;
            } else {
                str5 = "failed: " + responseWmSetSize.error;
            }
            sbAppend.append(str5).append(StringUtils.LF);
        } else {
            sb.append("Size: no original recorded — skipped.\n");
        }
        if (str2 != null) {
            try {
                responseWmSetDensity = BridgeControl.wmSetDensity(this, BridgeControl.ORIGIN_UI, Integer.parseInt(str2));
            } catch (Exception e2) {
                responseWmSetDensity = null;
            }
            StringBuilder sbAppend2 = sb.append("Density: ");
            if (responseWmSetDensity == null) {
                str4 = "recorded value unreadable";
            } else if (responseWmSetDensity.ok) {
                str4 = responseWmSetDensity.text;
            } else {
                str4 = "failed: " + responseWmSetDensity.error;
            }
            sbAppend2.append(str4).append(StringUtils.LF);
        } else {
            sb.append("Density: no original recorded — skipped.\n");
        }
        if (str3 != null) {
            String[] strArrSplit2 = str3.split(",");
            try {
                responseWmSetOverscan = BridgeControl.wmSetOverscan(this, BridgeControl.ORIGIN_UI, Integer.parseInt(strArrSplit2[0]), Integer.parseInt(strArrSplit2[1]), Integer.parseInt(strArrSplit2[2]), Integer.parseInt(strArrSplit2[3]));
            } catch (Exception e3) {
            }
            StringBuilder sbAppend3 = sb.append("Overscan: ");
            if (responseWmSetOverscan != null) {
                if (responseWmSetOverscan.ok) {
                    str6 = responseWmSetOverscan.text;
                } else {
                    str6 = "failed: " + responseWmSetOverscan.error;
                }
            }
            sbAppend3.append(str6).append(StringUtils.LF);
        } else {
            sb.append("Overscan: no original recorded — skipped.\n");
        }
        final String string = sb.toString();
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda202
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$resetDisplay$129(string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetDisplay$129(String str) {
        this.output.setText("Reset display to originals\n\n" + str);
        ping();
        loadDisplay();
    }

    private void setWmSize() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda183
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setWmSize$132();
            }
        }, "bridge-display").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setWmSize$132() {
        ShellBridgeClient.Response responseWmGet = ShellBridgeClient.wmGet(this);
        final BridgeOps.WmState wmState = responseWmGet.ok ? BridgeOps.parseWmState(responseWmGet.text) : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setWmSize$131(wmState);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: setWmSizeWith, reason: merged with bridge method [inline-methods] */
    public void lambda$setWmSize$131(BridgeOps.WmState wmState) {
        final String str;
        if (wmState == null) {
            str = null;
        } else {
            str = wmState.sizeOverride != null ? wmState.sizeOverride : wmState.sizePhysical;
        }
        int i = PsiphonShare.PSIPHON_SOCKS_PORT;
        int i2 = AudioModem.TAIL_SILENCE;
        if (str != null && str.contains("x")) {
            try {
                String[] strArrSplit = str.split("x");
                i = Integer.parseInt(strArrSplit[0]);
                i2 = Integer.parseInt(strArrSplit[1]);
            } catch (Exception e) {
            }
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        final EditText editTextInput = Ui.input(this, "Width");
        editTextInput.setInputType(2);
        editTextInput.setText(String.valueOf(i));
        linearLayoutColumn.addView(editTextInput);
        final EditText editTextInput2 = Ui.input(this, "Height");
        editTextInput2.setInputType(2);
        editTextInput2.setText(String.valueOf(i2));
        linearLayoutColumn.addView(editTextInput2);
        Ui.dialogBuilder(this).setTitle("Display size").setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Set size", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda73
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                DeepControlActivity.this.lambda$setWmSizeWith$134(editTextInput, editTextInput2, str, dialogInterface, i3);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setWmSizeWith$134(EditText editText, EditText editText2, String str, DialogInterface dialogInterface, int i) {
        try {
            final int i2 = Integer.parseInt(editText.getText().toString().trim());
            final int i3 = Integer.parseInt(editText2.getText().toString().trim());
            if (!BridgeOps.validSize(i2, i3)) {
                Toast.makeText(this, "Size is outside the allowed range.", 1).show();
            } else {
                confirmJournaled(false, "Set the display size to " + i2 + "x" + i3 + "?", "The screen resolution changes at once. If the screen looks wrong, use Reset to originals.", "Set size", draft("WM_SET_SIZE", "Display size", str, i2 + "x" + i3, null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda260
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$setWmSizeWith$133(i2, i3);
                    }
                }, new DeepControlActivity$$ExternalSyntheticLambda6(this));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Width and height must be whole numbers.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setWmSizeWith$133(int i, int i2) {
        return BridgeControl.wmSetSize(this, BridgeControl.ORIGIN_UI, i, i2);
    }

    private void setWmDensity() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda238
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setWmDensity$136();
            }
        }, "bridge-display").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setWmDensity$136() {
        ShellBridgeClient.Response responseWmGet = ShellBridgeClient.wmGet(this);
        final BridgeOps.WmState wmState = responseWmGet.ok ? BridgeOps.parseWmState(responseWmGet.text) : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda36
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setWmDensity$135(wmState);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: setWmDensityWith, reason: merged with bridge method [inline-methods] */
    public void lambda$setWmDensity$135(BridgeOps.WmState wmState) {
        final String str;
        if (wmState == null) {
            str = null;
        } else {
            str = wmState.densityOverride != null ? wmState.densityOverride : wmState.densityPhysical;
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        final EditText editTextInput = Ui.input(this, "Density, 120–640");
        editTextInput.setInputType(2);
        if (str != null) {
            editTextInput.setText(str);
        }
        linearLayoutColumn.addView(editTextInput);
        Ui.dialogBuilder(this).setTitle("Display density").setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Set density", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda45
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$setWmDensityWith$138(editTextInput, str, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setWmDensityWith$138(EditText editText, String str, DialogInterface dialogInterface, int i) {
        try {
            final int i2 = Integer.parseInt(editText.getText().toString().trim());
            if (!BridgeOps.validDensity(i2)) {
                Toast.makeText(this, "Density must be 120–640.", 1).show();
            } else {
                confirmJournaled(false, "Set the display density to " + i2 + "?", "Text and icons scale at once. If the screen looks wrong, use Reset to originals.", "Set density", draft("WM_SET_DENSITY", "Display density", str, String.valueOf(i2), null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda169
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$setWmDensityWith$137(i2);
                    }
                }, new DeepControlActivity$$ExternalSyntheticLambda6(this));
            }
        } catch (Exception e) {
            Toast.makeText(this, "Density must be a whole number.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setWmDensityWith$137(int i) {
        return BridgeControl.wmSetDensity(this, BridgeControl.ORIGIN_UI, i);
    }

    private void setWmOverscan() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda88
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setWmOverscan$140();
            }
        }, "bridge-display").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setWmOverscan$140() {
        ShellBridgeClient.Response responseWmGet = ShellBridgeClient.wmGet(this);
        final BridgeOps.WmState wmState = responseWmGet.ok ? BridgeOps.parseWmState(responseWmGet.text) : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda231
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setWmOverscan$139(wmState);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: setWmOverscanWith, reason: merged with bridge method [inline-methods] */
    public void lambda$setWmOverscan$139(final BridgeOps.WmState wmState) {
        int[] iArr = new int[4];
        iArr[0] = 0;
        iArr[1] = 0;
        iArr[2] = 0;
        iArr[3] = 0;
        if (wmState != null && wmState.overscan != null) {
            String[] strArrSplit = wmState.overscan.split(",");
            if (strArrSplit.length == 4) {
                for (int i = 0; i < 4; i++) {
                    try {
                        iArr[i] = Integer.parseInt(strArrSplit[i]);
                    } catch (Exception e) {
                    }
                }
            }
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        String[] strArr = {"Left", "Top", "Right", "Bottom"};
        final EditText[] editTextArr = new EditText[4];
        for (int i2 = 0; i2 < 4; i2++) {
            editTextArr[i2] = Ui.input(this, strArr[i2] + " (0–500)");
            editTextArr[i2].setInputType(2);
            editTextArr[i2].setText(String.valueOf(iArr[i2]));
            linearLayoutColumn.addView(editTextArr[i2]);
        }
        Ui.dialogBuilder(this).setTitle("Overscan").setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Set overscan", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda270
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                DeepControlActivity.this.lambda$setWmOverscanWith$142(editTextArr, wmState, dialogInterface, i3);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setWmOverscanWith$142(EditText[] editTextArr, BridgeOps.WmState wmState, DialogInterface dialogInterface, int i) {
        final int[] iArr = new int[4];
        for (int i2 = 0; i2 < 4; i2++) {
            try {
                iArr[i2] = Integer.parseInt(editTextArr[i2].getText().toString().trim());
            } catch (Exception e) {
                Toast.makeText(this, "Overscan values must be whole numbers.", 1).show();
                return;
            }
        }
        if (!BridgeOps.validOverscan(iArr[0], iArr[1], iArr[2], iArr[3])) {
            Toast.makeText(this, "Overscan values must be -500–500.", 1).show();
            return;
        }
        String str = iArr[0] + "," + iArr[1] + "," + iArr[2] + "," + iArr[3];
        confirmJournaled(false, "Set the overscan to " + str + "?", "The usable screen area shrinks by these margins. If the screen looks wrong, use Reset to originals.", "Set overscan", draft("WM_SET_OVERSCAN", "Overscan", wmState == null ? null : wmState.overscan, str, null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda67
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$setWmOverscanWith$141(iArr);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda6(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setWmOverscanWith$141(int[] iArr) {
        return BridgeControl.wmSetOverscan(this, BridgeControl.ORIGIN_UI, iArr[0], iArr[1], iArr[2], iArr[3]);
    }

    private void chooseSetting(final BridgeOps.SettingDef settingDef) {
        String[] strArr = new String[settingDef.presets.length];
        for (int i = 0; i < settingDef.presets.length; i++) {
            strArr[i] = settingDef.presets[i][0];
        }
        Ui.dialogBuilder(this).setTitle(settingDef.label).setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                DeepControlActivity.this.lambda$chooseSetting$146(settingDef, dialogInterface, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseSetting$146(final BridgeOps.SettingDef settingDef, DialogInterface dialogInterface, int i) {
        final String str = settingDef.presets[i][1];
        final String str2 = settingDef.presets[i][0];
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda186
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseSetting$145(settingDef, str, str2);
            }
        }, "bridge-setting-read").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseSetting$145(final BridgeOps.SettingDef settingDef, final String str, final String str2) {
        ShellBridgeClient.Response response = ShellBridgeClient.settingGet(this, settingDef.namespace, settingDef.key);
        final String str3 = response.ok ? BridgeOps.settingDisplay(settingDef, response.text) : "could not be read";
        final String strTrim = response.ok ? response.text.trim() : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda272
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseSetting$144(strTrim, settingDef, str, str2, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseSetting$144(String str, final BridgeOps.SettingDef settingDef, final String str2, String str3, String str4) {
        String str5;
        String str6 = (str == null || "null".equals(str)) ? null : str;
        if (str == null) {
            str5 = "The previous value could not be read.";
        } else {
            str5 = "The setting was not set before this app changed it — restoring it would need a delete the bridge does not offer.";
        }
        confirmJournaled(false, "Set " + settingDef.label + " to " + str3 + "?", "Now: " + str4 + " → " + str3 + ".", "Set", draft(ChangeJournal.OP_SETTING_PUT, settingDef.label, str6, str2, str5, null, settingDef.namespace, settingDef.key, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda5
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$chooseSetting$143(settingDef, str2);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda6(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$chooseSetting$143(BridgeOps.SettingDef settingDef, String str) {
        return BridgeControl.settingPut(this, BridgeControl.ORIGIN_UI, settingDef.namespace, settingDef.key, str);
    }

    private void setNightMode(final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda237
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setNightMode$149(str);
            }
        }, "bridge-display").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setNightMode$149(final String str) {
        ShellBridgeClient.Response responseNightGet = ShellBridgeClient.nightGet(this);
        final String strTrim = responseNightGet.ok ? responseNightGet.text.trim() : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda50
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setNightMode$148(strTrim, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setNightMode$148(String str, final String str2) {
        confirmJournaled(false, "Set night mode to " + BridgeOps.nightModeDisplay(str2) + "?", "Day, Night, or Automatic (follows the time of day).", "Set", draft("NIGHT_SET", "Night mode", BridgeOps.validNightMode(str) ? str : null, str2, null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda66
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$setNightMode$147(str2);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda6(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setNightMode$147(String str) {
        return BridgeControl.nightSet(this, BridgeControl.ORIGIN_UI, str);
    }

    private int[] displayBounds() {
        DisplayMetrics displayMetrics = getResources().getDisplayMetrics();
        return new int[]{displayMetrics.widthPixels, displayMetrics.heightPixels};
    }

    private void refreshInputBounds() {
        int[] iArrDisplayBounds = displayBounds();
        this.inputBounds.setText("Display: " + iArrDisplayBounds[0] + " × " + iArrDisplayBounds[1] + " — coordinates must be inside it (0 to " + (iArrDisplayBounds[0] - 1) + ", 0 to " + (iArrDisplayBounds[1] - 1) + ").");
    }

    private void inject(String str, BridgeCall bridgeCall) {
        runCallWithResult(str, bridgeCall, null, false, null);
    }

    private void sendKey(final int i, final String str) {
        inject("Key: " + str, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda79
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$sendKey$150(i, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$sendKey$150(int i, String str) {
        return BridgeControl.inputKey(this, BridgeControl.ORIGIN_UI, i, str);
    }

    private void sendTap() {
        int[] iArrDisplayBounds = displayBounds();
        try {
            final int i = Integer.parseInt(this.tapXInput.getText().toString().trim());
            final int i2 = Integer.parseInt(this.tapYInput.getText().toString().trim());
            if (!BridgeOps.validCoord(i, iArrDisplayBounds[0]) || !BridgeOps.validCoord(i2, iArrDisplayBounds[1])) {
                Toast.makeText(this, "Tap coordinates must be inside the display (" + iArrDisplayBounds[0] + " × " + iArrDisplayBounds[1] + ").", 1).show();
                return;
            }
            inject("Tap at " + i + "," + i2, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda63
                @Override // app.control.launcher.DeepControlActivity.BridgeCall
                public final ShellBridgeClient.Response run() {
                    return DeepControlActivity.this.lambda$sendTap$151(i, i2);
                }
            });
        } catch (Exception e) {
            Toast.makeText(this, "Tap coordinates must be whole numbers.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$sendTap$151(int i, int i2) {
        return BridgeControl.inputTap(this, BridgeControl.ORIGIN_UI, i, i2);
    }

    private void sendSwipe() {
        int[] iArrDisplayBounds = displayBounds();
        try {
            final int i = Integer.parseInt(this.swipeX1Input.getText().toString().trim());
            final int i2 = Integer.parseInt(this.swipeY1Input.getText().toString().trim());
            final int i3 = Integer.parseInt(this.swipeX2Input.getText().toString().trim());
            final int i4 = Integer.parseInt(this.swipeY2Input.getText().toString().trim());
            final int i5 = Integer.parseInt(this.swipeMsInput.getText().toString().trim());
            if (!BridgeOps.validCoord(i, iArrDisplayBounds[0]) || !BridgeOps.validCoord(i2, iArrDisplayBounds[1]) || !BridgeOps.validCoord(i3, iArrDisplayBounds[0]) || !BridgeOps.validCoord(i4, iArrDisplayBounds[1])) {
                Toast.makeText(this, "Swipe coordinates must be inside the display.", 1).show();
            } else if (!BridgeOps.validSwipeDuration(i5)) {
                Toast.makeText(this, "Swipe duration must be 100–5000 ms.", 1).show();
            } else {
                inject("Swipe", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda222
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$sendSwipe$152(i, i2, i3, i4, i5);
                    }
                });
            }
        } catch (Exception e) {
            Toast.makeText(this, "Swipe values must be whole numbers.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$sendSwipe$152(int i, int i2, int i3, int i4, int i5) {
        return BridgeControl.inputSwipe(this, BridgeControl.ORIGIN_UI, i, i2, i3, i4, i5);
    }

    private void sendText() {
        final String strEscapeInputText = BridgeOps.escapeInputText(this.typeTextInput.getText().toString());
        if (!BridgeOps.validEscapedText(strEscapeInputText)) {
            Toast.makeText(this, "Nothing typable was entered (empty, or only characters the input tool cannot type).", 1).show();
        } else {
            inject("Type text", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda92
                @Override // app.control.launcher.DeepControlActivity.BridgeCall
                public final ShellBridgeClient.Response run() {
                    return DeepControlActivity.this.lambda$sendText$153(strEscapeInputText);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$sendText$153(String str) {
        return BridgeControl.inputText(this, BridgeControl.ORIGIN_UI, str);
    }

    private void captureScreenshot() {
        this.shotStatus.setText("Capturing…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda65
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$captureScreenshot$155();
            }
        }, "bridge-screenshot").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    // M2: reconstructed from dex294 bytecode. jadx split the single
    // catch into an inner catch (dropped variable e) plus an outer catch
    // that never set the error string. Bytecode: one try/catch around
    // decode+write. Note the preserved quirk: if the write/close fails
    // after the shot File is created, file stays non-null alongside the
    // error string, so lambda$captureScreenshot$154 takes its success
    // branch; only failures before the File exists leave file null.
    public /* synthetic */ void lambda$captureScreenshot$155() {
        File file = null;
        String str;
        ShellBridgeClient.Response responseScreenshot = BridgeControl.screenshot(this, BridgeControl.ORIGIN_UI);
        if (!responseScreenshot.ok) {
            str = responseScreenshot.error;
        } else if (responseScreenshot.data.isEmpty()) {
            str = "The bridge answered without image data.";
        } else {
            try {
                byte[] bArrDecode = Base64.decode(responseScreenshot.data, 0);
                File file2 = new File(getFilesDir(), "screenshots");
                file2.mkdirs();
                File[] fileArrListFiles = file2.listFiles();
                if (fileArrListFiles != null) {
                    for (File file3 : fileArrListFiles) {
                        file3.delete();
                    }
                }
                file = new File(file2, "shot-" + System.currentTimeMillis() + ".png");
                try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                    fileOutputStream.write(bArrDecode);
                }
                str = null;
            } catch (Exception e) {
                str = "The screenshot could not be saved: " + e.getMessage();
            }
        }
        final File fileShot = file;
        final String strError = str;
        final String str2 = responseScreenshot.ok ? responseScreenshot.text : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda223
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$captureScreenshot$154(fileShot, strError, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$captureScreenshot$154(File file, String str, String str2) {
        if (file == null) {
            this.shotStatus.setText("Screenshot failed.\n" + str);
            this.shotViewButton.setEnabled(false);
            this.shotShareButton.setEnabled(false);
        } else {
            this.lastScreenshot = file;
            this.shotStatus.setText(str2 + "\nSaved privately in Control — only the latest is kept.");
            this.shotViewButton.setEnabled(true);
            this.shotShareButton.setEnabled(true);
            ping();
        }
    }

    private void viewScreenshot() {
        if (this.lastScreenshot == null || !this.lastScreenshot.isFile()) {
            Toast.makeText(this, "No screenshot is saved.", 0).show();
            return;
        }
        Uri uriRegister = ImageShareProvider.register(this.lastScreenshot, this.lastScreenshot.getName());
        Intent intent = new Intent("android.intent.action.VIEW");
        intent.setDataAndType(uriRegister, ImageShareProvider.PNG_MIME);
        intent.setClipData(ClipData.newRawUri("", uriRegister));
        intent.addFlags(1);
        try {
            startActivity(Intent.createChooser(intent, "View screenshot"));
        } catch (Exception e) {
            Toast.makeText(this, "No app on this phone can view an image.", 1).show();
        }
    }

    private void shareScreenshot() {
        if (this.lastScreenshot == null || !this.lastScreenshot.isFile()) {
            Toast.makeText(this, "No screenshot is saved.", 0).show();
            return;
        }
        Uri uriRegister = ImageShareProvider.register(this.lastScreenshot, this.lastScreenshot.getName());
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType(ImageShareProvider.PNG_MIME);
        intent.putExtra("android.intent.extra.STREAM", uriRegister);
        intent.setClipData(ClipData.newRawUri("", uriRegister));
        intent.addFlags(1);
        try {
            startActivity(Intent.createChooser(intent, "Share screenshot"));
        } catch (Exception e) {
            Toast.makeText(this, "No app on this phone can share an image.", 1).show();
        }
    }

    private void startRecording() {
        final String[] strArr = {"10 seconds", "30 seconds", "60 seconds"};
        final int[] iArr = {10, 30, 60};
        Ui.dialogBuilder(this).setTitle("Record the screen").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda262
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$startRecording$157(iArr, strArr, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startRecording$157(int[] iArr, String[] strArr, DialogInterface dialogInterface, int i) {
        final int i2 = iArr[i];
        confirm(false, "Record the screen for " + strArr[i] + "?", "The recording saves to Movies, where the gallery shows it. A minute of video can be tens of megabytes. Stop ends it early.", "Start recording", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda188
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$startRecording$156(i2);
            }
        }, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda189
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.beginRecordPolling();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$startRecording$156(int i) {
        return BridgeControl.screenrecordStart(this, BridgeControl.ORIGIN_UI, i);
    }

    private void stopRecording() {
        this.recordPolling = false;
        this.ui.removeCallbacks(this.recordPoller);
        lambda$confirm$204("Stop recording", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda195
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$stopRecording$158();
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda74(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$stopRecording$158() {
        return BridgeControl.screenrecordStop(this, BridgeControl.ORIGIN_UI);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void beginRecordPolling() {
        this.recordPolling = true;
        this.recordStopButton.setEnabled(true);
        this.ui.postDelayed(this.recordPoller, CamProxy.ANNOUNCE_INTERVAL_MS);
        pollRecordStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pollRecordStatus() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda224
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$pollRecordStatus$160();
            }
        }, "bridge-record-status").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollRecordStatus$160() {
        ShellBridgeClient.Response responseScreenrecordStatus = ShellBridgeClient.screenrecordStatus(this);
        final BridgeOps.LongTaskStatus longTaskStatus = responseScreenrecordStatus.ok ? BridgeOps.parseLongTaskStatus(responseScreenrecordStatus.text) : null;
        final String str = responseScreenrecordStatus.ok ? null : responseScreenrecordStatus.error;
        final String str2 = responseScreenrecordStatus.ok ? BridgeOps.parseKeyValues(responseScreenrecordStatus.text).get("note") : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda258
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$pollRecordStatus$159(longTaskStatus, str, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollRecordStatus$159(BridgeOps.LongTaskStatus longTaskStatus, String str, String str2) {
        if (longTaskStatus == null) {
            this.recordStatus.setText("Recording status is unavailable.\n" + str);
            this.recordPolling = false;
            this.recordStopButton.setEnabled(false);
            return;
        }
        if (longTaskStatus.isRunning()) {
            this.recordStatus.setText("Recording… " + BridgeOps.humanSize(longTaskStatus.size) + " so far.\nSaving to: " + longTaskStatus.path);
            this.recordStopButton.setEnabled(true);
            if (this.recordPolling) {
                this.ui.postDelayed(this.recordPoller, CamProxy.ANNOUNCE_INTERVAL_MS);
                return;
            }
            return;
        }
        if (longTaskStatus.exists()) {
            this.recordPolling = false;
            this.recordStopButton.setEnabled(false);
            this.recordStatus.setText("Recording finished: " + BridgeOps.humanSize(longTaskStatus.size) + ".\nFind it in the gallery (Movies), or at:\n" + longTaskStatus.path + (str2 == null ? "" : StringUtils.LF + str2));
            return;
        }
        this.recordPolling = false;
        this.recordStopButton.setEnabled(false);
        this.recordStatus.setText("No recording running.");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadPower() {
        this.dozeStatus.setText("Doze state: loading…");
        this.batteryStatus.setText("Battery: loading…");
        this.standbyStatus.setText("Standby bucket: loading…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda58
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadPower$162();
            }
        }, "bridge-power").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadPower$162() {
        final String strBatteryDisplay;
        final String strTrim;
        ShellBridgeClient.Response responseDeviceIdleState = ShellBridgeClient.deviceIdleState(this);
        final String strTrim2 = responseDeviceIdleState.ok ? responseDeviceIdleState.text.trim() : "unavailable";
        ShellBridgeClient.Response responseBatteryGet = ShellBridgeClient.batteryGet(this);
        if (responseBatteryGet.ok) {
            strBatteryDisplay = BridgeOps.batteryDisplay(BridgeOps.parseBattery(responseBatteryGet.text));
        } else {
            strBatteryDisplay = "unavailable";
        }
        final String strTrim3 = this.packageInput.getText().toString().trim();
        if (strTrim3.isEmpty()) {
            strTrim = "choose a target app first";
        } else {
            ShellBridgeClient.Response responseStandbyGet = ShellBridgeClient.standbyGet(this, strTrim3);
            strTrim = responseStandbyGet.ok ? responseStandbyGet.text.trim() : "unavailable";
        }
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda30
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadPower$161(strTrim2, strBatteryDisplay, strTrim3, strTrim);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadPower$161(String str, String str2, String str3, String str4) {
        this.dozeStatus.setText("Doze state: " + str);
        this.batteryStatus.setText("Battery: " + str2);
        TextView textView = this.standbyStatus;
        if (str3.isEmpty()) {
            str3 = "the target app";
        }
        textView.setText("Standby bucket for " + str3 + ": " + str4);
    }

    private void dozeAction(final String str) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda259
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$dozeAction$165(str);
            }
        }, "bridge-power").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dozeAction$165(final String str) {
        ShellBridgeClient.Response responseDeviceIdleState = ShellBridgeClient.deviceIdleState(this);
        final String strTrim = responseDeviceIdleState.ok ? responseDeviceIdleState.text.trim() : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$dozeAction$164(strTrim, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$dozeAction$164(String str, final String str2) {
        Draft draft = draft("DOZE", "Doze state", str, str2, null, null, null, null);
        draft.restorable = true;
        draft.unrestorableReason = null;
        confirmJournaled(false, "Doze: " + str2 + "?", "This forces Android's Doze machinery into a test state. Return to normal undoes it. Testing only.", "Run", draft, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda18
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$dozeAction$163(str2);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda19(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$dozeAction$163(String str) {
        return BridgeControl.doze(this, BridgeControl.ORIGIN_UI, str);
    }

    private void setBatteryLevel() {
        try {
            final int i = Integer.parseInt(this.batteryLevelInput.getText().toString().trim());
            if (!BridgeOps.validBatteryLevel(i)) {
                Toast.makeText(this, "Battery level must be 0–100.", 1).show();
            } else {
                new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda233
                    @Override // java.lang.Runnable
                    public final void run() {
                        DeepControlActivity.this.lambda$setBatteryLevel$168(i);
                    }
                }, "bridge-power").start();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Battery level must be a whole number.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setBatteryLevel$168(final int i) {
        ShellBridgeClient.Response responseBatteryGet = ShellBridgeClient.batteryGet(this);
        final String strBatteryDisplay = responseBatteryGet.ok ? BridgeOps.batteryDisplay(BridgeOps.parseBattery(responseBatteryGet.text)) : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda215
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setBatteryLevel$167(strBatteryDisplay, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setBatteryLevel$167(String str, final int i) {
        Draft draft = draft("BATTERY_SET_LEVEL", "Battery", str, String.valueOf(i), null, null, null, null);
        draft.restorable = true;
        draft.unrestorableReason = null;
        confirmJournaled(false, "Simulate a battery level of " + i + "%?", "Android will report " + i + "% until Reset, whatever the real charge is. Testing only.", "Simulate", draft, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda60
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$setBatteryLevel$166(i);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda19(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setBatteryLevel$166(int i) {
        return BridgeControl.batterySetLevel(this, BridgeControl.ORIGIN_UI, i);
    }

    private void chooseStandbyBucket() {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        final String[] strArr = (String[]) BridgeOps.STANDBY_BUCKETS.keySet().toArray(new String[0]);
        Ui.dialogBuilder(this).setTitle("Standby bucket for " + targetName(strTargetPackage)).setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda225
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$chooseStandbyBucket$172(strArr, strTargetPackage, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseStandbyBucket$172(String[] strArr, final String str, DialogInterface dialogInterface, int i) {
        final String str2 = strArr[i];
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseStandbyBucket$171(str, str2);
            }
        }, "bridge-power").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseStandbyBucket$171(final String str, final String str2) {
        ShellBridgeClient.Response responseStandbyGet = ShellBridgeClient.standbyGet(this, str);
        final String strTrim = responseStandbyGet.ok ? responseStandbyGet.text.trim() : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda190
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseStandbyBucket$170(strTrim, str, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseStandbyBucket$170(String str, final String str2, final String str3) {
        confirmJournaled(false, "Set the standby bucket for " + targetName(str2) + " to " + str3 + "?", "Android throttles the app's background work according to the bucket: ACTIVE runs freest, RESTRICTED most throttled.", "Set bucket", draft("STANDBY_SET", targetName(str2), (str == null || !BridgeOps.STANDBY_BUCKETS.containsKey(str)) ? null : str, str3, str2, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda78
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$chooseStandbyBucket$169(str2, str3);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda19(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$chooseStandbyBucket$169(String str, String str2) {
        return BridgeControl.standbySet(this, BridgeControl.ORIGIN_UI, str, str2);
    }

    private void runJob() {
        final String strTargetPackage = targetPackage();
        if (strTargetPackage == null) {
            return;
        }
        final String strTrim = this.jobIdInput.getText().toString().trim();
        if (!BridgeOps.validJobId(strTrim)) {
            Toast.makeText(this, "Job id must be a non-negative whole number.", 1).show();
        } else {
            confirm(false, "Run job " + strTrim + " of " + targetName(strTargetPackage) + " now?", "The job runs immediately, ignoring its schedule and constraints.", "Run job", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda196
                @Override // app.control.launcher.DeepControlActivity.BridgeCall
                public final ShellBridgeClient.Response run() {
                    return DeepControlActivity.this.lambda$runJob$173(strTargetPackage, strTrim);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$runJob$173(String str, String str2) {
        return BridgeControl.runJob(this, BridgeControl.ORIGIN_UI, str, str2);
    }

    private void loadSystemConfig() {
        loadWifi();
        loadUsers();
    }

    private void readDeviceConfig() {
        final String strTrim = this.dcNamespaceInput.getText().toString().trim();
        final String strTrim2 = this.dcKeyInput.getText().toString().trim();
        if (!BridgeOps.validNamespace(strTrim) || !BridgeOps.validConfigKey(strTrim2)) {
            Toast.makeText(this, "Enter a valid namespace and flag key first.", 1).show();
        } else {
            this.dcValueView.setText("Reading…");
            new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda235
                @Override // java.lang.Runnable
                public final void run() {
                    DeepControlActivity.this.lambda$readDeviceConfig$175(strTrim, strTrim2);
                }
            }, "bridge-deviceconfig").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readDeviceConfig$175(String str, String str2) {
        final String str3;
        ShellBridgeClient.Response responseDeviceConfigGet = ShellBridgeClient.deviceConfigGet(this, str, str2);
        if (responseDeviceConfigGet.ok) {
            str3 = responseDeviceConfigGet.text.isEmpty() ? "(empty)" : responseDeviceConfigGet.text;
        } else {
            str3 = "Unavailable: " + responseDeviceConfigGet.error;
        }
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$readDeviceConfig$174(str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$readDeviceConfig$174(String str) {
        this.dcValueView.setText("Value: " + str);
    }

    private void setDeviceConfig() {
        final String strTrim = this.dcNamespaceInput.getText().toString().trim();
        final String strTrim2 = this.dcKeyInput.getText().toString().trim();
        final String string = this.dcValueInput.getText().toString();
        if (!BridgeOps.validNamespace(strTrim) || !BridgeOps.validConfigKey(strTrim2)) {
            Toast.makeText(this, "Enter a valid namespace and flag key first.", 1).show();
        } else if (!BridgeOps.validConfigValue(string)) {
            Toast.makeText(this, "Value must be a single line of at most 512 characters.", 1).show();
        } else {
            new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda26
                @Override // java.lang.Runnable
                public final void run() {
                    DeepControlActivity.this.lambda$setDeviceConfig$177(strTrim, strTrim2, string);
                }
            }, "bridge-deviceconfig").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setDeviceConfig$177(final String str, final String str2, final String str3) {
        ShellBridgeClient.Response responseDeviceConfigGet = ShellBridgeClient.deviceConfigGet(this, str, str2);
        final String str4 = responseDeviceConfigGet.ok ? responseDeviceConfigGet.text : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda178
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setDeviceConfig$176(str, str2, str3, str4);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadWifi() {
        this.wifiStatus.setText("Loading…");
        this.wifiRows.removeAllViews();
        this.wifiRaw.setText("");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda217
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadWifi$179();
            }
        }, "bridge-wifi").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadWifi$179() {
        final String str;
        ShellBridgeClient.Response responseWifiList = ShellBridgeClient.wifiList(this);
        List arrayList = new ArrayList();
        String str2 = null;
        if (!responseWifiList.ok) {
            str2 = responseWifiList.error;
            str = null;
        } else {
            arrayList = BridgeOps.parseWifiNetworks(responseWifiList.text);
            str = (!arrayList.isEmpty() || responseWifiList.text.trim().isEmpty()) ? null : responseWifiList.text;
        }
        final String strError = str2;
        final List listNetworks = arrayList;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda229
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadWifi$178(strError, str, listNetworks);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadWifi$178(String str, String str2, List list) {
        if (str != null) {
            this.wifiStatus.setText("Networks are unavailable.\n" + str);
            return;
        }
        if (str2 != null) {
            this.wifiStatus.setText("The network list could not be parsed — the raw output is shown below.");
            this.wifiRaw.setText(str2);
        } else {
            if (list.isEmpty()) {
                this.wifiStatus.setText("No saved networks were listed.");
                return;
            }
            this.wifiStatus.setText(list.size() + " saved network" + (list.size() == 1 ? "" : "s") + ".");
            Iterator it = list.iterator();
            while (it.hasNext()) {
                this.wifiRows.addView(wifiRowView((BridgeOps.WifiNetwork) it.next()));
            }
        }
    }

    private View wifiRowView(final BridgeOps.WifiNetwork wifiNetwork) {
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(Ui.text(this, wifiNetwork.ssid + "\nNetwork id " + wifiNetwork.id, 14.0f, Ui.TEXT));
        Button buttonSmallButton = Ui.smallButton(this, "Forget");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda185
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$wifiRowView$181(wifiNetwork, view);
            }
        });
        linearLayoutRow.addView(buttonSmallButton);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$wifiRowView$181(final BridgeOps.WifiNetwork wifiNetwork, View view) {
        confirmJournaled(false, "Forget \"" + wifiNetwork.ssid + "\"?", "The saved network is removed from the phone. To join it again, re-enter its password in Settings.", "Forget", cannotUndoDraft("WIFI_FORGET", wifiNetwork.ssid, "A forgotten network can only be re-added by joining it again in Settings.", null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda69
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$wifiRowView$180(wifiNetwork);
            }
        }, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda70
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.loadWifi();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$wifiRowView$180(BridgeOps.WifiNetwork wifiNetwork) {
        return BridgeControl.wifiForget(this, BridgeControl.ORIGIN_UI, String.valueOf(wifiNetwork.id), wifiNetwork.ssid);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadUsers() {
        this.userStatus.setText("Loading…");
        this.userRows.removeAllViews();
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda208
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadUsers$183();
            }
        }, "bridge-users").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadUsers$183() {
        final String str;
        int i;
        ShellBridgeClient.Response responseUsersList = ShellBridgeClient.usersList(this);
        ShellBridgeClient.Response responseCurrentUser = ShellBridgeClient.currentUser(this);
        List arrayList = new ArrayList();
        if (!responseUsersList.ok) {
            str = responseUsersList.error;
        } else {
            arrayList = BridgeOps.parseUsers(responseUsersList.text);
            if (arrayList.isEmpty() && !responseUsersList.text.trim().isEmpty()) {
                str = "The user list could not be parsed:\n" + responseUsersList.text;
            } else {
                str = null;
            }
        }
        if (responseCurrentUser.ok) {
            try {
                i = Integer.parseInt(responseCurrentUser.text.trim());
            } catch (Exception e) {
                i = -1;
            }
        } else {
            i = -1;
        }
        final List listUsers = arrayList;
        final int iCurrentUser = i;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda173
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadUsers$182(str, listUsers, iCurrentUser);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadUsers$182(String str, List list, int i) {
        if (str != null) {
            this.userStatus.setText("Users are unavailable.\n" + str);
            return;
        }
        this.userStatus.setText(list.size() + " user" + (list.size() == 1 ? "" : "s") + (i >= 0 ? " · current user: " + i : "") + ".");
        Iterator it = list.iterator();
        while (it.hasNext()) {
            this.userRows.addView(userRowView((BridgeOps.UserInfo) it.next(), i));
        }
    }

    private View userRowView(final BridgeOps.UserInfo userInfo, int i) {
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(Ui.text(this, userInfo.name + " · user " + userInfo.id + (userInfo.running ? " · running" : ""), 14.0f, Ui.TEXT));
        if (BridgeOps.refuseRemoveUser(userInfo.id, i) != null) {
            linearLayoutRow.addView(Ui.text(this, "Cannot be removed", 13.0f, Ui.DIM));
        } else {
            Button buttonSmallButton = Ui.smallButton(this, "Remove");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$userRowView$185(userInfo, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
        }
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$userRowView$185(final BridgeOps.UserInfo userInfo, View view) {
        confirmJournaled(true, "Remove user " + userInfo.id + " (" + userInfo.name + ")?", "DESTRUCTIVE: the user's apps, settings, and files are deleted. It cannot be undone.", "Remove user", cannotUndoDraft("USER_REMOVE", userInfo.name + " (user " + userInfo.id + ")", "A removed user's apps, settings, and files are deleted.", null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda21
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$userRowView$184(userInfo);
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda22(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$userRowView$184(BridgeOps.UserInfo userInfo) {
        return BridgeControl.userRemove(this, BridgeControl.ORIGIN_UI, userInfo.id, userInfo.name);
    }

    private void createUser() {
        final String strTrim = this.userNameInput.getText().toString().trim();
        if (!BridgeOps.validUserName(strTrim)) {
            Toast.makeText(this, "User name must be 1–40 characters, no leading dash.", 1).show();
        } else {
            confirmJournaled(false, "Create a user named \"" + strTrim + "\"?", "A new user profile is created on the phone. Switching to it happens from the lock screen or Settings.", "Create user", cannotUndoDraft("USER_CREATE", strTrim, "A created user can only be removed with Remove — there is no undo that restores the previous state.", null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda62
                @Override // app.control.launcher.DeepControlActivity.BridgeCall
                public final ShellBridgeClient.Response run() {
                    return DeepControlActivity.this.lambda$createUser$186(strTrim);
                }
            }, new DeepControlActivity$$ExternalSyntheticLambda22(this));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$createUser$186(String str) {
        return BridgeControl.userCreate(this, BridgeControl.ORIGIN_UI, str);
    }

    private void chooseDumpsys() {
        Ui.dialogBuilder(this).setTitle("Dumpsys service").setItems(BridgeOps.DUMPSYS_SERVICES, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda203
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$chooseDumpsys$189(dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseDumpsys$189(DialogInterface dialogInterface, int i) {
        final String str = BridgeOps.DUMPSYS_SERVICES[i];
        this.dumpsysOutput.setText("Running dumpsys " + str + "…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda61
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseDumpsys$188(str);
            }
        }, "bridge-dumpsys").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseDumpsys$188(final String str) {
        ShellBridgeClient.Response responseDumpsys = ShellBridgeClient.dumpsys(this, str);
        final String str2 = responseDumpsys.ok ? responseDumpsys.text : null;
        final String str3 = responseDumpsys.ok ? null : responseDumpsys.error;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda51
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$chooseDumpsys$187(str2, str, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$chooseDumpsys$187(String str, String str2, String str3) {
        if (str == null) {
            this.dumpsysOutput.setText("dumpsys " + str2 + " is unavailable.\n" + str3);
            this.dumpsysFull = "";
            return;
        }
        this.dumpsysFull = str;
        if (str.length() > 60000) {
            str = str.substring(str.length() - 60000) + "\n\n[Only the last 60,000 characters are shown here — Copy and Share carry the full dump.]";
        }
        this.dumpsysOutput.setText("dumpsys " + str2 + "\n\n" + str);
    }

    private void copyDumpsys() {
        if (this.dumpsysFull.isEmpty()) {
            Toast.makeText(this, "No dump to copy yet.", 0).show();
        } else {
            ((ClipboardManager) getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText("dumpsys", this.dumpsysFull));
            Toast.makeText(this, "Dump copied.", 0).show();
        }
    }

    private void shareDumpsys() {
        if (this.dumpsysFull.isEmpty()) {
            Toast.makeText(this, "No dump to share yet.", 0).show();
            return;
        }
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType("text/plain");
        intent.putExtra("android.intent.extra.TEXT", this.dumpsysFull);
        try {
            startActivity(Intent.createChooser(intent, "Share dump"));
        } catch (Exception e) {
            Toast.makeText(this, "No app on this phone can share text.", 1).show();
        }
    }

    private void startBugreport() {
        confirm(false, "Start a bugreport?", "This takes minutes and produces a large file (tens of megabytes) in Downloads. It contains detailed system state — share it only with someone you trust to see it.", "Start bugreport", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda85
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$startBugreport$190();
            }
        }, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda86
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.beginBugreportPolling();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$startBugreport$190() {
        return BridgeControl.bugreportStart(this, BridgeControl.ORIGIN_UI);
    }

    private void stopBugreport() {
        this.bugreportPolling = false;
        this.ui.removeCallbacks(this.bugreportPoller);
        lambda$confirm$204("Stop bugreport", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda16
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$stopBugreport$191();
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda17(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$stopBugreport$191() {
        return BridgeControl.bugreportStop(this, BridgeControl.ORIGIN_UI);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void beginBugreportPolling() {
        this.bugreportPolling = true;
        this.bugreportStopButton.setEnabled(true);
        this.ui.postDelayed(this.bugreportPoller, NotifyPolicy.TALKING_REFRESH_MS);
        pollBugreportStatus();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pollBugreportStatus() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$pollBugreportStatus$193();
            }
        }, "bridge-bugreport-status").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollBugreportStatus$193() {
        ShellBridgeClient.Response responseBugreportStatus = ShellBridgeClient.bugreportStatus(this);
        final BridgeOps.LongTaskStatus longTaskStatus = responseBugreportStatus.ok ? BridgeOps.parseLongTaskStatus(responseBugreportStatus.text) : null;
        final String str = responseBugreportStatus.ok ? null : responseBugreportStatus.error;
        final String str2 = responseBugreportStatus.ok ? BridgeOps.parseKeyValues(responseBugreportStatus.text).get("note") : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda204
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$pollBugreportStatus$192(longTaskStatus, str, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollBugreportStatus$192(BridgeOps.LongTaskStatus longTaskStatus, String str, String str2) {
        String str3;
        if (longTaskStatus == null) {
            this.bugreportStatus.setText("Bugreport status is unavailable.\n" + str);
            this.bugreportPolling = false;
            this.bugreportStopButton.setEnabled(false);
            return;
        }
        if (longTaskStatus.isRunning()) {
            this.bugreportStatus.setText("Bugreport running… " + BridgeOps.humanSize(longTaskStatus.size) + " so far.\nWriting to: " + longTaskStatus.path);
            this.bugreportStopButton.setEnabled(true);
            if (this.bugreportPolling) {
                this.ui.postDelayed(this.bugreportPoller, NotifyPolicy.TALKING_REFRESH_MS);
                return;
            }
            return;
        }
        if (longTaskStatus.exists()) {
            this.bugreportPolling = false;
            this.bugreportStopButton.setEnabled(false);
            TextView textView = this.bugreportStatus;
            String strHumanSize = BridgeOps.humanSize(longTaskStatus.size);
            if (longTaskStatus.size == 0) {
                str3 = " — the file is empty, so the report likely failed.";
            } else {
                str3 = "";
            }
            textView.setText("Bugreport finished: " + strHumanSize + str3 + ".\nFind it in Downloads (Files app), or at:\n" + longTaskStatus.path + (str2 != null ? StringUtils.LF + str2 : ""));
            return;
        }
        this.bugreportPolling = false;
        this.bugreportStopButton.setEnabled(false);
        this.bugreportStatus.setText("No bugreport running.");
    }

    private void loadProcesses() {
        if (this.procLoading) {
            return;
        }
        this.procLoading = true;
        this.procStatus.setText("Loading processes…");
        this.procRows.removeAllViews();
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda75
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadProcesses$195();
            }
        }, "bridge-processes").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadProcesses$195() {
        String message;
        ShellBridgeClient.Response responseProcesses = ShellBridgeClient.processes(this);
        List<ProcessRules.Row> list = null;
        if (!responseProcesses.ok) {
            message = responseProcesses.error;
        } else {
            try {
                HashSet hashSet = new HashSet();
                Iterator<ApplicationInfo> it = getPackageManager().getInstalledApplications(0).iterator();
                while (it.hasNext()) {
                    hashSet.add(it.next().packageName);
                }
                list = ProcessRules.parse(responseProcesses.text, hashSet);
                message = null;
            } catch (Exception e) {
                message = e.getMessage();
            }
        }
        final List<ProcessRules.Row> listRows = list;
        final String strMessage = message;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda266
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadProcesses$194(listRows, strMessage);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadProcesses$194(List list, String str) {
        this.procLoading = false;
        if (list == null) {
            this.procLoaded = null;
            TextView textView = this.procStatus;
            if (str == null) {
                str = "";
            }
            textView.setText("Processes are unavailable.\n" + str);
            return;
        }
        this.procLoaded = list;
        renderProcesses();
    }

    private void setProcFilter(ProcessRules.Group group) {
        this.procFilter = group;
        updateFilterButtons();
        if (this.procLoaded != null) {
            renderProcesses();
        }
    }

    private void updateFilterButtons() {
        styleFilterButton(this.filterAll, this.procFilter == null);
        styleFilterButton(this.filterControllable, this.procFilter == ProcessRules.Group.CONTROLLABLE);
        styleFilterButton(this.filterSystem, this.procFilter == ProcessRules.Group.SYSTEM);
    }

    private void styleFilterButton(Button button, boolean z) {
        if (z) {
            button.setBackground(Ui.rounded(this, Ui.ACCENT, 9.0f));
            button.setTextColor(Ui.ACCENT_INK);
            button.setTypeface(Typeface.create("sans-serif", 1));
        } else {
            button.setBackground(Ui.roundedStroke(this, Ui.SURFACE, 9.0f, Ui.LINE));
            button.setTextColor(Ui.TEXT);
            button.setTypeface(Typeface.MONOSPACE);
        }
    }

    private void renderProcesses() {
        List<ProcessRules.Row> listInGroup;
        this.procRows.removeAllViews();
        if (this.procFilter == null) {
            listInGroup = this.procLoaded;
        } else {
            listInGroup = ProcessRules.inGroup(this.procLoaded, this.procFilter);
        }
        int iMin = Math.min(listInGroup.size(), 300);
        this.procStatus.setText(ProcessRules.listStatus(this.procLoaded, this.procFilter, iMin));
        if (listInGroup.isEmpty()) {
            this.procRows.addView(Ui.body(this, ProcessRules.emptyGroupText(this.procFilter)));
            return;
        }
        for (int i = 0; i < iMin; i++) {
            this.procRows.addView(processRowView(listInGroup.get(i)));
        }
    }

    private View processRowView(final ProcessRules.Row row) {
        boolean zPackageEnabled;
        final TextView textViewText = Ui.text(this, "", 15.0f, Ui.TEXT);
        textViewText.setText(((row.warning ? "⚠ " : "") + row.name) + StringUtils.LF + ProcessRules.statusLine(row));
        int iDp = Ui.dp(this, 8.0f);
        textViewText.setPadding(0, iDp, 0, iDp);
        textViewText.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda40
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$processRowView$196(row, view);
            }
        });
        textViewText.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda41
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return DeepControlActivity.this.lambda$processRowView$197(textViewText, row, view);
            }
        });
        if (row.packageName == null) {
            return textViewText;
        }
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Switch r0 = new Switch(this);
        try {
            zPackageEnabled = packageEnabled(row.packageName);
        } catch (Exception e) {
            zPackageEnabled = true;
        }
        final boolean zEnabled = zPackageEnabled;
        r0.setChecked(zEnabled);
        r0.setContentDescription(row.name + " enabled");
        if (ProtectedOverride.isOwnPackage(row.packageName)) {
            r0.setEnabled(false);
        } else {
            r0.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda42
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                    DeepControlActivity.this.lambda$processRowView$198(r0, zEnabled, row, compoundButton, z);
                }
            });
        }
        linearLayoutRow.addView(r0);
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$processRowView$196(ProcessRules.Row row, View view) {
        lambda$showProcessMenu$199(row);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$processRowView$197(TextView textView, ProcessRules.Row row, View view) {
        showProcessMenu(textView, row);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$processRowView$198(Switch r2, boolean z, ProcessRules.Row row, CompoundButton compoundButton, boolean z2) {
        if (Boolean.TRUE.equals(compoundButton.getTag())) {
            return;
        }
        r2.setTag(Boolean.TRUE);
        r2.setChecked(z);
        r2.setTag(null);
        enableDisableFlow(row.packageName, z2, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: showProcessDetails, reason: merged with bridge method [inline-methods] */
    public void lambda$showProcessMenu$199(ProcessRules.Row row) {
        String strDetailText = ProcessRules.detailText(row);
        if (row.packageName != null) {
            strDetailText = "App: " + InstalledApps.label(this, row.packageName) + StringUtils.LF + strDetailText;
        }
        Ui.dialogBuilder(this).setTitle(row.name).setMessage(strDetailText).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX WARN: Code duplicated, block: B:24:0x007b  */
    private void showProcessMenu(View view, final ProcessRules.Row row) {
        Boolean boolValueOf;
        Runnable runnable;
        if (row != null && row.packageName != null) {
            try {
                boolValueOf = Boolean.valueOf(packageEnabled(row.packageName));
            } catch (Exception e) {
                boolValueOf = null;
            }
        } else {
            boolValueOf = null;
        }
        PopupMenu popupMenu = new PopupMenu(this, view);
        final ArrayList arrayList = new ArrayList();
        int i = 0;
        for (ProcessRules.MenuItem menuItem : ProcessRules.menuItems(row, boolValueOf)) {
            popupMenu.getMenu().add(0, i, i, menuItem.label).setEnabled(menuItem.enabled);
            if (menuItem.enabled) {
                if (ErrorBundle.DETAIL_ENTRY.equals(menuItem.action)) {
                    runnable = new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda174
                        @Override // java.lang.Runnable
                        public final void run() {
                            DeepControlActivity.this.lambda$showProcessMenu$199(row);
                        }
                    };
                } else if ("kill".equals(menuItem.action)) {
                    runnable = new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda175
                        @Override // java.lang.Runnable
                        public final void run() {
                            DeepControlActivity.this.lambda$showProcessMenu$200(row);
                        }
                    };
                } else if ("toggle".equals(menuItem.action)) {
                    runnable = new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda176
                        @Override // java.lang.Runnable
                        public final void run() {
                            DeepControlActivity.this.lambda$showProcessMenu$201(row);
                        }
                    };
                } else {
                    runnable = null;
                }
            } else {
                runnable = null;
            }
            arrayList.add(runnable);
            i++;
        }
        popupMenu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda177
            @Override // android.widget.PopupMenu.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem2) {
                return DeepControlActivity.lambda$showProcessMenu$202(arrayList, menuItem2);
            }
        });
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showProcessMenu$201(ProcessRules.Row row) {
        toggleEnabledFor(row.packageName);
    }

    static /* synthetic */ boolean lambda$showProcessMenu$202(List list, MenuItem menuItem) {
        int itemId = menuItem.getItemId();
        if (itemId >= 0 && itemId < list.size() && list.get(itemId) != null) {
            ((Runnable) list.get(itemId)).run();
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: killProcess, reason: merged with bridge method [inline-methods] */
    public void lambda$showProcessMenu$200(ProcessRules.Row row) {
        String str;
        final String str2 = row.packageName;
        if (row.refuseReason != null) {
            str = "The bridge will refuse this — " + row.refuseReason + " The attempt is still written to the audit log.\n\n";
        } else if (!row.systemUser) {
            str = "";
        } else {
            str = "This is a system process, not an app process.\n\n";
        }
        confirm(isSystemApp(str2) || BridgeControl.REFUSE_DESTRUCTIVE.contains(str2), "Kill " + row.name + " (PID " + row.pid + ")?", str + "This force-stops " + targetName(str2) + ": every process of the app ends, including PID " + row.pid + ". Android gives the shell user no per-process kill, so the app is stopped as a whole. It can be opened again normally.", "Kill", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda206
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$killProcess$203(str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$killProcess$203(String str) {
        return BridgeControl.forceStop(this, BridgeControl.ORIGIN_UI, str);
    }

    private void confirm(boolean z, String str, String str2, String str3, BridgeCall bridgeCall) {
        confirm(z, str, str2, str3, bridgeCall, null);
    }

    private void confirm(boolean z, final String str, String str2, String str3, final BridgeCall bridgeCall, final Runnable runnable) {
        confirmAction(z, str, str2, str3, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda87
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$confirm$204(str, bridgeCall, runnable);
            }
        });
    }

    private void confirmAction(boolean z, String str, String str2, String str3, final Runnable runnable) {
        if (!z) {
            Ui.dialogBuilder(this).setTitle(str).setMessage(str2 + "\n\nThis attempt will be written to the audit log.").setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton(str3, new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda191
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    runnable.run();
                }
            }).show();
        } else {
            strongConfirm(str, str2, str3, runnable);
        }
    }

    private void confirmJournaled(boolean z, String str, String str2, String str3, Draft draft, BridgeCall bridgeCall) {
        confirmJournaled(z, str, str2, str3, draft, bridgeCall, null);
    }

    private void confirmJournaled(boolean z, final String str, String str2, String str3, final Draft draft, final BridgeCall bridgeCall, final Runnable runnable) {
        confirmAction(z, str, str2, str3, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda33
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$confirmJournaled$206(str, draft, bridgeCall, runnable);
            }
        });
    }

    private void strongConfirm(String str, String str2, String str3, final Runnable runnable) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        linearLayoutColumn.addView(Ui.body(this, str2 + "\n\nStrong confirmation: press and hold the button below for 3 seconds. This attempt will be written to the audit log."));
        final Button button = Ui.button(this, "Press and hold to confirm", false);
        linearLayoutColumn.addView(button, Ui.wrap(0, 14, 0, 0, this));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(this).setTitle(str).setView(scrollView).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).create();
        final Runnable runnable2 = new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda28
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.lambda$strongConfirm$207(alertDialogCreate, runnable);
            }
        };
        button.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda29
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return DeepControlActivity.this.lambda$strongConfirm$208(button, runnable2, view, motionEvent);
            }
        });
        alertDialogCreate.show();
    }

    static /* synthetic */ void lambda$strongConfirm$207(AlertDialog alertDialog, Runnable runnable) {
        alertDialog.dismiss();
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$strongConfirm$208(Button button, Runnable runnable, View view, MotionEvent motionEvent) {
        if (motionEvent.getAction() == 0) {
            button.setText("Keep holding…");
            this.ui.postDelayed(runnable, 3000L);
            return true;
        }
        if (motionEvent.getAction() == 1 || motionEvent.getAction() == 3) {
            this.ui.removeCallbacks(runnable);
            button.setText("Press and hold to confirm");
            return true;
        }
        return false;
    }

    private void runCall(String str, BridgeCall bridgeCall) {
        lambda$confirm$204(str, bridgeCall, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: runCall, reason: merged with bridge method [inline-methods] */
    public void lambda$confirm$204(String str, BridgeCall bridgeCall, Runnable runnable) {
        runCallWithResult(str, bridgeCall, runnable, true, null);
    }

    private void runCallWithResult(final String str, final BridgeCall bridgeCall, final Runnable runnable, boolean z, final ResultCallback resultCallback) {
        if (z) {
            scrollToResult();
        }
        this.output.setText(str + "\n\nWorking…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda184
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$runCallWithResult$210(bridgeCall, str, runnable, resultCallback);
            }
        }, "bridge-control").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runCallWithResult$210(BridgeCall bridgeCall, final String str, final Runnable runnable, final ResultCallback resultCallback) {
        final ShellBridgeClient.Response responseRun = bridgeCall.run();
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda265
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$runCallWithResult$209(str, responseRun, runnable, resultCallback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runCallWithResult$209(String str, ShellBridgeClient.Response response, Runnable runnable, ResultCallback resultCallback) {
        String str2;
        TextView textView = this.output;
        if (response.ok) {
            str2 = response.text;
        } else {
            str2 = "Refused / failed: " + response.error;
        }
        textView.setText(str + "\n\n" + str2);
        ping();
        refreshTarget();
        loadProcesses();
        if (runnable != null) {
            runnable.run();
        }
        if (resultCallback != null) {
            resultCallback.onResult(response.ok, response.text, response.error);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Draft {
        String current;
        String detail;
        String key;
        String namespace;
        String op;
        String pkg;
        String previous;
        boolean restorable;
        String target;
        String unrestorableReason;

        private Draft() {
            this.restorable = true;
        }
    }

    private Draft draft(String str, String str2, String str3, String str4, String str5, String str6, String str7, String str8) {
        return draft(str, str2, str3, str4, "The previous value could not be read.", str5, str6, str7, str8);
    }

    private Draft draft(String str, String str2, String str3, String str4, String str5, String str6, String str7, String str8, String str9) {
        Draft draft = new Draft();
        draft.op = str;
        draft.target = str2;
        draft.previous = str3;
        draft.current = str4;
        draft.pkg = str6;
        draft.namespace = str7;
        draft.key = str8;
        draft.detail = str9;
        if (str3 == null) {
            draft.restorable = false;
            draft.unrestorableReason = str5;
        }
        return draft;
    }

    private Draft cannotUndoDraft(String str, String str2, String str3, String str4, String str5, String str6, String str7) {
        Draft draft = new Draft();
        draft.op = str;
        draft.target = str2;
        draft.restorable = false;
        draft.unrestorableReason = str3;
        draft.pkg = str4;
        draft.namespace = str5;
        draft.key = str6;
        draft.detail = str7;
        if ("CLEAR_APP_DATA".equals(str)) {
            draft.current = "cleared";
        } else if ("WIFI_FORGET".equals(str)) {
            draft.current = "forgotten";
        } else if ("USER_REMOVE".equals(str)) {
            draft.current = "removed";
        } else if ("TRIM_CACHES".equals(str)) {
            draft.current = "trimmed";
        } else if ("USER_CREATE".equals(str)) {
            draft.current = "created";
        } else if ("INSTALL_APK".equals(str)) {
            draft.current = "installed";
        }
        return draft;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: runJournaled, reason: merged with bridge method [inline-methods] */
    public void lambda$confirmJournaled$206(String str, Draft draft, BridgeCall bridgeCall, Runnable runnable) {
        final ChangeJournal.Entry entryRecord = this.journal.record(draft.op, draft.target, draft.previous, draft.current, draft.restorable, draft.unrestorableReason, draft.pkg, draft.namespace, draft.key, draft.detail);
        runCallWithResult(str, bridgeCall, runnable, true, new ResultCallback() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda211
            @Override // app.control.launcher.DeepControlActivity.ResultCallback
            public final void onResult(boolean z, String str2, String str3) {
                DeepControlActivity.this.lambda$runJournaled$211(entryRecord, z, str2, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runJournaled$211(ChangeJournal.Entry entry, boolean z, String str, String str2) {
        if (z) {
            this.journal.markApplied(entry.id);
        } else {
            this.journal.drop(entry.id);
        }
        refreshHistory();
        refreshSettingRestoreButtons();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: runRestore, reason: merged with bridge method [inline-methods] */
    public void lambda$confirmRestore$213(String str, final ChangeJournal.Entry entry, BridgeCall bridgeCall, Runnable runnable) {
        runCallWithResult(str, bridgeCall, runnable, true, new ResultCallback() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda59
            @Override // app.control.launcher.DeepControlActivity.ResultCallback
            public final void onResult(boolean z, String str2, String str3) {
                DeepControlActivity.this.lambda$runRestore$212(entry, z, str2, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runRestore$212(ChangeJournal.Entry entry, boolean z, String str, String str2) {
        if (z) {
            this.journal.markRestored(entry.id);
        }
        refreshHistory();
        refreshSettingRestoreButtons();
    }

    private void confirmRestore(boolean z, final String str, String str2, String str3, final ChangeJournal.Entry entry, final BridgeCall bridgeCall, final Runnable runnable) {
        confirmAction(z, str, str2, str3, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda181
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$confirmRestore$213(str, entry, bridgeCall, runnable);
            }
        });
    }

    private void restoreEntry(ChangeJournal.Entry entry) {
        if (entry == null || entry.restored) {
            return;
        }
        if (!entry.restorable) {
            Toast.makeText(this, entry.unrestorableReason != null ? entry.unrestorableReason : "This change cannot be undone.", 1).show();
            return;
        }
        if (ProtectedOverride.OVERRIDE_OP.equals(entry.op) && entry.pkg != null) {
            enableDisableFlow(entry.pkg, "true".equals(entry.previous), entry);
            return;
        }
        BridgeCall bridgeCallRestoreCallFor = restoreCallFor(entry);
        if (bridgeCallRestoreCallFor == null) {
            Toast.makeText(this, "No restore is available for this change.", 1).show();
            return;
        }
        confirmRestore(ChangeJournal.OP_DEVICE_CONFIG_PUT.equals(entry.op), "Restore " + entry.target + "?", "This writes the recorded before-value back through the same control.\n\nNow: " + ChangeJournal.formatValue(entry, entry.current) + "\nRestore to: " + ChangeJournal.formatValue(entry, entry.previous) + ".", "Restore", entry, bridgeCallRestoreCallFor, afterFor(entry));
    }

    private Runnable afterFor(ChangeJournal.Entry entry) {
        if (ChangeJournal.OP_DEVICE_CONFIG_PUT.equals(entry.op)) {
            return new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda172
                @Override // java.lang.Runnable
                public final void run() {
                    DeepControlActivity.this.loadFlags();
                }
            };
        }
        if (ChangeJournal.OP_SETTING_PUT.equals(entry.op) || ChangeJournal.OP_LAUNCHER_SETTING.equals(entry.op) || entry.op.startsWith("WM_") || "NIGHT_SET".equals(entry.op)) {
            return new DeepControlActivity$$ExternalSyntheticLambda6(this);
        }
        if (entry.op.startsWith("BATTERY_") || "DOZE".equals(entry.op) || "STANDBY_SET".equals(entry.op)) {
            return new DeepControlActivity$$ExternalSyntheticLambda19(this);
        }
        if ("UNINSTALL_USER".equals(entry.op)) {
            return new DeepControlActivity$$ExternalSyntheticLambda13(this);
        }
        return null;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:56:0x00cb  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    private BridgeCall restoreCallFor(final ChangeJournal.Entry entry) {
        byte b;
        String str = entry.op;
        switch (str.hashCode()) {
            case -1644355289:
                if (!str.equals("WM_SET_SIZE")) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case -1346138840:
                if (!str.equals("UNINSTALL_USER")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case -1206692568:
                if (!str.equals("REVOKE_PERMISSION")) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case -786297106:
                if (!str.equals(ChangeJournal.OP_LAUNCHER_SETTING)) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case -709637575:
                if (!str.equals("BATTERY_UNPLUG")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case -537133573:
                if (!str.equals(ChangeJournal.OP_DEVICE_CONFIG_PUT)) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case -378733227:
                if (!str.equals("BATTERY_SET_LEVEL")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case -223906202:
                if (!str.equals(ProtectedOverride.OVERRIDE_OP)) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case -141353093:
                if (!str.equals("NIGHT_SET")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 2104566:
                if (!str.equals("DOZE")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case 381733808:
                if (!str.equals("SET_PRIVATE_DNS")) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case 400469879:
                if (!str.equals("WM_SET_OVERSCAN")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 573638898:
                if (!str.equals("GRANT_PERMISSION")) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 855801314:
                if (!str.equals("WM_SET_DENSITY")) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 1024794512:
                if (!str.equals("STANDBY_SET")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 1426879356:
                if (!str.equals("SET_APP_OP")) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 2032035936:
                if (!str.equals(ChangeJournal.OP_SETTING_PUT)) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda240
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$214(entry);
                    }
                };
            case 1:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda247
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$215(entry);
                    }
                };
            case 2:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda248
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$216(entry);
                    }
                };
            case 3:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda249
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$217(entry);
                    }
                };
            case 4:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda250
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$218(entry);
                    }
                };
            case 5:
                String[] strArrSplit = entry.previous.split("x");
                if (strArrSplit.length != 2) {
                    return null;
                }
                try {
                    final int i = Integer.parseInt(strArrSplit[0]);
                    final int i2 = Integer.parseInt(strArrSplit[1]);
                    return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda251
                        @Override // app.control.launcher.DeepControlActivity.BridgeCall
                        public final ShellBridgeClient.Response run() {
                            return DeepControlActivity.this.lambda$restoreCallFor$219(i, i2);
                        }
                    };
                } catch (Exception e) {
                    return null;
                }
            case 6:
                try {
                    final int i3 = Integer.parseInt(entry.previous);
                    return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda252
                        @Override // app.control.launcher.DeepControlActivity.BridgeCall
                        public final ShellBridgeClient.Response run() {
                            return DeepControlActivity.this.lambda$restoreCallFor$220(i3);
                        }
                    };
                } catch (Exception e2) {
                    return null;
                }
            case 7:
                String[] strArrSplit2 = entry.previous.split(",");
                if (strArrSplit2.length != 4) {
                    return null;
                }
                try {
                    final int i4 = Integer.parseInt(strArrSplit2[0]);
                    final int i5 = Integer.parseInt(strArrSplit2[1]);
                    final int i6 = Integer.parseInt(strArrSplit2[2]);
                    final int i7 = Integer.parseInt(strArrSplit2[3]);
                    return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda253
                        @Override // app.control.launcher.DeepControlActivity.BridgeCall
                        public final ShellBridgeClient.Response run() {
                            return DeepControlActivity.this.lambda$restoreCallFor$221(i4, i5, i6, i7);
                        }
                    };
                } catch (Exception e3) {
                    return null;
                }
            case 8:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda254
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$222(entry);
                    }
                };
            case 9:
            case 10:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda255
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$223();
                    }
                };
            case 11:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda241
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$224();
                    }
                };
            case 12:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda242
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$225(entry);
                    }
                };
            case 13:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda243
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$226(entry);
                    }
                };
            case 14:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda244
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$227(entry);
                    }
                };
            case 15:
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda245
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$228(entry);
                    }
                };
            case 16:
                String str2 = entry.previous == null ? "" : entry.previous;
                int iIndexOf = str2.indexOf(124);
                final String strSubstring = iIndexOf < 0 ? str2 : str2.substring(0, iIndexOf);
                final String strSubstring2 = iIndexOf >= 0 ? str2.substring(iIndexOf + 1) : "";
                return new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda246
                    @Override // app.control.launcher.DeepControlActivity.BridgeCall
                    public final ShellBridgeClient.Response run() {
                        return DeepControlActivity.this.lambda$restoreCallFor$229(strSubstring, strSubstring2);
                    }
                };
            default:
                return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$214(ChangeJournal.Entry entry) {
        return BridgeControl.setAppEnabled(this, BridgeControl.ORIGIN_UI, entry.pkg, "true".equals(entry.previous));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$215(ChangeJournal.Entry entry) {
        return BridgeControl.installExisting(this, BridgeControl.ORIGIN_UI, entry.pkg);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$216(ChangeJournal.Entry entry) {
        return BridgeControl.settingPut(this, BridgeControl.ORIGIN_UI, entry.namespace, entry.key, entry.previous);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$217(ChangeJournal.Entry entry) {
        return BridgeControl.setLauncherSetting(this, BridgeControl.ORIGIN_UI, entry.key, entry.previous);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$218(ChangeJournal.Entry entry) {
        return BridgeControl.deviceConfigPut(this, BridgeControl.ORIGIN_UI, entry.namespace, entry.key, entry.previous);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$219(int i, int i2) {
        return BridgeControl.wmSetSize(this, BridgeControl.ORIGIN_UI, i, i2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$220(int i) {
        return BridgeControl.wmSetDensity(this, BridgeControl.ORIGIN_UI, i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$221(int i, int i2, int i3, int i4) {
        return BridgeControl.wmSetOverscan(this, BridgeControl.ORIGIN_UI, i, i2, i3, i4);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$222(ChangeJournal.Entry entry) {
        return BridgeControl.nightSet(this, BridgeControl.ORIGIN_UI, entry.previous);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$223() {
        return BridgeControl.batteryReset(this, BridgeControl.ORIGIN_UI);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$224() {
        return BridgeControl.doze(this, BridgeControl.ORIGIN_UI, "unforce");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$225(ChangeJournal.Entry entry) {
        return BridgeControl.standbySet(this, BridgeControl.ORIGIN_UI, entry.pkg, entry.previous);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$226(ChangeJournal.Entry entry) {
        return BridgeControl.revokePermission(this, BridgeControl.ORIGIN_UI, entry.pkg, entry.detail);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$227(ChangeJournal.Entry entry) {
        return BridgeControl.grantPermission(this, BridgeControl.ORIGIN_UI, entry.pkg, entry.detail);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$228(ChangeJournal.Entry entry) {
        return BridgeControl.setAppOp(this, BridgeControl.ORIGIN_UI, entry.pkg, entry.detail, entry.previous);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreCallFor$229(String str, String str2) {
        return BridgeControl.setPrivateDns(this, BridgeControl.ORIGIN_UI, str, str2);
    }

    private void replayEntries(final List<ChangeJournal.Entry> list, final String str) {
        scrollToResult();
        this.output.setText(str + "\n\nWorking through " + list.size() + " change" + (list.size() == 1 ? "" : "s") + "…");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda32
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$replayEntries$231(list, str);
            }
        }, "bridge-restore").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$replayEntries$231(final List list, final String str) {
        ShellBridgeClient.Response responseRun;
        StringBuilder sb = new StringBuilder();
        Iterator it = list.iterator();
        int i = 0;
        while (it.hasNext()) {
            ChangeJournal.Entry entry = (ChangeJournal.Entry) it.next();
            BridgeCall bridgeCallRestoreCallFor = restoreCallFor(entry);
            if (bridgeCallRestoreCallFor == null) {
                sb.append("✗ ").append(ChangeJournal.opLabel(entry.op)).append(" — ").append(entry.target).append(": no restore available.\n");
            } else {
                try {
                    responseRun = bridgeCallRestoreCallFor.run();
                } catch (Exception e) {
                    responseRun = null;
                }
                if (responseRun != null && responseRun.ok) {
                    this.journal.markRestored(entry.id);
                    i++;
                    sb.append("✓ ").append(ChangeJournal.opLabel(entry.op)).append(" — ").append(entry.target).append(": restored to ").append(ChangeJournal.formatValue(entry, entry.previous)).append(".\n");
                } else {
                    sb.append("✗ ").append(ChangeJournal.opLabel(entry.op)).append(" — ").append(entry.target).append(": ").append(responseRun == null ? SentReplies.FAILED : responseRun.error).append(StringUtils.LF);
                }
            }
        }
        final String string = sb.toString();
        final int iRestored = i;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda179
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$replayEntries$230(str, iRestored, list, string);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$replayEntries$230(String str, int i, List list, String str2) {
        this.output.setText(str + "\n\nRestored " + i + " of " + list.size() + ".\n\n" + str2);
        ping();
        refreshTarget();
        loadProcesses();
        loadDisplay();
        loadPower();
        loadFlags();
        loadRemoved();
        refreshHistory();
        refreshSettingRestoreButtons();
    }

    private void restoreAllChanges() {
        String str;
        final List<ChangeJournal.Entry> listRestorePlan = this.journal.restorePlan();
        int i = 0;
        for (ChangeJournal.Entry entry : this.journal.newestFirst()) {
            if (!entry.restored && !entry.restorable) {
                i++;
            }
        }
        if (listRestorePlan.isEmpty()) {
            Toast.makeText(this, "No restorable changes are recorded.", 1).show();
            return;
        }
        String str2 = "This writes the recorded before-value back for " + listRestorePlan.size() + " change" + (listRestorePlan.size() == 1 ? "" : "s") + ", newest first, through the same governed controls.";
        if (i > 0) {
            str = str2 + StringUtils.SPACE + i + " recorded change" + (i != 1 ? "s" : "") + " cannot be undone and will be skipped.";
        } else {
            str = str2;
        }
        confirmAction(true, "Restore all changes?", str, "Restore all", new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda236
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$restoreAllChanges$232(listRestorePlan);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$restoreAllChanges$232(List list) {
        replayEntries(list, "Restore all changes");
    }

    private void resetAllFlags() {
        String str;
        final List<ChangeJournal.Entry> listFlagRestorePlan = this.journal.flagRestorePlan();
        int i = 0;
        for (ChangeJournal.Entry entry : this.journal.newestFirst()) {
            if (!entry.restored && !entry.restorable && ChangeJournal.isFlagOp(entry.op)) {
                i++;
            }
        }
        if (listFlagRestorePlan.isEmpty()) {
            Toast.makeText(this, "No flag or setting change is recorded yet.", 1).show();
            return;
        }
        String str2 = "This restores " + listFlagRestorePlan.size() + " flag or setting change" + (listFlagRestorePlan.size() == 1 ? "" : "s") + " to the value recorded before this app first changed each one, newest first. Flags the app never changed are untouched; flags changed outside the app can't be known.";
        if (i > 0) {
            str = str2 + StringUtils.SPACE + i + " recorded flag change" + (i != 1 ? "s" : "") + " cannot be undone and will be skipped.";
        } else {
            str = str2;
        }
        confirmAction(true, "Reset all flags to defaults?", str, "Reset all flags", new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda187
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$resetAllFlags$233(listFlagRestorePlan);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetAllFlags$233(List list) {
        replayEntries(list, "Reset all flags to defaults");
    }

    private void refreshHistory() {
        if (this.historyRows == null) {
            return;
        }
        List<ChangeJournal.Entry> listNewestFirst = this.journal.newestFirst();
        this.historyRows.removeAllViews();
        int iMin = Math.min(listNewestFirst.size(), 100);
        boolean z = false;
        for (int i = 0; i < iMin; i++) {
            this.historyRows.addView(historyRowView(listNewestFirst.get(i)));
        }
        if (listNewestFirst.isEmpty()) {
            this.historyStatus.setText("No changes recorded yet.");
        } else {
            this.historyStatus.setText(listNewestFirst.size() + " recorded change" + (listNewestFirst.size() == 1 ? "" : "s") + (listNewestFirst.size() > iMin ? " — showing the newest " + iMin : "") + ".");
        }
        for (ChangeJournal.Entry entry : listNewestFirst) {
            if (!entry.restored && entry.restorable) {
                z = true;
                break;
            }
        }
        this.restoreAllButton.setEnabled(z);
    }

    private View historyRowView(final ChangeJournal.Entry entry) {
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(Ui.text(this, ChangeJournal.describe(entry), 14.0f, Ui.TEXT));
        if (!entry.restored && entry.restorable) {
            Button buttonSmallButton = Ui.smallButton(this, "Restore");
            buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda193
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$historyRowView$234(entry, view);
                }
            });
            linearLayoutRow.addView(buttonSmallButton);
        }
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$historyRowView$234(ChangeJournal.Entry entry, View view) {
        restoreEntry(entry);
    }

    private void refreshSettingRestoreButtons() {
        if (this.settingRestoreButtons == null) {
            return;
        }
        for (int i = 0; i < BridgeOps.SETTINGS.length; i++) {
            BridgeOps.SettingDef settingDef = BridgeOps.SETTINGS[i];
            this.settingRestoreButtons[i].setVisibility(this.journal.recordedDefault(settingDef.namespace, settingDef.key) != null ? 0 : 8);
        }
    }

    private void restoreSetting(final BridgeOps.SettingDef settingDef) {
        final String strRecordedDefault = this.journal.recordedDefault(settingDef.namespace, settingDef.key);
        if (strRecordedDefault == null) {
            return;
        }
        final String str = BridgeOps.settingDisplay(settingDef, strRecordedDefault);
        confirmAction(false, "Restore " + settingDef.label + " to " + str + "?", "This writes the value recorded before this app first changed " + settingDef.label + " back through the same control.", "Restore", new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda227
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$restoreSetting$237(settingDef, str, strRecordedDefault);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$restoreSetting$237(final BridgeOps.SettingDef settingDef, String str, final String str2) {
        runCallWithResult("Restore " + settingDef.label + " to " + str + "?", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda220
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$restoreSetting$235(settingDef, str2);
            }
        }, null, true, new ResultCallback() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda221
            @Override // app.control.launcher.DeepControlActivity.ResultCallback
            public final void onResult(boolean z, String str3, String str4) {
                DeepControlActivity.this.lambda$restoreSetting$236(settingDef, z, str3, str4);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$restoreSetting$235(BridgeOps.SettingDef settingDef, String str) {
        return BridgeControl.settingPut(this, BridgeControl.ORIGIN_UI, settingDef.namespace, settingDef.key, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$restoreSetting$236(BridgeOps.SettingDef settingDef, boolean z, String str, String str2) {
        if (z) {
            this.journal.markRestoredFor(settingDef.namespace, settingDef.key);
        }
        refreshHistory();
        refreshSettingRestoreButtons();
        loadDisplay();
    }

    private void loadFlagNamespaces() {
        this.flagStatus.setText("Loading…");
        this.flagRows.removeAllViews();
        this.flagRaw.setText("");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadFlagNamespaces$239();
            }
        }, "bridge-deviceconfig").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadFlagNamespaces$239() {
        final String str;
        ShellBridgeClient.Response responseDeviceConfigList = ShellBridgeClient.deviceConfigList(this, "");
        final ArrayList arrayList = new ArrayList();
        if (!responseDeviceConfigList.ok) {
            str = responseDeviceConfigList.error;
        } else {
            arrayList.addAll(ConfigFlags.sortedNamespaces(ConfigFlags.parse(responseDeviceConfigList.text, null)));
            str = null;
        }
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda269
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadFlagNamespaces$238(str, arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadFlagNamespaces$238(String str, List list) {
        if (str != null) {
            this.flagStatus.setText("Flags are unavailable.\n" + str);
            return;
        }
        if (list.isEmpty()) {
            this.flagStatus.setText("No flag namespaces were listed.");
            return;
        }
        int iMin = Math.min(list.size(), 200);
        this.populatingNamespaces = true;
        this.flagNamespaceAdapter.clear();
        for (int i = 0; i < iMin; i++) {
            this.flagNamespaceAdapter.add((String) list.get(i));
        }
        String string = Prefs.get(this).getString(Prefs.KEY_LAST_FLAG_NAMESPACE, null);
        int position = string == null ? 0 : this.flagNamespaceAdapter.getPosition(string);
        if (position < 0) {
            position = 0;
        }
        this.flagNamespaceSpinner.setSelection(position);
        this.populatingNamespaces = false;
        this.flagNote.setText(list.size() > iMin ? "First 200 of " + list.size() + " namespaces." : "");
        this.currentFlagNamespace = this.flagNamespaceAdapter.getItem(position);
        Prefs.get(this).edit().putString(Prefs.KEY_LAST_FLAG_NAMESPACE, this.currentFlagNamespace).apply();
        this.dcNamespaceInput.setText(this.currentFlagNamespace);
        loadFlags();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadFlags() {
        String item = this.currentFlagNamespace;
        if (item == null || item.isEmpty()) {
            if (this.flagNamespaceAdapter != null && this.flagNamespaceAdapter.getCount() > 0) {
                item = this.flagNamespaceAdapter.getItem(0);
            } else {
                loadFlagNamespaces();
                return;
            }
        }
        this.currentFlagNamespace = item;
        final String strNamespace = item;
        this.flagStatus.setText("Loading…");
        this.flagRows.removeAllViews();
        this.flagRaw.setText("");
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda171
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadFlags$241(strNamespace);
            }
        }, "bridge-deviceconfig").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadFlags$241(String str) {
        // M2: dex294 bytecode keeps the raw text in str2 when no flags were
        // parsed and the text is non-empty (lambda$loadFlags$240 shows it);
        // jadx appended an unconditional str2 = null that erased it and
        // made the final variable illegally reassigned.
        String str2 = null;
        ShellBridgeClient.Response responseDeviceConfigList = ShellBridgeClient.deviceConfigList(this, str);
        final ArrayList arrayList = new ArrayList();
        String str3 = null;
        if (!responseDeviceConfigList.ok) {
            str3 = responseDeviceConfigList.error;
        } else {
            ConfigFlags.ParseResult parseResult = ConfigFlags.parse(responseDeviceConfigList.text, str);
            if (parseResult.sawFlags()) {
                arrayList.addAll(parseResult.flags);
            } else if (!responseDeviceConfigList.text.trim().isEmpty()) {
                str2 = responseDeviceConfigList.text;
            }
        }
        final String strError = str3;
        final String strRaw = str2;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$loadFlags$240(strError, strRaw, arrayList);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadFlags$240(String str, String str2, List list) {
        if (str != null) {
            this.flagStatus.setText("Flags are unavailable.\n" + str);
            return;
        }
        if (str2 != null && list.isEmpty()) {
            this.flagStatus.setText("The flag list could not be parsed.");
            this.flagRaw.setText(str2);
            return;
        }
        renderFlags(list);
        this.flagStatus.setText(list.size() + " flag" + (list.size() == 1 ? "" : "s"));
        if (str2 != null) {
            this.flagRaw.setText(str2);
        }
        refreshSettingRestoreButtons();
    }

    private void renderFlags(List<ConfigFlags.Flag> list) {
        this.flagRows.removeAllViews();
        List<ConfigFlags.Group> listGroup = ConfigFlags.group(list);
        Iterator<ConfigFlags.Group> it = listGroup.iterator();
        int i = 0;
        while (it.hasNext()) {
            for (ConfigFlags.Flag flag : it.next().flags) {
                if (i >= 400) {
                    break;
                }
                this.flagRows.addView(flagRowView(flag));
                i++;
            }
            if (i >= 400) {
                break;
            }
        }
        int i2 = ConfigFlags.totalFlags(listGroup);
        if (i2 > i) {
            this.flagRows.addView(Ui.body(this, "Showing " + i + " of " + i2 + " flags."));
        }
    }

    private View flagRowView(final ConfigFlags.Flag flag) {
        final LinearLayout linearLayoutRow = Ui.row(this);
        TextView textViewText = Ui.text(this, flag.key + StringUtils.LF + ConfigFlags.displayValue(flag.value), 14.0f, Ui.TEXT);
        textViewText.setTypeface(Typeface.MONOSPACE);
        textViewText.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow.addView(textViewText);
        if (ConfigFlags.isBooleanValue(flag.value)) {
            final Switch r1 = new Switch(this);
            r1.setChecked("true".equals(flag.value));
            r1.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda212
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    DeepControlActivity.this.lambda$flagRowView$242(r1, flag, view);
                }
            });
            linearLayoutRow.addView(r1);
        }
        linearLayoutRow.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda213
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                DeepControlActivity.this.lambda$flagRowView$243(flag, view);
            }
        });
        linearLayoutRow.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda214
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return DeepControlActivity.this.lambda$flagRowView$244(linearLayoutRow, flag, view);
            }
        });
        return linearLayoutRow;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$flagRowView$242(Switch r2, ConfigFlags.Flag flag, View view) {
        r2.setChecked("true".equals(flag.value));
        toggleFlag(flag);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$flagRowView$243(ConfigFlags.Flag flag, View view) {
        this.dcNamespaceInput.setText(flag.namespace);
        this.dcKeyInput.setText(flag.key);
        readDeviceConfig();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$flagRowView$244(LinearLayout linearLayout, ConfigFlags.Flag flag, View view) {
        showFlagMenu(linearLayout, flag);
        return true;
    }

    private void toggleFlag(final ConfigFlags.Flag flag) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda180
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$toggleFlag$246(flag);
            }
        }, "bridge-deviceconfig").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleFlag$246(final ConfigFlags.Flag flag) {
        ShellBridgeClient.Response responseDeviceConfigGet = ShellBridgeClient.deviceConfigGet(this, flag.namespace, flag.key);
        final String str = responseDeviceConfigGet.ok ? responseDeviceConfigGet.text : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda182
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$toggleFlag$245(str, flag);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toggleFlag$245(String str, ConfigFlags.Flag flag) {
        String str2 = ConfigFlags.toggleValue(str);
        if (str2 == null) {
            Toast.makeText(this, "That flag no longer has a true/false value.", 1).show();
            loadFlags();
        } else {
            lambda$setDeviceConfig$176(flag.namespace, flag.key, str2, str);
        }
    }

    private void showFlagMenu(View view, final ConfigFlags.Flag flag) {
        PopupMenu popupMenu = new PopupMenu(this, view);
        popupMenu.getMenu().add("Change value…").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda209
            @Override // android.view.MenuItem.OnMenuItemClickListener
            public final boolean onMenuItemClick(MenuItem menuItem) {
                return DeepControlActivity.this.lambda$showFlagMenu$247(flag, menuItem);
            }
        });
        final String strRecordedDefault = this.journal.recordedDefault(flag.namespace, flag.key);
        if (strRecordedDefault != null) {
            popupMenu.getMenu().add("Reset to recorded default").setOnMenuItemClickListener(new MenuItem.OnMenuItemClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda210
                @Override // android.view.MenuItem.OnMenuItemClickListener
                public final boolean onMenuItemClick(MenuItem menuItem) {
                    return DeepControlActivity.this.lambda$showFlagMenu$248(flag, strRecordedDefault, menuItem);
                }
            });
        }
        popupMenu.show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showFlagMenu$247(ConfigFlags.Flag flag, MenuItem menuItem) {
        changeFlagValue(flag);
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$showFlagMenu$248(ConfigFlags.Flag flag, String str, MenuItem menuItem) {
        resetFlagToDefault(flag, str);
        return true;
    }

    private void changeFlagValue(final ConfigFlags.Flag flag) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda271
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$changeFlagValue$251(flag);
            }
        }, "bridge-deviceconfig").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$changeFlagValue$251(final ConfigFlags.Flag flag) {
        ShellBridgeClient.Response responseDeviceConfigGet = ShellBridgeClient.deviceConfigGet(this, flag.namespace, flag.key);
        final String str = responseDeviceConfigGet.ok ? responseDeviceConfigGet.text : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda83
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$changeFlagValue$250(str, flag);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$changeFlagValue$250(final String str, final ConfigFlags.Flag flag) {
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        final EditText editTextInput = Ui.input(this, "New value (blank clears the flag)");
        if (str != null && !"null".equals(str)) {
            editTextInput.setText(str);
        }
        linearLayoutColumn.addView(editTextInput);
        Ui.dialogBuilder(this).setTitle(flag.namespace + " / " + flag.key).setView(linearLayoutColumn).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).setPositiveButton("Set flag", new DialogInterface.OnClickListener() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda261
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                DeepControlActivity.this.lambda$changeFlagValue$249(editTextInput, flag, str, dialogInterface, i);
            }
        }).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$changeFlagValue$249(EditText editText, ConfigFlags.Flag flag, String str, DialogInterface dialogInterface, int i) {
        String string = editText.getText().toString();
        if (!BridgeOps.validConfigValue(string)) {
            Toast.makeText(this, "Value must be a single line of at most 512 characters.", 1).show();
        } else {
            lambda$setDeviceConfig$176(flag.namespace, flag.key, string, str);
        }
    }

    private void resetFlagToDefault(final ConfigFlags.Flag flag, final String str) {
        confirmAction(true, "Reset " + flag.namespace + " / " + flag.key + "?", "This writes the value recorded before this app first changed this flag back through the same control.\n\nRestore to: " + (str.isEmpty() ? "(cleared)" : ConfigFlags.displayValue(str)) + ".", "Reset", new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda201
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$resetFlagToDefault$254(flag, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetFlagToDefault$254(final ConfigFlags.Flag flag, final String str) {
        runCallWithResult("Reset " + flag.namespace + " / " + flag.key + "?", new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda76
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$resetFlagToDefault$252(flag, str);
            }
        }, null, true, new ResultCallback() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda77
            @Override // app.control.launcher.DeepControlActivity.ResultCallback
            public final void onResult(boolean z, String str2, String str3) {
                DeepControlActivity.this.lambda$resetFlagToDefault$253(flag, z, str2, str3);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$resetFlagToDefault$252(ConfigFlags.Flag flag, String str) {
        return BridgeControl.deviceConfigPut(this, BridgeControl.ORIGIN_UI, flag.namespace, flag.key, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$resetFlagToDefault$253(ConfigFlags.Flag flag, boolean z, String str, String str2) {
        if (z) {
            this.journal.markRestoredFor(flag.namespace, flag.key);
        }
        refreshHistory();
        loadFlags();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: setDeviceConfigWith, reason: merged with bridge method [inline-methods] */
    public void lambda$setDeviceConfig$176(final String str, final String str2, final String str3, String str4) {
        String str5;
        String str6;
        if (str4 == null) {
            str5 = "could not be read";
        } else if ("null".equals(str4)) {
            str5 = "not set";
        } else {
            str5 = str4.isEmpty() ? "(empty)" : str4;
        }
        String str7 = (str4 == null || "null".equals(str4)) ? null : str4;
        if (str4 == null) {
            str6 = "The previous value could not be read.";
        } else {
            str6 = "The flag was not set before this app changed it — restoring it would need a delete the bridge does not offer.";
        }
        confirmJournaled(true, "Set " + str + " / " + str2 + "?", "System behavior flag — changing it can alter how Android behaves.\n\nNow: " + str5 + "\nNew: " + (str3.isEmpty() ? "(cleared)" : str3), "Set flag", draft(ChangeJournal.OP_DEVICE_CONFIG_PUT, str + " / " + str2, str7, str3, str6, null, str, str2, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda53
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$setDeviceConfigWith$255(str, str2, str3);
            }
        }, new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda54
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$setDeviceConfigWith$256();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setDeviceConfigWith$255(String str, String str2, String str3) {
        return BridgeControl.deviceConfigPut(this, BridgeControl.ORIGIN_UI, str, str2, str3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setDeviceConfigWith$256() {
        readDeviceConfig();
        loadFlags();
    }

    private void setPrivateDnsFlow(final String str, final String str2, String str3, String str4, String str5) {
        String string = Settings.Global.getString(getContentResolver(), "private_dns_mode");
        String string2 = Settings.Global.getString(getContentResolver(), "private_dns_specifier");
        if (string == null) {
            string = "opportunistic";
        }
        if (string2 == null) {
            string2 = "";
        }
        confirmJournaled(false, str3, str4, str5, draft("SET_PRIVATE_DNS", "Private DNS", string + "|" + string2, str + "|" + str2, null, null, null, null), new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda216
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$setPrivateDnsFlow$257(str, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$setPrivateDnsFlow$257(String str, String str2) {
        return BridgeControl.setPrivateDns(this, BridgeControl.ORIGIN_UI, str, str2);
    }

    private void batteryUnplugFlow() {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$batteryUnplugFlow$260();
            }
        }, "bridge-power").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$batteryUnplugFlow$260() {
        ShellBridgeClient.Response responseBatteryGet = ShellBridgeClient.batteryGet(this);
        final String strBatteryDisplay = responseBatteryGet.ok ? BridgeOps.batteryDisplay(BridgeOps.parseBattery(responseBatteryGet.text)) : null;
        this.ui.post(new Runnable() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                DeepControlActivity.this.lambda$batteryUnplugFlow$259(strBatteryDisplay);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$batteryUnplugFlow$259(String str) {
        Draft draft = draft("BATTERY_UNPLUG", "Battery", str, "unplugged", null, null, null, null);
        draft.restorable = true;
        draft.unrestorableReason = null;
        confirmJournaled(false, "Simulate unplugging the charger?", "The battery will report discharging until Reset, even while plugged in. Testing only.", "Simulate unplug", draft, new BridgeCall() { // from class: app.control.launcher.DeepControlActivity$$ExternalSyntheticLambda218
            @Override // app.control.launcher.DeepControlActivity.BridgeCall
            public final ShellBridgeClient.Response run() {
                return DeepControlActivity.this.lambda$batteryUnplugFlow$258();
            }
        }, new DeepControlActivity$$ExternalSyntheticLambda19(this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ ShellBridgeClient.Response lambda$batteryUnplugFlow$258() {
        return BridgeControl.batteryUnplug(this, BridgeControl.ORIGIN_UI);
    }
}
