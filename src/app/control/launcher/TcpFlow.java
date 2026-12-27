/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Queue;
import org.bouncycastle.asn1.cmc.BodyPartID;

public class TcpFlow {
    public static final int ADVERTISED_WINDOW = 65535;
    private static final long CLOSE_TIMEOUT_MS = 60000;
    public static final int MY_MSS = 1460;
    public static final int PENDING_CAP = 65536;
    private static final long SYN_RECEIVED_TIMEOUT_MS = 30000;
    private final int clientIp;
    private final int clientPort;
    private int dupAckCount;
    private long expectSeq;
    private boolean finPending;
    private long forwardedSeq;
    private int ipId;
    private final long isn;
    private byte[] lastEmitted;
    private boolean remoteEof;
    private boolean remoteReady;
    private long sendBase;
    private long sendNext;
    private final int serverIp;
    private final int serverPort;
    private final Sink sink;
    private long stateEnteredAt;
    private State state = State.SYN_RECEIVED;
    private int clientMss = 536;
    private int clientWindow = 65535;
    private final ByteArrayOutputStream pending = new ByteArrayOutputStream();
    private final ByteArrayOutputStream outPending = new ByteArrayOutputStream();
    private final Queue<Sent> unacked = new ArrayDeque();
    private long lastAckSeen = -1;

    public interface Sink {
        void closeRemote(boolean z);

        void emit(byte[] bArr);

        void openRemote();

        void remove();

        void toRemote(byte[] bArr);
    }

    public enum State {
        SYN_RECEIVED,
        ESTABLISHED,
        CLOSE_WAIT,
        LAST_ACK,
        FIN_WAIT_1,
        FIN_WAIT_2,
        CLOSED
    }

    private static final class Sent {
        final int dataLen;
        final boolean fin;
        final byte[] packet;
        final long seq;
        final int seqLen;

        Sent(long j, byte[] bArr, int i, boolean z, boolean z2) {
            this.seq = j;
            this.packet = bArr;
            this.dataLen = i;
            this.fin = z;
            this.seqLen = i + (z ? 1 : 0) + (z2 ? 1 : 0);
        }
    }

    public TcpFlow(int i, int i2, int i3, int i4, long j, Sink sink, long j2) {
        this.clientIp = i;
        this.clientPort = i2;
        this.serverIp = i3;
        this.serverPort = i4;
        this.isn = BodyPartID.bodyIdMax & j;
        this.sink = sink;
        this.stateEnteredAt = j2;
        this.ipId = (int) (65535 & j);
        this.sendNext = this.isn;
        this.sendBase = this.isn;
    }

    static int seqDiff(long j, long j2) {
        return (int) ((j - j2) & BodyPartID.bodyIdMax);
    }

    static boolean seqLt(long j, long j2) {
        return seqDiff(j, j2) < 0;
    }

    static boolean seqLe(long j, long j2) {
        return seqDiff(j, j2) <= 0;
    }

    static boolean seqGt(long j, long j2) {
        return seqDiff(j, j2) > 0;
    }

    public State state() {
        return this.state;
    }

    public long expectSeq() {
        return this.expectSeq;
    }

    public long forwardedSeq() {
        return this.forwardedSeq;
    }

    public long sendNext() {
        return this.sendNext;
    }

    public long sendBase() {
        return this.sendBase;
    }

    public int unackedSegments() {
        return this.unacked.size();
    }

    public int unackedBytes() {
        Iterator<Sent> it = this.unacked.iterator();
        int i = 0;
        while (it.hasNext()) {
            i += it.next().dataLen;
        }
        return i;
    }

    public int pendingLen() {
        return this.pending.size();
    }

    public int backlogBytes() {
        return unackedBytes() + this.outPending.size() + this.pending.size();
    }

    public void onSyn(long j, int i, int i2, long j2) {
        if (i > 0) {
            this.clientMss = Math.min(i, 65535);
        }
        this.clientWindow = i2;
        this.expectSeq = (j + 1) & BodyPartID.bodyIdMax;
        this.forwardedSeq = this.expectSeq;
        this.stateEnteredAt = j2;
        sendSynAck();
        this.sink.openRemote();
    }

    private void sendSynAck() {
        this.sink.emit(wrap(NatPackets.buildTcp(this.serverIp, this.clientIp, this.serverPort, this.clientPort, this.isn, this.expectSeq, 18, 65535, MY_MSS, new byte[0], 0, 0)));
        this.unacked.add(new Sent(this.isn, this.lastEmitted, 0, false, true));
        this.sendNext = (this.isn + 1) & BodyPartID.bodyIdMax;
    }

