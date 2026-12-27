/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Arrays;

public final class SoundExchange {
    public static final long ACK_GAP_MS = 500;
    public static final long ACK_WINDOW_MS = 10000;
    public static final long ECHO_GUARD_MS = 600;
    public static final long REPLY_GAP_MS = 700;
    public static final long REPLY_WINDOW_MS = 20000;

    private SoundExchange() {
    }

    public static boolean shouldAutoReply(AudioKeyPayload.Decoded decoded, boolean z) {
        return z && decoded != null && decoded.kind == 1 && decoded.soundExchange && !decoded.soundReply;
    }

    public static boolean isReply(AudioKeyPayload.Decoded decoded) {
        return decoded != null && decoded.kind == 1 && decoded.soundExchange && decoded.soundReply;
    }

    public static boolean ackMatches(AudioKeyPayload.Decoded decoded, byte[] bArr, byte[] bArr2) {
        byte[] bArrAckTag;
        return (decoded == null || decoded.kind != 5 || decoded.ackTag == null || (bArrAckTag = AudioKeyPayload.ackTag(bArr, bArr2)) == null || !Arrays.equals(bArrAckTag, decoded.ackTag)) ? false : true;
    }
}
