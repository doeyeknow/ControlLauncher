/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.Iterator;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public final class ChannelInvite {
    public static final String MARKER = "control-channel";

    public static final class JoinResult {
        public boolean alreadyHad;
        public boolean joined;
        public boolean moved;
        public int placedNumber = -1;
        public String message = "";
    }

    private ChannelInvite() {
    }

    public static boolean isInvite(String str) {
        return parse(str) != null;
    }

    private static JSONObject parse(String str) {
        if (str == null) {
            return null;
        }
        try {
            JSONObject jSONObject = new JSONObject(str);
            if (MARKER.equals(jSONObject.optString("app"))) {
                return jSONObject;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static JoinResult join(Context context, String str) {
        return joinInternal(context, str, true);
    }

    public static JoinResult joinAuto(Context context, String str) {
        return joinInternal(context, str, false);
    }

    private static JoinResult joinInternal(Context context, String str, boolean z) {
        int iNextFree;
        String str2;
        JSONObject jSONObject = parse(str);
        if (jSONObject == null) {
            return null;
        }
        JoinResult joinResult = new JoinResult();
        int iOptInt = jSONObject.optInt(SubscriptionService.EXTRA_NUMBER, 0);
        if (iOptInt < 1 || iOptInt > 50) {
            joinResult.message = "That invite names channel " + iOptInt + ", outside this radio's 1–50 bank.";
            return joinResult;
        }
        String str3 = AbstractCircuitBreaker.PROPERTY_NAME;
        boolean zEquals = "private".equals(jSONObject.optString("mode", AbstractCircuitBreaker.PROPERTY_NAME));
        String strOptString = jSONObject.optString("key", "");
        if (zEquals && strOptString.isEmpty()) {
            joinResult.message = "That private-channel invite is missing its key — ask them to play the join sound again.";
            return joinResult;
        }
        try {
            JSONObject jSONObjectDefaultSlot = Profile.defaultSlot(iOptInt);
            jSONObjectDefaultSlot.put(AnnotatedPrivateKey.LABEL, jSONObject.optString(AnnotatedPrivateKey.LABEL, ""));
            if (zEquals) {
                str3 = "private";
            }
            jSONObjectDefaultSlot.put("mode", str3);
            jSONObjectDefaultSlot.put("key", zEquals ? strOptString : "");
            String strSlotIdentity = Profile.slotIdentity(jSONObjectDefaultSlot);
            for (JSONObject jSONObject2 : Profile.configuredSlots(context)) {
                if (strSlotIdentity.equals(Profile.slotIdentity(jSONObject2))) {
                    joinResult.joined = true;
                    joinResult.alreadyHad = true;
                    joinResult.placedNumber = jSONObject2.optInt(SubscriptionService.EXTRA_NUMBER);
                    if (z) {
                        tune(context, joinResult.placedNumber);
                    }
                    joinResult.message = "You already have this channel — tuned to " + Profile.slotDisplayName(jSONObject2) + ".";
                    return joinResult;
                }
            }
            if (!isConfigured(context, iOptInt)) {
                iNextFree = iOptInt;
            } else {
                iNextFree = nextFree(context, iOptInt);
                if (iNextFree < 0) {
                    joinResult.message = "All 50 slots are configured — reset one in Channels before joining a new channel.";
                    return joinResult;
                }
                jSONObjectDefaultSlot.put(SubscriptionService.EXTRA_NUMBER, iNextFree);
                if (zEquals) {
                    jSONObjectDefaultSlot.put("wireId", strSlotIdentity);
                }
                joinResult.moved = true;
            }
            Profile.saveSlot(context, jSONObjectDefaultSlot);
            if (z) {
                tune(context, iNextFree);
            }
            joinResult.joined = true;
            joinResult.placedNumber = iNextFree;
            if (joinResult.moved) {
                str2 = "Channel joined at slot " + iNextFree + " — slot " + iOptInt + " already holds a different channel on this phone. Same key, same group; you're tuned and ready to talk.";
            } else {
                str2 = "Channel " + iNextFree + " added from invite — tuned and ready to talk.";
            }
            joinResult.message = str2;
            return joinResult;
        } catch (Exception e) {
            joinResult.message = "That invite couldn't be read.";
            return joinResult;
        }
    }

    private static boolean isConfigured(Context context, int i) {
        Iterator<JSONObject> it = Profile.configuredSlots(context).iterator();
        while (it.hasNext()) {
            if (it.next().optInt(SubscriptionService.EXTRA_NUMBER) == i) {
                return true;
            }
        }
        return false;
    }

    private static int nextFree(Context context, int i) {
        for (int i2 = 1; i2 <= 50; i2++) {
            int i3 = (((i - 1) + i2) % 50) + 1;
            if (!isConfigured(context, i3)) {
                return i3;
            }
        }
        return -1;
    }

    private static void tune(Context context, int i) {
        Prefs.get(context).edit().putInt("last_channel_number", i).apply();
    }
}
