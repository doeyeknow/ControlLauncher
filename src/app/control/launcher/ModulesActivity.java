/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.apache.commons.lang3.CharEncoding;
import org.apache.commons.lang3.StringUtils;

public class ModulesActivity extends ThemedActivity {
    private List<ModuleStore.BuilderIssue> lastIssues = Collections.emptyList();
    private LinearLayout listBox;
    private LinearLayout root;

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        this.root = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        this.root.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(this.root);
        setContentView(scrollView);
        this.root.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        this.root.addView(Ui.screenTitle(this, "Modules"));
        this.root.addView(Ui.body(this, "Modules are small reviewed data packs from the ControlLauncher GitHub repository — things like channel labels, muted-app sets, and browser settings. Each one is checksum-verified before it is kept. Fixes that need real code ship in signed Control updates, never as downloaded code."));
        Button button = Ui.button(this, ModuleAdmin.signedIn(this) ? "Admin sign-out" : "Admin sign-in", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.this.lambda$onCreate$0(view);
            }
        });
        this.root.addView(button, Ui.wrap(0, 16, 0, 0, this));
        this.root.addView(Ui.section(this, "Shared AI keys"));
        this.root.addView(Ui.body(this, "Share an API key and the module builder can use it for everyone. When a key runs out of usage or stops working, the builder rotates to the next key or model automatically. Shared keys are encrypted on the relay, never shown to other users, and bill the key owner. You can revoke yours anytime."));
        Button button2 = Ui.button(this, "Share an API key", false);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.this.lambda$onCreate$1(view);
            }
        });
        this.root.addView(button2, Ui.wrap(0, 12, 0, 0, this));
        for (final AiKeys.Shared shared : AiKeys.shared(this)) {
            String str = shared.provider;
            for (int i = 0; i < AiKeys.PROVIDERS.length; i++) {
                if (AiKeys.PROVIDERS[i].equals(shared.provider)) {
                    str = AiKeys.LABELS[i];
                }
            }
            Button button3 = Ui.button(this, "Revoke my " + str + " key", false);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda6
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ModulesActivity.this.lambda$onCreate$4(shared, view);
                }
            });
            this.root.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        }
        Button button4 = Ui.button(this, "Check for modules", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.this.lambda$onCreate$5(view);
            }
        });
        this.root.addView(button4, Ui.wrap(0, 16, 0, 0, this));
        this.listBox = Ui.column(this);
        this.root.addView(this.listBox, Ui.wrap(0, 8, 0, 0, this));
        this.root.addView(Ui.section(this, "Ask for a fix or feature"), Ui.wrap(0, 24, 0, 0, this));
        this.root.addView(Ui.body(this, "Describe the bug or the feature. This opens a GitHub request in the ControlLauncher repository; an AI builder turns approved requests into a reviewed module or a signed update."));
        final EditText editTextInput = Ui.input(this, "What should Control do?");
        editTextInput.setMinLines(3);
        this.root.addView(editTextInput, Ui.wrap(0, 12, 0, 0, this));
        Button button5 = Ui.button(this, "Open GitHub request", true);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.this.lambda$onCreate$6(editTextInput, view);
            }
        });
        this.root.addView(button5, Ui.wrap(0, 12, 0, 0, this));
        loadModules();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        if (ModuleAdmin.signedIn(this)) {
            ModuleAdmin.signOut(this);
            loadModules();
        } else {
            adminSignIn();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        shareKeyDialog();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(final AiKeys.Shared shared, View view) {
        new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$onCreate$3(shared);
            }
        }, "aikey-revoke").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(AiKeys.Shared shared) {
        final String strRevoke = AiKeys.revoke(this, shared);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$onCreate$2(strRevoke);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(String str) {
        Toast.makeText(this, str, 1).show();
        loadModules();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        loadModules();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$6(EditText editText, View view) {
        openRequest(editText.getText().toString().trim());
    }

    private void loadModules() {
        this.listBox.removeAllViews();
        if (PowerSaver.isActive(this)) {
            this.listBox.addView(Ui.body(this, "Paused by extreme power saver."));
        } else {
            this.listBox.addView(Ui.body(this, "Checking the repository…"));
            new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    ModulesActivity.this.lambda$loadModules$9();
                }
            }, "modules-index").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadModules$9() {
        try {
            final List<ModuleStore.Module> listFetchIndex = ModuleStore.fetchIndex();
            for (ModuleStore.Module module : listFetchIndex) {
                if (ModuleStore.updateAvailable(this, module)) {
                    ModuleStore.install(this, module);
                }
            }
            final List<ModuleStore.BuilderIssue> listFetchBuilderIssues = ModuleStore.fetchBuilderIssues();
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda26
                @Override // java.lang.Runnable
                public final void run() {
                    ModulesActivity.this.lambda$loadModules$7(listFetchIndex, listFetchBuilderIssues);
                }
            });
        } catch (Exception e) {
            runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda27
                @Override // java.lang.Runnable
                public final void run() {
                    ModulesActivity.this.lambda$loadModules$8();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadModules$8() {
        this.listBox.removeAllViews();
        this.listBox.addView(Ui.body(this, "No module index reached yet. The repository may not have published modules, or the connection failed."));
    }

    private void showModules(List<ModuleStore.Module> list) {
        lambda$loadModules$7(list, Collections.emptyList());
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: showModules, reason: merged with bridge method [inline-methods] */
    public void lambda$loadModules$7(List<ModuleStore.Module> list, List<ModuleStore.BuilderIssue> list2) {
        this.lastIssues = list2;
        this.listBox.removeAllViews();
        boolean zSignedIn = ModuleAdmin.signedIn(this);
        HashSet hashSet = new HashSet();
        Iterator<ModuleStore.Module> it = list.iterator();
        while (it.hasNext()) {
            hashSet.add(it.next().id);
        }
        ArrayList arrayList = new ArrayList();
        ArrayList arrayList2 = new ArrayList();
        ArrayList arrayList3 = new ArrayList();
        HashSet hashSet2 = new HashSet();
        for (ModuleStore.BuilderIssue builderIssue : list2) {
            if (builderIssue.open && !builderIssue.moduleId.isEmpty() && !hashSet.contains(builderIssue.moduleId) && hashSet2.add(builderIssue.moduleId) && !coveredByModule(builderIssue, list, hashSet)) {
                if (builderIssue.labels.contains("module-needs-update")) {
                    arrayList3.add(builderIssue);
                } else if (builderIssue.pending()) {
                    arrayList.add(builderIssue);
                } else {
                    arrayList2.add(builderIssue);
                }
            }
        }
        if (zSignedIn) {
            addAdminCard(arrayList);
        } else if (!arrayList.isEmpty()) {
            this.listBox.addView(Ui.sectionLabel(this, "Pending approval"), Ui.wrap(0, 16, 0, 0, this));
            Iterator<ModuleStore.BuilderIssue> it2 = arrayList.iterator();
            while (it2.hasNext()) {
                addIssueRow(it2.next(), "● Waiting for approval");
            }
        }
        if (!arrayList2.isEmpty()) {
            this.listBox.addView(Ui.sectionLabel(this, "Building"), Ui.wrap(0, 16, 0, 0, this));
            Iterator it3 = arrayList2.iterator();
            while (it3.hasNext()) {
                addIssueRow((ModuleStore.BuilderIssue) it3.next(), "● Building");
            }
        }
        if (!arrayList3.isEmpty()) {
            this.listBox.addView(Ui.sectionLabel(this, "Needs a Control update"), Ui.wrap(0, 16, 0, 0, this));
            Iterator it4 = arrayList3.iterator();
            while (it4.hasNext()) {
                addIssueRow((ModuleStore.BuilderIssue) it4.next(), "● Needs a Control update");
            }
        }
        this.listBox.addView(Ui.sectionLabel(this, "Published modules"), Ui.wrap(0, 16, 0, 0, this));
        if (list.isEmpty()) {
            this.listBox.addView(Ui.body(this, "No modules published yet. Requests below are how the first ones get made."));
            return;
        }
        Iterator<ModuleStore.Module> it5 = list.iterator();
        while (it5.hasNext()) {
            addModuleRow(it5.next(), list, list2);
        }
    }

    private boolean coveredByModule(ModuleStore.BuilderIssue builderIssue, List<ModuleStore.Module> list, Set<String> set) {
        for (String str : set) {
            if (str.startsWith(builderIssue.moduleId) || builderIssue.moduleId.startsWith(str)) {
                return true;
            }
        }
        String strReplaceAll = builderIssue.title.toLowerCase(Locale.US).replaceAll("^\\[[^\\]]+\\]\\s*", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        for (ModuleStore.Module module : list) {
            String strReplaceAll2 = module.name.toLowerCase(Locale.US).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
            if (strReplaceAll.equals(module.id) || strReplaceAll.equals(strReplaceAll2) || strReplaceAll.startsWith(module.id) || module.id.startsWith(strReplaceAll)) {
                return true;
            }
        }
        return false;
    }

    private void addIssueRow(ModuleStore.BuilderIssue builderIssue, String str) {
        this.listBox.addView(Ui.text(this, ModuleStore.cleanIssueTitle(builderIssue.title), 15.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, this));
        this.listBox.addView(Ui.body(this, "#" + builderIssue.number + " · " + str));
    }

    private void addAdminCard(List<ModuleStore.BuilderIssue> list) {
        LinearLayout linearLayoutCard = Ui.card(this);
        linearLayoutCard.addView(Ui.sectionLabel(this, "Admin — pending requests"));
        if (list.isEmpty()) {
            linearLayoutCard.addView(Ui.body(this, "No pending requests."), Ui.wrap(0, 8, 0, 0, this));
        }
        for (final ModuleStore.BuilderIssue builderIssue : list) {
            linearLayoutCard.addView(Ui.text(this, ModuleStore.cleanIssueTitle(builderIssue.title), 15.0f, Ui.TEXT), Ui.wrap(0, 12, 0, 0, this));
            linearLayoutCard.addView(Ui.body(this, "#" + builderIssue.number + " · Waiting for approval"));
            LinearLayout linearLayoutRow = Ui.row(this);
            Button button = Ui.button(this, "Approve", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda17
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ModulesActivity.this.lambda$addAdminCard$10(builderIssue, view);
                }
            });
            Button button2 = Ui.button(this, "Deny", false);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda18
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ModulesActivity.this.lambda$addAdminCard$11(builderIssue, view);
                }
            });
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.setMargins(0, 0, Ui.dp(this, 8.0f), 0);
            linearLayoutRow.addView(button, layoutParams);
            linearLayoutRow.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutCard.addView(linearLayoutRow, Ui.wrap(0, 8, 0, 0, this));
        }
        this.listBox.addView(linearLayoutCard, Ui.wrap(0, 8, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addAdminCard$10(ModuleStore.BuilderIssue builderIssue, View view) {
        adminAct(builderIssue.number, true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addAdminCard$11(ModuleStore.BuilderIssue builderIssue, View view) {
        adminAct(builderIssue.number, false);
    }

    private void addModuleRow(final ModuleStore.Module module, final List<ModuleStore.Module> list, List<ModuleStore.BuilderIssue> list2) {
        String str;
        ModuleStore.BuilderIssue next;
        boolean z;
        boolean z2;
        boolean z3;
        String str2;
        String str3;
        final boolean z4;
        String str4;
        boolean z5;
        LinearLayout linearLayout = this.listBox;
        String strDisplayName = ModuleStore.displayName(module);
        String str5 = "";
        if (module.version.isEmpty()) {
            str = "";
        } else {
            str = " · " + module.version;
        }
        linearLayout.addView(Ui.text(this, strDisplayName + str, 16.0f, Ui.TEXT), Ui.wrap(0, 16, 0, 0, this));
        if (!module.description.isEmpty()) {
            str5 = module.description;
        } else if (module.name.trim().split("\\s+").length > 4) {
            str5 = module.name;
        }
        if (!str5.isEmpty()) {
            this.listBox.addView(Ui.body(this, str5));
        }
        Iterator<ModuleStore.BuilderIssue> it = list2.iterator();
        do {
            if (!it.hasNext()) {
                next = null;
                break;
            }
            next = it.next();
        } while (!module.id.equals(next.moduleId));
        if (next == null || !next.open) {
            z = false;
        } else {
            z = true;
        }
        boolean zIsInstalled = ModuleStore.isInstalled(this, module.id);
        if (!zIsInstalled || !ModuleStore.updateAvailable(this, module)) {
            z2 = false;
        } else {
            z2 = true;
        }
        if (!zIsInstalled || (!module.isCode() && !ModuleStore.isEnabled(this, module.id))) {
            z3 = false;
        } else {
            z3 = true;
        }
        if (z) {
            str2 = "● Building";
        } else if (z2) {
            str2 = "● Update available";
        } else if (!zIsInstalled || z3) {
            str2 = zIsInstalled ? "● Installed" : "● Completed";
        } else {
            str2 = "● Off";
        }
        this.listBox.addView(Ui.body(this, str2));
        if (zIsInstalled && !module.isCode()) {
            Switch r2 = new Switch(this);
            r2.setText(z3 ? "On" : "Off");
            r2.setTextColor(Ui.TEXT);
            r2.setChecked(z3);
            r2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda9
                @Override // android.widget.CompoundButton.OnCheckedChangeListener
                public final void onCheckedChanged(CompoundButton compoundButton, boolean z6) {
                    ModulesActivity.this.lambda$addModuleRow$12(module, list, compoundButton, z6);
                }
            });
            this.listBox.addView(r2, Ui.wrap(0, 8, 0, 0, this));
        }
        Button button = Ui.button(this, "Info", false);
        final LinearLayout linearLayoutColumn = Ui.column(this);
        linearLayoutColumn.setVisibility(8);
        linearLayoutColumn.addView(Ui.body(this, "Status: " + (z ? "Building — the builder is working on it." : "Completed — built and published.")));
        if (module.usage.isEmpty()) {
            str3 = "Install it and it takes effect right away.";
        } else {
            str3 = module.usage;
        }
        linearLayoutColumn.addView(Ui.body(this, "How to use: " + str3));
        if (next != null) {
            final TextView textViewBody = Ui.body(this, "Builder: checking…");
            linearLayoutColumn.addView(textViewBody);
            final int i = next.number;
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda10
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ModulesActivity.this.lambda$addModuleRow$15(linearLayoutColumn, i, textViewBody, view);
                }
            });
        } else {
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda11
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ModulesActivity.lambda$addModuleRow$16(linearLayoutColumn, view);
                }
            });
        }
        this.listBox.addView(button, Ui.wrap(0, 8, 0, 0, this));
        this.listBox.addView(linearLayoutColumn, Ui.wrap(0, 4, 0, 0, this));
        final boolean zIsInstalled2 = ModuleStore.isInstalled(this, module.id);
        if (!zIsInstalled2 || !ModuleStore.updateAvailable(this, module)) {
            z4 = false;
        } else {
            z4 = true;
        }
        if (z4) {
            this.listBox.addView(Ui.body(this, "Update available: installed " + ModuleStore.installedVersion(this, module.id) + " → " + module.version));
        }
        if (z4) {
            str4 = "Update module";
        } else {
            str4 = zIsInstalled2 ? "Remove module" : "Install module";
        }
        if (zIsInstalled2 && !z4) {
            z5 = false;
        } else {
            z5 = true;
        }
        final Button button2 = Ui.button(this, str4, z5);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.this.lambda$addModuleRow$19(zIsInstalled2, z4, module, list, button2, view);
            }
        });
        this.listBox.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Edit with AI", false);
        final LinearLayout linearLayoutColumn2 = Ui.column(this);
        linearLayoutColumn2.setVisibility(8);
        final EditText editTextInput = Ui.input(this, "What should change in this module?");
        editTextInput.setMinLines(3);
        linearLayoutColumn2.addView(editTextInput, Ui.wrap(0, 8, 0, 0, this));
        Button button4 = Ui.button(this, "Send update request", true);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.this.lambda$addModuleRow$20(module, editTextInput, view);
            }
        });
        linearLayoutColumn2.addView(button4, Ui.wrap(0, 8, 0, 0, this));
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ModulesActivity.lambda$addModuleRow$21(linearLayoutColumn2, view);
            }
        });
        this.listBox.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        this.listBox.addView(linearLayoutColumn2, Ui.wrap(0, 4, 0, 0, this));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$12(ModuleStore.Module module, List list, CompoundButton compoundButton, boolean z) {
        ModuleStore.setEnabled(this, module.id, z);
        lambda$loadModules$7(list, this.lastIssues);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$15(LinearLayout linearLayout, final int i, final TextView textView, View view) {
        boolean z = linearLayout.getVisibility() != 0;
        linearLayout.setVisibility(z ? 0 : 8);
        if (z) {
            new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    ModulesActivity.this.lambda$addModuleRow$14(i, textView);
                }
            }, "module-info").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$14(int i, final TextView textView) {
        final String strFetchBuilderResponse = ModuleStore.fetchBuilderResponse(i);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.lambda$addModuleRow$13(textView, strFetchBuilderResponse);
            }
        });
    }

    static /* synthetic */ void lambda$addModuleRow$13(TextView textView, String str) {
        if (str.isEmpty()) {
            str = "no response yet.";
        }
        textView.setText("Builder: " + str);
    }

    static /* synthetic */ void lambda$addModuleRow$16(LinearLayout linearLayout, View view) {
        int i;
        if (linearLayout.getVisibility() == 0) {
            i = 8;
        } else {
            i = 0;
        }
        linearLayout.setVisibility(i);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$19(boolean z, boolean z2, final ModuleStore.Module module, final List list, Button button, View view) {
        if (z && !z2) {
            ModuleStore.remove(this, module.id);
            showModules(list);
        } else {
            button.setEnabled(false);
            new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda28
                @Override // java.lang.Runnable
                public final void run() {
                    ModulesActivity.this.lambda$addModuleRow$18(module, list);
                }
            }, "module-install").start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$18(ModuleStore.Module module, final List list) {
        final String strInstall = ModuleStore.install(this, module);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$addModuleRow$17(strInstall, list);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$17(String str, List list) {
        if (str.isEmpty()) {
            Toast.makeText(this, "Module installed", 0).show();
        } else {
            Toast.makeText(this, str, 1).show();
        }
        showModules(list);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addModuleRow$20(ModuleStore.Module module, EditText editText, View view) {
        openModuleUpdate(module, editText.getText().toString().trim());
    }

    static /* synthetic */ void lambda$addModuleRow$21(LinearLayout linearLayout, View view) {
        int i;
        if (linearLayout.getVisibility() == 0) {
            i = 8;
        } else {
            i = 0;
        }
        linearLayout.setVisibility(i);
    }

    private void shareKeyDialog() {
        final String[] strArr = AiKeys.LABELS;
        Ui.dialogBuilder(this).setTitle("Share an API key").setItems(strArr, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda29
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ModulesActivity.this.lambda$shareKeyDialog$25(strArr, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shareKeyDialog$25(String[] strArr, DialogInterface dialogInterface, final int i) {
        final EditText editText = new EditText(this);
        editText.setHint("Paste your " + strArr[i] + " API key");
        editText.setInputType(129);
        Ui.dialogBuilder(this).setTitle(strArr[i] + " API key").setView(editText).setPositiveButton("Share", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda0
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface2, int i2) {
                ModulesActivity.this.lambda$shareKeyDialog$24(editText, i, dialogInterface2, i2);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shareKeyDialog$24(EditText editText, final int i, DialogInterface dialogInterface, int i2) {
        final String string = editText.getText().toString();
        new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$shareKeyDialog$23(i, string);
            }
        }, "aikey-share").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shareKeyDialog$23(int i, String str) {
        final String strShare = AiKeys.share(this, AiKeys.PROVIDERS[i], str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda25
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$shareKeyDialog$22(strShare);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shareKeyDialog$22(String str) {
        Toast.makeText(this, str, 1).show();
        loadModules();
    }

    private void adminSignIn() {
        final EditText editTextInput = Ui.input(this, "GitHub owner token");
        Ui.dialogBuilder(this).setTitle("Admin sign-in").setMessage("Paste a GitHub token for the repository owner. It stays on this phone, encrypted.").setView(editTextInput).setPositiveButton("Sign in", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda21
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ModulesActivity.this.lambda$adminSignIn$28(editTextInput, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adminSignIn$28(EditText editText, DialogInterface dialogInterface, int i) {
        final String strTrim = editText.getText().toString().trim();
        new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda20
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$adminSignIn$27(strTrim);
            }
        }, "module-admin").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adminSignIn$27(String str) {
        final String strSignIn = ModuleAdmin.signIn(this, str);
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$adminSignIn$26(strSignIn);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adminSignIn$26(String str) {
        Toast.makeText(this, str.isEmpty() ? "Admin signed in" : str, 1).show();
        if (str.isEmpty()) {
            loadModules();
        }
    }

    private void adminAct(final int i, final boolean z) {
        new Thread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda23
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$adminAct$30(z, i);
            }
        }, "module-admin-act").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adminAct$30(final boolean z, int i) {
        final String strDeny;
        if (z) {
            strDeny = ModuleAdmin.approve(this, i);
        } else {
            strDeny = ModuleAdmin.deny(this, i);
        }
        runOnUiThread(new Runnable() { // from class: app.control.launcher.ModulesActivity$$ExternalSyntheticLambda30
            @Override // java.lang.Runnable
            public final void run() {
                ModulesActivity.this.lambda$adminAct$29(strDeny, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$adminAct$29(String str, boolean z) {
        if (str.isEmpty()) {
            str = z ? "Approved — building" : "Denied";
        }
        Toast.makeText(this, str, 1).show();
        loadModules();
    }

    private void openRequest(String str) {
        if (str.isEmpty()) {
            Toast.makeText(this, "Describe the fix or feature first", 0).show();
            return;
        }
        try {
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://github.com/doeyeknow/ControlLauncher/issues/new?title=" + URLEncoder.encode("[Control request] " + firstLine(str), CharEncoding.UTF_8) + "&body=" + URLEncoder.encode(str + "\n\nRequested from Control on Android. Please build this as a reviewed module if it is a data change, or a signed app update if it needs code.\n\n```json\n" + ("{\"type\":\"create\",\"description\":\"" + jsonEscape(str) + "\"}") + "\n```", CharEncoding.UTF_8) + "&labels=module-request")));
        } catch (Exception e) {
            Toast.makeText(this, "Open github.com/doeyeknow/ControlLauncher/issues", 1).show();
        }
    }

    private void openModuleUpdate(ModuleStore.Module module, String str) {
        if (str.isEmpty()) {
            Toast.makeText(this, "Add the details first", 0).show();
            return;
        }
        try {
            String strEncode = URLEncoder.encode("[Module update] " + module.id + " — " + firstLine(str), CharEncoding.UTF_8);
            String str2 = "{\"type\":\"update\",\"moduleId\":\"" + jsonEscape(module.id) + "\",\"version\":\"" + jsonEscape(module.version) + "\",\"details\":\"" + jsonEscape(str) + "\"}";
            startActivity(new Intent("android.intent.action.VIEW", Uri.parse("https://github.com/doeyeknow/ControlLauncher/issues/new?title=" + strEncode + "&body=" + URLEncoder.encode("Update module `" + module.id + "` (version " + module.version + ").\n\n" + str + "\n\nRequested from Control on Android. Please update this module using these details.\n\n```json\n" + str2 + "\n```", CharEncoding.UTF_8) + "&labels=module-update")));
        } catch (Exception e) {
            Toast.makeText(this, "Open github.com/doeyeknow/ControlLauncher/issues", 1).show();
        }
    }

    private static String jsonEscape(String str) {
        return str.replace("\\", "\\\\").replace("\"", "\\\"").replace(StringUtils.LF, "\\n").replace(StringUtils.CR, "\\r");
    }

    private static String firstLine(String str) {
        String strTrim = str.split("\\n")[0].trim();
        return strTrim.length() > 80 ? strTrim.substring(0, 80) : strTrim;
    }
}
