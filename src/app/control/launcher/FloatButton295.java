package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.WindowManager;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 3.295 floating recent-apps button fix
 * (Tim: "the floating button for recent
 * apps isn't working", screenshot 738:
 * blue app-grid button bottom-right over
 * the open ring/search).
 *
 * Audit: the button is RecentsKeyService's
 * 52dp TYPE_APPLICATION_OVERLAY window
 * (bottom-end, y=140dp), touch lambda
 * ACTION_UP with <10dp movement. Old tap
 * road branched on prefs the button face
 * never shows: recents_takeover on +
 * recents_action=system -> tap recorded
 * "system recents (your choice)" and did
 * nothing visible; all_apps/messages
 * opened those instead; takeover off ->
 * toggleSwitcher honoured app_switch_style
 * (carousel/grid/dock/edge) or, when the
 * shared CircleMenuView was already the
 * MainActivity ring, stole it into the
 * overlay host via attachTo (running the
 * Main host closer, search state left
 * behind). A stale ringRoot (window
 * removed by a host-closer road without
 * clearing fields) made the next tap a
 * hide-only no-op. And once the overlay
 * ring window was added after the button
 * window, the full-screen ring covered
 * the button, so it could not be tapped
 * again to close.
 *
 * Fix: tap always opens the Open apps /
 * recents ring (All apps left, open apps
 * middle, red Close right), per Tim's
 * naming of the button:
 *  - MainActivity foreground (home or
 *    Main ring open, screenshot state):
 *    close search/keyboard via the host
 *    closer, then showOpenAppsRing in
 *    the Main host -- no overlay steal.
 *  - Over other apps: RecentsKeyService
 *    overlay ring toggleRing(false);
 *    stale unattached ringRoot is cleared
 *    first, then opened; tapping again
 *    while the overlay ring shows closes
 *    it. The button window is re-added
 *    after the ring window so it stays
 *    reachable above the ring/search
 *    backdrop (52dp corner only, slider/
 *    dock touches elsewhere unaffected).
 * Long-press/drag: existing touch lambda
 * unchanged (drag moves the button
 * vertically, >10dp movement is not a
 * tap); no long-press action existed.
 */
public final class FloatButton295 {

    public static final String MARKER =
            "float-button-recents-3.295";
    public static final String MARKER321 =
            "recents-heal-3.321";

    /** Pure 3.321: recents verify
     *  after open -- reopen once if
     *  ring not open on parent 3. */
    public static boolean
            recentsReopen321(boolean open,
                    int parent,
                    boolean alreadyRetried) {
        return !alreadyRetried
                && !(open && parent == 3);
    }
    public static final int OPEN_MAIN = 0;
    public static final int OPEN_OVERLAY = 1;
    public static final int CLOSE_OVERLAY = 2;
    public static final int
            RECOVER_OPEN_OVERLAY = 3;

    private FloatButton295() {
    }

    /** Pure tap decision. Main foreground
     *  always wins (home + Main ring);
     *  overlay ring showing+attached closes;
     *  stale unattached root recovers then
     *  opens; otherwise overlay opens. */
    public static int tapDecision295(
            boolean mainForeground,
            boolean overlayRingShowing,
            boolean overlayRootAttached,
            boolean overlayRootPresent) {
        if (mainForeground) return OPEN_MAIN;
        if (overlayRootPresent
                && overlayRootAttached
                && overlayRingShowing) {
            return CLOSE_OVERLAY;
        }
        if (overlayRootPresent
                && !overlayRootAttached) {
            return RECOVER_OPEN_OVERLAY;
        }
        return OPEN_OVERLAY;
    }

    /** Pure: tap vs drag threshold, mirrors
     *  the existing 10dp both-axes rule. */
    public static boolean isTap295(
            float dxPx, float dyPx,
            float thresholdPx) {
        return Math.abs(dxPx) < thresholdPx
                && Math.abs(dyPx)
                        < thresholdPx;
    }

