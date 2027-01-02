package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;

/**
 * 3.388 FCM data-only wake for messaging
 * + walkie (+ sms): wake messages carry
 * exactly {type:wake, category, ts} --
 * no notification payload, no title/
 * body/sender/content. The phone then
 * fetches over the signed relay API and
 * decides what to show. Token registry:
 * POST /v1/push/tokens {token, platform:
 * android, categories:[messaging,walkie,
 * sms]}; GET /v1/push/status reports
 * whether the relay has FCM credentials
 * configured. Fallback is poll +
 * WebRTC datachannel notify; wake is a
 * latency hint, never delivery (FCM
 * high-priority data is quota'd, Doze-
 * deferred, dead after force-stop).
 *
 * BLOCKER (exact, checked in this tree):
 * no google-services.json, no
 * google_app_id / gcm_defaultSenderId
 * resources, and no Firebase Messaging
 * SDK in libs/ -- so no FCM token can
 * exist and no FirebaseMessagingService
 * can be declared/compiled. This class
 * therefore detects that honestly,
 * reports it in status, and keeps poll/
 * WebRTC as the live roads. When a
 * google-services.json + firebase-
 * messaging SDK are added to the build
 * (and the relay env gets FCM service-
 * account credentials), the reflection
 * road below fetches the token and
 * registers it with no further client
 * change except declaring the messaging
 * service in the manifest, whose
 * onMessageReceived must call
 * onDataWake(category) and
 * onNewToken must call ensure().
 * Marker fcm-wake-3.388.
 */
public final class FcmWake388 {

    public static final String MARKER =
            "fcm-wake-3.388";
    public static final String BLOCKER =
            "unavailable: no "
                    + "google-services.json / "
                    + "google_app_id in this "
                    + "build and no Firebase "
                    + "Messaging SDK in libs; "
                    + "poll + WebRTC notify "
                    + "are the live wake roads";
    private static final String PREFS =
            "fcm_wake_388";
    private static volatile String state =
            "not checked";
    private static volatile long lastCheckMs;
    private static volatile String
            lastCategory = "";
    private static volatile long lastWakeMs;

    private FcmWake388() {
    }

    public static String statusLine(
            Context ctx) {
        return state
                + (lastWakeMs > 0
                        ? " · last wake "
                                + lastCategory
                        : "");
    }

