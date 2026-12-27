/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class NotificationFeedStore {
    private static final String KEY = "entries";
    private static final int MAX = 500;
    private static final String PREFS = "notification_feed";

    public static final class Entry {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        public final String f11app;
        public final String category;
        public final boolean hasReply;
        public final boolean held;
        public final String key;
        public final String pkg;
        public final String text;
        public final long time;
        public final String title;

        Entry(long j, String str, String str2, String str3, String str4, String str5, boolean z, String str6) {
            this(j, str, str2, str3, str4, str5, z, str6, false);
        }

        Entry(long j, String str, String str2, String str3, String str4, String str5, boolean z, String str6, boolean z2) {
            this.time = j;
            this.key = str;
            this.pkg = str2;
            this.f11app = str3;
            this.title = str4;
            this.text = str5;
            this.held = z;
            this.category = str6 == null ? "" : str6;
            this.hasReply = z2;
        }
    }

    private NotificationFeedStore() {
    }

    public static synchronized void record(Context context, String str, long j, String str2, String str3, String str4, boolean z, String str5) {
        record(context, str, j, str2, str3, str4, z, str5, false);
    }

    public static synchronized void record(Context context, String str, long j, String str2, String str3, String str4, boolean z, String str5, boolean z2) {
        try {
            JSONArray jSONArrayRaw = raw(context);
            JSONArray jSONArray = new JSONArray();
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("time", System.currentTimeMillis());
            jSONObject.put("postTime", j);
            jSONObject.put("key", str == null ? "" : str);
            jSONObject.put("pkg", str2 == null ? "" : str2);
            jSONObject.put("title", str3 == null ? "" : str3);
            jSONObject.put("text", str4 == null ? "" : str4);
            jSONObject.put("held", z);
            jSONObject.put("category", str5 == null ? "" : str5);
            jSONObject.put("hasReply", z2);
            jSONArray.put(jSONObject);
            for (int i = 0; i < jSONArrayRaw.length() && jSONArray.length() < 500; i++) {
                JSONObject jSONObject2 = jSONArrayRaw.getJSONObject(i);
                if (!jSONObject.optString("key").equals(jSONObject2.optString("key"))) {
                    jSONArray.put(jSONObject2);
                }
            }
            save(context, jSONArray);
        } catch (Exception e) {
        }
    }

    public static synchronized List<Entry> list(Context context) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                String strOptString = jSONObject.optString("pkg");
                arrayList.add(new Entry(jSONObject.optLong("time"), jSONObject.optString("key"), strOptString, InstalledApps.label(context, strOptString), jSONObject.optString("title"), jSONObject.optString("text"), jSONObject.optBoolean("held"), jSONObject.optString("category"), jSONObject.optBoolean("hasReply")));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static synchronized void deleteByKey(Context context, String str) {
        if (str != null) {
            if (!str.isEmpty()) {
                try {
                    JSONArray jSONArrayRaw = raw(context);
                    JSONArray jSONArray = new JSONArray();
                    for (int i = 0; i < jSONArrayRaw.length(); i++) {
                        JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                        if (!str.equals(jSONObject.optString("key"))) {
                            jSONArray.put(jSONObject);
                        }
                    }
                    save(context, jSONArray);
                } catch (Exception e) {
                }
            }
        }
    }

    public static synchronized int count(Context context) {
        try {
            return raw(context).length(); // M2: jadx moved this out of the try
        } catch (Exception e) {
            return 0;
        }
    }

    public static synchronized void clear(Context context) {
        save(context, new JSONArray());
    }

    public static synchronized void wipe(Context context) {
        context.getSharedPreferences(PREFS, 0).edit().clear().apply();
    }

    private static JSONArray raw(Context context) throws Exception {
        String string = context.getSharedPreferences(PREFS, 0).getString(KEY, "[]");
        return new JSONArray(string != null ? string : "[]");
    }

    private static void save(Context context, JSONArray jSONArray) {
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY, jSONArray.toString()).apply();
    }
}
