/* M1 provenance: exact-patch-java. Verbatim from patches/src/EditorSaveBar.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.WeakHashMap;

/**
 * Visible Save bar for the decompiler's text and XML editors
 * (new in 3.150, Tim's bug report: the only commit action was
 * a bottom dialog "Apply" button, easily hidden by the
 * keyboard and not reading as Save).
 *
 * wrapTextEditor / wrapXmlEditor replace the bare ScrollView
 * in ResourceEditorActivity's edit dialogs (smali hook) with
 * [Save button + status] above the editor. Save calls the
 * exact staging paths Apply called —
 * lambda$editTextFile$40 (recordFileChange) and
 * lambda$editXmlAsText$97 (applyXmlTextEdit) — by reflection,
 * stays open, and shows Saved ✓ / dirty state. The XML road
 * is async and reports refusal with its own "Not applied"
 * dialog, which the status line says to watch for.
 *
 * guard() is called with the shown dialog: renames the
 * positive button to Save and intercepts Cancel/back so
 * dirty text asks Save / Discard / Keep editing instead of
 * silently dropping edits.
 */
public final class EditorSaveBar {

    private static final WeakHashMap<EditText, State> STATES =
            new WeakHashMap<>();

    private static final class State {
        String baseline;
        Button saveButton;
        TextView status;
        Runnable saveAction;

        boolean dirty(EditText editor) {
            return isDirty(baseline,
                    editor.getText().toString());
        }
    }

    private EditorSaveBar() {}

    /** Dirty-state logic, harness-tested via DirtyState. */
    public static boolean isDirty(String baseline,
                                  String current) {
        return DirtyState.isDirty(baseline, current);
    }

    public static View wrapTextEditor(
            final Activity activity, final EditText editor,
            final String path, final String original) {
        return wrap(activity, editor, original,
                new Runnable() {
                    @Override
                    public void run() {
                        call(activity, "lambda$editTextFile$40",
                                new Class<?>[]{EditText.class,
                                        String.class,
                                        String.class,
                                        DialogInterface.class,
                                        int.class},
                                editor, path, original, null, -1);
                    }
                }, "Saved ✓ staged — repackage to ship it. "
                        + "Editor stays open.");
    }

    public static View wrapXmlEditor(
            final Activity activity, final EditText editor,
            final String path, final BinXml binXml,
            String originalXml) {
        return wrap(activity, editor, originalXml,
                new Runnable() {
                    @Override
                    public void run() {
                        call(activity,
                                "lambda$editXmlAsText$97",
                                new Class<?>[]{String.class,
                                        BinXml.class,
                                        EditText.class,
                                        DialogInterface.class,
                                        int.class},
                                path, binXml, editor, null, -1);
                    }
                }, "Save sent — success shows in the status "
                        + "line; a refusal pops up as "
                        + "\"Not applied\" and nothing changes.");
    }

    private static View wrap(final Activity activity,
                             final EditText editor,
                             String original,
                             final Runnable saveAction,
                             final String savedMessage) {
        try {
            return wrapInner(activity, editor, original,
                    saveAction, savedMessage);
        } catch (Throwable t) {
            // Fall back to the pre-3.150 bare editor rather
            // than crash the decompiler (3.153 hardening).
            try {
                ScrollView scroll = new ScrollView(activity);
                if (editor.getParent() == null) {
                    scroll.addView(editor);
                }
                return scroll;
            } catch (Throwable ignored) {
                return editor;
            }
        }
    }

