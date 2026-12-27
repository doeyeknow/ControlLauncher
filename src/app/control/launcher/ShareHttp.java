/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import org.apache.commons.lang3.StringUtils;

public final class ShareHttp {

    public enum Route {
        PAGE,
        APK,
        PORTAL_PROBE,
        NOT_FOUND
    }

    public static final class Request {
        public final String method;
        public final String path;

        Request(String str, String str2) {
            this.method = str;
            this.path = str2;
        }
    }

    private ShareHttp() {
    }

    public static Request parseRequestLine(String str) {
        if (str == null) {
            return null;
        }
        String strTrim = str.trim();
        if (strTrim.isEmpty()) {
            return null;
        }
        String[] strArrSplit = strTrim.split(StringUtils.SPACE);
        if (strArrSplit.length != 3 || strArrSplit[0].isEmpty() || strArrSplit[1].isEmpty() || !strArrSplit[2].startsWith("HTTP/")) {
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
        if (strSubstring.isEmpty()) {
            return null;
        }
        return new Request(strArrSplit[0], strSubstring);
    }

    public static Route route(Request request) {
        if (request == null) {
            return Route.NOT_FOUND;
        }
        if (!"GET".equals(request.method) && !"HEAD".equals(request.method)) {
            return Route.NOT_FOUND;
        }
        if (SharePayload.PAGE_PATH.equals(request.path)) {
            return Route.PAGE;
        }
        if (SharePayload.APK_PATH.equals(request.path)) {
            return Route.APK;
        }
        return isPortalProbe(request.path) ? Route.PORTAL_PROBE : Route.NOT_FOUND;
    }

    static boolean isPortalProbe(String str) {
        return "/generate_204".equals(str) || "/gen_204".equals(str) || "/hotspot-detect.html".equals(str) || "/library/test/success.html".equals(str) || "/ncsi.txt".equals(str) || "/connecttest.txt".equals(str) || "/canonical.html".equals(str) || "/redirect".equals(str);
    }

    public static Route routeLine(String str) {
        return route(parseRequestLine(str));
    }
}
