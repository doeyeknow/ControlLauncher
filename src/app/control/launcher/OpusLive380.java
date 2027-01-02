package app.control.launcher;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/**
 * 3.380 walkie Opus live voice.
 *
 * 16kHz mono Opus at 12kbps in 20ms frames, four
 * frames (80ms) per relay chunk: ~120 bytes of audio
 * per chunk vs 640 bytes for 8kHz ADPCM (32kbps) and
 * 2000 for the old 16kHz ADPCM (64kbps). Smaller
 * chunks also start sooner: 80ms of accumulation
 * instead of 160ms.
 *
 * MediaCodec audio/opus needs API 29+. On older
 * devices, or if the codec fails to start, callers
 * fall back to 8kHz ADPCM for the whole spurt.
 * Receivers without Opus (pre-3.380) cannot decode
 * these chunks; that is the compatibility cost, same
 * shape as the 3.379 rate=8000 change.
 *
 * Wire framing inside a chunk payload: repeated
 * [1-byte frame length][opus frame]. At 12kbps a
 * 20ms frame is ~30 bytes, well under 255.
 */
public final class OpusLive380 {
    public static final String MARKER380 =
            "walkie-opus-12k-3.380";
    public static final int SAMPLE_RATE = 16000;
    public static final int BITRATE = 12000;
    public static final int FRAME_SAMPLES = 320; // 20ms
    public static final int FRAMES_PER_CHUNK = 4; // 80ms
    public static final int CHUNK_SAMPLES =
            FRAME_SAMPLES * FRAMES_PER_CHUNK; // 1280

    private OpusLive380() {
    }

    public static boolean available() {
        return Build.VERSION.SDK_INT >= 29;
    }

    private static MediaFormat format(boolean encoder) {
        return format(encoder, BITRATE, SAMPLE_RATE);
    }

