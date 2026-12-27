/* M1 provenance: exact-patch-java. Verbatim from patches/src/CleanupEntry.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

/** Cleanup menu entry button (3.151) for both messages
 *  surfaces: FinderMessagesActivity toolbar and
 *  MessagesPage top bar. */
public final class CleanupEntry {
    private CleanupEntry() {}

    public static void addButton(final Context context,
                                 LinearLayout bar) {
        if (context == null || bar == null) return;
        try {
        Button button = new Button(context);
        button.setText("Cleanup");
        button.setTextSize(13f);
        button.setContentDescription(
                "Messages cleanup: one-time codes, spam, "
                        + "subscriptions");
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    context.startActivity(new Intent(
                            context, CleanupActivity.class));
                } catch (Throwable ignored) {
                }
            }
        });
        bar.addView(button);
        } catch (Throwable ignored) {
            // A missing Cleanup button must not crash
            // the messages view (3.153 hardening).
        }
    }
}
