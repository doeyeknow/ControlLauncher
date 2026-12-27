/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import org.bouncycastle.asn1.cmc.BodyPartID;

public final class NatPackets {
    public static final int PROTO_ICMP = 1;
    public static final int PROTO_TCP = 6;
    public static final int PROTO_UDP = 17;
    public static final int TCP_ACK = 16;
    public static final int TCP_FIN = 1;
    public static final int TCP_PSH = 8;
    public static final int TCP_RST = 4;
    public static final int TCP_SYN = 2;
    public static final int TCP_URG = 32;

    public static final class Tcp {
        public long ack;
        public int dataOff;
        public int dstPort;
        public int flags;
        public int mss;
        public int payloadLen;
        public int payloadOff;
        public long seq;
        public int srcPort;
        public int window;
    }

    public static final class Udp {
        public int dstPort;
        public int len;
        public int payloadLen;
        public int payloadOff;
        public int srcPort;
    }

    private NatPackets() {
    }

    public static int u8(byte[] bArr, int i) {
        return bArr[i] & 255;
    }

    public static int u16(byte[] bArr, int i) {
        return (bArr[i + 1] & 255) | ((bArr[i] & 255) << 8);
    }

    public static long u32(byte[] bArr, int i) {
        return ((long) (bArr[i + 3] & 255)) | (((long) (bArr[i] & 255)) << 24) | (((long) (bArr[i + 1] & 255)) << 16) | (((long) (bArr[i + 2] & 255)) << 8);
    }

    public static void put16(byte[] bArr, int i, int i2) {
        bArr[i] = (byte) (i2 >> 8);
        bArr[i + 1] = (byte) i2;
    }

    public static void put32(byte[] bArr, int i, long j) {
        bArr[i] = (byte) (j >> 24);
        bArr[i + 1] = (byte) (j >> 16);
        bArr[i + 2] = (byte) (j >> 8);
        bArr[i + 3] = (byte) j;
    }

    public static int ip(int i, int i2, int i3, int i4) {
        return (i << 24) | (i2 << 16) | (i3 << 8) | i4;
    }

    public static String ipString(int i) {
        return ((i >> 24) & 255) + "." + ((i >> 16) & 255) + "." + ((i >> 8) & 255) + "." + (i & 255);
    }

    public static int checksum(byte[] bArr, int i, int i2) {
        int i3 = i2 + i;
        long j = 0;
        while (true) {
            int i4 = i + 1;
            if (i4 >= i3) {
                break;
            }
            j += (long) ((bArr[i4] & 255) | ((bArr[i] & 255) << 8));
            i += 2;
        }
        if (i < i3) {
            j += (long) ((bArr[i] & 255) << 8);
        }
        while (true) {
            long j2 = j >> 16;
            if (j2 == 0) {
                return (int) ((~j) & 65535);
            }
            j = (j & 65535) + j2;
        }
    }

    public static final class Ip {
        public int dst;
        public int fragOffset;
        public int id;
        public int ihl;
        public boolean moreFragments;
        public int payloadLen;
        public int payloadOff;
        public int protocol;
        public int src;
        public int totalLen;
        public int ttl;

        public boolean isFragment() {
            return this.moreFragments || this.fragOffset != 0;
        }
    }

    public static Ip parseIp(byte[] bArr, int i) {
        int i2;
        int iU16;
        if (bArr == null || i < 20) {
            return null;
        }
        if ((bArr[0] >> 4) != 4 || (i2 = (bArr[0] & 15) * 4) < 20 || i < i2 || (iU16 = u16(bArr, 2)) < i2 || iU16 > i || checksum(bArr, 0, i2) != 0) {
            return null;
        }
        Ip ip = new Ip();
        ip.ihl = i2;
        ip.totalLen = iU16;
        ip.id = u16(bArr, 4);
        int iU17 = u16(bArr, 6);
        ip.moreFragments = (iU17 & 8192) != 0;
        ip.fragOffset = iU17 & 8191;
        ip.ttl = u8(bArr, 8);
        ip.protocol = u8(bArr, 9);
        ip.src = (int) u32(bArr, 12);
        ip.dst = (int) u32(bArr, 16);
        ip.payloadOff = i2;
        ip.payloadLen = iU16 - i2;
        return ip;
    }

