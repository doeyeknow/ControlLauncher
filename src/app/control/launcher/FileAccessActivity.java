/* M1 provenance: exact-patch-java. Verbatim from patches/src/FileAccessActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.system.Os;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * File write access (new in 3.150), reached from the
 * decompiler's Permissions button: browse the target app's
 * private files, see mode/owner/size, chmod, and edit text
 * files with backup-before-overwrite and read-back hash
 * verification.
 *
 * Roads:
 * - Run-as (relative paths): the debuggable copy's private
 *   data, as the app's own uid. Works only for debuggable
 *   copies; a release app's sandbox refuses and the exact
 *   refusal is shown. SELinux is not bypassed.
 * - Direct (absolute paths under /sdcard or /storage): only
 *   where Control itself already has access. No root road.
 *
 * Saves are never claimed without verification: run-as saves
 * re-hash via sha256sum, direct saves re-read and hash.
 * Binary files are labelled and not text-editable (hex head
 * preview only). Editing cap is FileAccess.MAX_EDIT_BYTES.
 */
public class FileAccessActivity extends Activity {

    private String pkg;
    private String label;
    private LinearLayout listBox;
    private TextView status;
    private EditText pathInput;
    private String currentDir = ".";
    private boolean direct;
    private boolean destroyed;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pkg = getIntent().getStringExtra("control.resedit_pkg");
        label = getIntent().getStringExtra(
                "control.resedit_label");
        if (pkg == null) pkg = "";
        if (label == null || label.isEmpty()) label = pkg;
        setTitle("File access · " + label);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        status = new TextView(this);
        status.setText("Private files of " + pkg + " via run-as "
                + "(debuggable copy only). Relative paths browse "
                + "the app's private data; absolute /sdcard or "
                + "/storage paths use Control's own access.");
        root.addView(status);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        pathInput = new EditText(this);
        pathInput.setText(currentDir);
        pathInput.setHint("folder, e.g. files or /sdcard/Download");
        row.addView(pathInput, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button list = new Button(this);
        list.setText("List");
        list.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String path = pathInput.getText().toString()
                        .trim();
                listDir(path.isEmpty() ? "." : path);
            }
        });
        row.addView(list);
        Button up = new Button(this);
        up.setText("Up");
        up.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int slash = currentDir.lastIndexOf('/');
                String parent = slash > 0
                        ? currentDir.substring(0, slash)
                        : direct ? "/" : ".";
                pathInput.setText(parent);
                listDir(parent);
            }
        });
        row.addView(up);
        root.addView(row);

        ScrollView scroll = new ScrollView(this);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        listDir(".");
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        super.onDestroy();
    }

    private static boolean isDirectPath(String path) {
        return path.startsWith("/sdcard")
                || path.startsWith("/storage");
    }

    private void listDir(final String dir) {
        currentDir = dir;
        direct = isDirectPath(dir);
        status.setText("Listing " + dir + (direct
                ? " (direct)" : " via run-as " + pkg) + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<FileAccess.LsEntry> entries =
                        new ArrayList<>();
                String error = null;
                if (direct) {
                    File folder = new File(dir);
                    File[] files = folder.listFiles();
                    if (files == null) {
                        error = "Cannot list " + dir
                                + " — Control has no access "
                                + "there, or it is not a folder.";
                    } else {
                        for (File file : files) {
                            entries.add(directEntry(file));
                        }
                    }
                } else {
                    PrivilegedHelperClient.Result result =
                            PrivilegedHelperClient.runAsExec(pkg,
                                    FileAccess.lsCommand(dir));
                    if (!result.ok) {
                        error = result.message;
                    } else {
                        for (String line : result.message
                                .split("\n")) {
                            FileAccess.LsEntry entry =
                                    FileAccess.parseLsLine(line);
                            if (entry != null
                                    && !".".equals(entry.name)
                                    && !"..".equals(entry.name)) {
                                entries.add(entry);
                            }
                        }
                    }
                }
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        renderList(dir, entries, finalError);
                    }
                });
            }
        }, "control-fileaccess-list").start();
    }

    private FileAccess.LsEntry directEntry(File file) {
        String mode = (file.isDirectory() ? "d" : "-")
                + (file.canRead() ? "r" : "-")
                + (file.canWrite() ? "w" : "-")
                + (file.canExecute() ? "x" : "-")
                + "------";
        try {
            int bits = Os.stat(file.getAbsolutePath()).st_mode
                    & 07777;
            mode = bitsToMode(file.isDirectory(), bits);
        } catch (Exception ignored) {
            // Fall back to the can* approximation above.
        }
        return FileAccess.parseLsLine(mode + " 1 ? ? "
                + file.length() + " Jan 1 00:00 "
                + file.getName());
    }

    private static String bitsToMode(boolean directory, int bits) {
        StringBuilder sb = new StringBuilder();
        sb.append(directory ? 'd' : '-');
        String perms = "rwxrwxrwx";
        for (int i = 0; i < 9; i++) {
            sb.append((bits & (1 << (8 - i))) != 0
                    ? perms.charAt(i) : '-');
        }
        return sb.toString();
    }

    private void renderList(final String dir,
                            List<FileAccess.LsEntry> entries,
                            String error) {
        listBox.removeAllViews();
        if (error != null) {
            status.setText("Refused / failed");
            addCell("Cannot list " + dir, error
                    + (direct ? ""
                            : "\n\nRun-as only opens debuggable "
                                    + "copies. Make debuggable + "
                                    + "repackage, install the "
                                    + "modified copy, then retry. "
                                    + "A release app's private "
                                    + "data cannot be opened "
                                    + "without root."));
            return;
        }
        status.setText(dir + " · " + entries.size()
                + " entries · " + (direct
                        ? "direct (Control's own access)"
                        : "run-as " + pkg));
        if (entries.isEmpty()) {
            addCell("Empty folder", dir);
            return;
        }
        for (final FileAccess.LsEntry entry : entries) {
            final String path = ".".equals(dir) ? entry.name
                    : dir.endsWith("/") ? dir + entry.name
                            : dir + "/" + entry.name;
            TextView cell = addCell(
                    (entry.directory ? "📁 " : "") + entry.name,
                    entry.describe());
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (entry.directory) {
                        pathInput.setText(path);
                        listDir(path);
                    } else {
                        fileMenu(path, entry);
                    }
                }
            });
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

    private void fileMenu(final String path,
                          final FileAccess.LsEntry entry) {
        final boolean directFile = isDirectPath(path);
        new AlertDialog.Builder(this)
                .setTitle(path)
                .setMessage(entry.describe() + "\nRoad: "
                        + (directFile
                                ? "direct (Control's own access)"
                                : "run-as " + pkg
                                        + " (debuggable copy)"))
                .setItems(new String[]{
                        "Make writable (chmod u+rw)",
                        "Chmod… (octal or symbolic)",
                        "Edit as text (backup + verified save)",
                        "Hex head preview"},
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int which) {
                                switch (which) {
                                    case 0:
                                        chmod(path, "u+rw");
                                        break;
                                    case 1:
                                        chmodPrompt(path);
                                        break;
                                    case 2:
                                        editText(path);
                                        break;
                                    default:
                                        hexPreview(path);
                                        break;
                                }
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void chmodPrompt(final String path) {
        final EditText input = new EditText(this);
        input.setHint("644, 664, u+rw, a+r …");
        new AlertDialog.Builder(this)
                .setTitle("Chmod " + path)
                .setMessage("Octal (3-4 digits, e.g. 644) or "
                        + "symbolic (u+rw, a+r). World-writable "
                        + "modes (666/777) let every app write "
                        + "this file — prefer u+rw.")
                .setView(input)
                .setPositiveButton("Chmod",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                String mode = input.getText()
                                        .toString().trim();
                                if (!FileAccess.validMode(mode)) {
                                    show("Chmod",
                                            "Not a valid mode: "
                                                    + mode
                                                    + ". Use octal "
                                                    + "like 644 or "
                                                    + "symbolic like "
                                                    + "u+rw.");
                                    return;
                                }
                                chmod(path, mode);
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void chmod(final String path, final String mode) {
        status.setText("chmod " + mode + " " + path + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String message;
                if (isDirectPath(path)) {
                    message = chmodDirect(path, mode);
                } else {
                    PrivilegedHelperClient.Result result =
                            PrivilegedHelperClient.runAsExec(pkg,
                                    FileAccess.chmodCommand(mode,
                                            path));
                    if (!result.ok) {
                        message = "chmod refused: "
                                + result.message;
                    } else {
                        PrivilegedHelperClient.Result stat =
                                PrivilegedHelperClient.runAsExec(
                                        pkg, FileAccess
                                                .statCommand(path));
                        FileAccess.LsEntry entry = stat.ok
                                ? firstEntry(stat.message)
                                : null;
                        if (entry == null) {
                            message = "chmod reported ok but "
                                    + "could not re-stat to "
                                    + "verify: " + stat.message;
                        } else if (FileAccess.chmodVerified(
                                mode,
                                entry.permissionBits())) {
                            message = "chmod " + mode
                                    + " verified: "
                                    + entry.describe();
                        } else {
                            message = "chmod ran; observed "
                                    + entry.describe()
                                    + " (mode not confirmed "
                                    + "for " + mode + ").";
                        }
                    }
                }
                final String finalMessage = message;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        show("Chmod " + path, finalMessage);
                        listDir(currentDir);
                    }
                });
            }
        }, "control-fileaccess-chmod").start();
    }

    private String chmodDirect(String path, String mode) {
        int octal = FileAccess.parseOctalMode(mode);
        try {
            if (octal < 0) {
                // Symbolic on the direct road: only u+rw/a+r
                // style additions are mapped; anything else is
                // reported rather than guessed.
                int current = Os.stat(path).st_mode & 07777;
                int next = current;
                if (mode.contains("u+rw")) next |= 0600;
                if (mode.contains("a+r")) next |= 0444;
                if (mode.contains("a+w")) next |= 0222;
                if (next == current
                        && !FileAccess.chmodVerified(mode,
                                current)) {
                    return "Symbolic mode " + mode
                            + " is not mapped on the direct "
                            + "road; use octal (e.g. 644).";
                }
                octal = next;
            }
            Os.chmod(path, octal);
            int observed = Os.stat(path).st_mode & 07777;
            return observed == octal
                    ? "chmod verified: "
                            + bitsToMode(false, observed)
                    : "chmod ran; observed mode "
                            + Integer.toOctalString(observed)
                            + ", wanted "
                            + Integer.toOctalString(octal) + ".";
        } catch (Exception e) {
            return "chmod refused: " + e.getMessage();
        }
    }

    private static FileAccess.LsEntry firstEntry(String listing) {
        if (listing == null) return null;
        for (String line : listing.split("\n")) {
            FileAccess.LsEntry entry =
                    FileAccess.parseLsLine(line);
            if (entry != null) return entry;
        }
        return null;
    }

    // ---- text editing ----

    private void editText(final String path) {
        status.setText("Reading " + path + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                byte[] bytes = null;
                String error = null;
                try {
                    bytes = readBytes(path);
                } catch (Exception e) {
                    error = e.getMessage();
                }
                final byte[] finalBytes = bytes;
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        if (finalError != null) {
                            show("Read failed", finalError);
                            return;
                        }
                        if (finalBytes.length
                                > FileAccess.MAX_EDIT_BYTES) {
                            show("Too large to edit here",
                                    path + " is "
                                            + finalBytes.length
                                            + " bytes; in-app "
                                            + "editing caps at "
                                            + FileAccess
                                                    .MAX_EDIT_BYTES
                                            + ". Copy it out "
                                            + "instead.");
                            return;
                        }
                        if (!FileAccess.looksLikeText(
                                finalBytes)) {
                            show("Binary file",
                                    path + " contains NUL "
                                            + "bytes — text "
                                            + "editing would "
                                            + "corrupt it. Use Hex "
                                            + "head preview, or "
                                            + "copy it out. "
                                            + "Databases belong in "
                                            + "the database "
                                            + "editor.");
                            return;
                        }
                        openEditor(path, new String(finalBytes,
                                StandardCharsets.UTF_8));
                    }
                });
            }
        }, "control-fileaccess-read").start();
    }

    private byte[] readBytes(String path) throws Exception {
        if (isDirectPath(path)) {
            File file = new File(path);
            if (file.length() > FileAccess.MAX_EDIT_BYTES) {
                // Still return length signal via oversized read
                // guard: read only cap+1.
                return readFileCapped(file,
                        FileAccess.MAX_EDIT_BYTES + 1);
            }
            return readFileCapped(file,
                    FileAccess.MAX_EDIT_BYTES + 1);
        }
        PrivilegedHelperClient.Result result =
                PrivilegedHelperClient.runAsRead(pkg, path);
        if (!result.ok) {
            throw new Exception("run-as read refused: "
                    + result.message);
        }
        return readFileCapped(new File(result.message.trim()),
                FileAccess.MAX_EDIT_BYTES + 1);
    }

    private static byte[] readFileCapped(File file, int cap)
            throws Exception {
        FileInputStream in = new FileInputStream(file);
        try {
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
                if (out.size() > cap) break;
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    private void openEditor(final String path, String text) {
        final EditText editor = new EditText(this);
        editor.setText(text);
        editor.setTypeface(android.graphics.Typeface.MONOSPACE);
        editor.setTextSize(12f);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(editor);
        new AlertDialog.Builder(this)
                .setTitle(path)
                .setMessage("Saving first makes a timestamped "
                        + "backup beside the file, then writes, "
                        + "then verifies by read-back hash.")
                .setView(scroll)
                .setPositiveButton("Save (backup + verify)",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                saveText(path, editor.getText()
                                        .toString());
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveText(final String path,
                          final String text) {
        status.setText("Saving " + path + "…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String message;
                String backupPath = FileAccess.backupName(path,
                        System.currentTimeMillis());
                try {
                    if (isDirectPath(path)) {
                        message = saveDirect(path, text,
                                backupPath);
                    } else {
                        message = saveRunAs(path, text,
                                backupPath);
                    }
                } catch (Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!destroyed) {
                                show("Save failed",
                                        String.valueOf(
                                                e.getMessage()));
                            }
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (destroyed) return;
                        show("Save " + path, message);
                        listDir(currentDir);
                    }
                });
            }
        }, "control-fileaccess-save").start();
    }

    private String saveDirect(String path, String text,
                              String backupPath)
            throws Exception {
        File file = new File(path);
        byte[] original = readFileCapped(file,
                FileAccess.MAX_EDIT_BYTES + 1);
        FileOutputStream backup = new FileOutputStream(
                backupPath);
        try {
            backup.write(original);
        } finally {
            backup.close();
        }
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(bytes);
        } finally {
            out.close();
        }
        byte[] readBack = readFileCapped(file,
                FileAccess.MAX_EDIT_BYTES + 1);
        return FileAccess.verifySave(
                FileAccess.sha256Hex(bytes),
                FileAccess.sha256Hex(readBack), backupPath);
    }

    private String saveRunAs(String path, String text,
                             String backupPath)
            throws Exception {
        PrivilegedHelperClient.Result backup =
                PrivilegedHelperClient.runAsExec(pkg,
                        FileAccess.backupCommand(path,
                                backupPath));
        if (!backup.ok) {
            return "Backup failed, nothing written: "
                    + backup.message;
        }
        File upload = new File(getCacheDir(),
                "fileaccess-upload.txt");
        FileOutputStream out = new FileOutputStream(upload);
        try {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } finally {
            out.close();
        }
        PrivilegedHelperClient.Result write =
                PrivilegedHelperClient.runAsWrite(pkg, path,
                        upload.getAbsolutePath());
        if (!write.ok) {
            return "Write refused (backup kept at "
                    + backupPath + "): " + write.message;
        }
        PrivilegedHelperClient.Result hash =
                PrivilegedHelperClient.runAsExec(pkg,
                        FileAccess.sha256Command(path));
        String observed = hash.ok
                ? FileAccess.parseSha256Output(hash.message)
                : "";
        return FileAccess.verifySave(
                FileAccess.sha256Hex(text), observed,
                backupPath);
    }

    private void hexPreview(final String path) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String message;
                try {
                    byte[] bytes = readBytes(path);
                    int head = Math.min(bytes.length, 256);
                    StringBuilder sb = new StringBuilder();
                    sb.append(path).append(" · ")
                            .append(bytes.length)
                            .append(" bytes read (head ")
                            .append(head).append(")\n");
                    for (int i = 0; i < head; i += 16) {
                        sb.append(String.format("%04x  ", i));
                        for (int j = i;
                             j < Math.min(i + 16, head); j++) {
                            sb.append(String.format("%02x ",
                                    bytes[j]));
                        }
                        sb.append('\n');
                    }
                    message = sb.toString();
                } catch (Exception e) {
                    message = String.valueOf(e.getMessage());
                }
                final String finalMessage = message;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!destroyed) {
                            show("Hex head", finalMessage);
                        }
                    }
                });
            }
        }, "control-fileaccess-hex").start();
    }

    private void show(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
