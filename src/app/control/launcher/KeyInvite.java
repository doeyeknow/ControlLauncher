/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public final class KeyInvite {
    public static final String KIND_CHAT = "chat";
    public static final String KIND_WALKIE = "walkie";

    private KeyInvite() {
    }

    public static final class Invite {
        public final String channelId;
        public final String keyB64;
        public final String kind;
        public final String label;
        public final String name;
        public final int number;

        Invite(String str, int i, String str2, String str3, String str4, String str5) {
            this.kind = str;
            this.number = i;
            this.label = str2 == null ? "" : str2;
            this.name = str3 == null ? "" : str3;
            this.keyB64 = str4;
            this.channelId = str5;
        }

        public String displayTitle() {
            if (!KeyInvite.KIND_WALKIE.equals(this.kind)) {
                return this.name.isEmpty() ? "Chat channel" : this.name;
            }
            if (this.label.isEmpty()) {
                return "Private channel " + this.number;
            }
            return this.label + " (channel " + this.number + ")";
        }

        public String displayBody() {
            return "Key invite for " + displayTitle() + ". Tap Join to add it on this phone.";
        }

        public JSONObject toJson() {
            JSONObject jSONObject = new JSONObject();
            try {
                jSONObject.put("v", 1);
                jSONObject.put("kind", this.kind);
                if (KeyInvite.KIND_WALKIE.equals(this.kind)) {
                    jSONObject.put(SubscriptionService.EXTRA_NUMBER, this.number);
                    jSONObject.put(AnnotatedPrivateKey.LABEL, this.label);
                } else {
                    jSONObject.put(FinderChrome.SORT_NAME, this.name);
                }
                jSONObject.put("key", this.keyB64);
                jSONObject.put("channelId", this.channelId);
            } catch (Exception e) {
            }
            return jSONObject;
        }
    }

    public static final class SendPlan {
        public final String dmChannelId;
        public final String memberPubB64;
        public final String targetChannelId;

        SendPlan(String str, String str2, String str3) {
            this.dmChannelId = str;
            this.targetChannelId = str2;
            this.memberPubB64 = str3;
        }
    }

    public static Invite walkie(int i, String str, String str2) {
        String strWalkieChannelId;
        if (i < 1 || i > 50 || (strWalkieChannelId = RelayIds.walkieChannelId(i, true, str2)) == null) {
            return null;
        }
        return new Invite(KIND_WALKIE, i, str, "", str2.trim(), strWalkieChannelId);
    }

    public static Invite chat(String str, String str2) {
        String strChatChannelId = RelayIds.chatChannelId(str2);
        if (strChatChannelId == null) {
            return null;
        }
        return new Invite(KIND_CHAT, 0, "", (str == null || str.trim().isEmpty()) ? "Chat" : str.trim(), str2.trim(), strChatChannelId);
    }

    public static Invite fromJson(JSONObject jSONObject) {
        Invite inviteChat;
        if (jSONObject == null || jSONObject.optInt("v", 0) != 1) {
            return null;
        }
        String strOptString = jSONObject.optString("kind", "");
        String strOptString2 = jSONObject.optString("key", "");
        if (KIND_WALKIE.equals(strOptString)) {
            inviteChat = walkie(jSONObject.optInt(SubscriptionService.EXTRA_NUMBER, 0), jSONObject.optString(AnnotatedPrivateKey.LABEL, ""), strOptString2);
        } else {
            if (!KIND_CHAT.equals(strOptString)) {
                return null;
            }
            inviteChat = chat(jSONObject.optString(FinderChrome.SORT_NAME, ""), strOptString2);
        }
        if (inviteChat == null) {
            return null;
        }
        String strOptString3 = jSONObject.optString("channelId", "");
        if (!strOptString3.isEmpty() && !strOptString3.equals(inviteChat.channelId)) {
            return null;
        }
        return inviteChat;
    }

    public static Invite fromJsonText(String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        try {
            return fromJson(new JSONObject(str));
        } catch (Exception e) {
            return null;
        }
    }

    public static String walkieInviteJson(Invite invite) {
        if (invite == null || !KIND_WALKIE.equals(invite.kind)) {
            return null;
        }
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("app", ChannelInvite.MARKER);
            jSONObject.put("v", 1);
            jSONObject.put(SubscriptionService.EXTRA_NUMBER, invite.number);
            jSONObject.put(AnnotatedPrivateKey.LABEL, invite.label);
            jSONObject.put("mode", "private");
            jSONObject.put("key", invite.keyB64);
            return jSONObject.toString();
        } catch (Exception e) {
            return null;
        }
    }

    public static SendPlan sendPlan(Invite invite, String str, String str2) {
        String strDmChannelId;
        if (invite == null || !isRelayPub(str) || (strDmChannelId = RelayIds.dmChannelId(str2)) == null) {
            return null;
        }
        return new SendPlan(strDmChannelId, invite.channelId, str);
    }

    public static boolean isRelayPub(String str) {
        if (str == null || str.length() != 43) {
            return false;
        }
        try {
            byte[] bArrB64UrlDecode = RelayKeys.b64UrlDecode(str);
            return bArrB64UrlDecode.length == 32 && RelayKeys.b64Url(bArrB64UrlDecode).equals(str);
        } catch (Exception e) {
            return false;
        }
    }
}
