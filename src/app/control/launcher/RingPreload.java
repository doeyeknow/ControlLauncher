/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

public final class RingPreload {
    private static final long WARM_INTERVAL_MS = 60000;
    private static volatile Runnable contactsListener;
    private static final AtomicBoolean WARMING = new AtomicBoolean(false);
    private static volatile long lastWarmMs = 0;
    private static volatile List<SystemContacts.Contact> contactsCache = new ArrayList();
    private static volatile String contactsSig = "";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private RingPreload() {
    }

    public static void setContactsListener(Runnable runnable) {
        contactsListener = runnable;
    }

    public static void warm(Context context) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (jCurrentTimeMillis - lastWarmMs >= 60000 && WARMING.compareAndSet(false, true)) {
            lastWarmMs = jCurrentTimeMillis;
            final Context applicationContext = context.getApplicationContext();
            new Thread(new Runnable() { // from class: app.control.launcher.RingPreload$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    RingPreload.lambda$warm$0(applicationContext);
                }
            }, "ring-preload").start();
        }
    }

    static /* synthetic */ void lambda$warm$0(Context context) {
        try {
            InstalledApps.preload(context);
            InstalledApps.refreshIcons(context);
            cacheContacts(context);
        } catch (Exception e) {
        } finally {
            WARMING.set(false);
        }
    }

    public static void forceRefresh(Context context, Runnable runnable) {
        lastWarmMs = 0L;
        refreshAsync(context, runnable);
    }

    public static List<SystemContacts.Contact> contacts(Context context) {
        List<SystemContacts.Contact> list = contactsCache;
        if (list != null && !list.isEmpty()) {
            return new ArrayList(list);
        }
        refreshAsync(context, null);
        return profileOnly(context);
    }

    private static List<SystemContacts.Contact> profileOnly(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            List<JSONObject> listContactList = Profile.contactList(context);
            for (int i = 0; i < listContactList.size(); i++) {
                JSONObject jSONObject = listContactList.get(i);
                if (jSONObject != null) {
                    arrayList.add(new SystemContacts.Contact(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), jSONObject.optString("phone", ""), null, null, i, "profile"));
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static void refreshAsync(Context context, final Runnable runnable) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.RingPreload$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                RingPreload.lambda$refreshAsync$1(applicationContext, runnable);
            }
        }, "ring-contacts-refresh").start();
    }

    static /* synthetic */ void lambda$refreshAsync$1(Context context, Runnable runnable) {
        try {
            List<SystemContacts.Contact> listLoad = SystemContacts.load(context);
            String strSignature = signature(listLoad);
            if (!strSignature.equals(contactsSig)) {
                contactsCache = listLoad;
                contactsSig = strSignature;
                warmPhotos(context, listLoad);
                if (runnable != null) {
                    MAIN.post(runnable);
                }
                Runnable runnable2 = contactsListener;
                if (runnable2 != null) {
                    MAIN.post(runnable2);
                }
            }
        } catch (Exception e) {
        }
    }

    private static void cacheContacts(Context context) {
        List<SystemContacts.Contact> listLoad = SystemContacts.load(context);
        contactsCache = listLoad;
        contactsSig = signature(listLoad);
        warmPhotos(context, listLoad);
    }

    private static void warmPhotos(Context context, List<SystemContacts.Contact> list) {
        try {
            for (SystemContacts.Contact contact : list) {
                if (contact.photoUri != null && !contact.photoUri.isEmpty()) {
                    SystemContacts.warmPhoto(context, contact.photoUri);
                }
            }
        } catch (Exception e) {
        }
    }

    private static String signature(List<SystemContacts.Contact> list) {
        StringBuilder sb = new StringBuilder();
        for (SystemContacts.Contact contact : list) {
            sb.append(contact.name).append('|').append(contact.phone).append('|').append(contact.lookupUri == null ? "" : contact.lookupUri).append('|').append(contact.profileIndex).append(';');
        }
        return sb.toString();
    }

    public static SystemContacts.Contact contactForAction(RingItems.Action action) {
        List<SystemContacts.Contact> list;
        if (action == null || (list = contactsCache) == null) {
            return null;
        }
        if (action.kind == 12) {
            for (SystemContacts.Contact contact : list) {
                if (contact.profileIndex == action.number && action.number >= 0) {
                    return contact;
                }
            }
        } else {
            if (action.kind != 13 || action.text == null) {
                return null;
            }
            for (SystemContacts.Contact contact2 : list) {
                if (action.text.equals(contact2.lookupUri)) {
                    return contact2;
                }
            }
        }
        return null;
    }

    /** Marker: contacts-initials-3.332 */
    public static String contactsInitials332Marker() {
        return "contacts-initials-3.332 wireframe-clean-3.333 tilt-continuous-3.333 tilt-override-3.333 decompiler-stays-open-3.333 decompiler-eof-sign-3.333 no-ghost-icon-3.332";
    }

    /** Pure: contact initials, first + last
     *  name token, uppercase; single token one
     *  letter; digit-led names keep two
     *  alphanumerics; empty -> "?". */
    public static String initialsOf(String name) {
        if (name == null) return "?";
        String[] parts = name.trim().split("\\s+");
        String first = null;
        String last = null;
        for (String part : parts) {
            for (int i = 0; i < part.length(); i++) {
                char c = part.charAt(i);
                if (Character.isLetter(c)) {
                    if (first == null) first = String.valueOf(Character.toUpperCase(c));
                    last = String.valueOf(Character.toUpperCase(c));
                    break;
                }
            }
        }
        if (first == null) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < name.length() && sb.length() < 2; i++) {
                char c = name.charAt(i);
                if (Character.isLetterOrDigit(c)) sb.append(Character.toUpperCase(c));
            }
            return sb.length() == 0 ? "?" : sb.toString();
        }
        // last = first letter of last token with a letter
        String lastInit = first;
        for (int p = parts.length - 1; p >= 0; p--) {
            boolean found = false;
            for (int i = 0; i < parts[p].length(); i++) {
                char c = parts[p].charAt(i);
                if (Character.isLetter(c)) {
                    lastInit = String.valueOf(Character.toUpperCase(c));
                    found = true;
                    break;
                }
            }
            if (found) break;
        }
        return first.equals(lastInit) && parts.length < 2 ? first : first + lastInit;
    }

    public static List<RingItems.Item> contactsItems(Context context) {
        RingItems.Action actionOpenContact;
        List<SystemContacts.Contact> listContacts = contacts(context);
        ArrayList arrayList = new ArrayList();
        int i = 35;
        arrayList.add(RingItems.Item.glyph("Add contact", 35, RingItems.Action.openContact(-1)));
        if (!SystemContacts.hasPermission(context)) {
            if (SystemContacts.declined(context)) {
                i = 10;
                arrayList.add(RingItems.Item.glyph("Phone contacts need permission", 10, RingItems.Action.openIntent(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + context.getPackageName())))));
            } else {
                i = 10;
                arrayList.add(RingItems.Item.glyph("Allow phone contacts", 10, RingItems.Action.requestContactsPermission()));
            }
        }
        final Context applicationContext = context.getApplicationContext();
        for (SystemContacts.Contact contact : listContacts) {
            String str = contact.name;
            final String str2 = contact.photoUri;
            if (contact.profileIndex >= 0) {
                actionOpenContact = RingItems.Action.openContact(contact.profileIndex);
            } else if (contact.lookupUri != null) {
                actionOpenContact = RingItems.Action.openSystemContact(contact.lookupUri);
            } else {
                continue; // M3 parity: smali skips no-profile/no-lookup contact
            }
            // 3.332: photo if present, else the
            // contact's initials as the icon --
            // never a shared glyph / blank disc.
            if (str2 != null && !str2.isEmpty() && SystemContacts.photoDrawable(applicationContext, str2) != null) {
                arrayList.add(RingItems.Item.contact(str, initialsOf(str), new RingItems.Item.IconSource() {
                    @Override
                    public final Drawable get() {
                        return SystemContacts.photoDrawable(applicationContext, str2);
                    }
                }, actionOpenContact));
            } else {
                arrayList.add(RingItems.Item.contact(str, initialsOf(str), null, actionOpenContact));
            }
        }
        return arrayList;
    }
}
