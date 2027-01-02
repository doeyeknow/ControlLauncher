/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.FrameLayout;

public class MessagesActivity extends ThemedActivity {
    public static final String EXTRA_COMPOSE_BODY = "composeBody";
    public static final String EXTRA_COMPOSE_NAME = "composeName";
    public static final String EXTRA_COMPOSE_RECIPIENT = "composeRecipient";
    public static final String EXTRA_STACK = "stackView";
    private MessagesPage messagesPage;
    private String[] pendingCompose;

    public static void openFloating(Context context) {
        // 3.348: Messages page entry uses the
        // configured Messages page view.
        MessagesViews348.openPage(context, null);
    }

    /* JADX WARN: Unreachable blocks removed: 5, instructions: 9 */
    public static void openFloating(Context context, Intent intent) {
        if (intent != null && intent.getBooleanExtra(EXTRA_STACK, false)) {
            // 3.374: stack lives in ring activity.
            MessageRingActivity.openStack374(
                    context, intent);
        } else {
            MessagesViews348.openPage(context, intent);
        }
    }

    public static void openCompose(Context context, String str, String str2) {
        Intent intent = FinderMessagesActivity.intent(context);
        if (str == null) {
            str = "";
        }
        intent.putExtra(EXTRA_COMPOSE_RECIPIENT, str);
        if (str2 == null) {
            str2 = "";
        }
        intent.putExtra(EXTRA_COMPOSE_NAME, str2);
        InstalledApps.startFloatingWindow(context, intent);
    }

    public static boolean isMessagesIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !MessagesActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    /* JADX WARN: Unreachable blocks removed: 2, instructions: 12 */
    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        if (!getIntent().getBooleanExtra(EXTRA_STACK, false)) {
            MessagesViews348.openPage(this, getIntent());
            finish();
            return;
        }
        // 3.374 (Tim): no dark floating stack
        // window -- hand off to ring activity
        // (transparent, no background/chrome).
        MessageRingActivity.openStack374(
                this, getIntent());
        finish();
        if (true) return;
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Ui.BG);
        this.messagesPage = new MessagesPage(this);
        this.messagesPage.setCloseListener(new MessagesPage.CloseListener() { // from class: app.control.launcher.MessagesActivity$$ExternalSyntheticLambda0
            @Override // app.control.launcher.MessagesPage.CloseListener
            public final void onRequestClose() {
                MessagesActivity.this.lambda$onCreate$0();
            }
        });
        frameLayout.addView(this.messagesPage, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
        this.pendingCompose = parseCompose(getIntent());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0() {
        finish();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String[] compose = parseCompose(intent);
        if (compose != null && this.messagesPage != null) {
            this.messagesPage.openCompose(compose[0], compose[1], compose[2]);
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (this.messagesPage == null) {
            return;
        }
        this.messagesPage.onPageShown();
        if (this.pendingCompose != null) {
            String[] strArr = this.pendingCompose;
            this.pendingCompose = null;
            this.messagesPage.openCompose(strArr[0], strArr[1], strArr[2]);
        }
    }

    static String[] parseCompose(Intent intent) {
        String str;
        String str2;
        if (intent == null) {
            return null;
        }
        if (intent.hasExtra(EXTRA_COMPOSE_RECIPIENT) || intent.hasExtra(EXTRA_COMPOSE_NAME)) {
            return new String[]{str(intent.getStringExtra(EXTRA_COMPOSE_RECIPIENT)), str(intent.getStringExtra(EXTRA_COMPOSE_NAME)), str(intent.getStringExtra(EXTRA_COMPOSE_BODY))};
        }
        Uri data = intent.getData();
        String scheme = data == null ? null : data.getScheme();
        boolean z = true;
        boolean z2 = "sms".equals(scheme) || "smsto".equals(scheme) || "mms".equals(scheme) || "mmsto".equals(scheme);
        String action = intent.getAction();
        if (!"android.intent.action.SENDTO".equals(action) && !"android.intent.action.VIEW".equals(action) && !"android.intent.action.SEND".equals(action)) {
            z = false;
        }
        if (!z2 || !z) {
            return null;
        }
        String schemeSpecificPart = data.getSchemeSpecificPart();
        if (schemeSpecificPart == null) {
            str = "";
        } else {
            int iIndexOf = schemeSpecificPart.indexOf(63);
            if (iIndexOf >= 0) {
                schemeSpecificPart = schemeSpecificPart.substring(0, iIndexOf);
            }
            str = Uri.decode(schemeSpecificPart).trim();
        }
        if (str.isEmpty()) {
            str = str(intent.getStringExtra("address"));
        }
        try {
            str2 = data.getQueryParameter(SceneStats.EL_BODY);
            if (str2 == null) {
                str2 = "";
            }
        } catch (Exception e) {
            str2 = "";
        }
        if (str2.isEmpty()) {
            str2 = str(intent.getStringExtra("sms_body"));
        }
        if (str2.isEmpty()) {
            str2 = str(intent.getStringExtra(SceneStats.EL_BODY));
        }
        if (str2.isEmpty()) {
            str2 = str(intent.getStringExtra("android.intent.extra.TEXT"));
        }
        return new String[]{str, "", str2};
    }

    private static String str(String str) {
        return str == null ? "" : str;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        if (this.messagesPage != null) {
            this.messagesPage.onPageHidden();
        }
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.messagesPage != null) {
            this.messagesPage.onPageDestroy();
        }
        super.onDestroy();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.messagesPage == null || !this.messagesPage.onBackPressed()) {
            super.onBackPressed();
        }
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }
}
