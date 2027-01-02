/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LiveRelay {
    public static final int CHUNK_SAMPLES = 4000;
    // 3.379 less-data live voice: 8kHz ADPCM is
    // 32kbps, half the old 16kHz/64kbps, in 160ms
    // chunks (1280 samples @8k) so audio starts
    // sooner. Header carries "rate"; absent = 16000
    // (old senders / test clips still play correctly).
    // Old receivers ignore rate and would play 8k
    // audio double-speed -- known compatibility cost.
    public static final int LIVE_RATE = 8000;
    public static final int LIVE_CHUNK_SAMPLES_8K = 1280;
    public static final String MARKER379 =
            "walkie-8k-live-3.379";
    // 3.380: Opus 12kbps live voice, codec="opus"
    // header, 80ms chunks. Absent codec = ADPCM
    // (rate 8000 or 16000 as before).
    public static final String MARKER380 =
            OpusLive380.MARKER380;
    public static final String CODEC_OPUS = "opus";
    private static final Registry SHARED = new Registry();
    public static final String TYPE = "live";

    private LiveRelay() {
    }

    public static final class Chunk {
        public final byte[] adpcm;
        public final boolean finalChunk;
        public final int samples;
        public final int seq;
        public final String spurtId;
        public final int rate;
        public final String codec;

        Chunk(String str, int i, boolean z, int i2, byte[] bArr) {
            this(str, i, z, i2, bArr, 16000);
        }

        Chunk(String str, int i, boolean z, int i2, byte[] bArr, int rate) {
            this(str, i, z, i2, bArr, rate, null);
        }

        Chunk(String str, int i, boolean z, int i2, byte[] bArr, int rate, String codec) {
            this.spurtId = str;
            this.seq = i;
            this.finalChunk = z;
            this.samples = i2;
            this.adpcm = bArr;
            this.rate = rate == 8000 ? 8000 : 16000;
            this.codec = CODEC_OPUS.equals(codec)
                    ? CODEC_OPUS : null;
        }

        public boolean isOpus() {
            return CODEC_OPUS.equals(this.codec);
        }
    }

    public static byte[] buildPayload(String str, int i, boolean z, int i2, byte[] bArr) {
        return buildPayload(str, i, z, i2, bArr, 16000);
    }

    public static byte[] buildPayload(String str, int i, boolean z, int i2, byte[] bArr, int rate) {
        if (str == null || str.isEmpty() || i < 0 || i2 <= 0 || bArr == null || bArr.length == 0 || bArr.length != (i2 + 1) / 2) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"t\":\"").append(TYPE).append("\"");
        sb.append(",\"spurt\":\"").append(VoiceProfile.escape(str)).append("\"");
        sb.append(",\"seq\":").append(i);
        sb.append(",\"samples\":").append(i2);
        if (rate == 8000) {
            sb.append(",\"rate\":8000");
        }
        if (z) {
            sb.append(",\"final\":true");
        }
        sb.append("}\n");
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] bArr2 = new byte[bytes.length + bArr.length];
        System.arraycopy(bytes, 0, bArr2, 0, bytes.length);
        System.arraycopy(bArr, 0, bArr2, bytes.length, bArr.length);
        return bArr2;
    }

    public static byte[] buildPayloadOpus(String str, int i, boolean z, int samples16k, byte[] framed) {
        return buildPayloadOpus(str, i, z, samples16k, framed, 16000);
    }

    // 3.385: rate = encoder input rate (8000
    // narrowband at <=8kbps); samples stays the
    // 16k count, decoders output 16k either way.
    public static byte[] buildPayloadOpus(String str, int i, boolean z, int samples16k, byte[] framed, int rate) {
        if (str == null || str.isEmpty() || i < 0 || samples16k <= 0 || framed == null || framed.length == 0) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"t\":\"").append(TYPE).append("\"");
        sb.append(",\"spurt\":\"").append(VoiceProfile.escape(str)).append("\"");
        sb.append(",\"seq\":").append(i);
        sb.append(",\"samples\":").append(samples16k);
        sb.append(",\"rate\":").append(rate == 8000 ? 8000 : 16000);
        sb.append(",\"codec\":\"").append(CODEC_OPUS).append("\"");
        if (z) {
            sb.append(",\"final\":true");
        }
        sb.append("}\n");
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[bytes.length + framed.length];
        System.arraycopy(bytes, 0, out, 0, bytes.length);
        System.arraycopy(framed, 0, out, bytes.length, framed.length);
        return out;
    }

    public static Chunk parsePayload(byte[] bArr) {
        String strExtractString;
        int i;
        int length;
        if (bArr == null) {
            return null;
        }
        byte[] bytes = "{\"t\":\"live\"".getBytes(StandardCharsets.UTF_8);
        if (bArr.length < bytes.length) {
            return null;
        }
        for (int i2 = 0; i2 < bytes.length; i2++) {
            if (bArr[i2] != bytes[i2]) {
                return null;
            }
        }
        int length2 = bytes.length;
        while (true) {
            if (length2 >= bArr.length) {
                length2 = -1;
                break;
            }
            if (bArr[length2] == 10) {
                break;
            }
            length2++;
        }
        if (length2 < 0) {
            return null;
        }
        String str = new String(bArr, 0, length2, StandardCharsets.UTF_8);
        if (!TYPE.equals(VoiceProfile.extractString(str, "t")) || (strExtractString = VoiceProfile.extractString(str, "spurt")) == null || strExtractString.isEmpty()) {
            return null;
        }
        int iExtractInt = LowDataEnvelope.extractInt(str, "seq");
        int iExtractInt2 = LowDataEnvelope.extractInt(str, "samples");
        String codec = VoiceProfile.extractString(str, "codec");
        boolean opus = CODEC_OPUS.equals(codec);
        length = bArr.length - (i = length2 + 1);
        if (iExtractInt < 0 || iExtractInt2 <= 0 || length <= 0
                || (!opus && length != (iExtractInt2 + 1) / 2)) {
            return null;
        }
        byte[] bArr2 = new byte[length];
        System.arraycopy(bArr, i, bArr2, 0, length);
        int rate = LowDataEnvelope.extractInt(str, "rate");
        return new Chunk(strExtractString, iExtractInt, LowDataEnvelope.hasTrueFlag(str, "final"), iExtractInt2, bArr2, rate, codec);
    }

    /** 16k PCM -> 8k PCM, pair-average (simple anti-alias). */
    public static short[] downsample16to8(short[] in) {
        int n = (in.length + 1) / 2;
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            int a = in[i * 2];
            int b = i * 2 + 1 < in.length ? in[i * 2 + 1] : a;
            out[i] = (short) ((a + b) / 2);
        }
        return out;
    }

    /** 8k PCM -> 16k PCM, linear interpolation. */
    public static short[] upsample8to16(short[] in) {
        if (in.length == 0) {
            return in;
        }
        short[] out = new short[in.length * 2];
        for (int i = 0; i < in.length; i++) {
            int a = in[i];
            int b = i + 1 < in.length ? in[i + 1] : a;
            out[i * 2] = (short) a;
            out[i * 2 + 1] = (short) ((a + b) / 2);
        }
        return out;
    }

    /**
     * Assembled 8k ADPCM -> 16k ADPCM for storage/replay,
     * which everywhere else assumes 16k. Returns null on
     * bad input; caller falls back to the raw blob.
     */
    public static byte[] assembledTo16k(byte[] adpcm8, int samples8) {
        if (adpcm8 == null || samples8 <= 0) {
            return null;
        }
        try {
            short[] pcm8 = Adpcm.decodeBurst(adpcm8, samples8);
            short[] pcm16 = upsample8to16(pcm8);
            return Adpcm.encodeBurst(pcm16);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String chunkCmid(String str, int i, boolean z) {
        return "live:" + str + ":" + i + (z ? ":f" : "");
    }

    public static String finalCmid(String str) {
        return "m:" + str;
    }

    public static final class Result {
        public final boolean accepted;
        public final byte[] assembled;
        public final boolean complete;
        public final boolean duplicate;
        public final List<Chunk> playable;
        public final int totalSamples;
        public final List<Chunk> chunks;

        Result(boolean z, boolean z2, List<Chunk> list, boolean z3, byte[] bArr, int i) {
            this.accepted = z;
            this.duplicate = z2;
            this.playable = list;
            this.complete = z3;
            this.assembled = bArr;
            this.totalSamples = i;
            this.chunks = null;
        }

        Result(boolean z, boolean z2, List<Chunk> list, boolean z3, byte[] bArr, int i, List<Chunk> chunks) {
            this.accepted = z;
            this.duplicate = z2;
            this.playable = list;
            this.complete = z3;
            this.assembled = bArr;
            this.totalSamples = i;
            this.chunks = chunks;
        }
    }

    public static final class Converted {
        public final byte[] adpcm16k;
        public final int samples16k;

        Converted(byte[] b, int n) {
            this.adpcm16k = b;
            this.samples16k = n;
        }
    }

    /**
     * Assembled live spurt (any codec mix) -> stored
     * 16k ADPCM for replay. Null on failure; caller
     * falls back to the raw assembled blob.
     */
    public static Converted assembledToStored(Result r) {
        if (r == null || r.chunks == null
                || r.chunks.isEmpty()) {
            return null;
        }
        try {
            ByteArrayOutputStream pcmBytes =
                    new ByteArrayOutputStream();
            Adpcm adpcm = new Adpcm();
            OpusLive380.Decoder opus = null;
            int total = 0;
            for (Chunk c : r.chunks) {
                short[] pcm;
                if (c.isOpus()) {
                    if (opus == null) {
                        opus = OpusLive380.Decoder.create();
                        if (opus == null) {
                            return null;
                        }
                    }
                    pcm = opus.decodeChunk(c.adpcm);
                    if (pcm == null) {
                        opus.release();
                        return null;
                    }
                    if (pcm.length > c.samples) {
                        short[] cut = new short[c.samples];
                        System.arraycopy(pcm, 0, cut, 0,
                                c.samples);
                        pcm = cut;
                    }
                } else {
                    pcm = adpcm.decode(c.adpcm, c.samples);
                    if (c.rate == 8000) {
                        pcm = upsample8to16(pcm);
                    }
                }
                for (short v : pcm) {
                    pcmBytes.write(v & 0xff);
                    pcmBytes.write((v >> 8) & 0xff);
                }
                total += pcm.length;
            }
            if (opus != null) {
                opus.release();
            }
            if (total <= 0) {
                return null;
            }
            byte[] raw = pcmBytes.toByteArray();
            short[] all = new short[total];
            for (int i = 0; i < total; i++) {
                all[i] = (short) ((raw[i * 2 + 1] << 8)
                        | (raw[i * 2] & 0xff));
            }
            return new Converted(
                    Adpcm.encodeBurst(all), total);
        } catch (Throwable t) {
            return null;
        }
    }

    public static final class Assembler {
        private boolean completed;
        private final Map<Integer, Chunk> retained = new HashMap();
        private final Set<Integer> played = new HashSet();
        private int nextSeq = 0;
        private int finalSeq = -1;

        public synchronized Result add(Chunk chunk) {
            byte[] bArrAssemble;
            int i;
            ArrayList arrayList = new ArrayList();
            if (chunk == null) {
                return new Result(false, false, arrayList, false, null, 0);
            }
            if (!this.completed && !this.retained.containsKey(Integer.valueOf(chunk.seq))) {
                this.retained.put(Integer.valueOf(chunk.seq), chunk);
                if (chunk.finalChunk) {
                    this.finalSeq = chunk.seq;
                }
                while (this.retained.containsKey(Integer.valueOf(this.nextSeq)) && !this.played.contains(Integer.valueOf(this.nextSeq))) {
                    this.played.add(Integer.valueOf(this.nextSeq));
                    arrayList.add(this.retained.get(Integer.valueOf(this.nextSeq)));
                    this.nextSeq++;
                }
                boolean z = this.finalSeq >= 0 && this.nextSeq > this.finalSeq;
                if (!z) {
                    bArrAssemble = null;
                    i = 0;
                } else {
                    this.completed = true;
                    bArrAssemble = assemble();
                    i = totalSamples();
                }
                List<Chunk> all = null;
                if (z) {
                    all = new ArrayList();
                    for (int k = 0; k <= this.finalSeq; k++) {
                        all.add(this.retained.get(
                                Integer.valueOf(k)));
                    }
                }
                return new Result(true, false, arrayList, z, bArrAssemble, i, all);
            }
            return new Result(false, true, arrayList, this.completed, this.completed ? assemble() : null, totalSamples());
        }

        private byte[] assemble() {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            for (int i = 0; i <= this.finalSeq; i++) {
                Chunk chunk = this.retained.get(Integer.valueOf(i));
                if (chunk == null) {
                    return null;
                }
                byteArrayOutputStream.write(chunk.adpcm, 0, chunk.adpcm.length);
            }
            return byteArrayOutputStream.toByteArray();
        }

        private int totalSamples() {
            int i = 0;
            for (int i2 = 0; i2 <= this.finalSeq; i2++) {
                Chunk chunk = this.retained.get(Integer.valueOf(i2));
                if (chunk == null) {
                    return 0;
                }
                i += chunk.samples;
            }
            return i;
        }
    }

    public static final class Registry {
        private static final int MAX_COMPLETED = 64;
        private final Map<String, Assembler> open = new HashMap();
        private final List<String> completedKeys = new ArrayList();

        public synchronized Result add(String str, String str2, Chunk chunk) {
            ArrayList arrayList = new ArrayList();
            if (chunk == null) {
                return new Result(false, false, arrayList, false, null, 0);
            }
            String str3 = str + "|" + str2 + "|" + chunk.spurtId;
            if (this.completedKeys.contains(str3)) {
                return new Result(false, true, arrayList, true, null, 0);
            }
            Assembler assembler = this.open.get(str3);
            if (assembler == null) {
                assembler = new Assembler();
                this.open.put(str3, assembler);
            }
            Result resultAdd = assembler.add(chunk);
            if (resultAdd.complete) {
                this.open.remove(str3);
                this.completedKeys.add(str3);
                while (this.completedKeys.size() > 64) {
                    this.completedKeys.remove(0);
                }
            }
            return resultAdd;
        }
    }

    public static Registry shared() {
        return SHARED;
    }
}
