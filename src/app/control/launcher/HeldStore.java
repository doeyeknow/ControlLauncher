/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class HeldStore {
    private static final String FILE = "held_store";
    private static final String KEY = "held";
    private static final int MAX = 100;

    public static final class Held {
        public final String pkg;
        public final String text;
        public final long time;
        public final String title;

        Held(String str, String str2, String str3, long j) {
            this.pkg = str;
            this.title = str2;
            this.text = str3;
            this.time = j;
        }
    }

    private HeldStore() {
    }

    public static synchronized void add(Context context, String str, String str2, String str3) {
        try {
            JSONArray jSONArrayRaw = raw(context);
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("pkg", str);
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put("title", str2);
            if (str3 == null) {
                str3 = "";
            }
            jSONObject.put("text", str3);
            jSONObject.put("time", System.currentTimeMillis());
            JSONArray jSONArray = new JSONArray();
            jSONArray.put(jSONObject);
            for (int i = 0; i < jSONArrayRaw.length() && jSONArray.length() < 100; i++) {
                jSONArray.put(jSONArrayRaw.get(i));
            }
            save(context, jSONArray);
        } catch (Exception e) {
        }
    }

    public static synchronized List<Held> list(Context context) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                arrayList.add(new Held(jSONObject.optString("pkg"), jSONObject.optString("title"), jSONObject.optString("text"), jSONObject.optLong("time")));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static int count(Context context) {
        try {
            return raw(context).length();
        } catch (Exception e) {
            return 0;
        }
    }

    public static synchronized void clear(Context context) {
        save(context, new JSONArray());
    }

    private static JSONArray raw(Context context) throws Exception {
        String string = context.getSharedPreferences(FILE, 0).getString(KEY, "[]");
        return new JSONArray(string != null ? string : "[]");
    }

    private static void save(Context context, JSONArray jSONArray) {
        context.getSharedPreferences(FILE, 0).edit().putString(KEY, jSONArray.toString()).apply();
    }
}
