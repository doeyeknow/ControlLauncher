/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;
import org.json.JSONObject;

public final class HistoryRule {
    private HistoryRule() {
    }

    public static boolean isPlayed(JSONObject jSONObject) {
        return jSONObject != null && jSONObject.optBoolean("played", false);
    }

    public static boolean isMine(JSONObject jSONObject) {
        return jSONObject != null && jSONObject.optBoolean("mine", false);
    }

    public static boolean showsInThread(JSONObject jSONObject) {
        return isMine(jSONObject) || !isPlayed(jSONObject);
    }

    public static boolean showsInHistory(JSONObject jSONObject) {
        return !isMine(jSONObject) && isPlayed(jSONObject);
    }

    public static boolean markPlayed(JSONObject jSONObject) {
        if (jSONObject == null || isMine(jSONObject) || isPlayed(jSONObject)) {
            return false;
        }
        try {
            jSONObject.put("played", true);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void split(List<JSONObject> list, List<JSONObject> list2, List<JSONObject> list3) {
        list2.clear();
        list3.clear();
        if (list == null) {
            return;
        }
        for (JSONObject jSONObject : list) {
            if (showsInHistory(jSONObject)) {
                list3.add(jSONObject);
            } else {
                list2.add(jSONObject);
            }
        }
    }
}