    private byte[] wrap(byte[] bArr) {
        int i = this.serverIp;
        int i2 = this.clientIp;
        int i3 = this.ipId;
        this.ipId = i3 + 1;
        this.lastEmitted = NatPackets.buildIp(i, i2, 6, bArr, i3);
        return this.lastEmitted;
    }

    private void sendAck() {
        this.sink.emit(wrap(NatPackets.buildTcp(this.serverIp, this.clientIp, this.serverPort, this.clientPort, this.sendNext, this.forwardedSeq, 16, 65535, 0, new byte[0], 0, 0)));
    }

    private void sendRst() {
        this.sink.emit(wrap(NatPackets.buildTcp(this.serverIp, this.clientIp, this.serverPort, this.clientPort, this.sendNext, this.forwardedSeq, 20, 0, 0, new byte[0], 0, 0)));
    }

    public void onSegment(int i, long j, long j2, int i2, byte[] bArr, int i3, int i4, long j3) {
        boolean zProcessAck;
        if (this.state == State.CLOSED) {
            return;
        }
        boolean z = false;
        if ((i & 4) != 0) {
            close(j3);
            this.sink.closeRemote(false);
            return;
        }
        if ((i & 2) == 0 || this.state != State.SYN_RECEIVED) {
            this.clientWindow = i2;
            if ((i & 16) == 0) {
                zProcessAck = false;
            } else {
                zProcessAck = processAck(j2, j3);
                if (this.state == State.CLOSED) {
                    return;
                }
            }
            if (i4 > 0) {
                if (j == this.expectSeq) {
                    if (!this.remoteReady) {
                        if (this.pending.size() + i4 <= 65536) {
                            this.pending.write(bArr, i3, i4);
                            this.expectSeq = (this.expectSeq + ((long) i4)) & BodyPartID.bodyIdMax;
                            z = true;
                        } else {
                            sendAck();
                        }
                    } else {
                        byte[] bArr2 = new byte[i4];
                        System.arraycopy(bArr, i3, bArr2, 0, i4);
                        this.sink.toRemote(bArr2);
                        this.forwardedSeq = (this.forwardedSeq + ((long) i4)) & BodyPartID.bodyIdMax;
                        this.expectSeq = this.forwardedSeq;
                        z = true;
                    }
                } else if (seqLt(j, this.expectSeq)) {
                    sendAck();
                } else {
                    sendAck();
                }
            }
            if ((i & 1) != 0) {
                if ((((((long) i4) + j) & BodyPartID.bodyIdMax) == this.expectSeq || (i4 > 0 && j == this.expectSeq && !z)) && (i4 == 0 || z)) {
                    this.expectSeq = (this.expectSeq + 1) & BodyPartID.bodyIdMax;
                    onClientFin(j3);
                    sendAck();
                    return;
                } else if (i4 == 0 && !z) {
                    sendAck();
                }
            }
            if (z) {
                sendAck();
                return;
            } else {
                if (zProcessAck) {
                    tryFlush(j3);
                    return;
                }
                return;
            }
        }
        sendSynAckRetransmit();
    }

    private void sendSynAckRetransmit() {
        Sent sentPeek = this.unacked.peek();
        if (sentPeek != null) {
            this.sink.emit(sentPeek.packet);
        }
    }

    private boolean processAck(long j, long j2) {
        if (seqLe(j, this.sendBase)) {
            if (this.unacked.isEmpty()) {
                this.dupAckCount = 0;
                this.lastAckSeen = j;
                return false;
            }
            if (j == this.sendBase && this.lastAckSeen == j) {
                this.dupAckCount++;
                if (this.dupAckCount >= 3) {
                    this.dupAckCount = 0;
                    Sent sentPeek = this.unacked.peek();
                    if (sentPeek != null) {
                        this.sink.emit(sentPeek.packet);
                    }
                }
            } else if (j == this.sendBase) {
                this.lastAckSeen = j;
                this.dupAckCount = 1;
            }
            return false;
        }
        if (seqGt(j, this.sendNext)) {
            return false;
        }
        while (!this.unacked.isEmpty()) {
            Sent sentPeek2 = this.unacked.peek();
            if (!seqLe((sentPeek2.seq + ((long) sentPeek2.seqLen)) & BodyPartID.bodyIdMax, j)) {
                break;
            }
            this.unacked.poll();
        }
        this.sendBase = j;
        this.dupAckCount = 0;
        this.lastAckSeen = j;
        if (this.state == State.SYN_RECEIVED && seqLe(this.sendNext, j)) {
            setState(State.ESTABLISHED, j2);
        } else if (this.state == State.FIN_WAIT_1 && seqLe(this.sendNext, j)) {
            setState(State.FIN_WAIT_2, j2);
        } else if (this.state == State.LAST_ACK && seqLe(this.sendNext, j)) {
            close(j2);
        }
        return true;
    }

