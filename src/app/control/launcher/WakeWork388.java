package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;

/**
 * 3.388 wake-work policy: FCM high-
 * priority data-only wakes (messaging /
 * walkie / sms / calls; call offers ride
 * the relay "walkie" category) fetch
 * over the signed API -- the wake itself
 * carries no content, only a category.
 *
 * Expedited quota / abuse ceilings:
 * Android expedited-work quota depends
 * on standby bucket and is easily
 * exhausted by chatty wakes, so locally:
 * same-category wakes coalesce inside
 * 10s, expedited budget 6/hour/category
 * (calls 12/hour -- ring timeout is
 * 60s), global wake cap 30/hour. Over
 * budget = non-expedited fallback: the
 * fetch still happens on the periodic
 * road (WakeService heartbeat 60s
 * screen-on / 240s screen-off +
 * SubscriptionService loop + gateway
 * slow poll), never dropped silently,
 * state says which road ran.
 *
 * Honest seam: no androidx.work
 * (WorkManager) SDK in libs/ in this
 * build, so no Worker can be declared/
 * compiled and expedited WorkManager
 * work cannot actually be enqueued;
 * the quota/coalescing policy above is
 * real and enforced here, execution is
 * the existing foreground-service roads
 * (which FCM high-priority wakes are
 * allowed to start), and periodic
 * fallback is the heartbeat/poll loop.
 * Adding work-runtime + a Worker class
 * that calls execute() is the remaining
 * step; enqueue must use
 * OutOfQuotaPolicy
 * .RUN_AS_NON_EXPEDITED_WORK_REQUEST so
 * quota exhaustion degrades to
 * non-expedited instead of dropping.
 * Marker wake-work-3.388.
 */
public final class WakeWork388 {

    public static final String MARKER =
            "wake-work-3.388";
    private static final String PREFS =
            "wake_work_388";
    private static final long COALESCE_MS =
            10000;
    private static final int EXPEDITED_PER_HOUR =
            6;
    private static final int CALLS_PER_HOUR =
            12;
    private static final int GLOBAL_PER_HOUR =
            30;
    private static volatile String state =
            "not requested yet";
    private static volatile long
            lastPeriodicMs;

    private WakeWork388() {
    }

    public static String statusLine(
            Context ctx) {
        return state + (workManagerPresent()
                ? " · WorkManager present"
                : " · no WorkManager SDK in "
                        + "this build (FGS + "
                        + "periodic heartbeat/"
                        + "poll fallback)");
    }

    private static boolean
            workManagerPresent() {
        try {
            Class.forName("androidx.work"
                    + ".WorkManager");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Periodic fallback road: existing
     *  heartbeat/poll loops. Bounded;
     *  called from the gateway poll loop
     *  via FcmWake388.ensure cadence. */
    public static void ensurePeriodic(
            Context ctx) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        long now = System.currentTimeMillis();
        if (now - lastPeriodicMs < 60000) {
            return;
        }
        lastPeriodicMs = now;
        try {
            WakeService.reconcile(app);
            SubscriptionService.reconcile(app);
        } catch (Throwable t) {
        }
    }

    private static synchronized boolean
            recordAndCheck(Context app,
                    String category,
                    boolean expeditedWanted,
                    boolean[] expeditedOut) {
        try {
            SharedPreferences prefs = app
                    .getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE);
            long now =
                    System.currentTimeMillis();
            JSONArray keep = new JSONArray();
            int global = 0;
            int catExpedited = 0;
            long lastCat = 0;
            JSONArray a = new JSONArray(
                    prefs.getString("wakes",
                            "[]"));
            for (int i = 0; i < a.length();
                    i++) {
                org.json.JSONObject o = a
                        .optJSONObject(i);
                if (o == null) continue;
                long t = o.optLong("t", 0);
                if (now - t >= 60L * 60
                        * 1000) {
                    continue;
                }
                keep.put(o);
                global++;
                if (category.equals(o
                        .optString("c"))) {
                    if (o.optBoolean("e")) {
                        catExpedited++;
                    }
                    lastCat = Math.max(
                            lastCat, t);
                }
            }
            if (now - lastCat < COALESCE_MS
                    && lastCat > 0) {
                prefs.edit().putString("wakes",
                        keep.toString())
                        .apply();
                return false; // coalesced
            }
            int cap = "calls".equals(category)
                    ? CALLS_PER_HOUR
                    : EXPEDITED_PER_HOUR;
            boolean expedited =
                    expeditedWanted
                            && catExpedited < cap
                            && global
                                    < GLOBAL_PER_HOUR;
            expeditedOut[0] = expedited;
            org.json.JSONObject entry =
                    new org.json.JSONObject();
            entry.put("t", now);
            entry.put("c", category);
            entry.put("e", expedited);
            keep.put(entry);
            prefs.edit().putString("wakes",
                    keep.toString()).apply();
            return true;
        } catch (Throwable t) {
            expeditedOut[0] = false;
            return true;
        }
    }

    /** Request wake fetch for a category.
     *  Expedited when within quota, else
     *  non-expedited periodic fallback. */
    public static void request(Context ctx,
            String category) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        String cat = category == null
                ? "" : category.trim()
                        .toLowerCase(
                                java.util.Locale.US);
        if (cat.isEmpty()) cat = "messaging";
        boolean[] expedited =
                new boolean[1];
        if (!recordAndCheck(app, cat, true,
                expedited)) {
            state = cat + " wake coalesced "
                    + "(<10s since last)";
            return;
        }
        if (expedited[0]) {
            state = cat + " wake expedited "
                    + "(within quota)";
            execute(app, cat);
        } else {
            // Quota/abuse ceiling hit:
            // non-expedited fallback, fetch
            // rides periodic heartbeat/poll.
            state = cat + " wake over "
                    + "expedited quota -> "
                    + "non-expedited periodic "
                    + "fallback";
            ensurePeriodic(app);
            StartupGuard.breadcrumb(app,
                    MARKER + " " + state);
        }
    }

    /** The actual fetch per category.
     *  Also the entry a future WorkManager
     *  Worker must call. No content is
     *  read from the wake itself. */
    public static void execute(Context app,
            String cat) {
        StartupGuard.breadcrumb(app, MARKER
                + " execute " + cat);
        try {
            SubscriptionService.kick(app);
        } catch (Throwable t) {
        }
        if ("calls".equals(cat)
                || "walkie".equals(cat)) {
            // Incoming-call road: fetch call
            // signals now; an offer rings via
            // Telecom/full-screen exactly as
            // the poll road does. Answering
            // stays in CallActivity/Telecom.
            WakeService.wakeCheckCalls(app);
        }
        if ("sms".equals(cat)
                || "messaging".equals(cat)) {
            SmsGateway386.pollNowForce(app);
        }
    }
}
