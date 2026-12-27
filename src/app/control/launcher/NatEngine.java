/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import org.bouncycastle.asn1.cmc.BodyPartID;

public class NatEngine {
    public static final int MTU = 1500;
    public static final int TUN_ADDR = 167772162;
    public static final long UDP_IDLE_TIMEOUT_MS = 60000;
    public static final int VIRTUAL_DNS_IP = 167772161;
    private final Host host;
    private int ipId;
    private final IsnSource isnSource;
    private final Map<Long, TcpFlow> tcpFlows;
    private final Map<Integer, UdpFlow> udpFlows;

    public interface Host {
        void closeRemote(TcpFlow tcpFlow, boolean z);

        void emit(byte[] bArr);

        boolean isBlocked(String str);

        void onBlockedQuery();

        void openTcp(TcpFlow tcpFlow, int i, int i2);

        void sendUdp(int i, int i2, byte[] bArr);

        void writeRemote(TcpFlow tcpFlow, byte[] bArr);
    }

    public interface IsnSource {
        long next();
    }

    private static final class UdpFlow {
        final ArrayList<Integer> dnsIds = new ArrayList<>();
        int dstIp;
        int dstPort;
        long lastSeen;
        final int srcPort;

        UdpFlow(int i, int i2, int i3, long j) {
            this.srcPort = i;
            this.dstIp = i2;
            this.dstPort = i3;
            this.lastSeen = j;
        }
    }

    public NatEngine(Host host) {
        this(host, new IsnSource() { // from class: app.control.launcher.NatEngine.1
            private final SecureRandom rnd = new SecureRandom();

            @Override // app.control.launcher.NatEngine.IsnSource
            public long next() {
                return ((long) this.rnd.nextInt()) & BodyPartID.bodyIdMax;
            }
        });
    }

    public NatEngine(Host host, IsnSource isnSource) {
        this.tcpFlows = new HashMap();
        this.udpFlows = new HashMap();
        this.ipId = 1;
        this.host = host;
        this.isnSource = isnSource;
    }

    public synchronized int tcpFlowCount() {
        return this.tcpFlows.size();
    }

    public synchronized int udpFlowCount() {
        return this.udpFlows.size();
    }

    public synchronized void onPacket(byte[] bArr, int i, long j) {
        NatPackets.Ip ip = NatPackets.parseIp(bArr, i);
        if (ip == null) {
            return;
        }
        if (ip.isFragment()) {
            return;
        }
        if (ip.protocol == 6) {
            onTcp(ip, bArr, j);
        } else if (ip.protocol == 17) {
            onUdp(ip, bArr, j);
        }
    }

    private void onTcp(NatPackets.Ip ip, byte[] bArr, long j) {
        NatPackets.Tcp tcp = NatPackets.parseTcp(bArr, ip.payloadOff, ip.payloadLen);
        if (tcp == null) {
            return;
        }
        long jTcpKey = tcpKey(tcp.srcPort, ip.dst, tcp.dstPort);
        TcpFlow tcpFlow = this.tcpFlows.get(Long.valueOf(jTcpKey));
        if (tcpFlow == null) {
            if ((tcp.flags & 2) != 0 && (tcp.flags & 16) == 0) {
                newFlow(jTcpKey, ip, tcp, j).onSyn(tcp.seq, tcp.mss, tcp.window, j);
                return;
            }
            if ((tcp.flags & 4) == 0) {
                byte[] bArrBuildTcp = NatPackets.buildTcp(ip.dst, ip.src, tcp.dstPort, tcp.srcPort, 0L, (tcp.seq + ((long) tcp.payloadLen) + ((long) ((tcp.flags & 1) == 0 ? 0 : 1))) & BodyPartID.bodyIdMax, 20, 0, 0, new byte[0], 0, 0);
                Host host = this.host;
                int i = ip.dst;
                int i2 = ip.src;
                int i3 = this.ipId;
                this.ipId = i3 + 1;
                host.emit(NatPackets.buildIp(i, i2, 6, bArrBuildTcp, i3));
                return;
            }
            return;
        }
        tcpFlow.onSegment(tcp.flags, tcp.seq, tcp.ack, tcp.window, bArr, tcp.payloadOff, tcp.payloadLen, j);
    }

    private TcpFlow newFlow(final long j, NatPackets.Ip ip, NatPackets.Tcp tcp, long j2) {
        final int i = ip.dst;
        final int i2 = tcp.dstPort;
        final TcpFlow[] tcpFlowArr = new TcpFlow[1];
        TcpFlow tcpFlow = new TcpFlow(ip.src, tcp.srcPort, ip.dst, tcp.dstPort, this.isnSource.next(), new TcpFlow.Sink() { // from class: app.control.launcher.NatEngine.2
            @Override // app.control.launcher.TcpFlow.Sink
            public void emit(byte[] bArr) {
                NatEngine.this.host.emit(bArr);
            }

            @Override // app.control.launcher.TcpFlow.Sink
            public void toRemote(byte[] bArr) {
                NatEngine.this.host.writeRemote(tcpFlowArr[0], bArr);
            }

            @Override // app.control.launcher.TcpFlow.Sink
            public void closeRemote(boolean z) {
                NatEngine.this.host.closeRemote(tcpFlowArr[0], z);
            }

            @Override // app.control.launcher.TcpFlow.Sink
            public void openRemote() {
                NatEngine.this.host.openTcp(tcpFlowArr[0], i, i2);
            }

            @Override // app.control.launcher.TcpFlow.Sink
            public void remove() {
                NatEngine.this.tcpFlows.remove(Long.valueOf(j));
                NatEngine.this.host.closeRemote(tcpFlowArr[0], false);
            }
        }, j2);
        tcpFlowArr[0] = tcpFlow;
        this.tcpFlows.put(Long.valueOf(j), tcpFlow);
        return tcpFlow;
    }

