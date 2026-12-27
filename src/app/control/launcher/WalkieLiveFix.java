/* M1 provenance: exact-patch-java. Verbatim from patches/src/WalkieLiveFix.java. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.widget.TextView;

import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Walkie live audio + listener count fix (3.247, Tim:
 * "check the mesh code why walkie audio isn't live and
 * why it doesn't show how many users are subscribed to
 * that channel and listening").
 *
 * Root causes found in the decompiled code:
 * 1. Relay live chunks were suppressed whenever the SFU
 *    publisher was warm (WalkiePage.startSpurtInternal:
 *    relayLiveActive = !publisherWarm()). If the SFU
 *    pull on the receiving phone never connected, no
 *    live audio arrived at all -- only the finished
 *    burst at spurt end. The receiver already suppresses
 *    relay chunks while it is pulling that sender over
 *    SFU (ingestLiveChunk isPulling check), so both
 *    roads can run and the receiver picks one.
 * 2. In the ring, live chunk playback was gated on
 *    pageVisible only, and the relay poll dropped to
 *    2s. Ring mode is where Tim uses walkie, so chunks
 *    were assembled silently and only the stored burst
 *    played. Smali now treats ringActive like visible.
 * 3. The LCD ticker was fed only from PresenceStore
 *    (DM-contact presence), never from relay channel
 *    presence or mesh members, and refreshOnAir never
 *    ran in ring mode: "NO USERS CONNECTED" regardless.
 * 4. Presence was published only for the tuned channel,
 *    only from SubscriptionService's worker (which does
 *    not run for a tuned-only user with no subscriptions
 *    or chat targets). Subscribed/background listeners
 *    never published for the channels they listen to.
 *
 * This helper (reflection only, no compile stubs):
 * - tickerText(page, original): current-channel count
 *   of tuned + background/listening users with names,
 *   from RelayPresence.merged filtered to the channel,
 *   deduped, plus nearby mesh members; cached 3s
 *   because the ring LCD calls it every draw.
 * - kicks a relay presence refresh when the cache is
 *   stale (throttled), off the draw path.
 * - publishAll(ctx): throttled background publish of
 *   presence for subscribed channels (background) and
 *   the tuned channel last (tuned when visible), so a
 *   single-row-per-user relay still ends on tuned.
 *   Ceiling: if the relay keys presence by pubkey only,
 *   subscribed channels still collapse server-side;
 *   that would need a relay change (key by
 *   pubkey+channelId), which is not in this APK.
 */
public final class WalkieLiveFix {

    public static final String MARKER = "walkie-live-3.247";

    private static final long TICKER_CACHE_MS = 3000L;
    private static final long REFRESH_THROTTLE_MS = 15000L;
    private static final long PUBLISH_THROTTLE_MS = 45000L;

    private static String cachedTicker = "";
    private static int cachedChannel = -1;
    private static long cachedAt;
    private static long lastRefreshKick;
    private static long lastPublish;
    private static String lastPublishSig = "";

    private WalkieLiveFix() {}

    /** Pure: live playback gate (harness-tested). */
    public static boolean liveGate(boolean pageVisible,
                                   boolean ringActive) {
        return pageVisible || ringActive;
    }

    /** Pure: relay poll interval (harness-tested). */
    public static long pollMs(boolean pageVisible,
                              boolean ringActive) {
        return liveGate(pageVisible, ringActive) ? 250L : 2000L;
    }

    /** Pure ticker format (harness-tested). */
    public static String formatCounts(int tuned, int listening,
                                      List<String> names) {
        StringBuilder sb = new StringBuilder("CONNECTED: ");
        sb.append(tuned).append(" tuned");
        if (listening > 0) {
            sb.append(" · ").append(listening).append(" listening");
        }
        if (names != null && !names.isEmpty()) {
            sb.append(" — ");
            for (int i = 0; i < names.size(); i++) {
                if (i > 0) sb.append(" • ");
                sb.append(names.get(i));
            }
        }
        if (tuned + listening <= 1) {
            sb.append(" · no one else yet");
        }
        return sb.toString();
    }

