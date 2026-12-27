/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Environment;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class RingItems {
    public static final int APPS_ALL = 2;
    public static final int APPS_CHOICE = 0;
    public static final int APPS_OPEN = 1;

    public interface Source {
        List<Item> appsItemsFor(int i);

        String emptyHint(int i);

        List<Item> itemsFor(int i);

        void onLeafAction(Action action);
    }

    private RingItems() {
    }

    public static List<Item> filesItems(Context context) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(Item.glyph("Files", 17, Action.openIntent(filesIntent(context, null))));
        File externalStoragePublicDirectory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        arrayList.add(Item.glyph("Downloads", 29, Action.openIntent(filesIntent(context, externalStoragePublicDirectory.getAbsolutePath()))));
        arrayList.add(Item.glyph("Torrents", 7, Action.openIntent(filesIntent(context, new File(externalStoragePublicDirectory, "Control Torrents").getAbsolutePath()))));
        File externalStorageDirectory = Environment.getExternalStorageDirectory();
        if (externalStorageDirectory != null) {
            arrayList.add(Item.glyph("Shared storage", 23, Action.openIntent(filesIntent(context, externalStorageDirectory.getAbsolutePath()))));
        }
        arrayList.add(Item.glyph("Device root", 28, Action.openIntent(filesIntent(context, SharePayload.PAGE_PATH))));
        return arrayList;
    }

    private static Intent filesIntent(Context context, String str) {
        Intent intent = new Intent(context, (Class<?>) FileManagerActivity.class);
        if (str != null) {
            intent.putExtra(FileManagerActivity.EXTRA_PATH, str);
        }
        return intent;
    }

    public static final class Item {
        public final Action action;
        public int closeTaskId = -1;
        public String detail;
        public boolean divider;
        public final int glyph;
        private final Drawable icon;
        private boolean iconResolved;
        public final String label;
        private final IconSource lazyIcon;
        public boolean lockBadge;
        // 3.332: contact initials icon (photo
        // wins when resolveIcon() != null).
        public String initials;
        public String lockKey;
        public final int numberColor;
        public final String numberText;
        private Drawable resolvedIcon;

        public interface IconSource {
            Drawable get();
        }

        private Item(String str, int i, Drawable drawable, IconSource iconSource, String str2, int i2, Action action) {
            this.label = str;
            this.glyph = i;
            this.icon = drawable;
            this.lazyIcon = iconSource;
            this.numberText = str2;
            this.numberColor = i2;
            this.action = action;
        }

        public Drawable resolveIcon() {
            if (this.icon != null) {
                return this.icon;
            }
            if (this.lazyIcon == null) {
                return null;
            }
            if (!this.iconResolved) {
                this.iconResolved = true;
                try {
                    this.resolvedIcon = this.lazyIcon.get();
                } catch (Exception e) {
                    this.resolvedIcon = null;
                }
            }
            return this.resolvedIcon;
        }

        public static Item glyph(String str, int i, Action action) {
            return new Item(str, i, null, null, null, 0, action);
        }

        public static Item app(String str, Drawable drawable, Action action) {
            return new Item(str, -1, drawable, null, null, 0, action);
        }

        public static Item appLazy(String str, IconSource iconSource, Action action) {
            return new Item(str, -1, null, iconSource, null, 0, action);
        }

        public static Item contact(String str, String initials, IconSource iconSource, Action action) {
            Item item = new Item(str, -1, null, iconSource, null, 0, action);
            item.initials = initials;
            return item;
        }

        public static Item number(String str, String str2, int i, Action action) {
            return new Item(str, -1, null, null, str2, i, action);
        }
    }

    public static final class Action {
        public static final int CLOSE_ALL_APPS = 11;
        public static final int CLOSE_APP = 18;
        public static final int CONTACT_SUBMENU = 19;
        public static final int GO_HOME = 8;
        public static final int HOME_ROLE = 5;
        public static final int LAUNCH_APP = 0;
        public static final int NOTIF_SETTINGS = 6;
        public static final int OPEN_CAMERA = 7;
        public static final int OPEN_CONTACT = 12;
        public static final int OPEN_CONVO = 4;
        public static final int OPEN_INTENT = 1;
        public static final int OPEN_SYSTEM_CONTACT = 13;
        public static final int OPEN_URL = 3;
        public static final int REQUEST_CONTACTS_PERMISSION = 14;
        public static final int RUNNABLE = 17;
        public static final int SHOW_ALL_APPS = 10;
        public static final int SHOW_MESSAGES_PANEL = 15;
        public static final int SHOW_OPEN_APPS = 9;
        public static final int TOGGLE_LOCK_APP = 16;
        public static final int TUNE_CHANNEL = 2;
        public final SystemContacts.Contact contact;
        public final Intent intent;
        public final int kind;
        public final int number;
        public final Runnable runnable;
        public final String text;

        private Action(int i, String str, int i2, Intent intent) {
            this(i, str, i2, intent, null, null);
        }

        private Action(int i, String str, int i2, Intent intent, Runnable runnable) {
            this(i, str, i2, intent, runnable, null);
        }

        private Action(int i, String str, int i2, Intent intent, Runnable runnable, SystemContacts.Contact contact) {
            this.kind = i;
            this.text = str;
            this.number = i2;
            this.intent = intent;
            this.runnable = runnable;
            this.contact = contact;
        }

        public static Action contactSubmenu(SystemContacts.Contact contact) {
            return new Action(19, null, 0, null, null, contact);
        }

        public static Action runnable(Runnable runnable) {
            return new Action(17, null, 0, null, runnable);
        }

        public static Action launchApp(String str) {
            return new Action(0, str, 0, null);
        }

        public static Action openIntent(Intent intent) {
            return new Action(1, null, 0, intent);
        }

        public static Action tuneChannel(int i) {
            return new Action(2, null, i, null);
        }

        public static Action openUrl(String str) {
            return new Action(3, str, 0, null);
        }

        public static Action openConvo(String str) {
            return new Action(4, str, 0, null);
        }

        public static Action homeRole() {
            return new Action(5, null, 0, null);
        }

        public static Action notifSettings() {
            return new Action(6, null, 0, null);
        }

        public static Action showOpenApps() {
            return new Action(9, null, 0, null);
        }

        public static Action showAllApps() {
            return new Action(10, null, 0, null);
        }

        public static Action closeAllApps() {
            return new Action(11, null, 0, null);
        }

        public static Action goHome() {
            return new Action(8, null, 0, null);
        }

        public static Action openCamera(String str) {
            return new Action(7, str, 0, null);
        }

        public static Action openContact(int i) {
            return new Action(12, null, i, null);
        }

        public static Action openSystemContact(String str) {
            return new Action(13, str, -1, null);
        }

        public static Action requestContactsPermission() {
            return new Action(14, null, 0, null);
        }

        public static Action toggleLockApp(String str) {
            return new Action(16, str, 0, null);
        }

        public static Action closeApp(String str) {
            return new Action(18, str, 0, null);
        }

        public static Action showMessagesPanel() {
            return new Action(15, null, 0, null);
        }
    }
}
