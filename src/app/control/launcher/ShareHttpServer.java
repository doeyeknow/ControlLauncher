/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public final class ShareHttpServer {
    private static final int BUFFER = 65536;
    private static final int MAX_HEADERS = 8192;
    private static final int MAX_LINE = 2048;
    private Thread acceptThread;
    private final File apkFile;
    private final String apkFileName;
    private final InetAddress bindAddr;
    private final Set<Socket> clients = Collections.synchronizedSet(new HashSet());
    private final byte[] pageBytes;
    private volatile boolean running;
    private ServerSocket server;

    public ShareHttpServer(InetAddress inetAddress, File file, String str, String str2, String str3) {
        this.bindAddr = inetAddress;
        this.apkFile = file;
        this.pageBytes = SharePayload.pageHtml(str, str2).getBytes(StandardCharsets.UTF_8);
        this.apkFileName = str3;
    }

    public synchronized void start() throws IOException {
        if (this.running) {
            return;
        }
        this.server = new ServerSocket();
        this.server.setReuseAddress(true);
        this.server.bind(new InetSocketAddress(this.bindAddr, 0));
        this.running = true;
        this.acceptThread = new Thread(new Runnable() { // from class: app.control.launcher.ShareHttpServer$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ShareHttpServer.this.acceptLoop();
            }
        }, "share-http-accept");
        this.acceptThread.setDaemon(true);
        this.acceptThread.start();
    }

    public synchronized int port() {
        return this.server != null ? this.server.getLocalPort() : -1;
    }

    public synchronized void stop() {
        this.running = false;
        try {
            if (this.server != null) {
                this.server.close();
            }
        } catch (IOException e) {
        }
        synchronized (this.clients) {
            Iterator<Socket> it = this.clients.iterator();
            while (it.hasNext()) {
                try {
                    it.next().close();
                } catch (IOException e2) {
                }
            }
            this.clients.clear();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acceptLoop() {
        while (this.running) {
            try {
                final Socket socketAccept = this.server.accept();
                this.clients.add(socketAccept);
                Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.ShareHttpServer$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        ShareHttpServer.this.lambda$acceptLoop$0(socketAccept);
                    }
                }, "share-http-client");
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
    /* JADX INFO: renamed from: serve, reason: merged with bridge method [inline-methods] */
    public void lambda$acceptLoop$0(Socket socket) {
        try {
            try {
                socket.setSoTimeout(30000);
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
                ShareHttp.Request requestLine = ShareHttp.parseRequestLine(line);
                ShareHttp.Route route = ShareHttp.route(requestLine);
                boolean z = requestLine != null && "HEAD".equals(requestLine.method);
                switch (route) {
                    case PAGE:
                        sendHeaders(bufferedOutputStream, 200, "OK", "text/html; charset=utf-8", this.pageBytes.length, null);
                        if (!z) {
                            bufferedOutputStream.write(this.pageBytes);
                        }
                        break;
                    case APK:
                        sendApk(bufferedOutputStream, z);
                        break;
                    case PORTAL_PROBE:
                        sendRedirect(bufferedOutputStream, SharePayload.PAGE_PATH, z);
                        break;
                    default:
                        byte[] bytes = "Not found.".getBytes(StandardCharsets.UTF_8);
                        sendHeaders(bufferedOutputStream, 404, "Not Found", "text/plain; charset=utf-8", bytes.length, null);
                        if (!z) {
                            bufferedOutputStream.write(bytes);
                        }
                        break;
                }
                bufferedOutputStream.flush();
                this.clients.remove(socket);
                socket.close();
            } catch (IOException e2) {
                this.clients.remove(socket);
                socket.close();
            } catch (Throwable th) {
                this.clients.remove(socket);
                try {
                    socket.close();
                } catch (IOException e3) {
                }
                throw th;
            }
        } catch (IOException e4) {
        }
    }

    private void sendApk(OutputStream outputStream, boolean z) throws IOException {
        long length = this.apkFile.length();
        if (length <= 0 || !this.apkFile.isFile()) {
            byte[] bytes = "Not found.".getBytes(StandardCharsets.UTF_8);
            sendHeaders(outputStream, 404, "Not Found", "text/plain; charset=utf-8", bytes.length, null);
            if (!z) {
                outputStream.write(bytes);
                return;
            }
            return;
        }
        sendHeaders(outputStream, 200, "OK", SharePayload.APK_MIME, length, "attachment; filename=\"" + this.apkFileName + "\"");
        if (z) {
            return;
        }
        FileInputStream fileInputStream = new FileInputStream(this.apkFile);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int i = fileInputStream.read(bArr);
                if (i != -1) {
                    outputStream.write(bArr, 0, i);
                } else {
                    fileInputStream.close();
                    return;
                }
            }
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private void sendRedirect(OutputStream outputStream, String str, boolean z) throws IOException {
        byte[] bytes = "Open the download page.".getBytes(StandardCharsets.UTF_8);
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 302 Found\r\n");
        sb.append("Location: ").append(str).append("\r\n");
        sb.append("Content-Type: text/plain; charset=utf-8\r\n");
        sb.append("Content-Length: ").append(bytes.length).append("\r\n");
        sb.append("Connection: close\r\n\r\n");
        outputStream.write(sb.toString().getBytes(StandardCharsets.UTF_8));
        if (!z) {
            outputStream.write(bytes);
        }
    }

    private void sendHeaders(OutputStream outputStream, int i, String str, String str2, long j, String str3) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(i).append(' ').append(str).append("\r\n");
        sb.append("Content-Type: ").append(str2).append("\r\n");
        sb.append("Content-Length: ").append(j).append("\r\n");
        if (str3 != null) {
            sb.append("Content-Disposition: ").append(str3).append("\r\n");
        }
        sb.append("Connection: close\r\n\r\n");
        outputStream.write(sb.toString().getBytes(StandardCharsets.UTF_8));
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
