/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CamOnvif {
    public static final String MULTICAST_ADDRESS = "239.255.255.250";
    public static final int MULTICAST_PORT = 3702;

    public static final class Device {
        public final List<String> xaddrs = new ArrayList();
        public final List<String> scopes = new ArrayList();
        public String endpointRef = "";
    }

    private CamOnvif() {
    }

    public static String probeEnvelope() {
        return probeEnvelope("uuid:" + UUID.randomUUID().toString());
    }

    static String probeEnvelope(String str) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\" xmlns:a=\"http://schemas.xmlsoap.org/ws/2004/08/addressing\" xmlns:d=\"http://schemas.xmlsoap.org/ws/2005/04/discovery\"><s:Header><a:Action>http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</a:Action><a:MessageID>" + str + "</a:MessageID><a:To>urn:schemas-xmlsoap-org:ws:2005:04:discovery</a:To></s:Header><s:Body><d:Probe><d:Types xmlns:dn=\"http://www.onvif.org/ver10/network/wsdl\">dn:NetworkVideoTransmitter</d:Types></d:Probe></s:Body></s:Envelope>";
    }

    public static List<Device> parseProbeMatches(String str) {
        int iIndexOf;
        int i;
        int iFindCloseTag;
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        int i2 = 0;
        while (true) {
            int iFindOpenTag = findOpenTag(str, "ProbeMatch", i2);
            if (iFindOpenTag < 0 || (iIndexOf = str.indexOf(62, iFindOpenTag)) < 0 || (iFindCloseTag = findCloseTag(str, "ProbeMatch", (i = iIndexOf + 1))) < 0) {
                break;
            }
            String strSubstring = str.substring(i, iFindCloseTag);
            Device device = new Device();
            String strElementText = elementText(strSubstring, "XAddrs");
            if (strElementText != null) {
                for (String str2 : strElementText.trim().split("\\s+")) {
                    if (!str2.isEmpty()) {
                        device.xaddrs.add(str2);
                    }
                }
            }
            String strElementText2 = elementText(strSubstring, "Scopes");
            if (strElementText2 != null) {
                for (String str3 : strElementText2.trim().split("\\s+")) {
                    if (!str3.isEmpty()) {
                        device.scopes.add(str3);
                    }
                }
            }
            String strElementText3 = elementText(strSubstring, "Address");
            if (strElementText3 != null) {
                device.endpointRef = strElementText3.trim();
            }
            arrayList.add(device);
            i2 = iFindCloseTag;
        }
        return arrayList;
    }

    public static String nameFromScopes(List<String> list) {
        if (list == null) {
            return "";
        }
        for (String str : list) {
            int iIndexOf = str.indexOf("onvif://www.onvif.org/name/");
            if (iIndexOf >= 0) {
                return uriDecode(str.substring(iIndexOf + "onvif://www.onvif.org/name/".length()));
            }
        }
        return "";
    }

    public static String hardwareFromScopes(List<String> list) {
        if (list == null) {
            return "";
        }
        for (String str : list) {
            int iIndexOf = str.indexOf("onvif://www.onvif.org/hardware/");
            if (iIndexOf >= 0) {
                return uriDecode(str.substring(iIndexOf + "onvif://www.onvif.org/hardware/".length()));
            }
        }
        return "";
    }

    private static String uriDecode(String str) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < str.length()) {
            char cCharAt = str.charAt(i);
            if (cCharAt == '%' && i + 2 < str.length()) {
                int i2 = i + 3;
                try {
                    sb.append((char) Integer.parseInt(str.substring(i + 1, i2), 16));
                    i = i2;
                } catch (NumberFormatException e) {
                    sb.append(cCharAt);
                    i++;
                }
            }
            sb.append(cCharAt);
            i++;
        }
        return sb.toString();
    }

    public static String getSnapshotUriEnvelope(String str) {
        if (str == null) {
            str = "";
        }
        return "<s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\" xmlns:trt=\"http://www.onvif.org/ver10/media/wsdl\"><s:Body><trt:GetSnapshotUri><trt:ProfileToken>" + xmlEscape(str) + "</trt:ProfileToken></trt:GetSnapshotUri></s:Body></s:Envelope>";
    }

    public static String getStreamUriEnvelope(String str) {
        if (str == null) {
            str = "";
        }
        return "<s:Envelope xmlns:s=\"http://www.w3.org/2003/05/soap-envelope\" xmlns:trt=\"http://www.onvif.org/ver10/media/wsdl\" xmlns:tt=\"http://www.onvif.org/ver10/schema\"><s:Body><trt:GetStreamUri><trt:StreamSetup><tt:Stream>RTP-Unicast</tt:Stream><tt:Transport><tt:Protocol>HTTP</tt:Protocol></tt:Transport></trt:StreamSetup><trt:ProfileToken>" + xmlEscape(str) + "</trt:ProfileToken></trt:GetStreamUri></s:Body></s:Envelope>";
    }

    public static String mediaUri(String str) {
        String strElementText;
        return (str == null || (strElementText = elementText(str, "Uri")) == null) ? "" : strElementText.trim();
    }

    public static boolean isFault(String str) {
        return str != null && findOpenTag(str, "Fault", 0) >= 0;
    }

    private static String xmlEscape(String str) {
        return str.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    static int findOpenTag(String str, String str2, int i) {
        char cCharAt;
        while (true) {
            int iIndexOf = str.indexOf(60, i);
            if (iIndexOf < 0) {
                return -1;
            }
            int i2 = iIndexOf + 1;
            if (i2 < str.length() && str.charAt(i2) == '/') {
                i = i2 + 1;
            } else {
                int i3 = i2;
                while (i3 < str.length() && (cCharAt = str.charAt(i3)) != ' ' && cCharAt != '\t' && cCharAt != '\n' && cCharAt != '\r' && cCharAt != '>' && cCharAt != '/') {
                    i3++;
                }
                String strSubstring = str.substring(i2, i3);
                int iLastIndexOf = strSubstring.lastIndexOf(58);
                if (iLastIndexOf >= 0) {
                    strSubstring = strSubstring.substring(iLastIndexOf + 1);
                }
                if (strSubstring.equals(str2)) {
                    return iIndexOf;
                }
                i = i3;
            }
        }
    }

    static int findCloseTag(String str, String str2, int i) {
        char cCharAt;
        while (true) {
            int iIndexOf = str.indexOf("</", i);
            if (iIndexOf < 0) {
                return -1;
            }
            int i2 = iIndexOf + 2;
            int i3 = i2;
            while (i3 < str.length() && (cCharAt = str.charAt(i3)) != ' ' && cCharAt != '\t' && cCharAt != '\n' && cCharAt != '\r' && cCharAt != '>') {
                i3++;
            }
            String strSubstring = str.substring(i2, i3);
            int iLastIndexOf = strSubstring.lastIndexOf(58);
            if (iLastIndexOf >= 0) {
                strSubstring = strSubstring.substring(iLastIndexOf + 1);
            }
            if (strSubstring.equals(str2)) {
                return iIndexOf;
            }
            i = i3;
        }
    }

    static String elementText(String str, String str2) {
        int iIndexOf;
        int iFindOpenTag = findOpenTag(str, str2, 0);
        if (iFindOpenTag < 0 || (iIndexOf = str.indexOf(62, iFindOpenTag)) < 0) {
            return null;
        }
        if (iIndexOf > iFindOpenTag && str.charAt(iIndexOf - 1) == '/') {
            return "";
        }
        int i = iIndexOf + 1;
        int iFindCloseTag = findCloseTag(str, str2, i);
        if (iFindCloseTag < 0) {
            return null;
        }
        return str.substring(i, iFindCloseTag).replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&");
    }
}
