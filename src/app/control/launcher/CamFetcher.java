/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public final class CamFetcher {
    private static final Map<String, CamHttp.AuthState> AUTH_STATES = new ConcurrentHashMap();
    private static final int CONNECT_MS = 3000;
    private static final int PROBE_READ_MS = 4000;
    private static final int READ_MS = 8000;
    private static final int SNAPSHOT_BODY_CAP = 8388608;

    public interface ResolveCallback {
        void onFailed(String str, boolean z);

        void onResolved(CamFeed.Resolved resolved);
    }

    public interface SnapshotCallback {
        void onFail(String str, boolean z);

        void onOk(byte[] bArr);
    }

    public interface StreamListener {
        void onEnded(String str);

        void onFrame(byte[] bArr);
    }

    private CamFetcher() {
    }

    private static CamHttp.AuthState authState(String str) {
        CamHttp.AuthState authState = AUTH_STATES.get(str);
        if (authState == null) {
            CamHttp.AuthState authState2 = new CamHttp.AuthState();
            AUTH_STATES.put(str, authState2);
            return authState2;
        }
        return authState;
    }

    public static void fetchSnapshot(Context context, final CamRecord camRecord, final SnapshotCallback snapshotCallback) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.CamFetcher$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                CamFetcher.lambda$fetchSnapshot$0(camRecord, snapshotCallback, applicationContext);
            }
        }, "cam-snapshot").start();
    }

    static /* synthetic */ void lambda$fetchSnapshot$0(CamRecord camRecord, SnapshotCallback snapshotCallback, Context context) {
        try {
            String[] strArrUnsealCreds = CamStore.unsealCreds(camRecord.credCipher);
            CamHttp.Response response = CamHttp.get(camRecord.snapshotUrl(), strArrUnsealCreds[0], strArrUnsealCreds[1], authState(camRecord.id), 3000, READ_MS, 8388608);
            if (response.status != 200) {
                snapshotCallback.onFail("The camera answered " + response.status, false);
                return;
            }
            if (!CamFeed.jpegLooksValid(response.body) && !CamFeed.isImageContentType(response.header("content-type"))) {
                snapshotCallback.onFail("The camera did not send a picture", false);
                return;
            }
            CamStore.storeLastImage(context, camRecord.id, response.body);
            CamStore.markGood(context, camRecord.id, System.currentTimeMillis());
            snapshotCallback.onOk(response.body);
        } catch (CamHttp.FetchException e) {
            snapshotCallback.onFail(e.getMessage(), e.kind == 1);
        } catch (Exception e2) {
            snapshotCallback.onFail("Could not reach the camera", false);
        }
    }

    public static final class Stream {
        private volatile boolean running = true;
        private Socket socket;
        private Thread thread;

        public void stop() {
            this.running = false;
            try {
                if (this.socket != null) {
                    this.socket.close();
                }
            } catch (Exception e) {
            }
            if (this.thread != null) {
                this.thread.interrupt();
            }
        }

        public boolean isRunning() {
            return this.running;
        }
    }

    public static Stream startStream(Context context, final CamRecord camRecord, final StreamListener streamListener) {
        final Context applicationContext = context.getApplicationContext();
        final Stream stream = new Stream();
        stream.thread = new Thread(new Runnable() { // from class: app.control.launcher.CamFetcher$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                CamFetcher.lambda$startStream$1(applicationContext, camRecord, stream, streamListener);
            }
        }, "cam-mjpeg");
        stream.thread.setDaemon(true);
        stream.thread.start();
        return stream;
    }

    static /* synthetic */ void lambda$startStream$1(Context context, CamRecord camRecord, Stream stream, StreamListener streamListener) {
        try {
            runStream(context, camRecord, stream, streamListener);
        } catch (Exception e) {
            if (stream.running) {
                streamListener.onEnded("The live view ended");
            }
        }
    }

    private static void runStream(Context context, CamRecord camRecord, Stream stream, StreamListener streamListener) throws Exception {
        CamHttp.Url url = CamHttp.parseUrl(camRecord.mjpegUrl());
        if (url == null) {
            streamListener.onEnded("The live view address is not usable");
            return;
        }
        String[] strArrUnsealCreds = CamStore.unsealCreds(camRecord.credCipher);
        Socket socket = new Socket();
        stream.socket = socket;
        socket.connect(new InetSocketAddress(url.host, url.port), 3000);
        socket.setSoTimeout(30000);
        String strAuthHeaderFor = null;
        for (int i = 0; i < 2; i++) {
            OutputStream outputStream = socket.getOutputStream();
            StringBuilder sb = new StringBuilder();
            sb.append("GET ").append(url.target).append(" HTTP/1.1\r\n");
            sb.append("Host: ").append(url.host);
            if (url.port != 80) {
                sb.append(':').append(url.port);
            }
            sb.append("\r\n");
            if (strAuthHeaderFor != null) {
                sb.append("Authorization: ").append(strAuthHeaderFor).append("\r\n");
            }
            sb.append("User-Agent: Control/1\r\n");
            sb.append("Accept: multipart/x-mixed-replace,image/*\r\n");
            sb.append("Connection: close\r\n\r\n");
            outputStream.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
            outputStream.flush();
            StreamHead head = readHead(socket.getInputStream());
            if (head.status < 0) {
                streamListener.onEnded("The camera sent nothing readable");
                return;
            }
            if (head.status == 401 && i == 0 && strAuthHeaderFor == null) {
                if (strArrUnsealCreds[0] == null || strArrUnsealCreds[0].isEmpty()) {
                    streamListener.onEnded("The camera asked for a username and password");
                    return;
                }
                strAuthHeaderFor = CamHttp.authHeaderFor(new CamHttp.Response(401, head.headers, new byte[0]), strArrUnsealCreds[0], strArrUnsealCreds[1], url, authState(camRecord.id));
                if (strAuthHeaderFor == null) {
                    streamListener.onEnded("The camera asked for a username and password");
                    return;
                }
                try {
                    socket.close();
                } catch (Exception e) {
                }
                socket = new Socket();
                stream.socket = socket;
                socket.connect(new InetSocketAddress(url.host, url.port), 3000);
                socket.setSoTimeout(30000);
            } else {
                if (head.status != 200) {
                    streamListener.onEnded("The camera answered " + head.status + " for the live view");
                    return;
                }
                String strBoundaryFromContentType = MjpegParser.boundaryFromContentType(head.contentType);
                if (strBoundaryFromContentType == null) {
                    streamListener.onEnded("The camera did not send a live view stream");
                    return;
                } else {
                    pumpFrames(socket.getInputStream(), strBoundaryFromContentType, stream, streamListener);
                    return;
                }
            }
        }
        streamListener.onEnded("The camera refused the username and password");
    }

    static final class StreamHead {
        String contentType;
        Map<String, List<String>> headers;
        int status;

        StreamHead() {
        }
    }

    static StreamHead readHead(InputStream inputStream) throws Exception {
        StreamHead streamHead = new StreamHead();
        streamHead.status = CamHttp.parseStatus(readHeadLine(inputStream));
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        int length = 0;
        while (true) {
            String headLine = readHeadLine(inputStream);
            if (headLine == null || headLine.isEmpty() || (length = length + headLine.length()) > 32768) {
                break;
            }
            int iIndexOf = headLine.indexOf(58);
            if (iIndexOf > 0) {
                ((List) linkedHashMap.computeIfAbsent(headLine.substring(0, iIndexOf).trim().toLowerCase(), new Function() { // from class: app.control.launcher.CamFetcher$$ExternalSyntheticLambda0
                    @Override // java.util.function.Function
                    public final Object apply(Object obj) {
                        return CamFetcher.lambda$readHead$2((String) obj);
                    }
                })).add(headLine.substring(iIndexOf + 1).trim());
            }
        }
        streamHead.headers = linkedHashMap;
        List list = (List) linkedHashMap.get("content-type");
        streamHead.contentType = (list == null || list.isEmpty()) ? "" : (String) list.get(0);
        return streamHead;
    }

    static /* synthetic */ List lambda$readHead$2(String str) {
        return new ArrayList();
    }

    private static String readHeadLine(InputStream inputStream) throws Exception {
        int i;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int i2 = 0;
        boolean z = false;
        while (true) {
            i = inputStream.read();
            if (i == -1) {
                break;
            }
            i2++;
            if (i2 > 8192) {
                throw new Exception("oversized header");
            }
            if (i == 10) {
                break;
            }
            if (z) {
                byteArrayOutputStream.write(13);
            }
            if (i != 13) {
                z = false;
            } else {
                z = true;
            }
            if (!z) {
                byteArrayOutputStream.write(i);
            }
        }
        if (i == -1 && byteArrayOutputStream.size() == 0 && !z) {
            return null;
        }
        return byteArrayOutputStream.toString(StandardCharsets.ISO_8859_1.name());
    }

    private static void pumpFrames(InputStream inputStream, String str, Stream stream, StreamListener streamListener) throws Exception {
        int i;
        MjpegParser mjpegParser = new MjpegParser(str);
        byte[] bArr = new byte[16384];
        while (stream.running && (i = inputStream.read(bArr)) != -1) {
            for (byte[] bArr2 : mjpegParser.feed(bArr, 0, i)) {
                if (!stream.running) {
                    break;
                } else {
                    streamListener.onFrame(bArr2);
                }
            }
            if (mjpegParser.isEnded()) {
                break;
            }
        }
        if (stream.running) {
            streamListener.onEnded("The live view ended");
        }
    }

    public static void resolveFeed(final String str, final int i, final String str2, final List<String> list, final String str3, final String str4, final ResolveCallback resolveCallback) {
        new Thread(new Runnable() { // from class: app.control.launcher.CamFetcher$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                CamFetcher.lambda$resolveFeed$3(list, str3, str4, str, i, str2, resolveCallback);
            }
        }, "cam-resolve").start();
    }

    static /* synthetic */ void lambda$resolveFeed$3(List list, String str, String str2, String str3, int i, String str4, ResolveCallback resolveCallback) {
        CamFeed.Resolved resolved = new CamFeed.Resolved();
        String strTryOnvifSnapshot = tryOnvifSnapshot(list, str, str2);
        if (strTryOnvifSnapshot != null && CamFeed.usableOnvifUri(strTryOnvifSnapshot)) {
            resolved.snapshotUrl = strTryOnvifSnapshot;
            resolved.snapshotSource = "onvif";
        }
        if (resolved.snapshotUrl.isEmpty()) {
            ProbeResult probeResultProbeCandidates = probeCandidates(str3, i, str4, str, str2, CamFeed.snapshotCandidates(str4), false);
            if (probeResultProbeCandidates.authFailed) {
                resolveCallback.onFailed("The camera refused the username and password", true);
                return;
            } else if (probeResultProbeCandidates.url != null) {
                resolved.snapshotUrl = probeResultProbeCandidates.url;
                resolved.snapshotSource = "pattern";
            }
        }
        if (resolved.snapshotUrl.isEmpty()) {
            resolveCallback.onFailed("No snapshot address answered — try typing the camera's snapshot URL by hand, or check the address", false);
            return;
        }
        String strTryOnvifStream = tryOnvifStream(list, str, str2);
        if (strTryOnvifStream != null && CamFeed.usableMjpegUri(strTryOnvifStream)) {
            resolved.mjpegUrl = strTryOnvifStream;
            resolved.mjpegSource = "onvif";
        } else {
            ProbeResult probeResultProbeCandidates2 = probeCandidates(str3, i, str4, str, str2, CamFeed.mjpegCandidates(str4), true);
            if (probeResultProbeCandidates2.url != null) {
                resolved.mjpegUrl = probeResultProbeCandidates2.url;
                resolved.mjpegSource = "pattern";
            }
        }
        resolveCallback.onResolved(resolved);
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class ProbeResult {
        boolean authFailed;
        String url;

        private ProbeResult() {
        }
    }

    private static ProbeResult probeCandidates(String str, int i, String str2, String str3, String str4, List<String> list, boolean z) {
        ProbeResult probeResult = new ProbeResult();
        CamHttp.AuthState authState = new CamHttp.AuthState();
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            String strBuildUrl = CamFeed.buildUrl(str, i, it.next());
            if (!strBuildUrl.isEmpty()) {
                try {
                    CamHttp.Response response = CamHttp.get(strBuildUrl, str3, str4, authState, 3000, 4000, z ? 65536 : 8388608);
                    if (response.status == 200) {
                        String strHeader = response.header("content-type");
                        if (z) {
                            if (CamFeed.isMjpegContentType(strHeader)) {
                                probeResult.url = strBuildUrl;
                                return probeResult;
                            }
                            continue;
                        } else {
                            if (CamFeed.isImageContentType(strHeader)) {
                                probeResult.url = strBuildUrl;
                                return probeResult;
                            }
                            continue;
                        }
                    } else {
                        continue;
                    }
                } catch (CamHttp.FetchException e) {
                    if (e.kind == 1) {
                        probeResult.authFailed = true;
                        return probeResult;
                    }
                } catch (Exception e2) {
                }
            }
        }
        return probeResult;
    }

    private static String tryOnvifSnapshot(List<String> list, String str, String str2) {
        return tryOnvifCall(list, str, str2, CamOnvif.getSnapshotUriEnvelope(""));
    }

    private static String tryOnvifStream(List<String> list, String str, String str2) {
        return tryOnvifCall(list, str, str2, CamOnvif.getStreamUriEnvelope(""));
    }

    private static String tryOnvifCall(List<String> list, String str, String str2, String str3) {
        if (list == null) {
            return null;
        }
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            CamHttp.Url url = CamHttp.parseUrl(it.next());
            if (url != null) {
                try {
                    String strPostSoap = postSoap(url, str3, str, str2);
                    if (strPostSoap == null) {
                        return null;
                    }
                    if (!CamOnvif.isFault(strPostSoap)) {
                        String strMediaUri = CamOnvif.mediaUri(strPostSoap);
                        if (!strMediaUri.isEmpty()) {
                            return strMediaUri;
                        }
                    }
                } catch (Exception e) {
                }
            }
        }
        return null;
    }

    private static String postSoap(CamHttp.Url url, String str, String str2, String str3) throws Exception {
        CamHttp.AuthState authState = new CamHttp.AuthState();
        String strAuthHeaderFor = null;
        for (int i = 0; i < 2; i++) {
            Socket socket = new Socket();
            try {
                socket.connect(new InetSocketAddress(url.host, url.port), 3000);
                socket.setSoTimeout(READ_MS);
                byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
                StringBuilder sb = new StringBuilder();
                sb.append("POST ").append(url.target).append(" HTTP/1.1\r\n");
                sb.append("Host: ").append(url.host);
                if (url.port != 80) {
                    sb.append(':').append(url.port);
                }
                sb.append("\r\n");
                sb.append("Content-Type: application/soap+xml; charset=utf-8\r\n");
                sb.append("Content-Length: ").append(bytes.length).append("\r\n");
                if (strAuthHeaderFor != null) {
                    sb.append("Authorization: ").append(strAuthHeaderFor).append("\r\n");
                }
                sb.append("Connection: close\r\n\r\n");
                OutputStream outputStream = socket.getOutputStream();
                outputStream.write(sb.toString().getBytes(StandardCharsets.ISO_8859_1));
                outputStream.write(bytes);
                outputStream.flush();
                CamHttp.Response response = CamHttp.readResponse(socket.getInputStream(), PKIFailureInfo.transactionIdInUse);
                if (response.status != 401 || i != 0 || strAuthHeaderFor != null) {
                    if (response.status != 200) {
                        try {
                            socket.close();
                        } catch (Exception e) {
                        }
                        return "";
                    }
                    String str4 = new String(response.body, StandardCharsets.UTF_8);
                    try {
                        socket.close();
                    } catch (Exception e2) {
                    }
                    return str4;
                }
                if (str2 != null && !str2.isEmpty()) {
                    strAuthHeaderFor = CamHttp.authHeaderFor(response, str2, str3, url, authState);
                    if (strAuthHeaderFor == null) {
                        try {
                            socket.close();
                        } catch (Exception e3) {
                        }
                        return null;
                    }
                    try {
                        socket.close();
                    } catch (Exception e4) {
                    }
                }
                try {
                    socket.close();
                } catch (Exception e5) {
                }
                return null;
            } catch (Throwable th) {
                try {
                    socket.close();
                } catch (Exception e6) {
                }
                throw th;
            }
        }
        return null;
    }
}
