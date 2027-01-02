/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import org.json.JSONObject;

public final class ContactSubmenu {

    public interface ContactSource {
        SystemContacts.Contact get();
    }

    private ContactSubmenu() {
    }

    public static final class Entry {
        public final RingItems.Action action;
        public final boolean editContact;
        public final int glyph;
        public final String label;

        Entry(String str, int i, RingItems.Action action) {
            this(str, i, action, false);
        }

        Entry(String str, int i, RingItems.Action action, boolean z) {
            this.label = str;
            this.glyph = i;
            this.action = action;
            this.editContact = z;
        }

        public boolean isInfo() {
            return this.action == null;
        }
    }

    public static String key(SystemContacts.Contact contact) {
        if (contact.lookupUri != null && !contact.lookupUri.isEmpty()) {
            return "s:" + contact.lookupUri;
        }
        return "p:" + contact.profileIndex;
    }

    public static List<Entry> baseEntries(SystemContacts.Contact contact) {
        ArrayList arrayList = new ArrayList();
        Intent intent = new Intent();
        intent.setClassName(ProtectedOverride.OWN_PACKAGE, "app.control.launcher.MessagesActivity");
        intent.putExtra(MessagesActivity.EXTRA_COMPOSE_RECIPIENT, contact.phone == null ? "" : contact.phone);
        intent.putExtra(MessagesActivity.EXTRA_COMPOSE_NAME, contact.name != null ? contact.name : "");
        arrayList.add(new Entry("Message", 18, RingItems.Action.openIntent(intent)));
        if (contact.phone != null && !contact.phone.isEmpty()) {
            arrayList.add(new Entry("Call", 20, RingItems.Action.openIntent(dialIntent(contact.phone))));
        }
        arrayList.add(editEntry(contact));
        if (contact.lookupUri != null && !contact.lookupUri.isEmpty()) {
            arrayList.add(new Entry("View", 19, RingItems.Action.openSystemContact(contact.lookupUri)));
        }
        return arrayList;
    }

    private static Entry editEntry(SystemContacts.Contact contact) {
        RingItems.Action actionOpenIntent;
        if (contact.profileIndex >= 0) {
            actionOpenIntent = RingItems.Action.openContact(contact.profileIndex);
        } else if (contact.lookupUri != null && !contact.lookupUri.isEmpty()) {
            actionOpenIntent = RingItems.Action.openIntent(new Intent("android.intent.action.EDIT", Uri.parse(contact.lookupUri)));
        } else {
            Intent intent = new Intent();
            intent.setClassName(ProtectedOverride.OWN_PACKAGE, "app.control.launcher.ContactEditActivity");
            intent.putExtra("index", -1);
            String strTrim = contact.name == null ? "" : contact.name.trim();
            String strTrim2 = contact.phone != null ? contact.phone.trim() : "";
            if (!strTrim.isEmpty() && !strTrim.equals(strTrim2) && !"Unnamed".equalsIgnoreCase(strTrim)) {
                intent.putExtra("prefillName", strTrim);
            }
            if (!strTrim2.isEmpty()) {
                intent.putExtra("prefillPhone", strTrim2);
            }
            actionOpenIntent = RingItems.Action.openIntent(intent);
        }
        return new Entry("Edit contact", 21, actionOpenIntent, true);
    }

    private static boolean unresolved(SystemContacts.Contact contact) {
        return contact != null && contact.profileIndex < 0 && (contact.lookupUri == null || contact.lookupUri.isEmpty());
    }