    public static byte[] buildIp(int i, int i2, int i3, byte[] bArr, int i4) {
        int length = bArr.length + 20;
        byte[] bArr2 = new byte[length];
        bArr2[0] = 69;
        bArr2[1] = 0;
        put16(bArr2, 2, length);
        put16(bArr2, 4, i4 & 65535);
        put16(bArr2, 6, 0);
        bArr2[8] = 64;
        bArr2[9] = (byte) i3;
        put32(bArr2, 12, ((long) i) & BodyPartID.bodyIdMax);
        put32(bArr2, 16, ((long) i2) & BodyPartID.bodyIdMax);
        put16(bArr2, 10, checksum(bArr2, 0, 20));
        System.arraycopy(bArr, 0, bArr2, 20, bArr.length);
        return bArr2;
    }

    public static Tcp parseTcp(byte[] bArr, int i, int i2) {
        int i3;
        int i4;
        int iU8;
        int i5;
        if (bArr == null || i2 < 20 || (i3 = i + 20) > bArr.length || (i4 = (bArr[i + 12] >> 4) * 4) < 20 || i4 > i2) {
            return null;
        }
        Tcp tcp = new Tcp();
        tcp.srcPort = u16(bArr, i);
        tcp.dstPort = u16(bArr, i + 2);
        tcp.seq = u32(bArr, i + 4);
        tcp.ack = u32(bArr, i + 8);
        tcp.flags = bArr[i + 13] & 63;
        tcp.window = u16(bArr, i + 14);
        tcp.dataOff = i4;
        int i6 = i + i4;
        tcp.payloadOff = i6;
        tcp.payloadLen = i2 - i4;
        while (i3 < i6) {
            int iU9 = u8(bArr, i3);
            if (iU9 == 0) {
                break;
            }
            if (iU9 != 1) {
                int i7 = i3 + 1;
                if (i7 >= i6 || (iU8 = u8(bArr, i7)) < 2 || (i5 = i3 + iU8) > i6) {
                    break;
                }
                if (iU9 == 2 && iU8 == 4) {
                    tcp.mss = u16(bArr, i3 + 2);
                }
                i3 = i5;
            } else {
                i3++;
            }
        }
        return tcp;
    }

    public static byte[] buildTcp(int i, int i2, int i3, int i4, long j, long j2, int i5, int i6, int i7, byte[] bArr, int i8, int i9) {
        int i10 = (i7 > 0 ? 4 : 0) + 20;
        int i11 = i10 + i9;
        byte[] bArr2 = new byte[i11];
        put16(bArr2, 0, i3);
        put16(bArr2, 2, i4);
        put32(bArr2, 4, j);
        put32(bArr2, 8, j2);
        bArr2[12] = (byte) ((i10 / 4) << 4);
        bArr2[13] = (byte) (i5 & 63);
        put16(bArr2, 14, i6 & 65535);
        put16(bArr2, 16, 0);
        put16(bArr2, 18, 0);
        if (i7 > 0) {
            bArr2[20] = 2;
            bArr2[21] = 4;
            put16(bArr2, 22, i7);
        }
        if (i9 > 0) {
            System.arraycopy(bArr, i8, bArr2, i10, i9);
        }
        put16(bArr2, 16, tcpChecksum(i, i2, bArr2, i11));
        return bArr2;
    }

    public static int tcpChecksum(int i, int i2, byte[] bArr, int i3) {
        long j = ((long) ((i >> 16) & 65535)) + 0 + ((long) (i & 65535)) + ((long) ((i2 >> 16) & 65535)) + ((long) (i2 & 65535)) + 6 + ((long) i3);
        int i4 = 0;
        while (true) {
            int i5 = i4 + 1;
            if (i5 >= i3) {
                break;
            }
            j += (long) ((bArr[i5] & 255) | ((bArr[i4] & 255) << 8));
            i4 += 2;
        }
        if (i4 < i3) {
            j += (long) ((bArr[i4] & 255) << 8);
        }
        while (true) {
            long j2 = j >> 16;
            if (j2 == 0) {
                return (int) ((~j) & 65535);
            }
            j = (j & 65535) + j2;
        }
    }

