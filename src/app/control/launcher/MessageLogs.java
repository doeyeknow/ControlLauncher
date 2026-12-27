/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.RectF;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class MessageLogs {
    private static final long DEDUPE_MS = 15000;
    private static final long FRESH_MS = 600000;
    private static final int MAX_ACTIVE = 3;
    private static final int MAX_PENDING = 6;
    private static final long STAGGER_MS = 1400;
    private static final ArrayDeque<Entry> pending = new ArrayDeque<>();
    private static final List<Active> active = new ArrayList();
    public static volatile boolean previewHidden = false;
    private static long lastFrameAnimMs = -1;

    public static final class Entry {
        public final String address;
        public final String appName;
        long arrivedWallMs;
        public final String channelId;
        public int count;
        public String notifKey;
        public final String pkg;
        public String preview;
        public String sender;

        public Entry(String str, String str2, String str3, String str4) {
            this(str, str2, str3, str4, "", "", "");
        }

        public Entry(String str, String str2, String str3, String str4, String str5, String str6, String str7) {
            this.count = 1;
            this.sender = str == null ? "" : str;
            this.preview = str2 == null ? "" : str2;
            this.address = str3 == null ? "" : str3;
            this.appName = str4 == null ? "" : str4;
            this.pkg = str5 == null ? "" : str5;
            this.notifKey = str6 == null ? "" : str6;
            this.channelId = str7 == null ? "" : str7;
            this.arrivedWallMs = System.currentTimeMillis();
        }

        String threadKey() {
            if (!this.channelId.isEmpty()) {
                return "chat:" + this.channelId;
            }
            if (!this.address.trim().isEmpty()) {
                String strReplaceAll = this.address.replaceAll("[^0-9]", "");
                if (strReplaceAll.length() > 10) {
                    strReplaceAll = strReplaceAll.substring(strReplaceAll.length() - 10);
                }
                if (strReplaceAll.isEmpty()) {
                    strReplaceAll = this.address.trim().toLowerCase();
                }
                return "sms:" + strReplaceAll;
            }
            if (!this.pkg.isEmpty()) {
                return "app:" + this.pkg + ":" + this.sender.trim().toLowerCase();
            }
            return "misc:" + this.appName.trim().toLowerCase() + ":" + this.sender.trim().toLowerCase();
        }

        boolean absorb(Entry entry) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (!entry.preview.isEmpty() && entry.preview.equals(this.preview) && jCurrentTimeMillis - this.arrivedWallMs < 15000) {
                return false;
            }
            if (!entry.sender.trim().isEmpty()) {
                this.sender = entry.sender;
            }
            this.preview = entry.preview;
            if (!entry.notifKey.isEmpty()) {
                this.notifKey = entry.notifKey;
            }
            this.arrivedWallMs = jCurrentTimeMillis;
            this.count++;
            return true;
        }

        public String nameText(boolean z) {
            if (z) {
                return "New message";
            }
            String strTrim = this.sender.trim();
            if (!strTrim.isEmpty()) {
                return strTrim;
            }
            String strTrim2 = this.address.trim();
            if (!strTrim2.isEmpty()) {
                return strTrim2;
            }
            String strTrim3 = this.appName.trim();
            return strTrim3.isEmpty() ? "New message" : strTrim3;
        }

        public String messageText(boolean z) {
            return z ? "" : this.preview.replace('\n', ' ').trim();
        }
    }

    static final class Active {
        final float depth;
        final int dir;
        final float durationMs;
        final Entry entry;
        float expand;
        boolean held;
        long startAnimMs;
        final RectF bounds = new RectF();
        final int seed = (int) (System.nanoTime() >>> 16);

        Active(Entry entry, long j, float f) {
            this.entry = entry;
            this.startAnimMs = j;
            float fHash = MessageLogs.hash(this.seed, 401);
            float fHash2 = MessageLogs.hash(this.seed, 402);
            float fHash3 = MessageLogs.hash(this.seed, 403);
            this.depth = (fHash * 0.62f) + 0.16f;
            this.dir = fHash2 < 0.5f ? 1 : -1;
            this.durationMs = Math.max(10000.0f, Math.min(24000.0f, ((fHash3 * 7000.0f) + 15000.0f) / ((f * 0.45f) + 0.72f)));
        }

        float progress(long j) {
            return (j - this.startAnimMs) / this.durationMs;
        }
    }

    private MessageLogs() {
    }

    public static synchronized void arrived(Entry entry) {
        BackgroundView.notifyInteraction();
        if (entry == null) {
            return;
        }
        String strThreadKey = entry.threadKey();
        for (Active active2 : active) {
            if (active2.entry.threadKey().equals(strThreadKey)) {
                if (active2.entry.absorb(entry) && lastFrameAnimMs >= 0) {
                    float fProgress = active2.progress(lastFrameAnimMs);
                    if (fProgress > 0.55f && fProgress < 1.0f) {
                        active2.startAnimMs = lastFrameAnimMs - ((long) (active2.durationMs * 0.45f));
                    }
                }
                return;
            }
        }
        for (Entry entry2 : pending) {
            if (entry2.threadKey().equals(strThreadKey)) {
                entry2.absorb(entry);
                return;
            }
        }
        if (pending.size() + active.size() >= 9) {
            return;
        }
        pending.addLast(entry);
    }

    static synchronized List<Active> frame(long j, boolean z, float f) {
        float fMax;
        long jMax = 0;
        if (lastFrameAnimMs >= 0) {
            jMax = Math.max(0L, Math.min(1000L, j - lastFrameAnimMs));
        }
        lastFrameAnimMs = j;
        for (Active active2 : active) {
            if (active2.held) {
                active2.startAnimMs += jMax;
            }
            float f2 = jMax / 180.0f;
            if (active2.held) {
                fMax = Math.min(1.0f, active2.expand + f2);
            } else {
                fMax = Math.max(SkyCycle.ICE_SOLID_C, active2.expand - f2);
            }
            active2.expand = fMax;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        Iterator<Entry> it = pending.iterator();
        while (it.hasNext()) {
            if (jCurrentTimeMillis - it.next().arrivedWallMs > FRESH_MS) {
                it.remove();
            }
        }
        Iterator<Active> it2 = active.iterator();
        while (it2.hasNext()) {
            if (it2.next().progress(j) >= 1.0f) {
                it2.remove();
            }
        }
        if (z) {
            int i = 0;
            while (active.size() < 3 && !pending.isEmpty()) {
                active.add(new Active(pending.pollFirst(), (((long) i) * STAGGER_MS) + j, f));
                i++;
            }
        }
        return new ArrayList(active);
    }

    public static synchronized Entry tapAt(float f, float f2) {
        for (int size = active.size() - 1; size >= 0; size--) {
            Active active2 = active.get(size);
            if (!active2.bounds.isEmpty() && active2.bounds.contains(f, f2)) {
                active.remove(size);
                return active2.entry;
            }
        }
        return null;
    }

    public static synchronized boolean hitAt(float f, float f2) {
        for (Active active2 : active) {
            if (!active2.bounds.isEmpty() && active2.bounds.contains(f, f2)) {
                return true;
            }
        }
        return false;
    }

    public static synchronized Entry pressAt(float f, float f2) {
        for (int size = active.size() - 1; size >= 0; size--) {
            Active active2 = active.get(size);
            if (!active2.bounds.isEmpty() && active2.bounds.contains(f, f2)) {
                active2.held = true;
                return active2.entry;
            }
        }
        return null;
    }

    public static synchronized boolean stillOn(Entry entry, float f, float f2) {
        boolean z;
        Active next;
        Iterator<Active> it = active.iterator();
        do {
            z = false;
            if (!it.hasNext()) {
                return false;
            }
            next = it.next();
        } while (next.entry != entry);
        if (!next.bounds.isEmpty() && next.bounds.contains(f, f2)) {
            z = true;
        }
        return z;
    }

    public static synchronized void endPress(Entry entry, boolean z) {
        for (int size = active.size() - 1; size >= 0; size--) {
            Active active2 = active.get(size);
            if (active2.entry == entry) {
                active2.held = false;
                if (z) {
                    active.remove(size);
                }
                return;
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static float hash(int i, int i2) {
        int i3 = (i * 374761393) + (i2 * 668265263);
        int i4 = (i3 ^ (i3 >> 13)) * 1274126177;
        return ((i4 ^ (i4 >> 16)) & 16777215) / 1.6777216E7f;
    }
}
