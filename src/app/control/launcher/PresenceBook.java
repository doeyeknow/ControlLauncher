/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PresenceBook {
    private final Map<String, Presence> byPub = new LinkedHashMap();

    public static final class Entry {
        public final Presence presence;
        public final String pub;

        Entry(String str, Presence presence) {
            this.pub = str;
            this.presence = presence;
        }
    }

    public boolean put(String str, Presence presence, long j) {
        if (str == null || str.isEmpty() || presence == null || !presence.live(j)) {
            return false;
        }
        Presence presence2 = this.byPub.get(str);
        if (presence2 != null && presence2.ts >= presence.ts) {
            return false;
        }
        this.byPub.put(str, presence);
        return true;
    }

    public List<Entry> live(long j) {
        ArrayList arrayList = new ArrayList();
        Iterator<Map.Entry<String, Presence>> it = this.byPub.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Presence> next = it.next();
            if (next.getValue().live(j)) {
                arrayList.add(new Entry(next.getKey(), next.getValue()));
            } else {
                it.remove();
            }
        }
        return arrayList;
    }

    public int size() {
        return this.byPub.size();
    }

    Map<String, Presence> snapshot() {
        return new LinkedHashMap(this.byPub);
    }

    void restore(String str, Presence presence) {
        if (str == null || str.isEmpty() || presence == null) {
            return;
        }
        this.byPub.put(str, presence);
    }
}
