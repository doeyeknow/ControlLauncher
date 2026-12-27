/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.util.Log;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class GatewayRelay {
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int HANDSHAKE_TIMEOUT_MS = 5000;
    private static final String TAG = "GatewayRelay";
    private Thread acceptThread;
    private final Context appContext;
    private final byte[] gatewayPub;
    private final Listener listener;
    private volatile boolean running;
    private ServerSocket server;
    private final String upstreamDns;
    private final SecureRandom rnd = new SecureRandom();
    private final AtomicInteger clients = new AtomicInteger(0);

    public interface Listener {
        void onClientCountChanged(int i);
    }

    public GatewayRelay(Context context, byte[] bArr, String str, Listener listener) {
        this.appContext = context.getApplicationContext();
        this.gatewayPub = bArr;
        this.upstreamDns = str;
        this.listener = listener;
    }

    public synchronized void start(InetAddress inetAddress, int i) throws IOException {
        if (this.running) {
            return;
        }
        this.server = new ServerSocket();
        this.server.setReuseAddress(true);
        this.server.bind(new InetSocketAddress(inetAddress, i));
        this.running = true;
        this.acceptThread = new Thread(new Runnable() { // from class: app.control.launcher.GatewayRelay$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                GatewayRelay.this.acceptLoop();
            }
        }, "gw-relay-accept");
        this.acceptThread.setDaemon(true);
        this.acceptThread.start();
        Log.i(TAG, "relay listening on mesh interface");
    }

    public synchronized void stop() {
        this.running = false;
        if (this.server != null) {
            try {
                this.server.close();
            } catch (IOException e) {
            }
            this.server = null;
        }
    }

    public int clientCount() {
        return this.clients.get();
    }

    public boolean isRunning() {
        return this.running;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void acceptLoop() {
        while (this.running) {
            try {
                final Socket socketAccept = this.server.accept();
                Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.GatewayRelay$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        GatewayRelay.this.lambda$acceptLoop$0(socketAccept);
                    }
                }, "gw-relay-client");
                thread.setDaemon(true);
                thread.start();
            } catch (IOException e) {
                if (this.running) {
                    Log.w(TAG, "accept failed: " + e.getMessage());
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX INFO: renamed from: handleClient, reason: merged with bridge method [inline-methods] */
    public void lambda$acceptLoop$0(Socket socket) {
        try {
            try {
                try {
                    try {
                        try {
                            socket.setSoTimeout(5000);
                            InputStream inputStream = socket.getInputStream();
                            OutputStream outputStream = socket.getOutputStream();
                            byte[] bArrNewNonce = GatewayAuth.newNonce(this.rnd);
                            outputStream.write(GatewayAuth.challenge(bArrNewNonce));
                            outputStream.flush();
                            byte[] exact = SocksClient.Session.readExact(inputStream, 96);
                            byte[] bArrVerifyResponse = GatewayAuth.verifyResponse(bArrNewNonce, this.gatewayPub, exact, exact.length);
                            if (bArrVerifyResponse == null) {
                                try {
                                    socket.close();
                                    return;
                                } catch (IOException e) {
                                    return;
                                }
                            }
                            if (!MeshHotspotGuard.gatewayClientAllowed(this.appContext, bArrVerifyResponse)) {
                                try {
                                    socket.close();
                                    return;
                                } catch (IOException e2) {
                                    return;
                                }
                            }
                            byte[] exact2 = SocksClient.Session.readExact(inputStream, 2);
                            int i = exact2[1] & 255;
                            if (exact2[0] == 5 && i > 0 && i <= 16) {
                                byte[] exact3 = SocksClient.Session.readExact(inputStream, i);
                                int i2 = i + 2;
                                byte[] bArr = new byte[i2];
                                bArr[0] = exact2[0];
                                bArr[1] = exact2[1];
                                System.arraycopy(exact3, 0, bArr, 2, i);
                                if (!Socks5.greetingOffersNoAuth(bArr, i2)) {
                                    outputStream.write(Socks5.greetingReply(255));
                                    outputStream.flush();
                                    try {
                                        socket.close();
                                        return;
                                    } catch (IOException e3) {
                                        return;
                                    }
                                }
                                outputStream.write(Socks5.greetingReply(0));
                                outputStream.flush();
                                Socks5.Request request = readRequest(inputStream);
                                if (request == null) {
                                    outputStream.write(Socks5.reply(8, 0, 0));
                                    outputStream.flush();
                                    try {
                                        socket.close();
                                        return;
                                    } catch (IOException e4) {
                                        return;
                                    }
                                }
                                socket.setSoTimeout(0);
                                if (request.cmd == 1) {
                                    this.clients.incrementAndGet();
                                    notifyCount();
                                    try {
                                        handleConnect(socket, inputStream, outputStream, request);
                                        this.clients.decrementAndGet();
                                        notifyCount();
                                    } catch (Throwable th) {
                                        this.clients.decrementAndGet();
                                        notifyCount();
                                        throw th;
                                    }
                                } else if (request.cmd == 3) {
                                    this.clients.incrementAndGet();
                                    notifyCount();
                                    try {
                                        handleUdpAssociate(socket, inputStream, outputStream);
                                        this.clients.decrementAndGet();
                                        notifyCount();
                                    } catch (Throwable th2) {
                                        this.clients.decrementAndGet();
                                        notifyCount();
                                        throw th2;
                                    }
                                } else {
                                    outputStream.write(Socks5.reply(7, 0, 0));
                                    outputStream.flush();
                                }
                                socket.close();
                                return;
                            }
                            try {
                                socket.close();
                            } catch (IOException e5) {
                            }
                        } catch (Throwable th3) {
                            try {
                                socket.close();
                            } catch (IOException e6) {
                            }
                            throw th3;
                        }
                    } catch (EOFException e7) {
                        socket.close();
                    }
                } catch (SocketTimeoutException e8) {
                    socket.close();
                }
            } catch (IOException e9) {
                Log.w(TAG, "client handling failed: " + e9.getMessage());
                socket.close();
            }
        } catch (IOException e10) {
        }
    }

    private void notifyCount() {
        if (this.listener != null) {
            this.listener.onClientCountChanged(this.clients.get());
        }
    }

    private Socks5.Request readRequest(InputStream inputStream) throws IOException {
        byte[] exact = SocksClient.Session.readExact(inputStream, 4);
        if (exact[0] != 5) {
            return null;
        }
        int i = exact[3] & 255;
        if (i == 1) {
            byte[] exact2 = SocksClient.Session.readExact(inputStream, 6);
            byte[] bArr = new byte[10];
            System.arraycopy(exact, 0, bArr, 0, 4);
            System.arraycopy(exact2, 0, bArr, 4, 6);
            return Socks5.parseRequest(bArr, 10);
        }
        if (i != 3) {
            return null;
        }
        byte[] exact3 = SocksClient.Session.readExact(inputStream, 1);
        byte[] exact4 = SocksClient.Session.readExact(inputStream, (exact3[0] & 255) + 2);
        int length = exact4.length + 5;
        byte[] bArr2 = new byte[length];
        System.arraycopy(exact, 0, bArr2, 0, 4);
        bArr2[4] = exact3[0];
        System.arraycopy(exact4, 0, bArr2, 5, exact4.length);
        return Socks5.parseRequest(bArr2, length);
    }

    private void handleConnect(Socket socket, InputStream inputStream, OutputStream outputStream, Socks5.Request request) throws IOException {
        InetAddress byName;
        int i = request.port;
        if (request.atyp == 3) {
            try {
                byName = InetAddress.getByName(request.domain);
            } catch (Exception e) {
                outputStream.write(Socks5.reply(4, 0, 0));
                outputStream.flush();
                return;
            }
        } else {
            byName = ipv4Address(request.ipv4);
        }
        if (request.atyp == 1 && request.ipv4 == 167772161 && i == 53) {
            try {
                byName = InetAddress.getByName(this.upstreamDns);
            } catch (Exception e2) {
                outputStream.write(Socks5.reply(4, 0, 0));
                outputStream.flush();
                return;
            }
        }
        try {
            Socket socketConnectEgress = connectEgress(request, byName, i);
            InetSocketAddress inetSocketAddress = (InetSocketAddress) socketConnectEgress.getLocalSocketAddress();
            outputStream.write(Socks5.reply(0, ipv4Int(inetSocketAddress.getAddress()), inetSocketAddress.getPort()));
            outputStream.flush();
            pumpBidirectional(socket, socketConnectEgress);
        } catch (IOException e3) {
            outputStream.write(Socks5.reply(e3 instanceof ConnectException ? 5 : 4, 0, 0));
            outputStream.flush();
        }
    }

    private Socket connectEgress(Socks5.Request request, InetAddress inetAddress, int i) throws IOException {
        if (PsiphonShare.egressReady(this.appContext)) {
            Socket socket = new Socket();
            try {
                socket.connect(new InetSocketAddress("127.0.0.1", PsiphonShare.PSIPHON_SOCKS_PORT), CONNECT_TIMEOUT_MS);
                socket.setSoTimeout(5000);
                InputStream inputStream = socket.getInputStream();
                OutputStream outputStream = socket.getOutputStream();
                SocksClient.Session.greeting(inputStream, outputStream);
                boolean z = request.atyp == 1 && request.ipv4 == 167772161 && i == 53;
                if (request.atyp == 3 && !z) {
                    outputStream.write(Socks5.requestDomain(1, request.domain, i));
                    outputStream.flush();
                    Socks5.Reply socksReply = readSocksReply(inputStream);
                    if (socksReply != null && socksReply.rep == 0) {
                    }
                    throw new IOException("Psiphon CONNECT refused rep=" + String.valueOf(socksReply == null ? "?" : Integer.valueOf(socksReply.rep)));
                }
                Socks5.Reply replyConnectRequest = SocksClient.Session.connectRequest(inputStream, outputStream, ipv4Int(inetAddress), i);
                if (replyConnectRequest.rep != 0) {
                    throw new IOException("Psiphon CONNECT refused rep=" + replyConnectRequest.rep);
                }
                socket.setSoTimeout(0);
                return socket;
            } catch (IOException e) {
                try {
                    socket.close();
                } catch (IOException e2) {
                }
                throw e;
            }
        }
        Socket socket2 = new Socket();
        socket2.connect(new InetSocketAddress(inetAddress, i), CONNECT_TIMEOUT_MS);
        return socket2;
    }

    private static Socks5.Reply readSocksReply(InputStream inputStream) throws IOException {
        byte[] exact = SocksClient.Session.readExact(inputStream, 4);
        int i = exact[3] & 255;
        if (i == 1) {
            byte[] exact2 = SocksClient.Session.readExact(inputStream, 6);
            byte[] bArr = new byte[10];
            System.arraycopy(exact, 0, bArr, 0, 4);
            System.arraycopy(exact2, 0, bArr, 4, 6);
            return Socks5.parseReply(bArr, 10);
        }
        if (i == 3) {
            byte[] exact3 = SocksClient.Session.readExact(inputStream, 1);
            byte[] exact4 = SocksClient.Session.readExact(inputStream, (exact3[0] & 255) + 2);
            int length = exact4.length + 5;
            byte[] bArr2 = new byte[length];
            System.arraycopy(exact, 0, bArr2, 0, 4);
            bArr2[4] = exact3[0];
            System.arraycopy(exact4, 0, bArr2, 5, exact4.length);
            return Socks5.parseReply(bArr2, length);
        }
        return null;
    }

    private Object[] psiphonUdpAssociate() {
        if (!PsiphonShare.egressReady(this.appContext)) {
            return null;
        }
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress("127.0.0.1", PsiphonShare.PSIPHON_SOCKS_PORT), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(5000);
            SocksClient.Session.greeting(socket.getInputStream(), socket.getOutputStream());
            Socks5.Reply replyUdpAssociateRequest = SocksClient.Session.udpAssociateRequest(socket.getInputStream(), socket.getOutputStream());
            if (replyUdpAssociateRequest.rep != 0) {
                throw new IOException("rep=" + replyUdpAssociateRequest.rep);
            }
            socket.setSoTimeout(0);
            return new Object[]{socket, replyUdpAssociateRequest.bndIpv4 == 0 ? InetAddress.getByName("127.0.0.1") : ipv4Address(replyUdpAssociateRequest.bndIpv4), Integer.valueOf(replyUdpAssociateRequest.bndPort)};
        } catch (Exception e) {
            try {
                socket.close();
            } catch (IOException e2) {
            }
            MeshInternet.diag(this.appContext, "Gateway: Psiphon UDP associate failed (" + String.valueOf(e) + ") — UDP/DNS falls back to direct egress (still inside Psiphon if its VPN covers Control).");
            return null;
        }
    }

    private void pumpBidirectional(Socket socket, Socket socket2) {
        Thread threadPumpOneWay = pumpOneWay(socket, socket2, "gw-pump-c2r");
        Thread threadPumpOneWay2 = pumpOneWay(socket2, socket, "gw-pump-r2c");
        try {
            try {
                threadPumpOneWay.join();
                threadPumpOneWay2.join();
                try {
                    socket.close();
                } catch (IOException e) {
                }
                socket2.close();
            } catch (InterruptedException e2) {
                Thread.currentThread().interrupt();
                try {
                    socket.close();
                } catch (IOException e3) {
                }
                socket2.close();
            } finally {
                try {
                    socket.close();
                } catch (IOException e4) {
                }
                try {
                    socket2.close();
                } catch (IOException e5) {
                }
            }
        } catch (IOException e6) {
        }
    }

    private Thread pumpOneWay(final Socket socket, final Socket socket2, String str) {
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.GatewayRelay$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                GatewayRelay.lambda$pumpOneWay$1(socket, socket2);
            }
        }, str);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    static /* synthetic */ void lambda$pumpOneWay$1(Socket socket, Socket socket2) {
        byte[] bArr = new byte[16384];
        try {
            try {
                InputStream inputStream = socket.getInputStream();
                OutputStream outputStream = socket2.getOutputStream();
                while (true) {
                    int i = inputStream.read(bArr);
                    if (i >= 0) {
                        if (i != 0) {
                            outputStream.write(bArr, 0, i);
                            outputStream.flush();
                        }
                    } else {
                        socket2.shutdownOutput();
                        return;
                    }
                }
            } catch (IOException e) {
                socket2.shutdownOutput();
            } catch (Throwable th) {
                try {
                    socket2.shutdownOutput();
                } catch (IOException e2) {
                }
                throw th;
            }
        } catch (IOException e3) {
        }
    }

    private void handleUdpAssociate(Socket socket, final InputStream inputStream, OutputStream outputStream) throws IOException {
        InetAddress inetAddressIpv4Address;
        ConcurrentHashMap concurrentHashMap;
        int i;
        InetAddress inetAddress;
        int i2;
        GatewayRelay gatewayRelay = this;
        InetAddress address = ((InetSocketAddress) socket.getLocalSocketAddress()).getAddress();
        InetAddress address2 = ((InetSocketAddress) socket.getRemoteSocketAddress()).getAddress();
        final DatagramSocket datagramSocket = new DatagramSocket(0, address);
        final DatagramSocket datagramSocket2 = new DatagramSocket();
        final Object[] objArrPsiphonUdpAssociate = psiphonUdpAssociate();
        InetAddress inetAddress2 = null;
        Socket socket2 = objArrPsiphonUdpAssociate != null ? (Socket) objArrPsiphonUdpAssociate[0] : null;
        if (objArrPsiphonUdpAssociate != null) {
            inetAddress2 = (InetAddress) objArrPsiphonUdpAssociate[1];
        }
        InetAddress inetAddress3 = inetAddress2;
        int iIntValue = objArrPsiphonUdpAssociate != null ? ((Integer) objArrPsiphonUdpAssociate[2]).intValue() : 0;
        if (objArrPsiphonUdpAssociate != null) {
            MeshInternet.diag(gatewayRelay.appContext, "Gateway: client UDP/DNS egress via Psiphon SOCKS associate.");
        }
        try {
            outputStream.write(Socks5.reply(0, ipv4Int(address), datagramSocket.getLocalPort()));
            outputStream.flush();
            final int[] iArr = {-1};
            ConcurrentHashMap concurrentHashMap2 = new ConcurrentHashMap();
            int i3 = iIntValue;
            InetAddress inetAddress4 = inetAddress3;
            // M2: capture copies; both locals are register-reassigned in the
            // loop below (always to the same object), so they are not
            // effectively final for the reply thread.
            final ConcurrentHashMap concurrentHashMapCapture = concurrentHashMap2;
            final InetAddress address2Capture = address2;
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.GatewayRelay$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    GatewayRelay.lambda$handleUdpAssociate$2(datagramSocket, datagramSocket2, iArr, objArrPsiphonUdpAssociate, concurrentHashMapCapture, address2Capture);
                }
            }, "gw-udp-reply");
            thread.setDaemon(true);
            thread.start();
            Thread thread2 = new Thread(new Runnable() { // from class: app.control.launcher.GatewayRelay$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    GatewayRelay.lambda$handleUdpAssociate$3(inputStream, datagramSocket, datagramSocket2);
                }
            }, "gw-udp-watch");
            thread2.setDaemon(true);
            thread2.start();
            DatagramPacket datagramPacket = new DatagramPacket(new byte[65535], 65535);
            while (!datagramSocket.isClosed()) {
                try {
                    datagramSocket.receive(datagramPacket);
                    if (datagramPacket.getAddress().equals(address2)) {
                        iArr[0] = datagramPacket.getPort();
                        Socks5.Datagram udp = Socks5.parseUdp(datagramPacket.getData(), datagramPacket.getLength());
                        if (udp != null) {
                            int iIpv4Int = udp.dstIpv4;
                            int i4 = udp.dstPort;
                            if (udp.dstDomain != null) {
                                try {
                                    InetAddress byName = InetAddress.getByName(udp.dstDomain);
                                    inetAddressIpv4Address = byName;
                                    iIpv4Int = ipv4Int(byName);
                                } catch (Exception e) {
                                    continue; // M3 parity: smali drops packet on resolve failure
                                }
                            } else {
                                inetAddressIpv4Address = ipv4Address(iIpv4Int);
                            }
                            if (iIpv4Int != 167772161 || i4 != 53) {
                                concurrentHashMap = concurrentHashMap2;
                            } else {
                                try {
                                    inetAddressIpv4Address = InetAddress.getByName(gatewayRelay.upstreamDns);
                                    concurrentHashMap = concurrentHashMap2;
                                    try {
                                        concurrentHashMap.put(ipv4Int(inetAddressIpv4Address) + ":53", new int[]{NatEngine.VIRTUAL_DNS_IP, 53});
                                    } catch (Exception e2) {
                                        continue; // M3 parity: smali drops packet
                                    }
                                } catch (Exception e3) {
                                    continue; // M3 parity: smali drops packet
                                }
                            }
                            int i5 = udp.dataLen;
                            byte[] bArr = new byte[i5];
                            InetAddress inetAddress5 = address2;
                            System.arraycopy(datagramPacket.getData(), udp.dataOff, bArr, 0, udp.dataLen);
                            if (objArrPsiphonUdpAssociate != null) {
                                // M2: wrapUdp throws no checked exception, so jadx's
                                // outer catch (IOException) was unreachable and left
                                // i2 unassigned on that road; keep the inner catch only.
                                byte[] bArrWrapUdp = Socks5.wrapUdp(iIpv4Int, i4, bArr, 0, i5);
                                i = i3;
                                inetAddress = inetAddress4;
                                i2 = i;
                                try {
                                    datagramSocket2.send(new DatagramPacket(bArrWrapUdp, bArrWrapUdp.length, inetAddress, i));
                                } catch (IOException e4) {
                                }
                            } else {
                                i2 = i3;
                                inetAddress = inetAddress4;
                                try {
                                    datagramSocket2.send(new DatagramPacket(bArr, i5, inetAddressIpv4Address, i4));
                                } catch (IOException e6) {
                                }
                            }
                            gatewayRelay = this;
                            i3 = i2;
                            concurrentHashMap2 = concurrentHashMap;
                            inetAddress4 = inetAddress;
                            address2 = inetAddress5;
                        }
                    }
                } catch (IOException e7) {
                }
            }
            try {
                thread.join(1000L);
            } catch (InterruptedException e8) {
                Thread.currentThread().interrupt();
            }
            datagramSocket.close();
            datagramSocket2.close();
            if (socket2 != null) {
                try {
                    socket2.close();
                } catch (IOException e9) {
                }
            }
        } catch (Throwable th) {
            datagramSocket.close();
            datagramSocket2.close();
            if (socket2 != null) {
                try {
                    socket2.close();
                    throw th;
                } catch (IOException e10) {
                    throw th;
                }
            }
            throw th;
        }
    }

    static /* synthetic */ void lambda$handleUdpAssociate$2(DatagramSocket datagramSocket, DatagramSocket datagramSocket2, int[] iArr, Object[] objArr, Map map, InetAddress inetAddress) {
        int i;
        int iIpv4Int;
        int i2;
        int port;
        DatagramPacket datagramPacket = new DatagramPacket(new byte[65535], 65535);
        while (!datagramSocket.isClosed()) {
            try {
                datagramSocket2.receive(datagramPacket);
                int i3 = iArr[0];
                if (i3 > 0) {
                    byte[] data = datagramPacket.getData();
                    int offset = datagramPacket.getOffset();
                    int length = datagramPacket.getLength();
                    if (objArr != null) {
                        Socks5.Datagram udp = Socks5.parseUdp(datagramPacket.getData(), datagramPacket.getLength());
                        if (udp == null) {
                            // M2: unparseable reply packet; drop it instead of
                            // wrapping/sending with uninitialized dst/offset/len.
                            continue;
                        }
                        iIpv4Int = udp.dstIpv4;
                        port = udp.dstPort;
                        byte[] data2 = datagramPacket.getData();
                        i = udp.dataOff;
                        i2 = udp.dataLen;
                        data = data2;
                    } else {
                        i = offset;
                        iIpv4Int = ipv4Int(datagramPacket.getAddress());
                        i2 = length;
                        port = datagramPacket.getPort();
                    }
                    int[] iArr2 = (int[]) map.get(iIpv4Int + ":" + port);
                    if (iArr2 != null) {
                        iIpv4Int = iArr2[0];
                    }
                    if (iArr2 != null) {
                        port = iArr2[1];
                    }
                    byte[] bArrWrapUdp = Socks5.wrapUdp(iIpv4Int, port, data, i, i2);
                    try {
                        // M2: jadx rendered three nested catch (IOException)
                        // layers; the outer two were unreachable.
                        datagramSocket.send(new DatagramPacket(bArrWrapUdp, bArrWrapUdp.length, inetAddress, i3));
                    } catch (IOException e) {
                    }
                }
            } catch (IOException e4) {
                return;
            }
        }
    }

    static /* synthetic */ void lambda$handleUdpAssociate$3(InputStream inputStream, DatagramSocket datagramSocket, DatagramSocket datagramSocket2) {
        try {
            do {
            } while (inputStream.read() >= 0);
        } catch (IOException e) {
            // M2: Runnable road cannot throw; a read error ends the watch
            // the same way EOF does, then the sockets close below.
        }
        datagramSocket.close();
        datagramSocket2.close();
    }

    private static InetAddress ipv4Address(int i) {
        try {
            return InetAddress.getByAddress(new byte[]{(byte) (i >> 24), (byte) (i >> 16), (byte) (i >> 8), (byte) i});
        } catch (Exception e) {
            throw new IllegalArgumentException("bad ipv4", e);
        }
    }

    private static int ipv4Int(InetAddress inetAddress) {
        byte[] address = inetAddress.getAddress();
        if (address.length != 4) {
            return 0;
        }
        return (address[3] & 255) | ((address[0] & 255) << 24) | ((address[1] & 255) << 16) | ((address[2] & 255) << 8);
    }
}
