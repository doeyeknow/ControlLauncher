/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import org.json.JSONObject;

public final class SoundCardPackage {
    private SoundCardPackage() {
    }

    public static final class Built {
        public final int avatarBytes;
        public final int avatarPx;
        public final byte[] fileBytes;

        Built(byte[] bArr, int i, int i2) {
            this.fileBytes = bArr;
            this.avatarPx = i;
            this.avatarBytes = i2;
        }

        public int durationMs() {
            return AudioModem.airTimeCardFileMs(this.fileBytes);
        }

        public short[] pcm() {
            return AudioModem.encodeCardFile(this.fileBytes);
        }
    }

    public static Built buildSound(Context context, boolean z) {
        AvatarImages.SoundThumb soundThumb;
        if (!Profile.exists(context)) {
            return null;
        }
        String strDisplayName = Profile.displayName(context);
        String strRelayPub = Profile.relayPub(context);
        String strCardDmKey = Profile.cardDmKey(context);
        CardDetails cardDetails = Profile.cardDetails(context);
        CardDetails cardDetailsSanitized = cardDetails == null ? null : cardDetails.sanitized();
        if (cardDetailsSanitized == null || cardDetailsSanitized.avatarB64.isEmpty()) {
            soundThumb = null;
        } else {
            soundThumb = AvatarImages.soundThumb(cardDetailsSanitized.avatarB64);
        }
        ArrayList arrayList = new ArrayList();
        for (ContactChannelShare.ChannelShare channelShare : NfcChannelSelection.selectedChannels(context)) {
            AudioKeyPayload.Decoded decodedChannelDecoded = AudioKeyPayload.channelDecoded(channelShare.number, channelShare.label, channelShare.keyB64);
            if (decodedChannelDecoded != null) {
                arrayList.add(decodedChannelDecoded);
            }
        }
        List arrayList2 = cardDetailsSanitized == null ? new ArrayList() : cardDetailsSanitized.websites;
        String str = cardDetailsSanitized == null ? "" : cardDetailsSanitized.notes;
        byte[] bArrBuildSoundFile = AudioKeyPayload.buildSoundFile(strDisplayName, strRelayPub, strCardDmKey, Profile.encPub(context), z, soundThumb == null ? null : soundThumb.bytes, arrayList2, str, arrayList);
        int i = soundThumb == null ? 0 : soundThumb.px;
        int length = soundThumb == null ? 0 : soundThumb.bytes.length;
        if (bArrBuildSoundFile == null && soundThumb != null) {
            bArrBuildSoundFile = AudioKeyPayload.buildSoundFile(strDisplayName, strRelayPub, strCardDmKey, Profile.encPub(context), z, null, arrayList2, str, arrayList);
            i = 0;
            length = 0;
        }
        if (bArrBuildSoundFile == null) {
            return null;
        }
        return new Built(bArrBuildSoundFile, i, length);
    }

    public static String cardJsonText(AudioKeyPayload.Decoded decoded, AudioKeyPayload.SoundPackage soundPackage) {
        if (decoded == null) {
            return null;
        }
        if (soundPackage == null) {
            return AudioKeyPayload.toJsonText(decoded);
        }
        AudioKeyPayload.Decoded decoded2 = new AudioKeyPayload.Decoded();
        decoded2.kind = decoded.kind;
        decoded2.name = (soundPackage.fullName == null || soundPackage.fullName.isEmpty()) ? decoded.name : soundPackage.fullName;
        decoded2.pub = decoded.pub;
        decoded2.dm = decoded.dm;
        decoded2.encPub = soundPackage.encPub != null ? soundPackage.encPub : decoded.encPub;
        decoded2.callNumber = decoded.callNumber;
        CardDetails cardDetailsSanitized = new CardDetails(soundPackage.avatarBytes == null ? "" : Base64.getEncoder().encodeToString(soundPackage.avatarBytes), soundPackage.websites, soundPackage.notes).sanitized();
        try {
            JSONObject jSONObject = new JSONObject(AudioKeyPayload.toJsonText(decoded2));
            cardDetailsSanitized.putInto(jSONObject);
            return jSONObject.toString();
        } catch (Exception e) {
            return AudioKeyPayload.toJsonText(decoded2);
        }
    }

    public static List<ContactChannelShare.ChannelShare> sharesOf(AudioKeyPayload.SoundPackage soundPackage) {
        ArrayList arrayList = new ArrayList();
        if (soundPackage == null) {
            return arrayList;
        }
        Iterator<AudioKeyPayload.Decoded> it = soundPackage.channels.iterator();
        while (it.hasNext()) {
            ContactChannelShare.ChannelShare channelShareFromAudioDecoded = ContactChannelShare.fromAudioDecoded(it.next());
            if (channelShareFromAudioDecoded != null) {
                arrayList.add(channelShareFromAudioDecoded);
            }
        }
        return arrayList;
    }
}
