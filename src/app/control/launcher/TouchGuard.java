/* M1 provenance: exact-patch-java. Verbatim from patches/src/TouchGuard.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Homescreen touch unblock (new in 3.154, Tim on
 * 3.152/3.153: "touch is being blocked on the
 * homescreen", everywhere).
 *
 * Audit finding: no patch changed any touch flag,
 * window flag or onTouchEvent (smali diff vs 3.147:
 * CircleMenuView geometry hooks + strip alpha,
 * MainActivity search-field elevation/bringToFront +
 * CrashGuard hooks, RingSearchBox idle timeout;
 * PagerLayout and OverlayRingService untouched).
 * The full-screen touch eater in this design is
 * state, not a view: PagerLayout.dispatchTouchEvent
 * routes EVERY touch to the menu handler while its
 * menuOpen flag is true and never dispatches to the
 * home children; the handler returns false when the
 * ring is not open. So menuOpen stuck true while the
 * ring is closed (or hosted by the overlay instead
 * of the stage) blocks touch everywhere on the home
 * screen with nothing visible. Several close paths
 * (attachTo host switch, goBack from search,
 * debug-badge toggle, dialer, leaf actions) close
 * the ring without onDismiss, and onPause only
 * cleared menuOpen when the ring was still open, so
 * the flag can stick across exactly the swipe-down /
 * crash / host-switch sequences Tim hit.
 *
 * Fix, three layers:
 * 1. PagerLayout smali guard: menuOpen with no menu
 *    actually open self-heals to false and the event
 *    falls through to normal home dispatch.
 * 2. This class, called from MainActivity.onResume
 *    and at the top of the menu touch handler:
 *    reconcile menuOpen / search-field visibility
 *    with the ring's real open+hosted state.
 * 3. Search field elevation patch removed in smali;
 *    CrashGuard dialog is outside-touch cancelable.
 *
 * Reflection is used so this drop-in class needs no
 * compile-time stubs for MainActivity internals.
 * Everything is guarded: TouchGuard must never be
 * the thing that crashes or blocks touch.
 */
public final class TouchGuard {

    private TouchGuard() {}

    // ---- pure logic (harness-tested) ----

    /** Pager should route touches to the menu only
     *  while a menu is actually open. */
    public static boolean routeToMenu(boolean menuOpen,
                                      boolean anyMenuOpen) {
        return menuOpen && anyMenuOpen;
    }

    /** Stuck state: pager thinks menu is open but the
     *  ring is closed or hosted elsewhere. */
    public static boolean shouldClearMenu(
            boolean menuOpen, boolean ringOpen,
            boolean ringHostedHere) {
        return menuOpen && !(ringOpen && ringHostedHere);
    }

    /** Search field must not stay visible (or elevated
     *  over home) once the ring is closed/elsewhere. */
    public static boolean shouldHideSearchField(
            boolean fieldVisible, boolean ringOpen,
            boolean ringHostedHere) {
        return fieldVisible
                && !(ringOpen && ringHostedHere);
    }

    // ---- Android side ----

    private static final java.util.Map<String, Field>
            FIELD_CACHE = new java.util.HashMap<>();

    private static Object field(Object target, String name)
            throws Exception {
        String key = target.getClass().getName()
                + '#' + name;
        Field f = FIELD_CACHE.get(key);
        if (f == null) {
            f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            FIELD_CACHE.put(key, f);
        }
        return f.get(target);
    }

    private static boolean callBool(Object target,
                                    String name,
                                    Object... args)
            throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            types[i] = args[i] instanceof ViewGroup
                    ? ViewGroup.class
                    : args[i].getClass();
        }
        Method m = target.getClass()
                .getMethod(name, types);
        Object r = m.invoke(target, args);
        return r instanceof Boolean && (Boolean) r;
    }

    /**
     * Reconcile MainActivity touch state with reality.
     * Returns true if a stuck state was cleared (the
     * caller in the menu touch handler then drops
     * that one event; later events dispatch normally
     * because menuOpen is now false).
     */
    public static boolean reconcile(Activity activity) {
        try {
            if (activity == null) return false;
            Object pager = field(activity, "pager");
            Object menu = field(activity, "circleMenu");
            Object stage = field(activity, "stage");
            if (pager == null) return false;
            boolean menuOpen = callBool(pager, "isMenuOpen");
            boolean ringOpen = menu != null
                    && callBool(menu, "isOpen");
            boolean hosted = menu != null && stage != null
                    && callBool(menu, "hostedBy", stage);
            boolean cleared = false;
            if (shouldClearMenu(menuOpen, ringOpen, hosted)) {
                pager.getClass()
                        .getMethod("setMenuOpen",
                                boolean.class)
                        .invoke(pager, false);
                cleared = true;
            }
            Object fieldObj = null;
            try {
                fieldObj = field(activity,
                        "ringSearchField");
            } catch (Throwable ignored) {
            }
            if (fieldObj instanceof EditText) {
                EditText search = (EditText) fieldObj;
                // Never leave it elevated over home.
                search.setElevation(0f);
                if (shouldHideSearchField(
                        search.getVisibility()
                                == View.VISIBLE,
                        ringOpen, hosted)) {
                    search.setVisibility(View.GONE);
                    search.clearFocus();
                    cleared = true;
                }
            }
            return cleared;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
