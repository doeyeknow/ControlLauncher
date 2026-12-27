/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class LockActivity extends ThemedActivity {
    private static final long LOCKED_SLEEP_MS = 10000;
    private final Handler lockHandler = new Handler(Looper.getMainLooper());
    private final Runnable lockedSleep = new Runnable() { // from class: app.control.launcher.LockActivity$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            LockActivity.this.lambda$new$1();
        }
    };

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1() {
        if (isFinishing()) {
            return;
        }
        new Thread(new Runnable() { // from class: app.control.launcher.LockActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                LockActivity.this.lambda$new$0();
            }
        }, "lock-sleep").start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0() {
        boolean z = false;
        try {
            ShellBridgeClient.Response responseInputKey = ShellBridgeClient.inputKey(this, 223);
            if (responseInputKey != null && responseInputKey.ok) {
                z = true;
            }
        } catch (Exception e) {
        }
        if (!z) {
            OwnLog.log(this, "Control lock", "Bridge sleep unavailable; admin lock not used (PIN-only unlock)");
        }
    }

    private void armLockedSleep() {
        this.lockHandler.removeCallbacks(this.lockedSleep);
        this.lockHandler.postDelayed(this.lockedSleep, 10000L);
    }

    @Override // android.app.Activity
    public void onUserInteraction() {
        super.onUserInteraction();
        armLockedSleep();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.lockHandler.removeCallbacks(this.lockedSleep);
        super.onDestroy();
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (!Prefs.get(this).getBoolean(Prefs.KEY_APP_LOCKED, false)) {
            finish();
            return;
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 24.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 48.0f), iDp, Ui.dp(this, 24.0f));
        setContentView(linearLayoutColumn);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Control is locked"));
        linearLayoutColumn.addView(Ui.body(this, "This lock was set by an authenticated text command. Enter the same command secret to unlock this phone's Control screens."));
        final EditText editTextInput = Ui.input(this, "Command secret");
        editTextInput.setInputType(129);
        linearLayoutColumn.addView(editTextInput, Ui.wrap(0, 18, 0, 0, this));
        Button button = Ui.button(this, "Unlock", true);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.LockActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                LockActivity.this.lambda$onCreate$2(editTextInput, view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 12, 0, 0, this));
        armLockedSleep();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(EditText editText, View view) {
        if (Profile.smsSecretMatches(this, editText.getText().toString().trim())) {
            Prefs.get(this).edit().putBoolean(Prefs.KEY_APP_LOCKED, false).apply();
            OwnLog.log(this, "Text control", "Control unlocked in the app");
            finish();
            return;
        }
        Toast.makeText(this, "That secret doesn't match.", 0).show();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
    }
}
