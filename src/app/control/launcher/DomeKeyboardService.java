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

    @Override
    public View onCreateInputView() {
        view = new DomeKeyboardView(this);
        view.setListener(this);
        return view;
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
