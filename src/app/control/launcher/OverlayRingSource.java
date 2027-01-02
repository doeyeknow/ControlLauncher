/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

public final class OverlayRingSource implements RingItems.Source {

    /* JADX INFO: renamed from: app, reason: collision with root package name */
    private final Context f12app;
    private Runnable leafChosen;

    private List settingsRingItems() {
        return SettingsRing.categoryItems();
    }

    public OverlayRingSource(Context context) {
        this.f12app = context.getApplicationContext();
    }

    @Override // app.control.launcher.RingItems.Source
    public List<RingItems.Item> itemsFor(int i) {
        switch (i) {
            case 0:
                return homeRingItems();
            case 1:
                return browserRingItems();
            case 2:
                return walkieRingItems();
            case 3:
                return openAppRingItems();
            case 4:
                return activityRingItems();
            case 5:
                return connectionsRingItems();
            case 6:
                return settingsRingItems();
            case 7:
                return walletRingItems();
            case 8:
                return RingItems.filesItems(this.f12app);
            case 9:
                return new ArrayList();
            case 10:
                return contactsRingItems();
            case 11:
            default:
                return new ArrayList();
            case 12:
                return chatRingItems();
            case 13:
                return camerasRingItems();
        }
    }

    @Override // app.control.launcher.RingItems.Source
    public List<RingItems.Item> appsItemsFor(int i) {
        if (i == 1) {
            return openAppRingItems();
        }
        return i == 2 ? appRingItems() : openAppRingItems();
    }

    @Override // app.control.launcher.RingItems.Source
    public String emptyHint(int i) {
        switch (i) {
            case 0:
                return "No favorites yet — pick them in Settings → Home screen → Choose favorites";
            case 1:
                return "No bookmarks yet";
            case 3:
                return "No open apps found — usage access may be off";
            case 7:
                return "No cards saved yet — add one in the wallet";
            case 10:
                return "No contacts yet — add one in Contacts";
            case 12:
                return "No conversations yet — exchange contact cards or start a chat";
            case 13:
                return "No cameras yet — scan or add one on the Cameras page";
            default:
                return "";
        }
    }

    public void setLeafChosenListener(Runnable runnable) {
        this.leafChosen = runnable;
    }

    @Override // app.control.launcher.RingItems.Source
    public void onLeafAction(RingItems.Action action) {
        if (action != null && action.kind == 15) {
            if (this.leafChosen != null) {
                this.leafChosen.run();
            }
            MessagesViews348.openRingIcon(this.f12app, null);
        } else {
            if (this.leafChosen != null) {
                this.leafChosen.run();
            }
            performAction(this.f12app, action);
        }
    }

