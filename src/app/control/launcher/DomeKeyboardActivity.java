/* M1 provenance: exact-patch-java. Verbatim from patches/src/DomeKeyboardActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod
        .InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Dome keyboard setup + test (3.217). Reached
 * from Settings -> Home screen -> Dome keyboard
 * (ring submenu and Finder Settings). Shows
 * whether the dome IME is enabled / selected,
 * buttons to enable and choose it, and a live
 * dome wired to a test field so it can be tried
 * before switching the system keyboard. Once
 * selected, Control search and message reply
 * use the dome like every other app.
 */
public final class DomeKeyboardActivity
        extends Activity {

    private TextView status;
    private EditText test;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(
                LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Dome keyboard");
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        root.addView(title);

        TextView blurb = new TextView(this);
        blurb.setText("Keys laid over a dome: "
                + "numbers near the top, letters "
                + "wrapping down the curved "
                + "surface, space across the "
                + "front. Tilt to hover, pull "
                + "closer to press, push away "
                + "to delete, deeper pull for "
                + "shift; predicted letters "
                + "rise and the word at the peak "
                + "is accepted with a pull. "
                + "Enable it, then choose "
                + "it as your keyboard and it "
                + "appears in Control search, "
                + "message reply, and every app.");
        blurb.setTextColor(0xFFB9C4D8);
        blurb.setTextSize(15);
        root.addView(blurb);

        status = new TextView(this);
        status.setTextColor(0xFF9CC4FF);
        status.setTextSize(15);
        status.setPadding(0, dp(12), 0, dp(8));
        root.addView(status);

        Button enable = new Button(this);
        enable.setText("1. Enable Dome keyboard");
        enable.setOnClickListener(
                new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(
                        Settings.ACTION_INPUT_METHOD_SETTINGS));
            }
        });
        root.addView(enable);

        Button choose = new Button(this);
        choose.setText("2. Choose Dome keyboard");
        choose.setOnClickListener(
                new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                InputMethodManager imm =
                        (InputMethodManager)
                                getSystemService(
                                        INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showInputMethodPicker();
                }
            }
        });
        root.addView(choose);

        test = new EditText(this);
        test.setHint("Try the dome here");
        test.setTextColor(Color.WHITE);
        test.setHintTextColor(0xFF7A8699);
        test.setTextSize(18);
        test.setMinLines(2);
        test.setGravity(Gravity.TOP);
        // The embedded dome types into this
        // field; keep the system keyboard out
        // of the way while testing.
        test.setShowSoftInputOnFocus(false);
        LinearLayout.LayoutParams tp =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams
                                .MATCH_PARENT,
                        LinearLayout.LayoutParams
                                .WRAP_CONTENT);
        tp.topMargin = dp(14);
        root.addView(test, tp);

        DomeKeyboardView dome =
                new DomeKeyboardView(this);
        dome.setListener(
                new DomeKeyboardView.Listener() {
            @Override
            public void onChar(char ch) {
                insert(String.valueOf(ch));
            }

            @Override
            public void onText(String text) {
                insert(text);
            }

            @Override
            public void onAction(int action) {
                switch (action) {
                    case DomeKeyboard.ACT_SPACE:
                        insert(" ");
                        break;
                    case DomeKeyboard.ACT_ENTER:
                        insert("\n");
                        break;
                    case DomeKeyboard.ACT_EMOJI:
                        insert("🙂");
                        break;
                    case DomeKeyboard.ACT_DELETE: {
                        Editable e = test.getText();
                        int s = test
                                .getSelectionStart();
                        int en = test
                                .getSelectionEnd();
                        if (s != en) {
                            e.delete(Math.min(s, en),
                                    Math.max(s, en));
                        } else if (s > 0) {
                            e.delete(s - 1, s);
                        }
                        break;
                    }
                    default:
                        break;
                }
            }
        });
        root.addView(dome);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void insert(String s) {
        Editable e = test.getText();
        int start = Math.max(0,
                test.getSelectionStart());
        int end = Math.max(start,
                test.getSelectionEnd());
        e.replace(start, end, s);
        test.requestFocus();
    }

    private int dp(int v) {
        return (int) (v * getResources()
                .getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        status.setText(statusText(this));
    }

    static boolean isEnabled(Context c) {
        InputMethodManager imm =
                (InputMethodManager) c
                        .getSystemService(
                                Context.INPUT_METHOD_SERVICE);
        if (imm == null) return false;
        List<InputMethodInfo> list =
                imm.getEnabledInputMethodList();
        for (InputMethodInfo info : list) {
            if (c.getPackageName().equals(
                    info.getPackageName())) {
                return true;
            }
        }
        return false;
    }

    static boolean isDefault(Context c) {
        String def = Settings.Secure.getString(
                c.getContentResolver(),
                Settings.Secure
                        .DEFAULT_INPUT_METHOD);
        return def != null && def.startsWith(
                c.getPackageName() + "/");
    }

    static String statusText(Context c) {
        if (isDefault(c)) {
            return "Dome keyboard is your "
                    + "current keyboard. "
                    + "dome-keyboard-3.217";
        }
        if (isEnabled(c)) {
            return "Enabled — now choose it "
                    + "with step 2. "
                    + "dome-keyboard-3.217";
        }
        return "Not enabled yet — start with "
                + "step 1. dome-keyboard-3.217";
    }
}
