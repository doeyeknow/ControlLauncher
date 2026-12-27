/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.ContactsContract;
import android.util.LruCache;
import java.io.InputStream;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

public final class SystemContacts {
    private static final LruCache<String, Bitmap> PHOTO_CACHE = new LruCache<String, Bitmap>(48) { // from class: app.control.launcher.SystemContacts.2
        /* JADX INFO: Access modifiers changed from: protected */
        @Override // android.util.LruCache
        public int sizeOf(String str, Bitmap bitmap) {
            return 1;
        }
    };

    public static final class Details {
        public boolean facebookApp;
        public final List<Field> phones = new ArrayList();
        public final List<Field> emails = new ArrayList();
        public final List<Field> websites = new ArrayList();
        public final List<Field> socials = new ArrayList();
        public final List<Field> socialInfo = new ArrayList();
        public final List<Field> addresses = new ArrayList();
        public String organization = "";
        public String title = "";
        public String birthday = "";
        public String notes = "";
    }

    private SystemContacts() {
    }

    public static final class Contact {
        public final String lookupUri;
        public final String name;
        public final String phone;
        public final String photoUri;
        public final int profileIndex;
        public final String source;
        public final long systemId;

        public Contact(String str, String str2, String str3, String str4, int i, String str5) {
            this(str, str2, str3, str4, i, str5, -1L);
        }

        public Contact(String str, String str2, String str3, String str4, int i, String str5, long j) {
            this.name = (str == null || str.isEmpty()) ? "Unnamed" : str;
            this.phone = str2 == null ? "" : str2;
            this.lookupUri = str3;
            this.photoUri = str4;
            this.profileIndex = i;
            this.source = str5 == null ? "phone" : str5;
            this.systemId = j;
        }
    }

    public static final class Field {
        public final String label;
        public final int type;
        public final String value;

        public Field(String str, String str2, int i) {
            this.value = str == null ? "" : str;
            this.label = str2 == null ? "" : str2;
            this.type = i;
        }
    }

    public static boolean hasPermission(Context context) {
        try {
            return context.checkSelfPermission("android.permission.READ_CONTACTS") == 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean declined(Context context) {
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_CONTACTS_PERM_DECLINED, false);
        } catch (Exception e) {
            return false;
        }
    }