    public static List<Entry> entries(SystemContacts.Contact contact, SystemContacts.Details details) {
        String str;
        List<Entry> listBaseEntries = baseEntries(contact);
        if (details == null) {
            return listBaseEntries;
        }
        String strDigitsOf = digitsOf(contact.phone);
        for (SystemContacts.Field field : details.phones) {
            if (!field.value.isEmpty() && (strDigitsOf.isEmpty() || !strDigitsOf.equals(digitsOf(field.value)))) {
                listBaseEntries.add(new Entry("Call · " + field.label, 20, RingItems.Action.openIntent(dialIntent(field.value))));
            }
        }
        String strMobileOrFirst = mobileOrFirst(details, contact.phone);
        if (strMobileOrFirst != null && !strMobileOrFirst.isEmpty()) {
            listBaseEntries.add(new Entry("Text", 4, RingItems.Action.openIntent(composeIntent(strMobileOrFirst, contact.name))));
        }
        HashSet hashSet = new HashSet();
        for (SystemContacts.Field field2 : details.emails) {
            if (!field2.value.isEmpty()) {
                String str2 = details.emails.size() == 1 ? "Email" : "Email · " + field2.label;
                if (!hashSet.add(str2)) {
                    str2 = "Email · " + field2.value;
                }
                listBaseEntries.add(new Entry(str2, 22, RingItems.Action.openIntent(emailIntent(field2.value))));
            }
        }
        for (SystemContacts.Field field3 : details.websites) {
            if (!field3.value.isEmpty()) {
                listBaseEntries.add(new Entry(field3.label, 1, RingItems.Action.openIntent(webIntent(field3.value))));
            }
        }
        for (SystemContacts.Field field4 : details.socials) {
            if (!field4.value.isEmpty()) {
                listBaseEntries.add(new Entry(field4.label, 23, RingItems.Action.openIntent(socialIntent(field4, details.facebookApp))));
            }
        }
        for (SystemContacts.Field field5 : details.addresses) {
            if (!field5.value.isEmpty()) {
                listBaseEntries.add(new Entry("Map · " + field5.label, 24, RingItems.Action.openIntent(new Intent("android.intent.action.VIEW", Uri.parse("geo:0,0?q=" + Uri.encode(field5.value))))));
            }
        }
        for (SystemContacts.Field field6 : details.socialInfo) {
            if (!field6.value.isEmpty()) {
                listBaseEntries.add(new Entry(field6.label + ": " + field6.value, 13, null));
            }
        }
        if (!details.organization.isEmpty() || !details.title.isEmpty()) {
            if (!details.organization.isEmpty() && !details.title.isEmpty()) {
                str = details.title + " at " + details.organization;
            } else if (details.organization.isEmpty()) {
                str = details.title;
            } else {
                str = "Works at " + details.organization;
            }
            listBaseEntries.add(new Entry(str, 13, null));
        }
        if (!details.birthday.isEmpty()) {
            listBaseEntries.add(new Entry("Birthday · " + details.birthday, 13, null));
        }
        if (!details.notes.isEmpty()) {
            listBaseEntries.add(new Entry("Note: " + (details.notes.length() > 60 ? details.notes.substring(0, 60) + "…" : details.notes), 13, null));
        }
        return listBaseEntries;
    }

    private static String mobileOrFirst(SystemContacts.Details details, String str) {
        for (SystemContacts.Field field : details.phones) {
            if ("Mobile".equalsIgnoreCase(field.label)) {
                return field.value;
            }
        }
        return !details.phones.isEmpty() ? details.phones.get(0).value : str;
    }

    private static String digitsOf(String str) {
        return str == null ? "" : str.replaceAll("[^0-9]", "");
    }

    private static Intent dialIntent(String str) {
        // 3.353: contact Call opens the existing
        // ring dialer prefilled (module OFF falls
        // back to the system dialer in
        // MainActivity).
        Intent intent = new Intent();
        intent.setClassName(ProtectedOverride.OWN_PACKAGE,
                "app.control.launcher.MainActivity");
        // 3.357 direct Telecom call, no chooser.
        intent.putExtra(Dialer353.EXTRA_CALL_NUMBER, str);
        return intent;
    }

    private static Intent composeIntent(String str, String str2) {
        Intent intent = new Intent();
        intent.setClassName(ProtectedOverride.OWN_PACKAGE, "app.control.launcher.MessagesActivity");
        if (str == null) {
            str = "";
        }
        intent.putExtra(MessagesActivity.EXTRA_COMPOSE_RECIPIENT, str);
        if (str2 == null) {
            str2 = "";
        }
        intent.putExtra(MessagesActivity.EXTRA_COMPOSE_NAME, str2);
        return intent;
    }

    private static Intent emailIntent(String str) {
        return new Intent("android.intent.action.SENDTO", Uri.parse("mailto:" + Uri.encode(str)));
    }

