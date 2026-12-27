/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class WalkieStore {
    private static final String BRIDGE_SEEN_KEY = "bridgeSeen";
    private static final String FILE_NAME = "walkie.json";
    private static final int MAX_BRIDGE_SEEN = 500;
    private static final int MAX_THREAD = 200;
    private static File file;
    private static JSONObject root;

    private WalkieStore() {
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
        if (!root.has("outbox")) {
            put(root, "outbox", new JSONObject());
        }
        return root;
    }

    public static synchronized void saveNow(Context context) {
        load(context);
        save(context);
    }

    private static void put(JSONObject jSONObject, String str, Object obj) {
        try {
            jSONObject.put(str, obj);
        } catch (Exception e) {
        }
    }

    private static synchronized void save(Context context) {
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

    private static JSONArray bucket(Context context, String str, String str2) {
        JSONObject jSONObjectOptJSONObject = load(context).optJSONObject(str);
        JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject != null ? jSONObjectOptJSONObject.optJSONArray(str2) : null;
        if (jSONArrayOptJSONArray == null) {
            jSONArrayOptJSONArray = new JSONArray();
            if (jSONObjectOptJSONObject != null) {
                put(jSONObjectOptJSONObject, str2, jSONArrayOptJSONArray);
            }
        }
        return jSONArrayOptJSONArray;
    }

    public static synchronized List<JSONObject> thread(Context context, String str) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        JSONArray jSONArrayBucket = bucket(context, "threads", str);
        for (int i = 0; i < jSONArrayBucket.length(); i++) {
            RescueGuards.addIfNotNull(arrayList, jSONArrayBucket.optJSONObject(i));
        }
        return arrayList;
    }

    public static synchronized void append(Context context, String str, JSONObject jSONObject) {
        JSONArray jSONArrayBucket = bucket(context, "threads", str);
        jSONArrayBucket.put(jSONObject);
        while (jSONArrayBucket.length() > 200) {
            jSONArrayBucket.remove(0);
        }
        save(context);
    }

    public static synchronized boolean hasCmid(Context context, String str, String str2) {
        if (str2 != null) {
            if (!str2.isEmpty()) {
                return RelayIngest.alreadyStored(thread(context, str), str2);
            }
        }
        return false;
    }

    public static JSONObject entry(String str, String str2, String str3, String str4, int i, String str5, boolean z, String str6) {
        JSONObject jSONObject = new JSONObject();
        put(jSONObject, "ts", Long.valueOf(System.currentTimeMillis()));
        put(jSONObject, "kind", str);
        put(jSONObject, "from", str2);
        if (str3 == null) {
            str3 = "";
        }
        put(jSONObject, "text", str3);
        if (str4 == null) {
            str4 = "";
        }
        put(jSONObject, "mxc", str4);
        put(jSONObject, "samples", Integer.valueOf(i));
        if (str5 == null) {
            str5 = "";
        }
        put(jSONObject, "road", str5);
        put(jSONObject, "mine", Boolean.valueOf(z));
        if (str6 == null) {
            str6 = SentReplies.SENT;
        }
        put(jSONObject, "state", str6);
        put(jSONObject, "played", false);
        return jSONObject;
    }

    public static void stampWire(JSONObject jSONObject, String str, int i, boolean z) {
        if (jSONObject == null || str == null) {
            return;
        }
        put(jSONObject, "wire", str);
        put(jSONObject, "plainBytes", Integer.valueOf(i));
        put(jSONObject, "coded", Boolean.valueOf(z));
    }

    public static boolean hasWire(JSONObject jSONObject) {
        return jSONObject != null && jSONObject.has("wire");
    }

    public static synchronized boolean hasForwardedBid(Context context, String str) {
        if (str != null) {
            if (!str.isEmpty()) {
                JSONArray jSONArrayOptJSONArray = load(context).optJSONArray(BRIDGE_SEEN_KEY);
                if (jSONArrayOptJSONArray == null) {
                    return false;
                }
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    if (str.equals(jSONArrayOptJSONArray.optString(i, ""))) {
                        return true;
                    }
                }
                return false;
            }
        }
        return false;
    }

    public static synchronized void noteForwardedBid(Context context, String str) {
        if (str != null) {
            if (!str.isEmpty()) {
                JSONArray jSONArrayOptJSONArray = load(context).optJSONArray(BRIDGE_SEEN_KEY);
                if (jSONArrayOptJSONArray == null) {
                    jSONArrayOptJSONArray = new JSONArray();
                    put(load(context), BRIDGE_SEEN_KEY, jSONArrayOptJSONArray);
                }
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    if (str.equals(jSONArrayOptJSONArray.optString(i, ""))) {
                        return;
                    }
                }
                jSONArrayOptJSONArray.put(str);
                while (jSONArrayOptJSONArray.length() > 500) {
                    jSONArrayOptJSONArray.remove(0);
                }
                save(context);
            }
        }
    }

    public static synchronized void queueText(Context context, String str, String str2) {
        queueText(context, str, System.currentTimeMillis(), str2, false);
    }

    public static synchronized void queueText(Context context, String str, long j, String str2) {
        queueText(context, str, j, str2, false);
    }

    public static synchronized void queueText(Context context, String str, long j, String str2, boolean z) {
        JSONObject jSONObject = new JSONObject();
        put(jSONObject, "ts", Long.valueOf(j));
        put(jSONObject, "text", str2);
        if (z) {
            put(jSONObject, "ld", true);
        }
        bucket(context, "outbox", str).put(jSONObject);
        save(context);
    }

    public static synchronized List<JSONObject> outbox(Context context, String str) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        JSONArray jSONArrayBucket = bucket(context, "outbox", str);
        for (int i = 0; i < jSONArrayBucket.length(); i++) {
            RescueGuards.addIfNotNull(arrayList, jSONArrayBucket.optJSONObject(i));
        }
        return arrayList;
    }

    public static synchronized void removeQueued(Context context, String str, long j) {
        JSONArray jSONArrayBucket = bucket(context, "outbox", str);
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < jSONArrayBucket.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayBucket.optJSONObject(i);
            if (jSONObjectOptJSONObject == null || jSONObjectOptJSONObject.optLong("ts") != j) {
                jSONArray.put(jSONObjectOptJSONObject);
            }
        }
        JSONObject jSONObjectOptJSONObject2 = load(context).optJSONObject("outbox");
        if (jSONObjectOptJSONObject2 != null) {
            put(jSONObjectOptJSONObject2, str, jSONArray);
        }
        save(context);
    }
}
