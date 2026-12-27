/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.DialogInterface;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;

public final class EncodedMessageDialog {
    private EncodedMessageDialog() {
    }

    public static void show(Context context, String str, int i, boolean z, String str2, String str3, String str4) {
        StringBuilder sb = new StringBuilder();
        if (str4 != null && !str4.isEmpty()) {
            sb.append("Relayed by ").append(str4).append("\n\n");
        }
        if (str == null) {
            sb.append("The coded form was not recorded for this message.");
        } else if (str2 != null) {
            sb.append("This message did not decode:\n").append(str2).append("\n\n").append("Received as:\n").append(str);
        } else if (!z) {
            StringBuilder sbAppend = sb.append("Sent plain.\n\n");
            if (str3 == null) {
                str3 = "";
            }
            sbAppend.append(str3);
        } else {
            String strWireDisplayForm = WordDict.wireDisplayForm(str);
            if (strWireDisplayForm == null) {
                strWireDisplayForm = str;
            }
            sb.append(strWireDisplayForm);
            sb.append("\n\nSent as ").append(str.getBytes(StandardCharsets.UTF_8).length).append(" bytes");
            if (i >= 0) {
                sb.append(", was ").append(i).append(" bytes");
            }
        }
        TextView textView = new TextView(context);
        textView.setText(sb.toString());
        textView.setTextSize(16.0f);
        textView.setPadding(48, 32, 48, 16);
        textView.setTextIsSelectable(true);
        Ui.dialogBuilder(context).setTitle("Encoded message").setView(textView).setPositiveButton("Close", (DialogInterface.OnClickListener) null).show();
    }
}