    private static Intent webIntent(String str) {
        String strTrim = str.trim();
        if (!strTrim.contains("://")) {
            strTrim = "https://" + strTrim;
        }
        return new Intent("android.intent.action.VIEW", Uri.parse(strTrim));
    }

    private static Intent socialIntent(SystemContacts.Field field, boolean z) {
        String str = field.value;
        if ("Facebook".equalsIgnoreCase(field.label) && z && (str.startsWith("http://") || str.startsWith("https://"))) {
            Intent intent = new Intent("android.intent.action.VIEW", Uri.parse("fb://facewebmodal/f?href=" + Uri.encode(str)));
            intent.setPackage("com.facebook.katana");
            return intent;
        }
        return new Intent("android.intent.action.VIEW", Uri.parse(str));
    }

    public static SystemContacts.Contact forProfile(Context context, int i) {
        JSONObject jSONObject;
        try {
            List<JSONObject> listContactList = Profile.contactList(context);
            if (i >= 0 && i < listContactList.size() && (jSONObject = listContactList.get(i)) != null) {
                return new SystemContacts.Contact(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), jSONObject.optString("phone", ""), null, null, i, "profile");
            }
        } catch (Exception e) {
        }
        return new SystemContacts.Contact("Unnamed", "", null, null, i, "profile");
    }

    public static SystemContacts.Contact forPhone(Context context, String str, String str2) {
        int i = -1; // M2: outer-catch road; -1 = no profile index, matches i2 default
        String strTrim = str == null ? "" : str.trim();
        String strTrim2 = str2 == null ? "" : str2.trim();
        int i2 = -1;
        try {
            String strPhoneKey = Profile.phoneKey(strTrim2);
            List<JSONObject> listContactList = Profile.contactList(context);
            for (int i3 = 0; i3 < listContactList.size(); i3++) {
                JSONObject jSONObject = listContactList.get(i3);
                if (jSONObject != null) {
                    String strPhoneKey2 = Profile.phoneKey(jSONObject.optString("phone", ""));
                    if (!strPhoneKey.isEmpty() && strPhoneKey.equals(strPhoneKey2)) {
                        try {
                            if (strTrim.isEmpty()) {
                                strTrim = jSONObject.optString(FinderChrome.SORT_NAME, "");
                                i2 = i3;
                                break;
                            }
                            i2 = i3;
                            break;
                        } catch (Exception e) {
                            i2 = i3;
                            i = i2;
                        }
                    }
                }
            }
            i = i2;
        } catch (Exception e2) {
        }
        return new SystemContacts.Contact(strTrim.isEmpty() ? strTrim2 : strTrim, strTrim2, null, null, i, "phone");
    }

    public static SystemContacts.Contact forRelayKey(Context context, String str, String str2) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        try {
            List<JSONObject> listContactList = Profile.contactList(context);
            for (int i = 0; i < listContactList.size(); i++) {
                JSONObject jSONObject = listContactList.get(i);
                if (jSONObject != null && str.equals(jSONObject.optString("relayKey", ""))) {
                    return new SystemContacts.Contact(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), jSONObject.optString("phone", ""), null, null, i, "profile");
                }
            }
        } catch (Exception e) {
        }
        return null;
    }

    public static SystemContacts.Contact resolveMerged(Context context, SystemContacts.Contact contact) {
        if (context == null || contact == null) {
            return contact;
        }
        try {
            List<SystemContacts.Contact> listLoad = SystemContacts.load(context);
            String strPhoneKey = Profile.phoneKey(contact.phone);
            SystemContacts.Contact contact2 = null;
            SystemContacts.Contact contact3 = null;
            for (SystemContacts.Contact contact4 : listLoad) {
                if (contact.profileIndex >= 0 && contact4.profileIndex == contact.profileIndex) {
                    return keepProvisionalBits(contact, contact4);
                }
                if (contact2 == null && !strPhoneKey.isEmpty() && strPhoneKey.equals(Profile.phoneKey(contact4.phone))) {
                    contact2 = contact4;
                }
                if (contact3 == null && contact.name != null && contact.name.equalsIgnoreCase(contact4.name) && !"Unnamed".equalsIgnoreCase(contact4.name)) {
                    contact3 = contact4;
                }
            }
            if (contact2 == null) {
                contact2 = contact3;
            }
            if (contact2 != null) {
                return keepProvisionalBits(contact, contact2);
            }
        } catch (Exception e) {
        }
        return contact;
    }

    private static SystemContacts.Contact keepProvisionalBits(SystemContacts.Contact contact, SystemContacts.Contact contact2) {
        String str = (contact2.phone == null || contact2.phone.isEmpty()) ? contact.phone : contact2.phone;
        int i = contact2.profileIndex >= 0 ? contact2.profileIndex : contact.profileIndex;
        if (str == contact2.phone && i == contact2.profileIndex) {
            return contact2;
        }
        return new SystemContacts.Contact(contact2.name, str, contact2.lookupUri, contact2.photoUri, i, contact2.source, contact2.systemId);
    }

    public static void show(final Activity activity, final SystemContacts.Contact contact, final Runnable runnable) {
        if (activity == null || contact == null) {
            return;
        }
        final ArrayList arrayList = new ArrayList(baseEntries(contact));
        final SystemContacts.Contact[] contactArr = {contact};
        ListView listView = new ListView(activity);
        listView.setDivider(null);
        final BaseAdapter baseAdapter = new BaseAdapter() { // from class: app.control.launcher.ContactSubmenu.1
            @Override // android.widget.Adapter
            public int getCount() {
                return arrayList.size();
            }

            @Override // android.widget.Adapter
            public Object getItem(int i) {
                return arrayList.get(i);
            }

            @Override // android.widget.Adapter
            public long getItemId(int i) {
                return i;
            }

            @Override // android.widget.BaseAdapter, android.widget.ListAdapter
            public boolean isEnabled(int i) {
                return !((Entry) arrayList.get(i)).isInfo();
            }

            @Override // android.widget.Adapter
            public View getView(int i, View view, ViewGroup viewGroup) {
                Entry entry = (Entry) arrayList.get(i);
                Activity activity2 = activity;
                String str = entry.label;
                int i2 = entry.glyph;
                TextView textViewText = Ui.text(activity2, str, 16.0f, entry.isInfo() ? Ui.DIM : Ui.TEXT);
                CustomIcons291.decorateContactRow292(textViewText, activity2, str, i2);
                textViewText.setPadding(Ui.dp(activity, 20.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 20.0f), Ui.dp(activity, 12.0f));
                return textViewText;
            }
        };
        listView.setAdapter((ListAdapter) baseAdapter);
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(activity).setTitle(contact.name).setView(listView).setNegativeButton("Close", (DialogInterface.OnClickListener) null).create();
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: app.control.launcher.ContactSubmenu$$ExternalSyntheticLambda0
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(AdapterView adapterView, View view, int i, long j) {
                ContactSubmenu.lambda$show$2(arrayList, contactArr, activity, alertDialogCreate, runnable, adapterView, view, i, j);
            }
        });
        alertDialogCreate.show();
        final Context applicationContext = activity.getApplicationContext();
        final Handler handler = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() { // from class: app.control.launcher.ContactSubmenu$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                try {
                    ContactSubmenu.lambda$show$4(applicationContext, contact, handler, alertDialogCreate, contactArr, arrayList, baseAdapter);
                } catch (Throwable ignored) {
                }
            }
        }, "contact-submenu").start();
    }

    static /* synthetic */ void lambda$show$2(List list, final SystemContacts.Contact[] contactArr, final Activity activity, final AlertDialog alertDialog, final Runnable runnable, AdapterView adapterView, View view, int i, long j) {
        if (i < 0 || i >= list.size()) {
            return;
        }
        Entry entry = (Entry) list.get(i);
        if (entry.isInfo()) {
            return;
        }
        if (entry.editContact && unresolved(contactArr[0])) {
            final Context applicationContext = activity.getApplicationContext();
            final Handler handler = new Handler(Looper.getMainLooper());
            new Thread(new Runnable() { // from class: app.control.launcher.ContactSubmenu$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    ContactSubmenu.lambda$show$1(applicationContext, contactArr, handler, alertDialog, activity, runnable);
                }
            }, "contact-submenu-edit").start();
        } else {
            alertDialog.dismiss();
            run(activity, entry, runnable);
        }
    }

    static /* synthetic */ void lambda$show$1(Context context, SystemContacts.Contact[] contactArr, Handler handler, final AlertDialog alertDialog, final Activity activity, final Runnable runnable) {
        final Entry entryEditEntry = editEntry(resolveMerged(context, contactArr[0]));
        handler.post(new Runnable() { // from class: app.control.launcher.ContactSubmenu$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                ContactSubmenu.lambda$show$0(alertDialog, activity, entryEditEntry, runnable);
            }
        });
    }

    static /* synthetic */ void lambda$show$0(AlertDialog alertDialog, Activity activity, Entry entry, Runnable runnable) {
        if (alertDialog.isShowing()) {
            alertDialog.dismiss();
            run(activity, entry, runnable);
        }
    }

    static /* synthetic */ void lambda$show$4(Context context, SystemContacts.Contact contact, Handler handler, final AlertDialog alertDialog, final SystemContacts.Contact[] contactArr, final List list, final BaseAdapter baseAdapter) throws Throwable {
        SystemContacts.Details detailsLoadDetails;
        final SystemContacts.Contact contactResolveMerged = resolveMerged(context, contact);
        try {
            detailsLoadDetails = SystemContacts.loadDetails(context, contactResolveMerged);
        } catch (Exception e) {
            detailsLoadDetails = null;
        }
        final List<Entry> listEntries = entries(contactResolveMerged, detailsLoadDetails);
        handler.post(new Runnable() { // from class: app.control.launcher.ContactSubmenu$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                ContactSubmenu.lambda$show$3(alertDialog, contactArr, contactResolveMerged, list, listEntries, baseAdapter);
            }
        });
    }

    static /* synthetic */ void lambda$show$3(AlertDialog alertDialog, SystemContacts.Contact[] contactArr, SystemContacts.Contact contact, List list, List list2, BaseAdapter baseAdapter) {
        if (alertDialog.isShowing()) {
            contactArr[0] = contact;
            list.clear();
            list.addAll(list2);
            alertDialog.setTitle(contact.name);
            baseAdapter.notifyDataSetChanged();
        }
    }

    private static void run(Activity activity, Entry entry, Runnable runnable) {
        RingItems.Action action = entry.action;
        if (action == null) {
            return;
        }
        try {
            switch (action.kind) {
                case 1:
                    if (action.intent != null) {
                        activity.startActivity(action.intent);
                    }
                    break;
                case 12:
                    Intent intent = new Intent(activity, (Class<?>) ContactEditActivity.class);
                    intent.putExtra("index", action.number);
                    activity.startActivity(intent);
                    break;
                case 13:
                    if (action.text != null && !action.text.isEmpty()) {
                        activity.startActivity(new Intent("android.intent.action.VIEW", Uri.parse(action.text)));
                    }
                    break;
                case 15:
                    if (runnable != null) {
                        runnable.run();
                    } else {
                        MessagesActivity.openFloating(activity);
                    }
                    break;
            }
        } catch (Exception e) {
            Toast.makeText(activity, "Nothing on this phone can open that.", 1).show();
        }
    }

    public static void attachLongPress(View view, final Activity activity, final ContactSource contactSource, final Runnable runnable) {
        if (view == null || activity == null || contactSource == null) {
            return;
        }
        view.setLongClickable(true);
        view.setOnLongClickListener(new View.OnLongClickListener() { // from class: app.control.launcher.ContactSubmenu$$ExternalSyntheticLambda2
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view2) {
                return ContactSubmenu.lambda$attachLongPress$5(contactSource, activity, runnable, view2);
            }
        });
    }

    static /* synthetic */ boolean lambda$attachLongPress$5(ContactSource contactSource, Activity activity, Runnable runnable, View view) {
        SystemContacts.Contact contact = contactSource.get();
        if (contact == null) {
            return false;
        }
        show(activity, contact, runnable);
        return true;
    }
}
