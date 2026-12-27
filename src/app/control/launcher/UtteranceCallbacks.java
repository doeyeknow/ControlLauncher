/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class UtteranceCallbacks {
    private final Map<String, Runnable> pending = new ConcurrentHashMap();

    public void add(String str, Runnable runnable) {
        if (str == null || runnable == null) {
            return;
        }
        this.pending.put(str, runnable);
    }

    public Runnable take(String str) {
        if (str == null) {
            return null;
        }
        return this.pending.remove(str);
    }

    public void drop(String str) {
        if (str == null) {
            return;
        }
        this.pending.remove(str);
    }

    public void clear() {
        this.pending.clear();
    }

    public int pendingCount() {
        return this.pending.size();
    }
}
