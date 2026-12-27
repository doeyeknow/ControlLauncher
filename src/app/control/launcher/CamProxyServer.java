/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class CamProxyServer {
    private static final int FETCH_TIMEOUT_MS = 10000;
    private static final int MAX_HEADERS = 8192;
    private static final int MAX_LINE = 2048;
    private static CamProxyServer instance;
    private Thread acceptThread;
    private DatagramSocket announceSocket;
    private Thread announceThread;

    /* JADX INFO: renamed from: app, reason: collision with root package name */
    private final Context f6app;
    private final Set<Socket> clients = Collections.synchronizedSet(new HashSet());
    private volatile boolean running;
    private ServerSocket server;

    private CamProxyServer(Context context) {
        this.f6app = context.getApplicationContext();
    }

    public static synchronized void reconcile(Context context) {
        boolean z = Prefs.get(context).getBoolean(Prefs.KEY_CAM_SHARE, false);
        if (z && instance == null) {
            instance = new CamProxyServer(context);
            instance.start();
        } else if (!z && instance != null) {
            instance.stop();
            instance = null;
        }
    }

    public static synchronized boolean isSharing() {
        return instance != null && instance.running;
    }

    private synchronized void start() {
        if (this.running) {
            return;
        }
        try {
            this.server = new ServerSocket();
            this.server.setReuseAddress(true);
            this.server.bind(new InetSocketAddress(CamProxy.HTTP_PORT));
            this.running = true;
            this.acceptThread = new Thread(new Runnable() { // from class: app.control.launcher.CamProxyServer$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    CamProxyServer.this.acceptLoop();
                }
            }, "cam-proxy-accept");
            this.acceptThread.setDaemon(true);
            this.acceptThread.start();
            this.announceThread = new Thread(new Runnable() { // from class: app.control.launcher.CamProxyServer$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    CamProxyServer.this.announceLoop();
                }
            }, "cam-proxy-announce");
            this.announceThread.setDaemon(true);
            this.announceThread.start();
        } catch (IOException e) {
        }
    }

    private synchronized void stop() {
        this.running = false;
        try {
            if (this.server != null) {
                this.server.close();
            }
        } catch (IOException e) {
        }
        try {
            if (this.announceSocket != null) {
                this.announceSocket.close();
            }
        } catch (Exception e2) {
        }
        synchronized (this.clients) {
            Iterator<Socket> it = this.clients.iterator();
            while (it.hasNext()) {
                try {
                    it.next().close();
                } catch (IOException e3) {
                }
            }
            this.clients.clear();
        }
        if (this.acceptThread != null) {
            this.acceptThread.interrupt();
        }
        if (this.announceThread != null) {
            this.announceThread.interrupt();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acceptLoop() {
        while (this.running) {
            try {
                final Socket socketAccept = this.server.accept();
                this.clients.add(socketAccept);
                Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.CamProxyServer$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        CamProxyServer.this.lambda$acceptLoop$0(socketAccept);
                    }
                }, "cam-proxy-client");
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                if (this.running) {
                    this.running = false;
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void announceLoop() {
        try {
            this.announceSocket = new DatagramSocket();
            this.announceSocket.setBroadcast(true);
            InetAddress byName = InetAddress.getByName("255.255.255.255");
            while (this.running) {
                String strBuildPayload = buildPayload();
                if (!strBuildPayload.isEmpty()) {
                    byte[] bytes = strBuildPayload.getBytes(StandardCharsets.UTF_8);
                    try {
                        this.announceSocket.send(new DatagramPacket(bytes, bytes.length, byName, CamProxy.UDP_PORT));
                    } catch (Exception e) {
                    }
                }
                Thread.sleep(CamProxy.ANNOUNCE_INTERVAL_MS);
            }
        } catch (Exception e2) {
        }
    }

    private String buildPayload() {
        ArrayList arrayList = new ArrayList();
        try {
            for (CamRecord camRecord : CamStore.list(this.f6app)) {
                if (camRecord.fetchable()) {
                    arrayList.add(new CamProxy.Shared(camRecord.id, camRecord.displayName()));
                }
            }
        } catch (Exception e) {
        }
        return CamProxy.buildAnnouncement(Profile.displayName(this.f6app), arrayList);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: serve, reason: merged with bridge method [inline-methods] */
    public void lambda$acceptLoop$0(Socket socket) {
        try { // M2: jadx finally rendered as unreachable catch layers
                socket.setSoTimeout(15000);
                BufferedInputStream bufferedInputStream = new BufferedInputStream(socket.getInputStream());
                BufferedOutputStream bufferedOutputStream = new BufferedOutputStream(socket.getOutputStream());
                String line = readLine(bufferedInputStream, 2048);
                if (line == null) {
                    this.clients.remove(socket);
                    try {
                        socket.close();
                        return;
                    } catch (IOException e) {
                        return;
                    }
                }
                skipHeaders(bufferedInputStream);
                String strRouteCamId = CamProxy.routeCamId(line);
                boolean zStartsWith = line.startsWith("HEAD ");
                if (strRouteCamId == null) {
                    sendStatus(bufferedOutputStream, 404, "Not Found", zStartsWith);
                    bufferedOutputStream.flush();
                    this.clients.remove(socket);
                    try {
                        socket.close();
                        return;
                    } catch (IOException e2) {
                        return;
                    }
                }
                byte[] bArrFetchForPeer = fetchForPeer(strRouteCamId);
                if (bArrFetchForPeer == null) {
                    sendStatus(bufferedOutputStream, 502, "Bad Gateway", zStartsWith);
                    bufferedOutputStream.flush();
                    this.clients.remove(socket);
                    try {
                        socket.close();
                        return;
                    } catch (IOException e3) {
                        return;
                    }
                }
                StringBuilder sb = new StringBuilder();
                sb.append("HTTP/1.1 200 OK\r\n");
                sb.append("Content-Type: image/jpeg\r\n");
                sb.append("Content-Length: ").append(bArrFetchForPeer.length).append("\r\n");
                sb.append("Connection: close\r\n\r\n");
                bufferedOutputStream.write(sb.toString().getBytes(StandardCharsets.UTF_8));
                if (!zStartsWith) {
                    bufferedOutputStream.write(bArrFetchForPeer);
                }
                bufferedOutputStream.flush();
        } catch (IOException e4) {
        } finally {
            this.clients.remove(socket);
            try {
                socket.close();
            } catch (IOException e6) {
            }
        }
    }

    private byte[] fetchForPeer(String str) {
        CamRecord camRecordById = CamStore.byId(this.f6app, str);
        if (camRecordById == null || !camRecordById.fetchable()) {
            return null;
        }
        final byte[][] bArr = new byte[1][];
        final CountDownLatch countDownLatch = new CountDownLatch(1);
        CamFetcher.fetchSnapshot(this.f6app, camRecordById, new CamFetcher.SnapshotCallback() { // from class: app.control.launcher.CamProxyServer.1
            @Override // app.control.launcher.CamFetcher.SnapshotCallback
            public void onOk(byte[] bArr2) {
                bArr[0] = bArr2;
                countDownLatch.countDown();
            }

            @Override // app.control.launcher.CamFetcher.SnapshotCallback
            public void onFail(String str2, boolean z) {
                countDownLatch.countDown();
            }
        });
        try {
            countDownLatch.await(SoundExchange.ACK_WINDOW_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
        }
        return bArr[0];
    }

    private void sendStatus(OutputStream outputStream, int i, String str, boolean z) throws IOException {
        byte[] bytes = (str + ".").getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(i).append(' ').append(str).append("\r\n");
        sb.append("Content-Type: text/plain; charset=utf-8\r\n");
        sb.append("Content-Length: ").append(bytes.length).append("\r\n");
        sb.append("Connection: close\r\n\r\n");
        outputStream.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        if (!z) {
            outputStream.write(bytes);
        }
    }

    private String readLine(InputStream inputStream, int i) throws IOException {
        int i2;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        int i3 = 0;
        boolean z = false;
        while (true) {
            i2 = inputStream.read();
            if (i2 == -1) {
                break;
            }
            i3++;
            if (i3 > i) {
                return null;
            }
            if (i2 == 10) {
                break;
            }
            if (z) {
                byteArrayOutputStream.write(13);
            }
            if (i2 != 13) {
                z = false;
            } else {
                z = true;
            }
            if (!z) {
                byteArrayOutputStream.write(i2);
            }
        }
        if (i2 == -1 && byteArrayOutputStream.size() == 0) {
            return null;
        }
        return byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
    }

    private void skipHeaders(InputStream inputStream) throws IOException {
        int length = 0;
        do {
            String line = readLine(inputStream, 2048);
            if (line == null || line.isEmpty()) {
                return;
            } else {
                length += line.length();
            }
        } while (length <= 8192);
    }
}