    private static boolean hasConfig(
            Context ctx) {
        try {
            int id = ctx.getResources()
                    .getIdentifier(
                            "google_app_id",
                            "string",
                            ctx.getPackageName());
            if (id == 0) return false;
            String v = ctx.getResources()
                    .getString(id);
            return v != null && !v.isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean hasSdk() {
        try {
            Class.forName("com.google.firebase"
                    + ".messaging"
                    + ".FirebaseMessaging");
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Bounded check/registration, called
     *  from the gateway poll loop; daily
     *  re-register when configured, cheap
     *  no-op (status only) while blocked. */
    public static void ensure(Context ctx) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        long now = System.currentTimeMillis();
        if (now - lastCheckMs < 60000) {
            return;
        }
        lastCheckMs = now;
        // Periodic fallback stays warm
        // whether or not FCM is available.
        WakeWork388.ensurePeriodic(app);
        if (!hasConfig(app) || !hasSdk()) {
            state = BLOCKER;
            return;
        }
        SharedPreferences prefs = app
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        if (now - prefs.getLong(
                "registered_at", 0)
                < 24L * 60 * 60 * 1000
                && prefs.getBoolean(
                        "registered", false)) {
            state = "registered with relay "
                    + "(data-only wake)";
            return;
        }
        new Thread(() -> register(app),
                "fcm-wake-register").start();
    }

    private static void register(
            Context app) {
        try {
            // Reflection road: only reachable
            // in a build that bundles the
            // Firebase Messaging SDK +
            // google-services config.
            Class<?> fm = Class.forName(
                    "com.google.firebase"
                            + ".messaging"
                            + ".FirebaseMessaging");
            Object instance = fm
                    .getMethod("getInstance")
                    .invoke(null);
            Object task = fm
                    .getMethod("getToken")
                    .invoke(instance);
            Class<?> listener = Class.forName(
                    "com.google.android.gms"
                            + ".tasks"
                            + ".OnCompleteListener");
            Object proxy = Proxy
                    .newProxyInstance(
                            FcmWake388.class
                                    .getClassLoader(),
                            new Class<?>[] {
                                    listener },
                            (p, method, args) -> {
                                if ("onComplete"
                                        .equals(method
                                                .getName())
                                        && args != null
                                        && args.length
                                                > 0) {
                                    onToken(app,
                                            args[0]);
                                }
                                return null;
                            });
            task.getClass()
                    .getMethod(
                            "addOnCompleteListener",
                            listener)
                    .invoke(task, proxy);
            state = "fetching FCM token";
        } catch (Throwable t) {
            state = BLOCKER + " (" + t + ")";
            StartupGuard.breadcrumb(app,
                    MARKER + " " + state);
        }
    }

    private static void onToken(Context app,
            Object task) {
        new Thread(() -> {
            try {
                Method isSuccessful = task
                        .getClass()
                        .getMethod(
                                "isSuccessful");
                if (!Boolean.TRUE.equals(
                        isSuccessful
                                .invoke(task))) {
                    state = "FCM token fetch "
                            + "failed; poll + "
                            + "WebRTC fallback";
                    return;
                }
                String token = String.valueOf(
                        task.getClass()
                                .getMethod(
                                        "getResult")
                                .invoke(task));
                if (token.isEmpty()
                        || "null".equals(token)) {
                    state = "FCM token empty; "
                            + "poll + WebRTC "
                            + "fallback";
                    return;
                }
                RelayCore core =
                        RelayClient.core(app);
                core.register();
                Map<String, Object> r = core
                        .pushTokenRegister(token);
                boolean configured = RelayJson
                        .bool(r, "configured");
                app.getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean("registered",
                                true)
                        .putLong("registered_at",
                                System
                                        .currentTimeMillis())
                        .apply();
                state = configured
                        ? "registered with relay "
                                + "(data-only wake: "
                                + "messaging, "
                                + "walkie, sms)"
                        : "token registered; "
                                + "relay FCM "
                                + "credentials not "
                                + "configured "
                                + "(configured:false)"
                                + " -- poll + "
                                + "WebRTC fallback";
                StartupGuard.breadcrumb(app,
                        MARKER + " " + state);
            } catch (Throwable t) {
                state = "token registry failed: "
                        + t.getMessage()
                        + "; poll + WebRTC "
                        + "fallback";
                StartupGuard.breadcrumb(app,
                        MARKER + " " + state);
            }
        }, "fcm-wake-token").start();
    }

    /** Data-only wake entry point for the
     *  (future) FirebaseMessagingService:
     *  category only, any content fields
     *  are ignored by design. Fetches via
     *  the signed API roads. */
    public static void onDataWake(
            Context ctx, String category) {
        final Context app = ctx == null
                ? null
                : ctx.getApplicationContext();
        if (app == null) return;
        String cat = category == null
                ? "" : category.trim()
                        .toLowerCase(
                                java.util.Locale.US);
        lastCategory = cat;
        lastWakeMs =
                System.currentTimeMillis();
        StartupGuard.breadcrumb(app, MARKER
                + " data wake " + cat
                + " -> fetch");
        // High-priority data-only wake ->
        // expedited-work policy (quota /
        // coalescing / non-expedited +
        // periodic fallback inside).
        // Categories: messaging, walkie
        // (call offers ride walkie; a
        // "calls" wake is also accepted),
        // sms. Nothing content-bearing is
        // read from the wake itself.
        WakeWork388.request(app, cat);
    }
}
