/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import org.bouncycastle.asn1.cmc.BodyPartID;

public final class Socks5 {
    public static final int ATYP_DOMAIN = 3;
    public static final int ATYP_IPV4 = 1;
    public static final int ATYP_IPV6 = 4;
    public static final int CMD_BIND = 2;
    public static final int CMD_CONNECT = 1;
    public static final int CMD_UDP_ASSOCIATE = 3;
    public static final int METHOD_NONE_ACCEPTABLE = 255;
    public static final int METHOD_NO_AUTH = 0;
    public static final int REP_ADDR_UNSUPPORTED = 8;
    public static final int REP_CMD_UNSUPPORTED = 7;
    public static final int REP_CONN_REFUSED = 5;
    public static final int REP_GENERAL_FAILURE = 1;
    public static final int REP_HOST_UNREACHABLE = 4;
    public static final int REP_NET_UNREACHABLE = 3;
    public static final int REP_NOT_ALLOWED = 2;
    public static final int REP_OK = 0;
    public static final int REP_TTL_EXPIRED = 6;
    public static final int VER = 5;

    public static final class Datagram {
        public int dataLen;
        public int dataOff;
        public String dstDomain;
        public int dstIpv4;
        public int dstPort;
        public int frag;
    }

    public static final class Reply {
        public int bndIpv4;
        public int bndPort;
        public int rep;
    }

    public static final class Request {
        public int atyp;
        public int cmd;
        public String domain;
        public int ipv4;
        public int port;
    }

    private Socks5() {
    }

    public static byte[] greeting() {
        return new byte[]{5, 1, 0};
    }

    public static int parseGreetingReply(byte[] bArr, int i) {
        if (bArr == null || i < 2 || bArr[0] != 5) {
            return -1;
        }
        return bArr[1] & 255;
    }

    public static byte[] greetingReply(int i) {
        return new byte[]{5, (byte) i};
    }

    public static boolean greetingOffersNoAuth(byte[] bArr, int i) {
        if (bArr == null || i < 3 || bArr[0] != 5) {
            return false;
        }
        int i2 = bArr[1] & 255;
        if (i < i2 + 2) {
            return false;
        }
        for (int i3 = 0; i3 < i2; i3++) {
            if ((bArr[i3 + 2] & 255) == 0) {
                return true;
            }
        }
        return false;
    }

    public static byte[] request(int i, int i2, int i3) {
        byte[] bArr = new byte[10];
        bArr[0] = 5;
        bArr[1] = (byte) i;
        bArr[2] = 0;
        bArr[3] = 1;
        NatPackets.put32(bArr, 4, ((long) i2) & BodyPartID.bodyIdMax);
        NatPackets.put16(bArr, 8, i3);
        return bArr;
    }

    public static byte[] requestDomain(int i, String str, int i2) {
        byte[] bytes = str.getBytes(StandardCharsets.US_ASCII);
        byte[] bArr = new byte[bytes.length + 7];
        bArr[0] = 5;
        bArr[1] = (byte) i;
        bArr[2] = 0;
        bArr[3] = 3;
        bArr[4] = (byte) bytes.length;
        System.arraycopy(bytes, 0, bArr, 5, bytes.length);
        NatPackets.put16(bArr, bytes.length + 5, i2);
        return bArr;
    }

    public static Request parseRequest(byte[] bArr, int i) {
        if (bArr == null || i < 7 || bArr[0] != 5) {
            return null;
        }
        Request request = new Request();
        request.cmd = bArr[1] & 255;
        request.atyp = bArr[3] & 255;
        if (request.atyp != 1) {
            if (request.atyp != 3) {
                return null;
            }
            int i2 = bArr[4] & 255;
            if (i < i2 + 7) {
                return null;
            }
            request.domain = new String(bArr, 5, i2, StandardCharsets.US_ASCII);
            request.port = NatPackets.u16(bArr, i2 + 5);
        } else {
            if (i < 10) {
                return null;
            }
            request.ipv4 = (int) NatPackets.u32(bArr, 4);
            request.port = NatPackets.u16(bArr, 8);
        }
        return request;
    }

    public static byte[] reply(int i, int i2, int i3) {
        byte[] bArr = new byte[10];
        bArr[0] = 5;
        bArr[1] = (byte) i;
        bArr[2] = 0;
        bArr[3] = 1;
        NatPackets.put32(bArr, 4, ((long) i2) & BodyPartID.bodyIdMax);
        NatPackets.put16(bArr, 8, i3);
        return bArr;
    }

    public static Reply parseReply(byte[] bArr, int i) {
        if (bArr == null || i < 7 || bArr[0] != 5) {
            return null;
        }
        Reply reply = new Reply();
        reply.rep = bArr[1] & 255;
        int i2 = bArr[3] & 255;
        if (i2 == 1) {
            if (i < 10) {
                return null;
            }
            reply.bndIpv4 = (int) NatPackets.u32(bArr, 4);
            reply.bndPort = NatPackets.u16(bArr, 8);
        } else {
            if (i2 != 3) {
                return null;
            }
            int i3 = bArr[4] & 255;
            if (i < i3 + 7) {
                return null;
            }
            reply.bndPort = NatPackets.u16(bArr, i3 + 5);
        }
        return reply;
    }

    public static byte[] wrapUdp(int i, int i2, byte[] bArr, int i3, int i4) {
        byte[] bArr2 = new byte[i4 + 10];
        bArr2[0] = 0;
        bArr2[1] = 0;
        bArr2[2] = 0;
        bArr2[3] = 1;
        NatPackets.put32(bArr2, 4, ((long) i) & BodyPartID.bodyIdMax);
        NatPackets.put16(bArr2, 8, i2);
        if (i4 > 0) {
            System.arraycopy(bArr, i3, bArr2, 10, i4);
        }
        return bArr2;
    }

    public static Datagram parseUdp(byte[] bArr, int i) {
        int i2;
        int i3;
        if (bArr == null || i < 10 || bArr[2] != 0) {
            return null;
        }
        Datagram datagram = new Datagram();
        datagram.frag = 0;
        int i4 = bArr[3] & 255;
        if (i4 == 1) {
            datagram.dstIpv4 = (int) NatPackets.u32(bArr, 4);
            datagram.dstPort = NatPackets.u16(bArr, 8);
            datagram.dataOff = 10;
            datagram.dataLen = i - 10;
        } else {
            if (i4 != 3 || i < (i3 = (i2 = bArr[4] & 255) + 7)) {
                return null;
            }
            datagram.dstDomain = new String(bArr, 5, i2, StandardCharsets.US_ASCII);
            datagram.dstPort = NatPackets.u16(bArr, i2 + 5);
            datagram.dataOff = i3;
            datagram.dataLen = i - i3;
        }
        return datagram;
    }
}
