/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class CamHttp {
    private static final int MAX_HEADER_BYTES = 32768;
    private static final int MAX_LINE_BYTES = 8192;

    public static final class Response {
        public final byte[] body;
        public final Map<String, List<String>> headers;
        public final int status;

        Response(int i, Map<String, List<String>> map, byte[] bArr) {
            this.status = i;
            this.headers = map;
            this.body = bArr;
        }

        public String header(String str) {
            List<String> list = this.headers.get(str.toLowerCase());
            if (list == null || list.isEmpty()) {
                return null;
            }
            return list.get(0);
        }
    }

    public static final class FetchException extends Exception {
        public static final int AUTH_FAILED = 1;
        public static final int BAD_RESPONSE = 5;
        public static final int IO = 3;
        public static final int TIMEOUT = 2;
        public static final int TOO_LARGE = 4;
        public static final int UNSUPPORTED_URL = 6;
        public final int kind;

        FetchException(int i, String str) {
            super(str);
            this.kind = i;
        }

        FetchException(int i, String str, Throwable th) {
            super(str, th);
            this.kind = i;
        }
    }

    public static final class AuthState {
        String lastNonce;
        long nc;

        /* JADX WARN: Code duplicated, block: B:6:0x000b A[Catch: all -> 0x001a, TryCatch #0 {, blocks: (B:4:0x0003, B:7:0x0011, B:6:0x000b), top: B:13:0x0003 }] */
        synchronized long nextNc(String str) {
            long j; // M2: jadx stray throw th removed
            if (str == null) {
                this.lastNonce = str;
                this.nc = 0L;
                j = this.nc + 1;
                this.nc = j;
            } else {
                if (!str.equals(this.lastNonce)) {
                    this.lastNonce = str;
                    this.nc = 0L;
                }
                j = this.nc + 1;
                this.nc = j;
            }
            return j;
        }
    }

    public static final class Url {
        public final String host;
        public final int port;
        public final String target;

        Url(String str, int i, String str2) {
            this.host = str;
            this.port = i;
            this.target = str2;
        }
    }

    private CamHttp() {
    }

    public static Url parseUrl(String str) {
        int port;
        if (str == null || !str.startsWith("http://")) {
            return null;
        }
        String strSubstring = str.substring(7);
        if (strSubstring.isEmpty()) {
            return null;
        }
        for (int i = 0; i < strSubstring.length(); i++) {
            char cCharAt = strSubstring.charAt(i);
            if (cCharAt <= ' ' || cCharAt == 127) {
                return null;
            }
        }
        int iIndexOf = strSubstring.indexOf(47);
        String strSubstring2 = iIndexOf < 0 ? strSubstring : strSubstring.substring(0, iIndexOf);
        String strSubstring3 = iIndexOf < 0 ? SharePayload.PAGE_PATH : strSubstring.substring(iIndexOf);
        if (strSubstring2.indexOf(64) >= 0 || strSubstring2.isEmpty()) {
            return null;
        }
        int port2 = 80;
        if (strSubstring2.startsWith("[")) {
            int iIndexOf2 = strSubstring2.indexOf(93);
            if (iIndexOf2 < 0) {
                return null;
            }
            String strSubstring4 = strSubstring2.substring(1, iIndexOf2);
            int i2 = iIndexOf2 + 1;
            if (i2 < strSubstring2.length()) {
                if (strSubstring2.charAt(i2) != ':' || (port = parsePort(strSubstring2.substring(iIndexOf2 + 2))) < 0) {
                    return null;
                }
                port2 = port;
            }
            strSubstring2 = strSubstring4;
        } else {
            int iLastIndexOf = strSubstring2.lastIndexOf(58);
            if (iLastIndexOf >= 0) {
                String strSubstring5 = strSubstring2.substring(0, iLastIndexOf);
                port2 = parsePort(strSubstring2.substring(iLastIndexOf + 1));
                if (port2 < 0) {
                    return null;
                }
                strSubstring2 = strSubstring5;
            }
        }
        if (strSubstring2.isEmpty()) {
            return null;
        }
        return new Url(strSubstring2, port2, strSubstring3);
    }

    private static int parsePort(String str) {
        if (str.isEmpty()) {
            return -1;
        }
        try {
            int i = Integer.parseInt(str);
            if (i < 1 || i > 65535) {
                return -1;
            }
            return i;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static Response get(String str, String str2, String str3, AuthState authState, int i, int i2, int i3) throws FetchException {
        Url url = parseUrl(str);
        if (url == null) {
            throw new FetchException(6, "Only plain http:// addresses on the local network are fetched");
        }
        Response once = getOnce(url, null, i, i2, i3);
        if (once.status != 401) {
            return once;
        }
        if (str2 == null || str2.isEmpty()) {
            throw new FetchException(1, "The camera asked for a username and password");
        }
        String strAuthHeaderFor = authHeaderFor(once, str2, str3, url, authState);
        if (strAuthHeaderFor == null) {
            throw new FetchException(1, "The camera asked for an authentication method this app cannot answer");
        }
        Response once2 = getOnce(url, strAuthHeaderFor, i, i2, i3);
        if (once2.status == 401) {
            throw new FetchException(1, "The camera refused the username and password");
        }
        return once2;
    }

    static String authHeaderFor(Response response, String str, String str2, Url url, AuthState authState) {
        List<String> list = response.headers.get("www-authenticate");
        if (list == null) {
            return null;
        }
        String str3 = null;
        for (String str4 : list) {
            CamDigest.Challenge challenge = CamDigest.parse(str4);
            if (challenge != null && CamDigest.answerable(challenge)) {
                return CamDigest.authorization(challenge, str, str2, "GET", url.target, authState == null ? 1L : authState.nextNc(challenge.nonce), CamDigest.freshCnonce());
            }
            if (str3 == null && str4 != null && str4.trim().toLowerCase().startsWith("basic")) {
                str3 = str4;
            }
        }
        if (str3 == null) {
            return null;
        }
        if (str2 == null) {
            str2 = "";
        }
        return "Basic " + Base64.getEncoder().encodeToString((str + ":" + str2).getBytes(StandardCharsets.ISO_8859_1));
    }

    // M2: jadx nested catch layers made SocketTimeout unreachable
    // (IOException caught first). Restored order: timeout kind 2,
    // other IO kind 3, socket always closed.
    private static Response getOnce(Url url, String str, int i, int i2, int i3) throws FetchException {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(url.host, url.port), i);
            socket.setSoTimeout(i2);
            OutputStream outputStream = socket.getOutputStream();
            StringBuilder sb = new StringBuilder();
            sb.append("GET ").append(url.target).append(" HTTP/1.1\r\n");
            sb.append("Host: ").append(url.host);
            if (url.port != 80) {
                sb.append(':').append(url.port);
            }
            sb.append("\r\n");
            if (str != null) {
                sb.append("Authorization: ").append(str).append("\r\n");
            }
            sb.append("User-Agent: Control/1\r\n");
            sb.append("Accept: image/*,*/*\r\n");
            sb.append("Connection: close\r\n\r\n");
            outputStream.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
            outputStream.flush();
            return readResponse(socket.getInputStream(), i3);
        } catch (SocketTimeoutException e) {
            throw new FetchException(2, "Timed out reaching the camera", e);
        } catch (IOException e2) {
            throw new FetchException(3, "Could not reach the camera", e2);
        } finally {
            try {
                socket.close();
            } catch (IOException e3) {
            }
        }
    }

    public static Response readResponse(InputStream inputStream, int i) throws IOException, FetchException {
        byte[] toEof;
        String line = readLine(inputStream, 8192, 32768);
        if (line == null) {
            throw new FetchException(5, "The camera sent nothing readable");
        }
        int status = parseStatus(line);
        if (status < 0) {
            throw new FetchException(5, "The camera sent a bad status line");
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        int length = line.length();
        while (true) {
            String line2 = readLine(inputStream, 8192, 32768 - length);
            if (line2 == null) {
                throw new FetchException(5, "The camera's headers ended early");
            }
            length += line2.length();
            if (!line2.isEmpty()) {
                int iIndexOf = line2.indexOf(58);
                if (iIndexOf > 0) {
                    ((List) linkedHashMap.computeIfAbsent(line2.substring(0, iIndexOf).trim().toLowerCase(), new Function() { // from class: app.control.launcher.CamHttp$$ExternalSyntheticLambda0
                        @Override // java.util.function.Function
                        public final Object apply(Object obj) {
                            return CamHttp.lambda$readResponse$0((String) obj);
                        }
                    })).add(line2.substring(iIndexOf + 1).trim());
                }
            } else {
                if (status == 204 || status == 304) {
                    toEof = new byte[0];
                } else if (isChunked(linkedHashMap)) {
                    toEof = readChunked(inputStream, i);
                } else if (firstHeader(linkedHashMap, "content-length") != null) {
                    long contentLength = parseContentLength(firstHeader(linkedHashMap, "content-length"));
                    if (contentLength < 0) {
                        throw new FetchException(5, "The camera sent a bad content length");
                    }
                    if (contentLength > i) {
                        throw new FetchException(4, "The camera's picture is larger than this app reads");
                    }
                    toEof = readExact(inputStream, (int) contentLength);
                } else {
                    toEof = readToEof(inputStream, i);
                }
                return new Response(status, linkedHashMap, toEof);
            }
        }
    }

    static /* synthetic */ List lambda$readResponse$0(String str) {
        return new ArrayList();
    }

    private static String firstHeader(Map<String, List<String>> map, String str) {
        List<String> list = map.get(str);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    private static boolean isChunked(Map<String, List<String>> map) {
        List<String> list = map.get("transfer-encoding");
        if (list == null) {
            return false;
        }
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            if (it.next().toLowerCase().contains("chunked")) {
                return true;
            }
        }
        return false;
    }

    private static long parseContentLength(String str) {
        try {
            return Long.parseLong(str.trim());
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    static int parseStatus(String str) {
        int iIndexOf;
        if (str == null || !str.startsWith("HTTP/") || (iIndexOf = str.indexOf(32)) < 0) {
            return -1;
        }
        do {
            iIndexOf++;
            if (iIndexOf >= str.length()) {
                break;
            }
        } while (str.charAt(iIndexOf) == ' ');
        int i = iIndexOf;
        while (i < str.length() && Character.isDigit(str.charAt(i))) {
            i++;
        }
        if (i - iIndexOf != 3) {
            return -1;
        }
        try {
            int i2 = Integer.parseInt(str.substring(iIndexOf, i));
            if (i2 < 100 || i2 > 599) {
                return -1;
            }
            return i2;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String readLine(InputStream inputStream, int i, int i2) throws IOException, FetchException {
        int i3;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int i4 = 0;
        boolean z = false;
        while (true) {
            i3 = inputStream.read();
            if (i3 == -1) {
                break;
            }
            i4++;
            if (i4 > i || i4 > i2) {
                throw new FetchException(4, "The camera sent oversized headers");
            }
            if (i3 == 10) {
                break;
            }
            if (z) {
                byteArrayOutputStream.write(13);
            }
            if (i3 != 13) {
                z = false;
            } else {
                z = true;
            }
            if (!z) {
                byteArrayOutputStream.write(i3);
            }
        }
        if (i3 == -1 && byteArrayOutputStream.size() == 0 && !z) {
            return null;
        }
        return byteArrayOutputStream.toString(StandardCharsets.ISO_8859_1.name());
    }

    private static byte[] readExact(InputStream inputStream, int i) throws IOException, FetchException {
        byte[] bArr = new byte[i];
        int i2 = 0;
        while (i2 < i) {
            int i3 = inputStream.read(bArr, i2, i - i2);
            if (i3 < 0) {
                throw new FetchException(5, "The camera closed the connection early");
            }
            i2 += i3;
        }
        return bArr;
    }

    private static byte[] readToEof(InputStream inputStream, int i) throws IOException, FetchException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[8192];
        while (true) {
            int i2 = inputStream.read(bArr);
            if (i2 != -1) {
                if (byteArrayOutputStream.size() + i2 > i) {
                    throw new FetchException(4, "The camera's picture is larger than this app reads");
                }
                byteArrayOutputStream.write(bArr, 0, i2);
            } else {
                return byteArrayOutputStream.toByteArray();
            }
        }
    }

    private static byte[] readChunked(InputStream inputStream, int i) throws IOException, FetchException {
        String line;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        do {
            String line2 = readLine(inputStream, 8192, 32768);
            if (line2 == null) {
                throw new FetchException(5, "The camera's chunked picture ended early");
            }
            int iIndexOf = line2.indexOf(59);
            if (iIndexOf >= 0) {
                line2 = line2.substring(0, iIndexOf);
            }
            try {
                long j = Long.parseLong(line2.trim(), 16);
                if (j == 0) {
                    do {
                        line = readLine(inputStream, 8192, 32768);
                        if (line == null) {
                            break;
                        }
                    } while (!line.isEmpty());
                    return byteArrayOutputStream.toByteArray();
                }
                if (j > i - byteArrayOutputStream.size()) {
                    throw new FetchException(4, "The camera's picture is larger than this app reads");
                }
                byteArrayOutputStream.write(readExact(inputStream, (int) j));
            } catch (NumberFormatException e) {
                throw new FetchException(5, "The camera sent a bad chunk size");
            }
        } while (readLine(inputStream, 8192, 32768) != null);
        throw new FetchException(5, "The camera's chunked picture ended early");
    }
}
