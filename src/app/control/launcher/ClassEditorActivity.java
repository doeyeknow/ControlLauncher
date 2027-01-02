/* M1 provenance: exact-patch-java. Verbatim from patches/src/ClassEditorActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Class editor (new in 3.151): browse/search classes across
 * the target's classes*.dex, inspect fields/methods/strings,
 * list instructions, and apply in-place patches (string
 * constants same-or-shorter, return presets, nop invoke)
 * via DexFile. Staged dex returns to ResourceEditorActivity
 * (recordFileChange) and applies on repackage; original dex
 * backup kept in staging. Base APK dexes only — split APK
 * dexes are listed as a ceiling, not edited. Full smali
 * text editing is not in this tier (no dexlib bundled).
 */
public class ClassEditorActivity extends Activity {

    public static final int REQUEST = 4711;
    public static final String EXTRA_ENTRY = "classedit_entry";
    public static final String EXTRA_FILE = "classedit_file";
    public static final String EXTRA_SUMMARY =
            "classedit_summary";
    public static final String EXTRA_BEFORE =
            "classedit_before_size";

    private String pkg;
    private String label;
    private LinearLayout listBox;
    private TextView status;
    private EditText search;
    private String dexEntry;
    private byte[] originalBytes;
    private DexFile dex;
    private final List<String> patchLog = new ArrayList<>();
    private boolean destroyed;
    private String apkPath344;
    private String targetClass344;
    private String targetMember344;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pkg = getIntent().getStringExtra("control.resedit_pkg");
        label = getIntent().getStringExtra(
                "control.resedit_label");
        if (pkg == null) pkg = "";
        if (label == null || label.isEmpty()) label = pkg;
        setTitle("Classes · " + label);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        status = new TextView(this);
        status.setText("Pick a dex. In-place patch editor: "
                + "string constants (same-or-shorter), return "
                + "presets, nop invoke. Full smali text "
                + "editing is not bundled (no dexlib).");
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        search = new EditText(this);
        search.setHint("Search classes");
        row.addView(search, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button go = new Button(this);
        go.setText("Search");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                renderClasses(search.getText().toString()
                        .trim());
            }
        });
        row.addView(go);
        Button stage = new Button(this);
        stage.setText("Stage dex");
        stage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stageDex();
            }
        });
        row.addView(stage);
        root.addView(row);

        ScrollView scroll = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        apkPath344 = getIntent().getStringExtra("classedit_apk");
        targetClass344 = getIntent().getStringExtra("classedit_class");
        targetMember344 = getIntent().getStringExtra("classedit_member");
        String targetDex = getIntent().getStringExtra("classedit_dex");
        if (targetDex != null && targetClass344 != null) {
            // 3.344 unified search: open exact dex/class/member.
            openDex(targetDex);
        } else {
            listDexes();
        }
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }

    private void listDexes() {
        listBox.removeAllViews();
        try {
            ApplicationInfo info = getPackageManager()
                    .getApplicationInfo(pkg, 0);
            ZipFile zip = new ZipFile(apkPath344 != null
                    ? apkPath344 : info.sourceDir);
            Enumeration<? extends ZipEntry> entries =
                    zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.matches("classes\\d*\\.dex")) {
                    final String dexName = name;
                    TextView cell = addCell(name,
                            entry.getSize() + " bytes · tap "
                                    + "to browse");
                    cell.setOnClickListener(
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    openDex(dexName);
                                }
                            });
                }
            }
            zip.close();
            if (info.splitSourceDirs != null
                    && info.splitSourceDirs.length > 0) {
                addCell("Split APK ceiling",
                        info.splitSourceDirs.length
                                + " split(s): their dexes are "
                                + "not edited here; base dex "
                                + "only, mirroring manifest "
                                + "edits.");
            }
        } catch (Exception e) {
            addCell("Cannot list dexes",
                    String.valueOf(e.getMessage()));
        }
    }

    private void openDex(final String entryName) {
        status.setText("Loading " + entryName + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    ApplicationInfo info = getPackageManager()
                            .getApplicationInfo(pkg, 0);
                    ZipFile zip = new ZipFile(apkPath344 != null
                            ? apkPath344 : info.sourceDir);
                    InputStream in = zip.getInputStream(
                            zip.getEntry(entryName));
                    java.io.ByteArrayOutputStream out =
                            new java.io.ByteArrayOutputStream();
                    byte[] buffer = new byte[65536];
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        out.write(buffer, 0, read);
                    }
                    in.close();
                    zip.close();
                    final byte[] bytes = out.toByteArray();
                    final DexFile parsed = DexFile.parse(bytes);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (destroyed) return;
                            dexEntry = entryName;
                            originalBytes = bytes;
                            dex = parsed;
                            patchLog.clear();
                            status.setText(entryName + " · "
                                    + dex.classCount
                                    + " classes, "
                                    + dex.methodCount
                                    + " methods, "
                                    + dex.stringCount
                                    + " strings. Search above.");
                            if (targetClass344 != null) {
                                openTarget344();
                            } else {
                                renderClasses("");
                            }
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!destroyed) {
                                show("Dex load failed",
                                        String.valueOf(
                                                e.getMessage()));
                            }
                        }
                    });
                }
            }
        }, "control-classeditor-load").start();
    }

    private void openTarget344() {
        try {
            List<String> names = dex.classNames();
            for (int i = 0; i < names.size(); i++) {
                if (!names.get(i).equals(targetClass344)) {
                    continue;
                }
                DexFile.ClassInfo info = dex.classInfo(i);
                if (targetMember344 != null) {
                    for (DexFile.MethodInfo method : info.methods) {
                        if ((method.name + method.proto)
                                .equals(targetMember344)
                                && method.codeOff != 0) {
                            openMethod(info, method);
                            status.setText(info.name + "."
                                    + targetMember344 + " · "
                                    + dexEntry);
                            return;
                        }
                    }
                }
                openClass(i);
                status.setText(info.name
                        + (targetMember344 == null ? ""
                        : " · " + targetMember344)
                        + " · " + dexEntry);
                return;
            }
            status.setText("Class not in " + dexEntry + ": "
                    + targetClass344);
            renderClasses(targetClass344);
        } catch (Exception e) {
            show("Open target failed",
                    String.valueOf(e.getMessage()));
        }
    }

    private void renderClasses(String query) {
        if (dex == null) return;
        listBox.removeAllViews();
        List<String> names = dex.classNames();
        int shown = 0;
        String needle = query.toLowerCase();
        for (int i = 0; i < names.size() && shown < 200; i++) {
            String name = names.get(i);
            if (!needle.isEmpty() && !name.toLowerCase()
                    .contains(needle)) {
                continue;
            }
            final int index = i;
            TextView cell = addCell(name, "tap for fields / "
                    + "methods / strings");
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openClass(index);
                }
            });
            shown++;
        }
        if (shown == 0) {
            addCell("No classes match", query);
        } else if (shown == 200) {
            addCell("…", "First 200 shown; refine search.");
        }
    }

    private void openClass(int index) {
        try {
            final DexFile.ClassInfo info = dex.classInfo(index);
            listBox.removeAllViews();
            StringBuilder head = new StringBuilder();
            head.append(DexFile.accessString(info.accessFlags))
                    .append(" class ").append(info.name);
            if (info.superclass != null) {
                head.append("\nextends ").append(info.superclass);
            }
            if (!info.interfaces.isEmpty()) {
                head.append("\nimplements ")
                        .append(info.interfaces);
            }
            if (info.annotationsOff != 0) {
                head.append("\nannotations present (offset ")
                        .append(info.annotationsOff)
                        .append(", not decoded in this tier)");
            }
            addCell(info.name, head.toString());
            for (DexFile.FieldInfo field : info.fields) {
                addCell((field.isStatic ? "static " : "")
                                + field.type + " " + field.name,
                        DexFile.accessString(field.accessFlags)
                                + (field.staticValue == null
                                        ? "" : " = "
                                                + field.staticValue));
            }
            for (final DexFile.MethodInfo method
                    : info.methods) {
                TextView cell = addCell(method.name
                                + method.proto,
                        DexFile.accessString(
                                method.accessFlags)
                                + (method.codeOff == 0
                                        ? " · no code"
                                        : " · tap: instructions"
                                                + " + patches"));
                if (method.codeOff != 0) {
                    cell.setOnClickListener(
                            new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    openMethod(info, method);
                                }
                            });
                }
            }
        } catch (Exception e) {
            show("Class load failed",
                    String.valueOf(e.getMessage()));
        }
    }

    private void openMethod(final DexFile.ClassInfo info,
                            final DexFile.MethodInfo method) {
        listBox.removeAllViews();
        int[] header = dex.codeHeader(method.codeOff);
        addCell(info.name + "." + method.name + method.proto,
                "registers " + header[0] + " · ins "
                        + header[1] + " · outs " + header[2]
                        + " · " + header[3] + " code units");
        Button presets = new Button(this);
        presets.setText("Return preset…");
        presets.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                returnPreset(info, method);
            }
        });
        listBox.addView(presets);
        for (final DexFile.Insn insn
                : dex.instructions(method)) {
            TextView cell = addCell("+" + insn.codeUnitOff
                    + "  " + insn.text,
                    DexFile.isInvoke(insn.opcode)
                            ? "tap to nop this invoke"
                            : insn.opcode == 0x1a
                                    ? "tap to edit string"
                                    : "");
            if (DexFile.isInvoke(insn.opcode)) {
                cell.setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                confirmNop(info, method, insn);
                            }
                        });
            } else if (insn.opcode == 0x1a) {
                final int stringIndex = dex.bytes[
                        insn.offset + 2] & 0xFF
                        | ((dex.bytes[insn.offset + 3] & 0xFF)
                                << 8);
                cell.setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                editString(stringIndex);
                            }
                        });
            }
        }
    }

    private void applyPatch(byte[] patched, String summary) {
        try {
            dex = DexFile.parse(patched);
            patchLog.add(summary);
            status.setText("Patched ✓ " + summary
                    + " · " + patchLog.size()
                    + " patch(es) pending — Stage dex to "
                    + "send to the decompiler.");
            Toast.makeText(this, "Patched ✓",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            show("Patch refused",
                    String.valueOf(e.getMessage()));
        }
    }

    private void returnPreset(final DexFile.ClassInfo info,
                              final DexFile.MethodInfo method) {
        final String[] labels = {"return true",
                "return false", "return 0", "return null",
                "return void"};
        final DexFile.ReturnPreset[] presets = {
                DexFile.ReturnPreset.TRUE,
                DexFile.ReturnPreset.FALSE,
                DexFile.ReturnPreset.ZERO,
                DexFile.ReturnPreset.NULL,
                DexFile.ReturnPreset.VOID};
        new AlertDialog.Builder(this)
                .setTitle(method.name + method.proto)
                .setMessage("Replaces the whole body; rest "
                        + "nopped. Verified by re-parse before "
                        + "staging. Undo by not staging, or "
                        + "from Changes after staging.")
                .setItems(labels,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d,
                                    int which) {
                                try {
                                    applyPatch(dex.patchReturn(
                                            method,
                                            presets[which]),
                                            info.name + "."
                                                    + method.name
                                                    + " -> "
                                                    + labels[which]);
                                } catch (Exception e) {
                                    show("Patch refused",
                                            String.valueOf(
                                                    e.getMessage()));
                                }
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmNop(final DexFile.ClassInfo info,
                            final DexFile.MethodInfo method,
                            final DexFile.Insn insn) {
        new AlertDialog.Builder(this)
                .setTitle("Nop invoke?")
                .setMessage(insn.text + "\n\nReplaced with "
                        + "nops in place. If the result was "
                        + "used, the following move-result "
                        + "reads a stale register — check "
                        + "the listing.")
                .setPositiveButton("Nop it",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                try {
                                    applyPatch(
                                            dex.patchNopInvoke(
                                                    method,
                                                    insn.codeUnitOff),
                                            "nop " + insn.text
                                                    + " in "
                                                    + method.name);
                                } catch (Exception e) {
                                    show("Patch refused",
                                            String.valueOf(
                                                    e.getMessage()));
                                }
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void editString(final int stringIndex) {
        final String current = dex.stringAt(stringIndex);
        final EditText input = new EditText(this);
        input.setText(current);
        new AlertDialog.Builder(this)
                .setTitle("Edit string constant")
                .setMessage("In-place: new value must fit "
                        + "the old byte length ("
                        + current.getBytes(
                                java.nio.charset
                                        .StandardCharsets.UTF_8)
                                .length
                        + " bytes). Longer strings need a dex "
                        + "rebuild (smali tier, not bundled). "
                        + "Every use of this string changes.")
                .setView(input)
                .setPositiveButton("Patch",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                try {
                                    String value = input
                                            .getText().toString();
                                    applyPatch(dex.patchString(
                                            stringIndex, value),
                                            "string \"" + current
                                                    + "\" -> \""
                                                    + value + "\"");
                                } catch (Exception e) {
                                    show("Patch refused",
                                            String.valueOf(
                                                    e.getMessage()));
                                }
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void stageDex() {
        if (dex == null || patchLog.isEmpty()) {
            show("Nothing to stage",
                    "Open a dex and apply at least one patch "
                            + "first.");
            return;
        }
        try {
            File dir = new File(getCacheDir(), "class-editor");
            if (!dir.exists()) dir.mkdirs();
            File backup = new File(dir,
                    pkg + "-" + dexEntry + ".original");
            writeFile(backup, originalBytes);
            File staged = new File(dir,
                    pkg + "-" + dexEntry + ".patched");
            writeFile(staged, dex.bytes);
            Intent result = new Intent();
            result.putExtra(EXTRA_ENTRY, dexEntry);
            result.putExtra(EXTRA_FILE,
                    staged.getAbsolutePath());
            result.putExtra(EXTRA_BEFORE,
                    originalBytes.length);
            StringBuilder summary = new StringBuilder();
            for (String line : patchLog) {
                if (summary.length() > 0) summary.append("; ");
                summary.append(line);
            }
            result.putExtra(EXTRA_SUMMARY, summary.toString());
            // 3.367: staged edit -> saved tree index
            // is stale, reindex on next open.
            if (pkg != null) {
                TreeIndex367.invalidate(this, pkg,
                        "class edit staged in "
                                + dexEntry);
            }
            setResult(RESULT_OK, result);
            finish();
        } catch (Exception e) {
            show("Stage failed",
                    String.valueOf(e.getMessage()));
        }
    }

    private static void writeFile(File file, byte[] bytes)
            throws Exception {
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(bytes);
        } finally {
            out.close();
        }
    }

    private TextView addCell(String title, String body) {
        TextView cell = new TextView(this);
        cell.setText(title + "\n" + body);
        cell.setPadding(16, 16, 16, 16);
        cell.setTextSize(14f);
        listBox.addView(cell);
        return cell;
    }

    private void show(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
