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

        Chunk(String str, int i, boolean z, int i2, byte[] bArr) {
            this.spurtId = str;
            this.seq = i;
            this.finalChunk = z;
            this.samples = i2;
            this.adpcm = bArr;
        }
    }

    public static byte[] buildPayload(String str, int i, boolean z, int i2, byte[] bArr) {
        if (str == null || str.isEmpty() || i < 0 || i2 <= 0 || bArr == null || bArr.length == 0 || bArr.length != (i2 + 1) / 2) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\"t\":\"").append(TYPE).append("\"");
        sb.append(",\"spurt\":\"").append(VoiceProfile.escape(str)).append("\"");
        sb.append(",\"seq\":").append(i);
        sb.append(",\"samples\":").append(i2);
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
        if (iExtractInt < 0 || iExtractInt2 <= 0 || (length = bArr.length - (i = length2 + 1)) != (iExtractInt2 + 1) / 2) {
            return null;
        }
        byte[] bArr2 = new byte[length];
        System.arraycopy(bArr, i, bArr2, 0, length);
        return new Chunk(strExtractString, iExtractInt, LowDataEnvelope.hasTrueFlag(str, "final"), iExtractInt2, bArr2);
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

        Result(boolean z, boolean z2, List<Chunk> list, boolean z3, byte[] bArr, int i) {
            this.accepted = z;
            this.duplicate = z2;
            this.playable = list;
            this.complete = z3;
            this.assembled = bArr;
            this.totalSamples = i;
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
                return new Result(true, false, arrayList, z, bArrAssemble, i);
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
