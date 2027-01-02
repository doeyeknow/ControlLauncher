/* M1 provenance: exact-patch-java. Verbatim from patches/src/MessageRingActivity.java. Baseline 3.294/499. */
package app.control.launcher;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Telephony;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * MessageRingActivity: black screen, white text.
 *
 * 3.193 (Tim): a FOLDER per conversation around
 * the ring. On the folder itself: an icon of
 * where the message is from (originating app's
 * real icon, else origin glyph), a label with the
 * person's name (contact lookup when READ_CONTACTS
 * is granted) or phone number, and a badge count
 * of how many messages are in that folder. All
 * information is portrayed by the folder itself,
 * NO text outside the folder; "Open all messages"
 * is a folder in the ring too (badge = total),
 * opening the Finder Messages pane. Sources:
 * SMS/MMS providers + notification feed (all apps,
 * 3.263) + Control-number relay store (sms5/MMS/
 * SIP, 3.264) + BYO number store (3.264).
 *
 * Pressure is the 50% midpoint model (3.193):
 * opening pressure = 50% point of the calibrated
 * range (face = opening - halfRange, ground =
 * opening + halfRange), reset on EVERY menu
 * change (ring open, conversation enter/leave).
 * In the folder ring (Tim, 3.200) the selected
 * conversation opens only at the top 80-100%
 * sustained, and the ring goes back only at
 * 24-0% (below 24%) sustained. Inside a folder
 * the conversation starts at 50% on the most
 * recent message; pulling closer text gets bigger
 * until it zooms past and shows the reply
 * keyboard (hidden reply box, only white typed
 * text, Send centred above keyboard); moving
 * away goes through past messages, oldest at the
 * ground end, one step beyond leaves the folder.
 * Smooth in/out: strong smoothing, hysteresis,
 * cooldown, stillness freeze, continuous zoom
 * preview, one depth action per crossing with
 * rearm at the midpoint. Tap/drag/tilt also work.
 * Back returns to the ring, then finishes.
 *
 * Honest ceilings:
 * - MMS is one combined folder (provider rows have
 *   no per-thread address here); RCS/group/media
 *   beyond SMS/MMS/notification feed do not show.
 * - Contact name only when READ_CONTACTS already
 *   granted; otherwise label is the phone number.
 *   Source icon is the default-SMS app for SMS/MMS
 *   and the posting app for notifications; if the
 *   package icon is unavailable an origin glyph
 *   is drawn on the folder instead.
 * - Badge counts messages loaded here (capped
 *   MAX_ROWS / MAX_CONVERSATIONS), not a provider
 *   unread count.
 * - Pressure senses height only (~0.12 hPa/m).
 *   No pressure sensor = touch/tilt only; reply
 *   keyboard then needs the tap road.
 * - Load is capped so a huge mailbox cannot OOM.
 */