    private static MediaFormat format(boolean encoder,
            int bitrate, int sampleRate) {
        MediaFormat f = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_OPUS,
                sampleRate, 1);
        if (encoder) {
            f.setInteger(MediaFormat.KEY_BIT_RATE,
                    bitrate > 0 ? bitrate : BITRATE);
            f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,
                    FRAME_SAMPLES * 2);
        } else {
            // OpusHead csd-0, seek pre-roll csd-1,
            // codec delay csd-2, as Android's Opus
            // decoder expects for raw frames.
            ByteBuffer head = ByteBuffer.allocate(19)
                    .order(ByteOrder.LITTLE_ENDIAN);
            head.put("OpusHead".getBytes(
                    java.nio.charset.StandardCharsets.US_ASCII));
            head.put((byte) 1);      // version
            head.put((byte) 1);      // channels
            head.putShort((short) 312); // pre-skip @48k
            head.putInt(SAMPLE_RATE);
            head.putShort((short) 0);   // output gain
            head.put((byte) 0);      // mapping family
            head.flip();
            f.setByteBuffer("csd-0", head);
            ByteBuffer preroll = ByteBuffer.allocate(8)
                    .order(ByteOrder.LITTLE_ENDIAN);
            preroll.putLong(80_000_000L); // 80ms ns
            preroll.flip();
            f.setByteBuffer("csd-1", preroll);
            ByteBuffer delay = ByteBuffer.allocate(8)
                    .order(ByteOrder.LITTLE_ENDIAN);
            delay.putLong(6_500_000L); // 6.5ms ns
            delay.flip();
            f.setByteBuffer("csd-2", delay);
        }
        return f;
    }

    // 3.385 audit: 6kbps is exactly Android's
    // advertised Opus floor (6000-510000); an
    // OEM encoder with a higher minimum fails
    // configure and the spurt silently fell
    // back to ADPCM. Now: clamp to the codec's
    // own range, retry up a ladder, encode
    // narrowband (8kHz in) at <=8kbps where
    // Opus speech is designed to run, and
    // record what actually started.
    public static volatile String lastEncoderAudit385 =
            "none";

    public static final class Encoder {
        private MediaCodec codec;
        private long ptsUs;
        public final int bitrate;
        public final int sampleRate;

        private Encoder(MediaCodec c, int bitrate,
                int sampleRate) {
            this.codec = c;
            this.bitrate = bitrate;
            this.sampleRate = sampleRate;
        }

        public static Encoder create() {
            return create(BITRATE);
        }

        /** 3.383 adaptive; 3.385 default 6kbps. */
        public static Encoder create(int bitrate) {
            if (!available()) {
                lastEncoderAudit385 =
                        "unavailable api<29";
                return null;
            }
            int want = bitrate > 0 ? bitrate : BITRATE;
            int min = 6000;
            int max = 510000;
            String codecName = "?";
            try {
                android.media.MediaCodecList list =
                        new android.media.MediaCodecList(
                                android.media
                                .MediaCodecList
                                .REGULAR_CODECS);
                for (android.media.MediaCodecInfo info
                        : list.getCodecInfos()) {
                    if (!info.isEncoder()) continue;
                    for (String type
                            : info.getSupportedTypes()) {
                        if (MediaFormat
                                .MIMETYPE_AUDIO_OPUS
                                .equalsIgnoreCase(type)) {
                            codecName = info.getName();
                            android.util.Range<Integer> r =
                                    info.getCapabilitiesForType(
                                            type)
                                    .getAudioCapabilities()
                                    .getBitrateRange();
                            if (r != null) {
                                min = r.getLower();
                                max = r.getUpper();
                            }
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            int[] ladder = {want, 8000, 10000, 12000};
            StringBuilder audit = new StringBuilder()
                    .append("codec=").append(codecName)
                    .append(" range=").append(min)
                    .append("-").append(max)
                    .append(" want=").append(want);
            for (int rung : ladder) {
                int br = Math.max(min,
                        Math.min(max, rung));
                if (br < want) continue;
                int rate = br <= 8000 ? 8000
                        : SAMPLE_RATE;
                try {
                    MediaCodec c = MediaCodec
                            .createEncoderByType(
                                    MediaFormat
                                    .MIMETYPE_AUDIO_OPUS);
                    c.configure(format(true, br, rate),
                            null, null,
                            MediaCodec
                            .CONFIGURE_FLAG_ENCODE);
                    c.start();
                    audit.append(" started=").append(br)
                            .append("@").append(rate);
                    lastEncoderAudit385 =
                            audit.toString();
                    return new Encoder(c, br, rate);
                } catch (Throwable t) {
                    audit.append(" fail").append(br)
                            .append("@").append(rate)
                            .append(":")
                            .append(t.getClass()
                                    .getSimpleName());
                }
            }
            lastEncoderAudit385 = audit.toString();
            return null;
        }

        /**
         * Encode up to CHUNK_SAMPLES of 16k PCM.
         * Short final chunks are zero-padded to a
         * whole 20ms frame. Returns framed bytes,
         * or null on failure (caller falls back).
         */
        public synchronized byte[] encodeChunk(
                short[] pcm, int samples) {
            if (codec == null || pcm == null
                    || samples <= 0) {
                return null;
            }
            try {
                // 3.385: narrowband encoders take
                // 8kHz in; pair-average 16k PCM.
                short[] src = pcm;
                int srcSamples = samples;
                int frameSamples = FRAME_SAMPLES;
                if (sampleRate == 8000) {
                    src = LiveRelay.downsample16to8(
                            java.util.Arrays.copyOf(
                                    pcm, samples));
                    srcSamples = src.length;
                    frameSamples = FRAME_SAMPLES / 2;
                }
                ByteArrayOutputStream out =
                        new ByteArrayOutputStream();
                int frames = (srcSamples + frameSamples - 1)
                        / frameSamples;
                for (int fr = 0; fr < frames; fr++) {
                    int inIdx = codec.dequeueInputBuffer(
                            10_000);
                    if (inIdx < 0) {
                        return null;
                    }
                    ByteBuffer in =
                            codec.getInputBuffer(inIdx);
                    in.clear();
                    // 3.385 ROOT CAUSE: ByteBuffer
                    // defaults to BIG_ENDIAN, so
                    // putShort byte-swapped every
                    // PCM sample into the encoder;
                    // Opus at all rates was garbage
                    // while manual-byte ADPCM worked.
                    in.order(ByteOrder.LITTLE_ENDIAN);
                    for (int i = 0; i < frameSamples;
                            i++) {
                        int pos = fr * frameSamples + i;
                        in.putShort(pos < srcSamples
                                ? src[pos] : 0);
                    }
                    codec.queueInputBuffer(inIdx, 0,
                            frameSamples * 2, ptsUs, 0);
                    ptsUs += 20_000;
                    if (!drain(out, false)) {
                        return null;
                    }
                }
                // One more drain pass for encoder lag.
                drain(out, true);
                byte[] bytes = out.toByteArray();
                return bytes.length > 0 ? bytes : null;
            } catch (Throwable t) {
                return null;
            }
        }

        private boolean drain(ByteArrayOutputStream out,
                boolean waitBriefly) {
            MediaCodec.BufferInfo info =
                    new MediaCodec.BufferInfo();
            while (true) {
                int outIdx = codec.dequeueOutputBuffer(
                        info, waitBriefly ? 5_000 : 0);
                if (outIdx < 0) {
                    return true;
                }
                ByteBuffer buf =
                        codec.getOutputBuffer(outIdx);
                if (buf != null && info.size > 0
                        && (info.flags & MediaCodec
                                .BUFFER_FLAG_CODEC_CONFIG)
                                == 0) {
                    if (info.size > 255) {
                        codec.releaseOutputBuffer(
                                outIdx, false);
                        return false;
                    }
                    byte[] frame = new byte[info.size];
                    buf.position(info.offset);
                    buf.get(frame);
                    out.write(info.size);
                    out.write(frame, 0, frame.length);
                }
                codec.releaseOutputBuffer(outIdx, false);
                waitBriefly = false;
            }
        }

        public synchronized void release() {
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Throwable ignored) {
                }
                try {
                    codec.release();
                } catch (Throwable ignored) {
                }
                codec = null;
            }
        }
    }

    public static final class Decoder {
        private MediaCodec codec;
        private long ptsUs;

        private Decoder(MediaCodec c) {
            this.codec = c;
        }

        public static Decoder create() {
            if (!available()) {
                return null;
            }
            try {
                MediaCodec c = MediaCodec
                        .createDecoderByType(
                                MediaFormat
                                        .MIMETYPE_AUDIO_OPUS);
                c.configure(format(false), null, null, 0);
                c.start();
                return new Decoder(c);
            } catch (Throwable t) {
                return null;
            }
        }

        /** Decode one framed chunk to 16k PCM. */
        public synchronized short[] decodeChunk(
                byte[] framed) {
            if (codec == null || framed == null
                    || framed.length == 0) {
                return null;
            }
            try {
                List<short[]> parts = new ArrayList<>();
                int total = 0;
                int pos = 0;
                int framesIn = 0;
                while (pos < framed.length) {
                    int len = framed[pos++] & 0xff;
                    if (len == 0
                            || pos + len > framed.length) {
                        return null;
                    }
                    int inIdx = codec.dequeueInputBuffer(
                            10_000);
                    if (inIdx < 0) {
                        return null;
                    }
                    ByteBuffer in =
                            codec.getInputBuffer(inIdx);
                    in.clear();
                    in.put(framed, pos, len);
                    codec.queueInputBuffer(inIdx, 0, len,
                            ptsUs, 0);
                    ptsUs += 20_000;
                    pos += len;
                    framesIn++;
                    total += drainInto(parts, false);
                }
                // 3.385: SILK algorithmic delay +
                // 80ms seek-preroll can hold output
                // past one 5ms drain; keep draining
                // until this chunk's samples arrive
                // (bounded, only waits when slow).
                int expected = framesIn * FRAME_SAMPLES;
                long deadline = System.nanoTime()
                        + 60_000_000L;
                while (total < expected
                        && System.nanoTime() < deadline) {
                    int got = drainInto(parts, true);
                    total += got;
                    if (got == 0) {
                        try {
                            Thread.sleep(2L);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }
                }
                if (total == 0) {
                    return null;
                }
                short[] pcm = new short[total];
                int at = 0;
                for (short[] part : parts) {
                    System.arraycopy(part, 0, pcm, at,
                            part.length);
                    at += part.length;
                }
                return pcm;
            } catch (Throwable t) {
                return null;
            }
        }

        private int drainInto(List<short[]> parts,
                boolean waitBriefly) {
            MediaCodec.BufferInfo info =
                    new MediaCodec.BufferInfo();
            int total = 0;
            while (true) {
                int outIdx = codec.dequeueOutputBuffer(
                        info, waitBriefly ? 5_000 : 0);
                if (outIdx < 0) {
                    return total;
                }
                ByteBuffer buf =
                        codec.getOutputBuffer(outIdx);
                if (buf != null && info.size > 0) {
                    int n = info.size / 2;
                    short[] part = new short[n];
                    buf.position(info.offset);
                    buf.order(ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer().get(part);
                    parts.add(part);
                    total += n;
                }
                codec.releaseOutputBuffer(outIdx, false);
                waitBriefly = false;
            }
        }

        public synchronized void release() {
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Throwable ignored) {
                }
                try {
                    codec.release();
                } catch (Throwable ignored) {
                }
                codec = null;
            }
        }
    }
}
