/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class CamProxy {
    public static final long ANNOUNCE_INTERVAL_MS = 2000;
    public static final int HTTP_PORT = 8993;
    public static final String MAGIC = "CONTROL-CAMS/1";
    public static final long STALE_AFTER_MS = 15000;
    public static final int UDP_PORT = 8994;

    public static final class Shared {
        public final String id;
        public final String name;

        public Shared(String str, String str2) {
            this.id = str;
            this.name = str2;
        }
    }

    public static final class Announcement {
        public final List<Shared> cameras;
        public final String phoneName;
        public final int tcpPort;

        Announcement(String str, int i, List<Shared> list) {
            this.phoneName = str;
            this.tcpPort = i;
            this.cameras = list;
        }
    }

    private CamProxy() {
    }

    public static String buildAnnouncement(String str, List<Shared> list) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("magic", MAGIC);
            if (str == null) {
                str = "";
            }
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put("tcp", HTTP_PORT);
            JSONArray jSONArray = new JSONArray();
            if (list != null) {
                for (Shared shared : list) {
                    if (shared != null && validId(shared.id)) {
                        JSONObject jSONObject2 = new JSONObject();
                        jSONObject2.put("id", shared.id);
                        jSONObject2.put(FinderChrome.SORT_NAME, shared.name == null ? "" : shared.name);
                        jSONArray.put(jSONObject2);
                    }
                }
            }
            jSONObject.put("cameras", jSONArray);
            return jSONObject.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static Announcement parseAnnouncement(String str) {
        int iOptInt;
        if (str == null) {
            return null;
        }
        try {
            JSONObject jSONObject = new JSONObject(str);
            if (MAGIC.equals(jSONObject.optString("magic")) && (iOptInt = jSONObject.optInt("tcp", -1)) >= 1 && iOptInt <= 65535) {
                ArrayList arrayList = new ArrayList();
                JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("cameras");
                if (jSONArrayOptJSONArray != null) {
                    for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                        JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                        if (jSONObjectOptJSONObject != null) {
                            String strOptString = jSONObjectOptJSONObject.optString("id", "");
                            if (validId(strOptString)) {
                                arrayList.add(new Shared(strOptString, jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "")));
                            }
                        }
                    }
                }
                return new Announcement(jSONObject.optString(FinderChrome.SORT_NAME, ""), iOptInt, arrayList);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean validId(String str) {
        if (str == null || str.isEmpty() || str.length() > 64) {
            return false;
        }
        int i = 0;
        while (true) {
            boolean z = true;
            if (i >= str.length()) {
                return true;
            }
            char cCharAt = str.charAt(i);
            if ((cCharAt < 'a' || cCharAt > 'z') && ((cCharAt < 'A' || cCharAt > 'Z') && ((cCharAt < '0' || cCharAt > '9') && cCharAt != '-'))) {
                z = false;
            }
            if (!z) {
                return false;
            }
            i++;
        }
    }

    public static String routeCamId(String str) {
        if (str == null) {
            return null;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty()) {
            return null;
        }
        String[] strArrSplit = strTrim.split(StringUtils.SPACE);
        if (strArrSplit.length != 3) {
            return null;
        }
        if ((!"GET".equals(strArrSplit[0]) && !"HEAD".equals(strArrSplit[0])) || !strArrSplit[2].startsWith("HTTP/")) {
            return null;
        }
        String strSubstring = strArrSplit[1];
        int iIndexOf = strSubstring.indexOf(63);
        if (iIndexOf >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf);
        }
        int iIndexOf2 = strSubstring.indexOf(35);
        if (iIndexOf2 >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf2);
        }
        if (!strSubstring.startsWith("/cam/")) {
            return null;
        }
        String strSubstring2 = strSubstring.substring("/cam/".length());
        if (strSubstring2.isEmpty() || strSubstring2.indexOf(47) >= 0 || !validId(strSubstring2)) {
            return null;
        }
        return strSubstring2;
    }

    public static boolean isStale(long j, long j2) {
        return j2 - j > 15000;
    }
}
