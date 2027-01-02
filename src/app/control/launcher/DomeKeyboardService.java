/* M1 provenance: exact-patch-java. Verbatim from patches/src/DomeKeyboardService.java. Baseline 3.294/499. */
package app.control.launcher;

import android.inputmethodservice
        .InputMethodService;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod
        .InputMethodManager;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Control Dome keyboard IME (3.217). Once Tim
 * enables and selects it, every text field —
 * Control search, message reply, and other
 * apps — gets the dome. Keys are laid over a
 * hemisphere surface (DomeKeyboardView).
 */
public final class DomeKeyboardService
        extends InputMethodService
        implements DomeKeyboardView.Listener {

    private DomeKeyboardView view;
    private int otpCycle395;
    private SpeechRecognizer recognizer395;

    @Override
    public View onCreateInputView() {
        view = new DomeKeyboardView(this);
        view.setListener(this);
        if (!Modules.isEnabled(this,
                Modules.KEYBOARD_MODERN)) {
            return view;
        }
        // 3.395 keyboard-modern-3.395:
        // transparent over app, toolbar for
        // login / OTP / voice / paste.
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.TRANSPARENT);
        android.widget.TextView handle395 =
                new android.widget.TextView(this);
        handle395.setText("═  drag to resize  ═");
        handle395.setGravity(android.view.Gravity.CENTER);
        handle395.setTextColor(Color.argb(200, 255, 255, 255));
        handle395.setTextSize(11f);
        handle395.setBackgroundColor(Color.argb(120, 10, 10, 14));
        handle395.setPadding(0, 6, 0, 6);
        final float[] dragY = {0f};
        final int[] dragPct = {100};
        handle395.setOnTouchListener((v, e) -> {
            try {
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
                    dragY[0] = e.getRawY();
                    dragPct[0] = Prefs.get(this).getInt(
                            "keyboard_height_pct", 100);
                    return true;
                }
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) {
                    int pct = dragPct[0] + Math.round(
                            (dragY[0] - e.getRawY()) / 4f);
                    pct = Math.max(60, Math.min(140, pct));
                    Prefs.get(this).edit().putInt(
                            "keyboard_height_pct", pct).apply();
                    if (view != null) view.requestLayout();
                    return true;
                }
            } catch (Throwable ignored) {}
            return true;
        });
        root.addView(handle395);
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        Ui.refreshTheme(this);
        bar.setBackgroundColor(Color.argb(170, Color.red(Ui.BG), Color.green(Ui.BG), Color.blue(Ui.BG)));
        bar.addView(barButton395("🔐 Login", v -> fillLogin395()));
        bar.addView(barButton395("🔑 OTP", v -> fillOtp395()));
        bar.addView(barButton395("🎤 Voice", v -> voice395()));
        bar.addView(barButton395("📋 Paste", v -> paste395()));
        bar.addView(barButton395("🌐", v -> onAction(DomeKeyboard.ACT_SWITCH_IME)));
        root.addView(bar);
        root.addView(view);
        return root;
    }

    private Button barButton395(String label,
            View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(13f);
        b.setTextColor(Ui.TEXT);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setOnClickListener(click);
        b.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return b;
    }

    private void toast395(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    /** Connect Control login: fill username,
     *  tab, password from the vault entry
     *  matching the app/site being typed in. */
    private void fillLogin395() {
        try {
            if (!Vault394.unlocked()) {
                toast395("Unlock vault: Finder Settings > Profile & backup");
                return;
            }
            EditorInfo info = getCurrentInputEditorInfo();
            String pkg = info == null ? "" : String.valueOf(info.packageName);
            String hint = info == null ? "" : String.valueOf(info.hintText);
            JSONArray entries = Vault394.entries();
            JSONObject best = null;
            for (int i = 0; entries != null && i < entries.length(); i++) {
                JSONObject e = entries.optJSONObject(i);
                if (e == null || Vault394.field(e, "password").isEmpty()) continue;
                String hay = (Vault394.field(e, "title") + " "
                        + Vault394.field(e, "url")).toLowerCase();
                if (best == null) best = e;
                for (String part : (pkg + " " + hint).toLowerCase().split("[^a-z0-9]+")) {
                    if (part.length() > 3 && hay.contains(part)) best = e;
                }
            }
            if (best == null) { toast395("No login in vault"); return; }
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            String user = Vault394.field(best, "username");
            int type = info == null ? 0 : info.inputType;
            boolean passwordField = (type & 0x80) != 0
                    || (type & 0x10) != 0;
            if (passwordField || user.isEmpty()) {
                ic.commitText(Vault394.field(best, "password"), 1);
            } else {
                ic.commitText(user, 1);
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_TAB));
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_TAB));
                ic.commitText(Vault394.field(best, "password"), 1);
            }
            toast395("Login filled: " + Vault394.field(best, "title"));
        } catch (Throwable t) {
            toast395("Login fill failed");
        }
    }

    /** Share OTP easily: tap fills the next
     *  authenticator code straight in. */
    private void fillOtp395() {
        try {
            if (!Vault394.unlocked()) {
                toast395("Unlock vault: Finder Settings > Profile & backup");
                return;
            }
            JSONArray entries = Vault394.entries();
            java.util.List<JSONObject> otps = new java.util.ArrayList<>();
            for (int i = 0; entries != null && i < entries.length(); i++) {
                JSONObject e = entries.optJSONObject(i);
                if (e != null && !Vault394.field(e, "totp").isEmpty()) otps.add(e);
            }
            if (otps.isEmpty()) { toast395("No authenticator entries"); return; }
            JSONObject e = otps.get(Math.abs(otpCycle395++) % otps.size());
            String code = Vault394.totpCode(Vault394.field(e, "totp"),
                    e.optString("totpAlgo", "SHA1"),
                    e.optInt("totpDigits", 6), e.optInt("totpPeriod", 30));
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.commitText(code, 1);
            toast395(Vault394.field(e, "title") + " code filled");
        } catch (Throwable t) {
            toast395("OTP fill failed");
        }
    }

    private void paste395() {
        try {
            ClipboardManager cm = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()
                    && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence text = cm.getPrimaryClip()
                        .getItemAt(0).coerceToText(this);
                InputConnection ic = getCurrentInputConnection();
                if (ic != null && text != null) ic.commitText(text, 1);
            }
        } catch (Throwable ignored) {}
    }

    private void voice395() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                onAction(DomeKeyboard.ACT_VOICE);
                return;
            }
            if (recognizer395 != null) recognizer395.destroy();
            recognizer395 = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer395.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle p) { toast395("keyboard-modern-3.395 keyboard-frosted-themed-3.395 Listening…"); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float r) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int e) { toast395("Voice error " + e); }
                public void onResults(Bundle results) {
                    java.util.ArrayList<String> heard = results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (heard != null && !heard.isEmpty()) {
                        InputConnection ic = getCurrentInputConnection();
                        if (ic != null) ic.commitText(heard.get(0) + " ", 1);
                    }
                }
                public void onPartialResults(Bundle p) {}
                public void onEvent(int t, Bundle p) {}
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            recognizer395.startListening(intent);
        } catch (Throwable t) {
            onAction(DomeKeyboard.ACT_VOICE);
        }
    }

    @Override
    public void onStartInputView(EditorInfo info,
            boolean restarting) {
        super.onStartInputView(info, restarting);
        // 3.223: ring zoom pauses while the
        // keyboard is in use.
        RingZoom.setKeyboardInUse(true);
        if (view != null) {
            view.setEnterLabel(
                    enterLabelFor(info));
        }
    }

    @Override
    public void onFinishInputView(
            boolean finishingInput) {
        RingZoom.setKeyboardInUse(false);
        super.onFinishInputView(finishingInput);
    }

    static String enterLabelFor(EditorInfo info) {
        if (info == null) return "⏎";
        int action = info.imeOptions
                & EditorInfo.IME_MASK_ACTION;
        switch (action) {
            case EditorInfo.IME_ACTION_SEARCH:
                return "Search";
            case EditorInfo.IME_ACTION_SEND:
                return "Send";
            case EditorInfo.IME_ACTION_GO:
                return "Go";
            case EditorInfo.IME_ACTION_DONE:
                return "Done";
            case EditorInfo.IME_ACTION_NEXT:
                return "Next";
            default:
                return "⏎";
        }
    }

    @Override
    public void onChar(char ch) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(String.valueOf(ch), 1);
        }
    }

    @Override
    public void onText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && text != null) {
            ic.commitText(text, 1);
        }
    }

    @Override
    public void onAction(int action) {
        InputConnection ic = getCurrentInputConnection();
        switch (action) {
            case DomeKeyboard.ACT_SPACE:
                if (ic != null) {
                    ic.commitText(" ", 1);
                }
                break;
            case DomeKeyboard.ACT_DELETE:
                if (ic != null) {
                    CharSequence sel = ic
                            .getSelectedText(0);
                    if (sel != null
                            && sel.length() > 0) {
                        ic.commitText("", 1);
                    } else {
                        ic.deleteSurroundingText(1, 0);
                    }
                }
                break;
            case DomeKeyboard.ACT_ENTER: {
                EditorInfo info =
                        getCurrentInputEditorInfo();
                int act = info == null ? 0
                        : info.imeOptions
                                & EditorInfo
                                        .IME_MASK_ACTION;
                boolean handled = false;
                if (ic != null
                        && act != EditorInfo
                                .IME_ACTION_NONE
                        && act != EditorInfo
                                .IME_ACTION_UNSPECIFIED) {
                    handled = ic
                            .performEditorAction(act);
                }
                if (!handled && ic != null) {
                    ic.sendKeyEvent(new KeyEvent(
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_ENTER));
                    ic.sendKeyEvent(new KeyEvent(
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_ENTER));
                }
                break;
            }
            case DomeKeyboard.ACT_SWITCH_IME: {
                InputMethodManager imm =
                        (InputMethodManager)
                                getSystemService(
                                        INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showInputMethodPicker();
                }
                break;
            }
            case DomeKeyboard.ACT_EMOJI:
                if (ic != null) {
                    ic.commitText("🙂", 1);
                }
                break;
            case DomeKeyboard.ACT_VOICE: {
                // Hand off to the system picker so
                // a voice keyboard can be chosen.
                InputMethodManager imm2 =
                        (InputMethodManager)
                                getSystemService(
                                        INPUT_METHOD_SERVICE);
                if (imm2 != null) {
                    imm2.showInputMethodPicker();
                }
                break;
            }
            case DomeKeyboard.ACT_HIDE:
                requestHideSelf(0);
                break;
            default:
                break;
        }
    }
}
