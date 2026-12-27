/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayDeque;
import java.util.Queue;

public class SocksClient {
    public static final int CONNECT_TIMEOUT_MS = 5000;
    public static final int HANDSHAKE_TIMEOUT_MS = 5000;
    private final InetAddress gatewayAddr;
    private final int gatewayPort;
    private final byte[] gatewayPub;
    private final Protector protector;
    private final byte[] pub;
    private final byte[] seed;

    public interface Protector {
        void protect(DatagramSocket datagramSocket) throws IOException;

        void protect(Socket socket) throws IOException;
    }

    public interface TcpCallbacks {
        void onClosed();

        void onConnected();

        void onData(byte[] bArr, int i, int i2);

        void onFailed();
    }

    public interface UdpCallback {
        void onClosed();

        void onDatagram(int i, int i2, byte[] bArr);
    }

    public SocksClient(InetAddress inetAddress, int i, byte[] bArr, byte[] bArr2, byte[] bArr3, Protector protector) {
        this.gatewayAddr = inetAddress;
        this.gatewayPort = i;
        this.seed = bArr;
        this.pub = bArr2;
        this.gatewayPub = bArr3;
        this.protector = protector;
    }

    public static final class Session {
        public static byte[] readExact(InputStream inputStream, int i) throws IOException {
            byte[] bArr = new byte[i];
            int i2 = 0;
            while (i2 < i) {
                int i3 = inputStream.read(bArr, i2, i - i2);
                if (i3 < 0) {
                    throw new EOFException("short read: " + i2 + SharePayload.PAGE_PATH + i);
                }
                i2 += i3;
            }
            return bArr;
        }

        public static void authenticate(InputStream inputStream, OutputStream outputStream, byte[] bArr, byte[] bArr2, byte[] bArr3) throws IOException {
            byte[] exact = readExact(inputStream, 36);
            byte[] challenge = GatewayAuth.parseChallenge(exact, exact.length);
            if (challenge == null) {
                throw new IOException("bad gateway challenge");
            }
            outputStream.write(GatewayAuth.buildResponse(bArr, bArr2, bArr3, challenge));
            outputStream.flush();
        }

        public static void greeting(InputStream inputStream, OutputStream outputStream) throws IOException {
            outputStream.write(Socks5.greeting());
            outputStream.flush();
            int greetingReply = Socks5.parseGreetingReply(readExact(inputStream, 2), 2);
            if (greetingReply != 0) {
                throw new IOException("gateway refused greeting, method=" + greetingReply);
            }
        }

        public static Socks5.Reply connectRequest(InputStream inputStream, OutputStream outputStream, int i, int i2) throws IOException {
            outputStream.write(Socks5.request(1, i, i2));
            outputStream.flush();
            return readReply(inputStream);
        }

        public static Socks5.Reply udpAssociateRequest(InputStream inputStream, OutputStream outputStream) throws IOException {
            outputStream.write(Socks5.request(3, 0, 0));
            outputStream.flush();
            return readReply(inputStream);
        }

        private static Socks5.Reply readReply(InputStream inputStream) throws IOException {
            byte[] exact = readExact(inputStream, 4);
            if (exact[0] != 5) {
                throw new IOException("bad SOCKS version in reply");
            }
            int i = exact[3] & 255;
            if (i == 1) {
                byte[] exact2 = readExact(inputStream, 6);
                byte[] bArr = new byte[10];
                System.arraycopy(exact, 0, bArr, 0, 4);
                System.arraycopy(exact2, 0, bArr, 4, 6);
                Socks5.Reply reply = Socks5.parseReply(bArr, 10);
                if (reply == null) {
                    throw new IOException("malformed SOCKS reply");
                }
                return reply;
            }
            if (i == 3) {
                byte[] exact3 = readExact(inputStream, 1);
                byte[] exact4 = readExact(inputStream, (exact3[0] & 255) + 2);
                int length = exact4.length + 5;
                byte[] bArr2 = new byte[length];
                System.arraycopy(exact, 0, bArr2, 0, 4);
                bArr2[4] = exact3[0];
                System.arraycopy(exact4, 0, bArr2, 5, exact4.length);
                return Socks5.parseReply(bArr2, length);
            }
            throw new IOException("unsupported reply atyp=" + i);
        }
    }

    public String probe() {
        Socket socket = new Socket();
        try {
            this.protector.protect(socket);
            socket.connect(new InetSocketAddress(this.gatewayAddr, this.gatewayPort), 5000);
            socket.setSoTimeout(5000);
            Session.authenticate(socket.getInputStream(), socket.getOutputStream(), this.seed, this.pub, this.gatewayPub);
            Session.greeting(socket.getInputStream(), socket.getOutputStream());
            return null;
        } catch (Exception e) {
            return e.toString();
        } finally {
            closeQuietly(socket);
        }
    }