    private static Object field(Object target,
            String name) throws Exception {
        Class<?> c = target instanceof Class
                ? (Class<?>) target
                : target.getClass();
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target instanceof Class
                ? null : target);
    }

    private static void callPrivate(
            Object target, String name,
            Class<?>[] types, Object... args)
            throws Exception {
        Method m = target.getClass()
                .getDeclaredMethod(name, types);
        m.setAccessible(true);
        m.invoke(target, args);
    }

    /** Tap entry, hooked from
     *  RecentsKeyService float-button touch
     *  lambda (ACTION_UP, tap threshold
     *  already checked there). */
    public static void onTap295(
            Context service) {
        try {
            if (service == null) return;
            Activity main = null;
            boolean mainForeground = false;
            try {
                Class<?> ma = Class.forName(
                        "app.control.launcher"
                                + ".MainActivity");
                Object live = ma.getMethod(
                        "liveActivity")
                        .invoke(null);
                if (live instanceof Activity) {
                    main = (Activity) live;
                }
                Object fg = field(ma,
                        "launcherForeground");
                mainForeground = main != null
                        && Boolean.TRUE.equals(fg)
                        && !main.isFinishing()
                        && !main.isDestroyed();
            } catch (Throwable ignored) {
            }
            Object ringRoot = null;
            boolean ringShowing = false;
            try {
                ringRoot = field(service,
                        "ringRoot");
                Object showing = field(
                        service.getClass(),
                        "ringShowing");
                ringShowing =
                        Boolean.TRUE.equals(
                                showing);
            } catch (Throwable ignored) {
            }
            boolean rootAttached = ringRoot
                    instanceof View
                    && ((View) ringRoot)
                            .isAttachedToWindow();
            int decision = tapDecision295(
                    mainForeground, ringShowing,
                    rootAttached,
                    ringRoot != null);
            StartupGuard.breadcrumb(service,
                    MARKER + " decision="
                            + decision);
            if (decision == OPEN_MAIN
                    && main != null) {
                // Clear any overlay ring first,
                // then Main-host Open apps with
                // search/keyboard closed.
                if (ringRoot != null) {
                    try {
                        callPrivate(service,
                                "hideRing",
                                new Class<?>[0]);
                    } catch (Throwable ignored) {
                    }
                }
                try {
                    Object menu = field(main,
                            "circleMenu");
                    if (menu instanceof View) {
                        RingZoom
                                .closeRingHost290(
                                        (View) menu);
                    }
                } catch (Throwable ignored) {
                }
                try {
                    AppMask.openOpenAppsRing(
                            main);
                } catch (Throwable t321) {
                    StartupGuard.breadcrumb(
                            service,
                            MARKER321
                                    + " open failed "
                                    + t321);
                }
                // 3.321 (Tim: recent menu
                // isn't working): verify
                // ring actually open on
                // Open apps (parent 3)
                // after host-close/search
                // roads; reopen once if
                // not, breadcrumb either
                // way naming the road.
                final Activity main321 = main;
                final Context svc321 =
                        service;
                new android.os.Handler(
                        android.os.Looper
                                .getMainLooper())
                        .postDelayed(() -> {
                            try {
                                Object menu =
                                        field(main321,
                                                "circleMenu");
                                boolean open =
                                        menu instanceof View
                                        && Boolean.TRUE
                                                .equals(
                                                        field(menu,
                                                                "open"));
                                int parent = -1;
                                if (menu != null) {
                                    Object par =
                                            field(menu,
                                                    "parent");
                                    if (par instanceof Integer) {
                                        parent = (Integer) par;
                                    }
                                }
                                StartupGuard
                                        .breadcrumb(
                                                svc321,
                                                MARKER321
                                                        + " verify open="
                                                        + open
                                                        + " parent="
                                                        + parent);
                                if (recentsReopen321(
                                        open, parent,
                                        false)) {
                                    AppMask.openOpenAppsRing(
                                            main321);
                                    StartupGuard
                                            .breadcrumb(
                                                    svc321,
                                                    MARKER321
                                                            + " reopened");
                                }
                                if (menu instanceof View) {
                                    RingZoom.forceHideSearchFieldOnly292(
                                            (View) menu,
                                            "recents-321");
                                }
                            } catch (Throwable t) {
                                StartupGuard
                                        .breadcrumb(
                                                svc321,
                                                MARKER321
                                                        + " verify failed "
                                                        + t);
                            }
                        }, 350L);
                return;
            }
            if (decision == CLOSE_OVERLAY) {
                callPrivate(service, "hideRing",
                        new Class<?>[0]);
                bringFloatToFront295(service);
                return;
            }
            if (decision
                    == RECOVER_OPEN_OVERLAY) {
                // Stale root: window gone but
                // fields set -- old code spent
                // this tap hiding nothing.
                try {
                    callPrivate(service,
                            "hideRing",
                            new Class<?>[0]);
                } catch (Throwable ignored) {
                }
            }
            callPrivate(service, "toggleRing",
                    new Class<?>[]{
                            boolean.class},
                    Boolean.FALSE);
            bringFloatToFront295(service);
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(service,
                        MARKER + " FAILED " + t);
            } catch (Throwable ignored) {
            }
        }
    }

    /** Re-add the button window after the
     *  ring window so the button stays
     *  topmost/reachable while the overlay
     *  ring is open. Same view/params/touch
     *  listener; 52dp corner only. */
    private static void bringFloatToFront295(
            Context service) {
        try {
            Object button = field(
                    service.getClass(),
                    "floatButton");
            Object params = field(
                    service.getClass(),
                    "floatParams");
            if (!(button instanceof View)
                    || !(params instanceof
                            WindowManager
                                    .LayoutParams)) {
                return;
            }
            WindowManager wm =
                    (WindowManager) service
                            .getSystemService(
                                    Context
                                            .WINDOW_SERVICE);
            if (wm == null) return;
            View v = (View) button;
            if (v.isAttachedToWindow()) {
                wm.removeView(v);
            }
            wm.addView(v,
                    (WindowManager.LayoutParams)
                            params);
        } catch (Throwable ignored) {
        }
    }
}
