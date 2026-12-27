/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

public final class RelayMembership {
    private RelayMembership() {
    }

    public static boolean isRelayPub(String str) {
        if (str == null || str.length() != 43) {
            return false;
        }
        int i = 0;
        while (true) {
            boolean z = true;
            if (i >= str.length()) {
                return true;
            }
            char cCharAt = str.charAt(i);
            if ((cCharAt < 'A' || cCharAt > 'Z') && ((cCharAt < 'a' || cCharAt > 'z') && ((cCharAt < '0' || cCharAt > '9') && cCharAt != '-' && cCharAt != '_'))) {
                z = false;
            }
            if (!z) {
                return false;
            }
            i++;
        }
    }

    public static void sync(Context context, JSONObject jSONObject, String str) {
        if (context == null || jSONObject == null || !Profile.isPrivate(jSONObject) || str == null) {
            return;
        }
        RelayClient.ensureRegistered(context);
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("members");
        if (jSONArrayOptJSONArray == null) {
            return;
        }
        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
            String strOptString = jSONArrayOptJSONArray.optString(i, "");
            if (isRelayPub(strOptString)) {
                RelayClient.addMemberQuiet(context, str, strOptString);
            }
        }
    }
}
