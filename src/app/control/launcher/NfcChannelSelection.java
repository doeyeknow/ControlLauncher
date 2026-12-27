/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public final class NfcChannelSelection {
    public static final String KEY_SELECTION = "nfc_channel_selection";

    private NfcChannelSelection() {
    }

    public static Set<Integer> selectedNumbers(Context context) {
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        String string = Prefs.get(context).getString(KEY_SELECTION, "");
        if (string == null || string.isEmpty()) {
            return linkedHashSet;
        }
        for (String str : string.split(",")) {
            try {
                int i = Integer.parseInt(str.trim());
                if (i >= 1 && i <= 50) {
                    linkedHashSet.add(Integer.valueOf(i));
                }
            } catch (Exception e) {
            }
        }
        return linkedHashSet;
    }

    public static void setSelected(Context context, int i, boolean z) {
        Set<Integer> setSelectedNumbers = selectedNumbers(context);
        if (z) {
            setSelectedNumbers.add(Integer.valueOf(i));
        } else {
            setSelectedNumbers.remove(Integer.valueOf(i));
        }
        StringBuilder sb = new StringBuilder();
        Iterator<Integer> it = setSelectedNumbers.iterator();
        while (it.hasNext()) {
            int iIntValue = it.next().intValue();
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(iIntValue);
        }
        Prefs.get(context).edit().putString(KEY_SELECTION, sb.toString()).apply();
    }

    public static void clear(Context context) {
        Prefs.get(context).edit().remove(KEY_SELECTION).apply();
    }

    public static List<ContactChannelShare.ChannelShare> privateChannels(Context context) {
        ContactChannelShare.ChannelShare channelShareOf;
        ArrayList arrayList = new ArrayList();
        for (int i = 1; i <= 50; i++) {
            JSONObject jSONObjectSlot = Profile.slot(context, i);
            if (Profile.isPrivate(jSONObjectSlot) && (channelShareOf = ContactChannelShare.of(RelayIds.wireNumber(i, jSONObjectSlot.optString("wireId", "")), jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""), jSONObjectSlot.optString("key", ""))) != null) {
                arrayList.add(channelShareOf);
            }
        }
        return arrayList;
    }

    public static List<ContactChannelShare.ChannelShare> selectedChannels(Context context) {
        ContactChannelShare.ChannelShare channelShareOf;
        Set<Integer> setSelectedNumbers = selectedNumbers(context);
        ArrayList arrayList = new ArrayList();
        if (setSelectedNumbers.isEmpty()) {
            return arrayList;
        }
        for (int i = 1; i <= 50; i++) {
            if (setSelectedNumbers.contains(Integer.valueOf(i))) {
                JSONObject jSONObjectSlot = Profile.slot(context, i);
                if (Profile.isPrivate(jSONObjectSlot) && (channelShareOf = ContactChannelShare.of(RelayIds.wireNumber(i, jSONObjectSlot.optString("wireId", "")), jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""), jSONObjectSlot.optString("key", ""))) != null) {
                    arrayList.add(channelShareOf);
                }
            }
        }
        return arrayList;
    }
}
