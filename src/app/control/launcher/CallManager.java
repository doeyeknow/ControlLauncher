/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class CallManager {
    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, List<RelayCore.Signal>> PENDING = new HashMap();

    public interface Cb<T> {
        void err(String str);

        void ok(T t);
    }

    private CallManager() {
    }

    public static String myNumber(Context context) {
        try {
            return Prefs.get(context).getString(Prefs.KEY_CALL_NUMBER, "");
        } catch (Throwable th) {
            return "";
        }
    }

    public static String aliasNumber(Context context) {
        try {
            return Prefs.get(context).getString(Prefs.KEY_CALL_NUMBER_ALIAS, "");
        } catch (Throwable th) {
            return "";
        }
    }

    public static void claimNumber(Context context, Cb<String> cb) {
        // 3.389: default claim is always 5-digit.
        claimNumber(context, 5, cb);
    }

    public static void claimNumber(final Context context, final int i, final Cb<String> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                CallManager.lambda$claimNumber$2(context, i, cb);
            }
        });
    }

    static /* synthetic */ void lambda$claimNumber$2(Context context, int i, final Cb cb) {
        try {
            RelayClient.core(context).register();
            // 3.389 five-digit-default-3.389: i is legacy;
            // claims always request the 5-digit default.
            Map<String, Object> mapClaimNumber = RelayClient.core(context).claimNumber(5);
            final String str = RelayJson.str(mapClaimNumber, SubscriptionService.EXTRA_NUMBER);
            List<String> numbers = new ArrayList<>();
            Object obj = mapClaimNumber.get("numbers");
            if (obj instanceof List) {
                Iterator it = ((List) obj).iterator();
                while (it.hasNext()) {
                    numbers.add(String.valueOf(it.next()));
                }
            }
            if (!NumberMigration389.isFiveDigit(str)) {
                // Relay did not return a 5-digit number:
                // keep the current primary/alias exactly
                // as they are and say so, never demote.
                MAIN.post(new Runnable() {
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.err("The relay did not return a 5-digit number yet — your current number is kept and migration retries automatically.");
                    }
                });
                return;
            }
            NumberMigration389.applyClaimed(context, str, numbers);
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    CallManager.lambda$claimNumber$0(cb, str);
                }
            });
        } catch (Throwable th) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err("Couldn't reach the relay for a number.");
                }
            });
        }
    }

    static /* synthetic */ void lambda$claimNumber$0(Cb cb, String str) {
        if (str == null) {
            str = "";
        }
        cb.ok(str);
    }

    public static void lookup(final Context context, final String str, final Cb<String> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                CallManager.lambda$lookup$5(context, str, cb);
            }
        });
    }

    static /* synthetic */ void lambda$lookup$5(Context context, String str, final Cb cb) {
        try {
            final String strLookupNumber = RelayClient.core(context).lookupNumber(str);
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    CallManager.lambda$lookup$3(cb, strLookupNumber);
                }
            });
        } catch (Throwable th) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err("Couldn't look that number up.");
                }
            });
        }
    }

    static /* synthetic */ void lambda$lookup$3(Cb cb, String str) {
        if (str == null) {
            str = "";
        }
        cb.ok(str);
    }

    public static void startCall(Context context, String str, String str2, boolean z) {
        startCall(context, str, str2, "", z);
    }

    public static void startCall(Context context, String str, String str2, String str3, boolean z) {
        try {
            String string = UUID.randomUUID().toString();
            try {
                String strDemoPub = DemoCall.demoPub(context);
                if (!strDemoPub.isEmpty() && strDemoPub.equals(str)) {
                    DemoCall.recordAttempt(context, "Dialing demo number " + DemoCall.demoNumber(context) + " from Control — starting answerer");
                    DemoCall.startAnswerer(context, string, null);
                }
            } catch (Throwable th) {
            }
            TelecomCalls.ensureRegistered(context);
            if (TelecomCalls.placeOutgoing(context, string, str, str2, str3, z)) {
                return;
            }
            Intent intent = new Intent(context, (Class<?>) CallActivity.class);
            intent.putExtra("call_id", string);
            intent.putExtra("peer_pub", str);
            intent.putExtra("peer_name", str2);
            intent.putExtra("video", z);
            intent.putExtra("outgoing", true);
            intent.addFlags(268435456);
            context.startActivity(intent);
        } catch (Throwable th2) {
        }
    }

    public static void dialNumber(final Context context, final String str, final boolean z) {
        lookup(context, str, new Cb<String>() { // from class: app.control.launcher.CallManager.1
            @Override // app.control.launcher.CallManager.Cb
            public void ok(String str2) {
                if (str2.isEmpty()) {
                    Toast.makeText(context, "No Control phone holds " + str + ".", 1).show();
                } else {
                    JSONObject jSONObjectByRelayKey = ContactCard.byRelayKey(context, str2);
                    CallManager.startCall(context, str2, jSONObjectByRelayKey != null ? jSONObjectByRelayKey.optString(FinderChrome.SORT_NAME, str) : str, str, z);
                }
            }

            @Override // app.control.launcher.CallManager.Cb
            public void err(String str2) {
                Toast.makeText(context, str2, 1).show();
            }
        });
    }

    public static String sealFor(Context context, String str, String str2) {
        byte[] bArrB64StdDecode;
        try {
            JSONObject jSONObjectByRelayKey = ContactCard.byRelayKey(context, str);
            if (jSONObjectByRelayKey != null) {
                String strOptString = jSONObjectByRelayKey.optString("dmKey", "");
                if (!strOptString.isEmpty() && (bArrB64StdDecode = RelayKeys.b64StdDecode(strOptString)) != null && bArrB64StdDecode.length == 32) {
                    return "s:" + RelayCrypto.seal(bArrB64StdDecode, str2.getBytes(StandardCharsets.UTF_8));
                }
            }
        } catch (Throwable th) {
        }
        return "p:" + str2;
    }

    public static String openFrom(Context context, String str, String str2) {
        byte[] bArrB64StdDecode;
        byte[] bArrOpen;
        if (str2 == null) {
            return null;
        }
        try {
            if (str2.startsWith("p:")) {
                return str2.substring(2);
            }
            if (str2.startsWith("s:")) {
                JSONObject jSONObjectByRelayKey = ContactCard.byRelayKey(context, str);
                if (jSONObjectByRelayKey == null) {
                    return null;
                }
                String strOptString = jSONObjectByRelayKey.optString("dmKey", "");
                if (!strOptString.isEmpty() && (bArrB64StdDecode = RelayKeys.b64StdDecode(strOptString)) != null && bArrB64StdDecode.length == 32 && (bArrOpen = RelayCrypto.open(bArrB64StdDecode, str2.substring(2))) != null) {
                    return new String(bArrOpen, StandardCharsets.UTF_8);
                }
                return null;
            }
            return str2;
        } catch (Throwable th) {
            return null;
        }
    }

    public static void sendSignal(final Context context, final String str, final String str2, final String str3, final String str4) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                CallManager.lambda$sendSignal$6(context, str2, str4, str, str3);
            }
        });
    }

    static /* synthetic */ void lambda$sendSignal$6(Context context, String str, String str2, String str3, String str4) {
        if (str2 == null) {
            str2 = "";
        }
        try {
            RelayClient.core(context).postSignal(str3, str, str4, sealFor(context, str, str2));
        } catch (Throwable th) {
        }
    }

    public static synchronized void stashSignal(RelayCore.Signal signal) {
        if (signal != null) {
            if (signal.callId != null) {
                List<RelayCore.Signal> arrayList = PENDING.get(signal.callId);
                if (arrayList == null) {
                    arrayList = new ArrayList<>();
                    PENDING.put(signal.callId, arrayList);
                }
                if (arrayList.size() < 200) {
                    arrayList.add(signal);
                }
            }
        }
    }

    public static synchronized List<RelayCore.Signal> drainSignals(String str) {
        List<RelayCore.Signal> listRemove;
        listRemove = PENDING.remove(str);
        if (listRemove == null) {
            listRemove = Collections.emptyList();
        }
        return listRemove;
    }

    public static List<RelayCore.Signal> pollInbox(Context context) {
        try {
            long j = Prefs.get(context).getLong(Prefs.KEY_CALL_SEQ, 0L);
            List<RelayCore.Signal> listInboxSignals = RelayClient.core(context).inboxSignals(j);
            Iterator<RelayCore.Signal> it = listInboxSignals.iterator();
            long jMax = j;
            while (it.hasNext()) {
                jMax = Math.max(jMax, it.next().seq);
            }
            if (jMax > j) {
                Prefs.get(context).edit().putLong(Prefs.KEY_CALL_SEQ, jMax).apply();
            }
            return listInboxSignals;
        } catch (Throwable th) {
            return Collections.emptyList();
        }
    }

    public static void iceServers(final Context context, final Cb<List<RelayCore.IceServer>> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                CallManager.lambda$iceServers$9(context, cb);
            }
        });
    }

    static /* synthetic */ void lambda$iceServers$9(Context context, final Cb cb) {
        try {
            final List<RelayCore.IceServer> listIceServers = RelayClient.core(context).iceServers();
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(listIceServers);
                }
            });
        } catch (Throwable th) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallManager$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err("No ICE servers from the relay.");
                }
            });
        }
    }

    public static void recordMissedCall(Context context, String str) {
        String strDmChannelId;
        try {
            JSONObject jSONObjectByRelayKey = ContactCard.byRelayKey(context, str);
            if (jSONObjectByRelayKey == null) {
                return;
            }
            String strOptString = jSONObjectByRelayKey.optString("dmKey", "");
            if (strOptString.isEmpty() || (strDmChannelId = RelayIds.dmChannelId(strOptString)) == null) {
                return;
            }
            JSONObject jSONObjectEntry = ChatStore.entry("call-" + System.currentTimeMillis(), 0L, str, false, System.currentTimeMillis(), "Missed call", null, 0, false, null, null, false, false, null);
            if (jSONObjectEntry != null) {
                ChatStore.append(context, strDmChannelId, jSONObjectEntry);
            }
        } catch (Throwable th) {
        }
    }
}