    /**
     * Ring/page LCD ticker. Never throws; falls back to
     * the original text on any reflection failure.
     */
    public static synchronized String tickerText(Object page,
                                                 String original) {
        try {
            Context ctx = (Context) field(page, "act");
            int channel = ((Number) field(page, "channelNumber"))
                    .intValue();
            long now = System.currentTimeMillis();
            if (channel == cachedChannel
                    && now - cachedAt < TICKER_CACHE_MS
                    && !cachedTicker.isEmpty()) {
                return cachedTicker;
            }
            kickRefresh(ctx, now);
            publishAll(ctx);

            boolean bg = !walkieVisible(ctx, channel);
            List<?> merged = mergedPresence(ctx, channel, bg);
            String myPub = myPub(ctx);
            Set<String> seen = new HashSet<>();
            List<String> names = new ArrayList<>();
            int tuned = 0;
            int listening = 0;
            boolean selfCounted = false;
            if (merged != null) {
                for (Object seenObj : merged) {
                    int slot = ((Number) field(seenObj, "localSlot"))
                            .intValue();
                    if (slot != channel) continue;
                    String pub = str(field(seenObj, "pubkey"));
                    boolean isBg = Boolean.TRUE.equals(
                            field(seenObj, "bg"));
                    String name = str(field(seenObj, "name"));
                    if (pub.isEmpty()) {
                        if (selfCounted) continue;
                        selfCounted = true;
                        name = "You";
                    } else {
                        if (pub.equals(myPub)) {
                            if (selfCounted) continue;
                            selfCounted = true;
                            name = "You";
                        } else if (!seen.add(pub)) {
                            continue;
                        }
                    }
                    if (isBg) listening++; else tuned++;
                    if (!name.isEmpty() && !names.contains(name)) {
                        names.add(name);
                    }
                }
            }
            if (!selfCounted) {
                tuned++;
                names.add(0, "You");
            }
            // Nearby mesh members on this channel.
            for (String member : meshMembers(page)) {
                if (!names.contains(member)) {
                    names.add(member);
                    tuned++;
                }
            }
            cachedTicker = formatCounts(tuned, listening, names);
            cachedChannel = channel;
            cachedAt = now;
            // Keep the page LCD TextView in step too.
            try {
                Object tv = field(page, "lcdTicker");
                if (tv instanceof TextView) {
                    ((TextView) tv).setText(cachedTicker);
                }
            } catch (Throwable ignored) {}
            return cachedTicker;
        } catch (Throwable t) {
            return original == null ? "" : original;
        }
    }

