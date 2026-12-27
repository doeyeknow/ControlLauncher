/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ChatStore {
    private static final String FILE_NAME = "chat.json";
    public static final int MAX_PER_CONVERSATION = 2000;
    private static final Comparator<JSONObject> ORDER = new Comparator() { // from class: app.control.launcher.ChatStore$$ExternalSyntheticLambda0
        @Override // java.util.Comparator
        public final int compare(Object obj, Object obj2) {
            return ChatStore.lambda$static$0((JSONObject) obj, (JSONObject) obj2);
        }
    };
    public static final String SEALED_TEXT = "Sealed message — can't open it with this conversation's key.";
    private static File file;
    private static JSONObject root;

    private ChatStore() {
    }

    public static synchronized void wipe(Context context) {
        try {
            new File(context.getFilesDir(), FILE_NAME).delete();
        } catch (Exception e) {
        }
        root = null;
        file = null;
    }

    private static synchronized JSONObject load(Context context) {
        if (root != null) {
            return root;
        }
        file = new File(context.getFilesDir(), FILE_NAME);
        JSONObject jSONObject = null;
        if (file.exists()) {
            try {
                FileInputStream fileInputStream = new FileInputStream(file);
                try {
                    int length = (int) file.length();
                    byte[] bArr = new byte[length];
                    int i = 0;
                    while (i < length) {
                        int i2 = fileInputStream.read(bArr, i, length - i);
                        if (i2 < 0) {
                            break;
                        }
                        i += i2;
                    }
                    JSONObject jSONObject2 = new JSONObject(new String(bArr, 0, i, StandardCharsets.UTF_8));
                    fileInputStream.close();
                    jSONObject = jSONObject2;
                } catch (Throwable th) {
                    try {
                        fileInputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Exception e) {
            }
        }
        if (jSONObject == null) {
            jSONObject = new JSONObject();
        }
        root = jSONObject;
        if (!root.has("threads")) {
            put(root, "threads", new JSONObject());
        }
        return root;
    }

    private static synchronized void save(Context context) {
        load(context);
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file);
            try {
                fileOutputStream.write(root.toString().getBytes(StandardCharsets.UTF_8));
                fileOutputStream.close();
            } catch (Throwable th) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
        }
    }

    public static synchronized List<JSONObject> history(Context context, String str, byte[] bArr) {
        List<JSONObject> listEntries;
        listEntries = entries(load(context), str);
        Iterator<JSONObject> it = listEntries.iterator();
        boolean z = false;
        while (it.hasNext()) {
            if (retryUndecryptable(it.next(), bArr, str)) {
                z = true;
            }
        }
        if (z) {
            save(context);
        }
        return listEntries;
    }

    public static synchronized boolean append(Context context, String str, JSONObject jSONObject) {
        boolean zAppend;
        zAppend = append(load(context), str, jSONObject);
        save(context);
        return zAppend;
    }

    public static synchronized void markSent(Context context, String str, String str2, long j) {
        if (markSent(load(context), str, str2, j)) {
            save(context);
        }
    }

    public static synchronized void markFailed(Context context, String str, String str2) {
        if (markFailed(load(context), str, str2)) {
            save(context);
        }
    }

    public static synchronized JSONObject lastEntry(Context context, String str) {
        List<JSONObject> listEntries;
        listEntries = entries(load(context), str);
        return listEntries.isEmpty() ? null : listEntries.get(listEntries.size() - 1);
    }

    public static JSONObject entry(String str, long j, String str2, boolean z, long j2, String str3, String str4, int i, boolean z2, String str5, String str6, boolean z3, boolean z4, String str7) {
        JSONObject jSONObject = new JSONObject();
        put(jSONObject, "cmid", str == null ? "" : str);
        put(jSONObject, "seq", Long.valueOf(j));
        put(jSONObject, "sender", str2 == null ? "" : str2);
        put(jSONObject, "mine", Boolean.valueOf(z));
        put(jSONObject, "ts", Long.valueOf(j2));
        put(jSONObject, "text", str3 != null ? str3 : "");
        if (str4 != null) {
            put(jSONObject, "wire", str4);
        }
        put(jSONObject, "plainBytes", Integer.valueOf(i));
        put(jSONObject, "coded", Boolean.valueOf(z2));
        if (str5 != null && !str5.isEmpty()) {
            put(jSONObject, "wordNote", str5);
        }
        if (str6 != null && !str6.isEmpty()) {
            put(jSONObject, "ciphertext", str6);
        }
        put(jSONObject, "undecryptable", Boolean.valueOf(z3));
        put(jSONObject, SentReplies.FAILED, Boolean.valueOf(z4));
        if (str7 != null && !str7.isEmpty()) {
            put(jSONObject, "invite", str7);
        }
        return jSONObject;
    }

    public static String dedupKey(JSONObject jSONObject) {
        if (jSONObject == null) {
            return "";
        }
        String strOptString = jSONObject.optString("cmid", "");
        if (!strOptString.isEmpty()) {
            return "cmid:" + strOptString;
        }
        long jOptLong = jSONObject.optLong("seq", 0L);
        if (jOptLong > 0) {
            return "seq:" + jOptLong;
        }
        return "ts:" + jSONObject.optLong("ts", 0L) + ":" + jSONObject.optString("sender", "") + ":" + jSONObject.optString("text", "");
    }

    public static String dedupKey(String str, long j) {
        if (str == null || str.isEmpty()) {
            return j > 0 ? "seq:" + j : "";
        }
        return "cmid:" + str;
    }

    public static boolean sameMessage(JSONObject jSONObject, JSONObject jSONObject2) {
        if (jSONObject == null || jSONObject2 == null) {
            return false;
        }
        String strOptString = jSONObject.optString("cmid", "");
        String strOptString2 = jSONObject2.optString("cmid", "");
        if (!strOptString.isEmpty() && strOptString.equals(strOptString2)) {
            return true;
        }
        long jOptLong = jSONObject.optLong("seq", 0L);
        return jOptLong > 0 && jOptLong == jSONObject2.optLong("seq", 0L);
    }

    private static JSONArray bucket(JSONObject jSONObject, String str) {
        JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("threads");
        if (jSONObjectOptJSONObject == null) {
            jSONObjectOptJSONObject = new JSONObject();
            put(jSONObject, "threads", jSONObjectOptJSONObject);
        }
        JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray(str);
        if (jSONArrayOptJSONArray == null) {
            JSONArray jSONArray = new JSONArray();
            put(jSONObjectOptJSONObject, str, jSONArray);
            return jSONArray;
        }
        return jSONArrayOptJSONArray;
    }

    static /* synthetic */ int lambda$static$0(JSONObject jSONObject, JSONObject jSONObject2) {
        long jOptLong = jSONObject.optLong("seq", 0L);
        long jOptLong2 = jSONObject2.optLong("seq", 0L);
        if (jOptLong > 0 && jOptLong2 > 0 && jOptLong != jOptLong2) {
            return Long.compare(jOptLong, jOptLong2);
        }
        long jOptLong3 = jSONObject.optLong("ts", 0L);
        long jOptLong4 = jSONObject2.optLong("ts", 0L);
        return jOptLong3 != jOptLong4 ? Long.compare(jOptLong3, jOptLong4) : Long.compare(jOptLong, jOptLong2);
    }

    public static List<JSONObject> entries(JSONObject jSONObject, String str) {
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayBucket = bucket(jSONObject, str);
        for (int i = 0; i < jSONArrayBucket.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBucket.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                arrayList.add(jSONObjectOptJSONObject);
            }
        }
        arrayList.sort(ORDER);
        return arrayList;
    }

    public static boolean append(JSONObject jSONObject, String str, JSONObject jSONObject2) {
        if (jSONObject2 == null) {
            return false;
        }
        JSONArray jSONArrayBucket = bucket(jSONObject, str);
        for (int i = 0; i < jSONArrayBucket.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBucket.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && sameMessage(jSONObjectOptJSONObject, jSONObject2)) {
                merge(jSONObjectOptJSONObject, jSONObject2);
                sortBucket(jSONArrayBucket);
                return false;
            }
        }
        jSONArrayBucket.put(jSONObject2);
        sortBucket(jSONArrayBucket);
        while (jSONArrayBucket.length() > 2000) {
            jSONArrayBucket.remove(0);
        }
        return true;
    }

    private static void merge(JSONObject jSONObject, JSONObject jSONObject2) {
        long jOptLong = jSONObject2.optLong("seq", 0L);
        if (jOptLong > 0) {
            put(jSONObject, "seq", Long.valueOf(jOptLong));
        }
        if (!jSONObject2.optBoolean("undecryptable", false)) {
            put(jSONObject, "text", jSONObject2.optString("text", ""));
            if (jSONObject2.has("wire")) {
                put(jSONObject, "wire", jSONObject2.optString("wire", ""));
            }
            put(jSONObject, "plainBytes", Integer.valueOf(jSONObject2.optInt("plainBytes", -1)));
            put(jSONObject, "coded", Boolean.valueOf(jSONObject2.optBoolean("coded", false)));
            if (jSONObject2.has("wordNote")) {
                put(jSONObject, "wordNote", jSONObject2.optString("wordNote", ""));
            } else {
                jSONObject.remove("wordNote");
            }
            if (jSONObject2.has("invite")) {
                put(jSONObject, "invite", jSONObject2.optString("invite", ""));
            }
            put(jSONObject, "undecryptable", false);
            jSONObject.remove("ciphertext");
        }
        if (!jSONObject2.optBoolean(SentReplies.FAILED, false)) {
            put(jSONObject, SentReplies.FAILED, false);
        }
    }

    private static void sortBucket(JSONArray jSONArray) {
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                arrayList.add(jSONObjectOptJSONObject);
            }
        }
        arrayList.sort(ORDER);
        while (jSONArray.length() > 0) {
            jSONArray.remove(jSONArray.length() - 1);
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            jSONArray.put((JSONObject) it.next());
        }
    }

    public static boolean markSent(JSONObject jSONObject, String str, String str2, long j) {
        JSONObject jSONObjectFindByCmid = findByCmid(jSONObject, str, str2);
        if (jSONObjectFindByCmid == null) {
            return false;
        }
        if (j > 0) {
            put(jSONObjectFindByCmid, "seq", Long.valueOf(j));
        }
        put(jSONObjectFindByCmid, SentReplies.FAILED, false);
        sortBucket(bucket(jSONObject, str));
        return true;
    }

    public static boolean markFailed(JSONObject jSONObject, String str, String str2) {
        JSONObject jSONObjectFindByCmid = findByCmid(jSONObject, str, str2);
        if (jSONObjectFindByCmid == null) {
            return false;
        }
        put(jSONObjectFindByCmid, SentReplies.FAILED, true);
        return true;
    }

    private static JSONObject findByCmid(JSONObject jSONObject, String str, String str2) {
        if (str2 == null || str2.isEmpty()) {
            return null;
        }
        JSONArray jSONArrayBucket = bucket(jSONObject, str);
        for (int i = 0; i < jSONArrayBucket.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBucket.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && str2.equals(jSONObjectOptJSONObject.optString("cmid", ""))) {
                return jSONObjectOptJSONObject;
            }
        }
        return null;
    }

    public static boolean retryUndecryptable(JSONObject jSONObject, byte[] bArr, String str) {
        String str2;
        if (jSONObject == null || !jSONObject.optBoolean("undecryptable", false)) {
            return false;
        }
        String strOptString = jSONObject.optString("ciphertext", "");
        if (strOptString.isEmpty()) {
            return false;
        }
        try {
            if (bArr == null) {
                str2 = new String(RelayKeys.b64StdDecode(strOptString), StandardCharsets.UTF_8);
            } else {
                str2 = new String(RelayCrypto.open(bArr, strOptString), StandardCharsets.UTF_8);
            }
            Decoded decodedDecodePlain = decodePlain(str2);
            put(jSONObject, "text", decodedDecodePlain.text);
            if (decodedDecodePlain.wire != null) {
                put(jSONObject, "wire", decodedDecodePlain.wire);
            }
            put(jSONObject, "coded", Boolean.valueOf(decodedDecodePlain.coded));
            put(jSONObject, "plainBytes", Integer.valueOf(decodedDecodePlain.wordNote != null ? -1 : decodedDecodePlain.text.getBytes(StandardCharsets.UTF_8).length));
            if (decodedDecodePlain.wordNote != null && !decodedDecodePlain.wordNote.isEmpty()) {
                put(jSONObject, "wordNote", decodedDecodePlain.wordNote);
            } else {
                jSONObject.remove("wordNote");
            }
            if (decodedDecodePlain.invite != null) {
                put(jSONObject, "invite", decodedDecodePlain.invite.toJson().toString());
            }
            put(jSONObject, "undecryptable", false);
            jSONObject.remove("ciphertext");
            return true;
        } catch (Exception e) {
            put(jSONObject, "text", SEALED_TEXT);
            return false;
        }
    }

    private static final class Decoded {
        final boolean coded;
        final KeyInvite.Invite invite;
        final String text;
        final String wire;
        final String wordNote;

        Decoded(String str, String str2, boolean z, String str3, KeyInvite.Invite invite) {
            this.text = str;
            this.wire = str2;
            this.coded = z;
            this.wordNote = str3;
            this.invite = invite;
        }
    }

    private static Decoded decodePlain(String str) {
        String strDisplayBody;
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("invite".equals(jSONObject.optString(FinderChrome.SORT_TYPE))) {
                KeyInvite.Invite inviteFromJson = KeyInvite.fromJson(jSONObject.optJSONObject("invite"));
                if (inviteFromJson == null) {
                    strDisplayBody = "Key invite — couldn't read it.";
                } else {
                    strDisplayBody = inviteFromJson.displayBody();
                }
                return new Decoded(strDisplayBody, "Key invite (sealed in DM)", false, null, inviteFromJson);
            }
            if ("text".equals(jSONObject.optString(FinderChrome.SORT_TYPE))) {
                if (jSONObject.has("w")) {
                    String strOptString = jSONObject.optString("w", "");
                    WordDict.Result resultDecodeCoded = WordDict.decodeCoded(strOptString, jSONObject.has("wdt") ? jSONObject.optString("wdt", "") : null);
                    return new Decoded(resultDecodeCoded.text, strOptString, true, resultDecodeCoded.note, null);
                }
                String strOptString2 = jSONObject.optString("text", "");
                int iOptInt = jSONObject.optInt("wd", 0);
                WordDict.Result resultDecodeMarked = WordDict.decodeMarked(strOptString2, iOptInt, jSONObject.has("wdt") ? jSONObject.optString("wdt", "") : null);
                return new Decoded(resultDecodeMarked.text, strOptString2, iOptInt > 0, resultDecodeMarked.note, null);
            }
            return new Decoded(str, str, false, null, null);
        } catch (Exception e) {
            // M2: unparseable plain payload falls back to raw text, same as unknown type above
            return new Decoded(str, str, false, null, null);
        }
    }

    public static String preview(JSONObject jSONObject) {
        String strOptString;
        if (jSONObject == null) {
            return "";
        }
        KeyInvite.Invite inviteFromJsonText = KeyInvite.fromJsonText(jSONObject.optString("invite", ""));
        if (inviteFromJsonText == null) {
            strOptString = jSONObject.optString("text", "");
        } else {
            strOptString = "Key invite: " + inviteFromJsonText.displayTitle();
        }
        if (jSONObject.optBoolean(SentReplies.FAILED, false)) {
            strOptString = "Not sent: " + strOptString;
        }
        String strTrim = strOptString.replace('\n', ' ').trim();
        if (strTrim.length() <= 48) {
            return strTrim;
        }
        return strTrim.substring(0, 48) + "…";
    }

    private static void put(JSONObject jSONObject, String str, Object obj) {
        try {
            jSONObject.put(str, obj);
        } catch (Exception e) {
        }
    }
}