    private List<RingItems.Item> appRingItems() {
        RingPreload.warm(this.f12app);
        ArrayList arrayList = new ArrayList();
        for (InstalledApps.Entry entry : InstalledApps.all(this.f12app)) {
            final String str = entry.pkg;
            arrayList.add(RingItems.Item.appLazy(entry.label, new RingItems.Item.IconSource() { // from class: app.control.launcher.OverlayRingSource$$ExternalSyntheticLambda0
                @Override // app.control.launcher.RingItems.Item.IconSource
                public final Drawable get() {
                    return OverlayRingSource.this.lambda$appRingItems$0(str);
                }
            }, RingItems.Action.launchApp(str)));
        }
        AppListStore.refreshAsync(this.f12app, null);
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Drawable lambda$appRingItems$0(String str) {
        return InstalledApps.iconFor(this.f12app, str);
    }

    private List<RingItems.Item> openAppRingItems() {
        return OpenApps.ringItems(this.f12app);
    }

    private RingItems.Item settingsLeaf(String str, int i, Class<?> cls) {
        return RingItems.Item.glyph(str, i, RingItems.Action.openIntent(new Intent(this.f12app, cls)));
    }

    private Intent pickerIntent(String str, String str2) {
        Intent intent = new Intent(this.f12app, (Class<?>) AppPickerActivity.class);
        intent.putExtra(AppPickerActivity.EXTRA_KEY, str);
        intent.putExtra("title", str2);
        return intent;
    }

        // M2 reconstruction: dex294 live path only. The smali patch
    // returns PrivateWalkie271.buildItems(...) and the original
    // 1..50 channel loop after it is dead code in 3.294 (verified
    // by dexdump: return-object at 0x0029, loop unreachable), so
    // the loop is omitted, not restored.
    @SuppressWarnings("unchecked")
    private List<RingItems.Item> walkieRingItems() {
        int lastChannel = Prefs.get(this.f12app).getInt("last_channel_number", 1);
        int[][] counts = RelayPresence.channelCounts(this.f12app,
                PresenceStore.live(this.f12app), lastChannel,
                !MessageNotifier.isWalkieChannelVisible(lastChannel));
        return (List<RingItems.Item>) (List<?>) PrivateWalkie271.buildItems(this.f12app, counts);
    }

    private List<RingItems.Item> homeRingItems() {
        Set<String> set = Prefs.getSet(this.f12app, Prefs.KEY_FAVORITES);
        HashMap map = new HashMap();
        for (InstalledApps.Entry entry : InstalledApps.all(this.f12app)) {
            map.put(entry.pkg, entry.label);
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(RingItems.Item.glyph("Home", 0, RingItems.Action.goHome()));
        for (final String str : set) {
            String str2 = (String) map.get(str);
            if (str2 == null) {
                InstalledApps.Entry entryOne = InstalledApps.one(this.f12app, str);
                if (entryOne != null) {
                    str2 = entryOne.label;
                }
            }
            arrayList.add(RingItems.Item.appLazy(str2, new RingItems.Item.IconSource() { // from class: app.control.launcher.OverlayRingSource$$ExternalSyntheticLambda1
                @Override // app.control.launcher.RingItems.Item.IconSource
                public final Drawable get() {
                    return OverlayRingSource.this.lambda$homeRingItems$1(str);
                }
            }, RingItems.Action.launchApp(str)));
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ Drawable lambda$homeRingItems$1(String str) {
        return InstalledApps.iconFor(this.f12app, str);
    }

    private List<RingItems.Item> browserRingItems() {
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayBookmarks = Profile.bookmarks(this.f12app);
        for (int i = 0; i < jSONArrayBookmarks.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBookmarks.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                String strOptString = jSONObjectOptJSONObject.optString("url", "");
                if (!strOptString.isEmpty()) {
                    String strOptString2 = jSONObjectOptJSONObject.optString("title", "Page");
                    arrayList.add(RingItems.Item.glyph(strOptString2.isEmpty() ? "Page" : strOptString2, 1, RingItems.Action.openUrl(strOptString)));
                }
            }
        }
        return arrayList;
    }

    private List<RingItems.Item> contactsRingItems() {
        RingPreload.refreshAsync(this.f12app, null);
        return RingPreload.contactsItems(this.f12app);
    }

    private List<RingItems.Item> chatRingItems() {
        String strChatChannelId;
        String strDmChannelId;
        ArrayList arrayList = new ArrayList();
        for (JSONObject jSONObject : Profile.contactList(this.f12app)) {
            String strOptString = jSONObject.optString("relayKey", "");
            String strOptString2 = jSONObject.optString("dmKey", "");
            if (!strOptString.isEmpty() && !strOptString2.isEmpty() && (strDmChannelId = RelayIds.dmChannelId(strOptString2)) != null) {
                arrayList.add(RingItems.Item.glyph(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), 4, RingItems.Action.openConvo(strDmChannelId)));
            }
        }
        JSONArray jSONArrayChatChannels = Profile.chatChannels(this.f12app);
        for (int i = 0; i < jSONArrayChatChannels.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayChatChannels.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && (strChatChannelId = RelayIds.chatChannelId(jSONObjectOptJSONObject.optString("key", ""))) != null) {
                arrayList.add(RingItems.Item.glyph(jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "Chat"), 4, RingItems.Action.openConvo(strChatChannelId)));
            }
        }
        return arrayList;
    }