public final class MessageRingActivity extends Activity
        implements SensorEventListener {

    /**
     * Ring Messages entry (3.179, routed everywhere
     * 3.190): pref message_ring_3d default ON opens the
     * conversation ring; explicit OFF keeps the legacy
     * Finder folders as fallback. All Messages entry
     * points funnel here via MessagesActivity.openFloating
     * smali hooks (3.190) — previously only the main ring
     * leaf did, so pager/overlay/search/notification
     * paths still landed in Finder (Tim).
     */
    public static void open(android.content.Context c) {
        open(c, null);
    }

    /** 3.348: explicit ring view (Messages view
     *  settings) — ring even if legacy ring pref off. */
    public static void openForced348(
            android.content.Context c,
            android.content.Intent extras) {
        openInternal348(c, extras, true);
    }

    public static void open(android.content.Context c,
            android.content.Intent extras) {
        openInternal348(c, extras, false);
    }

    private static void openInternal348(
            android.content.Context c,
            android.content.Intent extras,
            boolean forceRing) {
        try {
            boolean on = forceRing || c.getSharedPreferences(
                    "control_prefs", 0).getBoolean(
                    "message_ring_3d", true);
            StartupGuard.breadcrumb(c,
                    "messages-route-3.190 ring=" + on);
            if (on) {
                // 3.283 (Tim: messages ring built
                // into the main ring, not a separate
                // process/activity): when the main
                // ring host (MainActivity) asks, the
                // messages ring is embedded as a
                // state inside that same window --
                // no activity launch, same task,
                // shared 1.5s baseline timing, back
                // returns to the main ring in place.
                // Overlay/service/notification entry
                // keeps the shim activity below (an
                // overlay window cannot reliably host
                // the reply IME keyboard).
                if (c instanceof android.app.Activity
                        && shouldEmbedInMainRing(
                                c.getClass().getName())
                        && embedInMainRing(
                                (android.app.Activity) c,
                                extras)) {
                    return;
                }
                android.content.Intent i =
                        new android.content.Intent(c,
                                MessageRingActivity.class);
                if (extras != null) {
                    try { i.putExtras(extras); }
                    catch (Throwable ignored) {}
                    try {
                        if (extras.getData() != null)
                            i.setData(extras.getData());
                    } catch (Throwable ignored) {}
                }
                if (!(c instanceof android.app.Activity))
                    i.addFlags(android.content.Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i); return;
            }
        } catch (Throwable ignored) {}
        openFinder(c, extras);
    }

    /** Legacy Finder folders fallback (explicit opt-out). */
    public static void openFinder(
            android.content.Context c,
            android.content.Intent extras) {
        try {
            Class<?> finder = Class.forName(
                    "app.control.launcher"
                            + ".FinderMessagesActivity");
            android.content.Intent i =
                    (android.content.Intent) finder
                            .getMethod("intent",
                                    android.content.Context.class)
                            .invoke(null, c);
            if (extras != null) {
                try { i.putExtras(extras); }
                catch (Throwable ignored) {}
            }
            Class.forName("app.control.launcher"
                    + ".InstalledApps")
                    .getMethod("startFloatingWindow",
                            android.content.Context.class,
                            android.content.Intent.class)
                    .invoke(null, c, i);
        } catch (Throwable ignored) {}
    }

    /** Search/notification thread entry -> ring thread. */
    public static void openThread(
            android.content.Context c, String name,
            String address, String source) {
        android.content.Intent extras =
                new android.content.Intent();
        extras.putExtra("openThreadName",
                name == null ? "" : name);
        extras.putExtra("openThreadAddress",
                address == null ? "" : address);
        extras.putExtra("openThreadSource",
                source == null ? "" : source);
        open(c, extras);
    }

    /** Marker: messages-in-main-ring-3.283 */
    public static String inMainRingMarker() {
        return "messages-in-main-ring-3.283";
    }

    /** Pure: only the main ring host activity
     *  embeds the messages ring in-window. */
    public static boolean shouldEmbedInMainRing(
            String hostClassName) {
        return "app.control.launcher.MainActivity"
                .equals(hostClassName);
    }

    // ---- 3.283 embedded-in-main-ring state ----
    // This instance is NOT a launched activity when
    // embedded: it wraps the host MainActivity as
    // its base context, its frame is a full-screen
    // child of the host decor (same window/task),
    // and Activity calls that need a real window
    // (finish/startActivity/permissions/dialogs)
    // delegate to the host. The manifest activity
    // remains only as a shim for overlay/service/
    // notification entry. Main ring is closed while
    // messages show, so exactly one sensor set is
    // registered at a time; baseline timing is the
    // shared RingZoom.baselineDelayMs() = 1500ms,
    // messages baseline value 0.
    private boolean embedded;
    // 3.374 (Tim): stack view messages appear
    // in the ring activity, transparent, no
    // background/window chrome. Marker:
    // messages-stack-ring-nobg-3.374
    public static final String EXTRA_STACK_374 =
            "stackInRing374";
    public static final String MARKER_374 =
            "messages-stack-ring-nobg-3.374";
    private boolean stackMode374;
    private MessagesPage stackPage374;
    private String[] pendingCompose374;
    private android.app.Activity hostActivity;
    private android.content.Intent embeddedIntent;
    private android.view.ViewGroup embeddedFrame;
    private android.app.Application
            .ActivityLifecycleCallbacks lifecycleCb;
    private static MessageRingActivity
            embeddedInstance;

    private android.content.Context dialogContext() {
        return embedded && hostActivity != null
                ? hostActivity : this;
    }

    /** Embed the messages ring inside the main
     *  ring host window. True when embedded. */
    private static boolean embedInMainRing(
            android.app.Activity host,
            android.content.Intent extras) {
        MessageRingActivity m = null;
        try {
            // 3.286: embedded into a dead/
            // recreated host is not embedded.
            if (embeddedInstance != null
                    && embeddedInstance.hostActivity
                            != host) {
                embeddedInstance.closeEmbedded();
            }
            if (embeddedInstance != null
                    && embeddedInstance.embeddedFrame
                            != null
                    && embeddedInstance.embeddedFrame
                            .getParent() != null) {
                // Already built into this ring:
                // refresh focus intent, no relaunch.
                if (extras != null) {
                    embeddedInstance.embeddedIntent =
                            extras;
                }
                embeddedInstance.embeddedFrame
                        .bringToFront();
                embeddedInstance.embeddedFrame
                        .requestFocus();
                // 3.286: reopen with a thread
                // focus intent must refresh, not
                // show the previous folder/thread.
                embeddedInstance.loadConversations();
                return true;
            }
            m = new MessageRingActivity();
            m.attachBaseContext(host);
            m.embedded = true;
            m.hostActivity = host;
            m.embeddedIntent = extras == null
                    ? new android.content.Intent()
                    : extras;
            android.view.ViewGroup frame =
                    m.buildFrame();
            m.embeddedFrame = frame;
            frame.setFocusable(true);
            frame.setFocusableInTouchMode(true);
            // Reply bar rides above the IME: the
            // host window is edge-to-edge, so pad
            // the frame by the keyboard inset
            // (adjustResize alone no longer shrinks
            // a decor child).
            if (Build.VERSION.SDK_INT >= 30) {
                frame.setOnApplyWindowInsetsListener(
                        (v, insets) -> {
                            int ime = insets.getInsets(
                                    android.view
                                    .WindowInsets.Type
                                    .ime()).bottom;
                            v.setPadding(0, 0, 0, ime);
                            return insets;
                        });
            }
            android.view.ViewGroup decor =
                    (android.view.ViewGroup) host
                            .getWindow().getDecorView();
            decor.addView(frame,
                    new android.widget.FrameLayout
                            .LayoutParams(-1, -1));
            embeddedInstance = m;
            m.registerHostLifecycle();
            StartupGuard.breadcrumb(host,
                    "messages-in-main-ring-3.283"
                            + " embedded");
            m.loadConversations();
            m.onEmbeddedResume();
            frame.requestFocus();
            return true;
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(host,
                        "messages-in-main-ring-3.283"
                                + " embed failed " + t);
            } catch (Throwable ignored) {}
            // 3.286: transactional cleanup -- a
            // failure after decor.addView used
            // to orphan frame+callback+sensors
            // with no close road.
            if (m != null) {
                try { m.closeEmbedded(); }
                catch (Throwable ignored) {}
            }
            if (embeddedInstance == m) {
                embeddedInstance = null;
            }
            return false;
        }
    }

    /** 3.374: open stack view in the ring
     *  activity. Main ring host embeds it in
     *  that window (ring shows through, no
     *  floating window chrome); other entry
     *  uses this activity as shim with a
     *  transparent window/no background. */
    public static void openStack374(
            android.content.Context c,
            android.content.Intent extras) {
        try {
            StartupGuard.breadcrumb(c,
                    MARKER_374 + " open");
            // 3.375 (Tim: 3.374 missed his road):
            // overlay ring / service contexts are
            // not MainActivity, so they fell to the
            // shim. Embed in the live ring host
            // whenever it exists, any road.
            android.app.Activity host375 =
                    c instanceof android.app.Activity
                            && shouldEmbedInMainRing(
                                    c.getClass()
                                            .getName())
                            ? (android.app.Activity) c
                            : MainActivity
                                    .liveActivity();
            if (host375 != null
                    && !host375.isFinishing()
                    && embedStackInMainRing374(
                            host375, extras)) {
                return;
            }
            android.content.Intent i =
                    new android.content.Intent(c,
                            MessageRingActivity.class);
            if (extras != null) {
                try { i.putExtras(extras); }
                catch (Throwable ignored) {}
                try {
                    if (extras.getData() != null)
                        i.setData(extras.getData());
                } catch (Throwable ignored) {}
            }
            i.putExtra(EXTRA_STACK_374, true);
            if (!(c instanceof android.app.Activity))
                i.addFlags(android.content.Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(c,
                        MARKER_374 + " failed " + t);
            } catch (Throwable ignored) {}
        }
    }

    private static boolean
            embedStackInMainRing374(
            android.app.Activity host,
            android.content.Intent extras) {
        MessageRingActivity m = null;
        try {
            if (embeddedInstance != null
                    && (embeddedInstance.hostActivity
                            != host
                        || !embeddedInstance
                                .stackMode374)) {
                embeddedInstance.closeEmbedded();
            }
            if (embeddedInstance != null
                    && embeddedInstance.embeddedFrame
                            != null
                    && embeddedInstance.embeddedFrame
                            .getParent() != null) {
                if (extras != null) {
                    embeddedInstance.embeddedIntent =
                            extras;
                    embeddedInstance
                            .pendingCompose374 =
                            MessagesActivity
                                    .parseCompose(
                                            extras);
                }
                embeddedInstance.embeddedFrame
                        .bringToFront();
                embeddedInstance.embeddedFrame
                        .requestFocus();
                embeddedInstance.onEmbeddedResume();
                return true;
            }
            m = new MessageRingActivity();
            m.attachBaseContext(host);
            m.embedded = true;
            m.stackMode374 = true;
            m.hostActivity = host;
            m.embeddedIntent = extras == null
                    ? new android.content.Intent()
                    : extras;
            m.pendingCompose374 =
                    MessagesActivity.parseCompose(
                            extras);
            android.view.ViewGroup frame =
                    m.buildStackFrame374(host);
            m.embeddedFrame = frame;
            frame.setFocusable(true);
            frame.setFocusableInTouchMode(true);
            if (Build.VERSION.SDK_INT >= 30) {
                frame.setOnApplyWindowInsetsListener(
                        (v, insets) -> {
                            int ime = insets.getInsets(
                                    android.view
                                    .WindowInsets.Type
                                    .ime()).bottom;
                            v.setPadding(0, 0, 0, ime);
                            return insets;
                        });
            }
            android.view.ViewGroup decor =
                    (android.view.ViewGroup) host
                            .getWindow().getDecorView();
            decor.addView(frame,
                    new android.widget.FrameLayout
                            .LayoutParams(-1, -1));
            embeddedInstance = m;
            m.registerHostLifecycle();
            StartupGuard.breadcrumb(host,
                    MARKER_374 + " embedded");
            m.onEmbeddedResume();
            frame.requestFocus();
            return true;
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(host,
                        MARKER_374
                                + " embed failed " + t);
            } catch (Throwable ignored) {}
            if (m != null) {
                try { m.closeEmbedded(); }
                catch (Throwable ignored) {}
            }
            if (embeddedInstance == m) {
                embeddedInstance = null;
            }
            return false;
        }
    }

    /** Stack frame: transparent, no panel/
     *  background. Compose/sort/reply are
     *  MessagesPage's own (top bar + opened
     *  folder reply), touch reset inside it. */
    private android.view.ViewGroup
            buildStackFrame374(
            android.content.Context ctx) {
        MessagesFrame frame =
                new MessagesFrame(ctx);
        frame.setBackgroundColor(Color.BLACK); // 3.375 Tim: stack ring solid black
        stackPage374 = new MessagesPage(ctx);
        stackPage374.setTransparentBackground(false); // 3.375 solid black
        stackPage374.setCloseListener(
                () -> exitStack374("swipe-close"));
        frame.addView(stackPage374,
                new android.widget.FrameLayout
                        .LayoutParams(-1, -1));
        return frame;
    }

    private void exitStack374(String how) {
        StartupGuard.breadcrumb(
                dialogContext(),
                MARKER_374 + " exit " + how);
        exitToMainRing("stack-" + how);
    }

    // 3.374 stack tilt + pressure: tilt
    // up/down moves stack, neutral snaps;
    // pressure step within 1s raise selects
    // front, lower backs (folder -> stack ->
    // ring Messages selected). Touch pauses
    // both and recalibrates on release.
    private SensorManager stackSensorMgr374;
    private SensorEventListener stackListener374;
    private float stackBasePitch374 = Float.NaN;
    private float stackSmoothPitch374 = Float.NaN;
    private long stackPitchFirstMs374 = -1;
    private long stackLastTiltMs374 = -1;
    private boolean stackTiltMoving374;
    private final java.util.ArrayDeque<float[]>
            stackPressWin374 =
            new java.util.ArrayDeque<>();
    private final float[] stackPressMed374 =
            new float[3];
    private int stackPressMedN374;
    private long stackPressCoolUntil374;

    private void startStackSensors374(
            android.content.Context ctx) {
        try {
            stopStackSensors374();
            stackBasePitch374 = Float.NaN;
            stackSmoothPitch374 = Float.NaN;
            stackPitchFirstMs374 = -1;
            stackLastTiltMs374 = -1;
            stackTiltMoving374 = false;
            stackPressWin374.clear();
            stackPressMedN374 = 0;
            stackSensorMgr374 = (SensorManager)
                    ctx.getSystemService(
                            SENSOR_SERVICE);
            if (stackSensorMgr374 == null) return;
            stackListener374 =
                    new SensorEventListener() {
                @Override public void
                        onSensorChanged(
                        SensorEvent e) {
                    onStackSensor374(e);
                }
                @Override public void
                        onAccuracyChanged(
                        Sensor sensor, int acc) {}
            };
            Sensor accel = stackSensorMgr374
                    .getDefaultSensor(
                            Sensor.TYPE_ACCELEROMETER);
            if (accel != null) {
                stackSensorMgr374.registerListener(
                        stackListener374, accel,
                        SensorManager
                                .SENSOR_DELAY_GAME);
            }
            Sensor press = stackSensorMgr374
                    .getDefaultSensor(
                            Sensor.TYPE_PRESSURE);
            if (press != null) {
                PressureResolution.registerFastest(
                        stackSensorMgr374,
                        stackListener374, press);
            }
        } catch (Throwable ignored) {
        }
    }

    private void stopStackSensors374() {
        try {
            if (stackSensorMgr374 != null
                    && stackListener374 != null) {
                stackSensorMgr374
                        .unregisterListener(
                                stackListener374);
            }
        } catch (Throwable ignored) {
        }
        stackListener374 = null;
        stackSensorMgr374 = null;
    }

    private void onStackSensor374(
            SensorEvent e) {
        try {
            if (!stackMode374
                    || stackPage374 == null
                    || e == null
                    || e.values == null) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            if (stackPage374.touchDown374()) {
                stackBasePitch374 = Float.NaN;
                stackPitchFirstMs374 = -1;
                stackPressWin374.clear();
                return;
            }
            int type = e.sensor.getType();
            if (type == Sensor.TYPE_ACCELEROMETER
                    && e.values.length >= 3) {
                float pitch = pitchDeg(e.values[0],
                        e.values[1], e.values[2]);
                long dtMs = stackLastTiltMs374 < 0
                        ? 16L
                        : Math.max(1L, Math.min(100L,
                                now
                                        - stackLastTiltMs374));
                stackLastTiltMs374 = now;
                float ema = RingZoom.smoothFactor(
                        dtMs, 90f);
                stackSmoothPitch374 =
                        Float.isNaN(
                                stackSmoothPitch374)
                                ? pitch
                                : stackSmoothPitch374
                                        + (pitch
                                                - stackSmoothPitch374)
                                                * ema;
                if (stackPitchFirstMs374 < 0) {
                    stackPitchFirstMs374 = now;
                    stackBasePitch374 =
                            stackSmoothPitch374;
                    return;
                }
                if (now - stackPitchFirstMs374
                        < 300L) {
                    stackBasePitch374 +=
                            (stackSmoothPitch374
                                    - stackBasePitch374)
                                    * 0.2f;
                    return;
                }
                float v = tiltVelocity(
                        stackSmoothPitch374
                                - stackBasePitch374);
                if (v != 0f) {
                    stackTiltMoving374 = true;
                    stackPage374.tiltStack374(
                            -v * dtMs / 1000.0, false); // 3.375 Tim: tilt direction flipped
                } else if (stackTiltMoving374) {
                    stackTiltMoving374 = false;
                    stackPage374.tiltStack374(
                            0, true);
                }
            } else if (type == Sensor.TYPE_PRESSURE
                    && e.values.length > 0) {
                float hpa = e.values[0];
                if (!Float.isFinite(hpa)
                        || hpa < 300f
                        || hpa > 1200f) {
                    return;
                }
                // median-of-3 raw decision
                stackPressMed374[stackPressMedN374
                        % 3] = hpa;
                stackPressMedN374++;
                if (stackPressMedN374 < 3) return;
                float a = stackPressMed374[0];
                float b = stackPressMed374[1];
                float c = stackPressMed374[2];
                float med = Math.max(
                        Math.min(a, b),
                        Math.min(Math.max(a, b), c));
                stackPressWin374.addLast(
                        new float[]{now, med});
                while (!stackPressWin374.isEmpty()
                        && now - stackPressWin374
                                .peekFirst()[0]
                                > 1000L) {
                    stackPressWin374.pollFirst();
                }
                if (now < stackPressCoolUntil374
                        || stackPressWin374.size()
                                < 2) {
                    return;
                }
                float oldest = stackPressWin374
                        .peekFirst()[1];
                // raise: hPa drops (delta > 0)
                float delta = oldest - med;
                float step = RingZoom.stepHpa367(
                        dialogContext());
                if (delta >= step) {
                    stackPressWin374.clear();
                    stackPressCoolUntil374 =
                            now + 800L;
                    if (!stackPage374
                            .stackFolderOpen374()) {
                        stackPage374
                                .openFrontStack374();
                    }
                } else if (delta <= -step) {
                    stackPressWin374.clear();
                    stackPressCoolUntil374 =
                            now + 800L;
                    if (stackPage374
                            .stackFolderOpen374()) {
                        stackPage374.onBackPressed();
                    } else {
                        exitStack374(
                                "pressure-lower");
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void registerHostLifecycle() {
        try {
            final android.app.Activity host =
                    hostActivity;
            lifecycleCb = new android.app.Application
                    .ActivityLifecycleCallbacks() {
                @Override public void
                        onActivityResumed(
                        android.app.Activity a) {
                    if (a == host && embedded) {
                        onEmbeddedResume();
                    }
                }
                @Override public void
                        onActivityPaused(
                        android.app.Activity a) {
                    if (a == host && embedded) {
                        onEmbeddedPause();
                    }
                }
                @Override public void
                        onActivityDestroyed(
                        android.app.Activity a) {
                    if (a == host) {
                        closeEmbedded();
                    }
                }
                @Override public void
                        onActivityCreated(
                        android.app.Activity a,
                        Bundle b) {}
                @Override public void
                        onActivityStarted(
                        android.app.Activity a) {}
                @Override public void
                        onActivityStopped(
                        android.app.Activity a) {}
                @Override public void
                        onActivitySaveInstanceState(
                        android.app.Activity a,
                        Bundle b) {}
            };
            host.getApplication()
                    .registerActivityLifecycleCallbacks(
                            lifecycleCb);
        } catch (Throwable ignored) {
        }
    }

    private android.view.View immersiveView286() {
        // 3.286: embedded view's context is the
        // unattached activity instance (no
        // window) -- immersive restore was dead
        // and bars stayed hidden after exit.
        try {
            if (hostActivity != null
                    && hostActivity.getWindow()
                            != null) {
                return hostActivity.getWindow()
                        .getDecorView();
            }
        } catch (Throwable ignored) {
        }
        return view;
    }

    private void onEmbeddedResume() {
        try {
            if (stackMode374) {
                RingZoom.setImmersive(
                        immersiveView286(), true);
                startStackSensors374(
                        dialogContext());
                if (stackPage374 != null) {
                    stackPage374.onPageShown();
                    if (pendingCompose374 != null) {
                        String[] pc =
                                pendingCompose374;
                        pendingCompose374 = null;
                        stackPage374.openCompose(
                                pc[0], pc[1], pc[2]);
                    }
                }
                return;
            }
            if (loaded && conversations.isEmpty()) {
                loaded = false;
                loadConversations();
            }
            RingZoom.setImmersive(
                    immersiveView286(), true);
            startSensors();
            startAnimationLoop();
        } catch (Throwable ignored) {
        }
    }

    private void onEmbeddedPause() {
        try {
            if (stackMode374) {
                stopStackSensors374();
                if (stackPage374 != null) {
                    stackPage374.onPageHidden();
                }
            }
            RingZoom.setImmersive(
                    immersiveView286(), false);
            stopSensors();
            animating = false;
        } catch (Throwable ignored) {
        }
    }

    /** Remove the embedded messages state from
     *  the host window; main ring reopens via
     *  exitToMainRing's proven intent road. */
    /** 3.283 Home button: close embedded
     *  messages-in-main-ring if showing, so Home
     *  lands on the home scene. No-op otherwise. */
    public static boolean isEmbeddedOpen283() {
        return embeddedInstance != null
                && embeddedInstance.embeddedFrame
                        != null;
    }

    public static void closeEmbeddedIfOpen283() {
        try {
            if (embeddedInstance != null) {
                embeddedInstance.closeEmbedded();
            }
        } catch (Throwable ignored) {
        }
    }

    private void closeEmbedded() {
        try {
            stopStackSensors374();
            if (stackPage374 != null) {
                try {
                    stackPage374.onPageHidden();
                } catch (Throwable ignored) {}
                try {
                    stackPage374.onPageDestroy();
                } catch (Throwable ignored) {}
                stackPage374 = null;
            }
            animating = false;
            stopSensors();
            RingZoom.setImmersive(
                    immersiveView286(), false);
            if (hostActivity != null) {
                RingZoom.transparentBars(hostActivity);
            }
            if (embeddedFrame != null
                    && embeddedFrame.getParent()
                            instanceof android.view
                                    .ViewGroup) {
                ((android.view.ViewGroup)
                        embeddedFrame.getParent())
                        .removeView(embeddedFrame);
            }
            if (lifecycleCb != null
                    && hostActivity != null) {
                hostActivity.getApplication()
                        .unregisterActivityLifecycleCallbacks(
                                lifecycleCb);
            }
        } catch (Throwable ignored) {
        }
        lifecycleCb = null;
        embeddedFrame = null;
        embedded = false;
        if (embeddedInstance == this) {
            embeddedInstance = null;
        }
    }

    // Activity calls that need a real window
    // delegate to the host when embedded.
    @Override
    public void finish() {
        if (embedded) {
            closeEmbedded();
        } else {
            super.finish();
        }
    }

    @Override
    public void startActivity(
            android.content.Intent intent) {
        if (embedded && hostActivity != null) {
            hostActivity.startActivity(intent);
        } else {
            super.startActivity(intent);
        }
    }

    @Override
    public void startActivity(
            android.content.Intent intent,
            Bundle options) {
        if (embedded && hostActivity != null) {
            hostActivity.startActivity(intent,
                    options);
        } else {
            super.startActivity(intent, options);
        }
    }

    @Override
    public int checkSelfPermission(
            String permission) {
        if (embedded && hostActivity != null) {
            return hostActivity
                    .checkSelfPermission(permission);
        }
        return super.checkSelfPermission(permission);
    }

    // requestPermissions/runOnUiThread are final
    // in Activity, so embedded delegation goes
    // through these helpers at the call sites.
    private void requestPerms(
            String[] permissions, int requestCode) {
        if (embedded && hostActivity != null) {
            hostActivity.requestPermissions(
                    permissions, requestCode);
        } else {
            super.requestPermissions(permissions,
                    requestCode);
        }
    }

    private void uiThread(Runnable action) {
        if (embedded && hostActivity != null) {
            hostActivity.runOnUiThread(action);
        } else if (embedded && view != null) {
            view.post(action);
        } else {
            super.runOnUiThread(action);
        }
    }

    @Override
    public android.content.Intent getIntent() {
        if (embedded) {
            return embeddedIntent == null
                    ? new android.content.Intent()
                    : embeddedIntent;
        }
        return super.getIntent();
    }

    @Override
    public void overridePendingTransition(
            int enterAnim, int exitAnim) {
        if (!embedded) {
            super.overridePendingTransition(
                    enterAnim, exitAnim);
        }
    }

    /** 3.289 volume step: folders wrap
     *  item-by-item; thread history steps
     *  newer (up) / older (down), clamped
     *  at the ends like tilt scrub. Same
     *  ringTarget/tiltOffset state as
     *  slider/tilt, so pill/slider sync. */
    private void volumeStep289(int dir) {
        try {
            if (inThread && threadIndex >= 0
                    && threadIndex
                            < conversations.size()) {
                int count = conversations
                        .get(threadIndex)
                        .messages.size();
                if (count <= 0) return;
                tiltOffset = Math.max(
                        -(count - 1f),
                        Math.min(0f,
                                Math.round(
                                        tiltOffset)
                                        + dir));
            } else {
                int count = ringItemCount(
                        conversations.size());
                if (count <= 0) return;
                ringTarget = Surfaces289
                        .volumeStep289(
                                focusedIndex(
                                        ringFocus,
                                        count),
                                dir, count);
                // Shortest wrap path from the
                // current fractional focus.
                ringTarget = ringFocus
                        + wrapDelta(ringTarget
                                - ringFocus,
                                count);
            }
            if (view != null) view.invalidate();
        } catch (Throwable ignored) {
        }
    }

    /** Messages frame: Back is handled in-ring
     *  (thread -> folder ring -> main ring) in
     *  both embedded and shim hosts. The IME
     *  consumes Back first while the reply
     *  keyboard is visible, as before. */
    private final class MessagesFrame
            extends android.widget.FrameLayout {
        MessagesFrame(android.content.Context c) {
            super(c);
        }

        @Override
        public boolean dispatchKeyEvent(
                android.view.KeyEvent event) {
            // 3.289 (Tim: "In the ring it
            // should rotate the ring"):
            // volume keys step the messages
            // ring (folders wrap, thread
            // history newer/older) while it
            // is open and the reply keyboard
            // is down. Typing or toggle off:
            // pass through to media volume,
            // never swallowed.
            if (event != null
                    && (event.getKeyCode()
                            == android.view.KeyEvent
                                    .KEYCODE_VOLUME_UP
                        || event.getKeyCode()
                            == android.view.KeyEvent
                                    .KEYCODE_VOLUME_DOWN)
                    && !replyShown
                    && !stackMode374
                    && getSharedPreferences(
                            "control_prefs",
                            MODE_PRIVATE)
                            .getBoolean(
                                    "volume_ring_on",
                                    true)) {
                if (event.getAction()
                        == android.view.KeyEvent
                                .ACTION_DOWN) {
                    resetMidpoint(
                            "volume-select-390");
                    volumeStep289(event
                            .getKeyCode()
                            == android.view.KeyEvent
                                    .KEYCODE_VOLUME_UP
                            ? 1 : -1);
                }
                return true;
            }
            if (event != null
                    && event.getKeyCode()
                            == android.view.KeyEvent
                                    .KEYCODE_BACK) {
                if (event.getAction()
                        == android.view.KeyEvent
                                .ACTION_UP) {
                    onBackPressed();
                }
                return true;
            }
            return super.dispatchKeyEvent(event);
        }
    }

    /** Pure: does address match a conversation address? */
    public static boolean addressMatches(String a,
            String b) {
        if (a == null || b == null) return false;
        String da = a.replaceAll("[^0-9]", "");
        String db = b.replaceAll("[^0-9]", "");
        if (da.length() >= 7 && db.length() >= 7) {
            return da.endsWith(db) || db.endsWith(da);
        }
        return a.trim().equalsIgnoreCase(b.trim());
    }


    // ---- 3.193 folder ring (Tim) ----
    // Folder per conversation; ON the folder: source
    // icon (where the message is from), label with
    // the person's name or phone number, and a badge
    // count of how many messages are in the folder.
    // All information is portrayed by the folder
    // itself -- NO text outside the folder (the old
    // external "Open all messages (Finder)" button
    // and last-message text outside folders are
    // gone; Open all messages is a folder in the
    // ring too, badged with the total count).

    /** Ring items = conversation folders + Open-all. */
    public static int ringItemCount(int convCount) {
        return Math.max(0, convCount) + 1;
    }

    /** Index of the Open-all-messages folder. */
    public static boolean isOpenAllIndex(int index,
                                         int convCount) {
        return index == Math.max(0, convCount);
    }

    /** Folder badge label: exact count, capped 999+. */
    public static String badgeLabel(int count) {
        if (count <= 0) return "0";
        return count > 999 ? "999+" : String.valueOf(count);
    }

    /** Folder label: name if known, else number. */
    public static String folderLabel(String displayName,
                                     String address) {
        if (displayName != null
                && !displayName.trim().isEmpty()) {
            return displayName.trim();
        }
        if (address != null && !address.trim().isEmpty()) {
            return address.trim();
        }
        return "Unknown";
    }

    /**
     * Source-icon glyph fallback by origin, drawn ON
     * the folder when the originating app's real icon
     * is unavailable. Origin names match FinderFiles.
     */
    /** Marker: all-app-messages-3.263 */
    public static String allAppMessagesMarker() {
        return "all-app-messages-3.263";
    }

    /** Marker: relay-messages-ring-3.264 */
    public static String relayMessagesMarker() {
        return "relay-messages-ring-3.264";
    }

    /** Pure: folder origin for a Control-number
     *  relay kind (MmscIms stored kind). */
    public static String relayOrigin(String kind) {
        if ("ims".equals(kind)) {
            return FinderFiles.ORIGIN_SIP;
        }
        if ("mmsc".equals(kind)) {
            return FinderFiles.ORIGIN_MMS;
        }
        if ("byo".equals(kind)) {
            return FinderFiles.ORIGIN_BYO;
        }
        if (SmsGateway386.KIND.equals(kind)) {
            // 3.386 thread-as-SMS.
            return FinderFiles.ORIGIN_SMS;
        }
        return FinderFiles.ORIGIN_RELAY;
    }

    /** Pure: one folder per relay kind + sender,
     *  so sms5/MMS/SIP from the same number stay
     *  separate folders with their own reply road,
     *  and never merge into the carrier SMS thread
     *  for that number. */
    public static String relayGroupKey(String kind,
            String from) {
        String k = kind == null || kind.isEmpty()
                ? "sms5" : kind;
        String f = from == null || from.isEmpty()
                ? "Control" : from;
        return "relay:" + k + ":" + f;
    }

    /** Pure: merge identity for a conversation.
     *  Address alone merged a relay folder into
     *  the carrier SMS thread for the same number
     *  (and an app folder into a same-named SMS
     *  thread); origin + relay kind keep sources
     *  apart. */
    public static String mergeKey(String origin,
            String relayKind, String address) {
        return (origin == null ? "" : origin)
                + "|" + (relayKind == null ? ""
                        : relayKind)
                + "|" + (address == null ? ""
                        : address);
    }

    /** Pure: every app's messages belong in
     *  the ring, whatever notification
     *  category the app used; only Control's
     *  own notifications are left out. */
    public static boolean includeAppMessage(
            String category, String pkg,
            String ownPkg) {
        return pkg != null && pkg.length() > 0
                && !pkg.equals(ownPkg);
    }

    /** 3.263 (Tim): reply row in a
     *  conversation: call / reply / add
     *  contact / delete / archive. Folder
     *  itself carries source icon + name/
     *  number label + badge (3.193). */
    public static final String[] REPLY_ROW =
            {"Call", "Reply", "+Contact",
                    "Delete", "Archive"};

    /** Marker: reply-row-3.263 */
    public static String replyRowMarker() {
        return "reply-row-3.263";
    }

    /** Pure: reply-row action index from x
     *  fraction across the row, or -1. */
    public static int replyRowActionAt(
            float xFraction) {
        if (!Float.isFinite(xFraction)
                || xFraction < 0f
                || xFraction >= 1f) {
            return -1;
        }
        return Math.min(REPLY_ROW.length - 1,
                (int) (xFraction
                        * REPLY_ROW.length));
    }

    /** Pure: phone-like address (callable /
     *  addable as a contact number). */
    public static boolean phoneLike(
            String address) {
        return address != null && address.trim()
                .matches("[+0-9][0-9 ()-]{4,}");
    }

    public static String sourceGlyph(String origin) {
        if (origin == null) return "\uD83D\uDCAC";
        switch (origin) {
            case FinderFiles.ORIGIN_MMS:
                return "\uD83D\uDDBC";
            case FinderFiles.ORIGIN_EMAIL:
                return "\u2709";
            case FinderFiles.ORIGIN_GROUP:
                return "\uD83D\uDC65";
            case FinderFiles.ORIGIN_BYO:
                return "\uD83D\uDCF1";
            case FinderFiles.ORIGIN_RELAY:
                return "\uD83D\uDEE1";
            case FinderFiles.ORIGIN_MESH:
                return "\uD83D\uDD78";
            case FinderFiles.ORIGIN_WALKIE:
                return "\uD83D\uDCFB";
            case FinderFiles.ORIGIN_SIP:
                return "\u260E";
            case FinderFiles.ORIGIN_APP:
                return "\uD83D\uDCF2";
            case FinderFiles.ORIGIN_SMS:
            case FinderFiles.ORIGIN_RCS:
            default:
                return "\uD83D\uDCAC";
        }
    }

    /** 3.292 catalog key for a message
     *  origin folder/header fallback. */
    public static String originIconKey292(
            String origin) {
        return FinderFiles.originKey292(origin);
    }

    /** 3.292 catalog key for a category
     *  chip. Category labels are origin
     *  strings; contains checks tolerate
     *  display variants. */
    public static String chipIconKey292(
            String label) {
        if (label == null) return "chip/other";
        String s = label.trim();
        if (FinderFiles.ORIGIN_SMS.equals(s)) {
            return "chip/sms";
        }
        if (FinderFiles.ORIGIN_RCS.equals(s)) {
            return "chip/rcs";
        }
        if (s.contains("Group")) {
            return "chip/group";
        }
        if (s.contains("Your number")) {
            return "chip/byo";
        }
        if (s.toLowerCase(java.util.Locale.US)
                .contains("relay")) {
            return "chip/relay";
        }
        if (s.contains("Mesh")) {
            return "chip/mesh";
        }
        if (s.contains("Walkie")) {
            return "chip/walkie";
        }
        if (s.contains("Email")) {
            return "chip/email";
        }
        if (s.contains("MMS")) {
            return "chip/mms";
        }
        if (s.contains("SIP")) {
            return "chip/sip";
        }
        if (s.contains("App")) {
            return "chip/app";
        }
        if (s.contains("SMS")) {
            return "chip/sms";
        }
        if (s.contains("RCS")) {
            return "chip/rcs";
        }
        return "chip/other";
    }

    /** 3.292 catalog key for a reply-row
     *  action. */
    public static String replyIconKey292(
            String label) {
        if ("+Contact".equals(label)
                || "Add contact".equals(label)) {
            return "msg-reply/add-contact";
        }
        return "msg-reply/"
                + CustomIcons291.slug(label);
    }

    // ---- 3.234 source categories (Tim) ----
    // Messages ring sorted by where the message
    // is from: category (origin) first, then
    // source app, then most recent inside the
    // group. Categories sit above the slider;
    // tapping one jumps to its first folder.

    /** Pure: category order (where from). */
    public static int categoryRank(String origin) {
        if (origin == null) return 90;
        switch (origin) {
            case FinderFiles.ORIGIN_SMS: return 0;
            case FinderFiles.ORIGIN_RCS: return 1;
            case FinderFiles.ORIGIN_MMS: return 2;
            case FinderFiles.ORIGIN_GROUP: return 3;
            case FinderFiles.ORIGIN_RELAY: return 4;
            case FinderFiles.ORIGIN_MESH: return 5;
            case FinderFiles.ORIGIN_WALKIE: return 6;
            case FinderFiles.ORIGIN_EMAIL: return 7;
            case FinderFiles.ORIGIN_SIP: return 8;
            case FinderFiles.ORIGIN_BYO: return 9;
            case FinderFiles.ORIGIN_APP: return 10;
            default: return 50;
        }
    }

    /** Pure: category label for a folder. */
    public static String categoryLabel(
            String origin) {
        return origin == null
                || origin.trim().isEmpty()
                ? "Other" : origin.trim();
    }

    /** Pure: slider fraction for focused index. */
    public static float sliderFraction(
            float focus, int count) {
        if (count <= 1 || !Float.isFinite(focus)) {
            return 0f;
        }
        float f = focus / (count - 1f);
        return Math.max(0f, Math.min(1f, f));
    }

    /** Pure: index from slider touch fraction. */
    public static int sliderIndex(
            float fraction, int count) {
        if (count <= 0) return 0;
        float f = Float.isFinite(fraction)
                ? Math.max(0f, Math.min(1f,
                        fraction)) : 0f;
        return Math.round(f * (count - 1));
    }

    // ---- 3.193 50% midpoint conversation (Tim) ----
    // Entering a conversation re-captures the 50%
    // point where the phone is. At 50% the most
    // recent message shows at normal size. Pulling
    // closer (50% -> face) the text gets bigger
    // until it zooms past and the reply keyboard
    // shows. Moving away (50% -> ground) goes back
    // through past messages, oldest at the ground
    // end; pushing one step beyond that leaves the
    // folder. Every menu change resets to 50%.

    /** Fraction 0=ground, 0.5=start, 1=face. */
    public static float midpointFraction(
            float depthSteps, float stepsPerRange) {
        return RingZoom.midpointFraction(depthSteps,
                stepsPerRange);
    }

    // Conversation scaled across calibrated
    // pressure range (Tim, corrected): history
    // 25-79% (25% oldest, 79% most recent),
    // 80-100% reply box, 24-0% return to the
    // messages ring. Baseline resets on enter,
    // so entry sits at the 50% midpoint.
    public static final float HISTORY_LOW = 0.25f;
    public static final float HISTORY_HIGH = 0.79f;
    public static final float REPLY_AT = 0.80f;
    public static final float RETURN_BELOW = 0.24f;
    // Messages ring bands (Tim, 3.200): in the
    // folder ring the selected conversation opens
    // only when pressure reaches the top 80-100%
    // of the calibrated range, and it goes back
    // only at 24-0% (below 24%). Same bands as
    // inside a conversation (80-100% reply box,
    // below 24% back to the ring). Baseline is
    // the 50% midpoint captured on ring open /
    // every menu change, so neither band can fire
    // from the opening position or on drift.
    /** Baseline fraction (3.249, Tim:
     *  messages baseline 0): captured
     *  pressure is the 0% point, not the
     *  50% midpoint. Pull closer raises
     *  fraction toward 100% (open/reply
     *  80-100%); bands arm only after the
     *  fraction has been seen >=35%, so
     *  resting at the 0% baseline never
     *  fires the below-24% back band. */
    public static final float BASELINE_FRACTION = 0f;
    public static String baselineMarker() {
        return "messages-baseline-0-3.249";
    }
    /** 3.282 (Tim: messages ring seems a
     *  separate process from the main ring):
     *  it was never a separate PROCESS (no
     *  android:process; same process, shared
     *  RingZoom/MotionDebug/baseline timing),
     *  but it WAS a separate TASK: default
     *  taskAffinity (package) vs MainActivity
     *  app.control.launcher.home, and no
     *  excludeFromRecents, so it showed as its
     *  own recents entry/app. Manifest now:
     *  same home taskAffinity, singleTop,
     *  excludeFromRecents -- one ring, one
     *  task, back returns to main ring in the
     *  same stack. Activity separation kept
     *  (load-bearing for messages UI/sensors);
     *  messages baseline value 0 unchanged,
     *  timing shared 1.5s (3.282). */
    public static final String TASK_AFFINITY_282 =
            "app.control.launcher.home";
    public static String sameTaskMarker282() {
        return "messages-ring-same-task-3.282";
    }
    public static final float RING_OPEN_AT = 0.80f;
    public static final float RING_BACK_BELOW = 0.24f;
    /** Band must hold this long to fire (3.200). */
    public static final long BAND_SUSTAIN_MS = 500L;

    /**
     * Effective messages range (3.200 debug):
     * calibration captures ground->head, which
     * can be ~0.18 hPa; mapping 80% across that
     * from the 50% midpoint demands an ~18-inch
     * raise (and ~15-inch lower for 24%), so the
     * bands were unreachable in normal use --
     * Tim: "it isn't selecting or going back".
     * Cap the effective range so 80% is a raise
     * of a few inches and below-24% a lower of a
     * few inches, whatever calibration captured:
     * full range 0.040-0.050 hPa (~13-16 inches),
     * 80% = +0.012..0.015 hPa (~4-5 in),
     * 24% = -0.010..0.013 hPa (~3.5-4.5 in).
     * Pure, harness-tested.
     */
    public static float messagesRangeHpa(
            float calibratedRangeHpa) {
        return messagesRangeHpa(calibratedRangeHpa,
                RingZoom.SENSITIVITY_X_DEFAULT);
    }

    /**
     * Sensitivity-scaled messages range (3.202,
     * Tim 1000): the capped 0.040-0.050 hPa range
     * divided by the sensitivity multiplier, so
     * at default 1000 the full 0-100% span is
     * ~0.0045 hPa (~1.5 inches): 80% opens on a
     * ~0.45-inch pull closer, below 24% backs on
     * a ~0.4-inch push away. Floored at 4
     * effective steps so the bands stay wider
     * than the noise-floored step. Pure.
     */
    public static float messagesRangeHpa(
            float calibratedRangeHpa, int sensitivityX) {
        float r = Float.isFinite(calibratedRangeHpa)
                && calibratedRangeHpa > 0f
                ? calibratedRangeHpa
                : RingZoom.DEFAULT_ARM_RANGE_HPA;
        float capped = Math.max(0.040f,
                Math.min(0.050f, r));
        float scaled = capped / RingZoom
                .sensitivityMultiplier(sensitivityX);
        float stepFloor = 4f * RingZoom
                .effectiveStepHpa(
                        RingZoom.DEPTH_STEP_DEFAULT_HPA,
                        sensitivityX, 0f, 0f);
        // 3.212 (Tim: thread showed without going
        // into it): at 5000 scale the span was
        // ~0.0009 hPa, so barometer noise/drift
        // alone crossed the 80% band and opened
        // the thread by itself. Messages span is
        // floored at the 1000 scale (~0.0045 hPa,
        // 80% = ~0.45in pull) whatever the menu
        // sensitivity scale is.
        return Math.max(Math.max(scaled, stepFloor),
                capped * 0.1f);
    }

    /**
     * Live pressure fraction (3.200): opening
     * (baseline) pressure = 50%, fall toward
     * face -> 100%, rise toward ground -> 0%,
     * across the effective messages range.
     * Pressure-anchored (not fused depth): the
     * fused estimate was attenuated below the
     * bands by the proximity blend (pinned
     * "far" drags depth down) and the pitch
     * proxy (pulls height to zero when pitch
     * does not change during a raise).
     * Pure, harness-tested.
     */
    public static float pressureFraction(
            float smoothHpa, float baselineHpa,
            float rangeHpa, boolean invert) {
        // rangeHpa is already the effective range
        // (3.202: sensitivity-scaled by caller);
        // only cap implausibly large raw ranges.
        float range = Float.isFinite(rangeHpa)
                && rangeHpa > 0f
                ? Math.min(rangeHpa, 0.050f)
                : messagesRangeHpa(rangeHpa);
        // 3.249: baseline = 0% (was 50%).
        float raw = (baselineHpa - smoothHpa)
                / range;
        if (invert) raw = -raw;
        return Math.max(0f, Math.min(1f,
                BASELINE_FRACTION + raw));
    }

    /**
     * Displayed-message badge (Tim, 3.200): small
     * number badge in the message view indicating
     * which message is displayed, e.g. "3/12"
     * (1 = oldest, count = most recent).
     * Pure, harness-tested.
     */
    public static String messageIndexLabel(
            float focus, int count) {
        if (count <= 0) return "0/0";
        int i = Math.round(clampFocus(focus, count));
        return (i + 1) + "/" + count;
    }

    /** Focus: 25% oldest .. 79% most recent. */
    public static float threadFocusMidpoint(int count,
                                            float fraction) {
        if (count <= 0) return 0f;
        float f = Float.isFinite(fraction)
                ? Math.max(0f, Math.min(1f, fraction))
                : 0.5f;
        float t = (f - HISTORY_LOW)
                / (HISTORY_HIGH - HISTORY_LOW);
        t = Math.max(0f, Math.min(1f, t));
        return clampFocus((count - 1f) * t, count);
    }

    /**
     * Text scale: 1x at the 50% entry midpoint,
     * bigger pulling closer toward 80% (zooming
     * past to reply), smaller toward 25% oldest.
     */
    public static float threadTextScaleMidpoint(
            float fraction) {
        float f = Float.isFinite(fraction)
                ? Math.max(0f, Math.min(1f, fraction))
                : 0.5f;
        if (f >= 0.5f) {
            float t = Math.min(1f,
                    (f - 0.5f) / 0.30f);
            return 1f + t * t * 2.4f;    // to 3.4x
        }
        float t = Math.max(0f,
                (f - HISTORY_LOW) / 0.25f);
        return 0.75f + t * 0.25f;
    }

    /** Message alpha: fades zooming past to reply. */
    public static int threadZoomPastAlpha(
            float fraction) {
        float f = Float.isFinite(fraction)
                ? Math.max(0f, Math.min(1f, fraction))
                : 0.5f;
        if (f <= 0.75f) return 255;
        float t = Math.min(1f, (f - 0.75f) / 0.05f);
        return Math.round(255f - t * 215f);
    }

    /**
     * Reply box 80-100% (Tim): shows at 80%,
     * hides back at 76% (hysteresis, no flutter).
     */
    public static boolean replyKeyboardNext(
            boolean shown, boolean inThread,
            float fraction) {
        if (!inThread || !Float.isFinite(fraction)) {
            return false;
        }
        return shown ? fraction > 0.76f
                : fraction >= REPLY_AT;
    }

    /**
     * Return to messages ring at 24-0% (Tim):
     * below 24% of the calibrated range (depth
     * steps from the 50% entry midpoint), held
     * sustained in step() against drift/jumps.
     */
    public static boolean threadExitReady(
            float depthSteps, float stepsPerRange) {
        float steps = Float.isFinite(stepsPerRange)
                && stepsPerRange > 0f
                ? stepsPerRange : 3.5f;
        return Float.isFinite(depthSteps)
                && depthSteps
                        < (RETURN_BELOW - 0.5f) * steps;
    }

    /**
     * Selected conversation opens at 80-100%
     * (Tim, 3.200): fraction of the calibrated
     * range at/above 80%, held sustained in
     * step() via BandGate. 79% never opens.
     */
    public static boolean ringOpenReady(
            float depthSteps, float stepsPerRange) {
        return Float.isFinite(depthSteps)
                && midpointFraction(depthSteps,
                        stepsPerRange) >= RING_OPEN_AT;
    }

    /**
     * Messages ring goes back at 24-0% (Tim,
     * 3.200): fraction below 24%, held sustained
     * in step() via BandGate. At/above 24% the
     * ring stays, however long it is held.
     */
    public static boolean ringBackReady(
            float depthSteps, float stepsPerRange) {
        return Float.isFinite(depthSteps)
                && midpointFraction(depthSteps,
                        stepsPerRange)
                        < RING_BACK_BELOW;
    }

    /** Fraction form used on the live path. */
    public static boolean ringOpenReadyFraction(
            float fraction) {
        return Float.isFinite(fraction)
                && fraction >= RING_OPEN_AT;
    }

    /** Fraction form used on the live path. */
    public static boolean ringBackReadyFraction(
            float fraction) {
        return Float.isFinite(fraction)
                && fraction < RING_BACK_BELOW;
    }

    /**
     * Sustained-band gate (3.200): fires once
     * when the band condition has held
     * continuously for sustainMs; leaving the
     * band resets the timer, so a spike through
     * 80% or below 24% never opens/backs.
     * Pure, harness-tested.
     */
    public static final class BandGate {
        private long sinceMs = -1;

        public boolean update(boolean inBand,
                              long nowMs,
                              long sustainMs) {
            if (!inBand) {
                sinceMs = -1;
                return false;
            }
            if (sinceMs < 0) sinceMs = nowMs;
            if (nowMs - sinceMs >= sustainMs) {
                sinceMs = -1;
                return true;
            }
            return false;
        }

        public void reset() {
            sinceMs = -1;
        }
    }

    static final int MAX_ROWS = 2000;
    static final int MAX_CONVERSATIONS = 300;
    private static final int REQ_SMS = 41;

    // ---- data ----

    static final class Message {
        String body;
        long dateMs;
        boolean sent; // type == MESSAGE_TYPE_SENT etc.
        String status386; // 3.386 gateway delivery status line
        // 3.390: MessagesPage.messageKey identity, so
        // ring loader honours messages_deleted_keys.
        String appKey390;
        String contact390;
        String address390;
        // 3.396 per-message source + reply key.
        String source396;
        String notifKey396;
    }

    static final class Conversation {
        String address;
        long threadId;
        final List<Message> messages = new ArrayList<>();
        String latestBody;
        long latestDateMs;
        // 3.193 folder portrayal: label = person's
        // name (contact lookup) or phone number;
        // origin/sourcePkg drive the source icon on
        // the folder; badge = messages.size().
        String displayName;
        String origin;
        String sourcePkg;
        // 3.264: Control-number / BYO folders
        // reply over the relay, not carrier SMS.
        String relayKind;
        String relayTo;
        // 3.396 contact-merged bubble: sources
        // present (SMS/Messenger/Email/...),
        // latest app/email notification reply key,
        // SMS address kept for reply fallback.
        final java.util.LinkedHashSet<String>
                sources396 =
                new java.util.LinkedHashSet<>();
        String notifKey396;
        String smsAddress396;
        String replyVia396;
    }

    private final List<Conversation> conversations =
            new ArrayList<>();
    private volatile String statusText = "Loading messages";
    private volatile boolean loaded;

    // ---- UI / interaction state ----

    private RingView view;
    private android.widget.LinearLayout replyBar;
    private android.widget.EditText replyInput;
    private boolean replyShown;
    // 3.396 bubble ring: most-recent label on the
    // reply side of the inflated bubble.
    private android.widget.TextView bubbleRecent396;
    private boolean bubbleOn396() {
        try {
            return Modules.isEnabled(this,
                    Modules.BUBBLE_MESSAGES);
        } catch (Throwable t) {
            return false;
        }
    }
    private boolean inThread;
    private int threadIndex = -1;
    /** Fractional focus into conversations (ring). */
    private float ringFocus;
    private float ringTarget;
    /** Ring target at neutral tilt (3.193 absolute
     *  tilt rotation anchor). */
    private float ringTiltBase;
    private double tiltSpeedSmooth;
    private boolean tiltRotating;
    private long lastAccelMs = -1;
    /** Fractional focus into current thread messages. */
    private float focus;
    private float focusTarget;
    private boolean animating;

    // sensors
    private SensorManager sensorManager;
    private Sensor pressureSensor;
    private Sensor accelSensor;
    private Sensor proxSensor;
    private Sensor gravitySensor;
    private Sensor gyroSensor;
    private HeightFusion height;
    private float proxCm = Float.NaN;
    private RingZoom.MotionFusion fusion;
    private float basePressure = Float.NaN;
    private float smoothPressure = Float.NaN;
    private long pressureFirstMs = -1;
    private long lastPressureSampleMs = -1;
    /** Effective capped range + invert (3.200). */
    private float effectiveRangeHpa =
            RingZoom.DEFAULT_ARM_RANGE_HPA;
    private boolean pressureInvert;
    private float basePitch = Float.NaN;
    private float smoothPitch = Float.NaN;
    // 3.205 (Tim): roll (left/right) = perspective,
    // pitch (up/down) = rotation. Roll tracked
    // separately so pitch never changes perspective.
    private float baseRoll = Float.NaN;
    private float smoothRoll = Float.NaN;
    private float perspectiveRollDeg;
    private long pitchFirstMs = -1;
    /** Centered depth pressure (3.193): the
     *  captured pressure is the 50% midpoint. */
    private RingZoom.DepthStepper depthStepper;
    private float depthFloat;
    /** Display-smoothed depth (3.193 anti-jump). */
    private float depthShown;
    private final RingZoom.StillnessGate stillness =
            new RingZoom.StillnessGate();
    private float lastRoll = Float.NaN;
    private float lastPitchRaw = Float.NaN;
    private long threadExitSinceMs = -1;
    /** Bands armed after midpoint seen (3.212). */
    private boolean bandsArmed;
    private boolean tiltBreadcrumbDone;
    /** 80-100% open / below-24% back gates (3.200). */
    private final BandGate ringOpenGate =
            new BandGate();
    private final BandGate ringBackGate =
            new BandGate();
    /** Source-app icons by package (3.193). */
    private static final java.util.Map<String,
            android.graphics.drawable.Drawable>
            iconCache = new java.util.HashMap<>();
    // Preloaded conversations (3.211, Tim:
    // messages view preloaded; ring shows folders
    // only, message text only in the selected
    // conversation). Filled in the background
    // before Messages opens; ring opens instantly
    // from cache, then refreshes behind it.
    private static volatile List<Conversation>
            preloadCache;
    private static volatile long preloadMs;
    private static volatile boolean preloading;

    /** Pure: preload cache fresh enough to show. */
    public static boolean preloadFresh(long nowMs,
            long cachedMs, boolean hasCache) {
        return hasCache && cachedMs > 0
                && nowMs - cachedMs < 120000L;
    }

    /** Preload conversations in background. */
    public static void preload(
            android.content.Context c) {
        if (c == null || preloading) return;
        long now = SystemClock.uptimeMillis();
        if (preloadFresh(now, preloadMs,
                preloadCache != null)) return;
        preloading = true;
        final android.content.Context app =
                c.getApplicationContext();
        new Thread(() -> {
            try {
                List<Conversation> result =
                        loadAll(app);
                preloadCache = result;
                preloadMs =
                        SystemClock.uptimeMillis();
                StartupGuard.breadcrumb(app,
                        "messages-preload-3.211 total="
                                + result.size());
                // 3.264: pull the Control-number
                // inboxes too; the ring previously
                // never synced them, so new relay
                // mail waited for WakeService /
                // MessagesPage. Refresh cache when
                // the pull lands.
                try {
                    ByoSms.syncQuiet(app);
                    SmsGateway386.pollQuiet(app);
                    MmscIms.syncQuiet(app, () -> {
                        try {
                            List<Conversation> fresh =
                                    loadAll(app);
                            preloadCache = fresh;
                            preloadMs = SystemClock
                                    .uptimeMillis();
                            StartupGuard.breadcrumb(
                                    app,
                                    "relay-messages-ring"
                                            + "-3.264"
                                            + " preload-sync"
                                            + " total="
                                            + fresh.size());
                        } catch (Throwable ignored) {
                        }
                    });
                } catch (Throwable ignored) {
                }
            } catch (Throwable ignored) {
            } finally {
                preloading = false;
            }
        }, "message-ring-preload").start();
    }

    /** All sources, sorted, icons prefetched. */
    private static List<Conversation> loadAll(
            android.content.Context ctx) {
        List<Conversation> result = querySms(ctx);
        mergeInto(result, queryMms(ctx));
        List<Conversation> appMsgs =
                queryNotifications(ctx);
        mergeInto(result, appMsgs);
        // 3.264 (Tim: message in the log, not in
        // messages): Control-number relay mail
        // (sms5/MMS/SIP) is stored by MmscIms and
        // was only read by Finder/MessagesPage;
        // the ring never loaded it, and Control's
        // own incoming notification is excluded
        // from the app feed, so it showed nowhere
        // in the ring. Same for BYO number mail.
        List<Conversation> relayMsgs =
                queryRelay(ctx);
        mergeInto(result, relayMsgs);
        List<Conversation> byoMsgs = queryByo(ctx);
        mergeInto(result, byoMsgs);
        StartupGuard.breadcrumb(ctx,
                "all-app-messages-3.263 appConvs="
                        + appMsgs.size()
                        + " relay-messages-ring-3.264"
                        + " relayConvs="
                        + relayMsgs.size()
                        + " byoConvs=" + byoMsgs.size()
                        + " total=" + result.size());
        // 3.263: archived conversations stay
        // out of the ring (Control-side set).
        java.util.Set<String> archived =
                archivedAddresses(ctx);
        if (!archived.isEmpty()) {
            result.removeIf(c -> c.address != null
                    && archived.contains(
                            archiveKey(c)));
        }
        // 3.390 (Tim: Remove all isn't working):
        // ring loader honours deleted-keys tombstones
        // + remove-all watermark, every source.
        filterRemoved390(ctx, result);
        // 3.396 (Tim): sort/group by contact --
        // Messenger + SMS + email + every app for
        // the same person merge into one bubble.
        result = groupByContact396(ctx, result);
        // 3.234 (Tim): sorted by where the
        // message is from -- category, then
        // source app, then most recent.
        // 3.348 shared sort mode (all views).
        String sort348 = MessagesViews348.sortMode(ctx);
        Collections.sort(result, (a, b) -> {
            if ("oldest".equals(sort348)) {
                return Long.compare(a.latestDateMs,
                        b.latestDateMs);
            }
            if ("name".equals(sort348)) {
                int c = MessagesViews348.cmpStr(
                        a.displayName, b.displayName);
                return c != 0 ? c : Long.compare(
                        b.latestDateMs, a.latestDateMs);
            }
            if ("newest".equals(sort348)) {
                return Long.compare(b.latestDateMs,
                        a.latestDateMs);
            }
            int c = Integer.compare(
                    categoryRank(a.origin),
                    categoryRank(b.origin));
            if (c != 0) return c;
            String pa = a.sourcePkg == null
                    ? "" : a.sourcePkg;
            String pb = b.sourcePkg == null
                    ? "" : b.sourcePkg;
            c = pa.compareTo(pb);
            if (c != 0) return c;
            return Long.compare(b.latestDateMs,
                    a.latestDateMs);
        });
        prefetchIcons(ctx, result);
        return result;
    }
    private float tiltOffset;
    private float dragOffset;
    /** Messages scrolled per depth step in thread. */
    static final float MESSAGES_PER_STEP = 4f;

    // ---- pure math helpers (harness) ----

    /** Scale at depth z (0 = focused). Symmetric, > 0. */
    public static float depthScale(double z) {
        if (!Double.isFinite(z)) return 0f;
        return (float) (1.0 / (1.0 + 0.55 * Math.abs(z)));
    }

    /** Alpha 0..255 at depth z; invisible past |z| ~ 4.5. */
    public static int depthAlpha(double z) {
        if (!Double.isFinite(z)) return 0;
        double a = 1.0 - Math.abs(z) / 4.5;
        if (a <= 0) return 0;
        // Keep neighbours readable, centre full white.
        double eased = Math.pow(a, 0.7);
        return (int) Math.round(255.0
                * Math.min(1.0, eased));
    }

    /**
     * Vertical offset px at depth z for the given centre
     * spacing: monotonic in z, compressed with depth so
     * receding messages stack toward the horizon.
     * Past (z<0) above centre, future (z>0) below.
     */
    public static float depthYOffset(double z,
                                     float spacing) {
        if (!Double.isFinite(z) || !(spacing > 0f)) {
            return 0f;
        }
        double az = Math.abs(z);
        double mag = spacing * az / (1.0 + 0.35 * az)
                * 1.35;
        return (float) (z < 0 ? -mag : mag);
    }

    /**
     * Horizontal offset px: sent messages lean right,
     * received left, less as they recede.
     * side: +1 sent, -1 received, 0 centred.
     */
    public static float depthXOffset(double z, int side,
                                     float maxOffset) {
        if (side == 0 || !(maxOffset > 0f)) return 0f;
        return side * maxOffset * depthScale(z);
    }

    /** The ONE message shown in the thread
     *  view (3.230, Tim: 1 message at a time):
     *  nearest index to fractional focus,
     *  clamped; -1 when empty. Pure. */
    public static int threadShownIndex(float focus,
                                       int count) {
        if (count <= 0) return -1;
        return Math.round(clampFocus(focus, count));
    }

    /** Clamp fractional focus to [0, count-1]. */
    public static float clampFocus(float focus, int count) {
        if (count <= 0 || !Float.isFinite(focus)) return 0f;
        return Math.max(0f,
                Math.min(count - 1f, focus));
    }

    /** Wrap fractional ring focus into [0,count):
     *  the folder ring is a circle, tilt rotation
     *  wraps past the first/last folder instead
     *  of clamping dead at the ends (3.212 --
     *  at focus 0 one tilt direction did
     *  nothing, so messages "aren't rotating"). */
    public static float wrapFocus(float focus,
                                  int count) {
        if (count <= 0 || !Float.isFinite(focus)) {
            return 0f;
        }
        float r = focus % count;
        return r < 0f ? r + count : r;
    }

    /** Focused folder index for unwrapped focus. */
    public static int focusedIndex(float focus,
                                   int count) {
        if (count <= 0) return 0;
        return Math.round(wrapFocus(focus, count))
                % count;
    }

    /** Shortest signed delta to a target folder. */
    public static float wrapDelta(float delta,
                                  int count) {
        if (count <= 0 || !Float.isFinite(delta)) {
            return 0f;
        }
        float r = wrapFocus(delta, count);
        return r > count / 2f ? r - count : r;
    }

    /** Midpoint zone: bands arm only after the
     *  fraction has been seen near 50% since the
     *  last baseline reset, so drift/noise at
     *  open can never open a thread (3.212). */
    public static boolean midpointZone(
            float fraction) {
        return Float.isFinite(fraction)
                && fraction >= 0.35f
                && fraction <= 0.65f;
    }

    /**
     * Zoom into the specific selected folder
     * (Tim, 3.212): at the 50% midpoint the
     * folder is normal size; pulling closer
     * toward the 80% enter band zooms that one
     * folder up (others fade in drawRing);
     * pushing away shrinks it toward back.
     */
    public static float folderZoomScale(
            float fraction) {
        if (!Float.isFinite(fraction)) return 1f;
        float f = Math.max(0f, Math.min(1f, fraction));
        if (f >= 0.5f) {
            float t = Math.min(1f, (f - 0.5f) / 0.3f);
            return 1f + t * t * 1.3f;
        }
        float t = Math.min(1f, (0.5f - f) / 0.26f);
        return 1f - t * 0.25f;
    }

    /** Folder zoom progress 0..1 (50% -> 80%). */
    public static float folderZoomProgress(
            float fraction) {
        if (!Float.isFinite(fraction)) return 0f;
        return Math.max(0f, Math.min(1f,
                (fraction - 0.5f) / 0.3f));
    }

    /**
     * Zoom out at the last message (Tim, 3.212):
     * pushing away through history to the last
     * (oldest) message and below the 24% return
     * band shrinks the whole conversation folder
     * back down toward the ring before it
     * leaves; anywhere else scale is 1.
     */
    public static float threadZoomOutScale(
            float fraction, float focus, int count) {
        if (count <= 0 || !Float.isFinite(fraction)
                || !Float.isFinite(focus)) {
            return 1f;
        }
        if (focus > 0.5f || fraction >= 0.25f) {
            return 1f;
        }
        float t = Math.min(1f,
                (0.25f - fraction) / 0.25f);
        return 1f - t * 0.45f;
    }

    /**
     * Ring angle (radians) for item index given fractional
     * focus: focused item at angle 0 (right, front),
     * others spread evenly around the circle.
     */
    public static double ringAngle(int index, float focus,
                                   int count) {
        if (count <= 0) return 0.0;
        return (index - focus) * 2.0 * Math.PI / count;
    }

    /** Ring item alpha by angular distance from front. */
    public static int ringItemAlpha(double angleRad) {
        if (!Double.isFinite(angleRad)) return 0;
        double wrapped = Math.atan2(Math.sin(angleRad),
                Math.cos(angleRad));
        double a = 1.0 - Math.abs(wrapped) / Math.PI;
        // 3.208 (Tim): back more transparent,
        // selected only fully opaque: 13+242*a^3
        // (very back 95% transparent / 5% opacity).
        return (int) Math.round(13.0 + 242.0 * a * a * a);
    }

    /** Item scale on the ring by angular distance. */
    public static float ringItemScale(double angleRad) {
        if (!Double.isFinite(angleRad)) return 0.6f;
        double wrapped = Math.atan2(Math.sin(angleRad),
                Math.cos(angleRad));
        double a = 1.0 - Math.abs(wrapped) / Math.PI;
        return (float) (0.55 + 0.45 * a);
    }

    /**
     * Thread scrub velocity (messages/sec) from pressure
     * delta vs baseline. Raise = pressure FALLS = move
     * forward to newer messages (positive). Deadband
     * eats handling noise; velocity saturates.
     */
    public static float pressureVelocity(float deltaHpa) {
        if (!Float.isFinite(deltaHpa)) return 0f;
        float dead = 0.012f;
        float d = -deltaHpa; // raise positive
        if (Math.abs(d) <= dead) return 0f;
        float v = (d - Math.signum(d) * dead) * 60f;
        return Math.max(-6f, Math.min(6f, v));
    }

    /**
     * Thread focus from depth steps past entering
     * (3.183): pull closer (steps > 0) = deeper into
     * previous history (older, lower index); push
     * back = newer. Starts at newest message.
     */
    public static float historyFocus(int count,
            float depthStepsFromEnter,
            float messagesPerStep) {
        if (count <= 0) return 0f;
        float steps = Float.isFinite(depthStepsFromEnter)
                ? Math.max(0f, depthStepsFromEnter) : 0f;
        float per = Float.isFinite(messagesPerStep)
                && messagesPerStep > 0f
                ? messagesPerStep : MESSAGES_PER_STEP;
        return clampFocus((count - 1f) - steps * per,
                count);
    }

    /**
     * Continuous message-text zoom from pressure depth
     * (3.183): pull closer grows text, push back
     * shrinks it, clamped readable 0.6-1.9x.
     */
    public static float pressureTextScale(
            float depthSteps) {
        if (!Float.isFinite(depthSteps)) return 1f;
        return Math.max(0.6f, Math.min(1.9f,
                1f + depthSteps * 0.30f));
    }

    /**
     * Conversation mapping (3.185, Tim): white text on
     * completely black. Move closer to face (depth
     * above enter step 1) = text bigger, until closest
     * zooms out to reply box. Lowering away (depth
     * below 1) brings previous messages into view.
     */
    public static float threadTextScale(float depth) {
        if (!Float.isFinite(depth)) return 1f;
        float close = Math.max(0f, depth - 1f);
        return Math.max(0.55f, Math.min(2.6f,
                0.85f + close * 0.85f
                        + Math.min(0f, depth - 1f) * 0.15f));
    }

    /** Reply box alpha: appears at closest depth. */
    public static int replyBoxAlpha(float depth) {
        if (!Float.isFinite(depth)) return 0;
        float t = (depth - 2.1f) / 0.6f;
        return Math.round(255f
                * Math.max(0f, Math.min(1f, t)));
    }

    /** Focus: closest/newest; lowering away = older. */
    public static float threadFocusForDepth(int count,
            float depth, float messagesPerStep) {
        if (count <= 0) return 0f;
        float per = Float.isFinite(messagesPerStep)
                && messagesPerStep > 0f
                ? messagesPerStep : MESSAGES_PER_STEP;
        float away = Float.isFinite(depth)
                ? Math.max(0f, 1f - depth) : 0f;
        return clampFocus((count - 1f) - away * per * 2f,
                count);
    }

    /**
     * Calibrated mapping (3.193, Tim; supersedes
     * 3.185 ground-zero): opening/conversation-enter
     * pressure is the 50% point of the calibrated
     * range (face = opening - halfRange, ground =
     * opening + halfRange). Depth steps are from
     * that midpoint; fraction 0.5 at start (most
     * recent), 1 at face (zoom past + reply), 0 at
     * ground (oldest history).
     */
    public static float calibratedFraction(float depth,
            float stepsPerRange) {
        return midpointFraction(depth, stepsPerRange);
    }

    public static float threadFocusCalibrated(int count,
            float depth, float stepsPerRange) {
        return threadFocusMidpoint(count,
                calibratedFraction(depth, stepsPerRange));
    }

    public static float threadTextScaleCalibrated(
            float depth, float stepsPerRange) {
        return threadTextScaleMidpoint(
                calibratedFraction(depth, stepsPerRange));
    }

    /** Keyboard+hidden reply zoomed past (3.193). */
    public static boolean replyKeyboardVisible(
            boolean inThread, float depth,
            float stepsPerRange) {
        return inThread && calibratedFraction(depth,
                stepsPerRange) >= 0.92f;
    }

    public static int replyBoxAlphaCalibrated(
            float depth, float stepsPerRange) {
        float f = calibratedFraction(depth, stepsPerRange);
        float t = (f - 0.92f) / 0.08f;
        return Math.round(255f
                * Math.max(0f, Math.min(1f, t)));
    }

    /**
     * Scrub velocity from pitch delta vs baseline (deg).
     * Tilt forward (pitch rises, top away-down) moves to
     * newer; tilt back moves to older.
     */
    public static float tiltVelocity(float deltaDeg) {
        if (!Float.isFinite(deltaDeg)) return 0f;
        float dead = 6f;
        if (Math.abs(deltaDeg) <= dead) return 0f;
        float v = (deltaDeg
                - Math.signum(deltaDeg) * dead) * 0.12f;
        return Math.max(-4f, Math.min(4f, v));
    }

    /** Pitch degrees: ~90 upright, ~0 flat face-up. */
    public static float pitchDeg(float ax, float ay,
                                 float az) {
        double denom = Math.sqrt(ax * ax + az * az);
        if (denom < 0.001) return 0f;
        return (float) Math.toDegrees(
                Math.atan2(ay, denom));
    }

    /**
     * Wrap text to maxWidth using paint metrics. Pure
     * given a Paint; breaks long words by character.
     */
    public static List<String> wrapLines(String text,
            Paint paint, float maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null) return lines;
        if (paint == null || !(maxWidth > 0f)) {
            lines.add(text);
            return lines;
        }
        for (String paragraph : text.split("\n", -1)) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            String rest = paragraph;
            while (!rest.isEmpty()) {
                int n = paint.breakText(rest, true,
                        maxWidth, null);
                if (n <= 0) n = 1;
                if (n >= rest.length()) {
                    lines.add(rest);
                    break;
                }
                int split = rest.lastIndexOf(' ', n);
                if (split <= 0) {
                    lines.add(rest.substring(0, n));
                    rest = rest.substring(n).trim();
                } else {
                    lines.add(rest.substring(0, split));
                    rest = rest.substring(split + 1)
                            .trim();
                }
            }
        }
        return lines;
    }

    // ---- lifecycle ----

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        stackMode374 = getIntent() != null
                && getIntent().getBooleanExtra(
                        EXTRA_STACK_374, false);
        try {
            requestWindowFeature(Window.FEATURE_NO_TITLE);
            // 3.374: stack shim window itself
            // transparent -- no background/chrome.
            getWindow().setBackgroundDrawableResource(
                    android.R.color.black);
            getWindow().addFlags(WindowManager.LayoutParams
                    .FLAG_FULLSCREEN);
        } catch (Throwable ignored) {
        }
        if (stackMode374) {
            pendingCompose374 =
                    MessagesActivity.parseCompose(
                            getIntent());
            setContentView(buildStackFrame374(this));
            StartupGuard.breadcrumb(this,
                    MARKER_374 + " shim");
        } else {
            setContentView(buildFrame());
            loadConversations();
        }
        Surfaces289.applyTaskDescription289(
                this);
    }

    @Override
    protected void onNewIntent(
            android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        boolean wantStack = intent != null
                && intent.getBooleanExtra(
                        EXTRA_STACK_374, false);
        if (wantStack && !stackMode374) {
            stackMode374 = true;
            try {
                getWindow()
                        .setBackgroundDrawableResource(
                                android.R.color.black);
            } catch (Throwable ignored) {}
            pendingCompose374 =
                    MessagesActivity.parseCompose(
                            intent);
            setContentView(buildStackFrame374(this));
            if (stackPage374 != null) {
                stackPage374.onPageShown();
            }
        } else if (stackMode374
                && stackPage374 != null) {
            String[] pc = MessagesActivity
                    .parseCompose(intent);
            if (pc != null) {
                stackPage374.openCompose(
                        pc[0], pc[1], pc[2]);
            } else {
                stackPage374.onPageShown();
            }
        }
    }

    /** Build the messages ring frame (ring view +
     *  hidden reply bar). Shared by the shim
     *  activity and the embedded main-ring state
     *  (3.283) so both hosts show identical UI. */
    private android.view.ViewGroup buildFrame() {
        view = new RingView();
        // 3.193 (Tim): NO text/buttons outside the
        // folders. "Open all messages" is a folder
        // in the ring itself (see drawRing/onTap);
        // the only other UI is the preserved reply
        // bar (hidden white reply text, Send centred
        // above the keyboard) inside a conversation.
        MessagesFrame frame =
                new MessagesFrame(this);
        frame.setBackgroundColor(
                android.graphics.Color.BLACK);
        frame.addView(view);
        // 3.190 detailed (Tim): pulling closest shows
        // keyboard; reply box hidden (no box/background,
        // only white typed text); Send centred above
        // keyboard (bottom bar, adjustResize).
        replyBar = new android.widget.LinearLayout(this);
        replyBar.setOrientation(
                android.widget.LinearLayout.VERTICAL);
        replyBar.setGravity(
                android.view.Gravity.CENTER_HORIZONTAL);
        replyBar.setBackgroundColor(Color.BLACK);
        android.widget.Button send =
                new android.widget.Button(this);
        send.setText("Send");
        send.setOnClickListener(v -> {
            if (threadIndex >= 0
                    && threadIndex
                            < conversations.size()) {
                sendReply(conversations.get(threadIndex),
                        replyInput.getText().toString());
                replyInput.setText("");
            }
        });
        android.widget.LinearLayout.LayoutParams slp =
                new android.widget.LinearLayout
                        .LayoutParams(-2, -2);
        slp.gravity = android.view.Gravity
                .CENTER_HORIZONTAL;
        replyBar.addView(send, slp);
        replyInput = new android.widget.EditText(this);
        replyInput.setTextColor(Color.WHITE);
        replyInput.setHintTextColor(Color.TRANSPARENT);
        replyInput.setBackground(null);
        replyInput.setGravity(
                android.view.Gravity.CENTER);
        replyBar.addView(replyInput,
                new android.widget.LinearLayout
                        .LayoutParams(-1, -2));
        // 3.396: other side of the bubble -- most
        // recent message above the reply box.
        bubbleRecent396 =
                new android.widget.TextView(this);
        bubbleRecent396.setTextColor(Color.WHITE);
        bubbleRecent396.setGravity(
                android.view.Gravity.CENTER);
        bubbleRecent396.setPadding(24, 16, 24, 8);
        bubbleRecent396.setVisibility(View.GONE);
        replyBar.addView(bubbleRecent396, 0,
                new android.widget.LinearLayout
                        .LayoutParams(-1, -2));
        replyBar.setVisibility(View.GONE);
        android.widget.FrameLayout.LayoutParams blp =
                new android.widget.FrameLayout
                        .LayoutParams(-1, -2);
        blp.gravity = android.view.Gravity.BOTTOM;
        frame.addView(replyBar, blp);
        // 3.348 compose + sort in ring view too
        // (small icon buttons, top corners).
        android.widget.Button compose348 =
                new android.widget.Button(this);
        compose348.setText("\u270e New");
        compose348.setContentDescription("New message");
        compose348.setTextColor(Color.WHITE);
        // 3.392: opaque + bigger touch target,
        // brought to front -- transparent glyph
        // alone read as nothing there.
        compose348.setBackgroundColor(0xCC222222);
        compose348.setMinHeight(
                (int) (48 * getResources()
                        .getDisplayMetrics().density));
        compose348.setOnClickListener(v -> {
            try {
                StartupGuard.breadcrumb(this,
                        MessagesViews348.MARKER392
                        + " ring compose tap");
            } catch (Throwable ignored) {
            }
            android.content.Context dc = dialogContext();
            if (dc instanceof android.app.Activity) {
                MessagesViews348.showCompose(
                        (android.app.Activity) dc, null,
                        () -> loadConversations());
            } else {
                android.widget.Toast.makeText(this,
                        "Compose could not open here.",
                        android.widget.Toast.LENGTH_LONG)
                        .show();
            }
        });
        android.widget.FrameLayout.LayoutParams clp =
                new android.widget.FrameLayout
                        .LayoutParams(-2, -2);
        clp.gravity = android.view.Gravity.TOP
                | android.view.Gravity.START;
        frame.addView(compose348, clp);
        compose348.bringToFront();
        android.widget.Button sort348 =
                new android.widget.Button(this);
        sort348.setText("\u21c5");
        sort348.setContentDescription("Sort messages");
        sort348.setTextColor(Color.WHITE);
        sort348.setBackgroundColor(Color.TRANSPARENT);
        sort348.setOnClickListener(v -> {
            android.content.Context dc = dialogContext();
            if (dc instanceof android.app.Activity) {
                MessagesViews348.showSortPicker(
                        (android.app.Activity) dc,
                        () -> loadConversations());
            }
        });
        android.widget.FrameLayout.LayoutParams slp348 =
                new android.widget.FrameLayout
                        .LayoutParams(-2, -2);
        slp348.gravity = android.view.Gravity.TOP
                | android.view.Gravity.END;
        frame.addView(sort348, slp348);
        return frame;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (stackMode374) {
            RingZoom.setImmersive(
                    getWindow().getDecorView(),
                    true);
            startStackSensors374(this);
            if (stackPage374 != null) {
                stackPage374.onPageShown();
                if (pendingCompose374 != null) {
                    String[] pc = pendingCompose374;
                    pendingCompose374 = null;
                    stackPage374.openCompose(
                            pc[0], pc[1], pc[2]);
                }
            }
            return;
        }
        if (loaded && conversations.isEmpty()) {
            loaded = false;
            loadConversations();
        }
        // Nav + status bars hidden (3.183, Tim).
        RingZoom.setImmersive(view, true);
        startSensors();
        startAnimationLoop();
    }

    @Override
    protected void onPause() {
        if (stackMode374) {
            stopStackSensors374();
            if (stackPage374 != null) {
                stackPage374.onPageHidden();
            }
        }
        RingZoom.setImmersive(view, false);
        stopSensors();
        animating = false;
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        resetMidpoint("back-390");
        if (stackMode374) {
            if (stackPage374 == null
                    || !stackPage374
                            .onBackPressed()) {
                exitStack374("back-key");
            }
            return;
        }
        if (inThread && replyShown) {
            // 3.396: back from reply side returns
            // to the inflated log, not the ring.
            replyShown = false;
            if (replyBar != null) {
                replyBar.setVisibility(View.GONE);
            }
            resetMidpoint("bubble-reply-back-396");
            if (view != null) view.invalidate();
        } else if (inThread) {
            closeThread();
        } else {
            exitToMainRing("back-key");
        }
    }

    @Override
    protected void onDestroy() {
        stopStackSensors374();
        if (stackPage374 != null) {
            try {
                stackPage374.onPageDestroy();
            } catch (Throwable ignored) {}
            stackPage374 = null;
        }
        super.onDestroy();
    }

    /** Back from the messages ring returns to the
     *  MAIN ring open (3.203, Tim) — not home with
     *  the ring closed. Used by the below-24%
     *  pressure band and the Back key at ring level.
     *  Inside a conversation, back still returns to
     *  the messages ring first (closeThread). */
    private void exitToMainRing(String how) {
        StartupGuard.breadcrumb(this,
                "messages-ring-back-main-3.203 " + how);
        if (embedded) {
            // 3.283: built into the main ring --
            // remove the messages state from the
            // host window and reopen the main ring
            // in place (same activity, no finish,
            // no transition).
            android.app.Activity host = hostActivity;
            closeEmbedded();
            // 3.286: startActivity to the already-
            // resumed singleTask host delivered
            // onNewIntent only -- open_ring was
            // never consumed, ring did not
            // reopen, and the stale extra popped
            // it on a later unrelated resume.
            // Open in place; intent road only as
            // fallback.
            try {
                if (host != null) {
                    // 3.374: Messages selected.
                    AppMask.openMainRingMessages374(
                            host);
                }
            } catch (Throwable t) {
                try {
                    if (host != null) {
                        host.startActivity(AppMask
                                .mainRingMessagesIntent374(
                                        host));
                    }
                } catch (Throwable ignored) {
                }
            }
            return;
        }
        try {
            startActivity(AppMask
                    .mainRingMessagesIntent374(this));
        } catch (Throwable t) {
            StartupGuard.breadcrumb(this,
                    "messages-ring-back-main-3.203 "
                            + "launch failed " + t);
        }
        // 3.289 Recents: back/pressure exit
        // keeps the Messages task/entry and
        // state; only Close in Open apps /
        // system Recents removes it.
        moveTaskToBack(true);
        try {
            overridePendingTransition(0, 0);
        } catch (Throwable ignored) {
        }
    }

    // ---- SMS loading ----

    private boolean hasSmsPermission() {
        try {
            if (Build.VERSION.SDK_INT < 23
                    || checkSelfPermission(
                            Manifest.permission.READ_SMS)
                            == PackageManager
                                    .PERMISSION_GRANTED) {
                return true;
            }
            // 3.185: default SMS app may read provider
            // without READ_SMS grant (MessagesPage
            // smsAllowed); ring previously showed empty.
            String def = Telephony.Sms
                    .getDefaultSmsPackage(this);
            return def != null
                    && def.equals(getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean relaySyncKicked;

    private void loadConversations() {
        boolean allowed = hasSmsPermission();
        StartupGuard.breadcrumb(this,
                "messages-ring-load-3.185 allowed="
                        + allowed);
        if (!allowed) {
            try {
                if (Build.VERSION.SDK_INT >= 23) {
                    requestPerms(new String[]{
                            Manifest.permission.READ_SMS},
                            REQ_SMS);
                }
            } catch (Throwable ignored) {
            }
        }
        // Always try every source (3.185): SMS/MMS may
        // be readable as default SMS app, and the
        // notification feed needs no SMS permission.
        // Preloaded (3.211): folders show instantly
        // from cache; refresh runs behind them.
        List<Conversation> cached = preloadCache;
        if (cached != null && !cached.isEmpty()
                && conversations.isEmpty()) {
            conversations.addAll(cached);
            loaded = true;
            statusText = "";
        } else if (conversations.isEmpty()) {
            statusText = "Loading messages";
        }
        new Thread(() -> {
            List<Conversation> result = loadAll(this);
            preloadCache = result;
            preloadMs = SystemClock.uptimeMillis();
            StartupGuard.breadcrumb(this,
                    "messages-folder-ring-3.212 total="
                            + result.size());
            uiThread(() -> {
                conversations.clear();
                conversations.addAll(result);
                loaded = true;
                statusText = conversations.isEmpty()
                        ? (allowed ? "No messages"
                                : "SMS permission not granted")
                        : "";
                // 3.212: refresh behind the preload
                // must not snap tilt rotation back
                // to folder 0; keep focus, wrapped
                // to the refreshed count.
                int itemsNow = ringItemCount(
                        conversations.size());
                ringTarget = wrapFocus(ringTarget,
                        itemsNow);
                ringFocus = wrapFocus(ringFocus,
                        itemsNow);
                // 3.190: search/notification entry
                // carries openThreadAddress; focus and
                // open that conversation in the ring.
                try {
                    String want = getIntent() == null
                            ? null : getIntent()
                                    .getStringExtra(
                                            "openThreadAddress");
                    if (want != null && !want.isEmpty()) {
                        for (int k = 0;
                                k < conversations.size();
                                k++) {
                            if (addressMatches(want,
                                    conversations.get(k)
                                            .address)) {
                                // 3.212 (Tim): thread
                                // only after entering
                                // at 80-100%; search
                                // entry focuses the
                                // folder in the ring,
                                // it does not open
                                // the thread itself.
                                ringFocus = k;
                                ringTarget = k;
                                break;
                            }
                        }
                    }
                } catch (Throwable ignored) {}
                if (view != null) view.invalidate();
            });
        }, "message-ring-load").start();
        // 3.264: opening the ring pulls the
        // Control-number / BYO inboxes once, then
        // reloads so just-arrived relay mail shows
        // in the ring instead of only in the log.
        if (!relaySyncKicked) {
            relaySyncKicked = true;
            try {
                ByoSms.syncQuiet(this);
                SmsGateway386.pollQuiet(this);
                MmscIms.syncQuiet(this, () -> {
                    StartupGuard.breadcrumb(this,
                            "relay-messages-ring-3.264"
                                    + " open-sync done");
                    if (!isFinishing()) {
                        loadConversations();
                    }
                });
            } catch (Throwable ignored) {
            }
        }
    }

    /** 3.396: merge conversations for the same
     *  contact across sources into one bubble.
     *  Contact identity from ContactsContract
     *  phone/email/name when READ_CONTACTS is
     *  already granted; otherwise normalized
     *  name / email / phone grouping. Reply road
     *  follows the most recent message's source,
     *  with SMS/relay kept as fallback. */
    private static List<Conversation>
            groupByContact396(
                    android.content.Context ctx,
                    List<Conversation> in) {
        try {
            java.util.Map<String, String> byPhone =
                    new java.util.HashMap<>();
            java.util.Map<String, String> byEmail =
                    new java.util.HashMap<>();
            java.util.Map<String, String> byName =
                    new java.util.HashMap<>();
            java.util.Map<String, String> names =
                    new java.util.HashMap<>();
            boolean canRead = Build.VERSION.SDK_INT
                    < 23 || ctx.checkSelfPermission(
                            Manifest.permission
                                    .READ_CONTACTS)
                            == PackageManager
                                    .PERMISSION_GRANTED;
            if (canRead) {
                Cursor c = null;
                try {
                    c = ctx.getContentResolver().query(
                            android.provider
                                    .ContactsContract
                                    .CommonDataKinds
                                    .Phone.CONTENT_URI,
                            new String[]{
                                    android.provider
                                            .ContactsContract
                                            .CommonDataKinds
                                            .Phone.CONTACT_ID,
                                    android.provider
                                            .ContactsContract
                                            .CommonDataKinds
                                            .Phone.DISPLAY_NAME,
                                    android.provider
                                            .ContactsContract
                                            .CommonDataKinds
                                            .Phone.NUMBER},
                            null, null, null);
                    int rows = 0;
                    while (c != null && c.moveToNext()
                            && rows++ < 5000) {
                        String id = c.getString(0);
                        String nm = c.getString(1);
                        String ph = BubbleRing396
                                .phoneKey(c.getString(2));
                        if (id == null) continue;
                        if (!ph.isEmpty()) {
                            byPhone.put(ph, id);
                        }
                        if (nm != null) {
                            byName.put(BubbleRing396
                                    .normalizeName(nm),
                                    id);
                            names.put(id, nm);
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (c != null) {
                        try { c.close(); }
                        catch (Throwable ignored) {}
                    }
                }
                c = null;
                try {
                    c = ctx.getContentResolver().query(
                            android.provider
                                    .ContactsContract
                                    .CommonDataKinds
                                    .Email.CONTENT_URI,
                            new String[]{
                                    android.provider
                                            .ContactsContract
                                            .CommonDataKinds
                                            .Email.CONTACT_ID,
                                    android.provider
                                            .ContactsContract
                                            .CommonDataKinds
                                            .Email.DISPLAY_NAME,
                                    android.provider
                                            .ContactsContract
                                            .CommonDataKinds
                                            .Email.ADDRESS},
                            null, null, null);
                    int rows = 0;
                    while (c != null && c.moveToNext()
                            && rows++ < 5000) {
                        String id = c.getString(0);
                        String nm = c.getString(1);
                        String em = BubbleRing396
                                .emailOf(c.getString(2));
                        if (id == null) continue;
                        if (!em.isEmpty()) {
                            byEmail.put(em, id);
                        }
                        if (nm != null) {
                            byName.put(BubbleRing396
                                    .normalizeName(nm),
                                    id);
                            names.put(id, nm);
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (c != null) {
                        try { c.close(); }
                        catch (Throwable ignored) {}
                    }
                }
            }
            java.util.LinkedHashMap<String,
                    Conversation> out =
                    new java.util.LinkedHashMap<>();
            int merged = 0;
            for (Conversation conv : in) {
                String contactId = null;
                String em = BubbleRing396.emailOf(
                        conv.address);
                if (em.isEmpty()) {
                    em = BubbleRing396.emailOf(
                            conv.displayName);
                }
                String ph = BubbleRing396.phoneKey(
                        conv.address);
                if (!em.isEmpty()) {
                    contactId = byEmail.get(em);
                }
                if (contactId == null
                        && !ph.isEmpty()) {
                    contactId = byPhone.get(ph);
                }
                if (contactId == null
                        && conv.displayName != null) {
                    contactId = byName.get(
                            BubbleRing396
                                    .normalizeName(
                                            conv.displayName));
                }
                String key = BubbleRing396.groupKey(
                        contactId, conv.displayName,
                        conv.address);
                Conversation found = out.get(key);
                if (found == null) {
                    if (contactId != null
                            && names.get(contactId)
                                    != null) {
                        conv.displayName =
                                names.get(contactId);
                    }
                    if (conv.sources396.isEmpty()) {
                        conv.sources396.add(
                                BubbleRing396
                                        .sourceLabel(
                                                conv.sourcePkg,
                                                null,
                                                conv.origin));
                    }
                    out.put(key, conv);
                } else {
                    merged++;
                    found.messages.addAll(
                            conv.messages);
                    found.sources396.addAll(
                            conv.sources396);
                    if (found.sources396.isEmpty()) {
                        found.sources396.add(
                                BubbleRing396
                                        .sourceLabel(
                                                conv.sourcePkg,
                                                null,
                                                conv.origin));
                    }
                    if (found.smsAddress396 == null) {
                        found.smsAddress396 =
                                conv.smsAddress396;
                    }
                    if (found.relayKind == null
                            && conv.relayKind != null) {
                        found.relayKind =
                                conv.relayKind;
                        found.relayTo = conv.relayTo;
                    }
                    if (conv.latestDateMs
                            >= found.latestDateMs) {
                        found.latestDateMs =
                                conv.latestDateMs;
                        found.latestBody =
                                conv.latestBody;
                        // Reply via most recent
                        // source, in place.
                        found.replyVia396 =
                                conv.replyVia396;
                        found.notifKey396 =
                                conv.notifKey396;
                        if (conv.sourcePkg != null) {
                            found.sourcePkg =
                                    conv.sourcePkg;
                        }
                    }
                    if (found.displayName == null) {
                        found.displayName =
                                conv.displayName;
                    }
                }
            }
            List<Conversation> result =
                    new ArrayList<>(out.values());
            for (Conversation conv : result) {
                Collections.sort(conv.messages,
                        (a, b) -> Long.compare(
                                a.dateMs, b.dateMs));
            }
            StartupGuard.breadcrumb(ctx,
                    BubbleRing396.MARKER
                            + " group-by-contact in="
                            + in.size() + " bubbles="
                            + result.size()
                            + " merged=" + merged);
            return result;
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    BubbleRing396.MARKER
                            + " group failed " + t);
            return in;
        }
    }

    private static void mergeInto(
            List<Conversation> into,
            List<Conversation> add) {
        for (Conversation c : add) {
            Conversation found = null;
            for (Conversation e : into) {
                if (mergeKey(e.origin, e.relayKind,
                        e.address).equals(
                        mergeKey(c.origin,
                                c.relayKind,
                                c.address))) {
                    found = e;
                    break;
                }
            }
            if (found == null) {
                if (into.size() < MAX_CONVERSATIONS) {
                    into.add(c);
                }
            } else {
                if (found.displayName == null) {
                    found.displayName = c.displayName;
                }
                if (found.origin == null) {
                    found.origin = c.origin;
                }
                if (found.sourcePkg == null) {
                    found.sourcePkg = c.sourcePkg;
                }
                if (found.relayKind == null) {
                    found.relayKind = c.relayKind;
                    found.relayTo = c.relayTo;
                }
                found.messages.addAll(c.messages);
                Collections.sort(found.messages,
                        (a, b) -> Long.compare(a.dateMs,
                                b.dateMs));
                if (c.latestDateMs > found.latestDateMs) {
                    found.latestDateMs = c.latestDateMs;
                    found.latestBody = c.latestBody;
                }
            }
        }
    }

    // ---- 3.193 folder source icon + label ----

    private String defaultSmsPackage() {
        return defaultSmsPackage(this);
    }

    private static String defaultSmsPackage(
            android.content.Context ctx) {
        try {
            return Telephony.Sms
                    .getDefaultSmsPackage(ctx);
        } catch (Throwable t) {
            return null;
        }
    }

    private static final java.util.Map<String,
            String> contactCache =
            new java.util.HashMap<>();

    /**
     * Person's name for a number via PhoneLookup,
     * only when READ_CONTACTS is already granted
     * (never prompts from here); null -> the folder
     * label falls back to the phone number itself.
     * Called on the load thread.
     */
    private static String contactName(
            android.content.Context ctx,
            String address) {
        if (address == null || address.trim().isEmpty()) {
            return null;
        }
        if (contactCache.containsKey(address)) {
            return contactCache.get(address);
        }
        String name = null;
        Cursor c = null;
        try {
            if (Build.VERSION.SDK_INT < 23
                    || ctx.checkSelfPermission(
                            Manifest.permission
                                    .READ_CONTACTS)
                            == PackageManager
                                    .PERMISSION_GRANTED) {
                android.net.Uri uri = android.net.Uri
                        .withAppendedPath(
                                android.provider.ContactsContract
                                        .PhoneLookup
                                        .CONTENT_FILTER_URI,
                                android.net.Uri.encode(
                                        address));
                c = ctx.getContentResolver().query(uri,
                        new String[]{android.provider
                                .ContactsContract
                                .PhoneLookup.DISPLAY_NAME},
                        null, null, null);
                if (c != null && c.moveToFirst()) {
                    name = c.getString(0);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); }
                catch (Throwable ignored) {}
            }
        }
        contactCache.put(address, name);
        return name;
    }

    /** Real originating-app icon, cached; may be null. */
    private android.graphics.drawable.Drawable iconFor(
            String pkg) {
        return iconFor(this, pkg);
    }

    private static android.graphics.drawable.Drawable
            iconFor(android.content.Context ctx,
                    String pkg) {
        if (pkg == null || pkg.isEmpty()) return null;
        synchronized (iconCache) {
            if (iconCache.containsKey(pkg)) {
                return iconCache.get(pkg);
            }
        }
        android.graphics.drawable.Drawable icon = null;
        try {
            icon = ctx.getPackageManager()
                    .getApplicationIcon(pkg);
            if (icon != null) icon = icon.mutate();
        } catch (Throwable ignored) {
        }
        synchronized (iconCache) {
            iconCache.put(pkg, icon);
        }
        return icon;
    }

    /** Prefetch source icons on the load thread. */
    private static void prefetchIcons(
            android.content.Context ctx,
            List<Conversation> convs) {
        for (Conversation c : convs) {
            iconFor(ctx, c.sourcePkg);
        }
        iconFor(ctx, ctx.getPackageName());
        iconFor(ctx, defaultSmsPackage(ctx));
    }

    private int totalMessages() {
        int total = 0;
        for (Conversation c : conversations) {
            total += c.messages.size();
        }
        return total;
    }

    /** Open-all folder action: Finder Messages pane. */
    private void openAllMessages() {
        StartupGuard.breadcrumb(this,
                "messages-open-all-folder-3.193");
        FinderEmbed.openInFinder(this, "Messages");
    }

    private static List<Conversation> queryMms(
            android.content.Context ctx) {
        List<Conversation> out = new ArrayList<>();
        Cursor cursor = null;
        try {
            cursor = ctx.getContentResolver().query(
                    Telephony.Mms.CONTENT_URI,
                    new String[]{"_id", "sub", "date",
                            "msg_box"},
                    null, null, "date DESC");
            if (cursor == null) return out;
            Conversation conv = null;
            int rows = 0;
            while (cursor.moveToNext() && rows < 100) {
                rows++;
                if (conv == null) {
                    conv = new Conversation();
                    conv.address = "MMS";
                    conv.displayName = "MMS";
                    conv.origin = FinderFiles.ORIGIN_MMS;
                    conv.sourcePkg = defaultSmsPackage(ctx);
                    out.add(conv);
                }
                String sub = cursor.getString(1);
                Message m = new Message();
                m.body = sub == null || sub.isEmpty()
                        ? "Picture/group message" : sub;
                m.dateMs = cursor.getLong(2) * 1000L;
                m.sent = cursor.getInt(3) == 2;
                m.appKey390 = "mms";
                m.contact390 = "MMS";
                conv.messages.add(m);
                if (m.dateMs >= conv.latestDateMs) {
                    conv.latestDateMs = m.dateMs;
                    conv.latestBody = m.body;
                }
            }
            if (conv != null) {
                Collections.sort(conv.messages,
                        (a, b) -> Long.compare(a.dateMs,
                                b.dateMs));
            }
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    "messages-ring-mms-failed " + t);
        } finally {
            if (cursor != null) {
                try { cursor.close(); }
                catch (Throwable ignored) {}
            }
        }
        return out;
    }

    /** Control-number relay folders (3.264):
     *  MmscIms stored sms5/MMS/SIP, grouped by
     *  kind + sender like Finder. Folder icon is
     *  Control itself (source), label is contact
     *  name or the number/SIP sender. */
    private static List<Conversation> queryRelay(
            android.content.Context ctx) {
        Map<String, Conversation> byKey =
                new LinkedHashMap<>();
        try {
            for (MmscIms.Stored stored
                    : MmscIms.storedMessages(ctx)) {
                if (stored == null) continue;
                String from = stored.from == null
                        || stored.from.isEmpty()
                        ? "Control" : stored.from;
                String kind = stored.kind == null
                        || stored.kind.isEmpty()
                        ? "sms5" : stored.kind;
                String key = relayGroupKey(kind,
                        from);
                Conversation conv = byKey.get(key);
                if (conv == null) {
                    if (byKey.size()
                            >= MAX_CONVERSATIONS) {
                        continue;
                    }
                    conv = new Conversation();
                    conv.address = from;
                    conv.displayName =
                            contactName(ctx, from);
                    conv.origin = relayOrigin(kind);
                    conv.sourcePkg =
                            ctx.getPackageName();
                    conv.relayKind = kind;
                    conv.relayTo = from;
                    byKey.put(key, conv);
                }
                Message m = new Message();
                m.body = stored.body == null
                        ? "" : stored.body;
                m.dateMs = stored.time;
                m.sent = stored.mine;
                m.appKey390 = kind;
                m.contact390 = from;
                if (SmsGateway386.KIND
                        .equals(kind)) {
                    m.status386 = SmsGateway386
                            .bubbleStatus(stored);
                }
                conv.messages.add(m);
                if (m.dateMs >= conv.latestDateMs) {
                    conv.latestDateMs = m.dateMs;
                    conv.latestBody = m.body;
                }
            }
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    "relay-messages-ring-3.264"
                            + " failed " + t);
        }
        List<Conversation> out =
                new ArrayList<>(byKey.values());
        for (Conversation c : out) {
            Collections.sort(c.messages,
                    (a, b) -> Long.compare(a.dateMs,
                            b.dateMs));
        }
        return out;
    }

    /** BYO provider-number folders (3.264). */
    private static List<Conversation> queryByo(
            android.content.Context ctx) {
        Map<String, Conversation> byKey =
                new LinkedHashMap<>();
        try {
            for (ByoSms.Entry entry
                    : ByoSms.entries(ctx)) {
                if (entry == null) continue;
                String who = entry.mine
                        ? entry.to : entry.from;
                if (who == null || who.isEmpty()) {
                    who = "Your number";
                }
                String key = relayGroupKey("byo",
                        who);
                Conversation conv = byKey.get(key);
                if (conv == null) {
                    if (byKey.size()
                            >= MAX_CONVERSATIONS) {
                        continue;
                    }
                    conv = new Conversation();
                    conv.address = who;
                    conv.displayName =
                            contactName(ctx, who);
                    conv.origin =
                            FinderFiles.ORIGIN_BYO;
                    conv.sourcePkg =
                            ctx.getPackageName();
                    conv.relayKind = "byo";
                    conv.relayTo = who;
                    byKey.put(key, conv);
                }
                Message m = new Message();
                m.body = entry.body == null
                        ? "" : entry.body;
                m.dateMs = entry.time;
                m.sent = entry.mine;
                m.appKey390 = "byo-sms";
                m.contact390 = who;
                m.address390 = who;
                conv.messages.add(m);
                if (m.dateMs >= conv.latestDateMs) {
                    conv.latestDateMs = m.dateMs;
                    conv.latestBody = m.body;
                }
            }
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    "relay-messages-ring-3.264"
                            + " byo-failed " + t);
        }
        List<Conversation> out =
                new ArrayList<>(byKey.values());
        for (Conversation c : out) {
            Collections.sort(c.messages,
                    (a, b) -> Long.compare(a.dateMs,
                            b.dateMs));
        }
        return out;
    }

    private static List<Conversation>
            queryNotifications(
                    android.content.Context ctx) {
        Map<String, Conversation> byKey =
                new LinkedHashMap<>();
        try {
            for (NotificationFeedStore.Entry e
                    : NotificationFeedStore.list(ctx)) {
                // 3.263 (Tim): all messages
                // from all apps -- every
                // category, not only msg/email.
                if (!includeAppMessage(e.category,
                        e.pkg,
                        ctx.getPackageName())) {
                    continue;
                }
                if ((e.title == null || e.title.isEmpty())
                        && (e.text == null
                                || e.text.isEmpty())) {
                    continue;
                }
                String who = e.title == null
                        || e.title.isEmpty()
                        ? (e.f11app == null ? e.pkg : e.f11app)
                        : e.title;
                String key = e.pkg + "|" + who;
                Conversation conv = byKey.get(key);
                if (conv == null) {
                    if (byKey.size() >= MAX_CONVERSATIONS) {
                        continue;
                    }
                    conv = new Conversation();
                    conv.address = who;
                    conv.displayName = who;
                    conv.sourcePkg = e.pkg;
                    conv.notifKey396 = e.key;
                    conv.replyVia396 = "notif";
                    conv.sources396.add(BubbleRing396
                            .sourceLabel(e.pkg,
                                    e.category,
                                    null));
                    conv.origin = FinderFiles.originFor(
                            "app:" + e.pkg + ":" + who,
                            (e.f11app == null ? "" : e.f11app)
                                    + " " + e.category,
                            e.pkg, "");
                    byKey.put(key, conv);
                }
                Message m = new Message();
                m.body = e.text == null ? "" : e.text;
                m.dateMs = e.time;
                m.sent = false;
                m.appKey390 = e.pkg;
                m.contact390 = who;
                m.notifKey396 = e.key;
                m.source396 = BubbleRing396
                        .sourceLabel(e.pkg,
                                e.category, null);
                conv.notifKey396 = e.key;
                conv.messages.add(m);
                if (m.dateMs >= conv.latestDateMs) {
                    conv.latestDateMs = m.dateMs;
                    conv.latestBody = m.body;
                }
            }
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    "messages-ring-notif-failed " + t);
        }
        List<Conversation> out =
                new ArrayList<>(byKey.values());
        for (Conversation c : out) {
            Collections.sort(c.messages,
                    (a, b) -> Long.compare(a.dateMs,
                            b.dateMs));
        }
        return out;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
            String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,
                permissions, grantResults);
        if (requestCode == REQ_SMS
                && grantResults.length > 0
                && grantResults[0]
                        == PackageManager.PERMISSION_GRANTED) {
            loaded = false;
            loadConversations();
        }
    }

    /** Guarded provider query; empty list on any failure. */
    private static List<Conversation> querySms(
            android.content.Context ctx) {
        Map<String, Conversation> byKey =
                new LinkedHashMap<>();
        Cursor cursor = null;
        try {
            Uri uri = Telephony.Sms.CONTENT_URI;
            String[] projection = {
                    Telephony.Sms.THREAD_ID,
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE,
                    Telephony.Sms.TYPE};
            cursor = ctx.getContentResolver().query(uri,
                    projection, null, null,
                    Telephony.Sms.DATE + " DESC");
            if (cursor == null) return new ArrayList<>();
            int rows = 0;
            while (cursor.moveToNext()
                    && rows < MAX_ROWS) {
                rows++;
                long threadId = cursor.getLong(0);
                String address = cursor.getString(1);
                String body = cursor.getString(2);
                long date = cursor.getLong(3);
                int type = cursor.getInt(4);
                if (address == null) address = "Unknown";
                String key = threadId > 0
                        ? "t" + threadId : "a" + address;
                Conversation conv = byKey.get(key);
                if (conv == null) {
                    if (byKey.size()
                            >= MAX_CONVERSATIONS) {
                        continue;
                    }
                    conv = new Conversation();
                    conv.address = address;
                    conv.threadId = threadId;
                    conv.origin = FinderFiles.ORIGIN_SMS;
                    conv.smsAddress396 = address;
                    conv.replyVia396 = "sms";
                    conv.sources396.add("SMS");
                    conv.sourcePkg = defaultSmsPackage(ctx);
                    conv.displayName =
                            contactName(ctx, address);
                    conv.latestBody = body;
                    conv.latestDateMs = date;
                    byKey.put(key, conv);
                }
                Message m = new Message();
                m.body = body == null ? "" : body;
                m.dateMs = date;
                m.appKey390 = "sms";
                m.contact390 = address;
                m.address390 = address;
                m.sent = type
                        == Telephony.Sms.MESSAGE_TYPE_SENT
                        || type == Telephony.Sms
                                .MESSAGE_TYPE_OUTBOX
                        || type == Telephony.Sms
                                .MESSAGE_TYPE_QUEUED;
                conv.messages.add(m);
            }
        } catch (Throwable t) {
            StartupGuard.breadcrumb(ctx,
                    "messages-ring-sms-failed " + t);
            return new ArrayList<>();
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Throwable ignored) {
                }
            }
        }
        List<Conversation> out =
                new ArrayList<>(byKey.values());
        for (Conversation conv : out) {
            Collections.sort(conv.messages,
                    (a, b) -> Long.compare(a.dateMs,
                            b.dateMs));
        }
        Collections.sort(out, (a, b) -> Long.compare(
                b.latestDateMs, a.latestDateMs));
        return out;
    }

    // ---- thread open/close ----

    private void openThread(int index) {
        if (isOpenAllIndex(index, conversations.size())) {
            openAllMessages();
            return;
        }
        if (index < 0 || index >= conversations.size()) {
            return;
        }
        threadIndex = index;
        inThread = true;
        Conversation conv = conversations.get(index);
        // 3.193: conversation starts at the 50%
        // point on the most recent message; pull
        // closer zooms it bigger until it zooms past
        // to the reply keyboard, move away goes
        // through past messages.
        focus = focusTarget = Math.max(0,
                conv.messages.size() - 1);
        tiltOffset = 0f;
        dragOffset = 0f;
        StartupGuard.breadcrumb(this,
                "messages-thread-enter-3.212"
                        + " folder-zoom fraction="
                        + String.format(java.util
                                .Locale.US, "%.2f",
                                currentFraction()));
        resetMidpoint("conversation-enter");
        if (view != null) view.invalidate();
    }

    private void closeThread() {
        inThread = false;
        updateReplyKeyboard();
        threadIndex = -1;
        tiltOffset = 0f;
        dragOffset = 0f;
        // Menu change back to the folder ring also
        // resets to the 50% point (3.193).
        resetMidpoint("conversation-leave");
        if (view != null) view.invalidate();
    }

    /**
     * Reset pressure to the 50% point where the
     * phone is now (3.193, every menu change):
     * opening pressure = midpoint of the calibrated
     * range, face = opening - halfRange, ground =
     * opening + halfRange.
     */
    private void resetMidpoint(String reason) {
        depthFloat = 0f;
        depthShown = 0f;
        threadExitSinceMs = -1;
        bandsArmed = false;
        ringOpenGate.reset();
        ringBackGate.reset();
        // Baseline re-captures where the phone is;
        // until it lands the fraction reads 50%
        // (3.200), never a stale-baseline band.
        basePressure = Float.NaN;
        zeroBreadcrumbDone = false;
        stillness.reset();
        lastRoll = Float.NaN;
        lastPitchRaw = Float.NaN;
        // 3.351 (Tim): leaving a thread is a
        // back road -- baseline due leave+1s;
        // entering a thread keeps entry+1.5s.
        long delay351 = 0L; // 3.365 instant, no wait
        if (depthStepper != null) {
            depthStepper.resetZeroForFractionDelayed(
                    BASELINE_FRACTION, delay351,
                    SystemClock.uptimeMillis());
        }
        if (height != null) height.resetMidpoint();
        recalibratePitch();
        StartupGuard.breadcrumb(this,
                "pressure-midpoint-3.236 messages "
                        + RingZoom.baselineBackMarker351()
                        + " " + reason + " delayMs="
                        + delay351);
    }

    private void recalibratePitch() {
        basePitch = Float.NaN;
        baseRoll = Float.NaN;
        // 3.230 (Tim): tilt baseline 0 at open.
        // smoothPitch survived recalibrate, so
        // basePitch captured the STALE smoothed
        // pitch and delta went non-zero at rest
        // as the EMA caught up. Clear it too.
        smoothPitch = Float.NaN;
        smoothRoll = Float.NaN;
        perspectiveRollDeg = 0f;
        pitchFirstMs = -1;
    }

    /**
     * Live pressure fraction 0..1 (3.200): 50% at
     * the captured midpoint, 80-100% top band,
     * 24-0% back band. Pressure-anchored across
     * the capped effective range; fused depth is
     * only a fallback before the baseline lands.
     */
    private float currentFraction() {
        if (Float.isFinite(basePressure)
                && Float.isFinite(smoothPressure)
                && (depthStepper == null
                        || !depthStepper.zeroing())) {
            return pressureFraction(smoothPressure,
                    basePressure, effectiveRangeHpa,
                    pressureInvert);
        }
        float steps = RingZoom
                .itemsPerArmRange(this);
        float f = steps > 0f
                ? BASELINE_FRACTION
                        + depthShown / steps
                : BASELINE_FRACTION;
        return Math.max(0f, Math.min(1f, f));
    }

    private boolean zeroBreadcrumbDone;

    private void recalibrateSensors() {
        // Opening pressure = 50% point (3.193):
        // discard stale smoothed values and capture
        // the midpoint where the phone is at open.
        basePressure = Float.NaN;
        smoothPressure = Float.NaN;
        smoothPitch = Float.NaN;
        pressureFirstMs = -1;
        zeroBreadcrumbDone = false;
        depthFloat = 0f;
        depthShown = 0f;
        proxCm = Float.NaN;
        fusion = RingZoom.motionFusion(this);
        // Fusion steps must match message depth
        // steps (arm range / items), not 0.01 steps.
        fusion.stepsPerRange =
                RingZoom.itemsPerArmRange(this);
        // 3.200: cap effective range to a few
        // inches (calibrated ground->head made
        // 80%/24% unreachable) and disable the
        // pitch proxy in messages (it attenuated
        // fused depth toward zero on a raise).
        effectiveRangeHpa = messagesRangeHpa(
                RingZoom.armRangeHpa(this),
                RingZoom.pressureSensitivityX(this));
        StartupGuard.breadcrumb(this,
                "pressure-sensitivity-3.202 messages x="
                + RingZoom.pressureSensitivityX(this)
                + " rangeHpa=" + effectiveRangeHpa);
        pressureInvert =
                RingZoom.pressureInverted(this);
        lastPressureSampleMs = -1;
        float stepHpa = RingZoom.hpaPerItem(
                effectiveRangeHpa,
                RingZoom.itemsPerArmRange(this));
        height = RingZoom.heightFusion(this,
                stepHpa, effectiveRangeHpa, false);
        depthStepper = new RingZoom.DepthStepper(
                stepHpa, pressureInvert);
        // 3.236: messages ring open also waits
        // 2s before capturing the midpoint.
        depthStepper.resetZeroForFractionDelayed(
                BASELINE_FRACTION, 0L,
                SystemClock.uptimeMillis());
        StartupGuard.breadcrumb(this,
                "pressure-midpoint-3.193 messages"
                        + " ring-open");
        recalibratePitch();
    }

    // ---- sensors ----

    private void startSensors() {
        try {
            sensorManager = (SensorManager)
                    getSystemService(SENSOR_SERVICE);
            if (sensorManager == null) return;
            pressureSensor = sensorManager.getDefaultSensor(
                    Sensor.TYPE_PRESSURE);
            accelSensor = sensorManager
                    .getDefaultSensor(
                            Sensor.TYPE_ACCELEROMETER);
            proxSensor = sensorManager
                    .getDefaultSensor(
                            Sensor.TYPE_PROXIMITY);
            gravitySensor = sensorManager
                    .getDefaultSensor(
                            Sensor.TYPE_GRAVITY);
            gyroSensor = sensorManager
                    .getDefaultSensor(
                            Sensor.TYPE_GYROSCOPE);
            if (pressureSensor != null) {
                PressureResolution.registerFastest(
                        sensorManager, this,
                        pressureSensor);
            }
            if (accelSensor != null) {
                sensorManager.registerListener(this,
                        accelSensor,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            if (gravitySensor != null) {
                sensorManager.registerListener(this,
                        gravitySensor,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            if (gyroSensor != null) {
                sensorManager.registerListener(this,
                        gyroSensor,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            if (proxSensor != null) {
                sensorManager.registerListener(this,
                        proxSensor,
                        SensorManager.SENSOR_DELAY_GAME);
            }
            recalibrateSensors();
        } catch (Throwable ignored) {
        }
    }

    private void stopSensors() {
        try {
            if (sensorManager != null) {
                sensorManager.unregisterListener(this);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        try {
            if (event == null || event.values == null
                    || event.values.length == 0) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            int type = event.sensor.getType();
            if (type == Sensor.TYPE_PRESSURE) {
                float hpa = event.values[0];
                if (!Float.isFinite(hpa) || hpa < 300f
                        || hpa > 1200f) {
                    return;
                }
                // Time-based smoothing (3.200): a
                // fixed per-sample EMA is rate-
                // dependent -- at fastest pressure
                // rate it barely smooths, at slow
                // rate it lags the bands.
                if (Float.isNaN(smoothPressure)
                        || lastPressureSampleMs < 0) {
                    smoothPressure = hpa;
                } else {
                    long dtMs = Math.max(1L,
                            Math.min(250L, now
                                    - lastPressureSampleMs));
                    // 3.202: at 1000 the full span is
                    // ~0.0045 hPa, so average longer
                    // (320ms) -- sustained height
                    // moves the %, noise does not.
                    // 3.207: at 5000 scale the span
                    // is ~0.0009 hPa, average 400ms.
                    float tau = effectiveRangeHpa
                            >= 0.02f ? 200f
                            : effectiveRangeHpa >= 0.008f
                                    ? 260f
                            : effectiveRangeHpa >= 0.002f
                                    ? 320f : 400f;
                    float alpha = 1f - (float) Math.exp(
                            -dtMs / tau);
                    smoothPressure += (hpa
                            - smoothPressure) * alpha;
                }
                lastPressureSampleMs = now;
                if (pressureFirstMs < 0) {
                    pressureFirstMs = now;
                }
                if (height != null) {
                    height.onPressure(hpa, now);
                }
                if (depthStepper != null) {
                    boolean wasZeroing =
                            depthStepper.zeroing();
                    int dAction = depthStepper.onSample(
                            hpa, now);
                    if (wasZeroing
                            && !depthStepper.zeroing()
                            && height != null) {
                        height.resetMidpoint();
                        height.setMidpointPressure(
                                depthStepper.zeroValue());
                    }
                    if (!depthStepper.zeroing()) {
                        basePressure =
                                depthStepper.zeroValue();
                        if (!zeroBreadcrumbDone) {
                            zeroBreadcrumbDone = true;
                            StartupGuard.breadcrumb(this,
                                    "pressure-midpoint-3.193 "
                                    + "messages captured "
                                    + String.format(
                                            java.util
                                            .Locale.US,
                                            "%.3f hPa "
                                            + "samples=%d",
                                            depthStepper
                                                    .zeroValue(),
                                            depthStepper
                                                    .zeroSamples()));
                        }
                    }
                    float rawDepth =
                            depthStepper.depthFloat();
                    if (!depthStepper.zeroing()
                            && height != null) {
                        // Height fusion for display
                        // depth (3.194). No proximity
                        // blend (3.200): prox pinned
                        // "far" in normal use dragged
                        // fused depth down by up to
                        // half the range, making the
                        // 80% band unreachable. Band
                        // decisions use the pressure
                        // fraction (currentFraction).
                        rawDepth = height.depthSteps();
                        dAction = depthStepper
                                .onFusedSample(rawDepth,
                                        now);
                        rawDepth = depthStepper
                                .effectiveDepth();
                    }
                    // Stillness freeze (3.193): at
                    // rest hold the last depth instead
                    // of bouncing with sensor noise.
                    if (!(stillness.still()
                            && Math.abs(rawDepth
                                    - depthFloat) < 0.15f)) {
                        depthFloat = rawDepth;
                    }
                    // 3.200 (Tim): discrete depth-step
                    // actions no longer open/back the
                    // messages ring -- one step fired
                    // around 76%, before the top band.
                    // The selected conversation opens
                    // only at 80-100% sustained and
                    // the ring goes back only below
                    // 24% sustained, both in step()
                    // on the smoothed fraction. In a
                    // conversation the same bands are
                    // reply box / back to ring.
                    // (dAction still drives the
                    // stepper's rearm/drift anchor;
                    // it intentionally takes no ring
                    // action here.)
                    // 3.219: no invalidate here;
                    // animation loop redraws on
                    // vsync, extra invalidates
                    // made frames uneven.
                }
            } else if (type == Sensor.TYPE_PROXIMITY
                    && event.values.length > 0) {
                proxCm = event.values[0];
            } else if (type == Sensor.TYPE_GRAVITY
                    && event.values.length >= 3) {
                if (height != null) {
                    height.onGravity(event.values[0],
                            event.values[1],
                            event.values[2], now);
                }
            } else if (type == Sensor.TYPE_GYROSCOPE
                    && event.values.length >= 3) {
                if (height != null) {
                    height.onGyro(event.values[0],
                            event.values[1],
                            event.values[2], now);
                }
            } else if (type == Sensor.TYPE_ACCELEROMETER
                    && event.values.length >= 3) {
                if (height != null) {
                    height.onAccel(event.values[0],
                            event.values[1],
                            event.values[2], now);
                }
                float pitch = pitchDeg(event.values[0],
                        event.values[1], event.values[2]);
                float roll = RingZoom.rollDeg(
                        event.values[0], event.values[1],
                        event.values[2]);
                // 3.211 (Tim): rotation from the
                // tilt sensor (accelerometer pitch/
                // roll) directly, as before -- gyro
                // height-fusion pitch override made
                // rotation work worse. Height fusion
                // still feeds depth above.
                // Stillness gate (3.193): freeze
                // depth/tilt output at rest.
                float mag = (float) Math.sqrt(
                        event.values[0] * event.values[0]
                        + event.values[1]
                                * event.values[1]
                        + event.values[2]
                                * event.values[2]);
                float angleDelta =
                        Float.isNaN(lastPitchRaw) ? 1f
                        : Math.abs(pitch - lastPitchRaw);
                lastPitchRaw = pitch;
                RingZoom.noteBaselineMotion261(
                        pitch, roll, now);
                stillness.onSample(
                        Math.abs(mag - 9.81f),
                        angleDelta, now);
                // 3.219 smooth wheel (Tim): time-
                // based EMA (tau 90ms), not per-
                // sample 0.2 -- sensor rate changes
                // made the wheel speed jump.
                long accelDt = lastAccelMs < 0 ? 16L
                        : Math.max(1L, Math.min(100L,
                                now - lastAccelMs));
                lastAccelMs = now;
                float ema = RingZoom.smoothFactor(
                        accelDt, 90f);
                smoothPitch = Float.isNaN(smoothPitch)
                        ? pitch
                        : smoothPitch
                                + (pitch - smoothPitch)
                                        * ema;
                smoothRoll = Float.isNaN(smoothRoll)
                        ? roll
                        : smoothRoll
                                + (roll - smoothRoll)
                                        * ema;
                if (!stillness.still()
                        && !Float.isNaN(baseRoll)) {
                    float rollDelta = smoothRoll
                            - baseRoll;
                    if (Math.abs(rollDelta) < 1.5f) {
                        rollDelta = 0f;
                    }
                    float target = RingZoom
                            .perspectiveAngles(rollDelta,
                                    smoothPitch - basePitch,
                                    1.0)[0];
                    perspectiveRollDeg += (target
                            - perspectiveRollDeg) * 0.18f;
                }
                if (pitchFirstMs < 0) {
                    pitchFirstMs = now;
                    basePitch = smoothPitch;
                    baseRoll = smoothRoll;
                } else if (now - pitchFirstMs < 300L) {
                    basePitch += (smoothPitch - basePitch)
                            * 0.2f;
                    if (!Float.isNaN(smoothRoll)) {
                        baseRoll = Float.isNaN(baseRoll)
                                ? smoothRoll
                                : baseRoll + (smoothRoll
                                        - baseRoll) * 0.2f;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor,
                                  int accuracy) {}

    /** Tilt scrub velocity (offset only, 3.183). */
    private float scrubVelocity() {
        // 3.225: no stillness gate -- it trapped
        // slow tilts (same defect as ring
        // rotation, 3.212); tiltVelocity's 6deg
        // deadzone is the rest guard.
        float v = 0f;
        long now = SystemClock.uptimeMillis();
        if (!Float.isNaN(basePitch)
                && !Float.isNaN(smoothPitch)
                && pitchFirstMs >= 0
                && now - pitchFirstMs >= 300L) {
            v += tiltVelocity(smoothPitch - basePitch);
        }
        return Math.max(-8f, Math.min(8f, v));
    }

    // ---- animation loop ----

    private void startAnimationLoop() {
        if (animating || view == null) return;
        animating = true;
        final long[] last = {SystemClock.uptimeMillis()};
        final float[] lastSig = {Float.NaN};
        Runnable frame = new Runnable() {
            @Override
            public void run() {
                if (!animating) return;
                boolean settled = false;
                try {
                    long now = SystemClock.uptimeMillis();
                    float dt = Math.min(0.05f,
                            (now - last[0]) / 1000f);
                    last[0] = now;
                    step(dt);
                    // 3.283 perf: the loop used to
                    // invalidate full-screen every
                    // vsync forever, even settled.
                    // Skip the redraw when the shown
                    // state has not moved; sensor /
                    // touch handlers invalidate
                    // directly, and the slow poll
                    // below still catches drift,
                    // reply and status changes.
                    float sig = depthShown * 8f
                            + focus * 4f
                            + ringFocus * 4f
                            + perspectiveRollDeg * 0.05f
                            + (inThread ? 1000f : 0f)
                            + (replyShown ? 2000f : 0f)
                            + conversations.size()
                            + (loaded ? 0.5f : 0f);
                    settled = Float.isFinite(lastSig[0])
                            && Math.abs(sig - lastSig[0])
                                    < 0.0005f
                            && (depthStepper == null
                                    || !depthStepper
                                            .zeroing());
                    lastSig[0] = sig;
                    if (!settled) {
                        view.invalidate();
                    }
                } catch (Throwable ignored) {
                }
                if (animating) {
                    if (settled) {
                        view.postDelayed(this, 120L);
                    } else {
                        view.postOnAnimation(this);
                    }
                }
            }
        };
        view.postOnAnimation(frame);
    }

    private void step(float dt) {
        // Strong display smoothing (3.193): shown
        // depth eases toward measured depth, never
        // jumps with a single sample.
        depthShown += (depthFloat - depthShown)
                * RingZoom.smoothFactor(
                        Math.max(1L, (long) (dt * 1000f)),
                        140f);
        if (Math.abs(depthFloat - depthShown) < 0.002f) {
            depthShown = depthFloat;
        }
        if (bubbleOn396()) {
            bubbleStep396(dt);
            return;
        }
        if (inThread && threadIndex >= 0
                && threadIndex < conversations.size()) {
            int count = conversations.get(threadIndex)
                    .messages.size();
            // 50% midpoint (3.193): start most
            // recent; pull closer zooms bigger to
            // reply; move away through history.
            float fraction = currentFraction();
            if (midpointZone(fraction)) {
                bandsArmed = true;
            }
            // 3.225 (Tim: tilt go through message
            // history rather than pressure):
            // history focus is tilt-driven only.
            // Pressure keeps enter/reply/back
            // bands, folder zoom and text scale,
            // but no longer scrubs messages.
            // Start at newest; tilt back = older,
            // tilt forward = newer (tiltVelocity).
            float v = scrubVelocity();
            if (v != 0f) tiltOffset += v * dt;
            tiltOffset = Math.max(-(count - 1f),
                    Math.min(0f, tiltOffset));
            focusTarget = clampFocus(
                    (count - 1f) + tiltOffset
                            + dragOffset,
                    count);
            if (v == 0f) {
                float nearest = Math.round(focusTarget);
                if (Math.abs(nearest - focusTarget)
                        < 0.18f) {
                    focusTarget += (nearest - focusTarget)
                            * Math.min(1f, dt * 6f);
                }
            }
            focus += (focusTarget - focus)
                    * RingZoom.smoothFactor(
                            Math.max(1L,
                                    (long) (dt * 1000f)),
                            90f);
            if (Math.abs(focusTarget - focus) < 0.001f) {
                focus = focusTarget;
            }
            updateReplyKeyboard();
            // Push one step beyond the ground end,
            // sustained, leaves the folder (menu
            // change resets midpoint in closeThread).
            if (bandsArmed
                    && ringBackReadyFraction(fraction)
                    && !replyShown) {
                long now = SystemClock.uptimeMillis();
                if (threadExitSinceMs < 0) {
                    threadExitSinceMs = now;
                } else if (now - threadExitSinceMs
                        >= 500L) {
                    threadExitSinceMs = -1;
                    closeThread();
                }
            } else {
                threadExitSinceMs = -1;
            }
        } else {
            // Folder ring (incl. Open-all folder);
            // tilt rotates gently, stillness freezes.
            int items = ringItemCount(
                    conversations.size());
            // Tilt-sensor rotation restored (3.211,
            // Tim: worked better with tilt sensor):
            // accelerometer pitch delta past 4deg
            // deadzone -> items/sec (original
            // RingMath formula), speed smoothed,
            // snap to nearest folder at rest.
            float pitchDelta = Float.isNaN(basePitch)
                    || Float.isNaN(smoothPitch) ? 0f
                    : smoothPitch - basePitch;
            // 3.212 (Tim: messages aren't rotating
            // with tilt): the stillness gate trapped
            // slow tilts -- rotating slowly keeps
            // |accel| ~9.81 and per-sample angle
            // delta between its quiet/motion
            // thresholds, so still() never exited
            // and tilt speed was forced to 0. The
            // tilt-sensor formula's own 4deg
            // deadzone is the rest guard here.
            double tiltSpeed = RingZoom
                    .tiltSpeedFor(pitchDelta, this);
            if (tiltSpeed != 0.0
                    && !tiltBreadcrumbDone) {
                tiltBreadcrumbDone = true;
                StartupGuard.breadcrumb(this,
                        "messages-tilt-rotate-3.212"
                                + " pitchDelta="
                                + String.format(java.util
                                        .Locale.US,
                                        "%.1f",
                                        pitchDelta));
            }
            tiltSpeedSmooth += (tiltSpeed
                    - tiltSpeedSmooth)
                    * RingZoom.smoothFactor(
                            Math.max(1L,
                                    (long) (dt * 1000f)),
                            120f);
            // Hysteresis (3.219): start rotating
            // above 0.12, stop below 0.04, so
            // speed hovering at one threshold
            // cannot toggle rotate/snap and
            // judder the wheel.
            if (tiltRotating) {
                if (Math.abs(tiltSpeedSmooth)
                        < 0.04) {
                    tiltRotating = false;
                }
            } else if (Math.abs(tiltSpeedSmooth)
                    > 0.12) {
                tiltRotating = true;
            }
            if (tiltRotating) {
                // Wrap, never clamp (3.212): the
                // ring is a circle; clamping made
                // one tilt direction dead at
                // folder 0 / the last folder.
                ringTarget += (float) tiltSpeedSmooth
                        * dt;
                ringTiltBase = Math.round(ringTarget);
            } else {
                tiltSpeedSmooth = 0.0;
                float nearest = Math.round(ringTarget);
                ringTarget += (nearest - ringTarget)
                        * RingZoom.smoothFactor(
                                Math.max(1L, (long)
                                        (dt * 1000f)),
                                180f);
            }
            ringFocus += (ringTarget - ringFocus)
                    * RingZoom.smoothFactor(
                            Math.max(1L,
                                    (long) (dt * 1000f)),
                            90f);
            if (Math.abs(ringTarget - ringFocus)
                    < 0.001f) {
                ringFocus = ringTarget;
            }
            if (items > 0
                    && Math.abs(ringTarget)
                            > items * 4f) {
                float shift = (float) Math.floor(
                        ringTarget / items) * items;
                ringTarget -= shift;
                ringFocus -= shift;
                ringTiltBase -= shift;
            }
            if (midpointZone(currentFraction())) {
                bandsArmed = true;
            }
            // Pressure bands (Tim, 3.200): selected
            // conversation opens only at 80-100%
            // sustained; ring goes back only below
            // 24% sustained. Smoothed, drift-
            // anchored depthShown, so noise/drift
            // at rest (50% midpoint) can do
            // neither. Opening resets the baseline
            // to 50% (openThread/resetMidpoint),
            // so reply then needs a fresh pull to
            // 80-100% inside the conversation.
            long now = SystemClock.uptimeMillis();
            boolean zeroing = depthStepper != null
                    && depthStepper.zeroing();
            float fraction = currentFraction();
            if (ringOpenGate.update(bandsArmed
                            && !zeroing
                            && ringOpenReadyFraction(
                                    fraction),
                    now, BAND_SUSTAIN_MS)) {
                ringBackGate.reset();
                StartupGuard.breadcrumb(this,
                        "messages-ring-open-3.200"
                                + " fraction="
                                + String.format(
                                        java.util
                                                .Locale.US,
                                        "%.2f",
                                        fraction));
                openThread(focusedIndex(
                        ringTarget, items));
            } else if (ringBackGate.update(bandsArmed
                            && !zeroing
                            && ringBackReadyFraction(
                                    fraction),
                    now, BAND_SUSTAIN_MS)) {
                ringOpenGate.reset();
                StartupGuard.breadcrumb(this,
                        "messages-ring-back-3.200"
                                + " fraction="
                                + String.format(
                                        java.util
                                                .Locale.US,
                                        "%.2f",
                                        fraction));
                // 3.203 (Tim): back from the messages
                // ring returns to the main ring open.
                exitToMainRing("pressure-band");
            }
        }
    }

    /** 3.396 bubble interaction: tilt L/R moves
     *  through conversations (ring) and messages
     *  (inflated log); pull forward inflates /
     *  flips to reply side; push back deflates /
     *  exits. Pressure bands reuse the existing
     *  armed 80% open / below-24% back gates. */
    private void bubbleStep396(float dt) {
        float fraction = currentFraction();
        if (midpointZone(fraction)) {
            bandsArmed = true;
        }
        float rollDelta = Float.isNaN(baseRoll)
                || Float.isNaN(smoothRoll) ? 0f
                : smoothRoll - baseRoll;
        float vel = BubbleRing396.rollVelocity(
                rollDelta);
        long now = SystemClock.uptimeMillis();
        boolean zeroing = depthStepper != null
                && depthStepper.zeroing();
        if (inThread && threadIndex >= 0
                && threadIndex < conversations.size()) {
            int count = conversations.get(threadIndex)
                    .messages.size();
            if (!replyShown && vel != 0f) {
                focusTarget = clampFocus(
                        focusTarget + vel * dt, count);
            }
            if (vel == 0f) {
                float nearest = Math.round(focusTarget);
                if (Math.abs(nearest - focusTarget)
                        < 0.18f) {
                    focusTarget += (nearest
                            - focusTarget)
                            * Math.min(1f, dt * 6f);
                }
            }
            focus += (focusTarget - focus)
                    * RingZoom.smoothFactor(
                            Math.max(1L,
                                    (long) (dt * 1000f)),
                            90f);
            if (Math.abs(focusTarget - focus)
                    < 0.001f) {
                focus = focusTarget;
            }
            // Pull forward again: flip to reply
            // side (most recent + reply + keyboard).
            updateReplyKeyboard();
            // Push back deflates to the bubble ring.
            if (bandsArmed && !zeroing
                    && ringBackReadyFraction(fraction)
                    && !replyShown) {
                if (threadExitSinceMs < 0) {
                    threadExitSinceMs = now;
                } else if (now - threadExitSinceMs
                        >= 500L) {
                    threadExitSinceMs = -1;
                    closeThread();
                }
            } else {
                threadExitSinceMs = -1;
            }
            return;
        }
        // Bubble ring: tilt L/R rotates bubbles.
        int items = ringItemCount(
                conversations.size());
        if (vel != 0f) {
            ringTarget += vel * dt;
        } else {
            float nearest = Math.round(ringTarget);
            ringTarget += (nearest - ringTarget)
                    * RingZoom.smoothFactor(
                            Math.max(1L,
                                    (long) (dt * 1000f)),
                            180f);
        }
        ringFocus += (ringTarget - ringFocus)
                * RingZoom.smoothFactor(
                        Math.max(1L,
                                (long) (dt * 1000f)),
                        90f);
        if (Math.abs(ringTarget - ringFocus)
                < 0.001f) {
            ringFocus = ringTarget;
        }
        if (items > 0
                && Math.abs(ringTarget) > items * 4f) {
            float shift = (float) Math.floor(
                    ringTarget / items) * items;
            ringTarget -= shift;
            ringFocus -= shift;
        }
        // Pull forward inflates selected bubble
        // into its message log; push back exits.
        if (ringOpenGate.update(bandsArmed && !zeroing
                        && ringOpenReadyFraction(
                                fraction),
                now, BAND_SUSTAIN_MS)) {
            ringBackGate.reset();
            StartupGuard.breadcrumb(this,
                    BubbleRing396.MARKER
                            + " inflate fraction="
                            + String.format(
                                    java.util.Locale.US,
                                    "%.2f", fraction));
            openThread(focusedIndex(ringTarget,
                    items));
        } else if (ringBackGate.update(bandsArmed
                        && !zeroing
                        && ringBackReadyFraction(
                                fraction),
                now, BAND_SUSTAIN_MS)) {
            ringOpenGate.reset();
            exitToMainRing("bubble-pressure-back");
        }
    }

    private void updateReplyKeyboard() {
        float fraction = currentFraction();
        boolean show = replyKeyboardNext(replyShown,
                inThread, fraction)
                && (bandsArmed || replyShown);
        if (show == replyShown || replyBar == null) {
            return;
        }
        replyShown = show;
        replyBar.setVisibility(show ? View.VISIBLE
                : View.GONE);
        // 3.396 reply side shows most recent.
        try {
            if (bubbleRecent396 != null) {
                boolean bub = show && bubbleOn396()
                        && threadIndex >= 0
                        && threadIndex
                                < conversations.size();
                bubbleRecent396.setVisibility(bub
                        ? View.VISIBLE : View.GONE);
                if (bub) {
                    Conversation bc = conversations
                            .get(threadIndex);
                    String latest = bc.latestBody == null
                            ? "" : bc.latestBody;
                    bubbleRecent396.setText(
                            folderLabel(bc.displayName,
                                    bc.address)
                            + "\n" + latest);
                    replyInput.setHint("Reply\u2026");
                    replyInput.setHintTextColor(
                            Color.GRAY);
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            android.view.inputmethod.InputMethodManager
                    imm = (android.view.inputmethod
                            .InputMethodManager)
                            getSystemService(
                                    INPUT_METHOD_SERVICE);
            if (show) {
                replyInput.requestFocus();
                if (imm != null) {
                    imm.showSoftInput(replyInput,
                            android.view.inputmethod
                                    .InputMethodManager
                                    .SHOW_IMPLICIT);
                }
                StartupGuard.breadcrumb(this,
                        "messages-reply-keyboard-3.193"
                                + " zoomed-past shown");
            } else if (imm != null) {
                imm.hideSoftInputFromWindow(
                        replyInput.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Reply box at closest depth (3.185, Tim). */
    private void copyRingText(String value) {
        try {
            android.content.ClipboardManager cm =
                    (android.content
                            .ClipboardManager)
                            getSystemService(
                                    CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content
                        .ClipData.newPlainText(
                                "message", value));
            }
            android.widget.Toast.makeText(this,
                    value, android.widget.Toast
                            .LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    /** Categories present, in ring order,
     *  with first folder index each (3.234). */
    private List<String[]> categories() {
        List<String[]> out = new ArrayList<>();
        String last = null;
        for (int i = 0; i < conversations.size();
                i++) {
            String cat = categoryLabel(
                    conversations.get(i).origin);
            if (!cat.equals(last)) {
                out.add(new String[]{cat,
                        String.valueOf(i)});
                last = cat;
            }
        }
        return out;
    }


    /** 3.390 marker. */
    public static String removeAllMarker390() {
        return "ring-remove-all-3.390";
    }

    private static String deletedKey390(Message m) {
        String body = m.body == null ? "" : m.body;
        return m.dateMs + "|"
                + (m.appKey390 == null ? "" : m.appKey390)
                + "|" + (m.contact390 == null ? ""
                        : m.contact390)
                + "|" + (m.address390 == null ? ""
                        : m.address390)
                + "|" + body.hashCode();
    }

    private static void filterRemoved390(
            android.content.Context ctx,
            List<Conversation> result) {
        try {
            android.content.SharedPreferences prefs =
                    ctx.getSharedPreferences(
                            "control_prefs",
                            android.content.Context
                                    .MODE_PRIVATE);
            long clearedAt = prefs.getLong(
                    "ring_messages_cleared_at_390", 0L);
            java.util.Set<String> deleted =
                    prefs.getStringSet(
                            "messages_deleted_keys", null);
            if (clearedAt <= 0 && (deleted == null
                    || deleted.isEmpty())) {
                return;
            }
            for (Conversation c : result) {
                c.messages.removeIf(m ->
                        (clearedAt > 0
                                && m.dateMs <= clearedAt)
                        || (deleted != null
                                && deleted.contains(
                                        deletedKey390(m))));
                if (!c.messages.isEmpty()) {
                    Message last = c.messages.get(
                            c.messages.size() - 1);
                    c.latestDateMs = last.dateMs;
                    c.latestBody = last.body;
                }
            }
            result.removeIf(c -> c.messages.isEmpty());
        } catch (Throwable ignored) {
        }
    }

    /** Options menu: remove ALL messages
     *  (3.234, Tim). Exact-count confirm;
     *  provider rows deleted only when Control
     *  is default SMS app, refusal reported. */
    private void confirmRemoveAllMessages() {
        resetMidpoint("remove-all-confirm-390");
        final int total = totalMessages();
        final int threads = conversations.size();
        try {
            new android.app.AlertDialog.Builder(
                            dialogContext())
                    .setTitle("Remove all messages?")
                    .setMessage("Remove all "
                            + total + " message(s) in "
                            + threads
                            + " conversation(s)?\n\n"
                            + "Every source is cleared: "
                            + "texts, app messages, "
                            + "Control-number and "
                            + "gateway mail. SMS/MMS "
                            + "provider rows are deleted "
                            + "only if Control is the "
                            + "default SMS app; either "
                            + "way they stay removed in "
                            + "Control. Can't be undone.")
                    .setPositiveButton("Remove all",
                            (d, w) ->
                                    removeAllMessages())
                    .setNegativeButton("Cancel",
                            (d, w) -> resetMidpoint(
                                    "remove-all-cancel-390"))
                    .show();
        } catch (Throwable t) {
            android.widget.Toast.makeText(this,
                    "Remove all failed to open: " + t,
                    android.widget.Toast.LENGTH_LONG)
                    .show();
            resetMidpoint("remove-all-open-failed-390");
        }
    }

    private void removeAllMessages() {
        resetMidpoint("remove-all-start-390");
        // Snapshot identities before clearing stores.
        final List<Conversation> snapshot =
                new ArrayList<>(conversations);
        new Thread(() -> {
            int hidden = 0;
            int feed = 0;
            int relay = 0;
            int byo = 0;
            String providerNote;
            try {
                android.content.SharedPreferences prefs =
                        getSharedPreferences(
                                "control_prefs",
                                MODE_PRIVATE);
                java.util.Set<String> deleted =
                        new java.util.HashSet<>();
                java.util.Set<String> existing =
                        prefs.getStringSet(
                                "messages_deleted_keys",
                                null);
                if (existing != null) {
                    deleted.addAll(existing);
                }
                for (Conversation c : snapshot) {
                    for (Message m : c.messages) {
                        if (deleted.add(
                                deletedKey390(m))) {
                            hidden++;
                        }
                    }
                }
                long now = System.currentTimeMillis();
                prefs.edit()
                        .putStringSet(
                                "messages_deleted_keys",
                                deleted)
                        .putLong(
                                "ring_messages_cleared_at_390",
                                now)
                        .commit();
            } catch (Throwable t) {
                providerNote = "tombstone failed: " + t;
                finishRemoveAll390(providerNote);
                return;
            }
            try {
                feed = NotificationFeedStore
                        .count(this);
                NotificationFeedStore.clear(this);
            } catch (Throwable ignored) {
            }
            try {
                relay = MmscIms
                        .clearStoredMessages390(this);
            } catch (Throwable ignored) {
            }
            try {
                byo = ByoSms.clearEntries390(this);
            } catch (Throwable ignored) {
            }
            try {
                String def = Telephony.Sms
                        .getDefaultSmsPackage(this);
                if (def != null && def.equals(
                        getPackageName())) {
                    int n = getContentResolver()
                            .delete(Telephony.Sms
                                    .CONTENT_URI,
                                    null, null);
                    int m = getContentResolver()
                            .delete(Telephony.Mms
                                    .CONTENT_URI,
                                    null, null);
                    providerNote = (n + m)
                            + " provider row(s) deleted";
                } else {
                    providerNote = "provider rows kept "
                            + "on phone (not default SMS "
                            + "app), removed in Control";
                }
            } catch (Throwable t) {
                providerNote = "provider delete "
                        + "refused: " + t
                        + "; removed in Control";
            }
            StartupGuard.breadcrumb(this,
                    "ring-remove-all-3.390 hidden="
                            + hidden + " feed=" + feed
                            + " relay=" + relay
                            + " byo=" + byo);
            finishRemoveAll390("Removed all messages: "
                    + hidden + " hidden, " + feed
                    + " app, " + relay + " Control, "
                    + byo + " your-number; "
                    + providerNote);
        }, "ring-remove-all").start();
    }

    private void finishRemoveAll390(String msg) {
        preloadCache = null;
        preloadMs = 0L;
        uiThread(() -> {
            try {
                android.widget.Toast.makeText(
                        this, msg,
                        android.widget.Toast
                                .LENGTH_LONG)
                        .show();
            } catch (Throwable ignored) {
            }
            inThread = false;
            threadIndex = -1;
            ringFocus = 0f;
            ringTarget = 0f;
            conversations.clear();
            resetMidpoint("remove-all-done-390");
            loadConversations();
        });
    }

    private void confirmRingDelete(String what,
            Runnable go) {
        resetMidpoint("delete-confirm-390");
        try {
            new android.app.AlertDialog.Builder(
                            dialogContext())
                    .setTitle("Delete " + what + "?")
                    .setMessage("This deletes "
                            + what + " from the SMS "
                            + "provider. This can't "
                            + "be undone.")
                    .setPositiveButton("Delete",
                            (d, w) -> {
                                resetMidpoint(
                                        "delete-go-390");
                                go.run();
                            })
                    .setNegativeButton("Cancel",
                            (d, w) -> resetMidpoint(
                                    "delete-cancel-390"))
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private static String archiveKey(
            Conversation c) {
        return (c.sourcePkg == null ? ""
                : c.sourcePkg) + "|"
                + (c.address == null ? ""
                        : c.address);
    }

    private static java.util.Set<String>
            archivedAddresses(
                    android.content.Context ctx) {
        try {
            return ctx.getSharedPreferences(
                    "control_prefs",
                    android.content.Context
                            .MODE_PRIVATE)
                    .getStringSet(
                            "ring_archived_convs",
                            java.util.Collections
                                    .emptySet());
        } catch (Throwable ignored) {
            return java.util.Collections
                    .emptySet();
        }
    }

    /** Reply-row actions (3.263). */
    private void replyRowAction(int action) {
        try {
            if (threadIndex < 0 || threadIndex
                    >= conversations.size()) {
                return;
            }
            final Conversation conv =
                    conversations.get(threadIndex);
            String addr = conv.address == null
                    ? "" : conv.address.trim();
            switch (action) {
                case 0: // Call
                    if (!phoneLike(addr)) {
                        statusText =
                                "No number to call";
                        break;
                    }
                    android.widget.Toast.makeText(this, Dialer353.placeCallDirect(this, addr), 1).show();
                    break;
                case 1: // Reply
                    replyShown = true;
                    updateReplyKeyboard();
                    openReplyBox();
                    break;
                case 2: // Add contact
                    android.content.Intent add =
                            new android.content.Intent(
                                    android.content
                                            .Intent
                                            .ACTION_INSERT);
                    add.setType(android.provider
                            .ContactsContract.Contacts
                            .CONTENT_TYPE);
                    if (phoneLike(addr)) {
                        add.putExtra(android.provider
                                .ContactsContract
                                .Intents.Insert.PHONE,
                                addr);
                    }
                    add.putExtra(android.provider
                            .ContactsContract.Intents
                            .Insert.NAME,
                            folderLabel(
                                    conv.displayName,
                                    conv.address));
                    startActivity(add);
                    break;
                case 3: // Delete
                    confirmRingDelete(
                            "thread " + addr,
                            () -> FinderEmbed
                                    .deleteMessages(
                                            this, addr, 0,
                                            () -> {
                                                inThread =
                                                        false;
                                                threadIndex =
                                                        -1;
                                                loadConversations();
                                            }));
                    break;
                case 4: // Archive
                    java.util.Set<String> set =
                            new java.util.HashSet<>(
                                    archivedAddresses(
                                            this));
                    set.add(archiveKey(conv));
                    getSharedPreferences(
                            "control_prefs",
                            MODE_PRIVATE).edit()
                            .putStringSet(
                                    "ring_archived_convs",
                                    set)
                            .apply();
                    preloadCache = null;
                    inThread = false;
                    threadIndex = -1;
                    statusText = "Archived "
                            + folderLabel(
                                    conv.displayName,
                                    conv.address);
                    loadConversations();
                    break;
                default:
                    break;
            }
            StartupGuard.breadcrumb(this,
                    "reply-row-3.263 action="
                            + action);
            if (view != null) view.invalidate();
        } catch (Throwable t) {
            statusText = "Action failed";
            if (view != null) view.invalidate();
        }
    }

    private void openReplyBox() {
        try {
            if (threadIndex < 0
                    || threadIndex >= conversations.size()) {
                return;
            }
            final Conversation conv =
                    conversations.get(threadIndex);
            final android.widget.EditText input =
                    new android.widget.EditText(this);
            input.setHint("Reply");
            input.setTextColor(Color.WHITE);
            input.setHintTextColor(Color.GRAY);
            input.setBackgroundColor(Color.BLACK);
            new android.app.AlertDialog.Builder(
                            dialogContext())
                    .setTitle(conv.address)
                    .setView(input)
                    .setPositiveButton("Send",
                            (d, w) -> sendReply(conv,
                                    input.getText()
                                            .toString()))
                    .setNegativeButton("Cancel", null)
                    .show();
            StartupGuard.breadcrumb(this,
                    "messages-reply-box-3.185 opened");
        } catch (Throwable t) {
            StartupGuard.breadcrumb(this,
                    "messages-reply-box-3.185 failed " + t);
        }
    }

    private void sendReply(Conversation conv,
                           String body) {
        try {
            if (body == null || body.trim().isEmpty()) {
                return;
            }
            String addr = conv.address == null
                    ? "" : conv.address.trim();
            // 3.396 respond within: app/email
            // bubbles reply through the held
            // notification reply action (Messenger,
            // Gmail, WhatsApp, ...) without leaving
            // Messages. Expired action falls through
            // to relay/SMS roads below, said honestly.
            if ("notif".equals(conv.replyVia396)
                    && conv.notifKey396 != null) {
                try {
                    NotificationReplyActions
                            .refreshFromActive();
                    NotificationReplyActions.Held held =
                            NotificationReplyActions
                                    .getReply(
                                            conv.notifKey396);
                    if (held != null
                            && held.hasReplyAction()) {
                        String res =
                                NotificationReplyActions
                                        .send(this, held,
                                                body);
                        Message nm = new Message();
                        nm.body = body;
                        nm.dateMs = System
                                .currentTimeMillis();
                        nm.sent = true;
                        nm.source396 = "Reply";
                        conv.messages.add(nm);
                        conv.latestBody = body;
                        conv.latestDateMs = nm.dateMs;
                        focus = focusTarget =
                                conv.messages.size() - 1;
                        statusText = res == null
                                ? "Reply sent in place"
                                : res;
                        StartupGuard.breadcrumb(this,
                                BubbleRing396.MARKER
                                        + " notif-reply "
                                        + statusText);
                        if (view != null) {
                            view.invalidate();
                        }
                        return;
                    }
                    statusText = "App reply expired; "
                            + "trying SMS/relay road";
                } catch (Throwable t) {
                    statusText = "App reply failed: "
                            + t;
                }
            }
            // 3.396 merged bubble: SMS road uses the
            // contact's SMS address even when the
            // bubble label is a name/email.
            if (conv.relayKind == null
                    && conv.smsAddress396 != null
                    && !conv.smsAddress396.isEmpty()) {
                addr = conv.smsAddress396.trim();
            }
            // 3.264: Control-number / BYO folders
            // reply over the relay that delivered
            // them; a 5-digit Control number or SIP
            // sender cannot take carrier SMS.
            if (conv.relayKind != null) {
                String to = conv.relayTo == null
                        || conv.relayTo.isEmpty()
                        ? addr : conv.relayTo;
                Message m = new Message();
                m.body = body;
                m.dateMs =
                        System.currentTimeMillis();
                m.sent = true;
                conv.messages.add(m);
                conv.latestBody = body;
                conv.latestDateMs = m.dateMs;
                focus = focusTarget =
                        conv.messages.size() - 1;
                if (SmsGateway386.KIND
                        .equals(conv.relayKind)) {
                    // 3.386: gateway thread
                    // replies via sms_out even
                    // if service returned,
                    // unless mode Off/module
                    // off -> carrier SMS road.
                    if (SmsGateway386.shouldUse(
                            this, to, true)) {
                        SmsGateway386.send(this,
                                to, body,
                                result -> uiThread(
                                        () -> {
                            statusText = result;
                            if (view != null) {
                                view.invalidate();
                            }
                        }));
                    } else {
                        android.telephony
                                .SmsManager sms386 =
                                android.telephony
                                        .SmsManager
                                        .getDefault();
                        sms386.sendMultipartTextMessage(
                                to, null,
                                sms386.divideMessage(
                                        body),
                                null, null);
                        statusText = "Text sent";
                    }
                } else if ("byo".equals(conv.relayKind)) {
                    ByoSms.send(this, to, body,
                            new ByoSms.Cb<String>() {
                        @Override
                        public void ok(String v) {
                            StartupGuard.breadcrumb(
                                    MessageRingActivity
                                            .this,
                                    "relay-messages-ring"
                                            + "-3.264"
                                            + " byo-reply"
                                            + " sent");
                        }
                        @Override
                        public void err(String e) {
                            uiThread(() -> {
                                statusText =
                                        "Reply failed";
                                if (view != null) {
                                    view.invalidate();
                                }
                            });
                        }
                    });
                } else {
                    MmscIms.sendReply(this,
                            conv.relayKind, to, body,
                            result -> uiThread(
                                    () -> {
                        statusText = result;
                        StartupGuard.breadcrumb(
                                this,
                                "relay-messages-ring"
                                        + "-3.264 reply "
                                        + result);
                        if (view != null) {
                            view.invalidate();
                        }
                    }));
                }
                if (view != null) view.invalidate();
                return;
            }
            boolean phoneLike = addr.matches(
                    "[+0-9][0-9 ()-]{4,}");
            if (!phoneLike) {
                // 3.348 injected reply handler
                // (debuggable repack only), else
                // honest no-road status.
                if (conv.sourcePkg != null
                        && MessagesViews348
                                .injectedHandlerArmed(
                                        this,
                                        conv.sourcePkg)) {
                    MessagesViews348.sendInjectedReply(
                            this, conv.sourcePkg, addr,
                            body, (ok, msg) ->
                                    uiThread(() -> {
                        statusText = msg;
                        if (view != null) {
                            view.invalidate();
                        }
                    }));
                    statusText = "Sending via "
                            + "injected handler…";
                } else {
                    statusText = "Reply not available"
                            + " here (not a debuggable"
                            + " repack, no notification"
                            + " reply)";
                }
                if (view != null) view.invalidate();
                return;
            }
            if (SmsGateway386.shouldUse(this,
                    addr, SmsGateway386
                            .isGatewayThread(this,
                                    addr))) {
                Message gm = new Message();
                gm.body = body;
                gm.dateMs = System
                        .currentTimeMillis();
                gm.sent = true;
                gm.status386 = "SMS via "
                        + "gateway · sending";
                conv.messages.add(gm);
                conv.latestBody = body;
                conv.latestDateMs = gm.dateMs;
                focus = focusTarget =
                        conv.messages.size() - 1;
                SmsGateway386.send(this, addr,
                        body, result -> uiThread(
                                () -> {
                    statusText = result;
                    if (view != null) {
                        view.invalidate();
                    }
                }));
                if (view != null) view.invalidate();
                return;
            }
            android.telephony.SmsManager sms =
                    android.telephony.SmsManager
                            .getDefault();
            java.util.ArrayList<String> parts =
                    sms.divideMessage(body);
            sms.sendMultipartTextMessage(addr, null,
                    parts, null, null);
            Message m = new Message();
            m.body = body;
            m.dateMs = System.currentTimeMillis();
            m.sent = true;
            conv.messages.add(m);
            conv.latestBody = body;
            conv.latestDateMs = m.dateMs;
            focus = focusTarget =
                    conv.messages.size() - 1;
            StartupGuard.breadcrumb(this,
                    "messages-reply-box-3.185 sent");
            if (view != null) view.invalidate();
        } catch (Throwable t) {
            statusText = "Reply failed";
            StartupGuard.breadcrumb(this,
                    "messages-reply-box-3.185 send-failed "
                            + t);
            if (view != null) view.invalidate();
        }
    }

    // ---- view ----

    private final class RingView extends View {
        private final Paint text = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Paint reflectionPaint =
                new Paint(Paint.ANTI_ALIAS_FLAG);
        private float downX, downY, lastY, lastX;
        // 3.283 perf: reused perspective scratch,
        // no Camera/Matrix allocation per draw.
        private final Camera tiltCamera = new Camera();
        private final Matrix tiltMatrix = new Matrix();
        private long downMs, lastMoveMs;
        // 3.288: hands-off pin+pill refresh
        // clock (persistent without touch).
        private long labelFrame288Ms;
        private float pillCx289 = Float.NaN;
        private long pillLastMs289;
        private float scrollVel;
        // 3.396 end-of-conversation buttons.
        private final RectF bubbleDeleteRect396 =
                new RectF();
        private final RectF bubbleArchiveRect396 =
                new RectF();
        private boolean dragged;
        private boolean longPressFired;
        private final Runnable longPressRun =
                () -> {
                    if (!dragged) {
                        longPressFired = true;
                        onLongPress(downX, downY);
                    }
                };

        RingView() {
            super(MessageRingActivity.this);
            setBackgroundColor(Color.BLACK);
            text.setColor(Color.WHITE);
            stroke.setColor(Color.WHITE);
            stroke.setStyle(Paint.Style.STROKE);
            fill.setColor(Color.BLACK);
            fill.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            try {
                canvas.drawColor(Color.BLACK);
                if (bubbleOn396()) {
                    if (inThread && threadIndex >= 0
                            && threadIndex
                                    < conversations
                                            .size()) {
                        drawBubbleLog396(canvas);
                    } else {
                        drawBubbleRing396(canvas);
                    }
                    if (depthStepper != null
                            && depthStepper.zeroing()) {
                        postInvalidateOnAnimation();
                    }
                    return;
                }
                if (inThread && threadIndex >= 0
                        && threadIndex
                                < conversations.size()) {
                    drawThread(canvas);
                } else {
                    // 3.207 true-hologram reflection:
                    // mirrored fading ellipse below
                    // the folder ring, parallax from
                    // perspective roll. No center dot.
                    try {
                        float cx = getWidth() / 2f;
                        float cy = getHeight() / 2f;
                        float rx = Math.min(getWidth(),
                                getHeight()) * 0.38f;
                        float ry = rx * 1.15f;
                        // 3.219 (Tim): reflection
                        // fixed below the search
                        // bar area / bottom edge;
                        // does not move with ring
                        // or tilt, only reflects it.
                        float mirrorY = getHeight()
                                - dp(18f);
                        Paint rp = reflectionPaint;
                        rp.setStyle(Paint.Style.STROKE);
                        rp.setColor(0xFF35E0FF);
                        for (int layer = 4; layer >= 1;
                                layer--) {
                            float f = 1f
                                    + layer * 0.045f;
                            float squash = 0.30f
                                    - layer * 0.035f;
                            float ox = 0f;
                            float rcy = mirrorY
                                    + layer * ry * 0.045f;
                            // 3.228: brighter,
                            // thicker reflection.
                            rp.setStrokeWidth(Math.max(
                                    3f, 7f - layer));
                            rp.setAlpha(RingZoom
                                    .reflectionLineAlpha(
                                            255, layer));
                            canvas.drawOval(
                                    cx + ox - rx * f,
                                    rcy - ry * f * squash,
                                    cx + ox + rx * f,
                                    rcy + ry * f * squash,
                                    rp);
                            // 3.228: top rotation
                            // platform as well,
                            // mirrored to top band.
                            float topY = RingZoom
                                    .topPlatformY(
                                            getHeight(),
                                            mirrorY,
                                            getResources()
                                            .getDisplayMetrics()
                                            .density);
                            float tcy = topY - layer
                                    * ry * 0.045f;
                            canvas.drawOval(
                                    cx + ox - rx * f,
                                    tcy - ry * f * squash,
                                    cx + ox + rx * f,
                                    tcy + ry * f * squash,
                                    rp);
                        }
                    } catch (Throwable ignored) {
                    }
                    // 3.212 (Tim: shows the thread
                    // without going into that
                    // message): folders ring draws
                    // ONLY in the ring; inside a
                    // conversation only the thread
                    // draws. This block used to run
                    // unconditionally, painting the
                    // folder ring over the thread.
                    // 3.205: left/right tilt changes
                    // perspective (Camera rotateY);
                    // up/down tilt rotates the ring
                    // (pitch in step()), never this.
                    int save = canvas.save();
                    try {
                        if (Math.abs(perspectiveRollDeg)
                                >= 0.05f) {
                            Camera camera = tiltCamera;
                            camera.save();
                            // 3.207: closer camera,
                            // icons shift more.
                            camera.setLocation(0f, 0f,
                                    -8f);
                            camera.rotateY(
                                    perspectiveRollDeg);
                            Matrix matrix = tiltMatrix;
                            camera.getMatrix(matrix);
                            camera.restore();
                            float cx = getWidth() / 2f;
                            float cy = getHeight() / 2f;
                            matrix.preTranslate(-cx, -cy);
                            matrix.postTranslate(cx, cy);
                            canvas.concat(matrix);
                        }
                        drawRing(canvas);
                    } finally {
                        canvas.restoreToCount(save);
                    }
                    // 3.234 (Tim): categories above
                    // the slider, slider scrolls
                    // the ring by touch.
                    drawCategoriesSlider(canvas);
                }
                if (depthStepper != null
                        && depthStepper.zeroing()) {
                    // Setting the 50% point: pulsing
                    // outline only, no text outside a
                    // folder (3.193).
                    postInvalidateOnAnimation();
                }
            } catch (Throwable ignored) {
            }
        }

        private float dp(float v) {
            return v * getResources().getDisplayMetrics()
                    .density;
        }

        // -- folder drawing (3.193, Tim) --
        // Everything is portrayed by the folder
        // itself: source icon + name/number label +
        // badge count, all ON/INSIDE the folder.
        // No text outside the folder.

        /** 3.292: draw a catalog custom
         *  icon on canvas. False means the
         *  module is OFF/unavailable and the
         *  caller must use its prior emoji
         *  rendering exactly. */
        private boolean drawCustomIcon292(
                Canvas canvas, String key,
                float cx, float cy, float size,
                int alpha, int color,
                int badgeColor) {
            try {
                if (key == null
                        || !CustomIcons291.enabled(
                                getContext())) {
                    return false;
                }
                CustomIcons291.ensureDynamic(
                        getContext(), key);
                Paint p = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
                p.setColor(color);
                p.setAlpha(Math.max(0,
                        Math.min(255, alpha)));
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(
                        Paint.Cap.ROUND);
                p.setStrokeJoin(
                        Paint.Join.ROUND);
                p.setStrokeWidth(Math.max(1.2f,
                        size * 0.07f));
                int badge = (badgeColor
                        & 0x00FFFFFF)
                        | (Math.max(0, Math.min(
                                255, alpha)) << 24);
                CustomIcons291.drawIcon(canvas,
                        key,
                        CustomIcons291.glyphOf(
                                key, 18),
                        cx, cy, size, p, badge);
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }

        private void drawFolder(Canvas canvas,
                float cx, float cy, float w, float h,
                int alpha, boolean focused,
                android.graphics.drawable.Drawable icon,
                String glyph, String label, int badge,
                String iconKey) {
            float left = cx - w / 2f;
            float top = cy - h / 2f;
            float tabH = h * 0.16f;
            float tabW = w * 0.45f;
            float r = Math.min(w, h) * 0.10f;
            boolean zeroing = depthStepper != null
                    && depthStepper.zeroing();
            float pulse = zeroing && focused
                    ? 1f + 0.8f * (float) Math.abs(
                            Math.sin(SystemClock
                                    .uptimeMillis()
                                    / 220.0))
                    : 1f;
            // Folder body + tab: black fill, white
            // outline (thicker/pulsing when focused
            // or while the 50% point is capturing).
            fill.setColor(Color.BLACK);
            fill.setAlpha(alpha);
            rect.set(left, top + tabH * 0.55f,
                    left + w, top + h);
            canvas.drawRoundRect(rect, r, r, fill);
            rect.set(left, top, left + tabW,
                    top + tabH);
            canvas.drawRoundRect(rect, r, r, fill);
            // 3.223 (Tim): pink/yellow/blue
            // outline layers on the folder icon,
            // each colour on its own axis,
            // shifting with tilt roll like the
            // thread text and ring icons.
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(dp(focused ? 2.2f
                    : 1.4f) * pulse);
            float dens = getResources()
                    .getDisplayMetrics().density;
            // 3.238: folder traces in depth
            // -- blue back, yellow middle,
            // pink front exact edge.
            for (int c = 2; c >= 0; c--) {
                float[] off = RingZoom
                        .outlineDepthOffset(c,
                                perspectiveRollDeg,
                                dens,
                                focused ? 1f : 0.5f);
                stroke.setColor(RingZoom
                        .iconOutlineColor(c));
                stroke.setAlpha(RingZoom
                        .outlineDepthAlpha(
                                Math.min(alpha, 205),
                                c));
                rect.set(left + off[0],
                        top + tabH * 0.55f + off[1],
                        left + w + off[0],
                        top + h + off[1]);
                canvas.drawRoundRect(rect, r, r,
                        stroke);
                rect.set(left + off[0],
                        top + off[1],
                        left + tabW + off[0],
                        top + tabH + off[1]);
                canvas.drawRoundRect(rect, r, r,
                        stroke);
            }
            stroke.setColor(Color.WHITE);
            stroke.setAlpha(alpha);
            stroke.setStrokeWidth(dp(focused ? 3f : 1.6f)
                    * pulse);
            rect.set(left, top + tabH * 0.55f,
                    left + w, top + h);
            canvas.drawRoundRect(rect, r, r, stroke);
            rect.set(left, top, left + tabW,
                    top + tabH);
            canvas.drawRoundRect(rect, r, r, stroke);
            // Source icon inside the folder, upper
            // centre: real originating-app icon when
            // available, else the origin glyph.
            float iconSize = Math.min(w, h) * 0.34f;
            float iconCx = cx;
            float iconCy = top + h * 0.38f;
            if (icon != null) {
                icon.setAlpha(alpha);
                icon.setBounds(
                        Math.round(iconCx - iconSize / 2f),
                        Math.round(iconCy - iconSize / 2f),
                        Math.round(iconCx + iconSize / 2f),
                        Math.round(iconCy + iconSize / 2f));
                icon.draw(canvas);
            } else if (!drawCustomIcon292(canvas,
                    iconKey, iconCx, iconCy,
                    iconSize, alpha, Color.WHITE,
                    0xFF35E0FF)) {
                text.setTextSize(iconSize);
                text.setTextAlign(Paint.Align.CENTER);
                text.setColor(Color.WHITE);
                text.setAlpha(alpha);
                canvas.drawText(glyph == null ? "" : glyph,
                        iconCx,
                        iconCy + iconSize * 0.36f, text);
            }
            // Label inside the folder, lower centre:
            // person's name or phone number, max
            // two lines, clipped to the folder.
            float labelSize = Math.max(dp(9f),
                    h * 0.135f);
            text.setTextSize(labelSize);
            text.setTextAlign(Paint.Align.CENTER);
            text.setColor(Color.WHITE);
            text.setAlpha(alpha);
            List<String> lines = wrapLines(
                    label == null ? "" : label, text,
                    w * 0.88f);
            int shown = Math.min(lines.size(), 2);
            float lineH = labelSize * 1.2f;
            float ty = top + h * (focused
                            ? 0.65f : 0.70f)
                    - (shown - 1) * lineH / 2f
                    + labelSize * 0.35f;
            for (int i = 0; i < shown; i++) {
                canvas.drawText(lines.get(i), cx, ty,
                        text);
                ty += lineH;
            }
            // Badge count on the folder's top-right
            // corner: how many messages are in it.
            String badgeText = badgeLabel(badge);
            float badgeR = Math.max(dp(11f),
                    h * 0.14f);
            float badgeCx = left + w - badgeR * 0.55f;
            float badgeCy = top + tabH * 0.55f;
            // 3.248: raised badge with depth.
            BadgeDepth.drawCircle(canvas, badgeCx, badgeCy,
                    badgeR, Color.argb(alpha, 255, 255, 255));
            text.setColor(Color.BLACK);
            text.setAlpha(alpha);
            text.setTextSize(badgeR
                    * (badgeText.length() > 2
                            ? 0.85f : 1.05f));
            text.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(badgeText, badgeCx,
                    badgeCy + badgeR * 0.36f, text);
            text.setColor(Color.WHITE);
            // 3.211 (Tim): ring folder shows ONLY
            // source icon, name/number label and
            // badge count -- no message text, no
            // pressure %; message text lives only
            // inside the selected conversation.
        }

        // -- conversation folder ring --

        // 3.234 categories + slider geometry,
        // recorded at draw for touch.
        private final List<RectF> chipRects =
                new ArrayList<>();
        private final List<Integer> chipIndex =
                new ArrayList<>();
        private float sliderTop, sliderBottom;
        private float sliderLeft, sliderRight;
        private boolean sliderDrag;

        /** 3.287 category chip icons (was
         *  text-only chips). */
        private String chipIcon287(String label) {
            if (label == null) return "\u2022";
            if (label.contains("Group")) {
                return "\uD83D\uDC65";
            }
            if (label.contains("relay")) {
                return "\uD83D\uDEE1";
            }
            if (label.contains("Mesh")) {
                return "\uD83D\uDD78";
            }
            if (label.contains("Walkie")) {
                return "\uD83D\uDCFB";
            }
            if (label.contains("Email")) {
                return "\u2709";
            }
            if (label.contains("MMS")) {
                return "\uD83D\uDDBC";
            }
            if (label.contains("SIP")) {
                return "\u260E";
            }
            if (label.contains("Your number")) {
                return "\uD83D\uDCF1";
            }
            if (label.contains("App")) {
                return "\uD83D\uDCF2";
            }
            if (label.contains("SMS")
                    || label.contains("RCS")) {
                return "\uD83D\uDCAC";
            }
            return "\u2022";
        }

        private void drawCategoriesSlider(
                Canvas canvas) {
            // 3.288: pin+pill persistent
            // hands-off at folder level; inside
            // a thread no slider/pill/pin over
            // message text (caller already
            // folder-only, gate explicit here).
            // Touch is never a visibility input.
            if (!RingZoom.pinPillVisible288(
                    true, inThread, false,
                    false)) {
                return;
            }
            int count = ringItemCount(
                    conversations.size());
            float margin = dp(16f);
            sliderLeft = margin;
            sliderRight = getWidth() - margin;
            sliderBottom = getHeight() - dp(28f);
            sliderTop = sliderBottom - dp(34f);
            // Slider track + thumb at focus.
            fill.setColor(0xFF222222);
            fill.setAlpha(255);
            rect.set(sliderLeft, sliderTop,
                    sliderRight, sliderBottom);
            canvas.drawRoundRect(rect, dp(17f),
                    dp(17f), fill);
            int focused = focusedIndex(ringFocus,
                    count);
            float frac = sliderFraction(
                    focused, count);
            float thumbX = sliderLeft + frac
                    * (sliderRight - sliderLeft);
            fill.setColor(Color.WHITE);
            canvas.drawCircle(thumbX,
                    (sliderTop + sliderBottom) / 2f,
                    dp(11f), fill);
            // 3.287 (Tim: All-apps label style
            // for all menu levels): focused
            // folder label as compact dark pill
            // sized to text above the slider,
            // following the thumb, pin circle
            // above it with the source-app icon
            // (initial fallback). Folder level
            // only -- inside a message no pill
            // over the thread text. Category
            // chips shift up clear of the stack.
            String label = conversations.isEmpty()
                    ? "Messages"
                    : isOpenAllIndex(focused,
                            conversations.size())
                    ? "Open all messages"
                    : folderLabel(conversations
                            .get(focused).displayName,
                            conversations
                                    .get(focused)
                                    .address);
            android.graphics.drawable.Drawable
                    pinIcon = conversations.isEmpty()
                    ? iconFor(defaultSmsPackage())
                    : isOpenAllIndex(focused,
                            conversations.size())
                    ? iconFor(getPackageName())
                    : iconFor(conversations
                            .get(focused).sourcePkg);
            float dens = getResources()
                    .getDisplayMetrics().density;
            float pillScale289 = RingZoom
                    .labelSizeScale289(
                            getContext());
            text.setTextSize(dp(17f)
                    * pillScale289);
            text.setFakeBoldText(true);
            text.setTextAlign(Paint.Align.CENTER);
            float tw = text.measureText(label);
            float pillW = RingZoom
                    .labelPillWidth287(tw, dens,
                            getWidth());
            float pillH = dp(34f)
                    * pillScale289;
            float pillBottom = sliderTop - dp(10f);
            // 3.289 detach/centre: slider
            // touch = pill attached at thumb
            // under pin; released = pin
            // hidden, pill glides to centre
            // above the slider.
            boolean labelPinOn289 = Modules
                    .isEnabled(getContext(),
                            Modules.LABEL_PIN);
            float pillTarget289 = RingZoom
                    .pillTargetCx289(
                            sliderDrag
                                    && labelPinOn289,
                            thumbX, getWidth(),
                            pillW, dens);
            long pillNow289 = android.os
                    .SystemClock.uptimeMillis();
            pillCx289 = RingZoom.pillStep289(
                    pillCx289, pillTarget289,
                    pillLastMs289 > 0L
                            ? pillNow289
                                    - pillLastMs289
                            : 16L,
                    getWidth());
            pillLastMs289 = pillNow289;
            if (Math.abs(pillCx289
                    - pillTarget289) > 1f) {
                postInvalidateOnAnimation();
            }
            float pillCx = pillCx289;
            int accent = RingZoom.spectrumColor(
                    focused, count);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setColor(accent);
            stroke.setAlpha(190);
            stroke.setStrokeWidth(Math.max(
                    1.5f, dp(2f)));
            if (sliderDrag && labelPinOn289) {
                canvas.drawLine(pillCx,
                        pillBottom, thumbX,
                        sliderTop + dp(2f),
                        stroke);
            }
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.BLACK);
            fill.setAlpha(210);
            rect.set(pillCx - pillW / 2f,
                    pillBottom - pillH,
                    pillCx + pillW / 2f,
                    pillBottom);
            canvas.drawRoundRect(rect, pillH / 2f,
                    pillH / 2f, fill);
            stroke.setColor(accent);
            stroke.setAlpha(255);
            stroke.setStrokeWidth(Math.max(
                    1f, dp(1.6f)));
            canvas.drawRoundRect(rect, pillH / 2f,
                    pillH / 2f, stroke);
            String shown = label;
            float avail = pillW - dp(32f);
            if (tw > avail && avail > 0f) {
                int fit = text.breakText(label,
                        true, avail, null);
                if (fit > 1
                        && fit < label.length()) {
                    shown = label.substring(
                            0, fit - 1) + "\u2026";
                }
            }
            text.setColor(Color.WHITE);
            text.setAlpha(255);
            canvas.drawText(shown, pillCx,
                    pillBottom - pillH / 2f
                            + dp(6f), text);
            text.setFakeBoldText(false);
            // 3.289 FINAL (Tim): pill
            // persistent, pin ONLY while
            // touching the slide area
            // (sliderDrag). Tilt/volume
            // update the pill, pin hidden.
            float labelScale289 = RingZoom
                    .labelSizeScale289(
                            getContext());
            if (sliderDrag && labelPinOn289) {
            float pinR = dp(26f)
                    * labelScale289;
            float pinCx = Math.max(
                    pinR + dp(8f),
                    Math.min(getWidth() - pinR
                            - dp(8f), thumbX));
            float pinCy = pillBottom - pillH
                    - dp(6f) - pinR;
            // 3.289 pin tilts with the ring
            // plane: same Camera rotateY(
            // perspectiveRollDeg) z=-8 about
            // the pin centre; pill stays flat.
            int pinSave289 = canvas.save();
            if (Math.abs(RingZoom.pinTiltDeg289(
                    perspectiveRollDeg))
                    >= 0.05f) {
                Camera camera = tiltCamera;
                camera.save();
                camera.setLocation(0f, 0f, -8f);
                camera.rotateY(RingZoom
                        .pinTiltDeg289(
                                perspectiveRollDeg));
                Matrix matrix = tiltMatrix;
                matrix.reset();
                camera.getMatrix(matrix);
                camera.restore();
                matrix.preTranslate(-pinCx,
                        -pinCy);
                matrix.postTranslate(pinCx,
                        pinCy);
                canvas.concat(matrix);
            }
            // 3.289 dark disc + accent
            // outline (blank-disc fix).
            fill.setColor(RingZoom
                    .pinDiscColor289());
            canvas.drawCircle(pinCx, pinCy,
                    pinR, fill);
            stroke.setColor(accent);
            stroke.setAlpha(255);
            stroke.setStrokeWidth(Math.max(
                    1.5f, dp(2.5f)));
            canvas.drawCircle(pinCx, pinCy,
                    pinR, stroke);
            if (pinIcon != null) {
                int save = canvas.save();
                try {
                    android.graphics.Path clip =
                            new android.graphics
                                    .Path();
                    clip.addCircle(pinCx, pinCy,
                            pinR - dp(2f),
                            android.graphics.Path
                                    .Direction.CW);
                    canvas.clipPath(clip);
                    float inset = pinR * 0.20f;
                    pinIcon.setAlpha(255);
                    pinIcon.setBounds(
                            Math.round(pinCx - pinR
                                    + inset),
                            Math.round(pinCy - pinR
                                    + inset),
                            Math.round(pinCx + pinR
                                    - inset),
                            Math.round(pinCy + pinR
                                    - inset));
                    pinIcon.draw(canvas);
                } finally {
                    canvas.restoreToCount(save);
                    try {
                        pinIcon.setAlpha(255);
                    } catch (Throwable ignored) {
                    }
                }
            } else {
                text.setColor(Color.WHITE);
                text.setFakeBoldText(true);
                text.setTextSize(pinR * 1.05f);
                canvas.drawText(RingZoom
                        .pinInitial287(label),
                        pinCx,
                        pinCy + pinR * 0.38f, text);
                text.setFakeBoldText(false);
                text.setColor(Color.WHITE);
            }
            canvas.restoreToCount(pinSave289);
            }
            // 3.288: keep pill fresh
            // hands-off (tilt selection) even
            // when no other road invalidates.
            long now288 = android.os.SystemClock
                    .uptimeMillis();
            if (RingZoom.labelFrameDue288(
                    labelFrame288Ms, now288)) {
                labelFrame288Ms = now288;
                postInvalidateOnAnimation();
            }
            // Category chips above the slider.
            chipRects.clear();
            chipIndex.clear();
            List<String[]> cats = categories();
            if (cats.isEmpty()) return;
            text.setTextSize(dp(12f));
            boolean customChips292 =
                    CustomIcons291.enabled(
                            getContext());
            float totalW = 0f;
            float[] widths = new float[cats.size()];
            for (int i = 0; i < cats.size(); i++) {
                widths[i] = text.measureText(
                        customChips292
                                ? cats.get(i)[0]
                                : chipIcon287(
                                        cats.get(i)[0])
                                        + " "
                                        + cats.get(i)[0])
                        + dp(customChips292
                                ? 43f : 22f);
                totalW += widths[i] + dp(8f);
            }
            float x = Math.max(margin,
                    (getWidth() - totalW) / 2f);
            // 3.287: chips above pin+pill stack
            // (pill 34 + pin 52 + gaps above
            // slider), touch rects recorded
            // from these bounds at draw.
            float chipBottom = sliderTop - dp(108f);
            float chipTop = chipBottom - dp(30f);
            String focusedCat = conversations
                    .isEmpty() || isOpenAllIndex(
                            focused,
                            conversations.size())
                    ? "" : categoryLabel(
                            conversations.get(focused)
                                    .origin);
            for (int i = 0; i < cats.size(); i++) {
                if (x + widths[i]
                        > getWidth() - margin) {
                    break;
                }
                boolean active = cats.get(i)[0]
                        .equals(focusedCat);
                fill.setColor(active
                        ? Color.WHITE : 0xFF222222);
                fill.setAlpha(255);
                RectF chip = new RectF(x, chipTop,
                        x + widths[i], chipBottom);
                canvas.drawRoundRect(chip, dp(15f),
                        dp(15f), fill);
                text.setColor(active
                        ? Color.BLACK : Color.WHITE);
                if (customChips292
                        && drawCustomIcon292(canvas,
                                chipIconKey292(
                                        cats.get(i)[0]),
                                x + dp(18f),
                                chipTop + dp(15f),
                                dp(17f), 255,
                                active ? Color.BLACK
                                        : Color.WHITE,
                                active ? Color.WHITE
                                        : 0xFF35E0FF)) {
                    text.setTextAlign(
                            Paint.Align.LEFT);
                    canvas.drawText(
                            cats.get(i)[0],
                            x + dp(31f),
                            chipBottom - dp(10f),
                            text);
                    text.setTextAlign(
                            Paint.Align.CENTER);
                } else {
                    canvas.drawText(
                            chipIcon287(
                                    cats.get(i)[0])
                                    + " "
                                    + cats.get(i)[0],
                            x + widths[i] / 2f,
                            chipBottom - dp(10f),
                            text);
                }
                chipRects.add(chip);
                chipIndex.add(Integer.parseInt(
                        cats.get(i)[1]));
                x += widths[i] + dp(8f);
            }
            text.setColor(Color.WHITE);
        }


        // -- 3.396 holographic bubble ring --

        private void drawBubbleShape396(
                Canvas canvas, float cx, float cy,
                float w, float h, int color,
                int alpha, boolean focused) {
            float r = h / 2f;
            // Translucent holographic fill.
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
            fill.setAlpha(Math.min(alpha,
                    focused ? 64 : 40));
            rect.set(cx - w / 2f, cy - h / 2f,
                    cx + w / 2f, cy + h / 2f);
            canvas.drawRoundRect(rect, r, r, fill);
            // Tail pointing down-left.
            android.graphics.Path tail =
                    new android.graphics.Path();
            tail.moveTo(cx - w * 0.18f,
                    cy + h * 0.42f);
            tail.lineTo(cx - w * 0.34f,
                    cy + h * 0.72f);
            tail.lineTo(cx - w * 0.02f,
                    cy + h * 0.48f);
            tail.close();
            canvas.drawPath(tail, fill);
            // Rim + inner echo (depth layers).
            stroke.setStyle(Paint.Style.STROKE);
            for (int layer = 2; layer >= 0; layer--) {
                float inset = layer * dp(3f);
                stroke.setColor(color);
                stroke.setAlpha(Math.max(30,
                        alpha - layer * 70));
                stroke.setStrokeWidth(dp(
                        focused && layer == 0
                                ? 2.4f : 1.4f));
                rect.set(cx - w / 2f + inset,
                        cy - h / 2f + inset,
                        cx + w / 2f - inset,
                        cy + h / 2f - inset);
                canvas.drawRoundRect(rect,
                        Math.max(1f, r - inset),
                        Math.max(1f, r - inset),
                        stroke);
            }
            // Highlight sheen.
            fill.setColor(Color.WHITE);
            fill.setAlpha(Math.min(alpha, 46));
            rect.set(cx - w * 0.34f, cy - h * 0.38f,
                    cx + w * 0.10f, cy - h * 0.10f);
            canvas.drawOval(rect, fill);
        }

        private void drawBubbleText396(
                Canvas canvas, String name,
                String snippet, String meta,
                float cx, float cy, float w,
                float h, int alpha, boolean focused) {
            text.setTextAlign(Paint.Align.CENTER);
            float nameSize = Math.max(dp(11f),
                    h * 0.20f);
            text.setTextSize(nameSize);
            text.setFakeBoldText(true);
            text.setColor(Color.WHITE);
            text.setAlpha(alpha);
            int chars = Math.max(8,
                    (int) (w / (nameSize * 0.58f)));
            java.util.List<String> nameLines =
                    BubbleRing396.wrap(
                            name == null ? "" : name,
                            chars, 1);
            if (!nameLines.isEmpty()) {
                canvas.drawText(nameLines.get(0),
                        cx, cy - h * 0.16f, text);
            }
            text.setFakeBoldText(false);
            float bodySize = Math.max(dp(10f),
                    h * 0.155f);
            text.setTextSize(bodySize);
            text.setAlpha(Math.min(alpha, 220));
            int bchars = Math.max(10,
                    (int) (w * 0.86f
                            / (bodySize * 0.52f)));
            java.util.List<String> lines =
                    BubbleRing396.wrap(
                            snippet == null ? ""
                                    : snippet,
                            bchars, focused ? 3 : 2);
            float y = cy + h * 0.04f;
            for (String line : lines) {
                canvas.drawText(line, cx, y, text);
                y += bodySize * 1.18f;
            }
            if (meta != null && !meta.isEmpty()) {
                text.setTextSize(Math.max(dp(9f),
                        h * 0.12f));
                text.setColor(0xFF9FE8FF);
                text.setAlpha(Math.min(alpha, 200));
                canvas.drawText(meta, cx,
                        cy + h * 0.40f, text);
            }
        }

        private void drawBubbleRing396(
                Canvas canvas) {
            int convCount = conversations.size();
            int count = ringItemCount(convCount);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            if (convCount == 0) {
                float w = Math.min(getWidth(),
                        getHeight()) * 0.72f;
                drawBubbleShape396(canvas, cx,
                        getHeight() * 0.36f, w,
                        w * 0.52f, 0xFF35E0FF, 255,
                        true);
                drawBubbleText396(canvas,
                        statusText.isEmpty()
                                ? "No messages"
                                : statusText,
                        "All apps + email land here",
                        "", cx, getHeight() * 0.36f,
                        w, w * 0.52f, 255, true);
                drawBubbleShape396(canvas, cx,
                        getHeight() * 0.74f, w,
                        w * 0.52f, 0xFF7C6CFF, 220,
                        false);
                drawBubbleText396(canvas,
                        "Open all messages", "", "",
                        cx, getHeight() * 0.74f, w,
                        w * 0.52f, 220, false);
                return;
            }
            float rx = getWidth() * 0.32f;
            float ry = getHeight() * 0.34f;
            float inflate = BubbleRing396
                    .inflateProgress(currentFraction());
            Integer[] order = new Integer[count];
            for (int i = 0; i < count; i++) {
                order[i] = i;
            }
            java.util.Arrays.sort(order, (a, b) -> {
                double da = Math.abs(Math.atan2(
                        Math.sin(ringAngle(a,
                                ringFocus, count)),
                        Math.cos(ringAngle(a,
                                ringFocus, count))));
                double db = Math.abs(Math.atan2(
                        Math.sin(ringAngle(b,
                                ringFocus, count)),
                        Math.cos(ringAngle(b,
                                ringFocus, count))));
                return Double.compare(db, da);
            });
            int focused = focusedIndex(ringFocus,
                    count);
            for (int i : order) {
                double angle = ringAngle(i, ringFocus,
                        count);
                float x = cx + (float) (rx
                        * Math.cos(angle));
                float y = cy + (float) (ry
                        * Math.sin(angle));
                boolean foc = i == focused;
                if (foc && inflate > 0f) {
                    // Pulling forward inflates the
                    // selected bubble toward centre.
                    x += (cx - x) * inflate * 0.6f;
                    y += (cy - y) * inflate * 0.6f;
                }
                float scale = BubbleRing396
                        .ringBubbleScale(angle)
                        * (foc ? 1f + inflate * 0.9f
                                : 1f - inflate * 0.25f);
                float w = dp(150f) * scale;
                float h = dp(96f) * scale;
                int alpha = BubbleRing396
                        .ringBubbleAlpha(angle);
                if (!foc) {
                    alpha = Math.round(alpha
                            * (1f - inflate * 0.6f));
                }
                int color = BubbleRing396
                        .bubbleColor(i, false);
                drawBubbleShape396(canvas, x, y, w,
                        h, color, alpha, foc);
                if (isOpenAllIndex(i, convCount)) {
                    drawBubbleText396(canvas,
                            "Open all messages",
                            totalMessages()
                                    + " messages",
                            "", x, y, w, h, alpha,
                            foc);
                } else {
                    Conversation conv =
                            conversations.get(i);
                    StringBuilder meta =
                            new StringBuilder();
                    for (String src
                            : conv.sources396) {
                        if (meta.length() > 0) {
                            meta.append(" · ");
                        }
                        meta.append(src);
                    }
                    if (conv.messages.size() > 1) {
                        if (meta.length() > 0) {
                            meta.append(" · ");
                        }
                        meta.append(
                                conv.messages.size());
                    }
                    drawBubbleText396(canvas,
                            folderLabel(
                                    conv.displayName,
                                    conv.address),
                            conv.latestBody,
                            meta.toString(), x, y,
                            w, h, alpha, foc);
                }
            }
            text.setTextAlign(Paint.Align.CENTER);
            text.setTextSize(dp(12f));
            text.setColor(Color.WHITE);
            text.setAlpha(170);
            canvas.drawText(
                    "tilt ◀ ▶ · pull forward to inflate",
                    cx, getHeight() - dp(22f), text);
        }

        private void drawBubbleLog396(
                Canvas canvas) {
            Conversation conv =
                    conversations.get(threadIndex);
            int count = conv.messages.size();
            float cx = getWidth() / 2f;
            float cy = getHeight() * 0.46f;
            float bigW = getWidth() * 0.94f;
            float bigH = getHeight() * 0.78f;
            int color = BubbleRing396.bubbleColor(
                    threadIndex, false);
            // Inflated bubble shell.
            drawBubbleShape396(canvas, cx, cy,
                    bigW, bigH, color, 255, true);
            text.setTextAlign(Paint.Align.CENTER);
            text.setFakeBoldText(true);
            text.setTextSize(dp(19f));
            text.setColor(Color.WHITE);
            text.setAlpha(255);
            canvas.drawText(folderLabel(
                            conv.displayName,
                            conv.address),
                    cx, dp(52f), text);
            text.setFakeBoldText(false);
            text.setTextSize(dp(12f));
            text.setColor(0xFF9FE8FF);
            StringBuilder meta = new StringBuilder();
            for (String src : conv.sources396) {
                if (meta.length() > 0) {
                    meta.append(" · ");
                }
                meta.append(src);
            }
            meta.append("  ")
                    .append(messageIndexLabel(focus,
                            count));
            canvas.drawText(meta.toString(), cx,
                    dp(74f), text);
            if (count == 0) {
                text.setColor(Color.WHITE);
                text.setTextSize(dp(16f));
                canvas.drawText("No messages yet",
                        cx, cy, text);
            }
            // Depth stack: focused front/big,
            // neighbours smaller/fainter behind.
            int centre = Math.round(focus);
            for (int off = 3; off >= -3; off--) {
                if (off == 0) continue;
                int idx = centre + off;
                if (idx < 0 || idx >= count) {
                    continue;
                }
                drawLogMessage396(canvas, conv,
                        idx, off, cx, cy);
            }
            if (count > 0) {
                drawLogMessage396(canvas, conv,
                        Math.max(0, Math.min(
                                centre, count - 1)),
                        0, cx, cy);
            }
            bubbleDeleteRect396.setEmpty();
            bubbleArchiveRect396.setEmpty();
            if (BubbleRing396.endButtonsVisible(
                    focus, count)) {
                // End of conversation: Delete /
                // Archive buttons.
                float bw = getWidth() * 0.38f;
                float bh = dp(52f);
                float by = getHeight() - dp(118f);
                bubbleDeleteRect396.set(
                        cx - bw - dp(8f), by,
                        cx - dp(8f), by + bh);
                bubbleArchiveRect396.set(
                        cx + dp(8f), by,
                        cx + bw + dp(8f), by + bh);
                drawEndButton396(canvas,
                        bubbleDeleteRect396, "Delete",
                        0xFFFF5DA2);
                drawEndButton396(canvas,
                        bubbleArchiveRect396,
                        "Archive", 0xFFFFC24D);
            } else {
                text.setTextAlign(
                        Paint.Align.CENTER);
                text.setTextSize(dp(12f));
                text.setColor(Color.WHITE);
                text.setAlpha(170);
                canvas.drawText(replyShown
                                ? "reply side"
                                : "tilt ◀ older · "
                                        + "newer ▶ · "
                                        + "pull = reply · "
                                        + "push = back",
                        cx, getHeight() - dp(22f),
                        text);
            }
        }

        private void drawEndButton396(
                Canvas canvas, RectF r,
                String label, int color) {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
            fill.setAlpha(52);
            canvas.drawRoundRect(r, r.height() / 2f,
                    r.height() / 2f, fill);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setColor(color);
            stroke.setAlpha(255);
            stroke.setStrokeWidth(dp(2f));
            canvas.drawRoundRect(r, r.height() / 2f,
                    r.height() / 2f, stroke);
            text.setTextAlign(Paint.Align.CENTER);
            text.setTextSize(dp(17f));
            text.setFakeBoldText(true);
            text.setColor(Color.WHITE);
            text.setAlpha(255);
            canvas.drawText(label, r.centerX(),
                    r.centerY() + dp(6f), text);
            text.setFakeBoldText(false);
        }

        private void drawLogMessage396(
                Canvas canvas, Conversation conv,
                int idx, int off, float cx,
                float cy) {
            Message m = conv.messages.get(idx);
            float scale = BubbleRing396
                    .depthScale(off);
            int alpha = BubbleRing396
                    .depthAlpha(off);
            float w = getWidth() * 0.80f * scale;
            float h = dp(off == 0 ? 190f : 120f)
                    * scale;
            float x = cx + off * dp(30f)
                    + (m.sent ? dp(18f) : -dp(18f))
                            * scale;
            float y = cy + off * dp(58f);
            int color = BubbleRing396.bubbleColor(
                    threadIndex, m.sent);
            drawBubbleShape396(canvas, x, y, w, h,
                    color, alpha, off == 0);
            String src = m.source396 == null
                    ? (m.sent ? "You" : "")
                    : m.source396;
            drawBubbleText396(canvas,
                    m.sent ? "You" : src,
                    m.body,
                    new java.text.SimpleDateFormat(
                            "MMM d h:mm a",
                            java.util.Locale.US)
                            .format(new java.util
                                    .Date(m.dateMs)),
                    x, y, w, h, alpha, off == 0);
        }

        private void drawRing(Canvas canvas) {
            int convCount = conversations.size();
            int count = ringItemCount(convCount);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            if (convCount == 0) {
                // Empty/loading/denied: status lives
                // INSIDE a folder, Open-all folder
                // below it. Still no outside text.
                float w = Math.min(getWidth(),
                        getHeight()) * 0.62f;
                float h = w * 0.78f;
                drawFolder(canvas, cx,
                        getHeight() * 0.36f, w, h, 255,
                        true, iconFor(defaultSmsPackage()),
                        sourceGlyph(FinderFiles.ORIGIN_SMS),
                        statusText.isEmpty()
                                ? "No messages"
                                : statusText, 0,
                        originIconKey292(
                                FinderFiles.ORIGIN_SMS));
                drawFolder(canvas, cx,
                        getHeight() * 0.74f, w, h, 255,
                        false,
                        CustomIcons291.enabled(
                                getContext())
                                ? null
                                : iconFor(
                                        getPackageName()),
                        "\uD83D\uDDC2",
                        "Open all messages", 0,
                        "msg/open-all");
                return;
            }
            float rx = getWidth() * 0.33f;
            float ry = getHeight() * 0.35f;
            // Continuous zoom preview from the 50%
            // midpoint: pull closer folders grow
            // toward entering, push away shrink.
            // Zoom into the specific selected
            // folder (Tim, 3.212): focused folder
            // grows toward centre as pressure
            // approaches the 80% enter band.
            float fraction = currentFraction();
            float preview = folderZoomScale(fraction);
            float zoomT = folderZoomProgress(
                    fraction);
            Integer[] order = new Integer[count];
            for (int i = 0; i < count; i++) order[i] = i;
            java.util.Arrays.sort(order, (a, b) -> {
                double da = Math.abs(Math.atan2(
                        Math.sin(ringAngle(a, ringFocus,
                                count)),
                        Math.cos(ringAngle(a, ringFocus,
                                count))));
                double db = Math.abs(Math.atan2(
                        Math.sin(ringAngle(b, ringFocus,
                                count)),
                        Math.cos(ringAngle(b, ringFocus,
                                count))));
                return Double.compare(db, da);
            });
            int focused = focusedIndex(ringFocus,
                    count);
            for (int i : order) {
                double angle = ringAngle(i, ringFocus,
                        count);
                float x = cx + (float) (rx
                        * Math.cos(angle));
                float y = cy + (float) (ry
                        * Math.sin(angle));
                if (i == focused && zoomT > 0f) {
                    x += (cx - x) * zoomT * 0.55f;
                    y += (cy - y) * zoomT * 0.55f;
                }
                float scale = ringItemScale(angle)
                        * (i == focused ? preview : 1f);
                float w = dp(112f) * scale;
                float h = dp(92f) * scale;
                int alpha = ringItemAlpha(angle);
                if (i != focused && zoomT > 0f) {
                    alpha = Math.round(alpha
                            * (1f - zoomT * 0.65f));
                }
                if (isOpenAllIndex(i, convCount)) {
                    drawFolder(canvas, x, y, w, h, alpha,
                            i == focused,
                            CustomIcons291.enabled(
                                    getContext())
                                    ? null
                                    : iconFor(
                                            getPackageName()),
                            "\uD83D\uDDC2",
                            "Open all messages",
                            totalMessages(),
                            "msg/open-all");
                } else {
                    Conversation conv =
                            conversations.get(i);
                    drawFolder(canvas, x, y, w, h, alpha,
                            i == focused,
                            iconFor(conv.sourcePkg),
                            sourceGlyph(conv.origin),
                            folderLabel(conv.displayName,
                                    conv.address),
                            conv.messages.size(),
                            originIconKey292(
                                    conv.origin));
                }
            }
        }

        // -- conversation inside its folder --

        private void drawThread(Canvas canvas) {
            // Zoom out at the last message (Tim,
            // 3.212): at the oldest message pushing
            // below 24%, the conversation folder
            // shrinks back toward the ring.
            float zoomOut = threadZoomOutScale(
                    currentFraction(), focus,
                    threadIndex >= 0 && threadIndex
                            < conversations.size()
                            ? conversations.get(
                                    threadIndex)
                                    .messages.size()
                            : 0);
            int saveZ = canvas.save();
            if (zoomOut < 1f) {
                canvas.scale(zoomOut, zoomOut,
                        getWidth() / 2f,
                        getHeight() / 2f);
            }
            try {
                drawThreadInner(canvas);
            } finally {
                canvas.restoreToCount(saveZ);
            }
        }

        private void drawThreadInner(Canvas canvas) {
            Conversation conv =
                    conversations.get(threadIndex);
            int count = conv.messages.size();
            float margin = dp(14f);
            float left = margin;
            float top = margin;
            float w = getWidth() - margin * 2f;
            float h = getHeight() - margin * 2f;
            float cx = getWidth() / 2f;
            // Large folder framing the conversation;
            // header (source icon, name/number,
            // badge count) inside the folder top,
            // message text inside the folder. White
            // text on black preserved.
            drawFolderShell(canvas, left, top, w, h);
            float headerY = top + dp(44f);
            float iconSize = dp(34f);
            android.graphics.drawable.Drawable icon =
                    iconFor(conv.sourcePkg);
            if (icon != null) {
                icon.setAlpha(255);
                icon.setBounds(
                        Math.round(left + dp(18f)),
                        Math.round(headerY
                                - iconSize / 2f),
                        Math.round(left + dp(18f)
                                + iconSize),
                        Math.round(headerY
                                + iconSize / 2f));
                icon.draw(canvas);
            } else if (!drawCustomIcon292(canvas,
                    originIconKey292(conv.origin),
                    left + dp(18f) + iconSize / 2f,
                    headerY, iconSize, 255,
                    Color.WHITE, 0xFF35E0FF)) {
                text.setTextSize(iconSize);
                text.setTextAlign(Paint.Align.CENTER);
                text.setColor(Color.WHITE);
                text.setAlpha(255);
                canvas.drawText(sourceGlyph(conv.origin),
                        left + dp(18f) + iconSize / 2f,
                        headerY + iconSize * 0.36f, text);
            }
            text.setTextSize(dp(19f));
            text.setTextAlign(Paint.Align.LEFT);
            text.setColor(Color.WHITE);
            text.setAlpha(255);
            canvas.drawText(folderLabel(conv.displayName,
                    conv.address),
                    left + dp(62f),
                    headerY + dp(7f), text);
            // Small number badge on the folder
            // header (Tim, 3.200): which message is
            // displayed, e.g. 3/12 (1 = oldest,
            // count = most recent). Pill-shaped so
            // the index/total fits.
            String badgeText =
                    messageIndexLabel(focus, count);
            float badgeH = dp(24f);
            text.setTextSize(dp(13f));
            float badgeW = Math.max(dp(34f),
                    text.measureText(badgeText)
                            + dp(16f));
            float badgeRight = left + w - dp(14f);
            fill.setColor(Color.WHITE);
            fill.setAlpha(255);
            rect.set(badgeRight - badgeW,
                    headerY - badgeH / 2f, badgeRight,
                    headerY + badgeH / 2f);
            // 3.248: raised badge with depth.
            BadgeDepth.drawPill(canvas, rect, Color.WHITE);
            text.setColor(Color.BLACK);
            text.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(badgeText,
                    badgeRight - badgeW / 2f,
                    headerY + dp(4.5f), text);
            text.setColor(Color.WHITE);
            // Live pressure % in the folder header
            // too (3.200), left of the index badge.
            text.setTextSize(dp(13f));
            text.setTextAlign(Paint.Align.RIGHT);
            text.setAlpha(255);
            canvas.drawText(Math.round(
                            currentFraction() * 100f)
                            + "%",
                    badgeRight - badgeW - dp(8f),
                    headerY + dp(4.5f), text);
            text.setTextAlign(Paint.Align.CENTER);
            // 3.263 (Tim): buttons only within
            // the message when the reply box
            // shows.
            if (replyShown) {
                drawReplyRow(canvas, left, top, w, h);
            } else {
                replyRowW = 0f;
            }
            if (count == 0) return;
            // 3.230 (Tim): message view was messy
            // -- display 1 message at a time. The
            // 3.219 neighbour messages receding in
            // depth overlapped the focused text;
            // only the focused message draws now
            // (tilt/drag still moves through
            // history, badge shows which one).
            int i = threadShownIndex(focus, count);
            drawMessage(canvas, conv.messages.get(i),
                    i - focus, cx,
                    top + h * 0.56f, h * 0.30f,
                    w * 0.86f);
        }

        // Reply row geometry, recorded at draw.
        private float replyRowLeft, replyRowTop;
        private float replyRowW, replyRowH;

        /** 3.263 reply row: Call / Reply /
         *  +Contact / Delete / Archive pills
         *  inside the folder bottom. */
        private void drawReplyRow(Canvas canvas,
                float left, float top, float w,
                float h) {
            replyRowH = dp(44f);
            replyRowLeft = left + dp(10f);
            replyRowW = w - dp(20f);
            replyRowTop = top + h - dp(58f);
            float gap = dp(6f);
            float pillW = (replyRowW - gap
                    * (REPLY_ROW.length - 1))
                    / REPLY_ROW.length;
            for (int i = 0; i < REPLY_ROW.length;
                    i++) {
                float x = replyRowLeft
                        + i * (pillW + gap);
                fill.setColor(0xFF1A1A1A);
                fill.setAlpha(255);
                rect.set(x, replyRowTop,
                        x + pillW,
                        replyRowTop + replyRowH);
                canvas.drawRoundRect(rect, dp(12f),
                        dp(12f), fill);
                stroke.setColor(Color.WHITE);
                stroke.setAlpha(220);
                stroke.setStrokeWidth(dp(1.2f));
                canvas.drawRoundRect(rect, dp(12f),
                        dp(12f), stroke);
                text.setTextSize(dp(12.5f));
                text.setTextAlign(
                        Paint.Align.CENTER);
                text.setColor(Color.WHITE);
                text.setAlpha(255);
                String replyKey292 =
                        replyIconKey292(
                                REPLY_ROW[i]);
                float replyTextW =
                        text.measureText(
                                REPLY_ROW[i]);
                float replyIconSize = dp(18f);
                float replyTotal = replyIconSize
                        + dp(5f) + replyTextW;
                boolean drewReply292 =
                        replyTotal <= pillW - dp(6f)
                        && drawCustomIcon292(
                                canvas, replyKey292,
                                x + pillW / 2f
                                        - replyTotal
                                                / 2f
                                        + replyIconSize
                                                / 2f,
                                replyRowTop
                                        + replyRowH
                                                / 2f,
                                replyIconSize, 255,
                                Color.WHITE,
                                0xFF35E0FF);
                if (drewReply292) {
                    text.setTextAlign(
                            Paint.Align.LEFT);
                    canvas.drawText(REPLY_ROW[i],
                            x + pillW / 2f
                                    - replyTotal / 2f
                                    + replyIconSize
                                    + dp(5f),
                            replyRowTop
                                    + replyRowH / 2f
                                    + dp(4.5f),
                            text);
                    text.setTextAlign(
                            Paint.Align.CENTER);
                } else {
                    String replyIcon287 =
                            "Call".equals(
                                    REPLY_ROW[i])
                            ? "\u260E "
                            : "Reply".equals(
                                    REPLY_ROW[i])
                            ? "\u21A9 "
                            : "Delete".equals(
                                    REPLY_ROW[i])
                            ? "\uD83D\uDDD1 "
                            : "Archive".equals(
                                    REPLY_ROW[i])
                            ? "\uD83D\uDDC2 "
                            : "";
                    canvas.drawText(
                            replyIcon287
                                    + REPLY_ROW[i],
                            x + pillW / 2f,
                            replyRowTop
                                    + replyRowH / 2f
                                    + dp(4.5f),
                            text);
                }
            }
        }

        private void drawFolderShell(Canvas canvas,
                float left, float top, float w, float h) {
            float tabH = dp(26f);
            float tabW = w * 0.42f;
            float r = dp(14f);
            fill.setColor(Color.BLACK);
            fill.setAlpha(255);
            rect.set(left, top + tabH * 0.55f,
                    left + w, top + h);
            canvas.drawRoundRect(rect, r, r, fill);
            rect.set(left, top, left + tabW,
                    top + tabH);
            canvas.drawRoundRect(rect, r, r, fill);
            stroke.setColor(Color.WHITE);
            stroke.setAlpha(255);
            stroke.setStrokeWidth(dp(
                    depthStepper != null
                            && depthStepper.zeroing()
                            ? 4f : 2.4f));
            rect.set(left, top + tabH * 0.55f,
                    left + w, top + h);
            canvas.drawRoundRect(rect, r, r, stroke);
            rect.set(left, top, left + tabW,
                    top + tabH);
            canvas.drawRoundRect(rect, r, r, stroke);
        }

        private void drawMessage(Canvas canvas, Message m,
                float z, float cx, float cy,
                float spacing, float maxW) {
            float fraction = currentFraction();
            // Text gets bigger pulling closer from
            // the 50% point until it zooms past and
            // the reply keyboard shows (3.193).
            float textZoom =
                    threadTextScaleMidpoint(fraction);
            int alpha = Math.min(depthAlpha(z),
                    threadZoomPastAlpha(fraction));
            if (alpha <= 0) return;
            float scale = depthScale(z);
            float y = cy + depthYOffset(z, spacing);
            float x = cx + depthXOffset(z,
                    m.sent ? 1 : -1, getWidth() * 0.06f);
            float textSize = dp(19f) * scale * textZoom;
            text.setTextSize(textSize);
            text.setTextAlign(Paint.Align.CENTER);
            text.setColor(Color.WHITE);
            text.setAlpha(alpha);
            List<String> lines = wrapLines(
                    m.status386 == null
                            || m.status386.isEmpty()
                            ? m.body
                            : m.body + "\n["
                                    + m.status386
                                    + "]",
                    text,
                    maxW * Math.max(0.55f, scale));
            int shown = lines.size();
            float lineH = textSize * 1.25f;
            float ty = y - (shown - 1) * lineH / 2f
                    + textSize * 0.35f;
            // 3.219 (Tim): 3D hologram thread
            // text. Pink / yellow / blue outline
            // layers shift at different angles
            // with tilt (perspective roll), each
            // colour offset along its own axis,
            // under a white core. Camera
            // rotateY gives the text plane real
            // perspective; a squashed mirrored
            // copy below is its reflection.
            float roll = perspectiveRollDeg;
            int saveH = canvas.save();
            try {
                Camera camera = new Camera();
                camera.setLocation(0f, 0f, -10f);
                camera.rotateY(roll * 0.7f);
                camera.rotateX(-roll * 0.18f);
                Matrix matrix = new Matrix();
                camera.getMatrix(matrix);
                matrix.preTranslate(-x, -y);
                matrix.postTranslate(x, y);
                canvas.concat(matrix);
                int[] outlineColors = {
                        0xFFFF4FD8, // pink
                        0xFFFFE14F, // yellow
                        0xFF35B6FF}; // blue
                // Each colour shifts along a
                // different angle as tilt changes.
                double[] outlineAngles = {
                        Math.toRadians(-140.0),
                        Math.toRadians(-90.0),
                        Math.toRadians(-40.0)};
                float shift = dp(1.2f)
                        + Math.abs(roll) * dp(0.16f);
                text.setStyle(Paint.Style.STROKE);
                text.setStrokeWidth(Math.max(1f,
                        textSize * 0.055f));
                for (int c = 0; c < 3; c++) {
                    float dx = (float) Math.cos(
                            outlineAngles[c]
                                    + Math.toRadians(
                                            roll))
                            * shift * (c + 1) * 0.7f;
                    float dy = (float) Math.sin(
                            outlineAngles[c]
                                    + Math.toRadians(
                                            roll))
                            * shift * (c + 1) * 0.7f;
                    text.setColor(outlineColors[c]);
                    text.setAlpha(Math.min(alpha,
                            150));
                    float ly = ty;
                    for (int i = 0; i < shown;
                            i++) {
                        canvas.drawText(
                                lines.get(i),
                                x + dx, ly + dy,
                                text);
                        ly += lineH;
                    }
                }
                // White core on top, readable.
                text.setStyle(Paint.Style.FILL);
                text.setColor(Color.WHITE);
                text.setAlpha(alpha);
                float ly = ty;
                for (int i = 0; i < shown; i++) {
                    canvas.drawText(lines.get(i), x,
                            ly, text);
                    ly += lineH;
                }
                // Mirrored reflection below the
                // text block, squashed + fading.
                float blockBottom = ty
                        + (shown - 1) * lineH
                        + textSize * 0.45f;
                int saveR = canvas.save();
                try {
                    canvas.translate(0f,
                            blockBottom * 2f
                                    + dp(6f));
                    canvas.scale(1f, -0.32f, x, 0f);
                    text.setColor(0xFF35E0FF);
                    text.setAlpha(Math.min(alpha,
                            56));
                    float ry2 = ty;
                    for (int i = 0; i < shown;
                            i++) {
                        canvas.drawText(
                                lines.get(i), x, ry2,
                                text);
                        ry2 += lineH;
                    }
                } finally {
                    canvas.restoreToCount(saveR);
                }
            } finally {
                canvas.restoreToCount(saveH);
                text.setStyle(Paint.Style.FILL);
                text.setColor(Color.WHITE);
                text.setAlpha(255);
            }
        }

        // -- touch --

        private void sliderTo(float x) {
            int count = ringItemCount(
                    conversations.size());
            float frac = (x - sliderLeft)
                    / Math.max(1f, sliderRight
                            - sliderLeft);
            int idx = sliderIndex(frac, count);
            ringTarget += wrapDelta(
                    idx - ringTarget, count);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked()
                            == MotionEvent.ACTION_DOWN
                    || event.getActionMasked()
                            == MotionEvent.ACTION_UP) {
                RingZoom.resetPressureTouch373(
                        this, "messages-ring");
            }
            try {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = lastX = event.getX();
                        downY = lastY = event.getY();
                        downMs = lastMoveMs =
                                SystemClock
                                        .uptimeMillis();
                        dragged = false;
                        longPressFired = false;
                        scrollVel = 0f;
                        // 3.234: slider touch
                        // scrolls the ring.
                        sliderDrag = !inThread
                                && event.getY()
                                        >= sliderTop
                                        - dp(10f)
                                && event.getY()
                                        <= sliderBottom
                                                + dp(10f);
                        if (sliderDrag) {
                            dragged = true;
                            sliderTo(event.getX());
                            invalidate();
                            return true;
                        }
                        removeCallbacks(longPressRun);
                        postDelayed(longPressRun,
                                450L);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float dy = event.getY() - lastY;
                        float dx = event.getX() - lastX;
                        lastY = event.getY();
                        lastX = event.getX();
                        if (sliderDrag) {
                            sliderTo(event.getX());
                            invalidate();
                            return true;
                        }
                        if (Math.abs(event.getY() - downY)
                                > dp(12f)
                                || Math.abs(event.getX()
                                        - downX) > dp(12f)) {
                            dragged = true;
                            removeCallbacks(
                                    longPressRun);
                        }
                        if (dragged) {
                            // 3.234: touch-scrollable
                            // ring -- vertical or
                            // horizontal drag, ~1
                            // folder per 90dp, with
                            // fling velocity.
                            float perPx = 1f
                                    / Math.max(1f,
                                            dp(90f));
                            long nowMs = SystemClock
                                    .uptimeMillis();
                            float dtS = Math.max(
                                    0.001f,
                                    (nowMs - lastMoveMs)
                                            / 1000f);
                            lastMoveMs = nowMs;
                            if (inThread
                                    && threadIndex >= 0) {
                                int count = conversations
                                        .get(threadIndex)
                                        .messages.size();
                                dragOffset -= dy * perPx;
                                // 3.396 bubble: swipe
                                // L/R moves messages;
                                // folder keeps dy.
                                float move396 =
                                        bubbleOn396()
                                                ? -dx
                                                : -dy;
                                focusTarget = clampFocus(
                                        focusTarget
                                                + move396
                                                        * perPx,
                                        count);
                            } else {
                                float delta = -(dy
                                        + dx) * perPx;
                                ringTarget += delta;
                                scrollVel = scrollVel
                                        * 0.7f
                                        + (delta / dtS)
                                                * 0.3f;
                            }
                            invalidate();
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                        removeCallbacks(longPressRun);
                        if (sliderDrag) {
                            sliderDrag = false;
                            ringTarget = Math.round(
                                    ringTarget);
                            invalidate();
                            return true;
                        }
                        // Fling: carry scroll
                        // momentum, snap in step().
                        if (dragged && !inThread
                                && Math.abs(scrollVel)
                                        > 0.5f) {
                            ringTarget += Math.max(
                                    -6f, Math.min(6f,
                                            scrollVel
                                                    * 0.22f));
                        }
                        scrollVel = 0f;
                        if (!dragged && !longPressFired
                                && SystemClock.uptimeMillis()
                                        - downMs < 500L) {
                            onTap(event.getX(),
                                    event.getY());
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        removeCallbacks(longPressRun);
                        sliderDrag = false;
                        scrollVel = 0f;
                        invalidate();
                        return true;
                    default:
                        return true;
                }
            } catch (Throwable t) {
                return true;
            }
        }

        /**
         * Long-press menu (3.212 Tim): threads
         * and messages, same circle menu as
         * Finder. Ring: focused/nearest folder.
         * Thread: displayed message.
         */
        private void onLongPress(float x, float y) {
            resetMidpoint("longpress-390");
            try {
                if (inThread && threadIndex >= 0
                        && threadIndex
                                < conversations.size()) {
                    Conversation conv = conversations
                            .get(threadIndex);
                    int idx = Math.max(0, Math.min(
                            Math.round(focus),
                            conv.messages.size() - 1));
                    if (conv.messages.isEmpty()) {
                        return;
                    }
                    Message m = conv.messages.get(idx);
                    List<LongPressRingMenu.Item> items =
                            new ArrayList<>();
                    items.add(new LongPressRingMenu
                            .Item("Reply",
                                    "\u21A9", () -> {
                                        replyShown = true;
                                        updateReplyKeyboard();
                                        openReplyBox();
                                    }, "lp-ringmsg/reply",
                                    CustomIcons291.glyphOf(
                                            "lp-ringmsg/reply",
                                            18)));
                    items.add(new LongPressRingMenu
                            .Item("Copy text",
                                    "\uD83D\uDCCB",
                                    () -> copyRingText(
                                            m.body),
                                    "lp-ringmsg/copy-text",
                                    CustomIcons291.glyphOf(
                                            "lp-ringmsg/copy-text",
                                            45)));
                    items.add(new LongPressRingMenu
                            .Item("Delete message",
                                    "\uD83D\uDDD1",
                                    () -> confirmRingDelete(
                                            "this message",
                                            () -> FinderEmbed
                                                    .deleteMessages(
                                                            MessageRingActivity.this,
                                                            conv.address,
                                                            m.dateMs,
                                                            () -> loadConversations())),
                                    "lp-ringmsg/delete-message",
                                    CustomIcons291.glyphOf(
                                            "lp-ringmsg/delete-message",
                                            34)));
                    StartupGuard.breadcrumb(
                            getContext(),
                            "ring-message-longpress"
                                    + "-3.212");
                    LongPressRingMenu.show(
                            MessageRingActivity.this,
                            conv.address, items);
                    return;
                }
                int convCount = conversations.size();
                if (convCount == 0) return;
                int count = ringItemCount(convCount);
                int best = focusedIndex(ringTarget,
                        count);
                if (isOpenAllIndex(best, convCount)) {
                    // Options menu (3.234).
                    List<LongPressRingMenu.Item>
                            opts = new ArrayList<>();
                    opts.add(new LongPressRingMenu
                            .Item("Open all",
                                    "\uD83D\uDDC2",
                                    () -> openAllMessages(),
                                    "lp-ringmsg/open-all",
                                    CustomIcons291.glyphOf(
                                            "lp-ringmsg/open-all",
                                            31)));
                    opts.add(new LongPressRingMenu
                            .Item("Remove all messages",
                                    "\uD83D\uDDD1",
                                    () -> confirmRemoveAllMessages(),
                                    "lp-ringmsg/remove-all-messages",
                                    CustomIcons291.glyphOf(
                                            "lp-ringmsg/remove-all-messages",
                                            34)));
                    LongPressRingMenu.show(
                            MessageRingActivity.this,
                            "Messages", opts);
                    return;
                }
                Conversation conv = conversations
                        .get(best);
                final int convIdx = best;
                List<LongPressRingMenu.Item> items =
                        new ArrayList<>();
                items.add(new LongPressRingMenu.Item(
                        "Open", "\uD83D\uDCC1",
                        () -> openThread(convIdx),
                        "lp-ringthread/open",
                        CustomIcons291.glyphOf(
                                "lp-ringthread/open",
                                17)));
                items.add(new LongPressRingMenu.Item(
                        "Reply", "\u21A9", () -> {
                            openThread(convIdx);
                            replyShown = true;
                            updateReplyKeyboard();
                            openReplyBox();
                        }, "lp-ringthread/reply",
                        CustomIcons291.glyphOf(
                                "lp-ringthread/reply",
                                18)));
                items.add(new LongPressRingMenu.Item(
                        "Copy number",
                        "\uD83D\uDCCB",
                        () -> copyRingText(
                                conv.address),
                        "lp-ringthread/copy-number",
                        CustomIcons291.glyphOf(
                                "lp-ringthread/copy-number",
                                19)));
                items.add(new LongPressRingMenu.Item(
                        "Delete thread",
                        "\uD83D\uDDD1",
                        () -> confirmRingDelete(
                                "thread "
                                        + conv.address,
                                        () -> FinderEmbed
                                                .deleteMessages(
                                                        MessageRingActivity.this,
                                                        conv.address,
                                                        0,
                                                        () -> loadConversations())),
                        "lp-ringthread/delete-thread",
                        CustomIcons291.glyphOf(
                                "lp-ringthread/delete-thread",
                                34)));
                // Options menu (3.234, Tim).
                items.add(new LongPressRingMenu.Item(
                        "Remove all messages",
                        "\uD83D\uDDD1",
                        () -> confirmRemoveAllMessages(),
                        "lp-ringthread/remove-all-messages",
                        CustomIcons291.glyphOf(
                                "lp-ringthread/remove-all-messages",
                                34)));
                StartupGuard.breadcrumb(getContext(),
                        "ring-thread-longpress-3.212 "
                                + conv.address);
                LongPressRingMenu.show(
                        MessageRingActivity.this,
                        conv.address, items);
            } catch (Throwable ignored) {
            }
        }

        private void onTap(float x, float y) {
            if (inThread && bubbleOn396()
                    && !replyShown) {
                if (bubbleDeleteRect396
                        .contains(x, y)) {
                    replyRowAction(3);
                    return;
                }
                if (bubbleArchiveRect396
                        .contains(x, y)) {
                    replyRowAction(4);
                    return;
                }
            }
            if (inThread) {
                // 3.263 reply row taps.
                if (replyShown && replyRowW > 0
                        && y >= replyRowTop
                        && y <= replyRowTop
                                + replyRowH
                        && x >= replyRowLeft
                        && x <= replyRowLeft
                                + replyRowW) {
                    int action = replyRowActionAt(
                            (x - replyRowLeft)
                                    / replyRowW);
                    if (action >= 0) {
                        replyRowAction(action);
                    }
                    return;
                }
                if (replyShown
                        && y > getHeight() - dp(110f)) {
                    openReplyBox();
                }
                return;
            }
            // 3.234: category chip tap jumps to
            // that source group.
            for (int i = 0; i < chipRects.size();
                    i++) {
                if (chipRects.get(i).contains(x, y)) {
                    int count0 = ringItemCount(
                            conversations.size());
                    ringTarget += wrapDelta(
                            chipIndex.get(i)
                                    - ringTarget,
                            count0);
                    resetMidpoint("chip-select-390");
                    invalidate();
                    return;
                }
            }
            int convCount = conversations.size();
            if (convCount == 0) {
                // Open-all folder is the lower folder.
                if (y > getHeight() * 0.55f) {
                    openAllMessages();
                }
                return;
            }
            int count = ringItemCount(convCount);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float rx = getWidth() * 0.33f;
            float ry = getHeight() * 0.35f;
            int best = -1;
            float bestDist = Float.MAX_VALUE;
            for (int i = 0; i < count; i++) {
                double angle = ringAngle(i, ringFocus,
                        count);
                float ix = cx + (float) (rx
                        * Math.cos(angle));
                float iy = cy + (float) (ry
                        * Math.sin(angle));
                float r = dp(62f) * ringItemScale(angle)
                        + dp(14f);
                float dist = (float) Math.hypot(x - ix,
                        y - iy);
                if (dist <= r && dist < bestDist) {
                    bestDist = dist;
                    best = i;
                }
            }
            if (best >= 0) {
                int focused = focusedIndex(
                        ringTarget, count);
                if (best == focused
                        && isOpenAllIndex(best,
                                convCount)) {
                    openAllMessages();
                } else if (best == focused
                        && bubbleOn396()) {
                    // Tap fallback inflate (no
                    // barometer / pull road).
                    openThread(best);
                } else if (best != focused) {
                    // Tap selects/rotates to that
                    // folder only (3.212): the
                    // thread opens solely by
                    // zooming into the folder at
                    // 80-100% pressure.
                    ringTarget += wrapDelta(
                            best - ringTarget, count);
                    resetMidpoint("tap-select-390");
                }
            }
            invalidate();
        }
    }
}
