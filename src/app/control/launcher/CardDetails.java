/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public final class CardDetails {
    public static final int MAX_AVATAR_BYTES = 6000;
    public static final int MAX_AVATAR_PX = 256;
    public static final int MAX_NOTES_CHARS = 500;
    public static final int MAX_WEBSITES = 5;
    public static final int MAX_WEBSITE_CHARS = 200;
    public final String avatarB64;
    public final String notes;
    public final List<String> websites;

    public CardDetails(String str, List<String> list, String str2) {
        this.avatarB64 = str == null ? "" : str;
        this.websites = list == null ? new ArrayList() : new ArrayList(list);
        this.notes = str2 == null ? "" : str2;
    }

    public boolean isEmpty() {
        return this.avatarB64.isEmpty() && this.websites.isEmpty() && this.notes.isEmpty();
    }

    public CardDetails sanitized() {
        return new CardDetails(validAvatarB64(this.avatarB64) ? this.avatarB64 : "", sanitizeWebsites(this.websites), sanitizeNotes(this.notes));
    }

    public static List<String> sanitizeWebsites(List<String> list) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (String str : list) {
            if (str != null) {
                String strTrim = str.trim();
                if (!strTrim.isEmpty() && strTrim.length() <= 200) {
                    String lowerCase = strTrim.toLowerCase(Locale.ROOT);
                    if (lowerCase.startsWith("http://") || lowerCase.startsWith("https://")) {
                        Iterator it = arrayList.iterator();
                        boolean z = false;
                        while (it.hasNext()) {
                            if (((String) it.next()).equalsIgnoreCase(strTrim)) {
                                z = true;
                            }
                        }
                        if (!z) {
                            arrayList.add(strTrim);
                        }
                        if (arrayList.size() >= 5) {
                            break;
                        }
                    }
                }
            }
        }
        return arrayList;
    }

    public static String sanitizeNotes(String str) {
        if (str == null) {
            return "";
        }
        String strTrim = str.trim();
        if (strTrim.length() <= 500) {
            return strTrim;
        }
        return strTrim.substring(0, 500);
    }

    public static boolean validAvatarB64(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        try {
            return validAvatarBytes(Base64.getDecoder().decode(str));
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean validAvatarBytes(byte[] bArr) {
        return bArr != null && bArr.length >= 4 && bArr.length <= 6000 && (bArr[0] & 255) == 255 && (bArr[1] & 255) == 216;
    }

    public byte[] avatarBytes() {
        try {
            return this.avatarB64.isEmpty() ? new byte[0] : Base64.getDecoder().decode(this.avatarB64);
        } catch (Exception e) {
            return new byte[0];
        }
    }

    public void putInto(JSONObject jSONObject) {
        try {
            jSONObject.put("avatar", this.avatarB64);
            JSONArray jSONArray = new JSONArray();
            Iterator<String> it = this.websites.iterator();
            while (it.hasNext()) {
                jSONArray.put(it.next());
            }
            jSONObject.put("websites", jSONArray);
            jSONObject.put("cardNotes", this.notes);
        } catch (Exception e) {
        }
    }

    public JSONObject toJson() {
        JSONObject jSONObject = new JSONObject();
        putInto(jSONObject);
        return jSONObject;
    }

    public static CardDetails fromJson(JSONObject jSONObject) {
        if (jSONObject == null) {
            return null;
        }
        if (!jSONObject.has("avatar") && !jSONObject.has("websites") && !jSONObject.has("cardNotes")) {
            return null;
        }
        ArrayList arrayList = new ArrayList();
        JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("websites");
        if (jSONArrayOptJSONArray != null) {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                arrayList.add(jSONArrayOptJSONArray.optString(i, ""));
            }
        }
        return new CardDetails(jSONObject.optString("avatar", ""), arrayList, jSONObject.optString("cardNotes", "")).sanitized();
    }

    public String summary() {
        ArrayList arrayList = new ArrayList();
        if (!this.avatarB64.isEmpty()) {
            arrayList.add("photo");
        }
        if (!this.websites.isEmpty()) {
            arrayList.add(this.websites.size() + " website" + (this.websites.size() == 1 ? "" : "s"));
        }
        if (!this.notes.isEmpty()) {
            arrayList.add("card notes");
        }
        return arrayList.isEmpty() ? "no card details" : String.join(", ", arrayList);
    }

    static byte[] utf8(String str) {
        return str.getBytes(StandardCharsets.UTF_8);
    }
}