    private void onClientFin(long j) {
        switch (this.state) {
            case ESTABLISHED:
                setState(State.CLOSE_WAIT, j);
                halfCloseRemote();
                break;
            case FIN_WAIT_1:
                setState(State.LAST_ACK, j);
                halfCloseRemote();
                break;
            case FIN_WAIT_2:
                close(j);
                break;
            case SYN_RECEIVED:
                setState(State.CLOSE_WAIT, j);
                halfCloseRemote();
                break;
        }
    }

    private void halfCloseRemote() {
        if (this.remoteReady) {
            this.sink.closeRemote(true);
        } else {
            this.finPending = true;
        }
    }

    private void setState(State state) {
        setState(state, System.currentTimeMillis());
    }

    private void setState(State state, long j) {
        this.state = state;
        this.stateEnteredAt = j;
    }

    private void close(long j) {
        if (this.state == State.CLOSED) {
            return;
        }
        this.state = State.CLOSED;
        this.stateEnteredAt = j;
        this.sink.remove();
    }

    public void onRemoteConnected(long j) {
        if (this.state == State.CLOSED) {
            return;
        }
        this.remoteReady = true;
        if (this.pending.size() > 0) {
            byte[] byteArray = this.pending.toByteArray();
            this.pending.reset();
            this.sink.toRemote(byteArray);
            this.forwardedSeq = (this.forwardedSeq + ((long) byteArray.length)) & BodyPartID.bodyIdMax;
            sendAck();
        }
        if (this.finPending) {
            this.finPending = false;
            this.sink.closeRemote(true);
        }
    }

    public void onRemoteFailed(long j) {
        if (this.state == State.CLOSED) {
            return;
        }
        sendRst();
        close(j);
    }

    public void onRemoteData(byte[] bArr, int i, int i2, long j) {
        if (this.state == State.CLOSED || this.remoteEof) {
            return;
        }
        if (i2 > 0) {
            this.outPending.write(bArr, i, i2);
        }
        tryFlush(j);
    }

    public void onRemoteClosed(long j) {
        if (this.state == State.CLOSED) {
            return;
        }
        if (this.state == State.SYN_RECEIVED) {
            sendRst();
            close(j);
            return;
        }
        this.remoteEof = true;
        tryFlush(j);
        if (this.state == State.ESTABLISHED || this.state == State.CLOSE_WAIT) {
            sendFin(j);
        }
    }

    private void sendFin(long j) {
        this.sink.emit(wrap(NatPackets.buildTcp(this.serverIp, this.clientIp, this.serverPort, this.clientPort, this.sendNext, this.forwardedSeq, 17, 65535, 0, new byte[0], 0, 0)));
        this.unacked.add(new Sent(this.sendNext, this.lastEmitted, 0, true, false));
        this.sendNext = (this.sendNext + 1) & BodyPartID.bodyIdMax;
        setState(this.state == State.CLOSE_WAIT ? State.LAST_ACK : State.FIN_WAIT_1, j);
    }

    private void tryFlush(long j) {
        if (this.state == State.CLOSED || this.state == State.SYN_RECEIVED) {
            return;
        }
        while (this.outPending.size() > 0) {
            int iSeqDiff = this.clientWindow - seqDiff(this.sendNext, this.sendBase);
            if (iSeqDiff <= 0) {
                return;
            }
            byte[] byteArray = this.outPending.toByteArray();
            int iMin = Math.min(Math.min(byteArray.length, this.clientMss), iSeqDiff);
            this.sink.emit(wrap(NatPackets.buildTcp(this.serverIp, this.clientIp, this.serverPort, this.clientPort, this.sendNext, this.forwardedSeq, 24, 65535, 0, byteArray, 0, iMin)));
            this.unacked.add(new Sent(this.sendNext, this.lastEmitted, iMin, false, false));
            this.sendNext = (this.sendNext + ((long) iMin)) & BodyPartID.bodyIdMax;
            this.outPending.reset();
            if (iMin < byteArray.length) {
                this.outPending.write(byteArray, iMin, byteArray.length - iMin);
            }
        }
    }

    public boolean onTick(long j) {
        if (this.state == State.CLOSED) {
            return true;
        }
        long j2 = j - this.stateEnteredAt;
        if (this.state == State.SYN_RECEIVED && j2 > SYN_RECEIVED_TIMEOUT_MS) {
            sendRst();
            close(j);
            return true;
        }
        if ((this.state == State.LAST_ACK || this.state == State.FIN_WAIT_2) && j2 > 60000) {
            close(j);
            return true;
        }
        return false;
    }

    public void abort(long j) {
        if (this.state == State.CLOSED) {
            return;
        }
        sendRst();
        this.sink.closeRemote(false);
        close(j);
    }
}