    public static Udp parseUdp(byte[] bArr, int i, int i2) {
        int i3;
        int iU16;
        if (bArr == null || i2 < 8 || (i3 = i + 8) > bArr.length || (iU16 = u16(bArr, i + 4)) < 8 || iU16 > i2) {
            return null;
        }
        Udp udp = new Udp();
        udp.srcPort = u16(bArr, i);
        udp.dstPort = u16(bArr, i + 2);
        udp.len = iU16;
        udp.payloadOff = i3;
        udp.payloadLen = iU16 - 8;
        return udp;
    }

    public static byte[] buildUdp(int i, int i2, int i3, int i4, byte[] bArr, int i5, int i6) {
        int i7 = i6 + 8;
        byte[] bArr2 = new byte[i7];
        put16(bArr2, 0, i3);
        put16(bArr2, 2, i4);
        put16(bArr2, 4, i7);
        put16(bArr2, 6, 0);
        if (i6 > 0) {
            System.arraycopy(bArr, i5, bArr2, 8, i6);
        }
        int iUdpChecksum = udpChecksum(i, i2, bArr2, i7);
        if (iUdpChecksum == 0) {
            iUdpChecksum = 65535;
        }
        put16(bArr2, 6, iUdpChecksum);
        return bArr2;
    }

    public static int udpChecksum(int i, int i2, byte[] bArr, int i3) {
        long j = ((long) ((i >> 16) & 65535)) + 0 + ((long) (i & 65535)) + ((long) ((i2 >> 16) & 65535)) + ((long) (i2 & 65535)) + 17 + ((long) i3);
        int i4 = 0;
        while (true) {
            int i5 = i4 + 1;
            if (i5 >= i3) {
                break;
            }
            j += (long) ((bArr[i5] & 255) | ((bArr[i4] & 255) << 8));
            i4 += 2;
        }
        if (i4 < i3) {
            j += (long) ((bArr[i4] & 255) << 8);
        }
        while (true) {
            long j2 = j >> 16;
            if (j2 == 0) {
                return (int) ((~j) & 65535);
            }
            j = (j & 65535) + j2;
        }
    }

    public static int dnsId(byte[] bArr) {
        if (bArr == null || bArr.length < 2) {
            return -1;
        }
        return u16(bArr, 0);
    }

    public static boolean isDnsQuery(byte[] bArr) {
        return bArr != null && bArr.length >= 12 && (bArr[2] & 128) == 0;
    }

    public static String parseQName(byte[] bArr) {
        int i;
        if (bArr != null) {
            try {
                if (bArr.length >= 13) {
                    StringBuilder sb = new StringBuilder();
                    int i2 = 12;
                    while (true) {
                        int i3 = 0;
                        if (i2 >= bArr.length || (i = bArr[i2] & 255) == 0) {
                            break; // M2: jadx duplicated break removed
                        }
                        if (i > 63) {
                            return null;
                        }
                        i2++;
                        while (i3 < i && i2 < bArr.length) {
                            sb.append((char) (bArr[i2] & 255));
                            i3++;
                            i2++;
                        }
                        sb.append('.');
                    }
                    if (sb.length() == 0) {
                        return null;
                    }
                    return sb.substring(0, sb.length() - 1);
                }
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public static byte[] nxDomain(byte[] bArr) {
        int i = 12;
        while (i < bArr.length && bArr[i] != 0) {
            i += (bArr[i] & 255) + 1;
        }
        int iMin = Math.min(bArr.length, i + 5);
        byte[] bArr2 = new byte[iMin];
        System.arraycopy(bArr, 0, bArr2, 0, iMin);
        bArr2[2] = (byte) ((bArr[2] & 1) | 128);
        bArr2[3] = -125;
        bArr2[6] = 0;
        bArr2[7] = 0;
        bArr2[8] = 0;
        bArr2[9] = 0;
        bArr2[10] = 0;
        bArr2[11] = 0;
        return bArr2;
    }
}
