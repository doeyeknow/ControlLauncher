/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class DeepSearch {
    public static final String BASE = "https://search.eyeknow.app";
    private static final String KEY_AUTO = "deepsearch_auto_on_add";
    private static final String KEY_BULK = "deepsearch_bulk_queue";
    private static final String KEY_TOKEN = "deepsearch_device_token";
    private static volatile boolean bulkCancel;
    private static BulkListener bulkListener;
    private static Thread bulkThread;
    private static volatile String bulkCurrent = "";
    private static volatile String bulkWaiting = "";
    static final long BULK_PACE_MS = 7000;
    private static volatile long bulkAvgMs = BULK_PACE_MS;

    public interface BulkListener {
        void progress(String str);
    }

    public interface Callback {
        void done(boolean z, String str, JSONObject jSONObject);
    }

    private DeepSearch() {
    }

    public static boolean paired(Context context) {
        return !Prefs.get(context).getString(KEY_TOKEN, "").isEmpty();
    }

    public static boolean autoOnAdd(Context context) {
        return Prefs.get(context).getBoolean(KEY_AUTO, true);
    }

    public static void setAutoOnAdd(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(KEY_AUTO, z).apply();
    }

    public static void pair(final Context context, final String str, final Callback callback) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$pair$0(str, context, callback);
            }
        }).start();
    }

    static /* synthetic */ void lambda$pair$0(String str, Context context, Callback callback) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("code", str.trim().toUpperCase());
            JSONObject jSONObjectPost = post(context, "/api/pair", jSONObject, false);
            String strOptString = jSONObjectPost.optString("deviceToken", "");
            if (strOptString.isEmpty()) {
                throw new Exception("no token returned");
            }
            Prefs.get(context).edit().putString(KEY_TOKEN, strOptString).apply();
            callback.done(true, "Paired with search.eyeknow.app.", jSONObjectPost);
        } catch (Exception e) {
            callback.done(false, friendly(e), null);
        }
    }

    public static void searchContact(final Context context, final JSONObject jSONObject, final Callback callback) {
        if (!paired(context)) {
            callback.done(false, "Deep search isn't paired yet — Settings → Deep search.", null);
        } else {
            new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    DeepSearch.lambda$searchContact$1(context, jSONObject, callback);
                }
            }).start();
        }
    }

    static /* synthetic */ void lambda$searchContact$1(Context context, JSONObject jSONObject, Callback callback) {
        try {
            int iSearchContactSync = searchContactSync(context, jSONObject);
            callback.done(true, iSearchContactSync + " public result" + (iSearchContactSync == 1 ? "" : "s") + " — confirm matches in the contact card.", null);
        } catch (Exception e) {
            callback.done(false, friendly(e), null);
        }
    }

    static int searchContactSync(Context context, JSONObject jSONObject) throws Exception {
        String strJoin;
        JSONArray jSONArrayOptJSONArray;
        JSONObject jSONObjectPost = post(context, "/api/search", contextBody(jSONObject), true);
        JSONObject jSONObject2 = new JSONObject();
        jSONObject2.put("id", jSONObjectPost.optString("id", ""));
        jSONObject2.put("page", jSONObjectPost.optString("page", ""));
        jSONObject2.put("linkTree", jSONObjectPost.optString("linkTree", ""));
        if (jSONObjectPost.optJSONArray("sources") != null) {
            strJoin = join(jSONObjectPost.optJSONArray("sources"));
        } else {
            strJoin = "";
        }
        jSONObject2.put("sources", strJoin);
        jSONObject2.put("contextUsed", jSONObjectPost.optJSONArray("contextUsed") != null ? join(jSONObjectPost.optJSONArray("contextUsed")) : "");
        if (jSONObjectPost.optJSONArray("results") != null) {
            jSONArrayOptJSONArray = jSONObjectPost.optJSONArray("results");
        } else {
            jSONArrayOptJSONArray = new JSONArray();
        }
        jSONObject2.put("results", jSONArrayOptJSONArray);
        jSONObject2.put("at", System.currentTimeMillis());
        jSONObject.put("deepSearch", jSONObject2);
        persist(context, jSONObject);
        return jSONObject2.optJSONArray("results").length();
    }

    static JSONObject contextBody(JSONObject jSONObject) throws Exception {
        CardDetails cardDetailsFromJson;
        JSONObject jSONObject2 = new JSONObject();
        jSONObject2.put(FinderChrome.SORT_NAME, jSONObject.optString(FinderChrome.SORT_NAME, "").trim());
        jSONObject2.put("contactKey", keyFor(jSONObject));
        String strFirst = first(jSONObject, "phone", SubscriptionService.EXTRA_NUMBER);
        if (!strFirst.isEmpty()) {
            jSONObject2.put("phone", strFirst);
        }
        String strFirst2 = first(jSONObject, "city");
        if (strFirst2.isEmpty()) {
            strFirst2 = locality(jSONObject);
        }
        if (!strFirst2.isEmpty()) {
            jSONObject2.put("city", strFirst2);
        }
        String strFirst3 = first(jSONObject, "organization", "org", "company");
        if (!strFirst3.isEmpty()) {
            jSONObject2.put("organization", strFirst3);
        }
        String strFirst4 = first(jSONObject, "title", "jobTitle", "job");
        if (!strFirst4.isEmpty()) {
            jSONObject2.put("title", strFirst4);
        }
        String strFirst5 = first(jSONObject, "website", "url");
        if (strFirst5.isEmpty() && (cardDetailsFromJson = CardDetails.fromJson(jSONObject)) != null && !cardDetailsFromJson.websites.isEmpty()) {
            strFirst5 = cardDetailsFromJson.websites.get(0);
        }
        if (!strFirst5.isEmpty()) {
            jSONObject2.put("website", strFirst5);
        }
        String strFirst6 = first(jSONObject, "handle", "username", "social");
        if (!strFirst6.isEmpty()) {
            jSONObject2.put("handle", strFirst6);
        }
        String strNotesKeywords = notesKeywords(jSONObject);
        if (!strNotesKeywords.isEmpty()) {
            jSONObject2.put("keywords", strNotesKeywords);
        }
        return jSONObject2;
    }

    private static String first(JSONObject jSONObject, String... strArr) {
        for (String str : strArr) {
            String strTrim = jSONObject.optString(str, "").trim();
            if (!strTrim.isEmpty()) {
                return strTrim;
            }
        }
        return "";
    }

    private static String locality(JSONObject jSONObject) {
        String strFirst = first(jSONObject, "address", "postalAddress");
        if (strFirst.isEmpty()) {
            return "";
        }
        Matcher matcher = Pattern.compile("([A-Za-z .'-]+),\\s*([A-Z]{2})\\b").matcher(strFirst);
        if (matcher.find()) {
            String strTrim = matcher.group(1).trim();
            int iLastIndexOf = strTrim.lastIndexOf(44);
            if (iLastIndexOf >= 0) {
                strTrim = strTrim.substring(iLastIndexOf + 1).trim();
            }
            if (!strTrim.matches(".*\\d.*")) {
                return strTrim + ", " + matcher.group(2);
            }
        }
        return "";
    }

    private static String notesKeywords(JSONObject jSONObject) {
        String strOptString = jSONObject.optString("notes", "");
        CardDetails cardDetailsFromJson = CardDetails.fromJson(jSONObject);
        if (cardDetailsFromJson != null && !cardDetailsFromJson.notes.isEmpty()) {
            strOptString = strOptString + StringUtils.SPACE + cardDetailsFromJson.notes;
        }
        String strReplaceAll = strOptString.replaceAll("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", StringUtils.SPACE).replaceAll("https?://\\S+", StringUtils.SPACE).replaceAll("[+()\\d][\\d\\s.()-]{6,}\\d", StringUtils.SPACE);
        HashSet hashSet = new HashSet(Arrays.asList("the", "and", "for", "with", "from", "this", "that", "met", "call", "phone", "email", AudioKeyListenActivity.EXPECT_CONTACT, "friend", "lives", "works", "work", "about", "into", "over"));
        ArrayList arrayList = new ArrayList();
        String lowerCase = jSONObject.optString(FinderChrome.SORT_NAME, "").toLowerCase();
        for (String str : strReplaceAll.toLowerCase().split("[^a-z0-9']+")) {
            if (str.length() >= 4 && !hashSet.contains(str) && !lowerCase.contains(str) && !arrayList.contains(str)) {
                arrayList.add(str);
                if (arrayList.size() >= 6) {
                    break;
                }
            }
        }
        return String.join(StringUtils.SPACE, arrayList);
    }

    public static void mark(final Context context, final JSONObject jSONObject, final String str, final String str2, final Callback callback) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$mark$2(jSONObject, str, str2, context, callback);
            }
        }).start();
    }

    static /* synthetic */ void lambda$mark$2(JSONObject jSONObject, String str, String str2, Context context, Callback callback) {
        try {
            JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("deepSearch");
            if (jSONObjectOptJSONObject != null) {
                JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray("results");
                if (jSONArrayOptJSONArray != null) {
                    for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                        JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i);
                        if (jSONObjectOptJSONObject2 != null && str.equals(jSONObjectOptJSONObject2.optString("url"))) {
                            jSONObjectOptJSONObject2.put("status", str2);
                        }
                    }
                }
                String strOptString = jSONObjectOptJSONObject.optString("id", "");
                if (!strOptString.isEmpty() && paired(context)) {
                    JSONObject jSONObject2 = new JSONObject();
                    jSONObject2.put("url", str);
                    jSONObject2.put("status", str2);
                    post(context, "/api/search/" + strOptString + "/mark", jSONObject2, true);
                }
            }
            if ("confirmed".equals(str2)) {
                JSONArray jSONArrayOptJSONArray2 = jSONObject.optJSONArray("savedLinks");
                if (jSONArrayOptJSONArray2 == null) {
                    jSONArrayOptJSONArray2 = new JSONArray();
                }
                boolean z = false;
                for (int i2 = 0; i2 < jSONArrayOptJSONArray2.length(); i2++) {
                    if (str.equals(jSONArrayOptJSONArray2.optString(i2))) {
                        z = true;
                    }
                }
                if (!z) {
                    jSONArrayOptJSONArray2.put(str);
                }
                jSONObject.put("savedLinks", jSONArrayOptJSONArray2);
            }
            persist(context, jSONObject);
            callback.done(true, str2, null);
        } catch (Exception e) {
            callback.done(false, friendly(e), null);
        }
    }

    public static void deleteSearch(final Context context, final JSONObject jSONObject, final Callback callback) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$deleteSearch$3(jSONObject, context, callback);
            }
        }).start();
    }

    static /* synthetic */ void lambda$deleteSearch$3(JSONObject jSONObject, Context context, Callback callback) {
        try {
            JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("deepSearch");
            String strOptString = jSONObjectOptJSONObject != null ? jSONObjectOptJSONObject.optString("id", "") : "";
            if (!strOptString.isEmpty() && paired(context)) {
                request(context, "DELETE", "/api/search/" + strOptString, null, true);
            }
            jSONObject.remove("deepSearch");
            persist(context, jSONObject);
            callback.done(true, "Search deleted.", null);
        } catch (Exception e) {
            callback.done(false, friendly(e), null);
        }
    }

    public static void onContactAdded(Context context, JSONObject jSONObject) {
        if (paired(context) && autoOnAdd(context) && jSONObject.optString(FinderChrome.SORT_NAME, "").trim().length() >= 2) {
            searchContact(context, jSONObject, new Callback() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda0
                @Override // app.control.launcher.DeepSearch.Callback
                public final void done(boolean z, String str, JSONObject jSONObject2) {
                    DeepSearch.lambda$onContactAdded$4(z, str, jSONObject2);
                }
            });
        }
    }

    static /* synthetic */ void lambda$onContactAdded$4(boolean z, String str, JSONObject jSONObject) {
    }

    public static String keyFor(JSONObject jSONObject) {
        String strOptString = jSONObject.optString("key", "");
        if (!strOptString.isEmpty()) {
            return strOptString;
        }
        String strReplaceAll = jSONObject.optString("phone", "").replaceAll("\\D", "");
        if (strReplaceAll.length() >= 7) {
            return "p:" + strReplaceAll.substring(Math.max(0, strReplaceAll.length() - 10));
        }
        return "n:" + jSONObject.optString(FinderChrome.SORT_NAME, "").trim().toLowerCase();
    }

    private static File cacheFile(Context context) {
        return new File(context.getFilesDir(), "deepsearch_contacts_cache.json");
    }

    static synchronized JSONObject loadCache(Context context) {
        try {
            File fileCacheFile = cacheFile(context);
            if (fileCacheFile.exists()) {
                return new JSONObject(new String(Files.readAllBytes(fileCacheFile.toPath()), StandardCharsets.UTF_8));
            }
            return new JSONObject();
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    static synchronized void saveCache(Context context, JSONObject jSONObject) {
        try {
            Files.write(cacheFile(context).toPath(), jSONObject.toString().getBytes(StandardCharsets.UTF_8), new OpenOption[0]);
        } catch (Exception e) {
        }
    }

    public static List<JSONObject> mergedContacts(Context context) {
        JSONObject jSONObjectLoadCache = loadCache(context);
        LinkedHashMap<String, JSONObject> linkedHashMap = new LinkedHashMap<>();
        Iterator<String> itKeys = jSONObjectLoadCache.keys();
        while (itKeys.hasNext()) {
            String next = itKeys.next();
            JSONObject jSONObjectOptJSONObject = jSONObjectLoadCache.optJSONObject(next);
            if (jSONObjectOptJSONObject != null) {
                linkedHashMap.put(next, jSONObjectOptJSONObject);
            }
        }
        try {
            for (SystemContacts.Contact contact : SystemContacts.load(context)) {
                if (contact.name != null && contact.name.trim().length() >= 2 && !"Unnamed".equals(contact.name)) {
                    JSONObject jSONObject = new JSONObject();
                    jSONObject.put(FinderChrome.SORT_NAME, contact.name.trim());
                    jSONObject.put("phone", contact.phone);
                    jSONObject.put("source", contact.source);
                    if (contact.systemId >= 0) {
                        SystemContacts.Details detailsLoadDetails = SystemContacts.loadDetails(context, contact);
                        if (!detailsLoadDetails.emails.isEmpty()) {
                            jSONObject.put("email", detailsLoadDetails.emails.get(0).value);
                        }
                        if (!detailsLoadDetails.websites.isEmpty()) {
                            jSONObject.put("website", detailsLoadDetails.websites.get(0).value);
                        }
                        if (!detailsLoadDetails.addresses.isEmpty()) {
                            jSONObject.put("address", detailsLoadDetails.addresses.get(0).value);
                        }
                        if (!detailsLoadDetails.socials.isEmpty()) {
                            jSONObject.put("handle", detailsLoadDetails.socials.get(0).value);
                        } else if (!detailsLoadDetails.socialInfo.isEmpty()) {
                            jSONObject.put("handle", detailsLoadDetails.socialInfo.get(0).value);
                        }
                        jSONObject.put("organization", detailsLoadDetails.organization);
                        jSONObject.put("title", detailsLoadDetails.title);
                        jSONObject.put("notes", detailsLoadDetails.notes);
                        if (detailsLoadDetails.phones.size() > 1) {
                            jSONObject.put("phone", detailsLoadDetails.phones.get(0).value);
                        }
                    }
                    jSONObject.put("key", keyFor(jSONObject));
                    overlay(linkedHashMap, jSONObject, false);
                }
            }
        } catch (Throwable e) { // M2: SystemContacts.loadDetails declares throws Throwable; surrounding handling is swallow-and-stop
        }
        JSONArray jSONArrayContacts = Profile.contacts(context);
        for (int i = 0; i < jSONArrayContacts.length(); i++) {
            JSONObject jSONObjectOptJSONObject2 = jSONArrayContacts.optJSONObject(i);
            if (jSONObjectOptJSONObject2 != null && jSONObjectOptJSONObject2.optString(FinderChrome.SORT_NAME, "").trim().length() >= 2) {
                try {
                    JSONObject jSONObject2 = new JSONObject(jSONObjectOptJSONObject2.toString());
                    jSONObject2.put("key", keyFor(jSONObject2));
                    jSONObject2.put("source", "control");
                    overlay(linkedHashMap, jSONObject2, true);
                } catch (Exception e2) {
                }
            }
        }
        ArrayList<JSONObject> arrayList = new ArrayList(linkedHashMap.values());
        arrayList.removeIf(new Predicate() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda1
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return DeepSearch.lambda$mergedContacts$5((JSONObject) obj);
            }
        });
        arrayList.sort(new Comparator() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda2
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((JSONObject) obj).optString(FinderChrome.SORT_NAME).compareToIgnoreCase(((JSONObject) obj2).optString(FinderChrome.SORT_NAME));
            }
        });
        JSONObject jSONObject3 = new JSONObject();
        for (JSONObject jSONObject4 : arrayList) {
            try {
                jSONObject3.put(keyFor(jSONObject4), jSONObject4);
            } catch (Exception e3) {
            }
        }
        saveCache(context, jSONObject3);
        return arrayList;
    }

    static /* synthetic */ boolean lambda$mergedContacts$5(JSONObject jSONObject) {
        return jSONObject.optString(FinderChrome.SORT_NAME, "").trim().length() < 2;
    }

    private static void overlay(Map<String, JSONObject> map, JSONObject jSONObject, boolean z) {
        Object objOpt;
        String strKeyFor = keyFor(jSONObject);
        JSONObject jSONObject2 = map.get(strKeyFor);
        if (jSONObject2 == null) {
            map.put(strKeyFor, jSONObject);
            return;
        }
        Iterator<String> itKeys = jSONObject.keys();
        boolean z2 = false;
        while (itKeys.hasNext()) {
            String next = itKeys.next();
            if (!"deepSearch".equals(next) && !"confirmedLinks".equals(next) && !"savedLinks".equals(next) && !"updatedAt".equals(next) && (objOpt = jSONObject.opt(next)) != null && (!(objOpt instanceof String) || !((String) objOpt).isEmpty())) {
                String strOptString = jSONObject2.optString(next, "");
                if (z || strOptString.isEmpty()) {
                    if (!String.valueOf(objOpt).equals(strOptString)) {
                        z2 = true;
                    }
                    try {
                        jSONObject2.put(next, objOpt);
                    } catch (Exception e) {
                    }
                }
            }
        }
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("deepSearch");
        JSONObject jSONObjectOptJSONObject2 = jSONObject2.optJSONObject("deepSearch");
        if (jSONObjectOptJSONObject != null && (jSONObjectOptJSONObject2 == null || jSONObjectOptJSONObject.optLong("at") >= jSONObjectOptJSONObject2.optLong("at"))) {
            try {
                jSONObject2.put("deepSearch", jSONObjectOptJSONObject);
            } catch (Exception e2) {
            }
        }
        HashSet hashSet = new HashSet();
        String[] strArr = {"confirmedLinks", "savedLinks"};
        int i = 0;
        while (true) {
            if (i < 2) {
                String str = strArr[i];
                JSONObject[] jSONObjectArr = {jSONObject2, jSONObject};
                int i2 = 0;
                for (int i3 = 2; i2 < i3; i3 = 2) {
                    JSONArray jSONArrayOptJSONArray = jSONObjectArr[i2].optJSONArray(str);
                    if (jSONArrayOptJSONArray != null) {
                        for (int i4 = 0; i4 < jSONArrayOptJSONArray.length(); i4++) {
                            hashSet.add(jSONArrayOptJSONArray.optString(i4));
                        }
                    }
                    i2++;
                }
                i++;
            } else {
                break;
            }
        }
        // M2: jadx rendered the try around these puts as a try-break with a catch-return
        // before them, leaving the puts unguarded. Restored.
        try {
            jSONObject2.put("confirmedLinks", new JSONArray((Collection) hashSet));
            jSONObject2.put("savedLinks", new JSONArray((Collection) hashSet));
            long jMax = Math.max(jSONObject2.optLong("updatedAt"), jSONObject.optLong("updatedAt"));
            if (z2) {
                jMax = System.currentTimeMillis();
            }
            jSONObject2.put("updatedAt", jMax);
            jSONObject2.put("key", strKeyFor);
        } catch (Exception e3) {
            return;
        }
    }

    public static int syncContactsSync(Context context, List<JSONObject> list) throws Exception {
        int i;
        if (!paired(context)) {
            return 0;
        }
        JSONArray jSONArrayOptJSONArray = null;
        int i2 = 0;
        while (i2 < Math.max(1, list.size())) {
            JSONObject jSONObject = new JSONObject();
            JSONArray jSONArray = new JSONArray();
            int i3 = i2;
            while (true) {
                i = i2 + 200;
                if (i3 >= Math.min(list.size(), i)) {
                    break;
                }
                jSONArray.put(syncRecord(list.get(i3)));
                i3++;
            }
            jSONObject.put("contacts", jSONArray);
            jSONArrayOptJSONArray = post(context, "/api/contacts/sync", jSONObject, true).optJSONArray("contacts");
            if (list.isEmpty()) {
                break;
            }
            i2 = i;
        }
        if (jSONArrayOptJSONArray == null) {
            return 0;
        }
        JSONObject jSONObjectLoadCache = loadCache(context);
        LinkedHashMap<String, JSONObject> linkedHashMap = new LinkedHashMap<>();
        Iterator<String> itKeys = jSONObjectLoadCache.keys();
        while (itKeys.hasNext()) {
            String next = itKeys.next();
            JSONObject jSONObjectOptJSONObject = jSONObjectLoadCache.optJSONObject(next);
            if (jSONObjectOptJSONObject != null) {
                linkedHashMap.put(next, jSONObjectOptJSONObject);
            }
        }
        for (int i4 = 0; i4 < jSONArrayOptJSONArray.length(); i4++) {
            JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i4);
            if (jSONObjectOptJSONObject2 != null) {
                JSONObject jSONObject2 = (JSONObject) linkedHashMap.get(keyFor(jSONObjectOptJSONObject2));
                overlay(linkedHashMap, jSONObjectOptJSONObject2, jSONObject2 == null || jSONObjectOptJSONObject2.optLong("updatedAt") >= jSONObject2.optLong("updatedAt"));
            }
        }
        JSONObject jSONObject3 = new JSONObject();
        for (JSONObject jSONObject4 : linkedHashMap.values()) {
            try {
                jSONObject3.put(keyFor(jSONObject4), jSONObject4);
            } catch (Exception e) {
            }
        }
        saveCache(context, jSONObject3);
        return jSONArrayOptJSONArray.length();
    }

    private static JSONObject syncRecord(JSONObject jSONObject) throws Exception {
        JSONObject jSONObject2 = new JSONObject();
        jSONObject2.put("key", keyFor(jSONObject));
        String[] strArr = {FinderChrome.SORT_NAME, "phone", "email", "organization", "title", "city", "handle", "website", "notes", "source"};
        for (int i = 0; i < 10; i++) {
            String str = strArr[i];
            String strOptString = jSONObject.optString(str, "");
            if (strOptString.isEmpty() && "city".equals(str)) {
                strOptString = locality(jSONObject);
            }
            jSONObject2.put(str, strOptString);
        }
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("confirmedLinks");
        if (jSONArrayOptJSONArray == null) {
            jSONArrayOptJSONArray = jSONObject.optJSONArray("savedLinks");
        }
        if (jSONArrayOptJSONArray == null) {
            jSONArrayOptJSONArray = new JSONArray();
        }
        jSONObject2.put("confirmedLinks", jSONArrayOptJSONArray);
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("deepSearch");
        if (jSONObjectOptJSONObject != null) {
            jSONObject2.put("deepSearch", jSONObjectOptJSONObject);
        }
        jSONObject2.put("updatedAt", jSONObject.optLong("updatedAt", System.currentTimeMillis()));
        return jSONObject2;
    }

    public static void onContactSaved(final Context context, final JSONObject jSONObject) {
        if (paired(context)) {
            new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    DeepSearch.lambda$onContactSaved$7(jSONObject, context);
                }
            }).start();
        }
    }

    static /* synthetic */ void lambda$onContactSaved$7(JSONObject jSONObject, Context context) {
        try {
            JSONObject jSONObject2 = new JSONObject(jSONObject.toString());
            jSONObject2.put("key", keyFor(jSONObject2));
            jSONObject2.put("updatedAt", System.currentTimeMillis());
            ArrayList arrayList = new ArrayList();
            arrayList.add(jSONObject2);
            syncContactsSync(context, arrayList);
        } catch (Exception e) {
        }
    }

    public static void approveWebSession(final Context context, final String str, final Callback callback) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$approveWebSession$8(str, context, callback);
            }
        }).start();
    }

    static /* synthetic */ void lambda$approveWebSession$8(String str, Context context, Callback callback) {
        String strFriendly;
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("code", str.trim().toUpperCase());
            post(context, "/api/web/pair/approve", jSONObject, true);
            callback.done(true, "Web session paired — the browser now shows your contacts.", null);
        } catch (Exception e) {
            if ((e.getMessage() == null ? "" : e.getMessage()).contains("404")) {
                strFriendly = "That code wasn't found or it expired — check the code on the web page.";
            } else {
                strFriendly = friendly(e);
            }
            callback.done(false, strFriendly, null);
        }
    }

    public static void exportContacts(final Context context, final Callback callback) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$exportContacts$9(context, callback);
            }
        }).start();
    }

    static /* synthetic */ void lambda$exportContacts$9(Context context, Callback callback) {
        try {
            JSONObject jSONObjectRequest = request(context, "GET", "/api/contacts/export", null, true);
            callback.done(true, jSONObjectRequest.toString(2), jSONObjectRequest);
        } catch (Exception e) {
            callback.done(false, friendly(e), null);
        }
    }

    public static void deleteAllServerData(final Context context, final Callback callback) {
        new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$deleteAllServerData$10(context, callback);
            }
        }).start();
    }

    static /* synthetic */ void lambda$deleteAllServerData$10(Context context, Callback callback) {
        try {
            JSONObject jSONObjectRequest = request(context, "DELETE", "/api/contacts", null, true);
            saveCache(context, new JSONObject());
            callback.done(true, "Deleted " + jSONObjectRequest.optInt("deletedContacts") + " contacts and " + jSONObjectRequest.optInt("deletedSearches") + " searches from search.eyeknow.app.", jSONObjectRequest);
        } catch (Exception e) {
            callback.done(false, friendly(e), null);
        }
    }

    public static List<JSONObject> searchedRecords(Context context) {
        ArrayList arrayList = new ArrayList();
        JSONObject jSONObjectLoadCache = loadCache(context);
        Iterator<String> itKeys = jSONObjectLoadCache.keys();
        while (itKeys.hasNext()) {
            JSONObject jSONObjectOptJSONObject = jSONObjectLoadCache.optJSONObject(itKeys.next());
            if (jSONObjectOptJSONObject != null && jSONObjectOptJSONObject.optJSONObject("deepSearch") != null) {
                arrayList.add(jSONObjectOptJSONObject);
            }
        }
        arrayList.sort(new Comparator() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda14
            @Override // java.util.Comparator
            public final int compare(Object obj, Object obj2) {
                return ((JSONObject) obj).optString(FinderChrome.SORT_NAME).compareToIgnoreCase(((JSONObject) obj2).optString(FinderChrome.SORT_NAME));
            }
        });
        return arrayList;
    }

    public static void setBulkListener(BulkListener bulkListener2) {
        bulkListener = bulkListener2;
    }

    public static int[] bulkCounts(Context context) {
        JSONObject jSONObjectLoadCache = loadCache(context);
        Iterator<String> itKeys = jSONObjectLoadCache.keys();
        int i = 0;
        int i2 = 0;
        while (itKeys.hasNext()) {
            JSONObject jSONObjectOptJSONObject = jSONObjectLoadCache.optJSONObject(itKeys.next());
            if (jSONObjectOptJSONObject != null && jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "").trim().length() >= 2) {
                i++;
                JSONObject jSONObjectOptJSONObject2 = jSONObjectOptJSONObject.optJSONObject("deepSearch");
                if (jSONObjectOptJSONObject2 == null || jSONObjectOptJSONObject2.optString("id", "").isEmpty()) {
                    i2++;
                }
            }
        }
        if (i == 0) {
            JSONArray jSONArrayContacts = Profile.contacts(context);
            for (int i3 = 0; i3 < jSONArrayContacts.length(); i3++) {
                JSONObject jSONObjectOptJSONObject3 = jSONArrayContacts.optJSONObject(i3);
                if (jSONObjectOptJSONObject3 != null && jSONObjectOptJSONObject3.optString(FinderChrome.SORT_NAME, "").trim().length() >= 2) {
                    i++;
                    JSONObject jSONObjectOptJSONObject4 = jSONObjectOptJSONObject3.optJSONObject("deepSearch");
                    if (jSONObjectOptJSONObject4 == null || jSONObjectOptJSONObject4.optString("id", "").isEmpty()) {
                        i2++;
                    }
                }
            }
        }
        return new int[]{i2, i};
    }

    public static JSONObject bulkState(Context context) {
        try {
            return new JSONObject(Prefs.get(context).getString(KEY_BULK, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static boolean bulkRunning() {
        return bulkThread != null && bulkThread.isAlive();
    }

    public static int bulkRemaining(Context context) {
        JSONArray jSONArrayOptJSONArray = bulkState(context).optJSONArray("queue");
        if (jSONArrayOptJSONArray == null) {
            return 0;
        }
        return jSONArrayOptJSONArray.length();
    }

    public static String bulkSummary(Context context) {
        JSONObject jSONObjectBulkState = bulkState(context);
        int iOptInt = jSONObjectBulkState.optInt("total");
        int iOptInt2 = jSONObjectBulkState.optInt("done");
        int iOptInt3 = jSONObjectBulkState.optInt(SentReplies.FAILED);
        int iBulkRemaining = bulkRemaining(context);
        if (iOptInt == 0 && iBulkRemaining == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (iBulkRemaining > 0 || bulkRunning()) {
            sb.append(jSONObjectBulkState.optBoolean("paused") ? "Paused. " : "Searching… ");
            if (!bulkCurrent.isEmpty()) {
                sb.append("Now: ").append(bulkCurrent).append(". ");
            }
            if (!bulkWaiting.isEmpty()) {
                sb.append(bulkWaiting).append(StringUtils.SPACE);
            }
        } else if (jSONObjectBulkState.optBoolean("cancelled")) {
            sb.append("Cancelled. ");
        } else {
            sb.append("Finished. ");
        }
        sb.append(iOptInt2).append(" done, ").append(iOptInt3).append(" failed, ").append(iBulkRemaining).append(" queued of ").append(iOptInt).append(".");
        if (iBulkRemaining > 0 && !jSONObjectBulkState.optBoolean("paused")) {
            sb.append(" About ").append(Math.max(1L, Math.round((((long) iBulkRemaining) * Math.max(bulkAvgMs, BULK_PACE_MS)) / 60000.0d))).append(" min left at one contact every ~7s.");
        }
        String strOptString = jSONObjectBulkState.optString("lastError", "");
        if (!strOptString.isEmpty() && iOptInt3 > 0) {
            sb.append(" Last failure: ").append(strOptString);
        }
        return sb.toString();
    }

    public static void startBulk(Context context, final boolean z) {
        if (bulkRunning() || !paired(context)) {
            return;
        }
        final Context applicationContext = context.getApplicationContext();
        bulkCancel = false;
        bulkThread = new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.lambda$startBulk$12(applicationContext, z);
            }
        });
        bulkThread.start();
    }

    static /* synthetic */ void lambda$startBulk$12(Context context, boolean z) {
        bulkCurrent = "loading all phone contacts";
        notifyBulk(context);
        List<JSONObject> listMergedContacts = mergedContacts(context);
        bulkCurrent = "uploading " + listMergedContacts.size() + " contacts to search.eyeknow.app";
        notifyBulk(context);
        try {
            syncContactsSync(context, listMergedContacts);
            listMergedContacts = mergedContacts(context);
        } catch (Exception e) {
        }
        JSONArray jSONArray = new JSONArray();
        int i = 0;
        for (JSONObject jSONObject : listMergedContacts) {
            JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("deepSearch");
            boolean z2 = (jSONObjectOptJSONObject == null || jSONObjectOptJSONObject.optString("id", "").isEmpty()) ? false : true;
            if (z || !z2) {
                try {
                    jSONArray.put(syncRecord(jSONObject));
                    i++;
                } catch (Exception e2) {
                }
            }
        }
        try {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("queue", jSONArray);
            jSONObject2.put("total", i);
            jSONObject2.put("done", 0);
            jSONObject2.put(SentReplies.FAILED, 0);
            jSONObject2.put("paused", false);
            jSONObject2.put("cancelled", false);
            jSONObject2.put("lastError", "");
            saveBulk(context, jSONObject2);
        } catch (Exception e3) {
        }
        bulkCurrent = "";
        notifyBulk(context);
        bulkLoop(context);
    }

    public static void pauseBulk(Context context) {
        JSONObject jSONObjectBulkState = bulkState(context);
        try {
            jSONObjectBulkState.put("paused", true);
        } catch (Exception e) {
        }
        saveBulk(context, jSONObjectBulkState);
        notifyBulk(context);
    }

    public static void resumeBulk(Context context) {
        JSONObject jSONObjectBulkState = bulkState(context);
        try {
            jSONObjectBulkState.put("paused", false);
        } catch (Exception e) {
        }
        saveBulk(context, jSONObjectBulkState);
        runBulk(context);
        notifyBulk(context);
    }

    public static void cancelBulk(Context context) {
        bulkCancel = true;
        JSONObject jSONObjectBulkState = bulkState(context);
        try {
            jSONObjectBulkState.put("queue", new JSONArray());
            jSONObjectBulkState.put("paused", false);
            jSONObjectBulkState.put("cancelled", true);
        } catch (Exception e) {
        }
        saveBulk(context, jSONObjectBulkState);
        notifyBulk(context);
    }

    public static void resumeBulkIfPending(Context context) {
        if (!paired(context) || bulkRunning()) {
            return;
        }
        JSONObject jSONObjectBulkState = bulkState(context);
        if (bulkRemaining(context) > 0 && !jSONObjectBulkState.optBoolean("paused") && !jSONObjectBulkState.optBoolean("cancelled")) {
            runBulk(context);
        }
    }

    private static void saveBulk(Context context, JSONObject jSONObject) {
        Prefs.get(context).edit().putString(KEY_BULK, jSONObject.toString()).apply();
    }

    private static void notifyBulk(Context context) {
        final BulkListener bulkListener2 = bulkListener;
        if (bulkListener2 != null) {
            final String strBulkSummary = bulkSummary(context);
            new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    bulkListener2.progress(strBulkSummary);
                }
            });
        }
    }

    private static void runBulk(Context context) {
        if (bulkRunning()) {
            return;
        }
        final Context applicationContext = context.getApplicationContext();
        bulkCancel = false;
        bulkThread = new Thread(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                DeepSearch.bulkLoop(applicationContext);
            }
        });
        bulkThread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:26:0x0067  */
    /* JADX WARN: Code duplicated, block: B:27:0x0069  */
    /* JADX WARN: Code duplicated, block: B:65:0x00bf A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:66:0x0075 A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:70:0x0006 A[EDGE_INSN: B:70:0x0006->B:68:0x0006 BREAK  A[LOOP:1: B:39:0x00dd->B:74:?], SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:74:? A[LOOP:1: B:39:0x00dd->B:74:?, LOOP_END, SYNTHETIC] */
    public static void bulkLoop(final Context context) {
        JSONObject jSONObjectBulkState;
        JSONArray jSONArrayOptJSONArray;
        long j;
        int i = 0;
        long jMax = 0;
        while (!bulkCancel && (jSONArrayOptJSONArray = (jSONObjectBulkState = bulkState(context)).optJSONArray("queue")) != null && jSONArrayOptJSONArray.length() != 0) {
            if (jSONObjectBulkState.optBoolean("paused")) {
                bulkCurrent = "";
                notifyBulk(context);
                sleepQuiet(1000L);
            } else {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(0);
                bulkCurrent = jSONObjectOptJSONObject == null ? "" : jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "");
                notifyBulk(context);
                long jCurrentTimeMillis = System.currentTimeMillis();
                try {
                    // M2: null-check throw was outside the try (uncompilable, uncaught);
                    // restored inside so it takes the failure road below. Jadx also
                    // duplicated the whole catch handling after the pace block, where
                    // it dereferenced the stale/null exception on the success road;
                    // that duplicate is removed, pace below is the shared road.
                    if (jSONObjectOptJSONObject == null) {
                        throw new Exception("queued contact unreadable");
                    }
                    searchContactSync(context, jSONObjectOptJSONObject);
                    popBulk(context, true, "");
                } catch (Exception e) {
                    String message = e.getMessage() == null ? "" : e.getMessage();
                    // M2: condition was inverted in the jadx output (429 popped the
                    // contact as failed; every other error waited out a "rate limit"
                    // and retried the same head forever). Restored intended logic:
                    // 429 waits and retries the same contact; other failures pop it.
                    if (message.contains("429")) {
                        long jRetryAfterSec = retryAfterSec(message);
                        bulkWaiting = "Rate limit reached — resuming in about " + Math.max(1L, Math.round(jRetryAfterSec / 60.0d)) + " min.";
                        notifyBulk(context);
                        long jCurrentTimeMillis2 = System.currentTimeMillis() + (jRetryAfterSec * 1000);
                        // M2: wait-until time check restored (one jadx copy dropped it,
                        // making the wait end only on cancel)
                        while (!bulkCancel && System.currentTimeMillis() < jCurrentTimeMillis2) {
                            sleepQuiet(1000L);
                        }
                        bulkWaiting = "";
                        continue; // M3 parity: smali goto loop head, skips pace block
                    } else {
                        popBulk(context, false, friendly(e));
                    }
                }
                long jCurrentTimeMillis3 = System.currentTimeMillis() - jCurrentTimeMillis;
                jMax += Math.max(jCurrentTimeMillis3, BULK_PACE_MS);
                i++;
                bulkAvgMs = jMax / ((long) i);
                notifyBulk(context);
                j = BULK_PACE_MS - jCurrentTimeMillis3;
                while (!bulkCancel && j > 0) {
                    long jMin = Math.min(j, 500L);
                    sleepQuiet(jMin);
                    j -= jMin;
                    if (bulkState(context).optBoolean("paused")) {
                        break;
                    }
                }
            }
        }
        bulkCurrent = "";
        bulkWaiting = "";
        JSONObject jSONObjectBulkState2 = bulkState(context);
        if (!bulkCancel) {
            jSONObjectBulkState2.optBoolean("cancelled");
        }
        final String strBulkSummary = bulkSummary(context);
        notifyBulk(context);
        if (jSONObjectBulkState2.optInt("total") > 0) {
            new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.DeepSearch$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    Toast.makeText(context, "Deep search all contacts: " + strBulkSummary, 1).show();
                }
            });
        }
        bulkThread = null;
    }

    private static void popBulk(Context context, boolean z, String str) {
        JSONObject jSONObjectBulkState = bulkState(context);
        JSONArray jSONArrayOptJSONArray = jSONObjectBulkState.optJSONArray("queue");
        JSONArray jSONArray = new JSONArray();
        if (jSONArrayOptJSONArray != null) {
            for (int i = 1; i < jSONArrayOptJSONArray.length(); i++) {
                jSONArray.put(jSONArrayOptJSONArray.opt(i));
            }
        }
        try {
            jSONObjectBulkState.put("queue", jSONArray);
            jSONObjectBulkState.put(z ? "done" : SentReplies.FAILED, jSONObjectBulkState.optInt(z ? "done" : SentReplies.FAILED) + 1);
            if (!str.isEmpty()) {
                jSONObjectBulkState.put("lastError", str);
            }
        } catch (Exception e) {
        }
        saveBulk(context, jSONObjectBulkState);
    }

    private static JSONObject findContact(Context context, String str) {
        JSONArray jSONArrayContacts = Profile.contacts(context);
        for (int i = 0; i < jSONArrayContacts.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayContacts.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && str.equalsIgnoreCase(jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "").trim())) {
                return jSONObjectOptJSONObject;
            }
        }
        return null;
    }

    private static long retryAfterSec(String str) {
        Matcher matcher = Pattern.compile("retryAfterSec\"?\\s*:\\s*(\\d+)").matcher(str);
        if (matcher.find()) {
            try {
                return Math.max(5L, Long.parseLong(matcher.group(1)) + 5);
            } catch (Exception e) {
                return 300L;
            }
        }
        return 300L;
    }

    private static void sleepQuiet(long j) {
        try {
            Thread.sleep(j);
        } catch (InterruptedException e) {
        }
    }

    private static void persist(Context context, JSONObject jSONObject) {
        try {
            JSONArray jSONArrayContacts = Profile.contacts(context);
            String strOptString = jSONObject.optString(FinderChrome.SORT_NAME, "");
            for (int i = 0; i < jSONArrayContacts.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayContacts.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && strOptString.equalsIgnoreCase(jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, ""))) {
                    JSONObject jSONObject2 = new JSONObject(jSONObjectOptJSONObject.toString());
                    Iterator<String> itKeys = jSONObject.keys();
                    while (itKeys.hasNext()) {
                        String next = itKeys.next();
                        jSONObject2.put(next, jSONObject.opt(next));
                    }
                    jSONArrayContacts.put(i, jSONObject2);
                    Profile.saveContacts(context, jSONArrayContacts);
                    break;
                }
            }
            JSONObject jSONObjectLoadCache = loadCache(context);
            LinkedHashMap<String, JSONObject> linkedHashMap = new LinkedHashMap<>();
            Iterator<String> itKeys2 = jSONObjectLoadCache.keys();
            while (itKeys2.hasNext()) {
                String next2 = itKeys2.next();
                JSONObject jSONObjectOptJSONObject2 = jSONObjectLoadCache.optJSONObject(next2);
                if (jSONObjectOptJSONObject2 != null) {
                    linkedHashMap.put(next2, jSONObjectOptJSONObject2);
                }
            }
            JSONObject jSONObject3 = new JSONObject(jSONObject.toString());
            jSONObject3.put("key", keyFor(jSONObject3));
            overlay(linkedHashMap, jSONObject3, true);
            JSONObject jSONObject4 = new JSONObject();
            for (JSONObject jSONObject5 : linkedHashMap.values()) {
                jSONObject4.put(keyFor(jSONObject5), jSONObject5);
            }
            saveCache(context, jSONObject4);
            if (paired(context)) {
                ArrayList arrayList = new ArrayList();
                arrayList.add((JSONObject) linkedHashMap.get(keyFor(jSONObject3)));
                try {
                    syncContactsSync(context, arrayList);
                } catch (Exception e) {
                }
            }
        } catch (Exception e2) {
        }
    }

    private static String join(JSONArray jSONArray) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < jSONArray.length(); i++) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(jSONArray.optString(i));
        }
        return sb.toString();
    }

    private static String friendly(Exception exc) {
        String message = exc.getMessage() == null ? "" : exc.getMessage();
        if (message.contains("403")) {
            return "Wrong pairing code.";
        }
        if (message.contains("401")) {
            return "Deep search pairing expired — pair again in Settings → Deep search.";
        }
        return message.contains("429") ? "Rate limit reached — try again later." : "Deep search failed: " + message;
    }

    private static JSONObject post(Context context, String str, JSONObject jSONObject, boolean z) throws Exception {
        return request(context, "POST", str, jSONObject, z);
    }

    private static JSONObject request(Context context, String str, String str2, JSONObject jSONObject, boolean z) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(BASE + str2).openConnection();
        httpURLConnection.setRequestMethod(str);
        httpURLConnection.setConnectTimeout(15000);
        httpURLConnection.setReadTimeout(30000);
        httpURLConnection.setRequestProperty("User-Agent", "ControlDeepSearch/1.0");
        httpURLConnection.setRequestProperty("Content-Type", "application/json");
        if (z) {
            httpURLConnection.setRequestProperty("Authorization", "Bearer " + Prefs.get(context).getString(KEY_TOKEN, ""));
        }
        if (jSONObject != null) {
            httpURLConnection.setDoOutput(true);
            OutputStream outputStream = httpURLConnection.getOutputStream();
            try {
                outputStream.write(jSONObject.toString().getBytes(StandardCharsets.UTF_8));
                if (outputStream != null) {
                    outputStream.close();
                }
            } catch (Throwable th) {
                if (outputStream != null) {
                    try {
                        outputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                }
                throw th;
            }
        }
        int responseCode = httpURLConnection.getResponseCode();
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(responseCode >= 400 ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        while (true) {
            String line = bufferedReader.readLine();
            if (line == null) {
                break;
            }
            sb.append(line);
        }
        if (responseCode >= 400) {
            throw new Exception(responseCode + StringUtils.SPACE + String.valueOf(sb));
        }
        return new JSONObject(sb.toString());
    }
}
