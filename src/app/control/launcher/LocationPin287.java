package app.control.launcher;

import android.Manifest;
import android.os.SystemClock;
import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Location main-ring item (3.287, Tim: "add
 * location to the main menu with an icon
 * circle of the current location on maps.
 * And when selected it opens maps").
 *
 * Display index 6 (after Connections, before
 * Settings); internal parent codes are NOT
 * shifted -- choose()/openMainSubRing287
 * remap display->internal so Settings=6,
 * Messages=9, Contacts=10, Search=14 etc.
 * keep their codes.
 *
 * Icon circle: circular-clipped mini map
 * centred on current coordinates with a
 * centre marker, from OpenStreetMap tiles
 * (tile.openstreetmap.org, zoom 16, only
 * the tiles covering the icon, fetched on
 * ring open when cache is stale >5 min or
 * moved >250 m; no background tracking, no
 * API key). Attribution "© OpenStreetMap"
 * is drawn tiny at the bottom of the map
 * circle. Cached bitmap + coords in private
 * storage so the ring opens instantly.
 * No permission / no fix / no network:
 * created map-pin icon fallback (PageGlyphs
 * 24 MAP in the puck, canvas pin in pin).
 * Coordinates are never logged.
 */
public final class LocationPin287 {

    /** Main-ring display index of Location. */
    public static final int DISPLAY_INDEX = 6;
    /** Main-ring item count with Location. */
    public static final int MAIN_COUNT = 13;
    /** PageGlyphs MAP pin. */
    public static final int GLYPH = 24;

    private static final String PREFS =
            "control_prefs";
    private static final long STALE_MS =
            5L * 60L * 1000L;
    private static final float MOVE_M = 250f;
    private static final int ZOOM = 16;
    /** 3.289 added setting: map zoom,
     *  default 16. 3.294 tilt zoom range
     *  z12 (full right) .. z19 (full
     *  left), neutral = this setting.
     *  3.316 (Tim: "add one more level
     *  of maps zoom"): range extends to
     *  z20 closest; providers top out at
     *  z19 tiles, so z20 composes from
     *  z19 parent tiles scaled 2x
     *  (overzoom) and still displays one
     *  level closer. */
    public static final String PREF_ZOOM =
            "location_map_zoom";
    private static volatile int currentZoom =
            ZOOM;
    private static volatile int cachedZoom =
            ZOOM;

    /** Pure: clamp map zoom setting.
     *  3.316 max z20 (was z19). */
    public static int clampZoom289(int z) {
        return Math.max(12, Math.min(20, z));
    }

    /** 3.316 provider tile ceiling: OSM
     *  street + Esri imagery/reference
     *  tiles are fetched at most z19;
     *  z20 is parent-tile overzoom. */
    public static final int
            PROVIDER_TILE_MAX_ZOOM_316 = 19;
    public static final String MARKER_316 =
            "location-zoom20-streetview-3.316"
                    + " street-circle-3.317";

    /** Pure 3.316: tile zoom actually
     *  fetched for a display zoom. */
    public static int tileZoom316(int zoom) {
        return Math.min(clampZoom289(zoom),
                PROVIDER_TILE_MAX_ZOOM_316);
    }

    /** Pure 3.316: overzoom scale applied
     *  to provider tiles when composing a
     *  display zoom beyond the provider
     *  ceiling (z20 from z19 tiles = 2x). */
    public static float overzoomScale316(
            int zoom) {
        int z = clampZoom289(zoom);
        return z <= PROVIDER_TILE_MAX_ZOOM_316
                ? 1f
                : (float) Math.pow(2.0, z
                        - PROVIDER_TILE_MAX_ZOOM_316);
    }

    /** Pure 3.316 Street View intent URI
     *  (explicit activation only; caller
     *  passes the fix only then). Null
     *  without a finite fix -- no fake
     *  panorama, no coordinate logging. */
    public static String streetViewUri316(
            boolean hasFix, double lat,
            double lng) {
        if (!hasFix || !Double.isFinite(lat)
                || !Double.isFinite(lng)) {
            return null;
        }
        return "google.streetview:cbll="
                + String.format(Locale.US,
                        "%.6f,%.6f", lat, lng);
    }

    /** Pure 3.316 Street View web pano
     *  fallback when no Street View /
     *  Maps handler answers the intent. */
    public static String
            streetViewWebUri316(
                    boolean hasFix, double lat,
                    double lng) {
        if (!hasFix || !Double.isFinite(lat)
                || !Double.isFinite(lng)) {
            return null;
        }
        return "https://www.google.com/maps/@"
                + "?api=1&map_action=pano"
                + "&viewpoint="
                + String.format(Locale.US,
                        "%.6f,%.6f", lat, lng);
    }

    // ---- 3.294 Location tilt zoom ----
    // Tim: "zoom by tilting left to right.
    // The more left I tilt the closer the
    // zoom" + "Within the location
    // circle": roll (left/right) maps to
    // map zoom INSIDE the fixed Location
    // circle only -- circle/puck/pin size
    // and position never change, tiles
    // scale/crop within the circular
    // clip, centre marker fixed centre.
    // Left roll is negative (rollDeg).
    // Neutral/upright (+-4deg deadzone) =
    // saved Map zoom setting (default
    // z16); full left -38deg = z20
    // closer (3.316, was z19), full
    // right +38deg = z12
    // wider, clamped, linear between.
    // Live preview only: saved setting is
    // unchanged, returning to neutral
    // returns zoom to the setting.
    public static final float ZOOM_MIN_294 =
            12f;
    public static final float ZOOM_MAX_294 =
            20f;
    public static final float
            ROLL_DEADZONE_294 = 4f;
    public static final float
            ROLL_FULL_294 = 38f;
    private static volatile float liveZoom294 =
            Float.NaN;
    private static volatile long
            liveZoomAtMs294;
    private static volatile long
            lastZoomFetchMs294;

    /** Marker: location-tilt-zoom-3.294 */
    public static String marker294() {
        return "location-tilt-zoom-3.294";
    }

    /** Pure: roll -> zoom. Left (negative
     *  roll) closer/higher zoom, right
     *  wider/lower, deadzone = default. */
    public static float zoomForRoll294(
            float rollDeg, float defaultZoom) {
        float def = clampZoomFloat294(
                defaultZoom);
        if (!Float.isFinite(rollDeg)
                || Math.abs(rollDeg)
                        <= ROLL_DEADZONE_294) {
            return def;
        }
        float t = Math.min(1f,
                (Math.abs(rollDeg)
                        - ROLL_DEADZONE_294)
                        / (ROLL_FULL_294
                                - ROLL_DEADZONE_294));
        return rollDeg < 0f
                ? def + (ZOOM_MAX_294 - def) * t
                : def - (def - ZOOM_MIN_294) * t;
    }

    public static float clampZoomFloat294(
            float z) {
        if (!Float.isFinite(z)) return ZOOM;
        return Math.max(ZOOM_MIN_294,
                Math.min(ZOOM_MAX_294, z));
    }

    /** Pure: one smoothing step toward the
     *  roll target (tau ~120ms), no jump,
     *  never overshoots. */
    public static float zoomStep294(
            float current, float target,
            long dtMs) {
        float t = clampZoomFloat294(target);
        if (!Float.isFinite(current)) return t;
        long dt = Math.max(1L,
                Math.min(100L, dtMs));
        float f = 1f - (float) Math.exp(
                -dt / 120f);
        float next = current
                + (t - current) * f;
        if (Math.abs(t - next) < 0.01f) {
            return t;
        }
        return clampZoomFloat294(next);
    }

    /** Pure: tile preview scale inside the
     *  fixed circle for live zoom vs the
     *  cached bitmap zoom. Circle radius
     *  itself never scales. */
    public static float tileScale294(
            float liveZoom, int cachedZoom) {
        float dz = clampZoomFloat294(liveZoom)
                - clampZoom289(cachedZoom);
        return (float) Math.pow(2.0, dz);
    }

    /** Pure: extreme-left opens Maps only
     *  deliberately beyond the zoom range:
     *  roll <= -55deg (zoom saturates at
     *  -38) held 500ms. Normal zoom
     *  angles can never fire it. */
    public static boolean
            extremeLeftOpens294(
                    float rollDeg,
                    long heldMs) {
        return Float.isFinite(rollDeg)
                && rollDeg <= -55f
                && heldMs >= 500L;
    }

    /** Live tilt zoom or saved setting. */
    public static float liveZoom294(
            Context ctx) {
        float live = liveZoom294;
        if (Float.isFinite(live)) {
            return clampZoomFloat294(live);
        }
        return ctx == null ? ZOOM
                : zoom289(ctx);
    }

    // ---- 3.295 satellite + cutoff fix ----
    // Tim screenshot z14: map bitmap was a
    // narrow cut-off oval inside the circle
    // with black sides. Root cause: preview
    // scale 2^(live-cached) < 1 when zooming
    // out shrank the whole bitmap inside the
    // clip (half = r*scale), revealing the
    // disc behind; attribution text at
    // r*0.16 was wider than the chord at
    // cy+0.92r and clipped. Fix: composed
    // bitmap carries 2x overscan (1024px,
    // geographic span 2x the circle span at
    // cached zoom) and drawn half is clamped
    // to at least the circle radius, so the
    // map fills the full circle at every
    // fractional zoom; attribution is fitted
    // to the chord inside the bottom edge.
    // Satellite: Esri World Imagery tiles
    // (keyless, tile/{z}/{y}/{x}, JPEG).
    // 3.295 closest zoom z18+; 3.296 (Tim:
    // "show satellite photo z14 to z16")
    // satellite from z14.0 through z16 and
    // closer (z14-z19), street below z14,
    // hysteresis off below z13.7, crossfade
    // on source swap. Saved default z16
    // neutral therefore shows satellite
    // when the module is on.
    // Service copyrightText verified
    // 2026-12-25: "Source: Esri, Vantor,
    // Earthstar Geographics, and the GIS
    // User Community".
    public static final int SOURCE_STREET =
            0;
    public static final int SOURCE_SAT = 1;
    /** 3.305 hybrid: Esri satellite base
     *  + World Transportation + World
     *  Boundaries/Places reference label
     *  overlays, natural colour. */
    public static final int SOURCE_HYBRID =
            2;
    // 3.305 map mode (Location submenu
    // Map mode + Finder Settings Home &
    // Scene): Auto = street tinted below
    // z14, satellite natural z14+ (prior
    // behaviour); Street/Satellite/Hybrid
    // force that source at every zoom.
    // Satellite module OFF forces street
    // in Auto/Satellite/Hybrid (module
    // road unchanged). Persisted; applies
    // icon disc + large submenu map + pin.
    public static final int MODE_AUTO305 = 0;
    public static final int MODE_STREET305 =
            1;
    public static final int MODE_SAT305 = 2;
    public static final int MODE_HYBRID305 =
            3;
    public static final String PREF_MODE305 =
            "location_map_mode_305";
    public static final String[] MODE_NAMES305 =
            {"Auto", "Street", "Satellite",
                    "Hybrid"};
    public static final String MARKER_305 =
            "location-submenu-3.305";

    /** Pure: map mode -> tile source.
     *  Auto keeps the z14 satellite
     *  hysteresis; forced modes ignore
     *  zoom; satellite module off forces
     *  street except explicit Street. */
    public static int sourceForMode305(
            int mode, boolean satelliteModuleOn,
            float zoom, boolean wasSatellite) {
        switch (mode) {
            case MODE_STREET305:
                return SOURCE_STREET;
            case MODE_SAT305:
                return satelliteModuleOn
                        ? SOURCE_SAT
                        : SOURCE_STREET;
            case MODE_HYBRID305:
                return satelliteModuleOn
                        ? SOURCE_HYBRID
                        : SOURCE_STREET;
            default:
                return satelliteWanted295(
                        satelliteModuleOn, zoom,
                        wasSatellite)
                        ? SOURCE_SAT
                        : SOURCE_STREET;
        }
    }

    public static int clampMode305(int m) {
        return Math.max(0, Math.min(3, m));
    }

    public static String modeName305(
            int mode) {
        return MODE_NAMES305[clampMode305(
                mode)];
    }

    public static int mapMode305(
            Context ctx) {
        try {
            Context app = ctx
                    .getApplicationContext();
            if (app == null) app = ctx;
            return clampMode305(app
                    .getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE)
                    .getInt(PREF_MODE305,
                            MODE_HYBRID305));
        } catch (Throwable ignored) {
            return MODE_HYBRID305;
        }
    }

    /** Pure 3.315: unset/new defaults
     *  Hybrid; explicit saved mode
     *  respected. */
    public static int defaultMode315(
            boolean savedPresent,
            int savedMode) {
        return savedPresent
                ? clampMode305(savedMode)
                : MODE_HYBRID305;
    }

    /** Set map mode + force a refetch at
     *  the new source (crossfade road in
     *  maybeRefresh). Returns new mode. */
    public static int setMapMode305(
            View view, int mode) {
        int m = clampMode305(mode);
        try {
            Context ctx = view.getContext();
            ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_MODE305, m)
                    .apply();
            lastFetchKey295 =
                    Integer.MIN_VALUE;
            lastCheckMs = 0L;
            satelliteActive295 = false;
            maybeRefresh(view);
        } catch (Throwable ignored) {
        }
        return m;
    }

    public static int cycleMapMode305(
            Context ctx) {
        int next = (mapMode305(ctx) + 1) % 4;
        try {
            ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_MODE305, next)
                    .apply();
            lastFetchKey295 =
                    Integer.MIN_VALUE;
            lastCheckMs = 0L;
            satelliteActive295 = false;
        } catch (Throwable ignored) {
        }
        return next;
    }

    /** Pure: attribution by source incl.
     *  hybrid (Esri reference layers share
     *  the Esri credit family). */
    public static String attribution305(
            int source, float r) {
        if (source == SOURCE_HYBRID) {
            return attribution295(
                    SOURCE_SAT, r);
        }
        return attribution295(source, r);
    }

    /** Pure: tint applies street only;
     *  satellite + hybrid natural. */
    public static boolean tintApplies305(
            int source, int level) {
        return tintApplies302(source, level);
    }

    /** Pure 3.315: street full tint,
     *  hybrid tinted by Location icon
     *  colour at reduced strength so
     *  satellite imagery + labels stay
     *  readable; pure satellite natural. */
    public static boolean tintApplies315(
            int source, int level) {
        return (source == SOURCE_STREET
                || source == SOURCE_HYBRID)
                && tintStrength302(level) > 0f;
    }

    public static float tintStrength315(
            int source, int level) {
        float base = tintStrength302(level);
        return source == SOURCE_HYBRID
                ? base * 0.45f : base;
    }
    public static final float SAT_ON_ZOOM =
            14f;
    public static final float SAT_OFF_ZOOM =
            13.7f;
    public static final float OVERSCAN_295 =
            2f;
    private static volatile boolean
            satelliteActive295;
    private static volatile int
            cachedSource295 = SOURCE_STREET;
    private static volatile boolean
            bitmapOverscan295;
    private static volatile Bitmap
            prevBitmap295;
    private static volatile int
            prevZoom295 = ZOOM;
    private static volatile int
            prevSource295 = SOURCE_STREET;
    private static volatile boolean
            prevOverscan295;
    private static volatile long
            fadeStartMs295;
    private static volatile int
            satelliteFailedZoom295 = -1;
    private static volatile long
            satelliteFailedAtMs295;
    private static volatile int
            lastFetchKey295 = Integer.MIN_VALUE;

    /** Marker: location-satellite-3.295 */
    public static String marker295() {
        return "location-satellite-3.295";
    }

    /** Marker: location-ring-disc-3.296 */
    public static String marker296() {
        return "location-ring-disc-3.296";
    }

    /** Marker: location-icon-disc-3.297 */
    public static String marker297() {
        return "location-icon-disc-3.297";
    }

    /** Pure: 3.297 icon-disc centre is the
     *  Location icon (puck) centre itself,
     *  never the ring centre (Tim shot 746:
     *  map was a giant background disc left
     *  of the black icon disc; "map inside
     *  the ring the location icon is in").
     *  Returns {puckX, puckY} unchanged at
     *  every expand factor. */
    public static float[] iconDiscCentre297(
            float puckX, float puckY,
            float expandFactor) {
        return new float[] {puckX, puckY};
    }

    /** Pure: 3.297 icon-disc radii: puck
     *  circle at rest/not selected, growing
     *  with spin expand + proximity to the
     *  second-ring cap (1.09*rx, 1.09*ry),
     *  never beyond. Same radii road as
     *  3.296; only centre/layer changed. */
    public static float[] iconDiscRadii297(
            float puckRadius, float rx,
            float ry, float expandFactor,
            float pScale) {
        return discRadii296(puckRadius, rx,
                ry, expandFactor, pScale);
    }

    // ---- 3.296 ring-fixed disc ----
    // Tim screenshot 742: enlarged map was
    // a huge screen circle hanging left of
    // the tilted ring. Tim: "expand to the
    // second ring but stay fixed to the
    // ring" + "I like the way it enlarges
    // as it gets closer... keep it
    // attached to the ring and have it
    // expand to the second ring".
    // Ring radii (RingZoom hologram):
    // puck orbit ellipse (rx,ry) = first
    // ring factor 1.00, chromatic arcs
    // 1.035/1.07, hologram depth layers
    // 1.09/1.18/1.27. Second ring here =
    // first hologram depth ring, factor
    // 1.09. Disc is an ellipse in the
    // ring plane centred on the ring
    // centre, drawn behind the pucks
    // under the exact ring transform
    // (centre shift + rotateY tilt +
    // pressure scale), so it foreshortens
    // and moves with the ring at every
    // size. Selected at rest factor 0.97
    // (inside the puck orbit); pulling
    // the phone closer (pressure display
    // scale 1.0 -> 1.6) grows the factor
    // smoothly to the 1.09 second-ring
    // cap, never beyond; pushing back
    // shrinks it. Spin proximity
    // (expandFactor295) lerps centre
    // puck -> ring centre and radii puck
    // circle -> disc ellipse.
    public static final float
            SECOND_RING_FACTOR_296 = 1.09f;
    public static final float
            REST_FACTOR_296 = 0.97f;
    // 3.299 (Tim shot 752: map contained
    // in the visible ring outline right of
    // the map, "enlarging to the third
    // green ring"): hologram depth rings
    // in RingZoom.drawHologram are layer
    // 1/2/3 = scale*(1+layer*0.09) =
    // 1.09 / 1.18 / 1.27 x (rx,ry), centre
    // (cx+centerDx+parallax*layer/1.5,
    // cy+centerDy+parallaxY*layer/1.5),
    // drawn screen-space in beforeDraw.
    // Disc uses that SAME centre/radii
    // source: rest = first ring 1.09,
    // proximity cap = third green ring
    // 1.27, never beyond.
    public static final float
            FIRST_RING_FACTOR_299 = 1.09f;
    public static final float
            THIRD_GREEN_RING_FACTOR_299 =
                    1.27f;

    /** Marker: location-ring-contained-3.299 */
    public static String marker299() {
        return "location-ring-contained-3.299";
    }

    /** Pure: disc factor vs ring radii:
     *  rest selected = first hologram
     *  ring 1.09, pull closer grows to
     *  third green ring 1.27 cap. */
    public static float discFactor299(
            float pScale) {
        // Pull-closer grow: rest display
        // scale ~1 = first ring, closest
        // ~1.25 = third green ring cap.
        float u = Float.isFinite(pScale)
                ? Math.max(0f, Math.min(1f,
                        (pScale - 1f) / 0.25f))
                : 0f;
        float grow = u * u * (3f - 2f * u);
        return FIRST_RING_FACTOR_299
                + (THIRD_GREEN_RING_FACTOR_299
                        - FIRST_RING_FACTOR_299)
                        * grow;
    }

    /** Pure: disc radii in hologram-ring
     *  screen coords: lerp puck circle ->
     *  ring ellipse (rx,ry)*factor*scale
     *  by spin expand. At expand=1 radii
     *  equal the ring outline radii for
     *  the current factor (rest 1.09,
     *  closest third green 1.27), aspect
     *  = ring ellipse aspect exactly. */
    public static float[] ringDiscRadii299(
            float puckRadius, float rx,
            float ry, float expandFactor,
            float pScale, float ringScale) {
        float f = Math.max(0f,
                Math.min(1f, expandFactor));
        float g = discFactor299(pScale)
                * Math.max(0.6f,
                        Math.min(1.6f,
                                ringScale));
        return new float[] {
                puckRadius + (rx * g
                        - puckRadius) * f,
                puckRadius + (ry * g
                        - puckRadius) * f};
    }

    /** Pure: disc centre lerped puck
     *  screen pos -> hologram ring centre
     *  by expand. At expand=1 centre is
     *  the ring outline centre exactly. */
    public static float[] ringDiscCentre299(
            float puckX, float puckY,
            float ringCx, float ringCy,
            float expandFactor) {
        return discCentre296(puckX, puckY,
                ringCx, ringCy, expandFactor);
    }

    /** Pure: proximity growth 0..1 from
     *  pressure display scale (1.0 rest,
     *  1.6 closest), smoothstep. */
    public static float pressureGrow296(
            float pScale) {
        if (!Float.isFinite(pScale)) {
            return 0f;
        }
        float t = Math.max(0f, Math.min(1f,
                (pScale - 1f) / 0.6f));
        return t * t * (3f - 2f * t);
    }

    /** Pure: disc ellipse factor vs ring
     *  radii: 0.97 selected at rest,
     *  growing with proximity to the 1.09
     *  second-ring cap, never beyond. */
    public static float discFactor296(
            float pScale) {
        return REST_FACTOR_296
                + (SECOND_RING_FACTOR_296
                        - REST_FACTOR_296)
                        * pressureGrow296(
                                pScale);
    }

    /** Pure: disc ellipse radii {radX,
     *  radY} lerped puck circle -> ring
     *  ellipse by spin expand factor. At
     *  expand=1, pScale>=1.6 radii are
     *  exactly the second ring
     *  (1.09*rx, 1.09*ry). */
    public static float[] discRadii296(
            float puckRadius, float rx,
            float ry, float expandFactor,
            float pScale) {
        float f = Math.max(0f,
                Math.min(1f, expandFactor));
        float g = discFactor296(pScale);
        return new float[] {
                puckRadius + (rx * g
                        - puckRadius) * f,
                puckRadius + (ry * g
                        - puckRadius) * f};
    }

    /** Pure: disc centre lerped puck ->
     *  ring centre by expand factor. At
     *  expand=1 centre is the ring centre
     *  exactly (same centre the hologram
     *  rings use, before the shared ring
     *  transform). */
    public static float[] discCentre296(
            float puckX, float puckY,
            float cx, float cy,
            float expandFactor) {
        float f = Math.max(0f,
                Math.min(1f, expandFactor));
        return new float[] {
                puckX + (cx - puckX) * f,
                puckY + (cy - puckY) * f};
    }

    /** Pure: satellite wanted? On at z14+
     *  (3.296, was z18+ in 3.295), stays on
     *  until zoom drops below 13.7
     *  (hysteresis, no threshold flicker).
     *  Module off = street at all zooms. */
    public static boolean satelliteWanted295(
            boolean moduleOn, float zoom,
            boolean wasSatellite) {
        if (!moduleOn
                || !Float.isFinite(zoom)) {
            return false;
        }
        return wasSatellite
                ? zoom >= SAT_OFF_ZOOM
                : zoom >= SAT_ON_ZOOM;
    }

    /** Pure: drawn bitmap half-size. Never
     *  below the circle radius (x1.02 bleed)
     *  so no black sides / flat edge can
     *  show at any fractional zoom. */
    public static float drawHalf295(float r,
            float liveZoom, int cachedZoom,
            boolean overscan) {
        float scale = tileScale294(liveZoom,
                cachedZoom)
                * (overscan ? OVERSCAN_295
                        : 1f);
        return Math.max(r * 1.02f, r * scale);
    }

    /** Pure: chord width of circle radius r
     *  at vertical offset yFrac*r. */
    public static float chordWidth295(
            float r, float yFrac) {
        float t = Math.max(-1f,
                Math.min(1f, yFrac));
        return 2f * r * (float) Math.sqrt(
                Math.max(0f, 1f - t * t));
    }

    /** Pure: attribution label by source and
     *  circle size (full credit on the
     *  enlarged map, short credit on the
     *  small puck/pin where full text
     *  cannot fit the chord). */
    public static String attribution295(
            int source, float r) {
        if (source == SOURCE_SAT) {
            return r >= 140f
                    ? "Esri, Vantor, Earthstar"
                            + " Geographics"
                    : "Esri \u00b7 Vantor";
        }
        return "\u00a9 OpenStreetMap";
    }

    /** Pure 3.317 full map credits for
     *  Finder Settings About (Tim:
     *  "They can be credit in about
     *  screen"). On-map: tiny provider
     *  credit stays under the address
     *  on the black bar inside the
     *  disc (terms on-map attribution);
     *  address covers the original
     *  Esri text position. */
    public static String mapCredits317() {
        return "Satellite / hybrid"
                + " imagery and labels:"
                + " Esri, Vantor, Earthstar"
                + " Geographics (Esri World"
                + " Imagery and reference"
                + " layers).\n\n"
                + "Street map: \u00a9"
                + " OpenStreetMap"
                + " contributors.\n\n"
                + "Address / place lookup:"
                + " Nominatim \u00a9"
                + " OpenStreetMap"
                + " contributors.\n\n"
                + "Street view panorama:"
                + " Google Street View.";
    }

    /** Pure: crossfade progress 0..1 over
     *  300ms after a source swap. */
    public static float fadeAlpha295(
            long elapsedMs) {
        if (elapsedMs <= 0L) return 0f;
        if (elapsedMs >= 300L) return 1f;
        return elapsedMs / 300f;
    }

    /** Pure: enlarged map radius when
     *  Location is selected -- fills the
     *  ring interior, thin hologram border
     *  only (Tim: "map bigger to take up
     *  the ring so there isn't a gap"). */
    public static float enlargedRadius295(
            float rx, float ry) {
        return Math.min(rx, ry) * 0.97f;
    }

    // ---- 3.300 map inside Location icon ring ----
    // Tim shot 757 + clarification: "The map
    // needs to be inside the location icon
    // ring" = the black disc containing the
    // large green pin, inside the green
    // hologram outlines centre-right. That
    // disc is the selected puck face.
    // 3.299 filled the hologram ELLIPSE
    // (orbit radii rx/ry x1.09..1.27,
    // beforeDraw behind pucks): giant map
    // left half, black puck + pin still
    // painted over it centre-right, blue
    // dot at ellipse centre far left. The
    // containment claim measured the wrong
    // ring. Now map fills the puck face
    // exactly, drawn in afterDraw call 1
    // under the exact puck transform over
    // the black face + pin glyph.
    // Single source variables (drawPucks):
    // centre (cx+cos(a)*rx, cy+sin(a)*ry),
    // a=(DISPLAY_INDEX-spinOffset)*2pi/count,
    // diameter=(0.48*depthF+0.52)*puckSize
    // x selected pulse (1.16+0.08*phase),
    // face radius=0.44*diameter. Map clip,
    // blue dot and attribution all use
    // that centre/radius (drawIconCircle).
    // Proximity enlargement is the ring
    // canvas pressure scale enlarging the
    // icon disc itself toward the third
    // green ring; map never paints outside
    // the icon disc. Giant ellipse road
    // deleted; only map draw sites left:
    // selected icon disc + slide-touch pin.
    public static final String MARKER_300 =
            "location-icon-ring-3.300";

    /** Pure: Location icon disc geometry
     *  {centreX, centreY, faceRadius} in
     *  ring coords, exactly drawPucks. */
    public static float[]
            iconDiscGeometry300(float cx,
                    float cy, float rx,
                    float ry, float puckSize,
                    double angleRad,
                    float pulsePhase,
                    boolean selected) {
        double depth = Math.cos(angleRad);
        float depthF = (float)
                ((depth + 1.0) / 2.0);
        float diameter = (0.48f * depthF
                + 0.52f) * puckSize;
        if (selected) {
            float p = Float.isFinite(pulsePhase)
                    ? Math.max(0f, Math.min(1f,
                            pulsePhase))
                    : 0.5f;
            diameter *= 1.16f + 0.08f * p;
        }
        return new float[] {
                cx + (float) (depth * rx),
                cy + (float) (Math.sin(angleRad)
                        * ry),
                0.44f * diameter};
    }

    /** Pure: every map bitmap draw road
     *  left in 3.300 (inventory asserted
     *  in harness; giant ellipse deleted). */
    public static String[] mapDrawRoads300() {
        return new String[] {
                "icon-disc-selected",
                "pin-slide-touch"};
    }

    // ---- 3.302 REVERT to 3.300 icon-ring
    // disc (Tim confirmed: "Yes, revert to
    // the 3.300 icon-ring map size", "the
    // map was better before"). The 3.301
    // second-green-ring expansion is
    // removed entirely: no zoom/proximity
    // disc expansion, no ellipse
    // beforeDraw road, no
    // fully-expanded-by-z14 sizing. Map
    // fills exactly inside the Location
    // icon ring/disc at selected puck
    // face size (shot 769), centre/radius
    // single source iconDiscGeometry300,
    // pressure scale enlarges the disc as
    // 3.300 did, blue dot exact centre,
    // attribution inside lower disc,
    // black disc/pin covered selected,
    // deselect pin puck returns. Tilt
    // changes tile zoom only (z12-z19,
    // satellite z14+); disc size does not
    // grow with zoom level. Kept from
    // 3.301: satellite pill threshold fix
    // below + pin hands-off cap.
    public static final String MARKER_302 =
            "location-icon-ring-3.302-revert";

    /** Marker: location-icon-ring-3.302-revert */
    public static String marker302() {
        return MARKER_302;
    }

    /** Pure: pill zoom number. Below the
     *  z14 satellite threshold the number
     *  never rounds up to 14 (shot 769:
     *  live zoom 13.5-13.99 rounded to
     *  "z14" while street tiles and no
     *  Satellite label showed). At/above
     *  14.0 satellite is wanted and the
     *  number rounds normally. */
    public static int pillZoomDisplay301(
            float zoom) {
        if (!Float.isFinite(zoom)) {
            return ZOOM;
        }
        int rounded = Math.round(zoom);
        return zoom < SAT_ON_ZOOM
                ? Math.min(13, rounded)
                : rounded;
    }

    /** Pure: map disc bounds
     *  {left, top, right, bottom,
     *  dotCx, dotCy} for the icon disc.
     *  Blue dot is exact disc centre at
     *  every tilt/roll/zoom: bounds and
     *  dot derive from the same
     *  centre/radius, no ellipse road. */
    public static float[] mapBounds302(
            float cx, float cy, float r) {
        return new float[] {cx - r, cy - r,
                cx + r, cy + r, cx, cy};
    }

    // ---- 3.302 street map tint ----
    // Tim: "Can we make the map tinted
    // to the color of the icon" +
    // refinement "The tint is removed
    // for satellite". Street tiles
    // (z<14 OSM, incl. satellite-
    // unavailable fallback street and
    // offline street) render duotone in
    // the Location icon colour: shadows
    // toward deep icon colour, highlights
    // toward pale icon tint, luminance /
    // roads / labels preserved.
    // Satellite (z>=14 Esri, online,
    // offline downloaded, slide-touch
    // pin) is always natural colour.
    // Crossfade at the z14 threshold
    // fades tint with the source fade,
    // no pop. Blue dot, attribution and
    // address pill are never tinted
    // (filter cleared before they draw).
    // Setting Off/Light/Medium/Strong
    // (default Medium) applies to street
    // only; Off = natural street too.
    public static final int
            LOCATION_TINT_DEFAULT_302 =
                    0xFF2FE673;
    public static final String
            PREF_TINT_LEVEL_302 =
                    "location_map_tint_302";
    public static final String
            PREF_TINT_COLOR_302 =
                    "location_icon_tint_302";
    public static final String[]
            TINT_NAMES_302 = {"Off", "Light",
                    "Medium", "Strong"};
    private static ColorMatrixColorFilter
            tintFilter302;
    private static long tintFilterKey302 =
            Long.MIN_VALUE;
    private static int tintLevelCache302 = 2;
    private static int tintColorCache302 =
            LOCATION_TINT_DEFAULT_302;
    private static long tintCacheAt302;

    /** Pure: tint strength per level
     *  0 Off, 1 Light, 2 Medium (default),
     *  3 Strong. */
    public static float tintStrength302(
            int level) {
        switch (level) {
            case 1:
                return 0.35f;
            case 2:
                return 0.65f;
            case 3:
                return 0.90f;
            default:
                return 0f;
        }
    }

    /** Pure: tint applies to street
     *  source only, never satellite. */
    public static boolean tintApplies302(
            int source, int level) {
        return source == SOURCE_STREET
                && tintStrength302(level) > 0f;
    }

    /**
     * Pure duotone ColorMatrix values:
     * out = mix(natural, shadow +
     * luminance*(highlight-shadow),
     * strength*fade). Shadow = tint*0.22,
     * highlight = tint mixed 72% to
     * white. Luminance ordering (roads,
     * labels, water) is preserved;
     * satellite never gets this matrix.
     */
    private static float tintScale315 = 1f;

    public static float[] tintMatrix302(
            int tintArgb, int level,
            float fade) {
        float k = tintStrength302(level)
                * Math.max(0f,
                        Math.min(1f, fade))
                * tintScale315;
        float[] m = new float[20];
        // Identity base.
        m[0] = m[6] = m[12] = m[18] = 1f;
        if (k <= 0f) return m;
        int[] tint = {(tintArgb >> 16)
                        & 0xFF,
                (tintArgb >> 8) & 0xFF,
                tintArgb & 0xFF};
        float[] lumW = {0.299f, 0.587f,
                0.114f};
        for (int c = 0; c < 3; c++) {
            float shadow = tint[c] * 0.22f;
            float high = tint[c]
                    + (255f - tint[c]) * 0.72f;
            float range = (high - shadow)
                    / 255f;
            for (int i = 0; i < 3; i++) {
                m[c * 5 + i] = k * range
                        * lumW[i]
                        + (i == c ? 1f - k
                                : 0f);
            }
            m[c * 5 + 4] = k * shadow;
        }
        return m;
    }

    /** Pure sample-pixel tint (mirrors
     *  tintMatrix302) for harness
     *  luminance/colour checks. */
    public static int applyTint302(
            int argb, int tintArgb, int level,
            int source) {
        if (!tintApplies302(source, level)) {
            return argb;
        }
        float[] m = tintMatrix302(tintArgb,
                level, 1f);
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int[] in = {r, g, b};
        int[] out = new int[3];
        for (int c = 0; c < 3; c++) {
            float v = m[c * 5] * in[0]
                    + m[c * 5 + 1] * in[1]
                    + m[c * 5 + 2] * in[2]
                    + m[c * 5 + 4];
            out[c] = Math.max(0,
                    Math.min(255,
                            Math.round(v)));
        }
        return (argb & 0xFF000000)
                | (out[0] << 16)
                | (out[1] << 8) | out[2];
    }

    /** Pure sample-pixel tint 3.315
     *  incl. hybrid reduced strength. */
    public static int applyTint315(
            int argb, int tintArgb, int level,
            int source) {
        if (!tintApplies315(source, level)) {
            return argb;
        }
        tintScale315 = source
                == SOURCE_HYBRID ? 0.45f : 1f;
        try {
            float[] m = tintMatrix302(
                    tintArgb, level, 1f);
            int[] in = {(argb >> 16) & 0xFF,
                    (argb >> 8) & 0xFF,
                    argb & 0xFF};
            int[] out = new int[3];
            for (int c = 0; c < 3; c++) {
                float v = m[c * 5] * in[0]
                        + m[c * 5 + 1] * in[1]
                        + m[c * 5 + 2] * in[2]
                        + m[c * 5 + 4];
                out[c] = Math.max(0,
                        Math.min(255,
                                Math.round(v)));
            }
            return (argb & 0xFF000000)
                    | (out[0] << 16)
                    | (out[1] << 8) | out[2];
        } finally {
            tintScale315 = 1f;
        }
    }

    /** Pure 3.315 wireframe interference
     *  layer: {offsetPx frac of density,
     *  alpha}. Three offset colour
     *  layers, slow 900ms shimmer, alpha
     *  bounded 24..64, never strobe/off. */
    public static float[] interference315(
            long nowMs, int layer) {
        int l = Math.max(0,
                Math.min(2, layer));
        float off = (l - 1) * 1.5f;
        double ph = (nowMs % 900L) / 900.0
                * Math.PI * 2.0
                + l * 2.1;
        // 3.317 more visible wireframe,
        // map/address still readable.
        float alpha = 66f + 26f
                * (float) Math.sin(ph);
        return new float[]{off,
                Math.max(40f,
                        Math.min(92f, alpha))};
    }

    /** Tint colour single source: custom
     *  icon colour pref wins, else the
     *  Location icon green. Level +
     *  colour cached 1s; filter cache key
     *  includes source/level/colour/fade
     *  bucket so theme/custom change
     *  retints and satellite stays
     *  natural. No per-frame allocation
     *  outside crossfade buckets. */
    private static void refreshTintCache302(
            Context ctx) {
        long now = System.currentTimeMillis();
        if (ctx == null
                || now - tintCacheAt302
                        < 1000L) {
            return;
        }
        tintCacheAt302 = now;
        try {
            SharedPreferences p = ctx
                    .getSharedPreferences(PREFS,
                            Context
                                    .MODE_PRIVATE);
            tintLevelCache302 = Math.max(0,
                    Math.min(3, p.getInt(
                            PREF_TINT_LEVEL_302,
                            2)));
            int custom = p.getInt(
                    PREF_TINT_COLOR_302, 0);
            tintColorCache302 = custom != 0
                    ? custom
                    : LOCATION_TINT_DEFAULT_302;
        } catch (Throwable ignored) {
        }
    }

    public static int tintLevel302(
            Context ctx) {
        refreshTintCache302(ctx);
        return tintLevelCache302;
    }

    public static int cycleTintLevel302(
            Context ctx) {
        int next = (tintLevel302(ctx) + 1)
                % 4;
        try {
            ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_TINT_LEVEL_302,
                            next)
                    .apply();
        } catch (Throwable ignored) {
        }
        tintLevelCache302 = next;
        tintCacheAt302 =
                System.currentTimeMillis();
        tintFilterKey302 = Long.MIN_VALUE;
        return next;
    }

    /** Colour filter for a bitmap source
     *  at a crossfade fraction, or null
     *  for natural (satellite / Off).
     *  Street tint fades in/out with the
     *  source crossfade at z14. */
    private static ColorMatrixColorFilter
            tintFilter302(Context ctx,
                    int source, float fade) {
        refreshTintCache302(ctx);
        if (!tintApplies315(source,
                tintLevelCache302)) {
            return null;
        }
        int bucket = Math.round(Math.max(0f,
                Math.min(1f, fade)) * 10f);
        if (bucket <= 0) return null;
        long key = ((long) tintColorCache302
                << 16)
                | ((long) tintLevelCache302
                        << 8) | ((long) source << 4)
                | bucket;
        if (key != tintFilterKey302
                || tintFilter302 == null) {
            tintFilterKey302 = key;
            tintScale315 = source
                    == SOURCE_HYBRID
                    ? 0.45f : 1f;
            try {
                tintFilter302 =
                        new ColorMatrixColorFilter(
                                new ColorMatrix(
                                        tintMatrix302(
                                                tintColorCache302,
                                                tintLevelCache302,
                                                bucket
                                                        / 10f)));
            } finally {
                tintScale315 = 1f;
            }
        }
        return tintFilter302;
    }

    /** Pure: every map bitmap draw road
     *  in 3.302 (inventory in harness):
     *  selected icon disc + slide-touch
     *  pin only. No second-ring ellipse
     *  road. */
    public static String[] mapDrawRoads302() {
        return new String[] {
                "icon-disc-selected",
                "pin-slide-touch"};
    }

    /** Pure: expansion factor from angular
     *  distance to front (0 at neighbour
     *  items, 1 selected), smoothstep so
     *  the map grows/shrinks with the spin
     *  and never jumps. */
    public static float expandFactor295(
            double angleRad, int count) {
        if (count < 2
                || !Double.isFinite(angleRad)) {
            return 0f;
        }
        double step = 2.0 * Math.PI / count;
        double a = Math.abs(angleRad)
                % (2.0 * Math.PI);
        if (a > Math.PI) {
            a = 2.0 * Math.PI - a;
        }
        float t = (float) Math.max(0.0,
                Math.min(1.0, 1.0 - a / step));
        return t * t * (3f - 2f * t);
    }

    /** Pure: interpolated map radius between
     *  puck icon and ring-filling circle. */
    public static float mapRadius295(
            float puckRadius, float rx,
            float ry, float expandFactor) {
        float f = Math.max(0f,
                Math.min(1f, expandFactor));
        return puckRadius
                + (enlargedRadius295(rx, ry)
                        - puckRadius) * f;
    }

    private static boolean satelliteModuleOn(
            Context ctx) {
        return ctx != null && Modules
                .isEnabled(ctx,
                        Modules.LOCATION_SATELLITE);
    }

    /** Desired source for the live zoom,
     *  updating hysteresis state. */
    private static int desiredSource295(
            Context ctx) {
        int src = sourceForMode305(
                ctx == null ? MODE_AUTO305
                        : mapMode305(ctx),
                satelliteModuleOn(ctx),
                liveZoom294(ctx),
                satelliteActive295);
        satelliteActive295 =
                src != SOURCE_STREET;
        return src;
    }

    /** Current desired source for pill /
     *  badge / diagnostics. */
    public static int desiredSource305(
            Context ctx) {
        return desiredSource295(ctx);
    }

    /** Pill text while Location selected. */
    public static String pillLabel294(
            Context ctx) {
        float z = liveZoom294(ctx);
        // 3.302 offline: display zoom is
        // capped at the downloaded set
        // (z16 tile scaled beyond), pill
        // says so; downloading progress is
        // the secondary state only while
        // the queue runs.
        boolean offline302 = ctx != null
                && !OfflineMap302.isOnline(ctx)
                && OfflineMap302.hasArea(ctx);
        // Offline zoom label is the real
        // zoom: z17-20 cache-on-view tiles
        // show when present (z20 composed
        // from cached z19 parent tiles),
        // parent-tile scale fallback when
        // missing.
        float dz = z;
        // 3.301: never display z14 below
        // the satellite threshold (shot
        // 769 z14 street, no Satellite).
        String base = "Location \u00b7 z"
                + pillZoomDisplay301(dz);
        String out;
        int wantSrc305 = ctx == null
                ? SOURCE_STREET
                : desiredSource295(ctx);
        if (wantSrc305 != SOURCE_STREET) {
            String srcName = wantSrc305
                            == SOURCE_HYBRID
                    ? "Hybrid" : "Satellite";
            if (satelliteFailedZoom295
                    == Math.round(z)
                    && cachedSource295
                            != wantSrc305
                    && !offline302) {
                out = base + " \u00b7 "
                        + srcName
                        + " unavailable";
            } else {
                out = base + " \u00b7 "
                        + srcName;
            }
        } else if (ctx != null
                && mapMode305(ctx)
                        == MODE_STREET305) {
            out = base + " \u00b7 Street";
        } else {
            out = base;
        }
        if (OfflineMap302.downloading()) {
            return out + " \u00b7 Downloading"
                    + " map "
                    + OfflineMap302
                            .progressPct()
                    + "%";
        }
        if (offline302) {
            String town = OfflineMap302
                    .townName(ctx);
            return out + " \u00b7 Offline"
                    + " \u00b7 cached "
                    + (town == null ? "map"
                            : town);
        }
        return out;
    }

    // ---- 3.296 address label ----
    // Tim: "can the location label show
    // the address". Pill primary line =
    // street address/locality, secondary =
    // pillLabel294 zoom/satellite state.
    // Reverse geocode async off UI thread:
    // Android Geocoder first, Nominatim/OSM
    // fallback only when Geocoder is
    // unavailable or returns nothing
    // (refresh-threshold gated, so at most
    // one lookup per stale/move refresh --
    // rate-limit respectful). Cached with
    // the map cache thresholds (no cache /
    // stale >5min / moved >250m), stored
    // only in private prefs on device,
    // never logged or reported, no
    // continuous tracking. Module
    // Location address label default ON;
    // off = prior "Location \u00b7 z##" only.
    private static volatile String
            cachedAddress296;
    private static volatile double
            addressLat296 = Double.NaN;
    private static volatile double
            addressLng296 = Double.NaN;
    private static volatile long
            addressAtMs296;
    private static volatile boolean
            addressRefreshing296;
    private static volatile long
            addressCheckMs296;
    private static volatile boolean
            addressCacheLoaded296;

    /** Pure: compose display address from
     *  geocoder parts; null when nothing
     *  usable. "123 Peralta Road, Taos,
     *  NM 87571" shape. */
    public static String composeAddress296(
            String thoroughfare,
            String subThoroughfare,
            String locality, String adminArea,
            String postalCode,
            String featureName) {
        String street = join296(
                subThoroughfare, thoroughfare);
        if (street == null
                && featureName != null
                && !featureName.trim()
                        .isEmpty()
                && !featureName.trim()
                        .matches("[0-9]+")) {
            street = featureName.trim();
        }
        String region = join296(adminArea,
                postalCode);
        String out = street;
        if (locality != null
                && !locality.trim().isEmpty()) {
            out = out == null
                    ? locality.trim()
                    : out + ", "
                            + locality.trim();
        }
        if (region != null) {
            out = out == null ? region
                    : out + ", " + region;
        }
        return out;
    }

    private static String join296(String a,
            String b) {
        String x = a == null ? ""
                : a.trim();
        String y = b == null ? ""
                : b.trim();
        if (x.isEmpty()) {
            return y.isEmpty() ? null : y;
        }
        return y.isEmpty() ? x : x + " " + y;
    }

    /**
     * Pure: pill lines. Tim 3.302:
     * "remove the labels second line if
     * there's an address available" --
     * address present (online or cached
     * offline) = ADDRESS ONLY, one line,
     * ellipsized to pill width, pill
     * height one-line, same for centred
     * and pin-attached pill. No address
     * (or address module off) = fallback
     * "Location - z##" + Satellite/
     * street/offline/download state, so
     * zoom/source stays visible.
     * Download progress never re-adds a
     * text line under an address: it is
     * the pill-edge progress bar
     * (showDownloadBar302) plus Settings
     * status.
     */
    public static String[] pillLines296(
            String address, String secondary,
            boolean moduleOn) {
        if (!moduleOn || address == null
                || address.trim().isEmpty()) {
            return new String[] {secondary};
        }
        return new String[] {
                address.trim()};
    }

    /** Pure: download indicator is a
     *  tiny progress bar on the pill
     *  bottom edge while a pack
     *  downloads -- never a second text
     *  line under an address. */
    public static boolean
            showDownloadBar302(
                    boolean downloading) {
        return downloading;
    }

    /** Pure: progress bar fill fraction
     *  0..1 from percent. */
    public static float downloadBarFrac302(
            int pct) {
        return Math.max(0f, Math.min(1f,
                pct / 100f));
    }

    /** Pure: address refresh thresholds,
     *  same as map cache. */
    public static boolean
            addressRefreshNeeded296(
                    boolean hasAddress,
                    long ageMs,
                    float movedMeters) {
        return refreshNeeded(hasAddress,
                ageMs, movedMeters);
    }

    private static void loadAddressCache296(
            Context ctx) {
        if (addressCacheLoaded296
                || ctx == null) {
            return;
        }
        addressCacheLoaded296 = true;
        try {
            SharedPreferences p = ctx
                    .getSharedPreferences(PREFS,
                            Context
                                    .MODE_PRIVATE);
            cachedAddress296 = p.getString(
                    "loc_addr_text", null);
            addressLat296 = Double
                    .longBitsToDouble(p.getLong(
                            "loc_addr_lat",
                            Double.doubleToLongBits(
                                    Double.NaN)));
            addressLng296 = Double
                    .longBitsToDouble(p.getLong(
                            "loc_addr_lng",
                            Double.doubleToLongBits(
                                    Double.NaN)));
            addressAtMs296 = p.getLong(
                    "loc_addr_at", 0L);
        } catch (Throwable ignored) {
        }
    }

    /** Cached address for the pill, or null
     *  (module off / none yet / no fix).
     *  Display only; never logged. */
    public static String addressLabel296(
            Context ctx) {
        try {
            if (ctx == null || !Modules
                    .isEnabled(ctx, Modules
                            .LOCATION_ADDRESS)) {
                return null;
            }
            loadAddressCache296(ctx);
            return cachedAddress296;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Kick async reverse geocode when the
     *  address cache is missing/stale/moved
     *  past thresholds. Safe every draw;
     *  30s check throttle + in-flight flag.
     *  Failure keeps prior label, retries
     *  on next threshold refresh. */
    public static void maybeRefreshAddress296(
            final View view) {
        try {
            if (view == null
                    || addressRefreshing296) {
                return;
            }
            final Context context = view
                    .getContext()
                    .getApplicationContext();
            if (context == null || !Modules
                    .isEnabled(context, Modules
                            .LOCATION_ADDRESS)
                    || !hasPermission(context)
                    || !OfflineMap302
                            .isOnline(context)) {
                // 3.302 offline: cached
                // address label stays, no
                // geocode attempt.
                return;
            }
            long now = System
                    .currentTimeMillis();
            if (now - addressCheckMs296
                    < 30000L
                    && cachedAddress296 != null) {
                return;
            }
            addressCheckMs296 = now;
            loadAddressCache296(context);
            final Location fix =
                    lastKnown(context);
            if (fix == null) return;
            float moved = Float.NaN;
            if (Double.isFinite(addressLat296)
                    && Double.isFinite(
                            addressLng296)) {
                float[] d = new float[1];
                Location.distanceBetween(
                        addressLat296,
                        addressLng296,
                        fix.getLatitude(),
                        fix.getLongitude(), d);
                moved = d[0];
            }
            long age = addressAtMs296 > 0
                    ? now - addressAtMs296
                    : Long.MAX_VALUE;
            if (!addressRefreshNeeded296(
                    cachedAddress296 != null,
                    age, moved)) {
                return;
            }
            addressRefreshing296 = true;
            Thread t = new Thread(() -> {
                try {
                    String addr =
                            reverseGeocode296(
                                    context,
                                    fix.getLatitude(),
                                    fix.getLongitude());
                    // Stamp attempt either way:
                    // failure retries on next
                    // stale/move refresh, no
                    // lookup spam, no error pill.
                    addressAtMs296 = System
                            .currentTimeMillis();
                    if (addr != null) {
                        cachedAddress296 = addr;
                        addressLat296 = fix
                                .getLatitude();
                        addressLng296 = fix
                                .getLongitude();
                        try {
                            context.getSharedPreferences(
                                            PREFS,
                                            Context
                                                    .MODE_PRIVATE)
                                    .edit()
                                    .putString(
                                            "loc_addr_text",
                                            addr)
                                    .putLong(
                                            "loc_addr_lat",
                                            Double.doubleToLongBits(
                                                    addressLat296))
                                    .putLong(
                                            "loc_addr_lng",
                                            Double.doubleToLongBits(
                                                    addressLng296))
                                    .putLong(
                                            "loc_addr_at",
                                            addressAtMs296)
                                    .apply();
                        } catch (Throwable
                                ignored) {
                        }
                        view.postInvalidateOnAnimation();
                    }
                } catch (Throwable ignored) {
                } finally {
                    addressRefreshing296 = false;
                }
            });
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) {
        }
    }

    /** Geocoder first (platform/on-device),
     *  Nominatim fallback. Background
     *  thread only. Coordinates/address
     *  never logged. */
    private static String reverseGeocode296(
            Context ctx, double lat,
            double lng) {
        try {
            if (Geocoder.isPresent()) {
                Geocoder g = new Geocoder(ctx,
                        Locale.getDefault());
                @SuppressWarnings("deprecation")
                List<Address> list =
                        g.getFromLocation(lat,
                                lng, 1);
                if (list != null
                        && !list.isEmpty()) {
                    Address a = list.get(0);
                    String out =
                            composeAddress296(
                                    a.getThoroughfare(),
                                    a.getSubThoroughfare(),
                                    a.getLocality(),
                                    a.getAdminArea(),
                                    a.getPostalCode(),
                                    a.getFeatureName());
                    if (out != null) {
                        return out;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return nominatimReverse296(lat, lng);
    }

    private static String nominatimReverse296(
            double lat, double lng) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(
                    "https://nominatim"
                            + ".openstreetmap.org"
                            + "/reverse?format="
                            + "jsonv2&lat=" + lat
                            + "&lon=" + lng
                            + "&zoom=18"
                            + "&addressdetails=1");
            conn = (HttpURLConnection) url
                    .openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty(
                    "User-Agent",
                    "ControlLauncher/3.296 "
                            + "(Android; location "
                            + "label)");
            if (conn.getResponseCode()
                    != HttpURLConnection
                            .HTTP_OK) {
                return null;
            }
            StringBuilder sb =
                    new StringBuilder();
            BufferedReader in =
                    new BufferedReader(
                            new InputStreamReader(
                                    conn.getInputStream(),
                                    StandardCharsets
                                            .UTF_8));
            String line;
            while ((line = in.readLine())
                    != null
                    && sb.length() < 65536) {
                sb.append(line);
            }
            in.close();
            org.json.JSONObject root =
                    new org.json.JSONObject(
                            sb.toString());
            org.json.JSONObject a = root
                    .optJSONObject("address");
            if (a != null) {
                String locality = a.optString(
                        "city", "");
                if (locality.isEmpty()) {
                    locality = a.optString(
                            "town", "");
                }
                if (locality.isEmpty()) {
                    locality = a.optString(
                            "village", "");
                }
                if (locality.isEmpty()) {
                    locality = a.optString(
                            "county", "");
                }
                String out = composeAddress296(
                        a.optString("road", null),
                        a.optString(
                                "house_number",
                                null),
                        locality.isEmpty()
                                ? null : locality,
                        a.optString("state",
                                null),
                        a.optString("postcode",
                                null),
                        null);
                if (out != null) return out;
            }
            String display = root.optString(
                    "display_name", "");
            return display.isEmpty() ? null
                    : display;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Roll sample while Location is the
     *  selected main-ring item (hands-off
     *  or slide-touching; RingZoom gates
     *  selection/module). Smooths live
     *  zoom, invalidates for puck/pin/
     *  pill redraw, and fetches exact
     *  tiles throttled when the rounded
     *  zoom changes. Preview between
     *  fetches scales the cached bitmap
     *  inside the fixed circle. */
    public static void onRoll294(
            View view, float rollDeg) {
        try {
            if (view == null) return;
            long now = System
                    .currentTimeMillis();
            float target = zoomForRoll294(
                    rollDeg,
                    zoom289(view.getContext()));
            long dt = liveZoomAtMs294 > 0L
                    ? now - liveZoomAtMs294
                    : 16L;
            liveZoomAtMs294 = now;
            float next = zoomStep294(
                    liveZoom294, target, dt);
            if (!Float.isFinite(liveZoom294)
                    || Math.abs(next
                            - liveZoom294)
                            > 0.01f) {
                liveZoom294 = next;
                view.postInvalidateOnAnimation();
            } else {
                liveZoom294 = next;
            }
            int want = Math.round(next);
            // 3.295: fetch on rounded-zoom OR
            // street/satellite source change.
            int wantSource = desiredSource295(
                    view.getContext());
            int fetchKey = want * 2 + wantSource;
            if ((want != cachedZoom
                    || wantSource
                            != cachedSource295)
                    && fetchKey != lastFetchKey295
                    && now - lastZoomFetchMs294
                            >= 400L) {
                lastZoomFetchMs294 = now;
                lastFetchKey295 = fetchKey;
                currentZoom = want;
                lastCheckMs = 0L;
                maybeRefresh(view);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Selection left Location / ring
     *  closed: live preview ends, zoom
     *  returns to the saved setting. */
    public static void clearLiveZoom294() {
        liveZoom294 = Float.NaN;
        liveZoomAtMs294 = 0L;
        // Hysteresis restarts from the saved
        // zoom on next selection (saved
        // z18-19 defaults to satellite).
        satelliteActive295 = false;
        lastFetchKey295 = Integer.MIN_VALUE;
    }

    public static int zoom289(Context ctx) {
        try {
            Context app = ctx
                    .getApplicationContext();
            if (app == null) app = ctx;
            return clampZoom289(app
                    .getSharedPreferences(PREFS,
                            Context.MODE_PRIVATE)
                    .getInt(PREF_ZOOM, ZOOM));
        } catch (Throwable ignored) {
            return ZOOM;
        }
    }

    /** 3.289 Settings > Refresh map now:
     *  bypass stale/move thresholds once.
     *  Returns false when permission is
     *  missing (caller shows status). */
    public static boolean forceRefresh289(
            Context ctx) {
        try {
            if (ctx == null
                    || !hasPermission(ctx)) {
                return false;
            }
            cachedAtMs = 0L;
            lastCheckMs = 0L;
            maybeRefresh(new View(ctx));
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
    // 3.295: 1024px composed bitmap, centre
    // 512px spans the circle at cached zoom
    // (2x overscan each way for fractional
    // tilt-zoom-out without edge reveal).
    private static final int MAP_PX = 1024;

    private static volatile Bitmap mapBitmap;
    private static volatile double cachedLat =
            Double.NaN;
    private static volatile double cachedLng =
            Double.NaN;
    private static volatile long cachedAtMs;
    private static volatile boolean refreshing;
    private static volatile long lastCheckMs;
    private static volatile boolean cacheLoaded;

    private LocationPin287() {
    }

    /** Marker: location-main-3.287 */
    public static String marker() {
        return "location-main-3.287";
    }

    /** Pure: main display index -> internal
     *  parent/action index. Location (6)
     *  returns -2 (opens Maps, no submenu);
     *  display 7..12 shift down one to the
     *  pre-3.287 internal codes; anything
     *  else (incl. Search 14) unchanged. */
    public static int mainDisplayToInternal(
            int display) {
        if (display == DISPLAY_INDEX) return -2;
        if (display > DISPLAY_INDEX
                && display <= 12) {
            return display - 1;
        }
        return display;
    }

    /** Pure: refresh needed? No cache, stale
     *  cache, or moved materially. */
    public static boolean refreshNeeded(
            boolean hasCache, long cacheAgeMs,
            float movedMeters) {
        if (!hasCache) return true;
        if (cacheAgeMs > STALE_MS) return true;
        return Float.isFinite(movedMeters)
                && movedMeters > MOVE_M;
    }

    /** Pure: geo intent URI. With a fix,
     *  centred marker query; without, maps
     *  current-location query. Harness uses
     *  synthetic coordinates only. */
    public static String geoUri(boolean hasFix,
            double lat, double lng) {
        return geoUriZoom294(hasFix, lat, lng,
                ZOOM);
    }

    /** Pure: geo intent at a zoom level
     *  (3.294 tilt zoom opens Maps at the
     *  live zoom; neutral = saved zoom). */
    public static String geoUriZoom294(
            boolean hasFix, double lat,
            double lng, float zoom) {
        int z = Math.round(
                clampZoomFloat294(zoom));
        if (hasFix && Double.isFinite(lat)
                && Double.isFinite(lng)) {
            String q = lat + "," + lng;
            return "geo:" + q + "?z=" + z
                    + "&q=" + q
                    + "(Current+location)";
        }
        return "geo:0,0?z=" + z
                + "&q=current+location";
    }

    /** Pure: OSM tile x for longitude. */
    public static int tileX(double lng,
            int zoom) {
        double n = Math.pow(2.0, zoom);
        int x = (int) Math.floor(
                (lng + 180.0) / 360.0 * n);
        return Math.max(0,
                Math.min((int) n - 1, x));
    }

    /** Pure: OSM tile y for latitude. */
    public static int tileY(double lat,
            int zoom) {
        double n = Math.pow(2.0, zoom);
        double rad = Math.toRadians(
                Math.max(-85.0511,
                        Math.min(85.0511, lat)));
        int y = (int) Math.floor((1.0
                - Math.log(Math.tan(rad)
                        + 1.0 / Math.cos(rad))
                        / Math.PI) / 2.0 * n);
        return Math.max(0,
                Math.min((int) n - 1, y));
    }

    /** Pure: pixel offset of the coordinate
     *  inside its tile (256px tiles). */
    public static float[] tilePixel(
            double lat, double lng, int zoom) {
        double n = Math.pow(2.0, zoom);
        double wx = (lng + 180.0) / 360.0 * n
                * 256.0;
        double rad = Math.toRadians(
                Math.max(-85.0511,
                        Math.min(85.0511, lat)));
        double wy = (1.0 - Math.log(
                Math.tan(rad) + 1.0
                        / Math.cos(rad))
                / Math.PI) / 2.0 * n * 256.0;
        return new float[]{
                (float) (wx - Math.floor(wx / 256.0)
                        * 256.0),
                (float) (wy - Math.floor(wy / 256.0)
                        * 256.0)};
    }

    public static boolean hasPermission(
            Context context) {
        try {
            return context.checkSelfPermission(
                    Manifest.permission
                            .ACCESS_FINE_LOCATION)
                    == PackageManager
                            .PERMISSION_GRANTED
                    || context.checkSelfPermission(
                            Manifest.permission
                                    .ACCESS_COARSE_LOCATION)
                    == PackageManager
                            .PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Cached map bitmap or null (fallback
     *  pin icon). Loads the private cache
     *  file once; never blocks on network. */
    public static Bitmap mapBitmap(
            Context context) {
        if (mapBitmap != null) return mapBitmap;
        if (!cacheLoaded && context != null) {
            cacheLoaded = true;
            try {
                SharedPreferences prefs295 =
                        context.getSharedPreferences(
                                PREFS,
                                Context.MODE_PRIVATE);
                int z295 = clampZoom289(prefs295
                        .getInt("loc_map_zoom295",
                                ZOOM));
                int srcRaw295 = prefs295
                        .getInt(
                                "loc_map_source295",
                                SOURCE_STREET);
                int src295 = srcRaw295
                                == SOURCE_SAT
                        ? SOURCE_SAT
                        : srcRaw295
                                        == SOURCE_HYBRID
                                ? SOURCE_HYBRID
                                : SOURCE_STREET;
                File f = new File(
                        context.getFilesDir(),
                        cacheFile295(z295,
                                src295));
                boolean overscan295 = true;
                if (!f.isFile()) {
                    // Legacy 512px cache: drawn
                    // with fill clamp until the
                    // first 3.295 fetch lands.
                    f = new File(
                            context.getFilesDir(),
                            "location-map-287.png");
                    overscan295 = false;
                    z295 = ZOOM;
                    src295 = SOURCE_STREET;
                }
                if (f.isFile()) {
                    Bitmap b = BitmapFactory
                            .decodeFile(
                                    f.getAbsolutePath());
                    if (b != null) {
                        mapBitmap = b;
                        cachedZoom = z295;
                        cachedSource295 = src295;
                        bitmapOverscan295 =
                                overscan295
                                        && b.getWidth()
                                                >= MAP_PX;
                        SharedPreferences p =
                                context
                                .getSharedPreferences(
                                        PREFS,
                                        Context
                                        .MODE_PRIVATE);
                        cachedLat = Double
                                .longBitsToDouble(p
                                        .getLong(
                                                "loc_map_lat",
                                                Double
                                                .doubleToLongBits(
                                                        Double
                                                        .NaN)));
                        cachedLng = Double
                                .longBitsToDouble(p
                                        .getLong(
                                                "loc_map_lng",
                                                Double
                                                .doubleToLongBits(
                                                        Double
                                                        .NaN)));
                        cachedAtMs = p.getLong(
                                "loc_map_at", 0L);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return mapBitmap;
    }

    private static Location lastKnown(
            Context context) {
        try {
            LocationManager lm =
                    (LocationManager) context
                            .getSystemService(
                                    Context
                                    .LOCATION_SERVICE);
            if (lm == null) return null;
            Location best = null;
            String[] providers = {
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager
                            .PASSIVE_PROVIDER};
            for (String provider : providers) {
                try {
                    Location l = lm
                            .getLastKnownLocation(
                                    provider);
                    if (l != null && (best == null
                            || l.getTime()
                                    > best.getTime())) {
                        best = l;
                    }
                } catch (Throwable ignored) {
                }
            }
            return best;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Ring-open refresh: async, thresholds
     *  only, no continuous tracking. Safe to
     *  call every main-ring open/draw; the
     *  refreshing flag + thresholds gate it. */
    public static void maybeRefresh(
            final View view) {
        try {
            if (view == null || refreshing) {
                return;
            }
            long nowCheck =
                    System.currentTimeMillis();
            if (nowCheck - lastCheckMs < 30000L
                    && mapBitmap != null) {
                return;
            }
            lastCheckMs = nowCheck;
            final Context context = view
                    .getContext()
                    .getApplicationContext();
            if (!hasPermission(context)) return;
            currentZoom = Math.round(
                    liveZoom294(context));
            final int wantSource295 =
                    desiredSource295(context);
            mapBitmap(context);
            final Location fix =
                    lastKnown(context);
            if (fix == null) return;
            // 3.302: auto-download area on
            // unmetered when due (module +
            // auto toggle gated inside).
            OfflineMap302.maybeAutoDownload(
                    context,
                    fix.getLatitude(),
                    fix.getLongitude());
            float moved = Float.NaN;
            if (Double.isFinite(cachedLat)
                    && Double.isFinite(cachedLng)) {
                float[] d = new float[1];
                Location.distanceBetween(
                        cachedLat, cachedLng,
                        fix.getLatitude(),
                        fix.getLongitude(), d);
                moved = d[0];
            }
            long age = cachedAtMs > 0
                    ? System.currentTimeMillis()
                            - cachedAtMs
                    : Long.MAX_VALUE;
            if (cachedZoom == currentZoom
                    && cachedSource295
                            == wantSource295
                    && bitmapOverscan295
                    && !refreshNeeded(
                            mapBitmap != null,
                            age, moved)) {
                return;
            }
            // Satellite recently failed at this
            // zoom: keep street, retry after
            // 60s (pill notes unavailable).
            if (wantSource295 != SOURCE_STREET
                    && satelliteFailedZoom295
                            == currentZoom
                    && System.currentTimeMillis()
                            - satelliteFailedAtMs295
                            < 60000L
                    && mapBitmap != null
                    && cachedZoom == currentZoom) {
                return;
            }
            refreshing = true;
            Thread t = new Thread(() -> {
                try {
                    int fetchZoom = currentZoom;
                    int fetchSource =
                            wantSource295;
                    Bitmap b = loadZoomCache295(
                            context, fetchZoom,
                            fetchSource,
                            fix.getLatitude(),
                            fix.getLongitude());
                    if (b == null) {
                        b = fetchMap(context,
                                fix.getLatitude(),
                                fix.getLongitude(),
                                fetchZoom,
                                fetchSource);
                    }
                    if (b == null
                            && fetchSource
                                    != SOURCE_STREET
                            && fetchZoom > 18) {
                        // Imagery may top out at
                        // z18 here: satellite z18
                        // scaled beats street.
                        fetchZoom = 18;
                        b = loadZoomCache295(
                                context, fetchZoom,
                                fetchSource,
                                fix.getLatitude(),
                                fix.getLongitude());
                        if (b == null) {
                            b = fetchMap(context,
                                    fix.getLatitude(),
                                    fix.getLongitude(),
                                    fetchZoom,
                                    fetchSource);
                        }
                    }
                    if (b == null
                            && fetchSource
                                    == SOURCE_HYBRID) {
                        // Hybrid base failed:
                        // plain satellite next,
                        // pill notes Hybrid
                        // unavailable.
                        satelliteFailedZoom295 =
                                currentZoom;
                        satelliteFailedAtMs295 =
                                System
                                .currentTimeMillis();
                        fetchSource =
                                SOURCE_SAT;
                        fetchZoom = currentZoom;
                        b = loadZoomCache295(
                                context, fetchZoom,
                                fetchSource,
                                fix.getLatitude(),
                                fix.getLongitude());
                        if (b == null) {
                            b = fetchMap(context,
                                    fix.getLatitude(),
                                    fix.getLongitude(),
                                    fetchZoom,
                                    fetchSource);
                        }
                    }
                    if (b == null
                            && fetchSource
                                    == SOURCE_SAT) {
                        satelliteFailedZoom295 =
                                currentZoom;
                        satelliteFailedAtMs295 =
                                System
                                .currentTimeMillis();
                        fetchSource =
                                SOURCE_STREET;
                        fetchZoom = currentZoom;
                        b = loadZoomCache295(
                                context, fetchZoom,
                                fetchSource,
                                fix.getLatitude(),
                                fix.getLongitude());
                        if (b == null) {
                            b = fetchMap(context,
                                    fix.getLatitude(),
                                    fix.getLongitude(),
                                    fetchZoom,
                                    fetchSource);
                        }
                    }
                    if (b != null) {
                        if (mapBitmap != null
                                && cachedSource295
                                        != fetchSource) {
                            prevBitmap295 =
                                    mapBitmap;
                            prevZoom295 =
                                    cachedZoom;
                            prevSource295 =
                                    cachedSource295;
                            prevOverscan295 =
                                    bitmapOverscan295;
                            fadeStartMs295 =
                                    System
                                    .currentTimeMillis();
                        }
                        mapBitmap = b;
                        cachedLat =
                                fix.getLatitude();
                        cachedLng =
                                fix.getLongitude();
                        cachedAtMs = System
                                .currentTimeMillis();
                        cachedZoom = fetchZoom;
                        cachedSource295 =
                                fetchSource;
                        bitmapOverscan295 =
                                b.getWidth()
                                        >= MAP_PX;
                        if (fetchSource
                                != SOURCE_STREET) {
                            satelliteFailedZoom295 =
                                    -1;
                        }
                        try {
                            File f = new File(
                                    context
                                            .getFilesDir(),
                                    cacheFile295(
                                            fetchZoom,
                                            fetchSource));
                            FileOutputStream out =
                                    new FileOutputStream(
                                            f);
                            b.compress(
                                    Bitmap
                                    .CompressFormat
                                    .PNG, 100, out);
                            out.close();
                            context
                                    .getSharedPreferences(
                                            PREFS,
                                            Context
                                            .MODE_PRIVATE)
                                    .edit()
                                    .putLong(
                                            "loc_map_lat",
                                            Double
                                            .doubleToLongBits(
                                                    cachedLat))
                                    .putLong(
                                            "loc_map_lng",
                                            Double
                                            .doubleToLongBits(
                                                    cachedLng))
                                    .putLong(
                                            "loc_map_at",
                                            cachedAtMs)
                                    .putInt(
                                            "loc_map_zoom295",
                                            fetchZoom)
                                    .putInt(
                                            "loc_map_source295",
                                            fetchSource)
                                    .apply();
                        } catch (Throwable ignored) {
                        }
                        try {
                            view.postInvalidate();
                        } catch (Throwable ignored) {
                        }
                    }
                } catch (Throwable ignored) {
                } finally {
                    refreshing = false;
                }
            }, "location-map-287");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) {
        }
    }

    /** Per-zoom, per-source composed-map
     *  cache file (3.295). Coordinates are
     *  never logged. */
    private static String cacheFile295(
            int zoom, int source) {
        return "location-map-295-"
                + (source == SOURCE_SAT
                        ? "sat"
                        : source
                                        == SOURCE_HYBRID
                                ? "hybrid"
                                : "street")
                + "-z" + clampZoom289(zoom)
                + ".png";
    }

    private static Bitmap loadZoomCache295(
            Context context, int zoom,
            int source, double lat,
            double lng) {
        try {
            // Only reuse a composed map whose
            // centre is still near the fix,
            // so the centre marker stays true.
            if (Double.isFinite(cachedLat)
                    && Double.isFinite(cachedLng)) {
                float[] d = new float[1];
                Location.distanceBetween(
                        cachedLat, cachedLng,
                        lat, lng, d);
                if (d[0] > MOVE_M) return null;
            }
            File f = new File(
                    context.getFilesDir(),
                    cacheFile295(zoom, source));
            if (f.isFile()
                    && System.currentTimeMillis()
                            - f.lastModified()
                            < STALE_MS) {
                Bitmap b = BitmapFactory
                        .decodeFile(
                                f.getAbsolutePath());
                if (b != null
                        && b.getWidth()
                                >= MAP_PX) {
                    return b;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** Compose a MAP_PX overscan square
     *  centred on the coordinate: centre
     *  512px spans the circle at this zoom,
     *  surrounding tiles cover fractional
     *  zoom-out. Tiles intersecting the
     *  inscribed circle only (corners are
     *  never visible under the clip). */
    private static Bitmap fetchMap(
            Context context, double lat,
            double lng, int zoom,
            int source) {
        // 3.316 overzoom: display zoom may
        // exceed the provider tile ceiling
        // (z20 > z19); fetch parent tiles
        // at tileZoom316 and draw them
        // scaled so the composed bitmap
        // centre spans the circle at the
        // display zoom, one level closer.
        int tileZoom = tileZoom316(zoom);
        float oz = overzoomScale316(zoom);
        float tilePx = 256f * oz;
        int tx = tileX(lng, tileZoom);
        int ty = tileY(lat, tileZoom);
        float[] px = tilePixel(lat, lng,
                tileZoom);
        Bitmap out = Bitmap.createBitmap(
                MAP_PX, MAP_PX,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        // 3.302 missing-tile placeholder:
        // dark grid, never a black disc.
        canvas.drawColor(0xFF14201A);
        Paint grid302 = new Paint();
        grid302.setColor(0xFF2A4A38);
        grid302.setStrokeWidth(2f);
        for (int g = 0; g <= MAP_PX;
                g += 64) {
            canvas.drawLine(g, 0, g, MAP_PX,
                    grid302);
            canvas.drawLine(0, g, MAP_PX, g,
                    grid302);
        }
        Paint paint = new Paint(
                Paint.FILTER_BITMAP_FLAG);
        int maxTile = (1 << tileZoom) - 1;
        boolean any = false;
        boolean centreTile = false;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int x = tx + dx;
                int y = ty + dy;
                if (x < 0 || y < 0
                        || x > maxTile
                        || y > maxTile) {
                    continue;
                }
                float left = MAP_PX / 2f
                        - px[0] * oz
                        + dx * tilePx;
                float top = MAP_PX / 2f
                        - px[1] * oz
                        + dy * tilePx;
                if (left + tilePx < 0
                        || top + tilePx < 0
                        || left > MAP_PX
                        || top > MAP_PX) {
                    continue;
                }
                // Skip tiles wholly outside the
                // inscribed circle (bitmap
                // corners never show).
                float nearX = Math.max(left,
                        Math.min(MAP_PX / 2f,
                                left + tilePx));
                float nearY = Math.max(top,
                        Math.min(MAP_PX / 2f,
                                top + tilePx));
                float ddx = nearX - MAP_PX / 2f;
                float ddy = nearY - MAP_PX / 2f;
                if (ddx * ddx + ddy * ddy
                        > (MAP_PX / 2f)
                                * (MAP_PX / 2f)) {
                    continue;
                }
                // 3.305 hybrid: satellite
                // base + Esri reference label
                // overlays (transportation,
                // then boundaries/places),
                // composited per tile. Overlay
                // tiles cache-on-view via
                // OfflineMap302 sources 2/3;
                // offline pack satellite base
                // still shows, labels appear
                // when overlay tiles are
                // cached/online.
                Bitmap tile = fetchTile(context,
                        x, y, tileZoom,
                        source == SOURCE_HYBRID
                                ? SOURCE_SAT
                                : source);
                if (tile != null) {
                    canvas.drawBitmap(tile, null,
                            new RectF(left, top,
                                    left + tilePx,
                                    top + tilePx),
                            paint);
                    tile.recycle();
                    any = true;
                    if (dx == 0 && dy == 0) {
                        centreTile = true;
                    }
                    if (source
                            == SOURCE_HYBRID) {
                        int[] overlays = {
                                OfflineMap302
                                        .SOURCE_HYBRID_ROADS305,
                                OfflineMap302
                                        .SOURCE_HYBRID_PLACES305};
                        for (int ov
                                : overlays) {
                            Bitmap o =
                                    fetchTile(
                                            context,
                                            x, y,
                                            tileZoom,
                                            ov);
                            if (o != null) {
                                canvas.drawBitmap(
                                        o, null,
                                        new RectF(
                                                left,
                                                top,
                                                left
                                                        + tilePx,
                                                top
                                                        + tilePx),
                                        paint);
                                o.recycle();
                            }
                        }
                    }
                }
            }
        }
        // 3.302: offline / downloaded area
        // always yields the placeholder
        // grid bitmap rather than falling
        // back to a black disc; online
        // total failure still returns null
        // so retry roads stay live.
        boolean offline302 = context != null
                && (!OfflineMap302
                        .isOnline(context)
                        || OfflineMap302
                                .hasArea(context));
        return (any && centreTile)
                || offline302 ? out : null;
    }

    private static Bitmap fetchTile(
            Context context, int x, int y,
            int zoom, int source) {
        // 3.302 offline area first: exact
        // downloaded/cached tile (stale
        // allowed offline), then network
        // with cache-on-view store, then
        // parent-tile scale fallback for
        // zoom beyond the downloaded set.
        boolean online = context != null
                && OfflineMap302.isOnline(
                        context);
        Bitmap cached = OfflineMap302
                .cachedTileBitmap(context,
                        source, zoom, x, y,
                        !online);
        if (cached != null) return cached;
        if (online) {
            HttpURLConnection conn = null;
            try {
                // Street: OSM
                // tile/{z}/{x}/{y}.png.
                // Satellite: Esri World
                // Imagery tile/{z}/{y}/{x}
                // (note order), keyless
                // JPEG, attribution drawn
                // in the circle.
                URL url = new URL(
                        OfflineMap302.tileUrl302(
                                source, zoom, x,
                                y));
                conn = (HttpURLConnection) url
                        .openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty(
                        "User-Agent",
                        "ControlLauncher/3.302 "
                                + "(Android; "
                                + "location "
                                + "icon)");
                if (conn.getResponseCode()
                        == HttpURLConnection
                                .HTTP_OK) {
                    InputStream in = conn
                            .getInputStream();
                    java.io.ByteArrayOutputStream
                            buf = new java.io
                                    .ByteArrayOutputStream();
                    byte[] chunk =
                            new byte[8192];
                    int n;
                    while ((n = in.read(chunk))
                            > 0) {
                        buf.write(chunk, 0, n);
                        if (buf.size() > 2
                                * 1024 * 1024) {
                            break;
                        }
                    }
                    in.close();
                    byte[] bytes =
                            buf.toByteArray();
                    // Cache-on-view stores
                    // even with the offline
                    // module OFF (module off =
                    // no prefetch only).
                    {
                        OfflineMap302
                                .storeTileBytes(
                                        context,
                                        source,
                                        zoom, x, y,
                                        bytes,
                                        conn.getHeaderField(
                                                "ETag"),
                                        OfflineMap302
                                                .parseMaxAge302(
                                                        conn.getHeaderField(
                                                                "Cache-Control")));
                    }
                    Bitmap b = BitmapFactory
                            .decodeByteArray(
                                    bytes, 0,
                                    bytes.length);
                    if (b != null) return b;
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        }
        // Parent-tile fallback: crop the
        // quadrant of the nearest cached
        // ancestor tile and scale to 256
        // (offline z17-19 shows scaled z16
        // satellite, label capped in pill).
        for (int tz = Math.min(zoom - 1,
                OfflineMap302.MAX_OFFLINE_ZOOM);
                tz >= 12; tz--) {
            int[] par = OfflineMap302
                    .parentTile302(zoom, x, y,
                            tz);
            Bitmap parent = OfflineMap302
                    .cachedTileBitmap(context,
                            source, par[0], par[1],
                            par[2], true);
            if (parent == null) continue;
            try {
                int scale = par[5];
                int crop = Math.max(1,
                        256 / scale);
                int ox = par[3] * crop;
                int oy = par[4] * crop;
                if (ox + crop
                                > parent.getWidth()
                        || oy + crop > parent
                                .getHeight()) {
                    continue;
                }
                Bitmap out = Bitmap
                        .createBitmap(256, 256,
                                Bitmap.Config
                                        .ARGB_8888);
                Canvas c = new Canvas(out);
                c.drawBitmap(parent,
                        new android.graphics
                                .Rect(ox, oy,
                                        ox + crop,
                                        oy + crop),
                        new RectF(0, 0, 256,
                                256),
                        new Paint(Paint
                                .FILTER_BITMAP_FLAG));
                parent.recycle();
                return out;
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    /** Draw the map circle (or pin fallback)
     *  centred at cx,cy radius r. Centre
     *  marker + tiny attribution. Puck/pin
     *  road, unchanged in 3.296. */
    public static void drawIconCircle(
            View view, Canvas canvas,
            float cx, float cy, float r,
            int alpha, Paint paint) {
        drawIconShape296(view, canvas, cx, cy,
                r, r, alpha, paint);
    }

    // 3.302 revert: only map draw roads
    // are the selected icon disc
    // (drawIconCircle over the puck face,
    // 3.300 geometry) and the slide-touch
    // pin. The 3.301 second-ring ellipse
    // + aligned-clip roads are deleted.

    private static void drawIconShape296(
            View view, Canvas canvas,
            float cx, float cy, float radX,
            float radY, int alpha,
            Paint paint) {
        drawIconShape302(view, canvas, cx, cy,
                radX, radY, cx, cy, radX, radY,
                alpha, paint, true);
    }

    private static void drawIconShape302(
            View view, Canvas canvas,
            float cx, float cy, float radX,
            float radY, float clipCx,
            float clipCy, float clipRadX,
            float clipRadY, int alpha,
            Paint paint, boolean credit302) {
        float r = Math.min(radX, radY);
        float rMax = Math.max(radX, radY);
        Bitmap map = view == null ? mapBitmap
                : mapBitmap(view.getContext());
        if (map == null) {
            int save0 = canvas.save();
            try {
                Path clip0 = new Path();
                clip0.addOval(new RectF(
                        clipCx - clipRadX,
                        clipCy - clipRadY,
                        clipCx + clipRadX,
                        clipCy + clipRadY),
                        Path.Direction.CW);
                canvas.clipPath(clip0);
                paint.setStyle(
                        Paint.Style.FILL);
                paint.setColor(0xFF10231A);
                paint.setAlpha(alpha);
                canvas.drawOval(new RectF(
                        cx - radX, cy - radY,
                        cx + radX, cy + radY),
                        paint);
                float dotR = Math.max(3f,
                        Math.min(r * 0.16f,
                                28f));
                paint.setColor(Color.WHITE);
                canvas.drawCircle(cx, cy,
                        dotR, paint);
                paint.setColor(0xFF1A73E8);
                canvas.drawCircle(cx, cy,
                        dotR * 0.68f, paint);
                paint.setAlpha(255);
            } finally {
                canvas.restoreToCount(save0);
            }
            return;
        }
        int save = canvas.save();
        try {
            Path clip = new Path();
            clip.addOval(new RectF(
                    clipCx - clipRadX,
                    clipCy - clipRadY,
                    clipCx + clipRadX,
                    clipCy + clipRadY),
                    Path.Direction.CW);
            canvas.clipPath(clip);
            // 3.294: zoom INSIDE the circle
            // only. 3.295 cutoff fix: drawn
            // half is overscan-scaled and
            // clamped >= r, so the bitmap
            // always covers the full circle
            // (no black sides, no flat edge)
            // at every fractional zoom, puck,
            // pin and enlarged selected map.
            float liveZoom = view != null
                    && Modules.isEnabled(view
                            .getContext(),
                            Modules
                                    .LOCATION_TILT_ZOOM)
                    ? liveZoom294(view
                            .getContext())
                    : view == null
                            ? ZOOM
                            : zoom289(view
                                    .getContext());
            paint.setStyle(Paint.Style.FILL);
            // Street placeholder deep icon
            // tint; satellite natural dark.
            paint.setColor(cachedSource295
                    != SOURCE_STREET
                    ? 0xFF1A2418
                    : tintApplies302(
                                    SOURCE_STREET,
                                    tintLevel302(
                                            view == null
                                                    ? null
                                                    : view
                                                            .getContext()))
                            ? 0xFF0B2E1B
                            : 0xFFDDE8DD);
            paint.setAlpha(alpha);
            canvas.drawOval(new RectF(
                    cx - radX, cy - radY,
                    cx + radX, cy + radY),
                    paint);
            // Crossfade previous source under
            // the new one for 300ms.
            float fade = fadeAlpha295(System
                    .currentTimeMillis()
                    - fadeStartMs295);
            Bitmap prev = prevBitmap295;
            if (prev != null && fade < 1f) {
                float prevHalf = drawHalf295(
                        rMax,
                        liveZoom, prevZoom295,
                        prevOverscan295);
                paint.setAlpha(alpha);
                // Previous source keeps its
                // own tint state (street
                // tinted, satellite natural)
                // while it fades out.
                paint.setColorFilter(
                        tintFilter302(
                                view == null
                                        ? null
                                        : view
                                                .getContext(),
                                prevSource295,
                                1f));
                canvas.drawBitmap(prev, null,
                        new RectF(cx - prevHalf,
                                cy - prevHalf,
                                cx + prevHalf,
                                cy + prevHalf),
                        paint);
                if (view != null) {
                    view.postInvalidateOnAnimation();
                }
            } else if (prev != null) {
                prevBitmap295 = null;
            }
            float half295 = drawHalf295(rMax,
                    liveZoom, cachedZoom,
                    bitmapOverscan295);
            paint.setAlpha(prev != null
                    && fade < 1f
                    ? Math.round(alpha * fade)
                    : alpha);
            // Current source: street tint
            // fades in with the crossfade,
            // satellite always natural.
            paint.setColorFilter(tintFilter302(
                    view == null ? null
                            : view.getContext(),
                    cachedSource295,
                    prev != null && fade < 1f
                            ? fade : 1f));
            canvas.drawBitmap(map, null,
                    new RectF(cx - half295,
                            cy - half295,
                            cx + half295,
                            cy + half295),
                    paint);
            paint.setAlpha(alpha);
            // Dot/attribution never tinted.
            paint.setColorFilter(null);
            // Centre marker: white-ringed dot,
            // exact centre at every zoom/size.
            float markerR = Math.max(3f,
                    Math.min(r * 0.16f,
                            14f * (view == null
                                    ? 2f
                                    : view.getResources()
                                            .getDisplayMetrics()
                                            .density)));
            // 3.315 pulse + ripple rings
            // from exact centre, clipped
            // inside the disc by the
            // existing clip; second ring
            // half a phase behind.
            float[] pulse = pulse315(
                    SystemClock.uptimeMillis());
            paint.setStyle(
                    Paint.Style.STROKE);
            for (int ring = 0; ring < 2;
                    ring++) {
                float[] rp = ring == 0
                        ? pulse
                        : pulse315(SystemClock
                                .uptimeMillis()
                                + 800L);
                paint.setStrokeWidth(
                        Math.max(1.5f,
                                r * 0.012f));
                paint.setColor(0xFF1A73E8);
                paint.setAlpha(Math.round(
                        alpha * rp[2]));
                canvas.drawCircle(cx, cy,
                        Math.min(r * 0.96f,
                                r * rp[1]),
                        paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(alpha);
            float dotR = markerR * pulse[3];
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy,
                    dotR, paint);
            paint.setColor(0xFF1A73E8);
            canvas.drawCircle(cx, cy,
                    dotR * 0.68f, paint);
            if (view != null
                    && view.isShown()) {
                view.postInvalidateOnAnimation();
            }
            // Attribution fitted inside the
            // bottom chord (3.295: was wider
            // than the chord and clipped).
            // Aligned-clip credit gate (kept
            // road skips it (ellipse road
            // already drew it inside the disc).
            if (!credit302) {
                return;
            }
            String credit = attribution305(
                    cachedSource295, rMax);
            // Ellipse disc is tall (ry>rx):
            // credit sits inside the lower
            // disc, above the dock strip,
            // fitted to the ellipse chord at
            // that height. Circle road:
            // offset = 0.84r exactly as 3.295.
            float creditOffY = Math.min(radY,
                    radX * 1.35f) * 0.84f;
            float creditYFrac = radY > 0f
                    ? creditOffY / radY : 0.84f;
            float maxCreditW = chordWidth295(
                    radX, creditYFrac) * 0.92f;
            paint.setFakeBoldText(false);
            paint.setTextAlign(
                    Paint.Align.CENTER);
            float creditSize = Math.max(6f,
                    Math.min(r * 0.11f, 34f));
            paint.setTextSize(creditSize);
            float creditW = paint.measureText(
                    credit);
            if (creditW > maxCreditW
                    && creditW > 0f) {
                creditSize = Math.max(5f,
                        creditSize * maxCreditW
                                / creditW);
                paint.setTextSize(creditSize);
                creditW = paint.measureText(
                        credit);
            }
            float creditCy = cy + creditOffY;
            float padX = creditSize * 0.45f;
            float pillH = creditSize * 1.55f;
            paint.setColor(0x99000000);
            paint.setAlpha(Math.round(
                    alpha * 0.6f));
            canvas.drawRoundRect(
                    new RectF(cx - creditW / 2f
                                    - padX,
                            creditCy - pillH / 2f,
                            cx + creditW / 2f
                                    + padX,
                            creditCy + pillH / 2f),
                    pillH / 2f, pillH / 2f,
                    paint);
            paint.setColor(Color.WHITE);
            paint.setAlpha(alpha);
            canvas.drawText(credit, cx,
                    creditCy + creditSize
                            * 0.36f,
                    paint);
        } finally {
            canvas.restoreToCount(save);
            paint.setAlpha(255);
        }
    }

    /** No-map fallback (3.299: pin glyph
     *  removed everywhere in disc/pin):
     *  dark disc + white-ringed blue
     *  location dot at exact centre. */
    public static void drawPinFallback(
            Canvas canvas, float cx, float cy,
            float r, int alpha, Paint paint) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF10231A);
        paint.setAlpha(alpha);
        canvas.drawCircle(cx, cy, r, paint);
        float dotR = Math.max(3f,
                Math.min(r * 0.16f, 28f));
        paint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, dotR,
                paint);
        paint.setColor(0xFF1A73E8);
        canvas.drawCircle(cx, cy,
                dotR * 0.68f, paint);
        paint.setAlpha(255);
    }

    private static Activity activityOf(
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

    // ---- 3.305 Location submenu ----
    // Share / nearby / large map helpers.
    // Coordinates leave the device ONLY in
    // a user-activated share payload or
    // nearby-search intent; never logged,
    // never background/live sharing.

    public static boolean hasFix305(
            Context ctx) {
        return ctx != null
                && hasPermission(ctx)
                && lastKnown(ctx) != null;
    }

    /** {lat,lng} or null. Caller puts it
     *  only into a user-initiated share /
     *  search intent. */
    public static double[] fixLatLng305(
            Context ctx) {
        try {
            if (ctx == null
                    || !hasPermission(ctx)) {
                return null;
            }
            Location fix = lastKnown(ctx);
            if (fix == null) return null;
            return new double[]{
                    fix.getLatitude(),
                    fix.getLongitude()};
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Cached address text or null
     *  (display/share only, never
     *  logged). Independent of the
     *  address-label module: explicit
     *  Share activation may use the
     *  cached address even when the pill
     *  label module is off. */
    public static String addressText305(
            Context ctx) {
        try {
            if (ctx == null) return null;
            loadAddressCache296(ctx);
            String a = cachedAddress296;
            return a == null
                            || a.trim().isEmpty()
                    ? null : a.trim();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Pure share payload. Address-only:
     *  address text only, NO coordinates,
     *  NO link. Exact: address (when
     *  known) + coordinates + maps link.
     *  Null when the chosen road has
     *  nothing honest to share. */
    public static String sharePayload305(
            boolean exact, String address,
            boolean hasFix, double lat,
            double lng) {
        String addr = address == null
                ? "" : address.trim();
        if (!exact) {
            return addr.isEmpty() ? null
                    : addr;
        }
        if (!hasFix
                || !Double.isFinite(lat)
                || !Double.isFinite(lng)) {
            return null;
        }
        String coords = String.format(
                Locale.US, "%.6f, %.6f",
                lat, lng);
        String link = "https://maps"
                + ".google.com/?q="
                + String.format(Locale.US,
                        "%.6f,%.6f", lat,
                        lng);
        return (addr.isEmpty() ? ""
                : addr + "\n")
                + coords + "\n" + link;
    }

    /** Pure percent-encode for search
     *  queries (Uri.encode is an Android
     *  stub on the JVM harness). */
    public static String encode305(
            String q) {
        if (q == null) return "";
        StringBuilder out =
                new StringBuilder();
        for (byte by : q.getBytes(
                java.nio.charset
                        .StandardCharsets
                        .UTF_8)) {
            int c = by & 0xFF;
            boolean safe = (c >= 'A'
                    && c <= 'Z')
                    || (c >= 'a' && c <= 'z')
                    || (c >= '0' && c <= '9')
                    || c == '-' || c == '_'
                    || c == '.' || c == '~';
            if (safe) {
                out.append((char) c);
            } else {
                out.append('%');
                out.append(Character
                        .forDigit(c >> 4, 16));
                out.append(Character
                        .forDigit(c & 0xF, 16));
            }
        }
        return out.toString()
                .replace("%2f", "%2F")
                .replace("%20", "%20");
    }

    /** Pure nearby-search geo URI centred
     *  on the fix (user-initiated search
     *  only). No fix: query-only geo URI,
     *  Maps centres on its own location. */
    public static String nearbyUri305(
            String query, boolean hasFix,
            double lat, double lng,
            float zoom) {
        String q = query == null ? ""
                : query.trim();
        String enc = encode305(q);
        int z = Math.round(
                clampZoomFloat294(zoom));
        if (hasFix && Double.isFinite(lat)
                && Double.isFinite(lng)) {
            return "geo:"
                    + String.format(Locale.US,
                            "%.6f,%.6f", lat,
                            lng)
                    + "?z=" + z + "&q=" + enc;
        }
        return "geo:0,0?z=" + z + "&q="
                + enc;
    }

    /** Pure web fallback for nearby
     *  search when no geo handler. */
    public static String nearbyWebUri305(
            String query, boolean hasFix,
            double lat, double lng) {
        String q = query == null ? ""
                : query.trim();
        String base = "https://www.google"
                + ".com/maps/search/?api=1"
                + "&query=" + encode305(q);
        if (hasFix && Double.isFinite(lat)
                && Double.isFinite(lng)) {
            base += "&center="
                    + String.format(Locale.US,
                            "%.6f,%.6f", lat,
                            lng);
        }
        return base;
    }

    /** Persist the live tilt zoom as the
     *  saved zoom on submenu exit (Tim:
     *  zoom persists on exit; neutral
     *  already equals saved). */
    public static void persistLiveZoom305(
            Context ctx) {
        try {
            if (ctx == null
                    || !Float.isFinite(
                            liveZoom294)) {
                return;
            }
            int z = clampZoom289(Math.round(
                    liveZoom294));
            ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PREF_ZOOM, z)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    /** Request location permission once
     *  (same pref gate as openMaps, no
     *  prompt loop). True when a request
     *  was shown. */
    public static boolean
            requestPermissionOnce305(
                    View view) {
        try {
            if (view == null) return false;
            Context context = view.getContext();
            if (hasPermission(context)) {
                return false;
            }
            Activity activity =
                    activityOf(view);
            SharedPreferences p = context
                    .getSharedPreferences(
                            PREFS,
                            Context.MODE_PRIVATE);
            if (activity == null
                    || p.getBoolean(
                            "loc_perm_asked_287",
                            false)) {
                return false;
            }
            p.edit().putBoolean(
                    "loc_perm_asked_287", true)
                    .apply();
            activity.requestPermissions(
                    new String[]{
                            Manifest.permission
                                    .ACCESS_FINE_LOCATION,
                            Manifest.permission
                                    .ACCESS_COARSE_LOCATION},
                    2871);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Pure large-disc state: 0 live map,
     *  1 no permission, 2 finding/no fix
     *  yet (placeholder disc + text,
     *  never absent/black). */
    public static int largeDiscState305(
            boolean hasPermission,
            boolean hasBitmap) {
        if (!hasPermission) return 1;
        return hasBitmap ? 0 : 2;
    }

    /** Large submenu map disc: opaque
     *  disc + rim always (shell
     *  guarantee), tiles clipped inside
     *  via drawIconCircle (blue dot exact
     *  centre, attribution inside lower
     *  disc, street tinted / satellite +
     *  hybrid natural, offline pack +
     *  parent-scale/grid placeholder from
     *  the fetch road), state text when
     *  no permission / no fix yet, zoom
     *  badge on the disc edge. */
    /** Pure 3.315 address bar bounds
     *  inside the large disc bottom:
     *  {left, top, right, bottom,
     *  addressBaseline, creditBaseline}.
     *  Black bar over the attribution
     *  area; address on the bar, smaller
     *  attribution under it on the same
     *  bar (provider credit stays
     *  visible/legible, never removed).
     *  Bar width = chord at bar centre,
     *  bottom inside the rim, clear of
     *  the blue dot at centre. */
    /** Pure 3.315 centre-dot pulse:
     *  {phase 0..1, ripple radius frac
     *  of disc r, ripple alpha 0..1,
     *  dot scale}. 1.6s loop; ripple
     *  expands from centre and fades;
     *  dot breathes +-18%. Draw road
     *  only runs while Location disc is
     *  visible, so screen-off / other
     *  menus pause it at zero cost. */
    public static float[] pulse315(
            long nowMs) {
        float phase = (nowMs % 1600L)
                / 1600f;
        if (phase < 0f) phase += 1f;
        float rippleFrac = 0.06f
                + phase * 0.42f;
        float rippleAlpha = (1f - phase)
                * 0.65f;
        float dotScale = 1f + 0.18f
                * (float) Math.sin(
                        phase * Math.PI * 2.0);
        return new float[]{phase,
                rippleFrac, rippleAlpha,
                dotScale};
    }

    /** Pure 3.315 globe wireframe
     *  ellipse radii fractions
     *  {longitude rx fracs, latitude
     *  ry fracs} matching drawing 810:
     *  curved lat/long lines compressing
     *  toward the rim. */
    public static float[][]
            globeWireframe315() {
        return new float[][]{
                {0.28f, 0.58f, 0.85f},
                {0.30f, 0.62f, 0.88f}};
    }

    /** Pure pattern alpha: subtle so
     *  map/address/dot stay readable. */
    public static int globeAlpha315() {
        return 96;
    }

    /** Pure 3.317 wireframe lat/long
     *  line count by map zoom: z12=2
     *  per axis stepping to z20=7,
     *  monotonic closer = more lines. */
    public static int
            wireframeLines317(float zoom) {
        float z = Float.isFinite(zoom)
                ? Math.max(12f,
                        Math.min(20f, zoom))
                : 12f;
        return 2 + Math.round(
                (z - 12f) * 5f / 8f);
    }

    /** Pure 3.317 wireframe fractions
     *  for count lines per axis,
     *  compressing toward rim like
     *  drawing 810. */
    public static float[]
            wireframeFracs317(int count) {
        int n = Math.max(1,
                Math.min(9, count));
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            float f = (i + 1f) / (n + 1f);
            out[i] = (float) Math.sin(
                    f * Math.PI / 2.0)
                    * 0.92f;
        }
        return out;
    }

    public static float[] addressBar315(
            float cx, float cy, float r,
            float density) {
        float d = density > 0f
                ? density : 2f;
        float barH = 46f * d;
        float bottom = cy + r * 0.92f;
        float top = bottom - barH;
        float midY = (top + bottom) / 2f;
        float dy = midY - cy;
        float halfChord = (float) Math
                .sqrt(Math.max(0f,
                        r * r - dy * dy));
        float halfW = Math.min(
                halfChord * 0.96f,
                r * 0.92f);
        return new float[]{cx - halfW,
                top, cx + halfW, bottom,
                top + 20f * d,
                top + 38f * d};
    }

    /** Pure one-line ellipsize by char
     *  budget (draw road measures px). */
    public static String ellipsize315(
            String text, int maxChars) {
        if (text == null) return "";
        String t = text.trim();
        if (maxChars < 4
                || t.length() <= maxChars) {
            return t;
        }
        return t.substring(0,
                maxChars - 1) + "\u2026";
    }

    public static void drawLargeMap305(
            View view, Canvas canvas,
            float cx, float cy, float r,
            Paint paint) {
        try {
            Context ctx = view == null
                    ? null : view.getContext();
            float density = view == null
                    ? 2f
                    : view.getResources()
                            .getDisplayMetrics()
                            .density;
            // Opaque disc shell first.
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF10231A);
            paint.setAlpha(255);
            paint.setColorFilter(null);
            canvas.drawCircle(cx, cy, r,
                    paint);
            drawIconCircle(view, canvas, cx,
                    cy, r, 255, paint);
            int state = largeDiscState305(
                    ctx != null
                            && hasPermission(ctx),
                    ctx != null
                            && mapBitmap(ctx)
                                    != null);
            if (state != 0) {
                paint.setStyle(
                        Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                paint.setFakeBoldText(true);
                paint.setTextSize(Math.min(
                        20f * density,
                        Math.max(13f * density,
                                r * 0.11f)));
                canvas.drawText(state == 1
                                ? "Location off"
                                : "Finding"
                                        + " location\u2026",
                        cx, cy - 26f * density,
                        paint);
                paint.setFakeBoldText(false);
                paint.setTextSize(
                        13f * density);
                paint.setColor(0xFFB8C4CC);
                canvas.drawText(state == 1
                                ? "Share / Search"
                                        + " asks once"
                                : "Options still"
                                        + " work",
                        cx, cy + 44f * density,
                        paint);
            }
            // 3.315 globe wireframe pattern
            // over map (drawing 810),
            // clipped inside disc, below
            // address bar/badge; blue dot
            // redrawn on top of pattern.
            try {
                int saveG = canvas.save();
                android.graphics.Path gclip =
                        new android.graphics
                                .Path();
                gclip.addCircle(cx, cy,
                        Math.max(1f, r
                                - 2f * density),
                        android.graphics
                                .Path
                                .Direction.CW);
                canvas.clipPath(gclip);
                paint.setStyle(
                        Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(
                        1.2f, density * 1.4f));
                int wireN =
                        wireframeLines317(
                                liveZoom294(ctx));
                float[][] wire =
                        new float[][]{
                                wireframeFracs317(
                                        wireN),
                                wireframeFracs317(
                                        wireN)};
                // Interference layers:
                // offset pink/yellow/blue
                // copies, slow shimmer.
                int[] layerColors = {
                        0xFFFF5FA2, 0xFFFFE14F,
                        0xFF4FC3FF};
                long nowI = SystemClock
                        .uptimeMillis();
                for (int layer = 0;
                        layer < 3; layer++) {
                    float[] inter =
                            interference315(
                                    nowI, layer);
                    float off = inter[0]
                            * density;
                    paint.setColor(
                            layerColors[layer]);
                    paint.setAlpha(Math.round(
                            inter[1]));
                    for (float f : wire[0]) {
                        canvas.drawOval(
                                new RectF(
                                        cx - r * f
                                                + off,
                                        cy - r,
                                        cx + r * f
                                                + off,
                                        cy + r),
                                paint);
                    }
                    canvas.drawLine(
                            cx + off, cy - r,
                            cx + off, cy + r,
                            paint);
                    for (float f : wire[1]) {
                        canvas.drawOval(
                                new RectF(
                                        cx - r,
                                        cy - r * f
                                                + off,
                                        cx + r,
                                        cy + r * f
                                                + off),
                                paint);
                    }
                    canvas.drawLine(cx - r,
                            cy + off, cx + r,
                            cy + off, paint);
                }
                canvas.restoreToCount(saveG);
                // Blue dot on top of pattern.
                float[] pulse = pulse315(
                        SystemClock
                                .uptimeMillis());
                float dotR = Math.max(3f,
                        Math.min(r * 0.16f,
                                14f * density))
                        * pulse[3];
                paint.setStyle(
                        Paint.Style.FILL);
                paint.setAlpha(255);
                paint.setColor(Color.WHITE);
                canvas.drawCircle(cx, cy,
                        dotR, paint);
                paint.setColor(0xFF1A73E8);
                canvas.drawCircle(cx, cy,
                        dotR * 0.68f, paint);
            } catch (Throwable ignored) {
            }
            // 3.315 black address bar
            // inside disc bottom over the
            // attribution area: address on
            // the bar, smaller attribution
            // under it on the same bar.
            try {
                float[] bar = addressBar315(
                        cx, cy, r, density);
                int saveBar = canvas.save();
                android.graphics.Path clip =
                        new android.graphics
                                .Path();
                clip.addCircle(cx, cy,
                        Math.max(1f, r
                                - 2f * density),
                        android.graphics
                                .Path
                                .Direction.CW);
                canvas.clipPath(clip);
                paint.setStyle(
                        Paint.Style.FILL);
                paint.setColor(0xE6000000);
                paint.setAlpha(255); // 3.317 opaque: covers original Esri text, credit on bar
                canvas.drawRect(bar[0],
                        bar[1], bar[2],
                        bar[3], paint);
                paint.setAlpha(255);
                String address = ctx == null
                        ? null
                        : addressLabel296(ctx);
                if (address == null
                        || address.trim()
                                .isEmpty()) {
                    address = "No address"
                            + " yet";
                }
                float barW = bar[2] - bar[0];
                paint.setColor(Color.WHITE);
                paint.setTextAlign(
                        Paint.Align.CENTER);
                paint.setFakeBoldText(true);
                paint.setTextSize(
                        15f * density);
                String shown = address.trim();
                float maxW = barW
                        - 20f * density;
                if (paint.measureText(shown)
                        > maxW) {
                    int n = paint.breakText(
                            shown, true, maxW,
                            null);
                    shown = ellipsize315(
                            shown,
                            Math.max(4, n));
                }
                canvas.drawText(shown, cx,
                        bar[4], paint);
                paint.setFakeBoldText(false);
                paint.setColor(0xFFB8C4CC);
                paint.setTextSize(
                        10f * density);
                String credit =
                        attribution305(
                                cachedSource295,
                                r);
                if (paint.measureText(credit)
                        > maxW) {
                    int n = paint.breakText(
                            credit, true, maxW,
                            null);
                    credit = ellipsize315(
                            credit,
                            Math.max(4, n));
                }
                canvas.drawText(credit, cx,
                        bar[5], paint);
                canvas.restoreToCount(
                        saveBar);
            } catch (Throwable ignored) {
            }
            // Rim.
            paint.setStyle(
                    Paint.Style.STROKE);
            paint.setStrokeWidth(
                    3f * density);
            paint.setColor(0xFF2FE673);
            paint.setAlpha(255);
            canvas.drawCircle(cx, cy,
                    Math.max(1f,
                            r - 2f * density),
                    paint);
            // Zoom badge on disc edge
            // (upper right rim), not a
            // second pill line.
            float z = liveZoom294(ctx);
            String badge = "z"
                    + pillZoomDisplay301(z);
            float bx = cx + r * 0.72f;
            float by = cy - r * 0.72f;
            paint.setTextSize(
                    13f * density);
            paint.setFakeBoldText(true);
            float bw = paint.measureText(
                    badge) + 18f * density;
            float bh = 24f * density;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xE6101A20);
            canvas.drawRoundRect(
                    new RectF(bx - bw / 2f,
                            by - bh / 2f,
                            bx + bw / 2f,
                            by + bh / 2f),
                    bh / 2f, bh / 2f, paint);
            paint.setColor(Color.WHITE);
            paint.setTextAlign(
                    Paint.Align.CENTER);
            canvas.drawText(badge, bx,
                    by + 4.5f * density,
                    paint);
            paint.setFakeBoldText(false);
            paint.setAlpha(255);
        } catch (Throwable ignored) {
        }
    }

    /** Select Location: open Maps centred on
     *  current location. No permission:
     *  request once (pref-gated, no loop on
     *  ring open) and still open maps with
     *  a current-location query. Prefers
     *  Google Maps when installed, else the
     *  default geo: handler/chooser. */
    public static void openMaps(View view) {
        try {
            if (view == null) return;
            Context context = view.getContext();
            Activity activity = activityOf(view);
            boolean granted =
                    hasPermission(context);
            Location fix = granted
                    ? lastKnown(context) : null;
            if (!granted && activity != null) {
                SharedPreferences p = context
                        .getSharedPreferences(
                                PREFS,
                                Context.MODE_PRIVATE);
                if (!p.getBoolean(
                        "loc_perm_asked_287",
                        false)) {
                    p.edit().putBoolean(
                            "loc_perm_asked_287",
                            true).apply();
                    try {
                        activity.requestPermissions(
                                new String[]{
                                        Manifest
                                        .permission
                                        .ACCESS_FINE_LOCATION,
                                        Manifest
                                        .permission
                                        .ACCESS_COARSE_LOCATION},
                                2871);
                    } catch (Throwable ignored) {
                    }
                    Toast.makeText(context,
                            "Allow location for the "
                                    + "map icon",
                            Toast.LENGTH_SHORT)
                            .show();
                }
            }
            String uri = geoUriZoom294(
                    fix != null,
                    fix != null
                            ? fix.getLatitude()
                            : Double.NaN,
                    fix != null
                            ? fix.getLongitude()
                            : Double.NaN,
                    Modules.isEnabled(context,
                            Modules
                                    .LOCATION_TILT_ZOOM)
                            ? liveZoom294(context)
                            : zoom289(context));
            Intent intent = new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(uri));
            // Close the ring first so Back from
            // Maps lands home/Open apps per the
            // existing model.
            // 3.290: host close so overlay
            // search bar closes with ring.
            RingZoom.closeRingHost290(view);
            // 3.289 launch guard: Maps blocked
            // by work policy -> unsuspend/unhide
            // and retry; still blocked -> geo
            // fallback to another handler with
            // a toast naming Maps.
            boolean mapsLaunchable =
                    SuspendRecovery281
                            .ensureLaunchable289(
                                    context,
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
                if (activity == null) {
                    maps.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                }
                context.startActivity(maps);
                started = true;
            } catch (Throwable ignored) {
            }
            if (!started) {
                if (!mapsLaunchable) {
                    Toast.makeText(context,
                            "Maps is blocked/"
                                    + "disabled -- "
                                    + "opening "
                                    + "another maps "
                                    + "app. Finder "
                                    + "Settings > "
                                    + "Security & "
                                    + "Privacy > "
                                    + "Unsuspend all "
                                    + "apps fixes it.",
                            Toast.LENGTH_LONG)
                            .show();
                }
                try {
                    if (activity == null) {
                        intent.addFlags(Intent
                                .FLAG_ACTIVITY_NEW_TASK);
                    }
                    context.startActivity(intent);
                } catch (Throwable ignored) {
                    try {
                        Toast.makeText(context,
                                "No maps app found",
                                Toast.LENGTH_SHORT)
                                .show();
                    } catch (Throwable ignored2) {
                    }
                }
            }
            maybeRefresh(view);
        } catch (Throwable ignored) {
        }
    }

    /** 3.317 street-in-circle overlay:
     *  globe interference + pulse dot
     *  + black address bar (credit
     *  Google Street View) + z20 badge
     *  over the panorama, clipped to
     *  the disc. Address/map readable. */
    public static void
            drawStreetOverlay317(
                    Context ctx,
                    Canvas canvas, float cx,
                    float cy, float r,
                    Paint paint) {
        try {
            float density = ctx == null
                    ? 2f
                    : ctx.getResources()
                            .getDisplayMetrics()
                            .density;
            int save = canvas.save();
            android.graphics.Path clip =
                    new android.graphics
                            .Path();
            clip.addCircle(cx, cy,
                    Math.max(1f, r
                            - 2f * density),
                    android.graphics.Path
                            .Direction.CW);
            canvas.clipPath(clip);
            paint.setStyle(
                    Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(
                    1.2f, density * 1.4f));
            // z20 street: densest grid.
            float[][] wire =
                    new float[][]{
                            wireframeFracs317(
                                    wireframeLines317(
                                            20f)),
                            wireframeFracs317(
                                    wireframeLines317(
                                            20f))};
            int[] colors = {0xFFFF5FA2,
                    0xFFFFE14F, 0xFF4FC3FF};
            long now = SystemClock
                    .uptimeMillis();
            for (int layer = 0; layer < 3;
                    layer++) {
                float[] inter =
                        interference315(now,
                                layer);
                float off = inter[0]
                        * density;
                paint.setColor(
                        colors[layer]);
                paint.setAlpha(Math.round(
                        inter[1]));
                for (float f : wire[0]) {
                    canvas.drawOval(
                            new RectF(
                                    cx - r * f
                                            + off,
                                    cy - r,
                                    cx + r * f
                                            + off,
                                    cy + r),
                            paint);
                }
                canvas.drawLine(cx + off,
                        cy - r, cx + off,
                        cy + r, paint);
                for (float f : wire[1]) {
                    canvas.drawOval(
                            new RectF(cx - r,
                                    cy - r * f
                                            + off,
                                    cx + r,
                                    cy + r * f
                                            + off),
                            paint);
                }
                canvas.drawLine(cx - r,
                        cy + off, cx + r,
                        cy + off, paint);
            }
            float[] pulse = pulse315(now);
            float dotR = Math.max(3f,
                    Math.min(r * 0.16f,
                            14f * density))
                    * pulse[3];
            paint.setStyle(Paint.Style.FILL);
            paint.setAlpha(255);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy, dotR,
                    paint);
            paint.setColor(0xFF1A73E8);
            canvas.drawCircle(cx, cy,
                    dotR * 0.68f, paint);
            float[] bar = addressBar315(
                    cx, cy, r, density);
            paint.setColor(0xE6000000);
            paint.setAlpha(255); // 3.317 opaque: covers original Esri text, credit on bar
            canvas.drawRect(bar[0], bar[1],
                    bar[2], bar[3], paint);
            paint.setAlpha(255);
            String address = ctx == null
                    ? null
                    : addressLabel296(ctx);
            if (address == null
                    || address.trim()
                            .isEmpty()) {
                address = "Street view";
            }
            float maxW = bar[2] - bar[0]
                    - 20f * density;
            paint.setColor(Color.WHITE);
            paint.setTextAlign(
                    Paint.Align.CENTER);
            paint.setFakeBoldText(true);
            paint.setTextSize(
                    15f * density);
            String shown = address.trim();
            if (paint.measureText(shown)
                    > maxW) {
                int n = paint.breakText(
                        shown, true, maxW,
                        null);
                shown = ellipsize315(shown,
                        Math.max(4, n));
            }
            canvas.drawText(shown, cx,
                    bar[4], paint);
            paint.setFakeBoldText(false);
            paint.setColor(0xFFB8C4CC);
            paint.setTextSize(
                    10f * density);
            canvas.drawText(
                    "Google Street View",
                    cx, bar[5], paint);
            paint.setStyle(
                    Paint.Style.STROKE);
            paint.setStrokeWidth(
                    3f * density);
            paint.setColor(0xFF2FE673);
            paint.setAlpha(255);
            canvas.drawCircle(cx, cy,
                    Math.max(1f, r
                            - 2f * density),
                    paint);
            float bx = cx + r * 0.72f;
            float by = cy - r * 0.72f;
            paint.setTextSize(
                    13f * density);
            paint.setFakeBoldText(true);
            float bw = paint.measureText(
                    "z20")
                    + 18f * density;
            float bh = 24f * density;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xE6101A20);
            canvas.drawRoundRect(
                    new RectF(bx - bw / 2f,
                            by - bh / 2f,
                            bx + bw / 2f,
                            by + bh / 2f),
                    bh / 2f, bh / 2f, paint);
            paint.setColor(Color.WHITE);
            canvas.drawText("z20", bx,
                    by + 4.5f * density,
                    paint);
            paint.setFakeBoldText(false);
            paint.setAlpha(255);
            canvas.restoreToCount(save);
        } catch (Throwable ignored) {
        }
    }
}
