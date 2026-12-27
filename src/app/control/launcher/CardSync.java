/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

public final class CardSync {
    private static final String KEY_QUEUE = "queue";
    private static final String PREFS = "card_sync";

    private CardSync() {
    }

    public static void enqueue(Context context, String str) {
        if (context == null || str == null || str.isEmpty() || Profile.cardDetails(context).isEmpty()) {
            return;
        }
        List<String> listLoad = load(context);
        if (!listLoad.contains(str)) {
            listLoad.add(str);
            save(context, listLoad);
        }
        flush(context);
    }

    public static void flush(Context context) {
        if (context == null) {
            return;
        }
        Iterator<String> it = load(context).iterator();
        while (it.hasNext()) {
            sendOne(context, it.next());
        }
    }

    private static void sendOne(final Context context, final String str) {
        JSONObject jSONObjectByRelayKey = ContactCard.byRelayKey(context, str);
        if (jSONObjectByRelayKey == null) {
            return;
        }
        String strOptString = jSONObjectByRelayKey.optString("dmKey", "");
        byte[] bArrDecodeKey = RelayIds.decodeKey(strOptString);
        String strDmChannelId = RelayIds.dmChannelId(strOptString);
        if (bArrDecodeKey == null || strDmChannelId == null) {
            return;
        }
        RelayClient.ensureRegistered(context);
        String str2 = ChatEnvelope.buildCard(ContactCard.ownCardJson(context, strOptString)).envelope;
        if (str2.isEmpty()) {
            return;
        }
        RelayClient.post(context, strDmChannelId, UUID.randomUUID().toString(), RelayCrypto.seal(bArrDecodeKey, str2.getBytes(StandardCharsets.UTF_8)), new RelayClient.Cb<RelayCore.PostResult>() { // from class: app.control.launcher.CardSync.1
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(RelayCore.PostResult postResult) {
                List listLoad = CardSync.load(context);
                listLoad.remove(str);
                CardSync.save(context, listLoad);
                OwnLog.log(context, "Key share", "Card details synced by sealed DM");
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str3, String str4) {
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static List<String> load(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(prefs(context).getString(KEY_QUEUE, "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                String strOptString = jSONArray.optString(i, "");
                if (!strOptString.isEmpty()) {
                    arrayList.add(strOptString);
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void save(Context context, List<String> list) {
        JSONArray jSONArray = new JSONArray();
        Iterator<String> it = list.iterator();
        while (it.hasNext()) {
            jSONArray.put(it.next());
        }
        prefs(context).edit().putString(KEY_QUEUE, jSONArray.toString()).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }
}
