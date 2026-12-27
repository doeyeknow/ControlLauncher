/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class CamRecord {
    public String id = UUID.randomUUID().toString();
    public String name = "";
    public String host = "";
    public int port = 80;
    public String snapshotPath = "";
    public String mjpegPath = "";
    public String vendor = "";
    public int refreshSeconds = 10;
    public String credCipher = "";
    public long addedAt = System.currentTimeMillis();
    public long lastGoodAt = 0;

    public String snapshotUrl() {
        return CamFeed.buildUrl(this.host, this.port, this.snapshotPath);
    }

    public String mjpegUrl() {
        if (this.mjpegPath == null || this.mjpegPath.isEmpty()) {
            return "";
        }
        return CamFeed.buildUrl(this.host, this.port, this.mjpegPath);
    }

    public boolean fetchable() {
        return !snapshotUrl().isEmpty();
    }

    public String displayName() {
        return (this.name == null || this.name.isEmpty()) ? this.host : this.name;
    }

    public JSONObject toJson() {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("id", this.id);
            jSONObject.put(FinderChrome.SORT_NAME, this.name);
            jSONObject.put("host", this.host);
            jSONObject.put("port", this.port);
            jSONObject.put("snapshotPath", this.snapshotPath);
            jSONObject.put("mjpegPath", this.mjpegPath);
            jSONObject.put("vendor", this.vendor);
            jSONObject.put("refreshSeconds", this.refreshSeconds);
            jSONObject.put("credCipher", this.credCipher);
            jSONObject.put("addedAt", this.addedAt);
            jSONObject.put("lastGoodAt", this.lastGoodAt);
        } catch (Exception e) {
        }
        return jSONObject;
    }

    public static CamRecord fromJson(JSONObject jSONObject) {
        if (jSONObject == null) {
            return null;
        }
        CamRecord camRecord = new CamRecord();
        camRecord.id = jSONObject.optString("id", "");
        camRecord.name = jSONObject.optString(FinderChrome.SORT_NAME, "");
        camRecord.host = jSONObject.optString("host", "");
        camRecord.port = jSONObject.optInt("port", 80);
        camRecord.snapshotPath = jSONObject.optString("snapshotPath", "");
        camRecord.mjpegPath = jSONObject.optString("mjpegPath", "");
        camRecord.vendor = jSONObject.optString("vendor", "");
        camRecord.refreshSeconds = CamFeed.clampRefreshSeconds(jSONObject.optInt("refreshSeconds", 10));
        camRecord.credCipher = jSONObject.optString("credCipher", "");
        camRecord.addedAt = jSONObject.optLong("addedAt", 0L);
        camRecord.lastGoodAt = jSONObject.optLong("lastGoodAt", 0L);
        if (camRecord.id.isEmpty() || camRecord.host.isEmpty()) {
            return null;
        }
        if (camRecord.port < 1 || camRecord.port > 65535) {
            camRecord.port = 80;
        }
        return camRecord;
    }

    public static boolean validHost(String str) {
        if (str == null || str.isEmpty() || str.length() > 253) {
            return false;
        }
        boolean z = str.startsWith("[") && str.endsWith("]");
        if (str.startsWith("[") != str.endsWith("]")) {
            return false;
        }
        for (int i = 0; i < str.length(); i++) {
            char cCharAt = str.charAt(i);
            if (cCharAt <= ' ' || cCharAt == 127 || cCharAt == '/' || cCharAt == '@') {
                return false;
            }
            if (cCharAt == ':' && !z) {
                return false;
            }
        }
        return true;
    }

    public static String[] splitCreds(String str) {
        if (str == null) {
            return new String[]{"", ""};
        }
        int iIndexOf = str.indexOf(10);
        if (iIndexOf < 0) {
            return new String[]{str, ""};
        }
        return new String[]{str.substring(0, iIndexOf), str.substring(iIndexOf + 1)};
    }

    public static String joinCreds(String str, String str2) {
        if (str == null) {
            str = "";
        }
        if (str2 == null) {
            str2 = "";
        }
        return str + StringUtils.LF + str2;
    }
}
