/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.apache.commons.lang3.StringUtils;

public final class CamDiscovery {
    public static final String[] MDNS_SERVICES = {"_http._tcp", "_rtsp._tcp", "_onvif._tcp", "_axis-video._tcp", "_camera._tcp"};
    public static final int SRC_MDNS = 2;
    public static final int SRC_ONVIF = 1;
    public static final int SRC_SWEEP = 4;

    public static final class Found {
        public final String ip;
        public int sources;
        public String name = "";
        public String vendor = "";
        public final TreeSet<Integer> ports = new TreeSet<>();
        public final List<String> xaddrs = new ArrayList();
        public final List<String> mdnsServices = new ArrayList();

        public Found(String str) {
            this.ip = str;
        }

        public boolean confirmed() {
            return (this.sources & 3) != 0;
        }

        public String displayName() {
            return this.name.isEmpty() ? this.ip : this.name;
        }
    }

    private CamDiscovery() {
    }

    public static Found merge(Map<String, Found> map, String str, int i, String str2, int i2, String str3, List<Integer> list, List<String> list2, List<String> list3) {
        Found found = map.get(str);
        if (found == null) {
            found = new Found(str);
            map.put(str, found);
        }
        found.sources |= i;
        if (str2 != null && !str2.isEmpty() && i2 >= nameRankOf(found)) {
            found.name = str2;
        }
        if (str3 != null && !str3.isEmpty() && found.vendor.isEmpty()) {
            found.vendor = str3;
        }
        if (list != null) {
            found.ports.addAll(list);
        }
        if (list2 != null) {
            for (String str4 : list2) {
                if (!found.xaddrs.contains(str4)) {
                    found.xaddrs.add(str4);
                }
            }
        }
        if (list3 != null) {
            for (String str5 : list3) {
                if (!found.mdnsServices.contains(str5)) {
                    found.mdnsServices.add(str5);
                }
            }
        }
        return found;
    }

    private static int nameRankOf(Found found) {
        if (found.name.isEmpty()) {
            return 0;
        }
        if ((found.sources & 1) != 0) {
            return 3;
        }
        return (found.sources & 2) != 0 ? 2 : 1;
    }

    public static List<Found> ordered(Map<String, Found> map) {
        return new ArrayList(map.values());
    }

    public static Map<String, Found> newMap() {
        return new LinkedHashMap();
    }

    public static String guessVendor(String... strArr) {
        if (strArr == null) {
            return "";
        }
        String str = "";
        for (String str2 : strArr) {
            if (str2 != null) {
                str = str + StringUtils.SPACE + str2.toLowerCase();
            }
        }
        if (str.contains("hikvision") || str.contains("hik-")) {
            return "Hikvision";
        }
        if (str.contains("dahua")) {
            return "Dahua";
        }
        if (str.contains("reolink")) {
            return "Reolink";
        }
        if (str.contains("amcrest")) {
            return "Amcrest";
        }
        if (str.contains("axis")) {
            return "Axis";
        }
        if (str.contains("unifi") || str.contains("ubiquiti")) {
            return "UniFi";
        }
        if (str.contains("foscam")) {
            return "Foscam";
        }
        if (str.contains("tp-link") || str.contains("tplink") || str.contains("vigi")) {
            return "TP-Link";
        }
        if (str.contains("hanwha") || str.contains("wisenet") || str.contains("samsung")) {
            return "Hanwha";
        }
        if (str.contains("lorex")) {
            return "Lorex";
        }
        if (str.contains("swann")) {
            return "Swann";
        }
        if (str.contains("zosi")) {
            return "Zosi";
        }
        if (str.contains("annke")) {
            return "Annke";
        }
        if (str.contains("wyze")) {
            return "Wyze";
        }
        if (str.contains("ring")) {
            return "Ring";
        }
        if (str.contains("nest")) {
            return "Nest";
        }
        if (str.contains("eufy")) {
            return "Eufy";
        }
        return str.contains("blink") ? "Blink" : "";
    }

    public static boolean sweepLooksLikeCamera(boolean z, String str, String str2) {
        if (z) {
            return true;
        }
        if (str == null) {
            str = "";
        }
        String lowerCase = (str + StringUtils.SPACE + (str2 != null ? str2 : "")).toLowerCase();
        if (lowerCase.contains("hikvision") || lowerCase.contains("dahua") || lowerCase.contains("reolink") || lowerCase.contains("amcrest") || lowerCase.contains("axis") || lowerCase.contains("foscam") || lowerCase.contains("wisenet") || lowerCase.contains("lorex") || lowerCase.contains("swann") || lowerCase.contains("zosi") || lowerCase.contains("annke") || lowerCase.contains("vigi") || lowerCase.contains("ipcam") || lowerCase.contains("ip camera") || lowerCase.contains("network camera") || lowerCase.contains("webcam")) {
            return true;
        }
        if ((lowerCase.contains("goahead") || lowerCase.contains("boa/")) && str2 != null) {
            if (str2.toLowerCase().contains("camera") || str2.toLowerCase().contains("snapshot") || str2.toLowerCase().contains(LiveRelay.TYPE) || str2.toLowerCase().contains("video")) {
                return true;
            }
            return false;
        }
        return false;
    }

    public static boolean mdnsMarksCamera(String str) {
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase();
        return lowerCase.startsWith("_rtsp.") || lowerCase.startsWith("_onvif.") || lowerCase.startsWith("_axis-video.") || lowerCase.startsWith("_camera.");
    }

    public static boolean mdnsInstanceLooksCamera(String str) {
        if (str == null) {
            return false;
        }
        String lowerCase = str.toLowerCase();
        if (guessVendor(str).isEmpty()) {
            return lowerCase.contains("cam") || lowerCase.contains("ipcam");
        }
        return true;
    }

    public static List<String> hosts24(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        String[] strArrSplit = str.split("\\.");
        if (strArrSplit.length != 4) {
            return arrayList;
        }
        int[] iArr = new int[4];
        for (int i = 0; i < 4; i++) {
            try {
                iArr[i] = Integer.parseInt(strArrSplit[i]);
                if (iArr[i] < 0 || iArr[i] > 255) {
                    return new ArrayList();
                }
            } catch (NumberFormatException e) {
                return new ArrayList();
            }
        }
        String str2 = iArr[0] + "." + iArr[1] + "." + iArr[2] + ".";
        for (int i2 = 1; i2 <= 254; i2++) {
            if (i2 != iArr[3]) {
                arrayList.add(str2 + i2);
            }
        }
        return arrayList;
    }
}
