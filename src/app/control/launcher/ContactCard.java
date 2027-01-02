/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ContactCard {
    public static final String MARKER = "control-contact";
    public static final int VERSION = 2;

    private ContactCard() {
    }

    public static JSONObject parse(String str) {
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

    public static boolean isCard(String str) {
        return parse(str) != null;
    }

    public static String apply(Context context, JSONObject jSONObject) {
        JSONObject jSONObject2;
        boolean z;
        boolean z2;
        String strTrim = jSONObject.optString(FinderChrome.SORT_NAME, "").trim();
        String strTrim2 = jSONObject.optString("pub", "").trim();
        String strTrim3 = jSONObject.optString("dm", "").trim();
        String strTrim4 = jSONObject.optString("enc", "").trim();
        String strTrim5 = jSONObject.optString("matrixId", "").trim();
        String strTrim6 = jSONObject.optString(SubscriptionService.EXTRA_NUMBER, "").trim();
        String strAlias = jSONObject.optString("alias", "").trim();
        if (strTrim.isEmpty() && strTrim2.isEmpty()) {
            return "That contact card has no name or key on it.";
        }
        try {
            JSONArray jSONArrayContacts = Profile.contacts(context);
            int i = 0;
            while (true) {
                if (i >= jSONArrayContacts.length()) {
                    i = -1;
                    break;
                }
                JSONObject jSONObject3 = jSONArrayContacts.getJSONObject(i);
                if ((!strTrim2.isEmpty() && strTrim2.equals(jSONObject3.optString("relayKey", ""))) || (strTrim2.isEmpty() && !strTrim.isEmpty() && strTrim.equalsIgnoreCase(jSONObject3.optString(FinderChrome.SORT_NAME, "")))) {
                    break; // M2: jadx duplicated break removed
                }
                i++;
            }
            if (i >= 0) {
                jSONObject2 = jSONArrayContacts.getJSONObject(i);
                z = false;
            } else {
                jSONObject2 = new JSONObject();
                jSONObject2.put(FinderChrome.SORT_NAME, strTrim.isEmpty() ? "Unnamed" : strTrim);
                jSONObject2.put("phone", "");
                jSONObject2.put("email", "");
                jSONObject2.put("meshKey", "");
                jSONObject2.put("notes", "");
                z = false;
                jSONObject2.put("controller", false);
                jSONArrayContacts.put(jSONObject2);
            }
            if (!strTrim.isEmpty()) {
                jSONObject2.put(FinderChrome.SORT_NAME, strTrim);
            }
            if (!strTrim2.isEmpty()) {
                jSONObject2.put("relayKey", strTrim2);
            }
            if (KeyInvite.isRelayPub(strTrim4)) {
                jSONObject2.put("encKey", strTrim4);
            }
            // 3.389 five-digit-default-3.389: a contact's
            // 5-digit number is primary; an older 7-digit
            // number (incl. the sound-card derived alias)
            // is kept as callNumberAlias and never
            // downgrades a stored 5-digit primary.
            String existingNumber = jSONObject2.optString("callNumber", "");
            if (NumberMigration389.isFiveDigit(strTrim6)) {
                if (NumberMigration389.isControlNumber(existingNumber)
                        && !existingNumber.equals(strTrim6)) {
                    jSONObject2.put("callNumberAlias", existingNumber);
                }
                jSONObject2.put("callNumber", strTrim6);
            } else if (NumberMigration389.isControlNumber(strTrim6)) {
                if (NumberMigration389.isFiveDigit(existingNumber)) {
                    jSONObject2.put("callNumberAlias", strTrim6);
                } else {
                    jSONObject2.put("callNumber", strTrim6);
                }
            }
            if (NumberMigration389.isControlNumber(strAlias)
                    && !strAlias.equals(jSONObject2.optString("callNumber", ""))) {
                jSONObject2.put("callNumberAlias", strAlias);
            }
            if (!strTrim5.isEmpty() && jSONObject2.optString("matrixId", "").isEmpty()) {
                jSONObject2.put("matrixId", strTrim5);
            }
            if (!strTrim3.isEmpty() && jSONObject2.optString("dmKey", "").isEmpty()) {
                jSONObject2.put("dmKey", strTrim3);
                z2 = true;
            } else {
                z2 = z;
            }
            CardDetails cardDetailsFromJson = CardDetails.fromJson(jSONObject);
            if (cardDetailsFromJson != null) {
                cardDetailsFromJson.putInto(jSONObject2);
            }
            MeshHotspotGuard.applyMeshFromCard(context, jSONObject, jSONObject2);
            Profile.saveContacts(context, jSONArrayContacts);
            if (i < 0) {
                DeepSearch.onContactAdded(context, jSONObject2);
            }
            String strOptString = jSONObject2.optString(FinderChrome.SORT_NAME, "Contact");
            if (strTrim2.isEmpty()) {
                return strOptString + " saved — that card predates relay keys, so there's no relay key yet. Re-exchange a card from their current app to message them here.";
            }
            return strOptString + " saved with their relay key" + (z2 ? " and a DM key — you can message them from Chat." : ".");
        } catch (Exception e) {
            return "That contact card couldn't be filed.";
        }
    }

    public static JSONObject ownCardJson(Context context, String str) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("app", MARKER);
            jSONObject.put("v", 3);
            jSONObject.put(FinderChrome.SORT_NAME, Profile.displayName(context));
            jSONObject.put("pub", Profile.relayPub(context));
            if (str == null) {
                str = Profile.cardDmKey(context);
            }
            jSONObject.put("dm", str);
            jSONObject.put("enc", Profile.encPub(context));
            String strMyNumber = CallManager.myNumber(context);
            if (!strMyNumber.isEmpty()) {
                jSONObject.put(SubscriptionService.EXTRA_NUMBER, strMyNumber);
            }
            String strMyAlias = CallManager.aliasNumber(context);
            if (!strMyAlias.isEmpty() && !strMyAlias.equals(strMyNumber)) {
                jSONObject.put("alias", strMyAlias);
            }
            MeshHotspotGuard.addMeshToCard(context, jSONObject);
            Profile.cardDetails(context).putInto(jSONObject);
        } catch (Exception e) {
        }
        return jSONObject;
    }

    public static void applyDetails(Context context, String str, CardDetails cardDetails) {
        if (context == null || str == null || str.isEmpty() || cardDetails == null) {
            return;
        }
        try {
            JSONArray jSONArrayContacts = Profile.contacts(context);
            for (int i = 0; i < jSONArrayContacts.length(); i++) {
                JSONObject jSONObject = jSONArrayContacts.getJSONObject(i);
                if (str.equals(jSONObject.optString("relayKey", ""))) {
                    cardDetails.sanitized().putInto(jSONObject);
                    Profile.saveContacts(context, jSONArrayContacts);
                    return;
                }
            }
        } catch (Exception e) {
        }
    }

    public static JSONObject byRelayKey(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        for (JSONObject jSONObject : Profile.contactList(context)) {
            if (str.equals(jSONObject.optString("relayKey", ""))) {
                return jSONObject;
            }
        }
        return null;
    }

    public static String senderName(Context context, String str) {
        JSONObject jSONObjectByRelayKey = byRelayKey(context, str);
        if (jSONObjectByRelayKey != null) {
            String strOptString = jSONObjectByRelayKey.optString(FinderChrome.SORT_NAME, "");
            if (!strOptString.isEmpty()) {
                return strOptString;
            }
        }
        try {
            return "Key " + RelayKeys.fingerprint(RelayKeys.b64UrlDecode(str));
        } catch (Exception e) {
            return "Someone";
        }
    }
}
