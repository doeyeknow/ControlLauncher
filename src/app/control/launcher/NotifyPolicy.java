/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Iterator;
import java.util.LinkedHashSet;

public final class NotifyPolicy {
    public static final long TALKING_REFRESH_MS = 5000;
    public static final long TALKING_TIMEOUT_MS = 20000;

    public enum Decision {
        NOTIFY,
        SUPPRESS
    }

    public enum TalkingAction {
        SHOW,
        REFRESH,
        CLEAR,
        NONE
    }

    private NotifyPolicy() {
    }

    public static Decision decideMessage(boolean z, boolean z2, boolean z3, boolean z4, boolean z5, boolean z6) {
        if (z6 && !z5 && !z && !z2 && !z3 && !z4) {
            return Decision.NOTIFY;
        }
        return Decision.SUPPRESS;
    }

    public static final class Talking {
        private String currentKey = "";
        private long lastHeardMs;
        private long lastPostMs;
        private boolean showing;

        public synchronized TalkingAction onStart(String str, long j, boolean z, boolean z2) {
            if (str != null) {
                if (!str.isEmpty()) {
                    this.currentKey = str;
                    this.lastHeardMs = j;
                    if (!z && z2) {
                        this.showing = true;
                        this.lastPostMs = j;
                        return TalkingAction.SHOW;
                    }
                    boolean z3 = this.showing;
                    this.showing = false;
                    return z3 ? TalkingAction.CLEAR : TalkingAction.NONE;
                }
            }
            return TalkingAction.NONE;
        }

        public synchronized TalkingAction onChunk(String str, long j, boolean z, boolean z2) {
            if (str != null) {
                if (!str.isEmpty()) {
                    if (!str.equals(this.currentKey)) {
                        return onStart(str, j, z, z2);
                    }
                    this.lastHeardMs = j;
                    if (!z && z2) {
                        if (!this.showing) {
                            this.showing = true;
                            this.lastPostMs = j;
                            return TalkingAction.SHOW;
                        }
                        if (j - this.lastPostMs >= NotifyPolicy.TALKING_REFRESH_MS) {
                            this.lastPostMs = j;
                            return TalkingAction.REFRESH;
                        }
                        return TalkingAction.NONE;
                    }
                    boolean z3 = this.showing;
                    this.showing = false;
                    return z3 ? TalkingAction.CLEAR : TalkingAction.NONE;
                }
            }
            return TalkingAction.NONE;
        }

        public synchronized TalkingAction onEnd(String str) {
            if (str != null) {
                if (str.equals(this.currentKey)) {
                    this.currentKey = "";
                    boolean z = this.showing;
                    this.showing = false;
                    return z ? TalkingAction.CLEAR : TalkingAction.NONE;
                }
            }
            return TalkingAction.NONE;
        }

        public synchronized TalkingAction tick(long j) {
            if (this.currentKey.isEmpty()) {
                return TalkingAction.NONE;
            }
            if (j - this.lastHeardMs < 20000) {
                return TalkingAction.NONE;
            }
            this.currentKey = "";
            boolean z = this.showing;
            this.showing = false;
            return z ? TalkingAction.CLEAR : TalkingAction.NONE;
        }

        public synchronized TalkingAction onGateChanged(boolean z, boolean z2) {
            try {
                if (!z && z2) {
                    return TalkingAction.NONE;
                }
                boolean z3 = this.showing;
                this.showing = false;
                return z3 ? TalkingAction.CLEAR : TalkingAction.NONE;
            } catch (Throwable th) {
                throw th;
            }
        }

        public synchronized boolean isShowing() {
            return this.showing;
        }

        public synchronized String currentKey() {
            return this.currentKey;
        }
    }

    public static final class Seen {
        public static final int MAX = 512;
        private final LinkedHashSet<String> ids = new LinkedHashSet<>();

        public synchronized boolean claim(String str) {
            if (str != null) {
                if (!str.isEmpty()) {
                    if (this.ids.contains(str)) {
                        return false;
                    }
                    this.ids.add(str);
                    while (this.ids.size() > 512) {
                        Iterator<String> it = this.ids.iterator();
                        it.next();
                        it.remove();
                    }
                    return true;
                }
            }
            return false;
        }

        /* JADX WARN: Code duplicated, block: B:10:0x0010  */
        public synchronized boolean seen(String str) {
            boolean z;
            if (str == null) {
                z = false;
            } else if (this.ids.contains(str)) {
                z = true;
            } else {
                z = false;
            }
            return z;
        }
    }
}
