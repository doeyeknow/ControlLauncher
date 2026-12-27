/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.FrameLayout;

public class ChatActivity extends ThemedActivity {
    public static final String EXTRA_HEARD_TEXT = "control.chat_heard_text";
    private ChatPage chatPage;
    private boolean intentApplied;

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) ChatActivity.class));
    }

    public static void openFloating(Context context, String str) {
        Intent intent = new Intent(context, (Class<?>) ChatActivity.class);
        if (str != null) {
            intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID, str);
        }
        InstalledApps.startFloatingWindow(context, intent);
    }

    public static void openFloating(Context context, Intent intent) {
        InstalledApps.startFloatingWindow(context, intent);
    }

    public static boolean isChatIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !ChatActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Ui.BG);
        this.chatPage = new ChatPage(this);
        frameLayout.addView(this.chatPage, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.chatPage.onPageShown();
        if (!this.intentApplied) {
            this.intentApplied = true;
            applyIntent(getIntent());
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.chatPage.onPageHidden();
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.chatPage.onPageDestroy();
        super.onDestroy();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        this.intentApplied = false;
        if (this.chatPage != null) {
            applyIntent(intent);
        }
        this.intentApplied = true;
    }

    private void applyIntent(Intent intent) {
        if (intent == null || this.chatPage == null) {
            return;
        }
        String stringExtra = intent.getStringExtra(EXTRA_HEARD_TEXT);
        if (stringExtra != null && !stringExtra.isEmpty()) {
            this.chatPage.handleHeardText(stringExtra);
        }
        if (intent.hasExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID)) {
            String stringExtra2 = intent.getStringExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID);
            if (intent.hasExtra(MainActivity.EXTRA_CHAT_CHANNEL_KEY)) {
                this.chatPage.openConversation(stringExtra2, intent.getStringExtra(MainActivity.EXTRA_CHAT_CHANNEL_KEY), intent.getStringExtra(MainActivity.EXTRA_CHAT_NAME), intent.getStringExtra(MainActivity.EXTRA_CHAT_PEER));
            } else {
                this.chatPage.openConvoById(stringExtra2);
            }
        }
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        super.onActivityResult(i, i2, intent);
        if (i == 7300 && i2 == -1 && intent != null) {
            this.chatPage.handleHeardText(intent.getStringExtra(AudioKeyListenActivity.RESULT_TEXT));
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.chatPage == null || !this.chatPage.onBackPressed()) {
            super.onBackPressed();
        }
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }
}
