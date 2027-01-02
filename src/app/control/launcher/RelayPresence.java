/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

public final class RelayPresence {
    // 3.378: per-channel presence dedupe key.
    // A user subscribed/tuned on two channels
    // counts on BOTH; global pubkey dedupe
    // undercounted the second channel.
    static final String MARKER378 =
            "relay-presence-per-channel-3.378";

    private static String seenKey(int slot,
            String channelId, String pub) {
        return (slot >= 1 ? "slot" + slot
                : "ch" + channelId) + "|" + pub;
    }

    private static final long CACHE_TTL_MS = 60000;
    private static final Map<String, RelayCore.PresenceSummary> cache = new LinkedHashMap();
    private static long cacheAt = 0;

    // 3.379: restore 3.356 cache accessors dropped
    // in the 3.378 rewrite (HeapGuard347 uses them).
    private static volatile int skipped356;
    public static synchronized void clearCache356() {
        cache.clear();
    }
    public static synchronized int cacheSize356() {
        return cache.size();
    }
    public static int skipped356() { return skipped356; }

    private RelayPresence() {
    }

    public static final class Seen {
        public final boolean bg;
        public final String channelId;
        public final boolean knownContact;
        public final String label;
        public final int localSlot;
        public final String name;
        public final String pubkey;

        Seen(String str, String str2, int i, boolean z, boolean z2, String str3, String str4) {
            this.pubkey = str == null ? "" : str;
            this.name = (str2 == null || str2.isEmpty()) ? "Unnamed user" : str2;
            this.localSlot = i;
            this.bg = z;
            this.knownContact = z2;
            this.channelId = str3 == null ? "" : str3;
            this.label = str4 == null ? "" : str4;
        }
    }

    public static synchronized void putCache(List<RelayCore.PresenceSummary> list) {
        cache.clear();
        if (list != null) {
            for (RelayCore.PresenceSummary presenceSummary : list) {
                if (presenceSummary != null && presenceSummary.channelId != null && !presenceSummary.channelId.isEmpty()) {
                    cache.put(presenceSummary.channelId, presenceSummary);
                }
            }
        }
        cacheAt = System.currentTimeMillis();
    }

    public static synchronized Map<String, RelayCore.PresenceSummary> snapshot() {
        return new LinkedHashMap(cache);
    }

    public static synchronized boolean cacheStale() {
        return System.currentTimeMillis() - cacheAt > 60000;
    }

    public static List<String> watchChannelIds(Context context) {
        ArrayList arrayList = new ArrayList();
        for (int i = 1; i <= 50; i++) {
            JSONObject jSONObjectSlot = Profile.slot(context, i);
            String strWalkieChannelId = RelayIds.walkieChannelId(RelayIds.wireNumber(i, jSONObjectSlot.optString("wireId", "")), Profile.isPrivate(jSONObjectSlot), jSONObjectSlot.optString("key", ""));
            if (strWalkieChannelId != null && !arrayList.contains(strWalkieChannelId)) {
                arrayList.add(strWalkieChannelId);
            }
        }
        return arrayList;
    }

    public static int localSlotFor(Context context, String str) {
        if (str == null) {
            return -1;
        }
        if (str.startsWith("open:")) {
            try {
                int i = Integer.parseInt(str.substring(5));
                if (i < 1 || i > 50) {
                    return -1;
                }
                return i;
            } catch (Exception e) {
                return -1;
            }
        }
        if (str.startsWith("priv:")) {
            for (int i2 = 1; i2 <= 50; i2++) {
                JSONObject jSONObjectSlot = Profile.slot(context, i2);
                if (str.equals(RelayIds.walkieChannelId(RelayIds.wireNumber(i2, jSONObjectSlot.optString("wireId", "")), Profile.isPrivate(jSONObjectSlot), jSONObjectSlot.optString("key", "")))) {
                    return i2;
                }
            }
        }
        return -1;
    }

