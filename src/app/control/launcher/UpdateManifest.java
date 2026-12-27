/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;

public final class UpdateManifest {
    public static final String MANIFEST_URL = "https://launcher.eyeknow.app/version.json";
    public static final int MAX_MANIFEST_BYTES = 65536;
    public static final long QUIET_CHECK_FRESH_MS = 3600000;

    private UpdateManifest() {
    }

    public static final class Manifest {
        public final String apk;
        public final List<Patch> patches;
        public final String sha256;
        public final long size;
        public final int versionCode;
        public final String versionName;

        Manifest(int i, String str, String str2, String str3, long j) {
            this(i, str, str2, str3, j, Collections.emptyList());
        }

        Manifest(int i, String str, String str2, String str3, long j, List<Patch> list) {
            this.versionCode = i;
            this.versionName = str;
            this.apk = str2;
            this.sha256 = str3;
            this.size = j;
            this.patches = list == null ? Collections.emptyList() : list;
        }

        public Patch patchFor(int i) {
            for (Patch patch : this.patches) {
                if (patch.fromVersionCode == i) {
                    return patch;
                }
            }
            return null;
        }
    }

    public static final class Patch {
        public final String fromSha256;
        public final int fromVersionCode;
        public final String patch;
        public final String patchSha256;
        public final long patchSize;

        Patch(int i, String str, String str2, String str3, long j) {
            this.fromVersionCode = i;
            this.fromSha256 = str;
            this.patch = str2;
            this.patchSha256 = str3;
            this.patchSize = j;
        }
    }

    public static final class ParseResult {
        public final String error;
        public final Manifest manifest;

        private ParseResult(Manifest manifest, String str) {
            this.manifest = manifest;
            this.error = str;
        }

        public static ParseResult ok(Manifest manifest) {
            return new ParseResult(manifest, "");
        }

        public static ParseResult bad(String str) {
            return new ParseResult(null, str);
        }

        public boolean isOk() {
            return this.manifest != null;
        }
    }

    public static ParseResult parse(String str) {
        if (str == null || str.trim().isEmpty()) {
            return ParseResult.bad("The update file was empty.");
        }
        String strTrim = str.trim();
        if (!strTrim.startsWith("{") || !strTrim.endsWith("}")) {
            return ParseResult.bad("The update file is not a JSON object.");
        }
        try {
            Object obj = RelayJson.parse(strTrim);
            if (!(obj instanceof Map)) {
                return ParseResult.bad("The update file is not a JSON object.");
            }
            Map map = (Map) obj;
            long jNumberValue = numberValue(map.get("versionCode"), -1L);
            if (jNumberValue <= 0 || jNumberValue > 2147483647L) {
                return ParseResult.bad("The update file has no valid version code.");
            }
            String strStringValue = stringValue(map.get("versionName"));
            if (strStringValue.isEmpty()) {
                return ParseResult.bad("The update file has no version name.");
            }
            String strStringValue2 = stringValue(map.get(ArchiveStreamFactory.APK));
            if (strStringValue2.isEmpty()) {
                return ParseResult.bad("The update file names no download.");
            }
            String strStringValue3 = stringValue(map.get("sha256"));
            if (!UpdateVerify.isValidSha256Hex(strStringValue3)) {
                return ParseResult.bad("The update file has no valid checksum.");
            }
            long jNumberValue2 = numberValue(map.get(FinderChrome.SORT_SIZE), -1L);
            if (jNumberValue2 <= 0) {
                return ParseResult.bad("The update file has no valid size.");
            }
            return ParseResult.ok(new Manifest((int) jNumberValue, strStringValue, strStringValue2, strStringValue3.toLowerCase(Locale.US), jNumberValue2, parsePatches(map.get("patches"))));
        } catch (Exception e) {
            return ParseResult.bad("The update file could not be read.");
        }
    }

    public static List<Patch> parsePatches(Object obj) {
        ArrayList arrayList = new ArrayList();
        if (!(obj instanceof List)) {
            return arrayList;
        }
        for (Object obj2 : (List) obj) {
            if (obj2 instanceof Map) {
                Map map = (Map) obj2;
                long jNumberValue = numberValue(map.get("fromVersionCode"), -1L);
                String strStringValue = stringValue(map.get("fromSha256"));
                String strStringValue2 = stringValue(map.get("patch"));
                String strStringValue3 = stringValue(map.get("patchSha256"));
                long jNumberValue2 = numberValue(map.get("patchSize"), -1L);
                if (jNumberValue > 0 && jNumberValue <= 2147483647L && UpdateVerify.isValidSha256Hex(strStringValue) && !strStringValue2.isEmpty() && UpdateVerify.isValidSha256Hex(strStringValue3) && jNumberValue2 > 0) {
                    arrayList.add(new Patch((int) jNumberValue, strStringValue.toLowerCase(Locale.US), strStringValue2, strStringValue3.toLowerCase(Locale.US), jNumberValue2));
                }
            }
        }
        return arrayList;
    }

    private static long numberValue(Object obj, long j) {
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        if (obj instanceof String) {
            try {
                return Long.parseLong(((String) obj).trim());
            } catch (Exception e) {
                return j;
            }
        }
        return j;
    }

    private static String stringValue(Object obj) {
        return obj instanceof String ? ((String) obj).trim() : "";
    }

    public static boolean isUpdate(Manifest manifest, int i) {
        return manifest != null && manifest.versionCode > i;
    }

    public static String cacheBustedUrl(String str, long j) {
        if (str == null) {
            return "";
        }
        return str + (str.contains("?") ? "&" : "?") + "t=" + j;
    }

    public static boolean isHttpsUrl(String str) {
        if (str == null) {
            return false;
        }
        String lowerCase = str.trim().toLowerCase(Locale.US);
        return lowerCase.startsWith("https://") && lowerCase.length() > "https://".length();
    }

    public static String resolveApkUrl(String str, String str2) {
        String strOriginOf;
        if (str == null || str2 == null) {
            return null;
        }
        String strTrim = str2.trim();
        if (strTrim.isEmpty() || strTrim.startsWith("//")) {
            return null;
        }
        if (strTrim.contains("://")) {
            if (isHttpsUrl(strTrim)) {
                return strTrim;
            }
            return null;
        }
        if (strTrim.startsWith("..") || strTrim.contains("/../") || strTrim.endsWith("/..") || (strOriginOf = originOf(str)) == null) {
            return null;
        }
        while (strTrim.startsWith(SharePayload.PAGE_PATH)) {
            strTrim = strTrim.substring(1);
        }
        if (strTrim.isEmpty()) {
            return null;
        }
        return strOriginOf + SharePayload.PAGE_PATH + strTrim;
    }

    static String originOf(String str) {
        if (!isHttpsUrl(str)) {
            return null;
        }
        String strSubstring = str.trim().substring("https://".length());
        int iIndexOf = strSubstring.indexOf(47);
        if (iIndexOf >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf);
        }
        int iIndexOf2 = strSubstring.indexOf(63);
        if (iIndexOf2 >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf2);
        }
        int iIndexOf3 = strSubstring.indexOf(35);
        if (iIndexOf3 >= 0) {
            strSubstring = strSubstring.substring(0, iIndexOf3);
        }
        if (strSubstring.isEmpty()) {
            return null;
        }
        return "https://" + strSubstring;
    }

    public static boolean shouldQuietCheck(long j, long j2) {
        return j <= 0 || j2 < j || j2 - j > 3600000;
    }
}
