/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class SentReplies {
    public static final String FAILED = "failed";
    private static final String KEY = "entries";
    private static final int MAX = 200;
    public static final String PENDING = "pending";
    public static final long PENDING_STALE_MS = 180000;
    private static final String PREFS = "sent_replies";
    public static final String SENT = "sent";

    /* JADX INFO: Access modifiers changed from: private */
    interface Edit {
        void apply(JSONObject jSONObject) throws Exception;
    }

    public static final class Entry {
        public String address;
        public String appName;
        public String body;
        public String contact;
        public String error;
        public long id;
        public String kind;
        public String notifKey;
        public int partsLeft;
        public String pkg;
        public String state;
        public long time;
    }

    private SentReplies() {
    }

    public static synchronized Entry add(Context context, String str, String str2, String str3, String str4, String str5, String str6, String str7, String str8, int i) {
        Entry entry;
        entry = new Entry();
        entry.id = (System.currentTimeMillis() * 1000) + ((long) (Math.random() * 1000.0d));
        entry.time = System.currentTimeMillis();
        entry.kind = str;
        entry.address = str2 == null ? "" : str2;
        entry.pkg = str3 == null ? "" : str3;
        entry.appName = str4 == null ? "" : str4;
        entry.contact = str5 == null ? "" : str5;
        entry.notifKey = str6 == null ? "" : str6;
        entry.body = str7 == null ? "" : str7;
        entry.state = str8;
        entry.error = "";
        entry.partsLeft = i;
        try {
            JSONArray jSONArray = new JSONArray();
            jSONArray.put(toJson(entry));
            JSONArray jSONArrayRaw = raw(context);
            for (int i2 = 0; i2 < jSONArrayRaw.length() && jSONArray.length() < 200; i2++) {
                jSONArray.put(jSONArrayRaw.getJSONObject(i2));
            }
            save(context, jSONArray);
        } catch (Exception e) {
        }
        return entry;
    }

    public static synchronized List<Entry> list(Context context) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                arrayList.add(fromJson(jSONArrayRaw.getJSONObject(i)));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static synchronized boolean recentSentMatch(Context context, String str, String str2) {
        if (str2 != null) {
            if (!str2.trim().isEmpty()) {
                String strTrim = str2.trim();
                long jCurrentTimeMillis = System.currentTimeMillis() - 600000;
                for (Entry entry : list(context)) {
                    if (entry.time >= jCurrentTimeMillis && !FAILED.equals(entry.state) && (str == null || str.isEmpty() || entry.pkg == null || entry.pkg.isEmpty() || str.equals(entry.pkg))) {
                        String strTrim2 = entry.body == null ? "" : entry.body.trim();
                        if (!strTrim2.isEmpty() && (strTrim.equals(strTrim2) || strTrim.endsWith(strTrim2) || strTrim2.endsWith(strTrim))) {
                            return true;
                        }
                    }
                }
                return false;
            }
        }
        return false;
    }

    public static synchronized void setState(Context context, long j, final String str, final String str2) {
        update(context, j, new Edit() { // from class: app.control.launcher.SentReplies$$ExternalSyntheticLambda0
            @Override // app.control.launcher.SentReplies.Edit
            public final void apply(JSONObject jSONObject) throws Exception {
                SentReplies.lambda$setState$0(str, str2, jSONObject);
            }
        });
    }

    static /* synthetic */ void lambda$setState$0(String str, String str2, JSONObject jSONObject) throws Exception {
        jSONObject.put("state", str);
        if (str2 == null) {
            str2 = "";
        }
        jSONObject.put("error", str2);
        jSONObject.put("partsLeft", 0);
    }

    public static synchronized void partResult(Context context, long j, final boolean z, final String str) {
        update(context, j, new Edit() { // from class: app.control.launcher.SentReplies$$ExternalSyntheticLambda1
            @Override // app.control.launcher.SentReplies.Edit
            public final void apply(JSONObject jSONObject) throws Exception {
                SentReplies.lambda$partResult$1(z, str, jSONObject);
            }
        });
    }

    static /* synthetic */ void lambda$partResult$1(boolean z, String str, JSONObject jSONObject) throws Exception {
        if (!z) {
            jSONObject.put("state", FAILED);
            if (str == null) {
                str = "Send failed";
            }
            jSONObject.put("error", str);
            jSONObject.put("partsLeft", 0);
            return;
        }
        if (FAILED.equals(jSONObject.optString("state"))) {
            return;
        }
        int iOptInt = jSONObject.optInt("partsLeft", 1) - 1;
        jSONObject.put("partsLeft", Math.max(0, iOptInt));
        if (iOptInt <= 0) {
            jSONObject.put("state", SENT);
            jSONObject.put("error", "");
        }
    }

    public static String effectiveState(Entry entry) {
        if (PENDING.equals(entry.state) && System.currentTimeMillis() - entry.time > 180000) {
            return FAILED;
        }
        return entry.state;
    }

    public static String effectiveError(Entry entry) {
        if (PENDING.equals(entry.state) && System.currentTimeMillis() - entry.time > 180000) {
            return "No result came back from the phone radio";
        }
        return entry.error;
    }

    private static void update(Context context, long j, Edit edit) {
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                if (jSONObject.optLong("id") == j) {
                    edit.apply(jSONObject);
                    break;
                }
            }
            save(context, jSONArrayRaw);
        } catch (Exception e) {
        }
    }

    private static JSONObject toJson(Entry entry) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("id", entry.id);
        jSONObject.put("time", entry.time);
        jSONObject.put("kind", entry.kind);
        jSONObject.put("address", entry.address);
        jSONObject.put("pkg", entry.pkg);
        jSONObject.put("appName", entry.appName);
        jSONObject.put(AudioKeyListenActivity.EXPECT_CONTACT, entry.contact);
        jSONObject.put("notifKey", entry.notifKey);
        jSONObject.put(SceneStats.EL_BODY, entry.body);
        jSONObject.put("state", entry.state);
        jSONObject.put("error", entry.error);
        jSONObject.put("partsLeft", entry.partsLeft);
        return jSONObject;
    }

    private static Entry fromJson(JSONObject jSONObject) {
        Entry entry = new Entry();
        entry.id = jSONObject.optLong("id");
        entry.time = jSONObject.optLong("time");
        entry.kind = jSONObject.optString("kind");
        entry.address = jSONObject.optString("address");
        entry.pkg = jSONObject.optString("pkg");
        entry.appName = jSONObject.optString("appName");
        entry.contact = jSONObject.optString(AudioKeyListenActivity.EXPECT_CONTACT);
        entry.notifKey = jSONObject.optString("notifKey");
        entry.body = jSONObject.optString(SceneStats.EL_BODY);
        entry.state = jSONObject.optString("state", SENT);
        entry.error = jSONObject.optString("error");
        entry.partsLeft = jSONObject.optInt("partsLeft");
        return entry;
    }

    private static JSONArray raw(Context context) throws Exception {
        String string = context.getSharedPreferences(PREFS, 0).getString(KEY, "[]");
        return new JSONArray(string != null ? string : "[]");
    }

    private static void save(Context context, JSONArray jSONArray) {
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY, jSONArray.toString()).apply();
    }
}
