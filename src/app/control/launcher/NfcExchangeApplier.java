/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class NfcExchangeApplier {
    private NfcExchangeApplier() {
    }

    public static final class ApplyResult {
        public final int channelsAdded;
        public final int channelsAlreadyHad;
        public final String contactMessage;
        public final boolean contactSaved;

        ApplyResult(boolean z, String str, int i, int i2) {
            this.contactSaved = z;
            this.contactMessage = str;
            this.channelsAdded = i;
            this.channelsAlreadyHad = i2;
        }
    }

    public static byte[] ownCardPayload(Context context) {
        if (Profile.exists(context)) {
            return AudioKeyPayload.contact(Profile.displayName(context), Profile.relayPub(context), Profile.cardDmKey(context), Profile.encPub(context));
        }
        return null;
    }

    public static final class OutgoingBundle {
        public final byte[] bundle;
        public final boolean detailsDeferred;
        public final List<ContactChannelShare.ChannelShare> picks;

        OutgoingBundle(byte[] bArr, List<ContactChannelShare.ChannelShare> list) {
            this(bArr, list, false);
        }

        OutgoingBundle(byte[] bArr, List<ContactChannelShare.ChannelShare> list, boolean z) {
            this.bundle = bArr;
            this.picks = list;
            this.detailsDeferred = z;
        }
    }

    public static OutgoingBundle buildBundleFor(Context context, AudioKeyPayload.Decoded decoded) {
        List<ContactChannelShare.ChannelShare> listSelectedChannels = NfcChannelSelection.selectedChannels(context);
        CardDetails cardDetails = Profile.cardDetails(context);
        boolean zIsEmpty = cardDetails.isEmpty();
        boolean z = !zIsEmpty;
        if (decoded == null || decoded.encPub == null) {
            return new OutgoingBundle(new byte[0], new ArrayList(), z);
        }
        if (listSelectedChannels.isEmpty() && zIsEmpty) {
            return new OutgoingBundle(new byte[0], new ArrayList());
        }
        byte[] bArrB64UrlDecode = RelayKeys.b64UrlDecode(Profile.relayPub(context));
        byte[] bArrSeal = ContactChannelShare.seal(Profile.relaySeedBytes(context), bArrB64UrlDecode, decoded.pub, decoded.encPub, listSelectedChannels, !zIsEmpty ? cardDetails : null);
        if (bArrSeal == null && !zIsEmpty) {
            byte[] bArrSeal2 = ContactChannelShare.seal(Profile.relaySeedBytes(context), bArrB64UrlDecode, decoded.pub, decoded.encPub, listSelectedChannels);
            if (bArrSeal2 == null) {
                return null;
            }
            return new OutgoingBundle(bArrSeal2, listSelectedChannels, true);
        }
        if (bArrSeal == null) {
            return null;
        }
        return new OutgoingBundle(bArrSeal, listSelectedChannels);
    }

    public static ContactChannelShare.BundleResult openBundle(Context context, AudioKeyPayload.Decoded decoded, byte[] bArr) {
        if (bArr == null || bArr.length == 0) {
            return new ContactChannelShare.BundleResult(new ArrayList(), null);
        }
        if (decoded == null || decoded.pub == null) {
            return null;
        }
        return ContactChannelShare.openBundle(Profile.encSeedBytes(context), RelayKeys.b64UrlDecode(Profile.relayPub(context)), decoded.pub, bArr);
    }

    public static ApplyResult applyReceived(Context context, byte[] bArr, List<ContactChannelShare.ChannelShare> list) {
        return applyReceived(context, bArr, list, null);
    }

    public static ApplyResult applyReceived(Context context, byte[] bArr, List<ContactChannelShare.ChannelShare> list, CardDetails cardDetails) {
        boolean z;
        AudioKeyPayload.Decoded decodedDecode = AudioKeyPayload.decode(bArr);
        JSONObject jSONObject = decodedDecode == null ? null : ContactCard.parse(AudioKeyPayload.toJsonText(decodedDecode));
        if (jSONObject == null) {
            return new ApplyResult(false, "That contact card couldn't be filed.", 0, 0);
        }
        String strApply = ContactCard.apply(context, jSONObject);
        if (strApply == null || !strApply.contains("saved")) {
            z = false;
        } else {
            z = true;
        }
        if (!z) {
            return new ApplyResult(false, strApply, 0, 0);
        }
        if (cardDetails != null && decodedDecode.pub != null) {
            ContactCard.applyDetails(context, RelayKeys.b64Url(decodedDecode.pub), cardDetails);
        }
        int[] iArrApplyChannels = applyChannels(context, list);
        return new ApplyResult(true, strApply, iArrApplyChannels[0], iArrApplyChannels[1]);
    }

    public static int[] applyChannels(Context context, List<ContactChannelShare.ChannelShare> list) {
        Iterator<KeyInvite.Invite> it = ContactChannelShare.autoAddPlan(list).iterator();
        int i = 0;
        int i2 = 0;
        while (it.hasNext()) {
            ChannelInvite.JoinResult joinResultJoinAuto = ChannelInvite.joinAuto(context, KeyInvite.walkieInviteJson(it.next()));
            if (joinResultJoinAuto != null && joinResultJoinAuto.joined) {
                if (joinResultJoinAuto.alreadyHad) {
                    i2++;
                } else {
                    i++;
                }
                boolean zBackgroundListenAfterCardAdd = ContactChannelShare.backgroundListenAfterCardAdd(joinResultJoinAuto.alreadyHad, ChannelSubscriptions.isSubscribed(context, joinResultJoinAuto.placedNumber));
                if (zBackgroundListenAfterCardAdd != ChannelSubscriptions.isSubscribed(context, joinResultJoinAuto.placedNumber)) {
                    ChannelSubscriptions.setSubscribed(context, joinResultJoinAuto.placedNumber, zBackgroundListenAfterCardAdd);
                }
            }
        }
        if (i > 0) {
            SubscriptionService.reconcile(context);
        }
        return new int[]{i, i2};
    }

    public static int[] applySoundChannels(Context context, List<ContactChannelShare.ChannelShare> list) {
        return applyChannels(context, list);
    }

    public static void senderSideForSound(Context context, String str, List<ContactChannelShare.ChannelShare> list) {
        if (RelayMembership.isRelayPub(str) && list != null) {
            for (ContactChannelShare.ChannelShare channelShare : list) {
                RelayJoinQueue.enqueue(context, channelShare.channelId, str);
                addSlotMember(context, channelShare, str);
            }
        }
    }

    public static void senderSideAfterSuccess(Context context, AudioKeyPayload.Decoded decoded, List<ContactChannelShare.ChannelShare> list) {
        if (decoded == null || decoded.pub == null) {
            return;
        }
        String strB64Url = RelayKeys.b64Url(decoded.pub);
        if (list != null) {
            for (ContactChannelShare.ChannelShare channelShare : list) {
                RelayJoinQueue.enqueue(context, channelShare.channelId, strB64Url);
                addSlotMember(context, channelShare, strB64Url);
            }
        }
        NfcChannelSelection.clear(context);
    }

    private static void addSlotMember(Context context, ContactChannelShare.ChannelShare channelShare, String str) {
        for (int i = 1; i <= 50; i++) {
            JSONObject jSONObjectSlot = Profile.slot(context, i);
            if (Profile.isPrivate(jSONObjectSlot)) {
                if (channelShare.channelId.equals(RelayIds.walkieChannelId(RelayIds.wireNumber(i, jSONObjectSlot.optString("wireId", "")), true, jSONObjectSlot.optString("key", "")))) {
                    JSONArray jSONArrayOptJSONArray = jSONObjectSlot.optJSONArray("members");
                    if (jSONArrayOptJSONArray == null) {
                        jSONArrayOptJSONArray = new JSONArray();
                    }
                    for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                        if (str.equals(jSONArrayOptJSONArray.optString(i2, ""))) {
                            return;
                        }
                    }
                    jSONArrayOptJSONArray.put(str);
                    try {
                        jSONObjectSlot.put("members", jSONArrayOptJSONArray);
                    } catch (Exception e) {
                    }
                    Profile.saveSlot(context, jSONObjectSlot);
                    return;
                }
            }
        }
    }
}