    private List<RingItems.Item> activityRingItems() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(RingItems.Item.glyph("Notifications", 9, RingItems.Action.openIntent(roomIntent("notifications"))));
        arrayList.add(RingItems.Item.glyph("Apps", 3, RingItems.Action.openIntent(roomIntent("apps"))));
        arrayList.add(RingItems.Item.glyph("Network", 7, RingItems.Action.openIntent(roomIntent("network"))));
        arrayList.add(RingItems.Item.glyph("This app", 13, RingItems.Action.openIntent(roomIntent("own"))));
        arrayList.add(RingItems.Item.glyph("Deep view", 5, RingItems.Action.openIntent(new Intent(this.f12app, (Class<?>) DeepViewActivity.class))));
        arrayList.add(RingItems.Item.glyph("Governed controls", 6, RingItems.Action.openIntent(new Intent(this.f12app, (Class<?>) DeepControlActivity.class))));
        return arrayList;
    }

    private Intent roomIntent(String str) {
        Intent intent = new Intent(this.f12app, (Class<?>) ControlRoomActivity.class);
        intent.putExtra(ControlRoomActivity.EXTRA_SECTION, str);
        return intent;
    }

    private List<RingItems.Item> connectionsRingItems() {
        String[] strArr = {"Wi-Fi", "Bluetooth", "Cellular", "Airplane mode", "NFC", "Location", "VPN & filter"};
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < 7; i++) {
            String str = strArr[i];
            Intent intent = new Intent(this.f12app, (Class<?>) ConnectionsActivity.class);
            intent.putExtra(ConnectionsActivity.EXTRA_SECTION, str);
            arrayList.add(RingItems.Item.glyph(str, RingZoom.connectionGlyph287(i), RingItems.Action.openIntent(intent)));
        }
        return arrayList;
    }

    private List<RingItems.Item> walletRingItems() {
        ArrayList arrayList = new ArrayList();
        try {
            for (WalletStore.Card card : WalletStore.list(this.f12app)) {
                String str = "";
                String strTrim = card.nickname == null ? "" : card.nickname.trim();
                if (strTrim.isEmpty()) {
                    strTrim = card.network == null ? "Card" : card.network;
                    if (card.last4 != null) {
                        str = card.last4;
                    }
                    if (!str.isEmpty()) {
                        strTrim = strTrim + " ••" + str;
                    }
                }
                arrayList.add(RingItems.Item.glyph(strTrim, 14, RingItems.Action.openIntent(new Intent(this.f12app, (Class<?>) WalletActivity.class))));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private List<RingItems.Item> camerasRingItems() {
        ArrayList arrayList = new ArrayList();
        try {
            for (CamRecord camRecord : CamStore.list(this.f12app)) {
                arrayList.add(RingItems.Item.glyph(camRecord.displayName(), 15, RingItems.Action.openCamera(camRecord.id)));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static void openMainDestination(Context context, int i) {
        Context applicationContext = context.getApplicationContext();
        switch (i) {
            case 0:
                openPage(applicationContext, 1);
                break;
            case 1:
                openPage(applicationContext, 0);
                break;
            case 2:
                openPage(applicationContext, -2);
                break;
            case 3:
                Intent intent = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent.putExtra(MainActivity.EXTRA_APPS, true);
                startNewTask(applicationContext, intent);
                break;
            case 4:
                ControlRoomActivity.openFloating(applicationContext);
                break;
            case 5:
                startNewTask(applicationContext, new Intent(applicationContext, (Class<?>) ConnectionsActivity.class));
                break;
            case 6:
                SettingsActivity.openFloating(applicationContext);
                break;
            case 7:
                WalletActivity.openFloating(applicationContext);
                break;
            case 8:
                FileManagerActivity.openFloating(applicationContext, (String) null);
                break;
            case 9:
                MessagesActivity.openFloating(applicationContext);
                break;
            case 10:
                startNewTask(applicationContext, new Intent(applicationContext, (Class<?>) ContactsActivity.class));
                break;
            case 11:
                Intent intent2 = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent2.putExtra(MainActivity.EXTRA_DIALER, true);
                startNewTask(applicationContext, intent2);
                break;
            case 12:
                ChatActivity.openFloating(applicationContext);
                break;
            case 13:
                CameraActivity.openFloating(applicationContext);
                break;
            case 14:
                Intent intent3 = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent3.putExtra(MainActivity.EXTRA_SEARCH, true);
                startNewTask(applicationContext, intent3);
                break;
        }
    }

    private static void openPage(Context context, int i) {
        Intent intent = new Intent(context, (Class<?>) MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_PAGE, i);
        startNewTask(context, intent);
    }

    public static void performAction(Context context, RingItems.Action action) {
        Context applicationContext = context.getApplicationContext();
        switch (action.kind) {
            case 0:
                InstalledApps.launch(applicationContext, action.text);
                break;
            case 1:
                startNewTask(applicationContext, action.intent);
                break;
            case 2:
                Intent intent = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent.putExtra(MainActivity.EXTRA_TUNE_CHANNEL, action.number);
                startNewTask(applicationContext, intent);
                break;
            case 3:
                Intent intent2 = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent2.putExtra(MainActivity.EXTRA_URL, action.text);
                intent2.putExtra(MainActivity.EXTRA_PAGE, 0);
                startNewTask(applicationContext, intent2);
                break;
            case 4:
                openConversation(applicationContext, action.text);
                break;
            case 5:
                Intent intent3 = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent3.putExtra(MainActivity.EXTRA_REQUEST_HOME_ROLE, true);
                startNewTask(applicationContext, intent3);
                break;
            case 6:
                try {
                    startNewTask(applicationContext, new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
                } catch (Exception e) {
                    Toast.makeText(applicationContext, "Open Settings → Notifications → Device and app notifications", 1).show();
                    return;
                }
                break;
            case 7:
                CameraActivity.openFloating(applicationContext, action.text);
                break;
            case 8:
                openPage(applicationContext, 1);
                break;
            case 11:
                OpenApps.closeAll(applicationContext);
                openPage(applicationContext, 1);
                break;
            case 12:
                Intent intent4 = new Intent(applicationContext, (Class<?>) ContactEditActivity.class);
                intent4.putExtra("index", action.number);
                startNewTask(applicationContext, intent4);
                break;
            case 13:
                if (action.text != null && !action.text.isEmpty()) {
                    try {
                        startNewTask(applicationContext, new Intent("android.intent.action.VIEW", Uri.parse(action.text)));
                    } catch (Exception e2) {
                        return;
                    }
                    break;
                }
                break;
            case 14:
                Intent intent5 = new Intent(applicationContext, (Class<?>) MainActivity.class);
                intent5.putExtra(MainActivity.EXTRA_REQUEST_CONTACTS, true);
                startNewTask(applicationContext, intent5);
                break;
        }
    }

    private static void openConversation(Context context, String str) {
        for (JSONObject jSONObject : Profile.contactList(context)) {
            String strOptString = jSONObject.optString("relayKey", "");
            String strOptString2 = jSONObject.optString("dmKey", "");
            if (!strOptString.isEmpty() && !strOptString2.isEmpty() && str.equals(RelayIds.dmChannelId(strOptString2))) {
                Intent intent = new Intent(context, (Class<?>) ChatActivity.class);
                intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID, str);
                intent.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_KEY, strOptString2);
                intent.putExtra(MainActivity.EXTRA_CHAT_NAME, jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"));
                intent.putExtra(MainActivity.EXTRA_CHAT_PEER, strOptString);
                ChatActivity.openFloating(context, intent);
                return;
            }
        }
        JSONArray jSONArrayChatChannels = Profile.chatChannels(context);
        for (int i = 0; i < jSONArrayChatChannels.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayChatChannels.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                String strOptString3 = jSONObjectOptJSONObject.optString("key", "");
                if (str.equals(RelayIds.chatChannelId(strOptString3))) {
                    Intent intent2 = new Intent(context, (Class<?>) ChatActivity.class);
                    intent2.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_ID, str);
                    intent2.putExtra(MainActivity.EXTRA_CHAT_CHANNEL_KEY, strOptString3);
                    intent2.putExtra(MainActivity.EXTRA_CHAT_NAME, jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "Chat"));
                    intent2.putExtra(MainActivity.EXTRA_CHAT_PEER, "");
                    ChatActivity.openFloating(context, intent2);
                    return;
                }
            }
        }
        ChatActivity.openFloating(context);
    }

    private static void startNewTask(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        if (DisplayLockActivity.isDisplayLockIntent(intent)) {
            DisplayLockActivity.openFullscreen(context);
            return;
        }
        if (SettingsAdminActivity.isSettingsAdminIntent(intent)) {
            SettingsAdminActivity.openFullscreen(context);
            return;
        }
        if (AppInspectorActivity.isInspectorIntent(intent)) {
            AppInspectorActivity.openFloating(context, intent);
            return;
        }
        if (FileManagerActivity.isFileManagerIntent(intent)) {
            FileManagerActivity.openFloating(context, intent);
            return;
        }
        if (SettingsActivity.isSettingsIntent(intent)) {
            SettingsActivity.openFloating(context);
            return;
        }
        if (ChatActivity.isChatIntent(intent)) {
            ChatActivity.openFloating(context, intent);
            return;
        }
        if (MessagesActivity.isMessagesIntent(intent)) {
            MessagesActivity.openFloating(context, intent);
            return;
        }
        if (CameraActivity.isCameraIntent(intent)) {
            CameraActivity.openFloating(context, intent.getStringExtra(MainActivity.EXTRA_CAMERA_ID));
            return;
        }
        if (WalletActivity.isWalletIntent(intent)) {
            WalletActivity.openFloating(context);
        } else {
            if (ControlRoomActivity.isControlRoomIntent(intent)) {
                ControlRoomActivity.openFloating(context, intent);
                return;
            }
            try {
                intent.addFlags(268435456);
                InspectorGuard.startSafely(context, intent, "Menu action");
            } catch (Exception e) {
            }
        }
    }
}