    public TcpConn connectTcp(final int i, final int i2, final TcpCallbacks tcpCallbacks) {
        final TcpConn tcpConn = new TcpConn();
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.SocksClient$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SocksClient.this.lambda$connectTcp$0(tcpConn, i, i2, tcpCallbacks);
            }
        });
        thread.setDaemon(true);
        thread.setName("socks-tcp-connect");
        thread.start();
        return tcpConn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: runTcpConnect, reason: merged with bridge method [inline-methods] */
    public void lambda$connectTcp$0(TcpConn tcpConn, int i, int i2, TcpCallbacks tcpCallbacks) {
        Socket socket = new Socket();
        try {
            this.protector.protect(socket);
            socket.connect(new InetSocketAddress(this.gatewayAddr, this.gatewayPort), 5000);
            socket.setSoTimeout(5000);
            InputStream inputStream = socket.getInputStream();
            OutputStream outputStream = socket.getOutputStream();
            Session.authenticate(inputStream, outputStream, this.seed, this.pub, this.gatewayPub);
            Session.greeting(inputStream, outputStream);
            Socks5.Reply replyConnectRequest = Session.connectRequest(inputStream, outputStream, i, i2);
            if (replyConnectRequest.rep != 0) {
                throw new IOException("gateway CONNECT refused, rep=" + replyConnectRequest.rep);
            }
            socket.setSoTimeout(0);
            if (!tcpConn.attach(socket, inputStream, outputStream)) {
                closeQuietly(socket);
            } else {
                tcpCallbacks.onConnected();
                pumpTcp(tcpConn, socket, inputStream, tcpCallbacks);
            }
        } catch (Exception e) {
            closeQuietly(socket);
            tcpConn.markDead();
            tcpCallbacks.onFailed();
        }
    }

    private void pumpTcp(TcpConn tcpConn, Socket socket, InputStream inputStream, TcpCallbacks tcpCallbacks) {
        // M2: jadx put the try/finally inside the loop (closing after the first
        // chunk) and the read's IOException outside it. Restored around the loop.
        byte[] bArr = new byte[16384];
        try {
            int i;
            while (!tcpConn.isClosed() && (i = inputStream.read(bArr)) >= 0) {
                if (i != 0) {
                    tcpCallbacks.onData(bArr, 0, i);
                }
            }
        } catch (IOException e) {
        } finally {
            tcpConn.markDead();
            closeQuietly(socket);
            tcpCallbacks.onClosed();
        }
    }

    public static final class TcpConn {
        private boolean closed;
        private boolean dead;
        private InputStream in;
        private OutputStream out;
        private Socket socket;

        synchronized boolean attach(Socket socket, InputStream inputStream, OutputStream outputStream) {
            if (this.closed) {
                return false;
            }
            this.socket = socket;
            this.in = inputStream;
            this.out = outputStream;
            return true;
        }

        synchronized void markDead() {
            this.dead = true;
        }

        public synchronized boolean isClosed() {
            return this.closed || this.dead;
        }

        public void write(byte[] bArr) throws IOException {
            OutputStream outputStream;
            synchronized (this) {
                if (this.closed || this.dead || this.out == null) {
                    throw new IOException("not connected");
                }
                outputStream = this.out;
            }
            synchronized (outputStream) {
                outputStream.write(bArr);
                outputStream.flush();
            }
        }

        public void shutdownOutput() {
            Socket socket;
            synchronized (this) {
                socket = this.socket;
            }
            if (socket != null) {
                try {
                    socket.shutdownOutput();
                } catch (IOException e) {
                }
            }
        }

        public void close() {
            synchronized (this) {
                if (this.closed) {
                    return;
                }
                this.closed = true;
                SocksClient.closeQuietly(this.socket);
            }
        }
    }

    public UdpRelay openUdp(UdpCallback udpCallback) {
        final UdpRelay udpRelay = new UdpRelay(udpCallback);
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.SocksClient$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SocksClient.this.lambda$openUdp$1(udpRelay);
            }
        });
        thread.setDaemon(true);
        thread.setName("socks-udp-associate");
        thread.start();
        return udpRelay;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: runUdpAssociate, reason: merged with bridge method [inline-methods] */
    public void lambda$openUdp$1(UdpRelay udpRelay) {
        Socket socket = new Socket();
        try {
            this.protector.protect(socket);
            socket.connect(new InetSocketAddress(this.gatewayAddr, this.gatewayPort), 5000);
            socket.setSoTimeout(5000);
            InputStream inputStream = socket.getInputStream();
            OutputStream outputStream = socket.getOutputStream();
            Session.authenticate(inputStream, outputStream, this.seed, this.pub, this.gatewayPub);
            Session.greeting(inputStream, outputStream);
            Socks5.Reply replyUdpAssociateRequest = Session.udpAssociateRequest(inputStream, outputStream);
            if (replyUdpAssociateRequest.rep != 0) {
                throw new IOException("gateway UDP ASSOCIATE refused, rep=" + replyUdpAssociateRequest.rep);
            }
            socket.setSoTimeout(0);
            DatagramSocket datagramSocket = new DatagramSocket();
            this.protector.protect(datagramSocket);
            if (!udpRelay.attach(socket, datagramSocket, InetAddress.getByAddress(new byte[]{(byte) (replyUdpAssociateRequest.bndIpv4 >> 24), (byte) (replyUdpAssociateRequest.bndIpv4 >> 16), (byte) (replyUdpAssociateRequest.bndIpv4 >> 8), (byte) replyUdpAssociateRequest.bndIpv4}), replyUdpAssociateRequest.bndPort)) {
                closeQuietly(socket);
                datagramSocket.close();
            } else {
                udpRelay.pump();
            }
        } catch (Exception e) {
            closeQuietly(socket);
            udpRelay.markDead();
        }
    }

    public static final class UdpRelay {
        private final UdpCallback cb;
        private boolean closed;
        private boolean closedReported;
        private Socket control;
        private boolean dead;
        private final Queue<byte[]> early = new ArrayDeque();
        private boolean ready;
        private InetAddress relayAddr;
        private int relayPort;
        private DatagramSocket udp;

        UdpRelay(UdpCallback udpCallback) {
            this.cb = udpCallback;
        }

        synchronized boolean attach(Socket socket, DatagramSocket datagramSocket, InetAddress inetAddress, int i) {
            if (this.closed) {
                return false;
            }
            this.control = socket;
            this.udp = datagramSocket;
            this.relayAddr = inetAddress;
            this.relayPort = i;
            this.ready = true;
            while (!this.early.isEmpty()) {
                byte[] bArrPoll = this.early.poll();
                try {
                    datagramSocket.send(new DatagramPacket(bArrPoll, bArrPoll.length, inetAddress, i));
                } catch (IOException e) {
                }
            }
            return true;
        }

        synchronized void markDead() {
            this.dead = true;
            reportClosed();
        }

        private void reportClosed() {
            if (this.closedReported) {
                return;
            }
            this.closedReported = true;
            this.cb.onClosed();
        }

        public synchronized boolean isReady() {
            return (!this.ready || this.closed || this.dead) ? false : true;
        }

        public void send(int i, int i2, byte[] bArr) {
            byte[] bArrWrapUdp = Socks5.wrapUdp(i, i2, bArr, 0, bArr.length);
            synchronized (this) {
                if (!this.closed && !this.dead) {
                    if (!this.ready) {
                        if (this.early.size() >= 64) {
                            this.early.poll();
                        }
                        this.early.add(bArrWrapUdp);
                    } else {
                        DatagramSocket datagramSocket = this.udp;
                        InetAddress inetAddress = this.relayAddr;
                        int i3 = this.relayPort;
                        try {
                            datagramSocket.send(new DatagramPacket(bArrWrapUdp, bArrWrapUdp.length, inetAddress, i3));
                        } catch (IOException e) {
                        }
                    }
                }
            }
        }

        // M2: jadx dropped the receive body (kept only in its missing-block
        // dump: udp.receive, Socks5.parseUdp, copy, cb.onDatagram) and duplicated
        // the reportClosed/close tail into the catches. Restored as one
        // try/catch(IOException)/finally; packet length reset each round so a
        // short datagram does not truncate the next receive.
        void pump() {
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.SocksClient$UdpRelay$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    UdpRelay.this.lambda$pump$0();
                }
            });
            thread.setDaemon(true);
            thread.setName("socks-udp-watch");
            thread.start();
            DatagramPacket datagramPacket = new DatagramPacket(new byte[65535], 65535);
            try {
                while (true) {
                    synchronized (this) {
                        if (this.closed || this.dead) {
                            break;
                        }
                    }
                    datagramPacket.setLength(65535);
                    this.udp.receive(datagramPacket);
                    Socks5.Datagram datagram = Socks5.parseUdp(datagramPacket.getData(), datagramPacket.getLength());
                    if (datagram != null) {
                        byte[] bArr = new byte[datagram.dataLen];
                        System.arraycopy(datagramPacket.getData(), datagram.dataOff, bArr, 0, datagram.dataLen);
                        this.cb.onDatagram(datagram.dstIpv4, datagram.dstPort, bArr);
                    }
                }
            } catch (IOException e) {
            } finally {
                synchronized (this) {
                    reportClosed();
                }
                close();
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$pump$0() {
            try {
                do {
                } while (this.control.getInputStream().read() >= 0);
            } catch (IOException e) {
            }
            close();
        }

        public void close() {
            synchronized (this) {
                if (this.closed) {
                    return;
                }
                this.closed = true;
                Socket socket = this.control;
                DatagramSocket datagramSocket = this.udp;
                SocksClient.closeQuietly(socket);
                if (datagramSocket != null) {
                    datagramSocket.close();
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void closeQuietly(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
            }
        }
    }
}
