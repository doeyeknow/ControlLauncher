/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ChannelSubscriptions {
    private static final String KEY = "subscriptions";

    private ChannelSubscriptions() {
    }

    public static TreeSet<Integer> subscribed(Context context) {
        JSONArray jSONArrayOptJSONArray = Profile.load(context).optJSONArray(KEY);
        ArrayList arrayList = new ArrayList();
        if (jSONArrayOptJSONArray != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                arrayList.add(Integer.valueOf(jSONArrayOptJSONArray.optInt(i, -1)));
            }
        }
        return SubscriptionPolicy.normalizeSet(arrayList);
    }

    public static boolean isSubscribed(Context context, int i) {
        return subscribed(context).contains(Integer.valueOf(i));
    }

    public static void setSubscribed(Context context, int i, boolean z) {
        TreeSet<Integer> treeSet = SubscriptionPolicy.toggle(subscribed(context), i, z);
        JSONArray jSONArray = new JSONArray();
        Iterator<Integer> it = treeSet.iterator();
        while (it.hasNext()) {
            jSONArray.put(it.next().intValue());
        }
        try {
            Profile.load(context).put(KEY, jSONArray);
        } catch (Exception e) {
        }
        Profile.save(context);
    }

    public static int unplayedCount(Context context, JSONObject jSONObject) {
        int i = 0;
        if (context == null || jSONObject == null) {
            return 0;
        }
        for (JSONObject jSONObject2 : WalkieStore.thread(context, Profile.slotIdentity(jSONObject))) {
            if (!HistoryRule.isMine(jSONObject2) && !HistoryRule.isPlayed(jSONObject2)) {
                i++;
            }
        }
        return i;
    }

    public static int unplayedTotalExcept(Context context, int i) {
        int iUnplayedCount = 0;
        if (context == null) {
            return 0;
        }
        for (int i2 = 1; i2 <= 50; i2++) {
            if (i2 != i) {
                iUnplayedCount += unplayedCount(context, Profile.slot(context, i2));
            }
        }
        return iUnplayedCount;
    }
}
