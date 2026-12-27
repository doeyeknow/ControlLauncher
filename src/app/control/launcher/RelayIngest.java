/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONObject;

public final class RelayIngest {
    private RelayIngest() {
    }

    public static final class Decoded {
        public final Set<Integer> adopted;
        public final boolean coded;
        public final boolean isText;
        public final LiveRelay.Chunk live;
        public final boolean lowData;
        public final byte[] plain;
        public final BridgeRule.Relayed relayed;
        public final int samples;
        public final String text;
        public final String wire;
        public final String wordNote;

        Decoded(boolean z, String str, boolean z2, byte[] bArr, int i, BridgeRule.Relayed relayed, String str2) {
            this(z, str, z2, bArr, i, relayed, str2, new HashSet());
        }

        Decoded(boolean z, String str, boolean z2, byte[] bArr, int i, BridgeRule.Relayed relayed, String str2, Set<Integer> set) {
            this(z, str, z2, bArr, i, relayed, str2, set, null, false);
        }

        Decoded(boolean z, String str, boolean z2, byte[] bArr, int i, BridgeRule.Relayed relayed, String str2, Set<Integer> set, String str3, boolean z3) {
            this(z, str, z2, bArr, i, relayed, str2, set, str3, z3, null);
        }

        Decoded(boolean z, String str, boolean z2, byte[] bArr, int i, BridgeRule.Relayed relayed, String str2, Set<Integer> set, String str3, boolean z3, LiveRelay.Chunk chunk) {
            this.isText = z;
            this.text = str;
            this.lowData = z2;
            this.plain = bArr;
            this.samples = i;
            this.relayed = relayed;
            this.wordNote = str2;
            this.adopted = set == null ? new HashSet<>() : set;
            this.wire = str3;
            this.coded = z3;
            this.live = chunk;
        }
    }

    public static Decoded decode(byte[] bArr, String str) {
        byte[] bArrB64StdDecode;
        try {
            if (bArr != null) {
                bArrB64StdDecode = RelayCrypto.open(bArr, str);
            } else {
                bArrB64StdDecode = RelayKeys.b64StdDecode(str);
            }
            String str2 = new String(bArrB64StdDecode, StandardCharsets.UTF_8);
            LowDataEnvelope.Parsed parsed = LowDataEnvelope.parse(str2);
            if (parsed != null) {
                return new Decoded(true, parsed.text, parsed.lowData, bArrB64StdDecode, 0, BridgeRule.relayedFromTextPayload(str2), parsed.wordNote, parsed.adopted, parsed.wire, parsed.coded);
            }
            LiveRelay.Chunk payload = LiveRelay.parsePayload(bArrB64StdDecode);
            if (payload != null) {
                return new Decoded(false, "", false, payload.adpcm, payload.samples, null, null, new HashSet(), null, false, payload);
            }
            BridgeRule.BurstHeader burstHeader = BridgeRule.parseBurstHeader(bArrB64StdDecode);
            if (burstHeader != null) {
                int length = bArrB64StdDecode.length - burstHeader.bodyOffset;
                byte[] bArr2 = new byte[length];
                System.arraycopy(bArrB64StdDecode, burstHeader.bodyOffset, bArr2, 0, length);
                return new Decoded(false, "", false, bArr2, Adpcm.samplesIn(bArr2), burstHeader.relayed, null);
            }
            return new Decoded(false, "", false, bArrB64StdDecode, Adpcm.samplesIn(bArrB64StdDecode), null, null);
        } catch (Exception e) {
            return null;
        }
    }

    public static void stampEntry(JSONObject jSONObject, RelayCore.Msg msg, Decoded decoded) {
        if (jSONObject == null || msg == null || decoded == null) {
            return;
        }
        try {
            jSONObject.put("cmid", msg.clientMsgId);
            jSONObject.put("sender", msg.sender);
            if (decoded.isText) {
                if (decoded.lowData) {
                    jSONObject.put("lowData", true);
                }
                if (decoded.wordNote != null) {
                    jSONObject.put("wdNote", decoded.wordNote);
                }
                if (decoded.wire != null) {
                    WalkieStore.stampWire(jSONObject, decoded.wire, decoded.wordNote != null ? -1 : decoded.text.getBytes(StandardCharsets.UTF_8).length, decoded.coded);
                    return;
                }
                return;
            }
            jSONObject.put("blob", RelayKeys.b64Std(decoded.plain));
        } catch (Exception e) {
        }
    }

    public static void stampLiveFinal(JSONObject jSONObject, RelayCore.Msg msg, byte[] bArr, String str) {
        if (jSONObject == null || msg == null || bArr == null || str == null) {
            return;
        }
        try {
            jSONObject.put("cmid", LiveRelay.finalCmid(str));
            jSONObject.put("sender", msg.sender);
            jSONObject.put("blob", RelayKeys.b64Std(bArr));
        } catch (Exception e) {
        }
    }

    public static boolean alreadyStored(List<JSONObject> list, String str) {
        if (list == null || str == null || str.isEmpty()) {
            return false;
        }
        for (JSONObject jSONObject : list) {
            if (jSONObject != null && str.equals(jSONObject.optString("cmid", ""))) {
                return true;
            }
        }
        return false;
    }
}
