/* M1 provenance: exact-patch-java. Verbatim from patches/src/ClassEditorStaging.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Method;

/**
 * Class editor wiring (3.151): "Classes" top-row button in
 * the decompiler launches ClassEditorActivity for result;
 * onActivityResult hook consumes the staged dex into the
 * editor's normal recordFileChange staging (undo from
 * Changes, applies on repackage).
 */
public final class ClassEditorStaging
        implements View.OnClickListener {

    private final Activity activity;

    public ClassEditorStaging(Activity activity) {
        this.activity = activity;
    }

    @Override
    public void onClick(View view) {
        try {
        Intent source = activity.getIntent();
        Intent intent = new Intent(activity,
                ClassEditorActivity.class);
        if (source != null) {
            intent.putExtra("control.resedit_pkg",
                    source.getStringExtra("control.resedit_pkg"));
            intent.putExtra("control.resedit_label",
                    source.getStringExtra(
                            "control.resedit_label"));
        }
        activity.startActivityForResult(intent,
                ClassEditorActivity.REQUEST);
        } catch (Throwable t) {
            try {
                Toast.makeText(activity,
                        "Could not open class editor: " + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    /** Returns true when the result was ours and handled. */
    public static boolean consume(Activity activity,
                                  int requestCode,
                                  int resultCode, Intent data) {
        if (requestCode != ClassEditorActivity.REQUEST) {
            return false;
        }
        if (resultCode != Activity.RESULT_OK || data == null) {
            return true;
        }
        try {
            String entry = data.getStringExtra(
                    ClassEditorActivity.EXTRA_ENTRY);
            String path = data.getStringExtra(
                    ClassEditorActivity.EXTRA_FILE);
            String summary = data.getStringExtra(
                    ClassEditorActivity.EXTRA_SUMMARY);
            int before = data.getIntExtra(
                    ClassEditorActivity.EXTRA_BEFORE, 0);
            byte[] bytes = readFile(new File(path));
            // Re-verify before staging, always.
            DexFile parsed = DexFile.parse(bytes);
            if (!DexFile.headerValid(bytes)) {
                throw new Exception("staged dex header "
                        + "invalid — not staged");
            }
            Method record = activity.getClass()
                    .getDeclaredMethod("recordFileChange",
                            String.class, byte[].class,
                            String.class, String.class,
                            String.class);
            record.setAccessible(true);
            record.invoke(activity, entry, bytes,
                    "Class edit " + entry + ": " + summary,
                    before + " bytes",
                    bytes.length + " bytes, "
                            + parsed.classCount + " classes");
            Method render = activity.getClass()
                    .getDeclaredMethod("render");
            render.setAccessible(true);
            render.invoke(activity);
            Toast.makeText(activity,
                    "Class edits staged in " + entry
                            + " — repackage to ship",
                    Toast.LENGTH_LONG).show();
        } catch (Throwable e) {
            Throwable cause = e.getCause() != null
                    ? e.getCause() : e;
            Toast.makeText(activity,
                    "Class edit staging failed: "
                            + cause.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
        return true;
    }

    private static byte[] readFile(File file) throws Exception {
        FileInputStream in = new FileInputStream(file);
        try {
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[65536];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

}
