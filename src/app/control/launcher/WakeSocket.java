/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.eac.CertificateBody;

public final class WakeSocket {
    private volatile boolean closed;
    private volatile OutputStream out;
    private final String pubB64;
    private final byte[] seed;
    private volatile SSLSocket socket;
    private final SecureRandom random = new SecureRandom();
    private final Object writeLock = new Object();

    public interface Listener {
        void onClosed(String str);

        void onText(String str);
    }

    public WakeSocket(byte[] bArr) {
        this.seed = (byte[]) bArr.clone();
        this.pubB64 = RelayKeys.b64Url(RelayKeys.publicFromSeed(bArr));
    }

    public void connect(final Listener listener) throws Exception {
        SSLSocket sSLSocket = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket();
        sSLSocket.connect(new InetSocketAddress("relay.eyeknow.app", 443), 15000);
        sSLSocket.setSoTimeout(30000);
        sSLSocket.startHandshake();
        final InputStream inputStream = sSLSocket.getInputStream();
        OutputStream outputStream = sSLSocket.getOutputStream();
        String strValueOf = String.valueOf(System.currentTimeMillis());
        String strB64Url = RelayKeys.b64Url(RelayKeys.sign(this.seed, ("GET\n/v1/wake\n" + RelayKeys.sha256Hex(new byte[0]) + StringUtils.LF + strValueOf).getBytes(StandardCharsets.UTF_8)));
        byte[] bArr = new byte[16];
        this.random.nextBytes(bArr);
        outputStream.write(("GET /v1/wake HTTP/1.1\r\nHost: relay.eyeknow.app\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: " + Base64.getEncoder().encodeToString(bArr) + "\r\nSec-WebSocket-Version: 13\r\nx-relay-pubkey: " + this.pubB64 + "\r\nx-relay-timestamp: " + strValueOf + "\r\nx-relay-signature: " + strB64Url + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
        String headers = readHeaders(inputStream);
        if (!headers.startsWith("HTTP/1.1 101")) {
            try {
                sSLSocket.close();
            } catch (Exception e) {
            }
            throw new IOException("wake upgrade refused: " + headers.split("\r\n")[0]);
        }
        this.socket = sSLSocket;
        this.out = outputStream;
        this.closed = false;
        sSLSocket.setSoTimeout(0);
        sSLSocket.setTcpNoDelay(true);
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.WakeSocket$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                WakeSocket.this.lambda$connect$0(inputStream, listener);
            }
        }, "wake-socket");
        thread.setDaemon(true);
        thread.start();
    }

    private static String readHeaders(InputStream inputStream) throws Exception {
        int i;
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = {13, 10, 13, 10};
        int i2 = 0;
        while (byteArrayOutputStream.size() < 16384 && (i = inputStream.read()) >= 0) {
            byteArrayOutputStream.write(i);
            if (i == bArr[i2]) {
                i2++;
            } else {
                i2 = i == 13 ? 1 : 0;
            }
            if (i2 == 4) {
                break;
            }
        }
        return byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
    }

    public boolean isOpen() {
        SSLSocket sSLSocket = this.socket;
        return (this.closed || sSLSocket == null || !sSLSocket.isConnected() || sSLSocket.isClosed()) ? false : true;
    }

    public void sendText(String str) throws Exception {
        sendFrame(1, str.getBytes(StandardCharsets.UTF_8));
    }

    public void close() {
        this.closed = true;
        SSLSocket sSLSocket = this.socket;
        this.socket = null;
        if (sSLSocket != null) {
            try {
                sSLSocket.close();
            } catch (Exception e) {
            }
        }
    }

    private void sendFrame(int i, byte[] bArr) throws Exception {
        OutputStream outputStream = this.out;
        if (outputStream == null || this.closed) {
            throw new IOException("wake socket closed");
        }
        synchronized (this.writeLock) {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byteArrayOutputStream.write(i | 128);
            int length = bArr.length;
            if (length < 126) {
                byteArrayOutputStream.write(length | 128);
            } else if (length <= 65535) {
                byteArrayOutputStream.write(254);
                byteArrayOutputStream.write((length >> 8) & 255);
                byteArrayOutputStream.write(length & 255);
            } else {
                byteArrayOutputStream.write(255);
                for (int i2 = 7; i2 >= 0; i2--) {
                    byteArrayOutputStream.write((length >> (i2 * 8)) & 255);
                }
            }
            byte[] bArr2 = new byte[4];
            this.random.nextBytes(bArr2);
            byteArrayOutputStream.write(bArr2);
            for (int i3 = 0; i3 < length; i3++) {
                byteArrayOutputStream.write(bArr[i3] ^ bArr2[i3 & 3]);
            }
            outputStream.write(byteArrayOutputStream.toByteArray());
            outputStream.flush();
        }
    }

    public void lambda$connect$0(InputStream inputStream, Listener listener) {
        // M2: jadx duplicated the finally cleanup+onClosed into the EOF road
        // (which then fell through into frame parsing), a Throwable catch, an
        // Exception catch, and the tail (where close() was unhandled). Restored
        // one try/catch/finally: EOF breaks, Exception names the reason, finally
        // marks closed, closes the socket quietly, and notifies once. Errors
        // still propagate after the finally, as the Throwable road did.
        String str = "closed";
        ByteArrayOutputStream byteArrayOutputStream = null;
        try {
            while (!this.closed) {
                int i = inputStream.read();
                if (i < 0) {
                    str = "server closed";
                    break;
                }
                int i2 = readByte(inputStream);
                boolean z2 = (i & 128) != 0;
                int i3 = i & 15;
                boolean z3 = (i2 & 128) != 0;
                long j = i2 & CertificateBody.profileType;
                if (j == 126) {
                    j = (readByte(inputStream) << 8) | readByte(inputStream);
                } else if (j == 127) {
                    j = 0;
                    int i4 = 0;
                    for (int i5 = 8; i4 < i5; i5 = 8) {
                        j = (j << i5) | ((long) readByte(inputStream));
                        i4++;
                    }
                }
                if (j > FileUtils.ONE_MB) {
                    throw new IOException("frame too large");
                }
                byte[] bArr;
                if (z3) {
                    bArr = new byte[4];
                    readFully(inputStream, bArr);
                } else {
                    bArr = null;
                }
                int i6 = (int) j;
                byte[] bArr2 = new byte[i6];
                readFully(inputStream, bArr2);
                if (bArr != null) {
                    for (int i7 = 0; i7 < i6; i7++) {
                        bArr2[i7] = (byte) (bArr2[i7] ^ bArr[i7 & 3]);
                    }
                }
                switch (i3) {
                    case 0:
                    case 1:
                    case 2:
                        if (byteArrayOutputStream == null) {
                            byteArrayOutputStream = new ByteArrayOutputStream();
                        }
                        byteArrayOutputStream.write(bArr2);
                        if (z2) {
                            listener.onText(byteArrayOutputStream.toString(StandardCharsets.UTF_8.name()));
                            byteArrayOutputStream = null;
                        }
                        break;
                    case 8:
                        str = "server close frame";
                        this.closed = true;
                        break;
                    case 9:
                        try {
                            sendFrame(10, bArr2);
                        } catch (Exception e2) {
                        }
                        break;
                    case 10:
                        listener.onText("pong");
                        break;
                }
            }
        } catch (Exception e) {
            str = e.getClass().getSimpleName() + (e.getMessage() != null ? ": " + e.getMessage() : "");
        } finally {
            this.closed = true;
            SSLSocket sSLSocket = this.socket;
            this.socket = null;
            if (sSLSocket != null) {
                try {
                    sSLSocket.close();
                } catch (Exception e2) {
                }
            }
            listener.onClosed(str);
        }
    }

    private static int readByte(InputStream inputStream) throws Exception {
        int i = inputStream.read();
        if (i < 0) {
            throw new EOFException("wake socket EOF");
        }
        return i;
    }

    private static void readFully(InputStream inputStream, byte[] bArr) throws Exception {
        int i = 0;
        while (i < bArr.length) {
            int i2 = inputStream.read(bArr, i, bArr.length - i);
            if (i2 < 0) {
                throw new EOFException("wake socket EOF");
            }
            i += i2;
        }
    }
}
