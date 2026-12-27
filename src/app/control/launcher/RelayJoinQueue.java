/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class RelayJoinQueue {
    public static final String KEY_QUEUE = "relay_join_queue";
    private static boolean flushing;

    public static final class Entry {
        public int attempts;
        public final String channelId;
        public final long createdAtMs;
        public final String memberPub;

        Entry(String str, String str2, long j, int i) {
            this.channelId = str;
            this.memberPub = str2;
            this.createdAtMs = j;
            this.attempts = i;
        }
    }

    private RelayJoinQueue() {
    }

    public static List<Entry> enqueue(List<Entry> list, String str, String str2, long j) {
        ArrayList<Entry> arrayList = list == null ? new ArrayList() : new ArrayList(list);
        if (str == null || str.isEmpty() || !RelayMembership.isRelayPub(str2)) {
            return arrayList;
        }
        for (Entry entry : arrayList) {
            if (entry.channelId.equals(str) && entry.memberPub.equals(str2)) {
                return arrayList;
            }
        }
        arrayList.add(new Entry(str, str2, j, 0));
        return arrayList;
    }

    public static List<Entry> applyOutcome(List<Entry> list, Entry entry, boolean z) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (Entry entry2 : list) {
            if (entry2.channelId.equals(entry.channelId) && entry2.memberPub.equals(entry.memberPub)) {
                if (!z) {
                    entry2.attempts++;
                    arrayList.add(entry2);
                }
            } else {
                arrayList.add(entry2);
            }
        }
        return arrayList;
    }

    public static String serialize(List<Entry> list) {
        JSONArray jSONArray = new JSONArray();
        if (list != null) {
            try {
                for (Entry entry : list) {
                    JSONObject jSONObject = new JSONObject();
                    jSONObject.put("channelId", entry.channelId);
                    jSONObject.put("memberPub", entry.memberPub);
                    jSONObject.put("createdAtMs", entry.createdAtMs);
                    jSONObject.put("attempts", entry.attempts);
                    jSONArray.put(jSONObject);
                }
            } catch (Exception e) {
            }
        }
        return jSONArray.toString();
    }

    public static List<Entry> deserialize(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null || str.isEmpty()) {
            return arrayList;
        }
        try {
            JSONArray jSONArray = new JSONArray(str);
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    String strOptString = jSONObjectOptJSONObject.optString("channelId", "");
                    String strOptString2 = jSONObjectOptJSONObject.optString("memberPub", "");
                    if (!strOptString.isEmpty() && RelayMembership.isRelayPub(strOptString2)) {
                        arrayList.add(new Entry(strOptString, strOptString2, jSONObjectOptJSONObject.optLong("createdAtMs", 0L), jSONObjectOptJSONObject.optInt("attempts", 0)));
                    }
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static synchronized List<Entry> load(Context context) {
        return deserialize(Prefs.get(context).getString(KEY_QUEUE, ""));
    }

    private static synchronized void save(Context context, List<Entry> list) {
        Prefs.get(context).edit().putString(KEY_QUEUE, serialize(list)).apply();
    }

    public static void enqueue(Context context, String str, String str2) {
        save(context, enqueue(load(context), str, str2, System.currentTimeMillis()));
        flush(context);
    }

    public static void flush(final Context context) {
        synchronized (RelayJoinQueue.class) {
            if (flushing) {
                return;
            }
            List<Entry> listLoad = load(context);
            if (listLoad.isEmpty()) {
                return;
            }
            flushing = true;
            RelayClient.ensureRegistered(context);
            final int[] iArr = {listLoad.size()};
            for (final Entry entry : listLoad) {
                RelayClient.addMember(context, entry.channelId, entry.memberPub, new RelayClient.Cb<Boolean>() { // from class: app.control.launcher.RelayJoinQueue.1
                    @Override // app.control.launcher.RelayClient.Cb
                    public void ok(Boolean bool) {
                        RelayJoinQueue.finish(context, entry, true, iArr);
                    }

                    @Override // app.control.launcher.RelayClient.Cb
                    public void err(String str, String str2) {
                        RelayJoinQueue.finish(context, entry, false, iArr);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void finish(Context context, Entry entry, boolean z, int[] iArr) {
        synchronized (RelayJoinQueue.class) {
            save(context, applyOutcome(load(context), entry, z));
            int i = iArr[0] - 1;
            iArr[0] = i;
            if (i <= 0) {
                flushing = false;
            }
        }
    }
}