    static long tcpKey(int i, int i2, int i3) {
        return (((long) i3) << 16) | (((long) i2) << 32) | (((long) i) & 65535);
    }

    private void onUdp(NatPackets.Ip ip, byte[] bArr, long j) {
        NatPackets.Udp udp = NatPackets.parseUdp(bArr, ip.payloadOff, ip.payloadLen);
        if (udp == null) {
            return;
        }
        UdpFlow udpFlow = this.udpFlows.get(Integer.valueOf(udp.srcPort));
        if (udpFlow == null) {
            udpFlow = new UdpFlow(udp.srcPort, ip.dst, udp.dstPort, j);
            this.udpFlows.put(Integer.valueOf(udp.srcPort), udpFlow);
        }
        udpFlow.dstIp = ip.dst;
        udpFlow.dstPort = udp.dstPort;
        udpFlow.lastSeen = j;
        byte[] bArr2 = new byte[udp.payloadLen];
        System.arraycopy(bArr, udp.payloadOff, bArr2, 0, udp.payloadLen);
        if (udp.dstPort == 53 && NatPackets.isDnsQuery(bArr2)) {
            int iDnsId = NatPackets.dnsId(bArr2);
            if (iDnsId >= 0) {
                udpFlow.dnsIds.add(Integer.valueOf(iDnsId));
                if (udpFlow.dnsIds.size() > 8) {
                    udpFlow.dnsIds.remove(0);
                }
            }
            String qName = NatPackets.parseQName(bArr2);
            if (qName != null && this.host.isBlocked(qName)) {
                byte[] bArrNxDomain = NatPackets.nxDomain(bArr2);
                byte[] bArrBuildUdp = NatPackets.buildUdp(ip.dst, ip.src, udp.dstPort, udp.srcPort, bArrNxDomain, 0, bArrNxDomain.length);
                Host host = this.host;
                int i = ip.dst;
                int i2 = ip.src;
                int i3 = this.ipId;
                this.ipId = i3 + 1;
                host.emit(NatPackets.buildIp(i, i2, 17, bArrBuildUdp, i3));
                this.host.onBlockedQuery();
                return;
            }
        }
        this.host.sendUdp(ip.dst, udp.dstPort, bArr2);
    }

    public synchronized void onUdpReply(int i, int i2, byte[] bArr, long j) {
        int iDnsId;
        if (i2 == 53) {
            try {
                iDnsId = NatPackets.dnsId(bArr);
            } catch (Throwable th) {
                throw th;
            }
        } else {
            iDnsId = -1;
        }
        UdpFlow udpFlow = null;
        for (UdpFlow udpFlow2 : this.udpFlows.values()) {
            if (udpFlow2.dstIp == i && udpFlow2.dstPort == i2) {
                if (udpFlow == null || udpFlow2.lastSeen > udpFlow.lastSeen) {
                    udpFlow = udpFlow2;
                }
                if (iDnsId >= 0 && udpFlow2.dnsIds.contains(Integer.valueOf(iDnsId))) {
                    udpFlow = udpFlow2;
                    break;
                }
            }
        }
        if (udpFlow == null) {
            return;
        }
        udpFlow.lastSeen = j;
        byte[] bArrBuildUdp = NatPackets.buildUdp(i, TUN_ADDR, i2, udpFlow.srcPort, bArr, 0, bArr.length);
        Host host = this.host;
        int i3 = this.ipId;
        this.ipId = i3 + 1;
        host.emit(NatPackets.buildIp(i, TUN_ADDR, 17, bArrBuildUdp, i3));
    }

    public synchronized void tcpConnected(TcpFlow tcpFlow, long j) {
        tcpFlow.onRemoteConnected(j);
    }

    public synchronized void tcpFailed(TcpFlow tcpFlow, long j) {
        tcpFlow.onRemoteFailed(j);
    }

    public synchronized void tcpData(TcpFlow tcpFlow, byte[] bArr, int i, int i2, long j) {
        tcpFlow.onRemoteData(bArr, i, i2, j);
    }

    public synchronized void tcpClosed(TcpFlow tcpFlow, long j) {
        tcpFlow.onRemoteClosed(j);
    }

    public synchronized void onTick(long j) {
        Iterator it = new ArrayList(this.tcpFlows.values()).iterator();
        while (it.hasNext()) {
            ((TcpFlow) it.next()).onTick(j);
        }
        for (UdpFlow udpFlow : new ArrayList<UdpFlow>(this.udpFlows.values())) {
            if (j - udpFlow.lastSeen > 60000) {
                this.udpFlows.remove(Integer.valueOf(udpFlow.srcPort));
            }
        }
    }

    public synchronized void shutdown(long j) {
        Iterator it = new ArrayList(this.tcpFlows.values()).iterator();
        while (it.hasNext()) {
            ((TcpFlow) it.next()).abort(j);
        }
        this.tcpFlows.clear();
        this.udpFlows.clear();
    }
}
