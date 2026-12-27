/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.apache.commons.lang3.StringUtils;

public class WmActivity extends ThemedActivity {
    private String command = "wm size";
    private EditText densityInput;
    private EditText deskInput;
    private boolean destroyed;
    private EditText displayInput;
    private EditText groupInput;
    private EditText heightInput;
    private EditText lbOptionInput;
    private EditText lbValueInput;
    private EditText mwMinInput;
    private EditText mwNonResInput;
    private EditText nameInput;
    private TextView output;
    private boolean persistDensity;
    private TextView preview;
    private EditText rectInput;
    private boolean running;
    private EditText sideInput;
    private boolean sizeInDp;
    private TextView statusLine;
    private EditText taskInput;
    private EditText widthInput;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 18.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 18.0f), iDp, Ui.dp(this, 24.0f));
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Window Manager"));
        linearLayoutColumn.addView(Ui.body(this, "Every wm and wm shell command from the phone's own help. Pick one, check the exact line, then run it over the ADB shell channel as the shell user. Changes apply immediately; Reset returns a value to the phone's own. Wireless debugging must be on and Control's key paired. Every run is written to the audit log."));
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.addView(opButton("wm help", "wm help"));
        linearLayoutRow.addView(opButton("wm shell help", "wm shell help"));
        linearLayoutColumn.addView(linearLayoutRow);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Quick presets"));
        LinearLayout linearLayoutRow2 = Ui.row(this);
        linearLayoutRow2.addView(presetButton("Reset size + density", "wm size reset; wm density reset"));
        linearLayoutRow2.addView(presetButton("Rotation free", "wm set-fix-to-user-rotation disabled"));
        linearLayoutColumn.addView(linearLayoutRow2);
        LinearLayout linearLayoutRow3 = Ui.row(this);
        linearLayoutRow3.addView(presetButton("Dismiss keyguard", "wm dismiss-keyguard"));
        linearLayoutRow3.addView(presetButton("Show size + density", "wm size; wm density"));
        linearLayoutColumn.addView(linearLayoutRow3);
        this.displayInput = field(linearLayoutColumn, "Display ID (blank = default)", true);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Size and density"));
        LinearLayout linearLayoutRow4 = Ui.row(this);
        linearLayoutRow4.addView(opButton("Get size", "wm size"));
        linearLayoutRow4.addView(opButton("Reset size", "wm size reset"));
        linearLayoutRow4.addView(opButton("Get density", "wm density"));
        linearLayoutRow4.addView(opButton("Reset density", "wm density reset"));
        linearLayoutColumn.addView(linearLayoutRow4);
        this.widthInput = field(linearLayoutColumn, "Width (1080)", true);
        this.heightInput = field(linearLayoutColumn, "Height (2400)", true);
        this.densityInput = field(linearLayoutColumn, "Density dpi (420)", true);
        LinearLayout linearLayoutRow5 = Ui.row(this);
        Button buttonSmallButton = Ui.smallButton(this, "Set size");
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton);
        Button buttonSmallButton2 = Ui.smallButton(this, "Set density");
        buttonSmallButton2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda9
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton2);
        Button buttonSmallButton3 = Ui.smallButton(this, "Set both");
        buttonSmallButton3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda10
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutRow5.addView(buttonSmallButton3);
        linearLayoutColumn.addView(linearLayoutRow5);
        LinearLayout linearLayoutRow6 = Ui.row(this);
        final Button buttonSmallButton4 = Ui.smallButton(this, "Size in px");
        buttonSmallButton4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda11
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$3(buttonSmallButton4, view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton4);
        final Button buttonSmallButton5 = Ui.smallButton(this, "Persist density: off");
        buttonSmallButton5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$4(buttonSmallButton5, view);
            }
        });
        linearLayoutRow6.addView(buttonSmallButton5);
        linearLayoutColumn.addView(linearLayoutRow6);
        LinearLayout linearLayoutRow7 = Ui.row(this);
        linearLayoutRow7.addView(opButton("Reset size+density", "wm size-density reset reset"));
        linearLayoutRow7.addView(opButton("Reset all overrides", "wm reset"));
        linearLayoutColumn.addView(linearLayoutRow7);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Folded area, scaling, blur, keyguard"));
        this.rectInput = field(linearLayoutColumn, "Rect left,top,right,bottom (0,0,0,0)", false);
        LinearLayout linearLayoutRow8 = Ui.row(this);
        linearLayoutRow8.addView(opButton("Get folded area", "wm folded-area"));
        linearLayoutRow8.addView(opButton("Reset folded area", "wm folded-area reset"));
        Button buttonSmallButton6 = Ui.smallButton(this, "Set folded area");
        buttonSmallButton6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutRow8.addView(buttonSmallButton6);
        linearLayoutColumn.addView(linearLayoutRow8);
        LinearLayout linearLayoutRow9 = Ui.row(this);
        linearLayoutRow9.addView(opButton("Scaling off", "wm scaling off"));
        linearLayoutRow9.addView(opButton("Scaling auto", "wm scaling auto"));
        linearLayoutRow9.addView(opButton("Dismiss keyguard", "wm dismiss-keyguard"));
        linearLayoutColumn.addView(linearLayoutRow9);
        LinearLayout linearLayoutRow10 = Ui.row(this);
        linearLayoutRow10.addView(opButton("Disable blur", "wm disable-blur true"));
        linearLayoutRow10.addView(opButton("Enable blur", "wm disable-blur false"));
        linearLayoutRow10.addView(opButton("Dump window views", "wm dump-visible-window-views"));
        linearLayoutColumn.addView(linearLayoutRow10);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Rotation and orientation"));
        LinearLayout linearLayoutRow11 = Ui.row(this);
        linearLayoutRow11.addView(opButton("Get rotation", "wm user-rotation"));
        linearLayoutRow11.addView(opButton("Free rotation", "wm user-rotation free"));
        linearLayoutColumn.addView(linearLayoutRow11);
        LinearLayout linearLayoutRow12 = Ui.row(this);
        for (int i = 0; i < 4; i++) {
            linearLayoutRow12.addView(opButton("Lock " + (i * 90) + "°", "wm user-rotation lock " + i));
        }
        linearLayoutColumn.addView(linearLayoutRow12);
        LinearLayout linearLayoutRow13 = Ui.row(this);
        linearLayoutRow13.addView(opButton("Fixed: get", "wm fixed-to-user-rotation"));
        linearLayoutRow13.addView(opButton("Fixed: on", "wm fixed-to-user-rotation enabled"));
        linearLayoutRow13.addView(opButton("Fixed: off", "wm fixed-to-user-rotation disabled"));
        linearLayoutColumn.addView(linearLayoutRow13);
        LinearLayout linearLayoutRow14 = Ui.row(this);
        linearLayoutRow14.addView(opButton("Fixed: default", "wm fixed-to-user-rotation default"));
        linearLayoutRow14.addView(opButton("Fixed: no-auto", "wm fixed-to-user-rotation enabled_if_no_auto_rotation"));
        linearLayoutColumn.addView(linearLayoutRow14);
        LinearLayout linearLayoutRow15 = Ui.row(this);
        linearLayoutRow15.addView(opButton("Ignore orient: get", "wm get-ignore-orientation-request"));
        linearLayoutRow15.addView(opButton("Ignore: on", "wm set-ignore-orientation-request true"));
        linearLayoutRow15.addView(opButton("Ignore: off", "wm set-ignore-orientation-request false"));
        linearLayoutRow15.addView(opButton("Ignore: reset", "wm set-ignore-orientation-request reset"));
        linearLayoutColumn.addView(linearLayoutRow15);
        LinearLayout linearLayoutRow16 = Ui.row(this);
        linearLayoutRow16.addView(opButton("Sandbox display APIs on", "wm set-sandbox-display-apis true"));
        linearLayoutRow16.addView(opButton("Sandbox display APIs off", "wm set-sandbox-display-apis false"));
        linearLayoutColumn.addView(linearLayoutRow16);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Display windowing mode"));
        LinearLayout linearLayoutRow17 = Ui.row(this);
        linearLayoutRow17.addView(opButton("Get mode", "wm get-display-windowing-mode"));
        linearLayoutRow17.addView(opButton("Freeform (5)", "wm set-display-windowing-mode 5"));
        linearLayoutRow17.addView(opButton("Fullscreen (1)", "wm set-display-windowing-mode 1"));
        linearLayoutRow17.addView(opButton("Undefined (0)", "wm set-display-windowing-mode 0"));
        linearLayoutColumn.addView(linearLayoutRow17);
        LinearLayout linearLayoutRow18 = Ui.row(this);
        linearLayoutRow18.addView(opButton("Reset freeze recent tasks", "wm reset-freeze-recent-tasks"));
        linearLayoutColumn.addView(linearLayoutRow18);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Letterbox style"));
        LinearLayout linearLayoutRow19 = Ui.row(this);
        linearLayoutRow19.addView(opButton("Get letterbox style", "wm get-letterbox-style"));
        linearLayoutRow19.addView(opButton("Reset letterbox style", "wm reset-letterbox-style"));
        linearLayoutColumn.addView(linearLayoutRow19);
        this.lbOptionInput = field(linearLayoutColumn, "Option (--cornerRadius, --aspectRatio, …)", false);
        this.lbValueInput = field(linearLayoutColumn, "Value", false);
        Button buttonSmallButton7 = Ui.smallButton(this, "Set letterbox option");
        buttonSmallButton7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$6(view);
            }
        });
        linearLayoutColumn.addView(buttonSmallButton7, Ui.wrap(0, 4, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Multi-window config"));
        LinearLayout linearLayoutRow20 = Ui.row(this);
        linearLayoutRow20.addView(opButton("Get config", "wm get-multi-window-config"));
        linearLayoutRow20.addView(opButton("Reset config", "wm reset-multi-window-config"));
        linearLayoutColumn.addView(linearLayoutRow20);
        this.mwNonResInput = field(linearLayoutColumn, "supportsNonResizable (-1, 0, or 1)", false);
        this.mwMinInput = field(linearLayoutColumn, "respectsActivityMinWidthHeight (-1, 0, or 1)", false);
        Button buttonSmallButton8 = Ui.smallButton(this, "Set multi-window config");
        buttonSmallButton8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$7(view);
            }
        });
        linearLayoutColumn.addView(buttonSmallButton8, Ui.wrap(0, 4, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "WMShell (wm shell)"));
        this.taskInput = field(linearLayoutColumn, "Task ID (0 = focused task)", true);
        this.deskInput = field(linearLayoutColumn, "Desk ID", true);
        this.nameInput = field(linearLayoutColumn, "Desk name / lockThisApp component", false);
        this.groupInput = field(linearLayoutColumn, "ProtoLog group(s)", false);
        this.sideInput = field(linearLayoutColumn, "Side stage position", true);
        LinearLayout linearLayoutRow21 = Ui.row(this);
        linearLayoutRow21.addView(opButton("Restart dialog on", "wm shell compatui restartDialogEnabled true"));
        linearLayoutRow21.addView(opButton("Restart dialog off", "wm shell compatui restartDialogEnabled false"));
        linearLayoutColumn.addView(linearLayoutRow21);
        LinearLayout linearLayoutRow22 = Ui.row(this);
        linearLayoutRow22.addView(opButton("Reachability edu on", "wm shell compatui reachabilityEducationEnabled true"));
        linearLayoutRow22.addView(opButton("Reachability edu off", "wm shell compatui reachabilityEducationEnabled false"));
        linearLayoutColumn.addView(linearLayoutRow22);
        LinearLayout linearLayoutRow23 = Ui.row(this);
        linearLayoutRow23.addView(taskDeskButton("Move task to desk", "moveTaskToDesk"));
        linearLayoutRow23.addView(taskButton("Task to next display", "moveToNextDisplay"));
        linearLayoutRow23.addView(taskButton("Task to front", "moveTaskToFront"));
        linearLayoutColumn.addView(linearLayoutRow23);
        LinearLayout linearLayoutRow24 = Ui.row(this);
        linearLayoutRow24.addView(taskButton("Task out of desk", "moveTaskOutOfDesk"));
        linearLayoutRow24.addView(displayButton("Create desk", "createDesk"));
        linearLayoutRow24.addView(displayButton("Can create desk?", "canCreateDesk"));
        linearLayoutColumn.addView(linearLayoutRow24);
        LinearLayout linearLayoutRow25 = Ui.row(this);
        linearLayoutRow25.addView(deskButton("Activate desk", "activateDesk"));
        linearLayoutRow25.addView(deskButton("Remove desk", "removeDesk"));
        linearLayoutRow25.addView(deskButton("Remove desk tasks", "removeAllTasksInDesk"));
        linearLayoutColumn.addView(linearLayoutRow25);
        LinearLayout linearLayoutRow26 = Ui.row(this);
        linearLayoutRow26.addView(displayButton("Active desk ID", "getActivateDeskId"));
        linearLayoutRow26.addView(displayButton("Minimize all", "minimizeAll"));
        linearLayoutRow26.addView(opButton("Remove all desks", "wm shell desktopmode removeAllDesks"));
        linearLayoutColumn.addView(linearLayoutRow26);
        LinearLayout linearLayoutRow27 = Ui.row(this);
        linearLayoutRow27.addView(opButton("Remove visible recents", "wm shell desktopmode removeAllVisibleRecentTasks"));
        linearLayoutRow27.addView(opButton("Toggle desktop windowing", "wm shell desktopmode toggleDesktopWindowingInDefaultDisplay"));
        linearLayoutColumn.addView(linearLayoutRow27);
        LinearLayout linearLayoutRow28 = Ui.row(this);
        Button buttonSmallButton9 = Ui.smallButton(this, "Rename desk");
        buttonSmallButton9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$8(view);
            }
        });
        linearLayoutRow28.addView(buttonSmallButton9);
        Button buttonSmallButton10 = Ui.smallButton(this, "Lock this app");
        buttonSmallButton10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$9(view);
            }
        });
        linearLayoutRow28.addView(buttonSmallButton10);
        linearLayoutColumn.addView(linearLayoutRow28);
        LinearLayout linearLayoutRow29 = Ui.row(this);
        linearLayoutRow29.addView(opButton("WMShell dump", "wm shell dump"));
        linearLayoutRow29.addView(opButton("Multi-instance list", "wm shell multi-instance list"));
        linearLayoutRow29.addView(opButton("Recents clear all", "wm shell recents clearAll"));
        linearLayoutColumn.addView(linearLayoutRow29);
        LinearLayout linearLayoutRow30 = Ui.row(this);
        linearLayoutRow30.addView(opButton("ProtoLog status", "wm shell protolog status"));
        linearLayoutRow30.addView(opButton("ProtoLog start", "wm shell protolog start"));
        linearLayoutRow30.addView(opButton("ProtoLog stop", "wm shell protolog stop"));
        linearLayoutColumn.addView(linearLayoutRow30);
        LinearLayout linearLayoutRow31 = Ui.row(this);
        linearLayoutRow31.addView(groupButton("Enable group", "enable"));
        linearLayoutRow31.addView(groupButton("Disable group", "disable"));
        linearLayoutRow31.addView(groupButton("Enable text", "enable-text"));
        linearLayoutRow31.addView(groupButton("Disable text", "disable-text"));
        linearLayoutColumn.addView(linearLayoutRow31);
        LinearLayout linearLayoutRow32 = Ui.row(this);
        linearLayoutRow32.addView(opButton("Save for bugreport", "wm shell protolog save-for-bugreport"));
        linearLayoutColumn.addView(linearLayoutRow32);
        LinearLayout linearLayoutRow33 = Ui.row(this);
        Button buttonSmallButton11 = Ui.smallButton(this, "Move to side stage");
        buttonSmallButton11.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$10(view);
            }
        });
        linearLayoutRow33.addView(buttonSmallButton11);
        Button buttonSmallButton12 = Ui.smallButton(this, "Set side stage position");
        buttonSmallButton12.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$11(view);
            }
        });
        linearLayoutRow33.addView(buttonSmallButton12);
        linearLayoutColumn.addView(linearLayoutRow33);
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Command line"));
        this.preview = Ui.text(this, "", 13.0f, Ui.ACCENT);
        this.preview.setTypeface(Typeface.MONOSPACE);
        this.preview.setBackgroundColor(Ui.SURFACE);
        this.preview.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.preview.setTextIsSelectable(true);
        linearLayoutColumn.addView(this.preview, Ui.wrap(0, 4, 0, 0, this));
        Button button = Ui.button(this, "Run command", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$onCreate$12(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 12, 0, 0, this));
        this.statusLine = Ui.text(this, "", 13.0f, Ui.DIM);
        linearLayoutColumn.addView(this.statusLine, Ui.wrap(0, 8, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Output"));
        this.output = Ui.text(this, "Nothing run yet. Tap wm help to print the help text.", 13.0f, Ui.TEXT);
        this.output.setTypeface(Typeface.MONOSPACE);
        this.output.setBackgroundColor(Ui.SURFACE);
        this.output.setPadding(iDp, Ui.dp(this, 10.0f), iDp, Ui.dp(this, 10.0f));
        this.output.setTextIsSelectable(true);
        linearLayoutColumn.addView(this.output, Ui.wrap(0, 4, 0, 0, this));
        refreshPreview();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        setSizeDensity(false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        setSizeDensity(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        setBoth();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(Button button, View view) {
        this.sizeInDp = !this.sizeInDp;
        button.setText(this.sizeInDp ? "Size in dp" : "Size in px");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(Button button, View view) {
        this.persistDensity = !this.persistDensity;
        button.setText(this.persistDensity ? "Persist density: on" : "Persist density: off");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        String strText = text(this.rectInput);
        if (!strText.matches("\\d+,\\d+,\\d+,\\d+")) {
            this.statusLine.setText("Rect needs four numbers: left,top,right,bottom.");
        } else {
            setCommand("wm folded-area " + strText);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(View view) {
        String strText = text(this.lbOptionInput);
        if (!strText.matches("--[A-Za-z]+")) {
            this.statusLine.setText("Option must look like --cornerRadius (see wm help).");
            return;
        }
        String strText2 = text(this.lbValueInput);
        if (strText2.isEmpty()) {
            this.statusLine.setText("Enter a value first.");
        } else {
            setCommand("wm set-letterbox-style " + strText + StringUtils.SPACE + q(strText2));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$7(View view) {
        StringBuilder sb = new StringBuilder("wm set-multi-window-config");
        String strText = text(this.mwNonResInput);
        String strText2 = text(this.mwMinInput);
        if (!strText.isEmpty()) {
            if (!strText.matches("-1|0|1")) {
                this.statusLine.setText("Use -1, 0, or 1.");
                return;
            }
            sb.append(" --supportsNonResizable ").append(strText);
        }
        if (!strText2.isEmpty()) {
            if (!strText2.matches("-1|0|1")) {
                this.statusLine.setText("Use -1, 0, or 1.");
                return;
            }
            sb.append(" --respectsActivityMinWidthHeight ").append(strText2);
        }
        if (strText.isEmpty() && strText2.isEmpty()) {
            this.statusLine.setText("Enter at least one value first.");
        } else {
            setCommand(sb.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$8(View view) {
        String str;
        String strNumberError = numberError(this.deskInput, "desk ID");
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
            return;
        }
        String strText = text(this.nameInput);
        String strText2 = text(this.deskInput);
        if (strText.isEmpty()) {
            str = "";
        } else {
            str = StringUtils.SPACE + q(strText);
        }
        setCommand("wm shell desktopmode renameDesk " + strText2 + str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$9(View view) {
        String strText = text(this.nameInput);
        if (strText.isEmpty()) {
            this.statusLine.setText("Enter the component (pkg/+/userId form) first.");
        } else {
            setCommand("wm shell desktopmode lockThisApp " + q(strText));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$10(View view) {
        String strNumberError = numberError(this.taskInput, "task ID");
        if (strNumberError.isEmpty()) {
            strNumberError = numberError(this.sideInput, "side stage position");
        }
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
            return;
        }
        setCommand("wm shell splitscreen moveToSideStage " + text(this.taskInput) + StringUtils.SPACE + text(this.sideInput));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$11(View view) {
        String strNumberError = numberError(this.sideInput, "side stage position");
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
        } else {
            setCommand("wm shell splitscreen setSideStagePosition " + text(this.sideInput));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$12(View view) {
        runCommand();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.destroyed = true;
        super.onDestroy();
    }

    private Button presetButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$presetButton$13(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$presetButton$13(String str, View view) {
        setCommand(str);
        runCommand();
    }

    private void setCommand(String str) {
        this.command = str;
        this.statusLine.setText("");
        refreshPreview();
    }

    private Button opButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$opButton$14(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$opButton$14(String str, View view) {
        setCommand(str);
    }

    private Button taskButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$taskButton$15(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$taskButton$15(String str, View view) {
        String strNumberError = numberError(this.taskInput, "task ID");
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
        } else {
            setCommand("wm shell desktopmode " + str + StringUtils.SPACE + text(this.taskInput));
        }
    }

    private Button deskButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$deskButton$16(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$deskButton$16(String str, View view) {
        String strNumberError = numberError(this.deskInput, "desk ID");
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
        } else {
            setCommand("wm shell desktopmode " + str + StringUtils.SPACE + text(this.deskInput));
        }
    }

    private Button taskDeskButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$taskDeskButton$17(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$taskDeskButton$17(String str, View view) {
        String strNumberError = numberError(this.taskInput, "task ID");
        if (strNumberError.isEmpty()) {
            strNumberError = numberError(this.deskInput, "desk ID");
        }
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
            return;
        }
        setCommand("wm shell desktopmode " + str + StringUtils.SPACE + text(this.taskInput) + StringUtils.SPACE + text(this.deskInput));
    }

    private Button displayButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda19
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$displayButton$18(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$displayButton$18(String str, View view) {
        String strText = text(this.displayInput);
        if (!strText.isEmpty() && !strText.matches("\\d{1,3}")) {
            this.statusLine.setText("Display ID must be a plain number.");
            return;
        }
        if (strText.isEmpty()) {
            strText = "0";
        }
        setCommand("wm shell desktopmode " + str + StringUtils.SPACE + strText);
    }

    private Button groupButton(String str, final String str2) {
        Button buttonSmallButton = Ui.smallButton(this, str);
        buttonSmallButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.WmActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                WmActivity.this.lambda$groupButton$19(str2, view);
            }
        });
        return buttonSmallButton;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$groupButton$19(String str, View view) {
        String strText = text(this.groupInput);
        if (strText.isEmpty()) {
            this.statusLine.setText("Enter a ProtoLog group first.");
        } else {
            setCommand("wm shell protolog " + str + StringUtils.SPACE + q(strText));
        }
    }

    private EditText field(LinearLayout linearLayout, String str, boolean z) {
        EditText editTextInput = Ui.input(this, str);
        editTextInput.setTypeface(Typeface.MONOSPACE);
        if (z) {
            editTextInput.setInputType(2);
        }
        linearLayout.addView(editTextInput, Ui.wrap(0, 4, 0, 0, this));
        return editTextInput;
    }

    private String text(EditText editText) {
        return editText.getText().toString().trim();
    }

    private static String q(String str) {
        return "'" + str.replace("'", "'\\''") + "'";
    }

    private String numberError(EditText editText, String str) {
        String strText = text(editText);
        if (strText.isEmpty()) {
            return "Enter a " + str + " first.";
        }
        return !strText.matches("\\d{1,6}") ? "The " + str + " must be a plain number." : "";
    }

    private String displayArg() {
        String strText = text(this.displayInput);
        return strText.matches("\\d{1,3}") ? " -d " + strText : "";
    }

    private String sizeArg() {
        String str = this.sizeInDp ? "dp" : "";
        return text(this.widthInput) + str + "x" + text(this.heightInput) + str;
    }

    private void setSizeDensity(boolean z) {
        if (z) {
            String strNumberError = numberError(this.densityInput, "density");
            if (!strNumberError.isEmpty()) {
                this.statusLine.setText(strNumberError);
                return;
            }
            setCommand("wm density " + text(this.densityInput) + displayArg() + (this.persistDensity ? " -r" : ""));
            return;
        }
        String strNumberError2 = numberError(this.widthInput, "width");
        if (strNumberError2.isEmpty()) {
            strNumberError2 = numberError(this.heightInput, "height");
        }
        if (!strNumberError2.isEmpty()) {
            this.statusLine.setText(strNumberError2);
        } else {
            setCommand("wm size " + sizeArg() + displayArg());
        }
    }

    private void setBoth() {
        String strNumberError = numberError(this.widthInput, "width");
        if (strNumberError.isEmpty()) {
            strNumberError = numberError(this.heightInput, "height");
        }
        if (strNumberError.isEmpty()) {
            strNumberError = numberError(this.densityInput, "density");
        }
        if (!strNumberError.isEmpty()) {
            this.statusLine.setText(strNumberError);
            return;
        }
        setCommand("wm size-density " + sizeArg() + StringUtils.SPACE + text(this.densityInput));
    }

    private void refreshPreview() {
        this.preview.setText(this.command);
    }

    private void runCommand() {
        if (this.running) {
            return;
        }
        this.running = true;
        this.statusLine.setText("Running…");
        this.output.setText("$ " + this.command);
        AdbStarter.runShellCommand(this, this.command, new AnonymousClass1());
    }

    /* JADX INFO: renamed from: app.control.launcher.WmActivity$1, reason: invalid class name */
    class AnonymousClass1 implements AdbStarter.ShellCallback {
        AnonymousClass1() {
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onStatus(final String str) {
            WmActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.WmActivity$1$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onStatus$0(str);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onStatus$0(String str) {
            if (!WmActivity.this.destroyed) {
                WmActivity.this.statusLine.setText(str);
            }
        }

        @Override // app.control.launcher.AdbStarter.ShellCallback
        public void onDone(final boolean z, final String str, final String str2) {
            WmActivity.this.runOnUiThread(new Runnable() { // from class: app.control.launcher.WmActivity$1$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass1.this.lambda$onDone$1(z, str, str2);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onDone$1(boolean z, String str, String str2) {
            if (WmActivity.this.destroyed) {
                return;
            }
            WmActivity.this.running = false;
            WmActivity.this.statusLine.setText("");
            if (!z) {
                WmActivity.this.output.setText("$ " + WmActivity.this.command + "\n✗ " + str2);
                return;
            }
            String strTrim = str != null ? str.trim() : "";
            TextView textView = WmActivity.this.output;
            String str3 = WmActivity.this.command;
            if (strTrim.isEmpty()) {
                strTrim = "(no output)";
            }
            textView.setText("$ " + str3 + StringUtils.LF + strTrim);
        }
    }
}
