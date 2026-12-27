/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public final class ChatIngest {
    private ChatIngest() {
    }

    public static final class Decoded {
        public final JSONObject card;
        public final String ciphertext;
        public final boolean coded;
        public final WordDict.Result dictResult;
        public final KeyInvite.Invite invite;
        public final int plainBytes;
        public final Presence presence;
        public final String text;
        public final boolean undecryptable;
        public final String wire;
        public final String wordNote;

        Decoded(String str, String str2, boolean z, int i, String str3, KeyInvite.Invite invite, boolean z2, String str4, WordDict.Result result) {
            this(str, str2, z, i, str3, invite, z2, str4, result, null);
        }

        Decoded(String str, String str2, boolean z, int i, String str3, KeyInvite.Invite invite, boolean z2, String str4, WordDict.Result result, Presence presence) {
            this(str, str2, z, i, str3, invite, z2, str4, result, presence, null);
        }

        Decoded(String str, String str2, boolean z, int i, String str3, KeyInvite.Invite invite, boolean z2, String str4, WordDict.Result result, Presence presence, JSONObject jSONObject) {
            this.text = str;
            this.wire = str2;
            this.coded = z;
            this.plainBytes = i;
            this.wordNote = str3;
            this.invite = invite;
            this.undecryptable = z2;
            this.ciphertext = str4;
            this.dictResult = result;
            this.presence = presence;
            this.card = jSONObject;
        }
    }

    public static Decoded decode(byte[] bArr, String str) {
        String str2;
        try {
            if (bArr == null) {
                str2 = new String(RelayKeys.b64StdDecode(str), StandardCharsets.UTF_8);
            } else {
                str2 = new String(RelayCrypto.open(bArr, str), StandardCharsets.UTF_8);
            }
            Presence presence = Presence.parse(str2);
            if (presence != null) {
                return new Decoded("", null, false, -1, null, null, false, null, null, presence);
            }
            ChatEnvelope.Unwrapped unwrappedUnwrap = ChatEnvelope.unwrap(str2);
            return new Decoded(unwrappedUnwrap.text, unwrappedUnwrap.wire, unwrappedUnwrap.coded, unwrappedUnwrap.wordNote != null ? -1 : unwrappedUnwrap.text.getBytes(StandardCharsets.UTF_8).length, unwrappedUnwrap.wordNote, unwrappedUnwrap.invite, false, null, new WordDict.Result(unwrappedUnwrap.text, unwrappedUnwrap.wordNote, unwrappedUnwrap.adopted), null, unwrappedUnwrap.card);
        } catch (Exception e) {
            return new Decoded(ChatStore.SEALED_TEXT, null, false, -1, null, null, true, str, null);
        }
    }

    public static String preview(Decoded decoded) {
        if (decoded == null || decoded.undecryptable) {
            return null;
        }
        if (decoded.invite != null) {
            return "Key invite: " + decoded.invite.displayTitle();
        }
        String strTrim = decoded.text == null ? "" : decoded.text.replace('\n', ' ').trim();
        if (strTrim.isEmpty()) {
            return null;
        }
        if (strTrim.length() > 120) {
            return strTrim.substring(0, Voicemail.MAX_SECONDS) + "…";
        }
        return strTrim;
    }
}
