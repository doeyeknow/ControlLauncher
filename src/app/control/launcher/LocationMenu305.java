package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 3.305 Location submenu (Tim: "Location
 * submenu should have the map in a circle
 * like the viewfinder with options for
 * share location, search nearby, map mode,
 * with the larger map zoom level change
 * based on tilt"; correction: "No only
 * open maps if the map is tapped").
 *
 * Main ring Location selected unchanged:
 * map inside the icon disc, address pill,
 * tilt-zoom preview. Enter (puck tap /
 * pressure pull) opens this submenu --
 * parent 16, large map circle centred
 * above the slider like the camera
 * viewfinder (2.16x min(rx,ry) capped,
 * canvas shell guarantee), options
 * around it: Share location, Search
 * nearby, Map mode, and (3.316, Tim:
 * "have street view") Street view as
 * the fourth main option. No Open-in-Maps
 * puck: Maps opens ONLY by tapping the
 * large map disc itself (inner disc,
 * excluding zoom badge / attribution /
 * option pucks), at the current tilt
 * zoom. Extreme-left tilt auto-open is
 * removed for Location; pressure pull /
 * volume up activate the selected option
 * only; slider + volume down rotate
 * options; tilt left/right only zooms
 * the large map; up/down tilt never
 * rotates options. Search nearby opens a
 * Maps nearby search only after explicit
 * category/text activation (labelled
 * search, not a Location map open).
 * Share / Map mode never open Maps.
 * Pressure: enter +20, nested +20, back
 * each -20 (RingZoom onOpenSubmenu /
 * onGoBack stack). Module "Location
 * submenu" default ON; OFF: tapping the
 * main Location map disc opens Maps
 * (map tapped), pressure enter still
 * opens the submenu.
 */
public final class LocationMenu305 {

    private LocationMenu305() {
    }

    public static final String MARKER =
            "location-submenu-3.305";
    public static final int PARENT = 16;

    public static final int LV_MAIN = 0;
    public static final int LV_SHARE = 1;
    public static final int LV_NEARBY = 2;
    public static final int LV_MODE = 3;

    /** Main options (3.316 adds Street
     *  view fourth). No Open-in-Maps puck
     *  (Tim correction: only tapping the
     *  map opens Maps; Street view is its
     *  own explicit panorama road). */
    public static final String[] OPTIONS305 =
            {"Share location",
                    "Search nearby",
                    "Map mode",
                    "Street view"};
    public static final int[] OPTION_GLYPHS305 =
            {7, 25, 31, 24};
    public static final String[] SHARE305 =
            {"Share address only",
                    "Share exact location pin"};
    public static final int[] SHARE_GLYPHS305 =
            {45, 24};
    public static final String[] NEARBY305 =
            {"Restaurants", "Coffee",
                    "Gas", "Groceries",
                    "Pharmacy", "ATM/Bank",
                    "Parking", "Hotels",
                    "Search text"};
    public static final int[]
            NEARBY_GLYPHS305 =
            {40, 5, 16, 17, 41, 42, 31, 0,
                    25};
    /** Nearby search queries per category
     *  (last = custom text road). */
    public static final String[]
            NEARBY_QUERIES305 =
            {"restaurants", "coffee",
                    "gas station",
                    "grocery store",
                    "pharmacy", "ATM",
                    "parking", "hotels", ""};

    // Maps-open road inventory (pure,
    // harness): ONLY large-map tap opens
    // Maps at the location; nearby search
    // is a separate explicit user search.
    public static final int ROAD_MAP_TAP305 =
            0;
    public static final int
            ROAD_NEARBY_SEARCH305 = 1;
    public static final int ROAD_TILT305 = 2;
    public static final int
            ROAD_PRESSURE305 = 3;
    public static final int ROAD_VOLUME305 =
            4;
    public static final int ROAD_OPTION305 =
            5;
    public static final int ROAD_SHARE305 =
            6;
    public static final int ROAD_MODE305 = 7;
    /** 3.316 explicit Street View option
     *  activation: opens a panorama, not
     *  the location map. */
    public static final int
            ROAD_STREETVIEW316 = 8;

    /** Pure 3.317: street view auto
     *  in circle at last zoom z20;
     *  hysteresis enter >=19.9, exit
     *  below 19.5 back to map. */
    public static boolean
            streetAtZoom317(float zoom,
                    boolean active) {
        if (!Float.isFinite(zoom)) {
            return false;
        }
        return active ? zoom >= 19.5f
                : zoom >= 19.9f;
    }

    /** Pure 3.318 street gate: armed
     *  only after map seen below 19.5
     *  this session, enter >=19.9,
     *  exit below 19.5. Entry at
     *  persisted z20 never shows
     *  street before zooming in. */
    public static boolean streetGate318(
            float zoom, boolean active,
            boolean armed) {
        return armed && streetAtZoom317(
                zoom, active);
    }

    public static boolean streetArm318(
            float zoom, boolean armed) {
        return armed || (Float.isFinite(zoom)
                && zoom < 19.5f);
    }

    public static boolean
            hierarchyDeferred318() {
        return true;
    }

    public static String
            hierarchy318Marker() {
        return "hierarchy-deferred-3.318";
    }

    /** Pure 3.317 keyless Street View
     *  embed URI for the in-circle
     *  panorama. Coordinates only when
     *  user zooms to z20 (explicit
     *  action), never logged. */
    public static String
            streetEmbedUri317(
                    boolean hasFix,
                    double lat, double lng) {
        if (!hasFix
                || !Double.isFinite(lat)
                || !Double.isFinite(lng)) {
            return null;
        }
        return "https://www.google.com"
                + "/maps?q=&layer=c&cbll="
                + String.format(
                        java.util.Locale.US,
                        "%.6f,%.6f", lat, lng)
                + "&cbp=11,0,0,0,0"
                + "&output=svembed";
    }

    // ---- 3.321 street blank fix ----
    public static final long
            STREET_TIMEOUT_MS321 = 12000L;
    public static String
            street321Marker() {
        return "street-dock-search-3.321";
    }
    /** Pure: panorama load timed out
     *  (blank white disc road). */
    public static boolean
            streetTimeout321(long startMs,
                    long nowMs,
                    boolean loaded) {
        return !loaded && startMs > 0
                && nowMs - startMs
                        >= STREET_TIMEOUT_MS321;
    }
    /** Pure: JS probe result means a
     *  panorama canvas/element exists. */
    public static boolean
            streetProbeOk321(String r) {
        return r != null
                && (r.contains("1")
                        || r.contains("true"));
    }
    /** Pure: keyless embed wrapped in
     *  an iframe on a google.com base
     *  (referer + frame context the
     *  svembed endpoint expects; bare
     *  top-level load rendered blank
     *  white in the WebView). */
    public static String
            streetEmbedHtml321(String uri) {
        if (uri == null) return null;
        return "<html><head><meta name="
                + "\"viewport\" content="
                + "\"width=device-width,"
                + "initial-scale=1\">"
                + "<style>html,body{margin:0;"
                + "padding:0;background:#000;"
                + "height:100%}iframe{border:0;"
                + "width:100%;height:100%}"
                + "</style></head><body>"
                + "<iframe src=\"" + uri
                + "\" allowfullscreen></iframe>"
                + "</body></html>";
    }

    // 3.317 in-circle street view state.
    private static WebView streetWeb317;
    private static View streetOverlay317;
    private static boolean streetActive317;
    private static boolean streetFailed317;
    private static String streetKey317;
    private static float streetCx317;
    private static float streetCy317;
    private static float streetR317;
    // 3.318: street only after a fresh
    // tilt to z20 inside this submenu
    // session. Entry (persisted/stale
    // z20) shows map first; arm once
    // zoom seen below 19.5 in-session.
    private static boolean streetArmed318;
    private static boolean streetSession318;
    private static boolean streetPending318;
    private static boolean streetLoaded321;
    private static long streetLoadStart321;
    private static String lastHierarchy318 =
            "";

    /** Pure 3.316: only the Street view
     *  option road opens a panorama. */
    public static boolean opensStreetView316(
            int road) {
        return road == ROAD_STREETVIEW316;
    }

    /** Pure: does this road open Maps at
     *  the current location? Only the
     *  large-map tap. Nearby search opens
     *  a search, never the location map. */
    public static boolean opensMaps305(
            int road) {
        return road == ROAD_MAP_TAP305;
    }

    public static boolean opensSearch305(
            int road) {
        return road
                == ROAD_NEARBY_SEARCH305;
    }

    // Main-ring enter decisions.
    public static final int ENTER_SUBMENU305 =
            0;
    public static final int
            ENTER_OPEN_MAPS305 = 1;

    /** Pure: main Location enter road.
     *  Module ON: tap + pressure both
     *  enter the submenu (puck tap is
     *  enter, not a map tap). Module OFF:
     *  finger tap on the map disc opens
     *  Maps (map tapped); pressure enter
     *  still opens the submenu, never
     *  Maps. */
    public static int enterDecision305(
            boolean submenuModuleOn,
            boolean fingerDown) {
        if (!submenuModuleOn
                && fingerDown) {
            return ENTER_OPEN_MAPS305;
        }
        return ENTER_SUBMENU305;
    }

    /** Pure: option labels per level. */
    public static String[] options305(
            int level) {
        switch (level) {
            case LV_SHARE:
                return SHARE305;
            case LV_NEARBY:
                return NEARBY305;
            case LV_MODE:
                return LocationPin287
                        .MODE_NAMES305;
            default:
                return OPTIONS305;
        }
    }

    /** Pure 3.315 custom Search-nearby
     *  icon catalog key per label
     *  (main option + categories);
     *  unique badge detail, glyph per
     *  category in NEARBY_GLYPHS305. */
    public static String nearbyIconKey315(
            String label) {
        if (label == null) return null;
        switch (label) {
            case "Search nearby":
                return "nearby/search-nearby";
            case "Restaurants":
                return "nearby/restaurants";
            case "Coffee":
                return "nearby/coffee";
            case "Gas":
                return "nearby/gas";
            case "Groceries":
                return "nearby/groceries";
            case "Pharmacy":
                return "nearby/pharmacy";
            case "ATM/Bank":
                return "nearby/atm-bank";
            case "Parking":
                return "nearby/parking";
            case "Hotels":
                return "nearby/hotels";
            case "Search text":
                return "nearby/search-text";
            default:
                return null;
        }
    }

    public static int[] glyphs305(
            int level) {
        switch (level) {
            case LV_SHARE:
                return SHARE_GLYPHS305;
            case LV_NEARBY:
                return NEARBY_GLYPHS305;
            case LV_MODE:
                return new int[]{5, 24, 8,
                        31};
            default:
                return OPTION_GLYPHS305;
        }
    }

    public static String levelTitle305(
            int level) {
        switch (level) {
            case LV_SHARE:
                return "Location · Share";
            case LV_NEARBY:
                return "Location · Search"
                        + " nearby";
            case LV_MODE:
                return "Location · Map mode";
            default:
                return "Location";
        }
    }

    /** Pure: large-disc tap hit. Inner
     *  disc only (outer rim band belongs
     *  to option pucks), excluding the
     *  zoom badge (upper-right rim) and
     *  the attribution strip (lower
     *  chord). */
    public static boolean mapTapHit305(
            float x, float y, float cx,
            float cy, float r) {
        if (!(r > 0f)) return false;
        float dx = x - cx;
        float dy = y - cy;
        float inner = r * 0.82f;
        if (dx * dx + dy * dy
                > inner * inner) {
            return false;
        }
        // Attribution strip.
        if (dy > r * 0.62f) return false;
        // Zoom badge upper-right.
        float bx = cx + r * 0.72f;
        float by = cy - r * 0.72f;
        float bdx = x - bx;
        float bdy = y - by;
        float br = r * 0.22f;
        return bdx * bdx + bdy * bdy
                > br * br;
    }

    /** Pure: pressure position for a
     *  Location stack depth (main ring 0,
     *  submenu 20, nested 40), clamped
     *  0..100 like the band model. */
    public static int positionForDepth305(
            int depth) {
        return Math.max(0,
                Math.min(100, depth * 20));
    }

    // ---- state ----
    private static int level305 = LV_MAIN;
    private static int mainSel305 = 0;
    private static volatile boolean
            active305;
    private static float discCx305;
    private static float discCy305;
    private static float discR305;
    private static long discDrawnAt305;
    private static float downX305;
    private static float downY305;
    private static long downMs305;
    private static boolean downInDisc305;
    private static long rippleAt305;
    private static Paint paint305;
    private static long volLastStepMs305;
    private static long volLastActMs305;
    // 3.330 continuous ring zoom: the
    // large map disc grows out of the
    // selected Location puck (enter)
    // and shrinks back into it (back),
    // same view/canvas, sharing the
    // ring transition clock. No abrupt
    // new-view render.
    private static int transitionDir330;
    private static long transitionStart330;
    private static float[] transitionFrom330;
    private static float[] transitionTo330;

    public static String
            locationZoom330Marker() {
        return "location-ring-zoom-3.330";
    }

    /** Pure 3.330: disc geometry at eased
     *  progress t between puck and large
     *  disc {cx, cy, r} (either order). */
    public static float[]
            discGeometry330(float[] from,
                    float[] to, float t) {
        float e = RingZoom.ease(t);
        return new float[] {
                from[0] + (to[0] - from[0]) * e,
                from[1] + (to[1] - from[1]) * e,
                Math.max(1f, from[2]
                        + (to[2] - from[2]) * e)};
    }

    public static boolean
            transitionActive330() {
        return transitionDir330 != 0
                && transitionFrom330 != null;
    }

    private static void beginTransition330(
            View view, int dir,
            float[] from, float[] to) {
        try {
            if (view == null || from == null
                    || RingZoom
                            .transitionDuration330(
                                    view
                                            .getContext())
                            <= 0L) {
                transitionDir330 = 0;
                transitionFrom330 = null;
                transitionTo330 = null;
                return;
            }
            transitionDir330 = dir;
            transitionFrom330 = from;
            transitionTo330 = to;
            transitionStart330 = android.os
                    .SystemClock.uptimeMillis();
            view.postInvalidateOnAnimation();
        } catch (Throwable ignored) {
            transitionDir330 = 0;
        }
    }

    /** Back road: capture the live large
     *  disc and shrink it into the main
     *  Location puck while the main ring
     *  zooms back. Called before reset. */
    public static void beginBack330(
            View view, float[] puck) {
        float[] large = discR305 > 0f
                ? new float[] {discCx305,
                        discCy305, discR305}
                : null;
        beginTransition330(view,
                RingZoom.DIR_BACK, large,
                puck);
    }

    public static void
            clearTransition330() {
        transitionDir330 = 0;
        transitionFrom330 = null;
        transitionTo330 = null;
    }

    /** Progress sharing the ring zoom
     *  clock; own-clock fallback capped
     *  so a missed ring transition can
     *  never strand the disc mid-zoom. */
    private static float
            transitionProgress330(
                    View view) {
        float p = RingZoom
                .transitionProgress330(view,
                        transitionDir330);
        if (p >= 0f) return p;
        long dur = Math.max(1L, RingZoom
                .transitionDuration330(
                        view.getContext()));
        float own = (android.os.SystemClock
                .uptimeMillis()
                - transitionStart330)
                / (float) dur;
        return Math.max(0f,
                Math.min(1f, own));
    }

    public static int level305() {
        return level305;
    }

    public static boolean active305() {
        return active305;
    }

    /** Refresh active flag from ring state
     *  (RingZoom beforeDraw, beside the
     *  camera flag). */
    static void noteRing305(View view) {
        try {
            active305 = view != null
                    && boolField(view, "open")
                    && intField(view,
                            "parent", -1)
                            == PARENT;
        } catch (Throwable ignored) {
            active305 = false;
        }
    }

    public static void resetLevel305() {
        level305 = LV_MAIN;
        active305 = false;
    }

    public static boolean submenuOn305(
            Context ctx) {
        return ctx != null && Modules
                .isEnabled(ctx,
                        Modules
                                .LOCATION_SUBMENU);
    }

    /**
     * Hook: CircleMenuView.choose entry,
     * before CameraMenu294. Main Location
     * enter + parent-16 option choose.
     * True = handled.
     */
    public static boolean ringChoose(
            View view, int index) {
        try {
            if (view == null) return false;
            int parent = intField(view,
                    "parent", -1);
            if (parent == PARENT) {
                if (index >= 0
                        && index < options305(
                                level305).length) {
                    act305(view, index);
                }
                return true;
            }
            if (parent < 0 && Modules
                    .displayToInternal(index,
                            Modules
                                    .locationOnCached(),
                            Modules
                                    .cameraOnCached())
                    == -2) {
                enterFromMain305(view,
                        fingerDown305(view));
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** Main-ring Location enter. Finger
     *  tap with submenu module OFF opens
     *  Maps (map disc tapped); every
     *  other road opens the submenu. */
    public static void enterFromMain305(
            View view, boolean fingerDown) {
        try {
            if (view == null) return;
            int decision = enterDecision305(
                    submenuOn305(
                            view.getContext()),
                    fingerDown);
            if (decision
                    == ENTER_OPEN_MAPS305) {
                LocationPin287.openMaps(
                        view);
                return;
            }
            openSubmenu305(view);
        } catch (Throwable ignored) {
        }
    }

    public static void openSubmenu305(
            View view) {
        try {
            Context ctx = view.getContext();
            // 3.330: capture the selected
            // Location puck geometry first;
            // the large disc grows out of
            // it as the ring zooms in.
            float[] puck330 = RingZoom
                    .locationPuckGeometry330(
                            view);
            RingZoom.setParentPivot294(view,
                    PARENT);
            RingZoom.onOpenSubmenu(view);
            beginTransition330(view,
                    RingZoom.DIR_ENTER,
                    puck330, null);
            level305 = LV_MAIN;
            active305 = true;
            setField(view, "parent",
                    Integer.valueOf(PARENT));
            setField(view, "optionsParent",
                    Integer.valueOf(-1));
            setField(view, "inspectorMode",
                    Boolean.FALSE);
            setField(view, "items",
                    items305(ctx));
            setField(view, "customTitle",
                    levelTitle305(level305));
            setField(view, "itemsLoading",
                    Boolean.FALSE);
            setSpin305(view, mainSel305);
            rebuildIndex305(view);
            view.invalidate();
            RingZoom.forceHideSearchFieldOnly292(
                    view, "location-321");
            LocationPin287.maybeRefresh(
                    view);
            LocationPin287
                    .maybeRefreshAddress296(
                            view);
            StartupGuard.breadcrumb(ctx,
                    MARKER + " open sel="
                            + mainSel305);
        } catch (Throwable ignored) {
        }
    }

    private static void enterLevel305(
            View view, int level) {
        try {
            Context ctx = view.getContext();
            RingZoom.onOpenSubmenu(view);
            level305 = level;
            setField(view, "items",
                    items305(ctx));
            setField(view, "customTitle",
                    levelTitle305(level));
            int initial = level == LV_MODE
                    ? LocationPin287
                            .mapMode305(ctx)
                    : 0;
            setSpin305(view, initial);
            rebuildIndex305(view);
            view.invalidate();
            StartupGuard.breadcrumb(ctx,
                    MARKER + " enter level="
                            + level);
        } catch (Throwable ignored) {
        }
    }

    /** Back road: nested -> main options.
     *  Large map stays live. Called by
     *  RingZoom.onGoBack (which already
     *  decremented the pressure stack). */
    public static void backToMain305(
            View view) {
        try {
            Context ctx = view.getContext();
            level305 = LV_MAIN;
            setField(view, "items",
                    items305(ctx));
            setField(view, "customTitle",
                    levelTitle305(LV_MAIN));
            setSpin305(view, mainSel305);
            rebuildIndex305(view);
            view.invalidate();
        } catch (Throwable ignored) {
        }
    }

    private static List<Object> items305(
            Context ctx) {
        List<Object> out = new ArrayList<>();
        String[] labels = options305(
                level305);
        int[] glyphs = glyphs305(level305);
        for (int i = 0; i < labels.length;
                i++) {
            Object it = glyphItem305(
                    labels[i],
                    i < glyphs.length
                            ? glyphs[i] : 24,
                    detail305(ctx, i));
            if (it != null) out.add(it);
        }
        return out;
    }

    private static String detail305(
            Context ctx, int index) {
        try {
            if (level305 == LV_MAIN
                    && index == 2) {
                return LocationPin287
                        .modeName305(
                                LocationPin287
                                        .mapMode305(
                                                ctx));
            }
            if (level305 == LV_MAIN
                    && index == 3) {
                return LocationPin287
                                .hasFix305(ctx)
                        ? "panorama here"
                        : "no fix yet";
            }
            if (level305 == LV_MODE) {
                return index
                                == LocationPin287
                                        .mapMode305(
                                                ctx)
                        ? "current" : null;
            }
            if (level305 == LV_SHARE) {
                if (index == 0) {
                    return LocationPin287
                                    .addressText305(
                                            ctx)
                                    != null
                            ? "address only,"
                                    + " no pin"
                            : "no address yet";
                }
                return LocationPin287
                                .hasFix305(ctx)
                        ? "address + pin"
                        : "no fix yet";
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** Pill label: selected option + state
     *  (address pill is drawn under the
     *  large disc by drawShell305). */
    public static String pill305(
            Context ctx, int front) {
        String[] labels = options305(
                level305);
        if (front < 0
                || front >= labels.length) {
            return levelTitle305(level305);
        }
        String label = labels[front];
        if (level305 == LV_MAIN
                && front == 2) {
            return label + " · "
                    + LocationPin287
                            .modeName305(
                                    LocationPin287
                                            .mapMode305(
                                                    ctx));
        }
        if (level305 == LV_MODE
                && front == LocationPin287
                        .mapMode305(ctx)) {
            return label + " · current";
        }
        if (level305 == LV_NEARBY
                && front < NEARBY305.length
                - 1) {
            return label
                    + " · nearby search";
        }
        if (level305 == LV_MAIN
                && front == 3) {
            return label + " · panorama";
        }
        return label;
    }

    /** Activate front/selected option
     *  (puck tap / pressure pull / volume
     *  up). Never opens Maps at the
     *  location; nearby category/text is
     *  the explicit search road. */
    public static void act305(View view,
            int index) {
        try {
            Context ctx = view.getContext();
            if (level305 == LV_MAIN) {
                mainSel305 = Math.max(0,
                        Math.min(3, index));
                if (index == 3) {
                    openStreetView316(view);
                    return;
                }
                enterLevel305(view,
                        index == 0 ? LV_SHARE
                                : index == 1
                                        ? LV_NEARBY
                                        : LV_MODE);
                return;
            }
            if (level305 == LV_SHARE) {
                share305(view, index == 1);
                return;
            }
            if (level305 == LV_NEARBY) {
                if (index >= NEARBY305.length
                        - 1) {
                    nearbyText305(view);
                } else {
                    openNearby305(view,
                            NEARBY_QUERIES305[index],
                            NEARBY305[index]);
                }
                return;
            }
            if (level305 == LV_MODE) {
                int mode = LocationPin287
                        .setMapMode305(view,
                                index);
                Toast.makeText(ctx,
                        "Map mode: "
                                + LocationPin287
                                        .modeName305(
                                                mode),
                        Toast.LENGTH_SHORT)
                        .show();
                // Back to main options via
                // the goBack road so the
                // pressure stack decrements.
                goBack305(view);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 3.316 Street View road: explicit
     *  activation only. Opens the street-
     *  level panorama at the current fix
     *  via the google.streetview: intent
     *  (Google Maps / Street View app;
     *  no API key, no embedded panorama
     *  is faked -- Mapillary/OSM street
     *  imagery needs a key/coverage this
     *  build does not bundle, so the
     *  intent is the honest road, with
     *  web pano fallback). Coordinates go
     *  only into this user-initiated
     *  intent, never logged/reported.
     *  Ring stays open behind the
     *  panorama so Back returns to the
     *  Location submenu. No permission /
     *  no fix: plain toast + permission
     *  request once, nothing opens. */
    public static void openStreetView316(
            View view) {
        try {
            Context ctx = view.getContext();
            double[] fix = LocationPin287
                    .fixLatLng305(ctx);
            if (fix == null) {
                if (!LocationPin287
                        .hasPermission(ctx)) {
                    LocationPin287
                            .requestPermissionOnce305(
                                    view);
                    Toast.makeText(ctx,
                            "Allow location for"
                                    + " Street"
                                    + " view",
                            Toast.LENGTH_LONG)
                            .show();
                } else {
                    Toast.makeText(ctx,
                            "No location fix"
                                    + " yet for"
                                    + " Street"
                                    + " view",
                            Toast.LENGTH_LONG)
                            .show();
                    LocationPin287
                            .maybeRefresh(view);
                }
                return;
            }
            String uri = LocationPin287
                    .streetViewUri316(true,
                            fix[0], fix[1]);
            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(uri));
            boolean mapsLaunchable =
                    SuspendRecovery281
                            .ensureLaunchable289(ctx,
                                    "com.google.android"
                                            + ".apps.maps");
            boolean started = false;
            try {
                if (!mapsLaunchable) {
                    throw new IllegalStateException(
                            "maps blocked");
                }
                Intent maps = new Intent(
                        intent);
                maps.setPackage(
                        "com.google.android.apps"
                                + ".maps");
                if (activityOf305(view)
                        == null) {
                    maps.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                }
                ctx.startActivity(maps);
                started = true;
            } catch (Throwable ignored) {
            }
            if (!started) {
                try {
                    if (activityOf305(view)
                            == null) {
                        intent.addFlags(Intent
                                .FLAG_ACTIVITY_NEW_TASK);
                    }
                    ctx.startActivity(intent);
                    started = true;
                } catch (Throwable ignored) {
                }
            }
            if (!started) {
                try {
                    Intent web = new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(LocationPin287
                                    .streetViewWebUri316(
                                            true,
                                            fix[0],
                                            fix[1])));
                    if (activityOf305(view)
                            == null) {
                        web.addFlags(Intent
                                .FLAG_ACTIVITY_NEW_TASK);
                    }
                    ctx.startActivity(web);
                    started = true;
                } catch (Throwable ignored) {
                }
            }
            if (!started) {
                Toast.makeText(ctx,
                        "No Street View or"
                                + " maps app found",
                        Toast.LENGTH_LONG)
                        .show();
            }
            StartupGuard.breadcrumb(ctx,
                    LocationPin287.MARKER_316
                            + " streetview"
                            + " started="
                            + started);
        } catch (Throwable ignored) {
        }
    }

    private static void goBack305(
            View view) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "goBack");
            m.setAccessible(true);
            m.invoke(view);
        } catch (Throwable ignored) {
            backToMain305(view);
        }
    }

    /** Share road: explicit activation
     *  only, Android share sheet, cancel
     *  returns to the submenu (ring stays
     *  at Share level). No background or
     *  live sharing. */
    private static void share305(
            View view, boolean exact) {
        Context ctx = view.getContext();
        String address = LocationPin287
                .addressText305(ctx);
        double[] fix = LocationPin287
                .fixLatLng305(ctx);
        String payload = LocationPin287
                .sharePayload305(exact,
                        address, fix != null,
                        fix == null ? Double.NaN
                                : fix[0],
                        fix == null ? Double.NaN
                                : fix[1]);
        if (payload == null) {
            if (!LocationPin287
                    .hasPermission(ctx)) {
                LocationPin287
                        .requestPermissionOnce305(
                                view);
                Toast.makeText(ctx,
                        "Allow location to"
                                + " share it",
                        Toast.LENGTH_LONG)
                        .show();
            } else {
                Toast.makeText(ctx, exact
                                ? "No location fix"
                                        + " yet"
                                : "No address yet"
                                        + " -- exact"
                                        + " pin still"
                                        + " works",
                        Toast.LENGTH_LONG)
                        .show();
                LocationPin287
                        .maybeRefreshAddress296(
                                view);
            }
            return;
        }
        try {
            Intent send = new Intent(
                    Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT,
                    payload);
            send.putExtra(
                    Intent.EXTRA_SUBJECT,
                    exact ? "My location"
                            : "My address");
            Intent chooser = Intent
                    .createChooser(send,
                            exact
                                    ? "Share exact"
                                            + " location"
                                    : "Share address"
                                            + " only");
            if (activityOf305(view)
                    == null) {
                chooser.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(chooser);
            StartupGuard.breadcrumb(ctx,
                    MARKER + " share exact="
                            + exact);
        } catch (Throwable t) {
            Toast.makeText(ctx,
                    "No app found to share"
                            + " with",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Nearby category/text activation:
     *  explicit Maps nearby SEARCH centred
     *  on the fix (not a Location map
     *  open). Geo intent with Maps guard,
     *  web fallback. Coordinates only in
     *  this user-initiated intent. */
    private static void openNearby305(
            View view, String query,
            String label) {
        Context ctx = view.getContext();
        double[] fix = LocationPin287
                .fixLatLng305(ctx);
        if (fix == null
                && !LocationPin287
                        .hasPermission(ctx)) {
            LocationPin287
                    .requestPermissionOnce305(
                            view);
            Toast.makeText(ctx,
                    "Allow location for"
                            + " nearby search",
                    Toast.LENGTH_LONG).show();
            return;
        }
        String uri = LocationPin287
                .nearbyUri305(query,
                        fix != null,
                        fix == null ? Double.NaN
                                : fix[0],
                        fix == null ? Double.NaN
                                : fix[1],
                        LocationPin287
                                .liveZoom294(
                                        ctx));
        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(uri));
        RingZoom.closeRingHost290(view);
        boolean mapsLaunchable =
                SuspendRecovery281
                        .ensureLaunchable289(ctx,
                                "com.google.android"
                                        + ".apps.maps");
        boolean started = false;
        try {
            if (!mapsLaunchable) {
                throw new IllegalStateException(
                        "maps blocked");
            }
            Intent maps = new Intent(intent);
            maps.setPackage(
                    "com.google.android.apps"
                            + ".maps");
            if (activityOf305(view)
                    == null) {
                maps.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(maps);
            started = true;
        } catch (Throwable ignored) {
        }
        if (!started) {
            try {
                if (activityOf305(view)
                        == null) {
                    intent.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                }
                ctx.startActivity(intent);
                started = true;
            } catch (Throwable ignored) {
            }
        }
        if (!started) {
            try {
                Intent web = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(LocationPin287
                                .nearbyWebUri305(
                                        query,
                                        fix != null,
                                        fix == null
                                                ? Double.NaN
                                                : fix[0],
                                        fix == null
                                                ? Double.NaN
                                                : fix[1])));
                if (activityOf305(view)
                        == null) {
                    web.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                }
                ctx.startActivity(web);
            } catch (Throwable ignored) {
                Toast.makeText(ctx,
                        "No maps app found"
                                + " for nearby"
                                + " search",
                        Toast.LENGTH_LONG)
                        .show();
            }
        }
        StartupGuard.breadcrumb(ctx,
                MARKER + " nearby search "
                        + label);
    }

    /** Custom nearby text: search field +
     *  keyboard (typing pauses sensor
     *  return via the existing keyboard
     *  gate), then the same explicit
     *  nearby-search road. */
    private static void nearbyText305(
            final View view) {
        Context ctx = view.getContext();
        Activity activity = activityOf305(
                view);
        if (activity == null) {
            Toast.makeText(ctx,
                    "Search text needs the"
                            + " home screen --"
                            + " pick a category",
                    Toast.LENGTH_LONG).show();
            return;
        }
        final EditText input =
                new EditText(activity);
        input.setHint("Search nearby…");
        input.setSingleLine(true);
        new AlertDialog.Builder(activity)
                .setTitle("Search nearby")
                .setView(input)
                .setPositiveButton("Search",
                        (d, w) -> {
                            String q = input
                                    .getText()
                                    .toString()
                                    .trim();
                            if (!q.isEmpty()) {
                                openNearby305(
                                        view, q,
                                        "custom");
                            }
                        })
                .setNegativeButton("Cancel",
                        null)
                .show();
        input.requestFocus();
    }

    /** Volume road in Location submenu:
     *  down rotates options (wrap, hold
     *  repeat throttled), up activates the
     *  selected option. Never opens Maps.
     *  True = consumed. */
    public static boolean handleVolume305(
            View view, int keyCode,
            int action, int repeat) {
        try {
            if (view == null || !active305) {
                return false;
            }
            long now = android.os.SystemClock
                    .uptimeMillis();
            int act = CameraModule313
                    .volumeAction313(keyCode,
                            action, repeat,
                            volLastStepMs305,
                            volLastActMs305,
                            now);
            if (act == CameraModule313.VOL_PASS) {
                return false;
            }
            if (act == CameraModule313.VOL_STEP) {
                volLastStepMs305 = now;
                stepNext305(view);
            } else if (act
                    == CameraModule313.VOL_SHUTTER) {
                volLastActMs305 = now;
                act305(view,
                        frontIndex305(view));
            }
            return true;
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static void stepNext305(
            View view) {
        try {
            int count = Math.max(1,
                    options305(level305)
                            .length);
            int next = CameraModule313
                    .nextIndex313(
                            frontIndex305(view),
                            count);
            try {
                Method spinTo = view.getClass()
                        .getDeclaredMethod(
                                "spinTo", int.class,
                                long.class);
                spinTo.setAccessible(true);
                spinTo.invoke(view, next,
                        android.os.SystemClock
                                .uptimeMillis());
            } catch (Throwable ignored) {
                setSpin305(view, next);
            }
            view.invalidate();
        } catch (Throwable ignored) {
        }
    }

    /** Large map shell, canvas-drawn in
     *  RingZoom.afterDraw call 2 (like the
     *  camera canvas shell): disc visible
     *  immediately even while tiles load /
     *  offline placeholder, never absent.
     *  Address pill one line under the
     *  disc (address only; fallback
     *  Location z## mode), download
     *  progress bar on its bottom edge. */
    public static void drawShell305(
            View view, Canvas canvas) {
        try {
            boolean inParent330 = view != null
                    && boolField(view, "open")
                    && intField(view,
                            "parent", -1)
                            == PARENT;
            boolean backZoom330 = view != null
                    && boolField(view, "open")
                    && !inParent330
                    && transitionDir330
                            == RingZoom.DIR_BACK
                    && transitionActive330();
            if (view == null
                    || canvas == null
                    || (!inParent330
                            && !backZoom330)) {
                return;
            }
            Context ctx = view.getContext();
            float density = view
                    .getResources()
                    .getDisplayMetrics()
                    .density;
            float rx = callFloat305(view,
                    "platformRx",
                    view.getWidth() * 0.38f);
            float ry = callFloat305(view,
                    "platformRy",
                    view.getHeight() * 0.30f);
            float[] b = CameraModule313
                    .discBounds313(rx, ry,
                            view.getWidth(),
                            view.getHeight(),
                            density,
                            sliderTop305(view,
                                    density),
                            0f);
            float targetCx330 = b[0];
            float targetCy330 = b[1];
            float targetR330 = b[2];
            // 3.372 (Tim: map bigger):
            // submenu disc grows to fill
            // width above the slider.
            float sliderTop372 =
                    sliderTop305(view, density);
            float bottom372 = sliderTop372 > 0f
                    ? sliderTop372
                            - 48f * density
                    : view.getHeight()
                            - 120f * density;
            targetR330 = Math.min(
                    view.getWidth() / 2f
                            - 4f * density,
                    Math.max(targetR330,
                            Math.min(
                                    targetR330
                                            * 1.18f,
                                    bottom372 / 2f)));
            targetCy330 = Math.max(
                    targetR330 + 8f * density,
                    bottom372 - targetR330);
            if (!(targetR330 > 0f)) return;
            float cx = targetCx330;
            float cy = targetCy330;
            float r = targetR330;
            boolean morphing330 = false;
            if (transitionActive330()
                    && ((transitionDir330
                                    == RingZoom
                                            .DIR_ENTER
                            && inParent330)
                            || backZoom330)) {
                float p330 =
                        transitionProgress330(
                                view);
                float[] from330 =
                        transitionFrom330;
                float[] to330 = backZoom330
                        && transitionTo330 != null
                        ? transitionTo330
                        : new float[] {
                                targetCx330,
                                targetCy330,
                                targetR330};
                float[] g330 = discGeometry330(
                        from330, to330, p330);
                cx = g330[0];
                cy = g330[1];
                r = g330[2];
                morphing330 = p330 < 1f;
                if (p330 >= 1f) {
                    clearTransition330();
                    if (backZoom330) return;
                    cx = targetCx330;
                    cy = targetCy330;
                    r = targetR330;
                } else {
                    view.postInvalidateOnAnimation();
                }
            }
            discCx305 = cx;
            discCy305 = cy;
            discR305 = r;
            // 3.317 street view auto in
            // circle at z20 (submenu large
            // disc; main icon disc stays
            // map). Zoom out returns map.
            // 3.330: street sync only once
            // the zoom settles, never a
            // WebView pop mid-morph.
            if (inParent330
                    && !morphing330) {
                syncStreet317(view, cx, cy, r);
            }
            discDrawnAt305 = System
                    .currentTimeMillis();
            if (paint305 == null) {
                paint305 = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
            }
            Paint paint = paint305;
            paint.setAlpha(255);
            paint.setColorFilter(null);
            if (morphing330
                    || backZoom330) {
                // Same large-disc view,
                // canvas-scaled about the
                // morphing centre: map,
                // wireframe, address bar
                // and badge all zoom as
                // one continuous disc.
                int save330 = canvas.save();
                try {
                    float k330 = r
                            / targetR330;
                    canvas.translate(cx, cy);
                    canvas.scale(k330, k330);
                    canvas.translate(
                            -targetCx330,
                            -targetCy330);
                    LocationPin287
                            .drawLargeMap305(
                                    view, canvas,
                                    targetCx330,
                                    targetCy330,
                                    targetR330,
                                    paint);
                } finally {
                    canvas.restoreToCount(
                            save330);
                }
            } else {
                LocationPin287.drawLargeMap305(
                        view, canvas, cx, cy, r,
                        paint);
            }
            // Tap ripple feedback.
            long rippleAge = System
                    .currentTimeMillis()
                    - rippleAt305;
            if (rippleAt305 > 0L
                    && rippleAge < 350L) {
                float f = rippleAge / 350f;
                paint.setStyle(
                        Paint.Style.STROKE);
                paint.setStrokeWidth(
                        3f * density);
                paint.setColor(0xFF2FE673);
                paint.setAlpha(Math.round(
                        200f * (1f - f)));
                canvas.drawCircle(cx, cy,
                        r * (0.25f
                                + 0.65f * f),
                        paint);
                paint.setAlpha(255);
                view.postInvalidateOnAnimation();
            }
            // 3.317 Tim shot 835: remove
            // duplicate address outside
            // the circle. Address lives
            // ONLY on the black bar inside
            // the disc (covering original
            // Esri attribution position,
            // credit smaller under address
            // on the bar). Ring label
            // touch-slider-only shows the
            // option name, never address.
            // Geometry kept only to anchor
            // the download progress bar.
            String pill = LocationPin287
                    .pillLabel294(ctx);
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(
                    Paint.Align.CENTER);
            paint.setFakeBoldText(false);
            paint.setTextSize(
                    14f * density);
            float maxW = Math.min(
                    view.getWidth()
                            - 32f * density,
                    r * 1.9f);
            float tw = paint.measureText(
                    pill);
            if (tw > maxW && tw > 0f) {
                paint.setTextSize(Math.max(
                        10f * density,
                        14f * density * maxW
                                / tw));
                tw = paint.measureText(
                        pill);
            }
            float pillW = tw
                    + 28f * density;
            float pillH = 30f * density;
            float pillCx = cx;
            float pillCy = cy + r
                    + 22f * density;
            // Download progress bar on the
            // pill bottom edge.
            if (OfflineMap302
                    .downloading()) {
                float frac = LocationPin287
                        .downloadBarFrac302(
                                OfflineMap302
                                        .progressPct());
                paint.setColor(0xFF2FE673);
                float barY = pillCy
                        + pillH / 2f
                        - 3f * density;
                canvas.drawRoundRect(
                        new RectF(pillCx
                                        - pillW
                                                / 2f
                                        + 6f
                                                * density,
                                barY,
                                pillCx - pillW
                                                / 2f
                                        + 6f
                                                * density
                                        + (pillW
                                                - 12f
                                                        * density)
                                                * frac,
                                barY + 3f
                                        * density),
                        1.5f * density,
                        1.5f * density,
                        paint);
            }
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    /** Large-map tap road (RingZoom
     *  onTouch hook; hook cannot consume,
     *  action fires on UP inside the inner
     *  disc). This is the ONLY road that
     *  opens Maps from the submenu, at the
     *  current tilt zoom, with the
     *  existing unsuspend/fallback guard
     *  inside openMaps. */
    public static boolean touch305(
            View view, MotionEvent e) {
        try {
            if (view == null || e == null
                    || !boolField(view, "open")
                    || intField(view,
                            "parent", -1)
                            != PARENT) {
                downInDisc305 = false;
                return false;
            }
            if (transitionActive330()) {
                downInDisc305 = false;
                return false;
            }
            if (streetActive317) {
                // Panorama pans in the
                // WebView; map-tap Maps
                // disabled at z20 street.
                downInDisc305 = false;
                return false;
            }
            int act = e.getActionMasked();
            boolean fresh = discR305 > 0f
                    && System
                                    .currentTimeMillis()
                            - discDrawnAt305
                            < 2000L;
            if (act
                    == MotionEvent.ACTION_DOWN) {
                downX305 = e.getX();
                downY305 = e.getY();
                downMs305 = System
                        .currentTimeMillis();
                downInDisc305 = fresh
                        && mapTapHit305(
                                e.getX(),
                                e.getY(),
                                discCx305,
                                discCy305,
                                discR305);
                return downInDisc305;
            }
            if (act == MotionEvent.ACTION_UP) {
                float density = view
                        .getResources()
                        .getDisplayMetrics()
                        .density;
                boolean tap = downInDisc305
                        && fresh
                        && System
                                        .currentTimeMillis()
                                        - downMs305
                                < 600L
                        && Math.hypot(
                                        e.getX()
                                                - downX305,
                                        e.getY()
                                                - downY305)
                                <= 24f * density
                        && mapTapHit305(
                                e.getX(),
                                e.getY(),
                                discCx305,
                                discCy305,
                                discR305);
                downInDisc305 = false;
                if (!tap) return false;
                rippleAt305 = System
                        .currentTimeMillis();
                view.invalidate();
                // Map tapped: open Maps at
                // current tilt zoom. Persist
                // zoom first (exit road).
                LocationPin287
                        .persistLiveZoom305(
                                view.getContext());
                view.postDelayed(() ->
                        LocationPin287
                                .openMaps(view),
                        180L);
                return true;
            }
            if (act == MotionEvent
                    .ACTION_CANCEL) {
                downInDisc305 = false;
            }
            return downInDisc305;
        } catch (Throwable ignored) {
            return false;
        }
    }

    // ---- reflection helpers (camera
    // menu pattern) ----

    private static Object glyphItem305(
            String label, int glyph,
            String detail) {
        try {
            Class<?> item = Class.forName(
                    "app.control.launcher"
                            + ".RingItems$Item");
            Object it = item.getMethod(
                    "glyph", String.class,
                    int.class,
                    Class.forName(
                            "app.control.launcher"
                                    + ".RingItems"
                                    + "$Action"))
                    .invoke(null, label, glyph,
                            null);
            if (detail != null) {
                item.getField("detail")
                        .set(it, detail);
            }
            return it;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void setField(Object o,
            String name, Object value) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            if (value instanceof Integer) {
                f.setInt(o, ((Integer) value)
                        .intValue());
            } else if (value
                    instanceof Boolean) {
                f.setBoolean(o,
                        ((Boolean) value)
                                .booleanValue());
            } else {
                f.set(o, value);
            }
        } catch (Throwable ignored) {
        }
    }

    private static int intField(Object o,
            String name, int def) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(o);
        } catch (Throwable ignored) {
            return def;
        }
    }

    private static boolean boolField(
            Object o, String name) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            return f.getBoolean(o);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean fingerDown305(
            View view) {
        return boolField(view,
                "fingerDown");
    }

    private static int frontIndex305(
            View view) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "frontIndex");
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof Number) {
                return ((Number) r)
                        .intValue();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static void setSpin305(
            View view, int index) {
        try {
            Field f = view.getClass()
                    .getDeclaredField("spin");
            f.setAccessible(true);
            Object spin = f.get(view);
            Method m = spin.getClass()
                    .getDeclaredMethod(
                            "setOffset",
                            double.class);
            m.setAccessible(true);
            int maxIdx = Math.max(0,
                    options305(level305).length
                            - 1);
            m.invoke(spin,
                    (double) Math.max(0,
                            Math.min(maxIdx,
                                    index)));
        } catch (Throwable ignored) {
        }
    }

    private static void rebuildIndex305(
            View view) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "rebuildLetterIndex");
            m.setAccessible(true);
            m.invoke(view);
        } catch (Throwable ignored) {
        }
    }

    private static float callFloat305(
            View view, String method,
            float def) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(method);
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof Number) {
                float v = ((Number) r)
                        .floatValue();
                if (v > 10f
                        && Float.isFinite(v)) {
                    return v;
                }
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    private static float sliderTop305(
            View view, float density) {
        float top = view.getHeight() * 0.84f;
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "slideAreaRect");
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof RectF) {
                float t = ((RectF) r).top;
                if (t > view.getHeight()
                        * 0.4f
                        && t <= view
                                .getHeight()) {
                    top = t;
                }
            }
        } catch (Throwable ignored) {
        }
        return top;
    }

    private static Activity activityOf305(
            View view) {
        try {
            Context c = view.getContext();
            while (c instanceof ContextWrapper) {
                if (c instanceof Activity) {
                    return (Activity) c;
                }
                c = ((ContextWrapper) c)
                        .getBaseContext();
            }
            return c instanceof Activity
                    ? (Activity) c : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ---- 3.317 street view in circle ----
    /** Called every ring draw from
     *  RingZoom: leaving Location /
     *  closing releases the panorama
     *  WebView (pause + destroy). */
    public static void noteRing317(
            View view) {
        try {
            boolean in = view != null
                    && boolField(view, "open")
                    && intField(view,
                            "parent", -1)
                            == PARENT;
            if (in && !streetSession318) {
                // Fresh entry: map first,
                // street disarmed until
                // zoom seen below 19.5.
                streetSession318 = true;
                streetArmed318 = false;
                releaseStreet317();
            } else if (!in) {
                streetSession318 = false;
                streetArmed318 = false;
                releaseStreet317();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void syncStreet317(
            View view, float cx, float cy,
            float r) {
        try {
            Context ctx = view.getContext();
            float zoom = LocationPin287
                    .liveZoom294(ctx);
            streetArmed318 = streetArm318(
                    zoom, streetArmed318);
            boolean want = streetGate318(
                    zoom, streetActive317,
                    streetArmed318);
            if (!want) {
                if (streetActive317
                        || streetWeb317
                                != null) {
                    releaseStreet317();
                }
                streetFailed317 = false;
                return;
            }
            double[] fix = LocationPin287
                    .fixLatLng305(ctx);
            if (fix == null) {
                // No fix/permission: map
                // stays, plain state via
                // large-disc text; Street
                // view option retained.
                if (streetActive317) {
                    releaseStreet317();
                }
                return;
            }
            if (streetFailed317) {
                return;
            }
            streetCx317 = cx;
            streetCy317 = cy;
            streetR317 = r;
            String key = String.format(
                    java.util.Locale.US,
                    "%.4f,%.4f", fix[0],
                    fix[1]);
            if (streetWeb317 == null) {
                // 3.318 attach posted after
                // traversal; next draw syncs
                // layout/load once attached.
                attachStreet317(view);
                return;
            }
            streetActive317 = true;
            layoutStreet317(view, cx, cy,
                    r);
            if (streetTimeout321(
                    streetLoadStart321,
                    android.os.SystemClock
                            .uptimeMillis(),
                    streetLoaded321)) {
                // Blank panorama: fall back
                // to map + toast; Street
                // view option retained.
                streetFailed317 = true;
                releaseStreet317();
                Toast.makeText(ctx,
                        "Street view blank"
                                + " in circle"
                                + " \u00b7 use"
                                + " Street view"
                                + " option",
                        Toast.LENGTH_LONG)
                        .show();
                return;
            }
            if (!key.equals(streetKey317)) {
                streetKey317 = key;
                String uri =
                        streetEmbedUri317(
                                true, fix[0],
                                fix[1]);
                if (uri != null) {
                    streetLoaded321 = false;
                    streetLoadStart321 =
                            android.os
                                    .SystemClock
                                    .uptimeMillis();
                    streetWeb317
                            .setVisibility(
                                    View.INVISIBLE);
                    streetWeb317
                            .loadDataWithBaseURL(
                                    "https://www"
                                            + ".google"
                                            + ".com/",
                                    streetEmbedHtml321(
                                            uri),
                                    "text/html",
                                    "UTF-8",
                                    null);
                }
            }
            if (streetOverlay317 != null) {
                streetOverlay317
                        .invalidate();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void attachStreet317(
            View view) {
        if (view == null
                || streetPending318
                || streetWeb317 != null) {
            return;
        }
        streetPending318 = true;
        lastHierarchy318 = "street-attach";
        new Handler(Looper.getMainLooper())
                .post(() -> {
                    streetPending318 = false;
                    // Recheck gate at run time:
                    // zoom/session may have
                    // changed since draw.
                    float z = LocationPin287
                            .liveZoom294(view
                                    .getContext());
                    if (!streetSession318
                            || !streetGate318(z,
                                    streetActive317,
                                    streetArmed318)) {
                        return;
                    }
                    attachStreetNow318(view);
                });
    }

    private static void attachStreetNow318(
            View view) {
        try {
            Context ctx = view.getContext();
            ViewGroup parent = view
                    .getParent() instanceof
                    ViewGroup
                    ? (ViewGroup) view
                            .getParent()
                    : null;
            if (parent == null) return;
            float density = view
                    .getResources()
                    .getDisplayMetrics()
                    .density;
            WebView web = new WebView(ctx);
            web.setOutlineProvider(
                    new ViewOutlineProvider() {
                        @Override
                        public void getOutline(
                                View v,
                                android.graphics
                                        .Outline o) {
                            o.setOval(0, 0,
                                    v.getWidth(),
                                    v.getHeight());
                        }
                    });
            web.setClipToOutline(true);
            web.setBackgroundColor(
                    Color.BLACK);
            WebSettings ws =
                    web.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setDatabaseEnabled(true);
            ws.setCacheMode(WebSettings
                    .LOAD_DEFAULT);
            ws.setMixedContentMode(
                    WebSettings
                            .MIXED_CONTENT_ALWAYS_ALLOW);
            ws.setMediaPlaybackRequiresUserGesture(
                    false);
            ws.setLoadWithOverviewMode(
                    true);
            ws.setUseWideViewPort(true);
            try {
                android.webkit.CookieManager
                        cm = android.webkit
                                .CookieManager
                                .getInstance();
                cm.setAcceptCookie(true);
                cm.setAcceptThirdPartyCookies(
                        web, true);
            } catch (Throwable ignored) {
            }
            web.setWebViewClient(
                    new WebViewClient() {
                        @Override
                        public void onPageFinished(
                                WebView v,
                                String url) {
                            probeStreet321(v, 0);
                        }

                        @Override
                        public void
                                onReceivedHttpError(
                                        WebView v,
                                        android.webkit
                                                .WebResourceRequest
                                                req,
                                        android.webkit
                                                .WebResourceResponse
                                                resp) {
                            if (req != null
                                    && req
                                            .isForMainFrame()
                                    && resp != null
                                    && resp
                                            .getStatusCode()
                                            >= 400) {
                                streetFailed317 =
                                        true;
                                releaseStreet317();
                            }
                        }

                        @Override
                        public void
                                onReceivedError(
                                        WebView v,
                                        int code,
                                        String desc,
                                        String url) {
                            // Embed blocked /
                            // no coverage:
                            // fall back to map
                            // + Street view
                            // option road.
                            streetFailed317 =
                                    true;
                            releaseStreet317();
                            Toast.makeText(
                                    ctx,
                                    "Street view"
                                            + " unavailable"
                                            + " in circle"
                                            + " \\u00b7 use"
                                            + " Street"
                                            + " view"
                                            + " option",
                                    Toast.LENGTH_LONG)
                                    .show();
                        }
                    });
            web.setVisibility(
                    View.INVISIBLE);
            parent.addView(web,
                    new ViewGroup
                            .LayoutParams(1, 1));
            web.setElevation(24f * density);
            streetWeb317 = web;
            // Overlay above panorama:
            // globe/address/credit/dot/
            // badge; non-clickable so
            // panorama pan touches pass.
            View overlay = new View(ctx) {
                @Override
                protected void onDraw(
                        Canvas canvas) {
                    super.onDraw(canvas);
                    Paint paint = new Paint(
                            Paint.ANTI_ALIAS_FLAG);
                    if (!streetLoaded321) {
                        // Loading state over
                        // the map, never a
                        // white disc.
                        paint.setStyle(
                                Paint.Style.FILL);
                        paint.setColor(
                                0xE6081014);
                        canvas.drawCircle(
                                getWidth() / 2f,
                                getHeight() / 2f,
                                Math.min(
                                        getWidth(),
                                        getHeight())
                                        / 2f,
                                paint);
                    }
                    LocationPin287
                            .drawStreetOverlay317(
                                    getContext(),
                                    canvas,
                                    getWidth()
                                            / 2f,
                                    getHeight()
                                            / 2f,
                                    Math.min(
                                            getWidth(),
                                            getHeight())
                                            / 2f,
                                    paint);
                    if (!streetLoaded321) {
                        paint.setStyle(
                                Paint.Style.FILL);
                        paint.setColor(
                                Color.WHITE);
                        paint.setTextAlign(
                                Paint.Align.CENTER);
                        paint.setTextSize(
                                Math.max(28f,
                                        getWidth()
                                                * 0.045f));
                        canvas.drawText(
                                "Loading Street"
                                        + " View\u2026",
                                getWidth() / 2f,
                                getHeight() / 2f,
                                paint);
                    }
                    postInvalidateOnAnimation();
                }
            };
            overlay.setVisibility(
                    View.INVISIBLE);
            overlay.setClickable(false);
            overlay.setFocusable(false);
            parent.addView(overlay,
                    new ViewGroup
                            .LayoutParams(1, 1));
            overlay.setElevation(
                    25f * density);
            streetOverlay317 = overlay;
        } catch (Throwable ignored) {
            streetWeb317 = null;
            streetOverlay317 = null;
        }
    }

    private static void layoutStreet317(
            View view, float cx, float cy,
            float r) {
        if (streetWeb317 == null) return;
        final int left = Math.round(
                view.getLeft() + cx - r);
        final int top = Math.round(
                view.getTop() + cy - r);
        final int size = Math.round(r * 2f);
        if (streetWeb317.getLeft() == left
                && streetWeb317.getTop()
                        == top
                && streetWeb317.getWidth()
                        == size) {
            return;
        }
        streetWeb317.post(() -> {
            try {
                anchorStreet317(
                        streetWeb317, left,
                        top, size);
                if (streetOverlay317
                        != null) {
                    anchorStreet317(
                            streetOverlay317,
                            left, top, size);
                }
            } catch (Throwable ignored) {
            }
        });
    }

    private static void anchorStreet317(
            View child, int left, int top,
            int size) {
        if (child == null) return;
        ViewGroup.LayoutParams lp =
                child.getLayoutParams();
        ViewGroup.MarginLayoutParams mlp;
        if (lp instanceof ViewGroup
                .MarginLayoutParams) {
            mlp = (ViewGroup
                    .MarginLayoutParams) lp;
        } else {
            mlp = new ViewGroup
                    .MarginLayoutParams(
                            size, size);
        }
        mlp.width = size;
        mlp.height = size;
        mlp.leftMargin = left;
        mlp.topMargin = top;
        mlp.rightMargin = 0;
        mlp.bottomMargin = 0;
        if (mlp instanceof
                android.widget
                        .FrameLayout
                        .LayoutParams) {
            ((android.widget
                    .FrameLayout
                    .LayoutParams) mlp)
                    .gravity =
                    android.view.Gravity.TOP
                            | android.view
                                    .Gravity
                                    .LEFT;
        }
        child.setLayoutParams(mlp);
        child.layout(left, top,
                left + size, top + size);
        child.invalidateOutline();
        if (size > 1) {
            // 3.321: panorama WebView
            // stays invisible until the
            // JS probe sees a pano
            // canvas; overlay (loading)
            // shows immediately.
            boolean isWeb =
                    child instanceof WebView;
            child.setVisibility(isWeb
                    && !streetLoaded321
                    ? View.INVISIBLE
                    : View.VISIBLE);
        }
    }

    /** JS probe: panorama canvas in
     *  page or its iframe. Retries
     *  while loading; timeout in sync
     *  falls back to the map. */
    private static void probeStreet321(
            final WebView web,
            final int attempt) {
        try {
            if (web == null
                    || web != streetWeb317
                    || streetLoaded321) {
                return;
            }
            web.evaluateJavascript(
                    "(function(){try{"
                            + "if(document"
                            + ".querySelector("
                            + "'canvas'))"
                            + "return 1;"
                            + "var f=document"
                            + ".querySelector("
                            + "'iframe');"
                            + "if(f&&f.contentWindow)"
                            + "return 1;"
                            + "return 0;}catch(e)"
                            + "{return 1;}})()",
                    value -> {
                        if (streetProbeOk321(
                                value)) {
                            streetLoaded321 =
                                    true;
                            if (streetWeb317
                                    != null) {
                                streetWeb317
                                        .setVisibility(
                                                View.VISIBLE);
                            }
                        } else if (attempt
                                < 16) {
                            new Handler(Looper
                                    .getMainLooper())
                                    .postDelayed(
                                            () -> probeStreet321(
                                                    web,
                                                    attempt
                                                            + 1),
                                            500L);
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private static void releaseStreet317() {
        // 3.318: capture + clear first,
        // pause/blank/remove/destroy on
        // UI handler after traversal.
        // Duplicate releases no-op; never
        // removeView during draw.
        streetActive317 = false;
        streetLoaded321 = false;
        streetLoadStart321 = 0L;
        streetKey317 = null;
        final WebView web = streetWeb317;
        final View ov = streetOverlay317;
        streetWeb317 = null;
        streetOverlay317 = null;
        if (web == null && ov == null) {
            return;
        }
        lastHierarchy318 = "street-release";
        new Handler(Looper.getMainLooper())
                .post(() -> {
                    try {
                        if (ov != null) {
                            ov.setVisibility(
                                    View.GONE);
                            ViewGroup p = ov
                                    .getParent()
                                    instanceof
                                    ViewGroup
                                    ? (ViewGroup) ov
                                            .getParent()
                                    : null;
                            if (p != null
                                    && ov.getParent()
                                            == p) {
                                p.removeView(ov);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                    try {
                        if (web != null) {
                            web.setVisibility(
                                    View.GONE);
                            web.onPause();
                            web.loadUrl(
                                    "about:blank");
                            ViewGroup p = web
                                    .getParent()
                                    instanceof
                                    ViewGroup
                                    ? (ViewGroup) web
                                            .getParent()
                                    : null;
                            if (p != null
                                    && web.getParent()
                                            == p) {
                                p.removeView(web);
                            }
                            web.destroy();
                        }
                    } catch (Throwable ignored) {
                    }
                });
    }
}