    private static View wrapInner(final Activity activity,
                             final EditText editor,
                             String original,
                             final Runnable saveAction,
                             final String savedMessage) {
        final State state = new State();
        state.baseline = original == null ? "" : original;
        state.saveAction = saveAction;
        STATES.put(editor, state);

        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(activity);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        final Button save = new Button(activity);
        save.setText("Save");
        state.saveButton = save;
        bar.addView(save);
        final TextView status = new TextView(activity);
        status.setText("No changes");
        status.setPadding(16, 0, 0, 0);
        state.status = status;
        bar.addView(status, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        column.addView(bar);

        ScrollView scroll = new ScrollView(activity);
        scroll.addView(editor);
        column.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doSave(activity, editor, state, savedMessage);
            }
        });
        editor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s,
                                          int start, int count,
                                          int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start,
                                      int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                refresh(editor, state);
            }
        });
        refresh(editor, state);
        return column;
    }

    private static void refresh(EditText editor, State state) {
        boolean dirty = state.dirty(editor);
        state.saveButton.setText(dirty ? "● Save" : "Save");
        if (dirty) {
            state.status.setText("Unsaved changes");
        } else if (!state.status.getText().toString()
                .startsWith("Saved")
                && !state.status.getText().toString()
                        .startsWith("Save sent")) {
            state.status.setText("No changes");
        }
    }

    private static void doSave(Activity activity,
                               EditText editor, State state,
                               String savedMessage) {
        try {
            state.saveAction.run();
            state.baseline = editor.getText().toString();
            state.status.setText(savedMessage);
            state.saveButton.setText("Save");
            Toast.makeText(activity, "Saved ✓",
                    Toast.LENGTH_SHORT).show();
        } catch (Throwable e) {
            Throwable cause = e.getCause() != null
                    ? e.getCause() : e;
            state.status.setText("Save failed: "
                    + cause.getMessage());
        }
    }

    /**
     * After the editor dialog is shown: positive button reads
     * Save, and Cancel/back with dirty text asks first.
     */
    public static void guard(final AlertDialog dialog,
                             final EditText editor) {
        try {
            guardInner(dialog, editor);
        } catch (Throwable ignored) {
            // Dialog still works with its own buttons.
        }
    }

    private static void guardInner(
            final AlertDialog dialog,
            final EditText editor) {
        if (dialog == null || editor == null) return;
        final State state = STATES.get(editor);
        Button positive = dialog.getButton(
                DialogInterface.BUTTON_POSITIVE);
        if (positive != null) positive.setText("Save");
        if (state == null) return;
        final Activity activity =
                (Activity) editor.getContext();
        dialog.setOnKeyListener(
                new DialogInterface.OnKeyListener() {
                    @Override
                    public boolean onKey(DialogInterface d,
                                         int keyCode,
                                         android.view.KeyEvent
                                                 event) {
                        if (keyCode == android.view.KeyEvent
                                        .KEYCODE_BACK
                                && event.getAction()
                                        == android.view.KeyEvent
                                                .ACTION_UP
                                && state.dirty(editor)) {
                            promptUnsaved(activity, dialog,
                                    state);
                            return true;
                        }
                        return false;
                    }
                });
        Button negative = dialog.getButton(
                DialogInterface.BUTTON_NEGATIVE);
        if (negative != null) {
            negative.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (!state.dirty(editor)) {
                                dialog.dismiss();
                            } else {
                                promptUnsaved(activity,
                                        dialog, state);
                            }
                        }
                    });
        }
    }

    private static void promptUnsaved(
            Activity activity, final AlertDialog dialog,
            final State state) {
        new AlertDialog.Builder(activity)
                .setTitle("Unsaved changes")
                .setMessage("This editor has changes that "
                        + "have not been saved.")
                .setPositiveButton("Save",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                state.saveButton.performClick();
                                dialog.dismiss();
                            }
                        })
                .setNeutralButton("Keep editing", null)
                .setNegativeButton("Discard",
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(
                                    DialogInterface d, int w) {
                                dialog.dismiss();
                            }
                        })
                .show();
    }

    private static void call(Activity activity, String name,
                             Class<?>[] types, Object... args) {
        try {
            Method method = activity.getClass()
                    .getDeclaredMethod(name, types);
            method.setAccessible(true);
            method.invoke(activity, args);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