    public static void setDeclined(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_CONTACTS_PERM_DECLINED, z).apply();
        } catch (Exception e) {
        }
    }

    public static List<Contact> load(Context context) {
        ArrayList arrayList = new ArrayList();
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (hasPermission(context)) {
            Iterator<Contact> it = loadSystem(context).iterator();
            while (it.hasNext()) {
                mergeInto(linkedHashMap, it.next());
            }
        }
        List arrayList2 = new ArrayList();
        try {
            arrayList2 = Profile.contactList(context);
        } catch (Exception e) {
        }
        for (int i = 0; i < arrayList2.size(); i++) {
            JSONObject jSONObject = (JSONObject) arrayList2.get(i);
            if (jSONObject != null) {
                mergeInto(linkedHashMap, new Contact(jSONObject.optString(FinderChrome.SORT_NAME, "Unnamed"), jSONObject.optString("phone", ""), null, null, i, "profile"));
            }
        }
        arrayList.addAll(linkedHashMap.values());
        Collections.sort(arrayList, new Comparator<Contact>() { // from class: app.control.launcher.SystemContacts.1
            @Override // java.util.Comparator
            public int compare(Contact contact, Contact contact2) {
                return contact.name.compareToIgnoreCase(contact2.name);
            }
        });
        return arrayList;
    }

    private static String dedupeKey(Contact contact) {
        String strPhoneKey;
        try {
            strPhoneKey = Profile.phoneKey(contact.phone);
        } catch (Exception e) {
            strPhoneKey = "";
        }
        if (strPhoneKey != null && !strPhoneKey.isEmpty()) {
            return "p:" + strPhoneKey;
        }
        return "n:" + contact.name.trim().toLowerCase(Locale.US);
    }

    private static void mergeInto(Map<String, Contact> map, Contact contact) {
        String str;
        String str2;
        String strDedupeKey = dedupeKey(contact);
        Contact contact2 = map.get(strDedupeKey);
        if (contact2 == null) {
            map.put(strDedupeKey, contact);
            return;
        }
        String str3 = !contact2.phone.isEmpty() ? contact2.phone : contact.phone;
        String str4 = contact2.lookupUri != null ? contact2.lookupUri : contact.lookupUri;
        String str5 = contact2.photoUri != null ? contact2.photoUri : contact.photoUri;
        long j = contact2.systemId >= 0 ? contact2.systemId : contact.systemId;
        int i = contact2.profileIndex >= 0 ? contact2.profileIndex : contact.profileIndex;
        String str6 = contact2.source;
        if ("profile".equals(str6) && !"profile".equals(contact.source)) {
            str = contact.source;
        } else {
            str = str6;
        }
        String str7 = contact2.name;
        if ("Unnamed".equals(str7) && !"Unnamed".equals(contact.name)) {
            str2 = contact.name;
        } else {
            str2 = str7;
        }
        map.put(strDedupeKey, new Contact(str2, str3, str4, str5, i, str, j));
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r6v0, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r6v14, types: [boolean] */
    /* JADX WARN: Type inference failed for: r6v2 */
    /* JADX WARN: Type inference failed for: r6v3, types: [java.util.List<app.control.launcher.SystemContacts$Contact>] */
    private static List<Contact> loadSystem(Context context) { // M2: jadx throws Throwable was try-with-resources precise-rethrow artifact
        ArrayList arrayList;
        HashMap map;
        String string;
        String str;
        ArrayList arrayList2 = new ArrayList();
        try {
            ContentResolver contentResolver = context.getContentResolver();
            if (contentResolver == null) {
                return arrayList2;
            }
            HashMap map2 = new HashMap();
            HashMap map3 = new HashMap();
            try {
                arrayList = arrayList2;
                map = map3;
                try {
                    Cursor cursorQuery = contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, new String[]{"contact_id", "data1", "is_super_primary", "is_primary"}, null, null, "contact_id, is_super_primary DESC, is_primary DESC");
                    if (cursorQuery != null) {
                        try {
                            int columnIndex = cursorQuery.getColumnIndex("contact_id");
                            int columnIndex2 = cursorQuery.getColumnIndex("data1");
                            while (cursorQuery.moveToNext()) {
                                long j = columnIndex >= 0 ? cursorQuery.getLong(columnIndex) : -1L;
                                String string2 = columnIndex2 >= 0 ? cursorQuery.getString(columnIndex2) : null;
                                if (j >= 0 && string2 != null && !string2.isEmpty() && !map2.containsKey(Long.valueOf(j))) {
                                    map2.put(Long.valueOf(j), string2);
                                }
                            }
                            cursorQuery.close();
                        } catch (Throwable thM1) {
                            cursorQuery.close();
                            throw thM1; // precise rethrow: unchecked only
                        }
                    }
                } catch (Exception e) {
                }
            } catch (Exception e2) {
                arrayList = arrayList2;
                map = map3;
            }
            try {
                Cursor cursorQuery2 = contentResolver.query(ContactsContract.RawContacts.CONTENT_URI, new String[]{"contact_id", "account_type"}, null, null, null);
                if (cursorQuery2 != null) {
                    try {
                        int columnIndex3 = cursorQuery2.getColumnIndex("contact_id");
                        int columnIndex4 = cursorQuery2.getColumnIndex("account_type");
                        while (cursorQuery2.moveToNext()) {
                            long j2 = columnIndex3 >= 0 ? cursorQuery2.getLong(columnIndex3) : -1L;
                            String string3 = columnIndex4 >= 0 ? cursorQuery2.getString(columnIndex4) : null;
                            if (j2 >= 0 && string3 != null && !string3.isEmpty() && ((str = (String) map.get(Long.valueOf(j2))) == null || "phone".equals(str))) {
                                map.put(Long.valueOf(j2), string3);
                            }
                        }
                        cursorQuery2.close();
                    } catch (Throwable th2) {
                        cursorQuery2.close();
                        throw th2;
                    }
                }
            } catch (Exception e3) {
            }
            try {
                Cursor cursorQuery3 = contentResolver.query(ContactsContract.Contacts.CONTENT_URI, new String[]{"_id", "display_name", "photo_thumb_uri", "lookup"}, null, null, "display_name COLLATE NOCASE ASC");
                if (cursorQuery3 == null) {
                    return arrayList;
                }
                try {
                    int columnIndex5 = cursorQuery3.getColumnIndex("_id");
                    int columnIndex6 = cursorQuery3.getColumnIndex("display_name");
                    int columnIndex7 = cursorQuery3.getColumnIndex("photo_thumb_uri");
                    int columnIndex8 = cursorQuery3.getColumnIndex("lookup");
                    while (cursorQuery3.moveToNext()) {
                        long j3 = columnIndex5 >= 0 ? cursorQuery3.getLong(columnIndex5) : -1L;
                        if (j3 >= 0) {
                            String string4 = columnIndex6 >= 0 ? cursorQuery3.getString(columnIndex6) : null;
                            String string5 = columnIndex7 >= 0 ? cursorQuery3.getString(columnIndex7) : null;
                            String string6 = columnIndex8 >= 0 ? cursorQuery3.getString(columnIndex8) : null;
                            if (string6 != null && !string6.isEmpty()) {
                                try {
                                    string = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_LOOKUP_URI, string6).toString();
                                } catch (Exception e4) {
                                    string = null;
                                }
                            } else {
                                string = null;
                            }
                            String str2 = (String) map2.get(Long.valueOf(j3));
                            if (str2 == null) {
                                str2 = "";
                            }
                            arrayList.add(new Contact(string4, str2, string, string5, -1, sourceFor((String) map.get(Long.valueOf(j3))), j3));
                        }
                    }
                } finally {
                    cursorQuery3.close();
                }
                return arrayList;
            } catch (Exception e6) {
                return arrayList;
            }
        } catch (Exception e7) {
            return arrayList2;
        }
    }

    private static String sourceFor(String str) {
        if (str == null) {
            return "phone";
        }
        String lowerCase = str.toLowerCase(Locale.US);
        if (lowerCase.contains("google")) {
            return "google";
        }
        if (!lowerCase.contains("sim")) {
            return "phone";
        }
        return "sim";
    }

    /* JADX WARN: Code duplicated, block: B:132:0x0213 A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:136:0x022e A[Catch: Exception -> 0x02bd, TRY_ENTER, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:138:0x0236 A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:139:0x0239 A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:141:0x0241 A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:144:0x0260 A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:147:0x026c A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:159:0x02a2  */
    /* JADX WARN: Code duplicated, block: B:160:0x02a3 A[Catch: Exception -> 0x02bd, TryCatch #1 {Exception -> 0x02bd, blocks: (B:126:0x01ed, B:128:0x01f9, B:130:0x0203, B:132:0x0213, B:133:0x021c, B:136:0x022e, B:138:0x0236, B:139:0x0239, B:141:0x0241, B:142:0x025a, B:144:0x0260, B:145:0x0266, B:147:0x026c, B:149:0x0274, B:151:0x027e, B:153:0x0286, B:155:0x0292, B:157:0x029a, B:161:0x02ba, B:160:0x02a3), top: B:171:0x01ed }] */
    /* JADX WARN: Code duplicated, block: B:171:0x01ed A[EXC_TOP_SPLITTER, SYNTHETIC] */
    public static Details loadDetails(Context context, Contact contact) throws Throwable {
        Resources resources;
        List<JSONObject> listContactList;
        JSONObject jSONObject;
        String strTrim;
        String strTrim2;
        CardDetails cardDetailsFromJson;
        String strTrim3;
        ContentResolver contentResolver;
        Throwable th;
        Cursor cursor;
        Cursor cursor2;
        Details details = new Details();
        if (context == null || contact == null) {
            return details;
        }
        try {
            resources = context.getResources();
        } catch (Exception e) {
            resources = null;
        }
        if (contact.systemId >= 0 && hasPermission(context)) {
            try {
                contentResolver = context.getContentResolver();
            } catch (Exception e2) {
                contentResolver = null;
            }
            try {
                if (contentResolver != null) {
                    try {
                        Cursor cursorQuery = contentResolver.query(ContactsContract.Data.CONTENT_URI, new String[]{"mimetype", "data1", "data2", "data3", "data4", "data5", "data6", "is_super_primary", "is_primary"}, "contact_id=?", new String[]{String.valueOf(contact.systemId)}, "is_super_primary DESC, is_primary DESC");
                        if (cursorQuery != null) {
                            try {
                                int columnIndex = cursorQuery.getColumnIndex("mimetype");
                                int columnIndex2 = cursorQuery.getColumnIndex("data1");
                                int columnIndex3 = cursorQuery.getColumnIndex("data2");
                                int columnIndex4 = cursorQuery.getColumnIndex("data3");
                                int columnIndex5 = cursorQuery.getColumnIndex("data4");
                                int columnIndex6 = cursorQuery.getColumnIndex("data5");
                                int columnIndex7 = cursorQuery.getColumnIndex("data6");
                                while (cursorQuery.moveToNext()) {
                                    String string = columnIndex >= 0 ? cursorQuery.getString(columnIndex) : null;
                                    String string2 = columnIndex2 >= 0 ? cursorQuery.getString(columnIndex2) : null;
                                    int i = columnIndex3 >= 0 ? cursorQuery.getInt(columnIndex3) : -1;
                                    String string3 = columnIndex4 >= 0 ? cursorQuery.getString(columnIndex4) : null;
                                    String string4 = columnIndex5 >= 0 ? cursorQuery.getString(columnIndex5) : null;
                                    int i2 = columnIndex6 >= 0 ? cursorQuery.getInt(columnIndex6) : -1;
                                    String string5 = columnIndex7 >= 0 ? cursorQuery.getString(columnIndex7) : null;
                                    if (string != null && string2 != null) {
                                        if (!string2.trim().isEmpty()) {
                                            String strTrim4 = string2.trim();
                                            int i3 = columnIndex;
                                            if ("vnd.android.cursor.item/phone_v2".equals(string)) {
                                                if (i == 4) {
                                                    columnIndex = i3;
                                                } else if (i == 5) {
                                                    columnIndex = i3;
                                                } else {
                                                    addUniquePhone(details.phones, strTrim4, phoneTypeLabel(resources, i, string3), i);
                                                }
                                            } else if ("vnd.android.cursor.item/email_v2".equals(string)) {
                                                addUnique(details.emails, strTrim4, resources == null ? "Email" : ContactsContract.CommonDataKinds.Email.getTypeLabel(resources, i, string3).toString(), i, true);
                                            } else if ("vnd.android.cursor.item/website".equals(string)) {
                                                addWebsite(details, strTrim4);
                                            } else if ("vnd.android.cursor.item/postal-address_v2".equals(string)) {
                                                addUnique(details.addresses, strTrim4, resources == null ? "Address" : ContactsContract.CommonDataKinds.StructuredPostal.getTypeLabel(resources, i, string3).toString(), i, true);
                                            } else if ("vnd.android.cursor.item/organization".equals(string)) {
                                                if (details.organization.isEmpty()) {
                                                    details.organization = strTrim4;
                                                }
                                                if (details.title.isEmpty() && string4 != null && !string4.trim().isEmpty()) {
                                                    details.title = string4.trim();
                                                }
                                            } else if ("vnd.android.cursor.item/note".equals(string)) {
                                                if (details.notes.isEmpty()) {
                                                    details.notes = strTrim4;
                                                }
                                            } else if ("vnd.android.cursor.item/contact_event".equals(string)) {
                                                if (i == 3 && details.birthday.isEmpty()) {
                                                    details.birthday = prettyDate(strTrim4);
                                                }
                                            } else if ("vnd.android.cursor.item/im".equals(string)) {
                                                addIm(details, resources, strTrim4, i2, string5);
                                            }
                                            columnIndex = i3;
                                        }
                                    }
                                }
                            } catch (Exception e3) {
                                cursor2 = cursorQuery;
                                if (cursor2 != null) {
                                    cursor2.close();
                                }
                                if (contact.profileIndex >= 0) {
                                    try {
                                        listContactList = Profile.contactList(context);
                                        if (contact.profileIndex < listContactList.size() && (jSONObject = listContactList.get(contact.profileIndex)) != null) {
                                            strTrim = jSONObject.optString("email", "").trim();
                                            if (!strTrim.isEmpty()) {
                                                addUnique(details.emails, strTrim, "Profile", -1, true);
                                            }
                                            strTrim2 = jSONObject.optString("notes", "").trim();
                                            if (!strTrim2.isEmpty()) {
                                                if (details.notes.isEmpty()) {
                                                    details.notes = strTrim2;
                                                } else if (!details.notes.contains(strTrim2)) {
                                                    details.notes += " · " + strTrim2;
                                                }
                                            }
                                            cardDetailsFromJson = CardDetails.fromJson(jSONObject);
                                            if (cardDetailsFromJson != null) {
                                                for (String str : cardDetailsFromJson.websites) {
                                                    if (str != null && !str.trim().isEmpty()) {
                                                        addWebsite(details, str.trim());
                                                    }
                                                }
                                                strTrim3 = cardDetailsFromJson.notes.trim();
                                                if (!strTrim3.isEmpty() && !details.notes.contains(strTrim3)) {
                                                    if (!details.notes.isEmpty()) {
                                                        strTrim3 = details.notes + " · " + strTrim3;
                                                    }
                                                    details.notes = strTrim3;
                                                }
                                            }
                                        }
                                    } catch (Exception e4) {
                                    }
                                }
                                try {
                                    context.getPackageManager().getPackageInfo("com.facebook.katana", 0);
                                    details.facebookApp = true;
                                } catch (Exception e8) {
                                    details.facebookApp = false;
                                }
                                return details;
                            } catch (Throwable th2) {
                                th = th2;
                                cursor = cursorQuery;
                                if (cursor == null) {
                                    throw th;
                                }
                                try {
                                    cursor.close();
                                    throw th;
                                } catch (Exception e5) {
                                    throw th;
                                }
                            }
                        }
                        if (cursorQuery != null) {
                            cursorQuery.close();
                        }
                    } catch (Exception e6) {
                        cursor2 = null;
                    } catch (Throwable th3) {
                        th = th3;
                        cursor = null;
                    }
                }
            } catch (Exception e7) {
            }
        }
        if (contact.profileIndex >= 0) {
            listContactList = Profile.contactList(context);
            if (contact.profileIndex < listContactList.size() && (jSONObject = listContactList.get(contact.profileIndex)) != null) {
                strTrim = jSONObject.optString("email", "").trim();
                if (!strTrim.isEmpty()) {
                    addUnique(details.emails, strTrim, "Profile", -1, true);
                }
                strTrim2 = jSONObject.optString("notes", "").trim();
                if (!strTrim2.isEmpty()) {
                    if (details.notes.isEmpty()) {
                        details.notes = strTrim2;
                    } else if (!details.notes.contains(strTrim2)) {
                        details.notes += " · " + strTrim2;
                    }
                }
                cardDetailsFromJson = CardDetails.fromJson(jSONObject);
                if (cardDetailsFromJson != null) {
                    for (String str : cardDetailsFromJson.websites) {
                        if (str != null && !str.trim().isEmpty()) {
                            addWebsite(details, str.trim());
                        }
                    }
                    strTrim3 = cardDetailsFromJson.notes.trim();
                    if (!strTrim3.isEmpty() && !details.notes.contains(strTrim3)) {
                        if (!details.notes.isEmpty()) {
                            strTrim3 = details.notes + " · " + strTrim3;
                        }
                        details.notes = strTrim3;
                    }
                }
            }
        }
        try {
            context.getPackageManager().getPackageInfo("com.facebook.katana", 0);
            details.facebookApp = true;
        } catch (Exception e8) {
            details.facebookApp = false;
        }
        return details;
    }

    private static String phoneTypeLabel(Resources resources, int i, String str) {
        if (resources == null) {
            return "Phone";
        }
        try {
            return ContactsContract.CommonDataKinds.Phone.getTypeLabel(resources, i, str).toString();
        } catch (Exception e) {
            return "Phone";
        }
    }

    private static void addUniquePhone(List<Field> list, String str, String str2, int i) {
        String strReplaceAll = str.replaceAll("[^0-9]", "");
        for (Field field : list) {
            if (!strReplaceAll.isEmpty() && strReplaceAll.equals(field.value.replaceAll("[^0-9]", ""))) {
                return;
            }
            if (strReplaceAll.isEmpty() && field.value.equalsIgnoreCase(str)) {
                return;
            }
        }
        list.add(new Field(str, str2, i));
    }

    private static void addUnique(List<Field> list, String str, String str2, int i, boolean z) {
        for (Field field : list) {
            if (z) {
                if (field.value.equalsIgnoreCase(str)) {
                    return;
                }
            } else if (field.value.equals(str)) {
                return;
            }
        }
        list.add(new Field(str, str2, i));
    }

    private static void addWebsite(Details details, String str) {
        String strHostOf = hostOf(str);
        if (strHostOf != null && (strHostOf.equals("facebook.com") || strHostOf.endsWith(".facebook.com"))) {
            addUnique(details.socials, str, "Facebook", -1, true);
            return;
        }
        if (strHostOf == null || strHostOf.isEmpty()) {
            strHostOf = "Website";
        }
        addUnique(details.websites, str, strHostOf, -1, true);
    }

    private static void addIm(Details details, Resources resources, String str, int i, String str2) {
        String string = "Chat";
        if (i == -1) {
            if (str2 != null && !str2.trim().isEmpty()) {
                string = str2.trim();
            }
        } else if (resources != null) {
            try {
                string = ContactsContract.CommonDataKinds.Im.getProtocolLabel(resources, i, str2).toString();
            } catch (Exception e) {
            }
        }
        if (str.startsWith("http://") || str.startsWith("https://")) {
            addWebsite(details, str);
            return;
        }
        String lowerCase = string.toLowerCase(Locale.US);
        if (lowerCase.contains("facebook")) {
            if (str.matches("[A-Za-z0-9._-]+")) {
                addUnique(details.socials, "https://www.facebook.com/" + str, "Facebook", -1, true);
                return;
            } else {
                addUnique(details.socialInfo, str, "Facebook", -1, true);
                return;
            }
        }
        if (lowerCase.contains("skype")) {
            addUnique(details.socials, "skype:" + str + "?chat", "Skype", -1, true);
            return;
        }
        if (lowerCase.contains("whatsapp")) {
            String strReplaceAll = str.replaceAll("[^0-9]", "");
            if (strReplaceAll.length() >= 7) {
                addUnique(details.socials, "https://wa.me/" + strReplaceAll, "WhatsApp", -1, true);
                return;
            }
        }
        addUnique(details.socialInfo, str, string, -1, true);
    }

    private static String hostOf(String str) {
        try {
            if (!str.contains("://")) {
                str = "https://" + str;
            }
            String host = new URI(str).getHost();
            if (host == null) {
                return null;
            }
            String lowerCase = host.toLowerCase(Locale.US);
            return lowerCase.startsWith("www.") ? lowerCase.substring(4) : lowerCase;
        } catch (Exception e) {
            return null;
        }
    }

    private static String prettyDate(String str) {
        try {
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            simpleDateFormat.setLenient(false);
            Date date = simpleDateFormat.parse(str);
            return date == null ? str : new SimpleDateFormat("MMMM d", Locale.US).format(date);
        } catch (Exception e) {
            return str;
        }
    }

    public static Bitmap warmPhoto(Context context, String str) {
        Bitmap bitmap;
        Bitmap bitmapDecodeStream = null;
        if (str == null || str.isEmpty()) {
            return null;
        }
        synchronized (PHOTO_CACHE) {
            bitmap = PHOTO_CACHE.get(str);
        }
        if (bitmap != null) {
            return bitmap;
        }
        try {
            InputStream inputStreamOpenInputStream = context.getContentResolver().openInputStream(Uri.parse(str));
            if (inputStreamOpenInputStream != null) {
                try {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inSampleSize = 2;
                    bitmapDecodeStream = BitmapFactory.decodeStream(inputStreamOpenInputStream, null, options);
                    try {
                        inputStreamOpenInputStream.close();
                    } catch (Exception e) {
                    }
                } catch (Throwable th) {
                    try {
                        inputStreamOpenInputStream.close();
                    } catch (Exception e2) {
                    }
                    throw th;
                }
            }
        } catch (Exception e3) {
        }
        if (bitmapDecodeStream != null) {
            synchronized (PHOTO_CACHE) {
                PHOTO_CACHE.put(str, bitmapDecodeStream);
            }
        }
        return bitmapDecodeStream;
    }

    public static Drawable photoDrawable(Context context, String str) {
        Bitmap bitmap;
        if (str == null || str.isEmpty()) {
            return null;
        }
        synchronized (PHOTO_CACHE) {
            bitmap = PHOTO_CACHE.get(str);
        }
        if (bitmap == null) {
            return null;
        }
        try {
            return new BitmapDrawable(context.getResources(), bitmap);
        } catch (Exception e) {
            return null;
        }
    }
}
