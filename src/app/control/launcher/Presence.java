/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.lang.reflect.Array;
import java.util.List;
import java.util.Map;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public final class Presence {
    public static final long TTL_MS = 180000;
    public final boolean bg;
    public final long exp;
    public final String label;
    public final boolean priv;
    public final int slot;
    public final long ts;
    public final String wire;

    Presence(int i, boolean z, String str, String str2, boolean z2, long j, long j2) {
        this.slot = i;
        this.priv = z;
        this.wire = str == null ? "" : str;
        this.label = str2 == null ? "" : str2;
        this.bg = z2;
        this.ts = j;
        this.exp = j2;
    }

    public static String build(int i, boolean z, String str, String str2, long j) {
        return build(i, z, str, str2, false, j);
    }

    public static String build(int i, boolean z, String str, String str2, boolean z2, long j) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put(FinderChrome.SORT_TYPE, "presence");
            jSONObject.put("slot", i);
            jSONObject.put("priv", z);
            if (z) {
                if (str == null) {
                    str = "";
                }
                jSONObject.put("wire", str);
            }
            if (str2 != null && !str2.isEmpty()) {
                jSONObject.put(AnnotatedPrivateKey.LABEL, str2);
            }
            if (z2) {
                jSONObject.put("bg", true);
            }
            jSONObject.put("ts", j);
            jSONObject.put("exp", j + 180000);
            return jSONObject.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static Presence parse(String str) {
        int iOptInt;
        try {
            JSONObject jSONObject = new JSONObject(str);
            if ("presence".equals(jSONObject.optString(FinderChrome.SORT_TYPE)) && (iOptInt = jSONObject.optInt("slot", 0)) >= 1 && iOptInt <= 50) {
                boolean zOptBoolean = jSONObject.optBoolean("priv", false);
                String strOptString = jSONObject.optString("wire", "");
                if (zOptBoolean && strOptString.isEmpty()) {
                    return null;
                }
                long jOptLong = jSONObject.optLong("ts", 0L);
                long jOptLong2 = jSONObject.optLong("exp", 0L);
                if (jOptLong2 <= jOptLong) {
                    return null;
                }
                return new Presence(iOptInt, zOptBoolean, strOptString, jSONObject.optString(AnnotatedPrivateKey.LABEL, ""), jSONObject.optBoolean("bg", false), jOptLong, jOptLong2);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public boolean live(long j) {
        return j < this.exp;
    }

    public int tuneSlot(Map<String, Integer> map) {
        Integer num;
        if (!this.priv) {
            return this.slot;
        }
        if (map == null || (num = map.get(this.wire)) == null) {
            return -1;
        }
        return num.intValue();
    }

    public String stateText() {
        return this.bg ? "listening in background" : "tuned in";
    }

    public static int[][] channelCounts(List<PresenceBook.Entry> list, Map<String, Integer> map, int i, boolean z) {
        int[][] iArr = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 51, 2);
        for (PresenceBook.Entry entry : list) {
            int iTuneSlot = entry.presence.tuneSlot(map);
            if (iTuneSlot >= 1 && iTuneSlot <= 50) {
                int[] iArr2 = iArr[iTuneSlot];
                boolean z2 = entry.presence.bg;
                iArr2[z2 ? 1 : 0] = iArr2[z2 ? 1 : 0] + 1;
            }
        }
        if (i >= 1 && i <= 50) {
            int[] iArr3 = iArr[i];
            iArr3[z ? 1 : 0] = iArr3[z ? 1 : 0] + 1;
        }
        return iArr;
    }

    public static String countText(int i, int i2) {
        StringBuilder sb = new StringBuilder();
        if (i > 0) {
            sb.append(i).append(" tuned");
        }
        if (i2 > 0) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(i2).append(" listening");
        }
        return sb.toString();
    }

    public String displayLine(String str, Map<String, Integer> map) {
        String str2;
        String strTrim = (str == null || str.trim().isEmpty()) ? "A contact" : str.trim();
        if (!this.priv) {
            return strTrim + " · channel " + this.slot;
        }
        int iTuneSlot = tuneSlot(map);
        if (iTuneSlot < 0) {
            return strTrim + " · on a private channel";
        }
        if (this.label.isEmpty()) {
            str2 = "";
        } else {
            str2 = " — " + this.label;
        }
        return strTrim + " · channel " + iTuneSlot + str2;
    }
}
