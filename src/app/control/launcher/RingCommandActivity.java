/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class RingCommandActivity extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        getWindow().addFlags(2621568);
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(1);
        linearLayout.setGravity(17);
        linearLayout.setBackgroundColor(Ui.BG);
        int iDp = Ui.dp(this, 32.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        TextView textView = new TextView(this);
        textView.setText("Control is ringing this phone");
        textView.setTextColor(Ui.TEXT);
        textView.setTextSize(28.0f);
        textView.setGravity(17);
        linearLayout.addView(textView);
        TextView textViewBody = Ui.body(this, "A remote RING command was received. It stops on its own after 60 seconds, or tap Stop.");
        textViewBody.setGravity(17);
        linearLayout.addView(textViewBody, Ui.wrap(0, 16, 0, 24, this));
        Button button = Ui.button(this, "Stop ringing", true);
        button.setTextSize(22.0f);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.RingCommandActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                RingCommandActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayout.addView(button);
        setContentView(linearLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        NotificationCommands.stopRing(this, true);
        finish();
    }
}