    private static List<String> meshMembers(Object page) {
        List<String> out = new ArrayList<>();
        try {
            Object tv = field(page, "membersText");
            if (tv instanceof TextView) {
                String text = ((TextView) tv).getText().toString();
                String prefix = "On this channel nearby: ";
                if (text.startsWith(prefix)) {
                    for (String name : text.substring(prefix.length())
                            .split(", ")) {
                        String n = name.trim();
                        if (!n.isEmpty()) out.add(n);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static void kickRefresh(Context ctx, long now) {
        try {
            if (now - lastRefreshKick < REFRESH_THROTTLE_MS) return;
            Class<?> rp = Class.forName(
                    "app.control.launcher.RelayPresence");
            Boolean stale = (Boolean) rp.getMethod("cacheStale")
                    .invoke(null);
            if (Boolean.TRUE.equals(stale)) {
                lastRefreshKick = now;
                rp.getMethod("refreshAsync", Context.class,
                        Runnable.class).invoke(null, ctx, null);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Publish presence for subscribed channels plus the
     * tuned channel. Throttled; runs on its own thread.
     * Called from the ticker (walkie open) and from
     * SubscriptionService's presence path (background).
     */
    public static void publishAll(final Context ctx) {
        if (ctx == null) return;
        final Context app = ctx.getApplicationContext();
        synchronized (WalkieLiveFix.class) {
            long now = System.currentTimeMillis();
            if (now - lastPublish < PUBLISH_THROTTLE_MS) return;
            lastPublish = now;
        }
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    publishNow(app);
                } catch (Throwable ignored) {}
            }
        }, "walkie-presence-publish");
        t.setDaemon(true);
        t.start();
    }

    private static void publishNow(Context ctx) throws Exception {
        int tuned = prefsInt(ctx, "last_channel_number", 1);
        Set<Integer> subscribed = subscribedChannels(ctx);
        StringBuilder sig = new StringBuilder();
        sig.append(tuned).append('|').append(subscribed)
                .append('|').append(walkieVisible(ctx, tuned));
        synchronized (WalkieLiveFix.class) {
            long now = System.currentTimeMillis();
            if (sig.toString().equals(lastPublishSig)
                    && now - lastPublish < PUBLISH_THROTTLE_MS) {
                return;
            }
            lastPublishSig = sig.toString();
            lastPublish = now;
        }
        Object core = relayCore(ctx);
        if (core == null) return;
        Method post = core.getClass().getMethod("postPresence",
                String.class, String.class, String.class);
        // Subscribed/background first, tuned last.
        for (int slot : subscribed) {
            if (slot == tuned) continue;
            postSlot(ctx, core, post, slot, "background");
        }
        postSlot(ctx, core, post, tuned,
                walkieVisible(ctx, tuned) ? "tuned" : "background");
    }

    private static void postSlot(Context ctx, Object core,
                                 Method post, int slot, String state)
            throws Exception {
        String channelId = channelIdForSlot(ctx, slot);
        if (channelId == null || channelId.isEmpty()) return;
        String label = "";
        try {
            JSONObject obj = profileSlot(ctx, slot);
            if (obj != null && isPrivate(obj)) {
                label = obj.optString("label", "");
            }
        } catch (Throwable ignored) {}
        post.invoke(core, channelId, state, label);
    }

    // ---- reflection plumbing (original app classes) ----

    private static Object field(Object obj, String name)
            throws Exception {
        Field f = obj.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(obj);
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static List<?> mergedPresence(Context ctx, int channel,
                                          boolean bg) throws Exception {
        Class<?> store = Class.forName(
                "app.control.launcher.PresenceStore");
        Object live = store.getMethod("live", Context.class)
                .invoke(null, ctx);
        Class<?> rp = Class.forName(
                "app.control.launcher.RelayPresence");
        Object merged = rp.getMethod("merged", Context.class,
                List.class, int.class, boolean.class)
                .invoke(null, ctx, live, channel, bg);
        return (List<?>) merged;
    }

    private static String myPub(Context ctx) {
        try {
            Class<?> rc = Class.forName(
                    "app.control.launcher.RelayClient");
            Object pub = rc.getMethod("myPub", Context.class)
                    .invoke(null, ctx);
            return str(pub);
        } catch (Throwable t) {
            return "";
        }
    }

    private static Object relayCore(Context ctx) throws Exception {
        Class<?> rc = Class.forName(
                "app.control.launcher.RelayClient");
        return rc.getMethod("core", Context.class)
                .invoke(null, ctx);
    }

    private static boolean walkieVisible(Context ctx, int channel) {
        try {
            Class<?> mn = Class.forName(
                    "app.control.launcher.MessageNotifier");
            Boolean v = (Boolean) mn.getMethod(
                    "isWalkieChannelVisible", int.class)
                    .invoke(null, channel);
            return Boolean.TRUE.equals(v);
        } catch (Throwable t) {
            return false;
        }
    }

    private static int prefsInt(Context ctx, String key, int def) {
        try {
            Class<?> prefs = Class.forName(
                    "app.control.launcher.Prefs");
            Object sp = prefs.getMethod("get", Context.class)
                    .invoke(null, ctx);
            Method getInt = sp.getClass().getMethod("getInt",
                    String.class, int.class);
            return ((Number) getInt.invoke(sp, key, def)).intValue();
        } catch (Throwable t) {
            return def;
        }
    }

    @SuppressWarnings("unchecked")
    private static Set<Integer> subscribedChannels(Context ctx) {
        try {
            Class<?> cs = Class.forName(
                    "app.control.launcher.ChannelSubscriptions");
            Object set = cs.getMethod("subscribed", Context.class)
                    .invoke(null, ctx);
            if (set instanceof Set) return (Set<Integer>) set;
        } catch (Throwable ignored) {}
        return new TreeSet<>();
    }

    private static JSONObject profileSlot(Context ctx, int slot)
            throws Exception {
        Class<?> profile = Class.forName(
                "app.control.launcher.Profile");
        return (JSONObject) profile.getMethod("slot",
                Context.class, int.class).invoke(null, ctx, slot);
    }

    private static boolean isPrivate(JSONObject slot) throws Exception {
        Class<?> profile = Class.forName(
                "app.control.launcher.Profile");
        Boolean v = (Boolean) profile.getMethod("isPrivate",
                JSONObject.class).invoke(null, slot);
        return Boolean.TRUE.equals(v);
    }

    private static String channelIdForSlot(Context ctx, int slot)
            throws Exception {
        JSONObject obj = profileSlot(ctx, slot);
        if (obj == null) return "";
        Class<?> ids = Class.forName(
                "app.control.launcher.RelayIds");
        Object wire = ids.getMethod("wireNumber", int.class,
                String.class).invoke(null, slot,
                obj.optString("wireId", ""));
        Object id = ids.getMethod("walkieChannelId", int.class,
                boolean.class, String.class).invoke(null,
                ((Number) wire).intValue(), isPrivate(obj),
                obj.optString("key", ""));
        return str(id);
    }
}