    public static List<Seen> merged(Context context, List<PresenceBook.Entry> list, int i, boolean z) {
        HashMap map = new HashMap();
        for (int i2 = 1; i2 <= 50; i2++) {
            JSONObject jSONObjectSlot = Profile.slot(context, i2);
            if (Profile.isPrivate(jSONObjectSlot)) {
                map.put(Profile.slotIdentity(jSONObjectSlot), Integer.valueOf(i2));
            }
        }
        ArrayList arrayList = new ArrayList();
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        if (list != null) {
            for (PresenceBook.Entry entry : list) {
                if (entry != null && entry.presence != null) {
                    int tune = entry.presence.tuneSlot(map);
                    linkedHashSet.add(seenKey(tune, "", entry.pub));
                    arrayList.add(new Seen(entry.pub, ContactCard.senderName(context, entry.pub), tune, entry.presence.bg, true, "", entry.presence.label));
                }
            }
        }
        for (RelayCore.PresenceSummary presenceSummary : snapshot().values()) {
            int iLocalSlotFor = localSlotFor(context, presenceSummary.channelId);
            for (RelayCore.PresenceUser presenceUser : presenceSummary.users) {
                if (presenceUser != null && presenceUser.pubkey != null && !presenceUser.pubkey.isEmpty() && !linkedHashSet.contains(seenKey(iLocalSlotFor, presenceSummary.channelId, presenceUser.pubkey))) {
                    linkedHashSet.add(seenKey(iLocalSlotFor, presenceSummary.channelId, presenceUser.pubkey));
                    String strSenderName = ContactCard.senderName(context, presenceUser.pubkey);
                    boolean zStartsWith = strSenderName.startsWith("Key ");
                    boolean z2 = !zStartsWith;
                    String str = presenceUser.pubkey;
                    if (zStartsWith) {
                        strSenderName = "Unnamed user";
                    }
                    arrayList.add(new Seen(str, strSenderName, iLocalSlotFor, "background".equals(presenceUser.state), z2, presenceSummary.channelId, presenceUser.label));
                }
            }
        }
        arrayList.add(new Seen("", "You", i, z, true, "", ""));
        return arrayList;
    }

    public static int[][] countsFor(List<Seen> list) {
        int[][] iArr = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 51, 2);
        if (list == null) {
            return iArr;
        }
        for (Seen seen : list) {
            if (seen.localSlot >= 1 && seen.localSlot <= 50) {
                int[] iArr2 = iArr[seen.localSlot];
                boolean z = seen.bg;
                iArr2[z ? 1 : 0] = iArr2[z ? 1 : 0] + 1;
            }
        }
        return iArr;
    }

    public static int[][] channelCounts(Context context, List<PresenceBook.Entry> list, int i, boolean z) {
        HashMap map = new HashMap();
        for (int i2 = 1; i2 <= 50; i2++) {
            JSONObject jSONObjectSlot = Profile.slot(context, i2);
            if (Profile.isPrivate(jSONObjectSlot)) {
                map.put(Profile.slotIdentity(jSONObjectSlot), Integer.valueOf(i2));
            }
        }
        int[][] iArr = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 51, 2);
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        if (list != null) {
            for (PresenceBook.Entry entry : list) {
                if (entry != null && entry.presence != null) {
                    int iTuneSlot = entry.presence.tuneSlot(map);
                    linkedHashSet.add(seenKey(iTuneSlot, "", entry.pub));
                    if (iTuneSlot >= 1 && iTuneSlot <= 50) {
                        int[] iArr2 = iArr[iTuneSlot];
                        boolean z2 = entry.presence.bg;
                        iArr2[z2 ? 1 : 0] = iArr2[z2 ? 1 : 0] + 1;
                    }
                }
            }
        }
        for (RelayCore.PresenceSummary presenceSummary : snapshot().values()) {
            int iLocalSlotFor = localSlotFor(context, presenceSummary.channelId);
            if (iLocalSlotFor >= 1 && iLocalSlotFor <= 50) {
                for (RelayCore.PresenceUser presenceUser : presenceSummary.users) {
                    if (presenceUser != null && presenceUser.pubkey != null && !presenceUser.pubkey.isEmpty() && linkedHashSet.add(seenKey(iLocalSlotFor, presenceSummary.channelId, presenceUser.pubkey))) {
                        int[] iArr3 = iArr[iLocalSlotFor];
                        boolean zEquals = "background".equals(presenceUser.state);
                        iArr3[zEquals ? 1 : 0] = iArr3[zEquals ? 1 : 0] + 1;
                    }
                }
            }
        }
        if (i >= 1 && i <= 50) {
            int[] iArr4 = iArr[i];
            iArr4[z ? 1 : 0] = iArr4[z ? 1 : 0] + 1;
        }
        return iArr;
    }

    public static void refreshAsync(Context context, final Runnable runnable) {
        final Context applicationContext = context.getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.RelayPresence$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                RelayPresence.lambda$refreshAsync$0(applicationContext, runnable);
            }
        }, "relay-presence-refresh").start();
    }

    static /* synthetic */ void lambda$refreshAsync$0(Context context, Runnable runnable) {
        try {
            List<String> listWatchChannelIds = watchChannelIds(context);
            if (!listWatchChannelIds.isEmpty()) {
                putCache(RelayClient.core(context).getPresenceBulk(listWatchChannelIds));
            }
        } catch (Exception e) {
        }
        if (runnable != null) {
            new Handler(Looper.getMainLooper()).post(runnable);
        }
    }
}
