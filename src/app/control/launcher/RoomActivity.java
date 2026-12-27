/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.os.Bundle;

public class RoomActivity extends ThemedActivity {
    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Intent intent = new Intent(this, (Class<?>) ChatActivity.class);
        Intent intent2 = getIntent();
        if (intent2 != null) {
            copy(intent2, intent, "channelId", MainActivity.EXTRA_CHAT_CHANNEL_ID);
            copy(intent2, intent, "channelKey", MainActivity.EXTRA_CHAT_CHANNEL_KEY);
            copy(intent2, intent, FinderChrome.SORT_NAME, MainActivity.EXTRA_CHAT_NAME);
            copy(intent2, intent, "peerPub", MainActivity.EXTRA_CHAT_PEER);
        }
        ChatActivity.openFloating(this, intent);
        finish();
    }

    private static void copy(Intent intent, Intent intent2, String str, String str2) {
        String stringExtra = intent.getStringExtra(str);
        if (stringExtra != null) {
            intent2.putExtra(str2, stringExtra);
        }
    }
}
