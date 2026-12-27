/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.HashSet;
import java.util.Set;
import org.json.JSONObject;

public final class ChatEnvelope {
    private ChatEnvelope() {
    }

    public static final class Unwrapped {
        public final Set<Integer> adopted;
        public final JSONObject card;
        public final boolean coded;
        public final KeyInvite.Invite invite;
        public final String text;
        public final String wire;
        public final String wordNote;

        Unwrapped(String str, String str2, Set<Integer> set, String str3, boolean z) {
            this(str, str2, set, str3, z, null);
        }

        Unwrapped(String str, String str2, Set<Integer> set, String str3, boolean z, KeyInvite.Invite invite) {
            this(str, str2, set, str3, z, invite, null);
        }

        Unwrapped(String str, String str2, Set<Integer> set, String str3, boolean z, KeyInvite.Invite invite, JSONObject jSONObject) {
            this.text = str;
            this.wordNote = str2;
            this.adopted = set == null ? new HashSet<>() : set;
            this.wire = str3;
            this.coded = z;
            this.invite = invite;
            this.card = jSONObject;
        }
    }

    public static final class Built {
        public final boolean coded;
        public final String envelope;
        public final String wire;

        Built(String str, String str2, boolean z) {
            this.envelope = str;
            this.wire = str2;
            this.coded = z;
        }
    }

    public static Built build(String str, String str2) {
        if (str == null) {
            str = "";
        }
        WordDict.Encoded encodedEncodeForScope = DictStore.encodeForScope(str2, str);
        String strEscapeOnly = encodedEncodeForScope == null ? WordDict.escapeOnly(str) : encodedEncodeForScope.wire;
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_TYPE, "text");
            jSONObject.put("w", strEscapeOnly);
            if (encodedEncodeForScope != null && encodedEncodeForScope.teach != null && !encodedEncodeForScope.teach.isEmpty()) {
                jSONObject.put("wdt", encodedEncodeForScope.teach);
            }
            jSONObject.put("ts", System.currentTimeMillis());
            return new Built(jSONObject.toString(), strEscapeOnly, true);
        } catch (Exception e) {
            return new Built(str, str, false);
        }
    }

    public static Built buildInvite(KeyInvite.Invite invite) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_TYPE, "invite");
            jSONObject.put("invite", invite.toJson());
            jSONObject.put("ts", System.currentTimeMillis());
            return new Built(jSONObject.toString(), "Key invite (sealed in DM)", false);
        } catch (Exception e) {
            return new Built("", "Key invite (sealed in DM)", false);
        }
    }

    public static Built buildCard(JSONObject jSONObject) {
        try {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put(FinderChrome.SORT_TYPE, "card");
            jSONObject2.put("card", jSONObject);
            jSONObject2.put("ts", System.currentTimeMillis());
            return new Built(jSONObject2.toString(), "Contact card update (sealed in DM)", false);
        } catch (Exception e) {
            return new Built("", "Contact card update (sealed in DM)", false);
        }
    }

    public static Unwrapped unwrap(String str) {
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("card".equals(jSONObject.optString(FinderChrome.SORT_TYPE))) {
                JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("card");
                if (jSONObjectOptJSONObject != null && ContactCard.MARKER.equals(jSONObjectOptJSONObject.optString("app"))) {
                    return new Unwrapped("", null, new HashSet(), "Contact card update (sealed in DM)", false, null, jSONObjectOptJSONObject);
                }
                return new Unwrapped("", null, new HashSet(), "Contact card update (sealed in DM)", false);
            }
            if ("invite".equals(jSONObject.optString(FinderChrome.SORT_TYPE))) {
                KeyInvite.Invite inviteFromJson = KeyInvite.fromJson(jSONObject.optJSONObject("invite"));
                if (inviteFromJson != null) {
                    return new Unwrapped(inviteFromJson.displayBody(), null, new HashSet(), "Key invite (sealed in DM)", false, inviteFromJson);
                }
                return new Unwrapped("Key invite — couldn't read it.", null, new HashSet(), "Key invite (sealed in DM)", false, null);
            }
            if ("text".equals(jSONObject.optString(FinderChrome.SORT_TYPE))) {
                if (jSONObject.has("w")) {
                    String strOptString = jSONObject.optString("w", "");
                    WordDict.Result resultDecodeCoded = WordDict.decodeCoded(strOptString, jSONObject.has("wdt") ? jSONObject.optString("wdt", "") : null);
                    return new Unwrapped(resultDecodeCoded.text, resultDecodeCoded.note, resultDecodeCoded.adopted, strOptString, true);
                }
                String strOptString2 = jSONObject.optString("text", "");
                int iOptInt = jSONObject.optInt("wd", 0);
                WordDict.Result resultDecodeMarked = WordDict.decodeMarked(strOptString2, iOptInt, jSONObject.has("wdt") ? jSONObject.optString("wdt", "") : null);
                return new Unwrapped(resultDecodeMarked.text, resultDecodeMarked.note, resultDecodeMarked.adopted, strOptString2, iOptInt > 0);
            }
            return new Unwrapped(str, null, new HashSet(), str, false);
        } catch (Exception e) {
            // M2: unparseable envelope falls back to plain text, same as unknown type above
            return new Unwrapped(str, null, new HashSet<>(), str, false);
        }
    }
}
