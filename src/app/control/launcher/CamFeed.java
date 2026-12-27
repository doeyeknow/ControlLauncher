/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;

public final class CamFeed {
    public static final int DEFAULT_REFRESH_SECONDS = 10;
    public static final String[] GENERIC_SNAPSHOT_PATHS = {"/snapshot.jpg", "/snapshot.jpeg", "/cgi-bin/snapshot.cgi", "/jpg/image.jpg", "/image.jpg", "/snapshot", "/cgi-bin/snapshot.jpg", "/axis-cgi/jpg/image.cgi"};
    public static final String[] GENERIC_MJPEG_PATHS = {"/mjpg/video.mjpg", "/video.mjpg", "/mjpg", "/axis-cgi/mjpg/video.cgi", "/cgi-bin/mjpg/video.cgi", "/videostream.cgi"};
    public static final int[] REFRESH_INTERVALS = {5, 10, 30, 60, 0};

    public static final class Resolved {
        public String snapshotUrl = "";
        public String snapshotSource = "";
        public String mjpegUrl = "";
        public String mjpegSource = "";
    }

    private CamFeed() {
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:30:0x0054  */
    public static String[] vendorSnapshotPaths(String str) {
        if (str == null) {
            return new String[0];
        }
        switch (str) {
            case "Hikvision":
                return new String[]{"/ISAPI/Streaming/channels/101/picture", "/ISAPI/Streaming/channels/1/picture"};
            case "Dahua":
            case "Amcrest":
                return new String[]{"/cgi-bin/snapshot.cgi", "/cgi-bin/snapshot.cgi?channel=0"};
            case "Reolink":
                return new String[]{"/cgi-bin/api.cgi?cmd=Snap&channel=0&rs=1"};
            case "Axis":
                return new String[]{"/axis-cgi/jpg/image.cgi", "/axis-cgi/jpg/image.cgi?resolution=640x480"};
            case "Foscam":
                return new String[]{"/cgi-bin/CGIProxy.fcgi?cmd=snapPicture2", "/snapshot.cgi"};
            case "UniFi":
                return new String[]{"/snap.jpeg", "/snapshot"};
            default:
                return new String[0];
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:18:0x002c  */
    public static String[] vendorMjpegPaths(String str) {
        if (str == null) {
            return new String[0];
        }
        switch (str) {
            case "Hikvision":
                return new String[]{"/ISAPI/Streaming/channels/102/httppreview"};
            case "Axis":
                return new String[]{"/axis-cgi/mjpg/video.cgi"};
            case "Foscam":
                return new String[]{"/cgi-bin/CGIStream.cgi?cmd=GetMJStream"};
            default:
                return new String[0];
        }
    }

    public static List<String> snapshotCandidates(String str) {
        ArrayList arrayList = new ArrayList();
        for (String str2 : vendorSnapshotPaths(str)) {
            if (!arrayList.contains(str2)) {
                arrayList.add(str2);
            }
        }
        for (String str3 : GENERIC_SNAPSHOT_PATHS) {
            if (!arrayList.contains(str3)) {
                arrayList.add(str3);
            }
        }
        return arrayList;
    }

    public static List<String> mjpegCandidates(String str) {
        ArrayList arrayList = new ArrayList();
        for (String str2 : vendorMjpegPaths(str)) {
            if (!arrayList.contains(str2)) {
                arrayList.add(str2);
            }
        }
        for (String str3 : GENERIC_MJPEG_PATHS) {
            if (!arrayList.contains(str3)) {
                arrayList.add(str3);
            }
        }
        return arrayList;
    }

    public static String buildUrl(String str, int i, String str2) {
        if (str2 != null && str2.startsWith("http://")) {
            return str2.substring(7).contains("@") ? "" : str2;
        }
        if (str == null || str.isEmpty() || str2 == null || str2.isEmpty() || str2.startsWith("https://")) {
            return "";
        }
        if (!str2.startsWith(SharePayload.PAGE_PATH)) {
            str2 = SharePayload.PAGE_PATH + str2;
        }
        StringBuilder sb = new StringBuilder("http://");
        sb.append(str);
        if (i != 80) {
            sb.append(':').append(i);
        }
        sb.append(str2);
        return sb.toString();
    }

    public static boolean usableOnvifUri(String str) {
        if (str == null || !str.startsWith("http://")) {
            return false;
        }
        String strSubstring = str.substring(7);
        int iIndexOf = strSubstring.indexOf(47);
        if (iIndexOf >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf);
        }
        return strSubstring.indexOf(64) < 0 && !strSubstring.isEmpty();
    }

    public static boolean usableMjpegUri(String str) {
        return usableOnvifUri(str);
    }

    public static boolean jpegLooksValid(byte[] bArr) {
        if (bArr == null || bArr.length < 4 || bArr[0] != -1 || bArr[1] != -40) {
            return false;
        }
        int i = 2;
        while (true) {
            int i2 = i + 1;
            if (i2 >= bArr.length) {
                return false;
            }
            if (bArr[i] == -1 && bArr[i2] == -39) {
                return true;
            }
            i = i2;
        }
    }

    public static boolean isImageContentType(String str) {
        if (str == null) {
            return false;
        }
        String strTrim = str.toLowerCase().trim();
        return strTrim.startsWith("image/jpeg") || strTrim.startsWith("image/jpg") || strTrim.startsWith(ImageShareProvider.PNG_MIME);
    }

    public static boolean isMjpegContentType(String str) {
        if (str == null) {
            return false;
        }
        return str.toLowerCase().trim().startsWith("multipart/x-mixed-replace");
    }

    public static int clampRefreshSeconds(int i) {
        for (int i2 : REFRESH_INTERVALS) {
            if (i2 == i) {
                return i;
            }
        }
        return 10;
    }

    public static String refreshLabel(int i) {
        switch (i) {
            case 0:
                return "Manual refresh only";
            case 5:
                return "Every 5 seconds";
            case 10:
                return "Every 10 seconds";
            case 30:
                return "Every 30 seconds";
            case 60:
                return "Every minute";
            default:
                return "Every 10 seconds";
        }
    }
}
