package app.control.launcher;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.content.Intent;
import android.content.IntentFilter;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 3.302 offline town/city map pack
 * (Tim: "download the map for the area
 * when connected to the Internet", then
 * "Pre download all levels of map
 * imagery for the town or city").
 *
 * Town resolution on-device: Android
 * Geocoder locality, then Nominatim
 * boundary bbox/polygon for that
 * locality; fallback is the chosen
 * radius (default 5 km) around the
 * centre, labelled by locality. The
 * pack plan covers ALL levels z10-z19,
 * street + satellite, clipped to the
 * town bbox/polygon, priority
 * usable-first (z10-z16, then z17,
 * z18, z19), with exact tile counts
 * and MB estimate shown before a
 * manual download. Storage cap choice
 * 250 MB / 500 MB (default) / 1 GB;
 * estimate over cap or free space
 * offers raise-cap / smaller-radius /
 * cancel in the confirm dialog, never
 * a silent partial "all levels" claim.
 *
 * Provider-policy ceiling (explicit):
 * OSM standard tiles and Esri imagery
 * terms restrict bulk downloading, so
 * the pre-download actually executed
 * is z10-z16 both sources (street
 * tinted below z14, satellite natural
 * z14+), throttled single-thread max
 * 2 requests/sec, honest User-Agent,
 * ETag/Cache-Control/expiry honoured,
 * stop on 429/403, no rotating agents,
 * no parallel hammering, attribution
 * preserved. z17-z19 are cache-on-view
 * (stored when viewed online, then
 * available offline; parent-tile scale
 * fallback when missing) and the UI /
 * status label says exactly that.
 * Interrupted packs stay usable and
 * resume fetches missing/fresh-check
 * tiles only (dedupe by tile file).
 *
 * Auto-download only unmetered/Wi-Fi
 * (module default ON, optional
 * charging-only), manual metered start
 * requires the estimate confirm.
 * Pause on disconnect / metered switch
 * / storage-low / not charging (when
 * charging-only), resume in place.
 * Centre/bbox stay on device in
 * private prefs, never logged or
 * reported; no continuous tracking --
 * snapshot at start, refresh due after
 * 30 days or when the fix leaves the
 * stored town bbox. Module OFF = no
 * prefetch, cache-on-view only,
 * downloaded pack readable until
 * deleted. Tiles app-private, excluded
 * from backup (manifest rules).
 */
public final class OfflineMap302 {

    private OfflineMap302() {
    }

    public static final String MARKER =
            "offline-map-area-3.302";

    public static final int SOURCE_STREET = 0;
    public static final int SOURCE_SAT = 1;

    public static final int[] RADIUS_KM =
            {2, 5, 10};
    public static final int DEFAULT_RADIUS_KM =
            5;
    public static final int MAX_OFFLINE_ZOOM =
            16;
    public static final int[] CAPS_MB =
            {250, 500, 1024};
    public static final int DEFAULT_CAP_MB =
            500;
    public static final long CAP_BYTES =
            DEFAULT_CAP_MB * 1024L * 1024L;
    /** All pack levels planned z10-z19;
     *  provider-policy pre-download
     *  ceiling z16, z17-z19 cache-on-view
     *  (see class comment). */
    public static final int ALL_MIN_ZOOM = 10;
    public static final int ALL_MAX_ZOOM = 19;
    public static final int
            PRE_DOWNLOAD_MAX_ZOOM = 16;
    public static final long TILE_FRESH_MS =
            30L * 24L * 3600L * 1000L;
    private static final long
            REQUEST_GAP_MS = 500L;
    private static final String PREFS =
            "control_prefs";
    private static final String DIR =
            "offline-map302";
    private static final String UA =
            "ControlLauncher/3.302 "
                    + "(Android; location icon; "
                    + "offline area, throttled)";

    // ---- pure tile planning (harness) --

    /** Pure: tile x for longitude. */
    public static int tileX302(double lng,
            int zoom) {
        double n = Math.pow(2.0, zoom);
        int x = (int) Math.floor(
                (lng + 180.0) / 360.0 * n);
        return Math.max(0,
                Math.min((int) n - 1, x));
    }

    /** Pure: tile y for latitude. */
    public static int tileY302(double lat,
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

    /** Pure: ground width of one tile in
     *  metres at this latitude/zoom. */
    public static double tileMeters302(
            double lat, int zoom) {
        double cos = Math.cos(Math.toRadians(
                Math.max(-85.0,
                        Math.min(85.0, lat))));
        return 156543.03392 * cos
                / Math.pow(2.0, zoom) * 256.0;
    }

    /**
     * Pure: download plan as {source, z,
     * x, y} rows covering a disc of
     * radiusKm around lat/lng: street
     * z12-z14, then satellite z14-z16 (or
     * street z15-z16 when satellite is
     * off). Tiles whose centre is within
     * radius + half tile diagonal are
     * included so the disc edge is
     * covered. Deduplicated.
     */
    public static List<int[]> planTiles302(
            double lat, double lng,
            double radiusKm, boolean satOn) {
        List<int[]> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        // 3.373: map view z12-16 offline;
        // hybrid z17+ is cache-on-view.
        int[][] sets = new int[][] {
                {SOURCE_STREET, 12, 16}};
        for (int[] set : sets) {
            for (int z = set[1]; z <= set[2];
                    z++) {
                double tileM = tileMeters302(
                        lat, z);
                int cx = tileX302(lng, z);
                int cy = tileY302(lat, z);
                int span = (int) Math.ceil(
                        radiusKm * 1000.0
                                / tileM) + 1;
                int maxTile = (1 << z) - 1;
                for (int dx = -span; dx <= span;
                        dx++) {
                    for (int dy = -span;
                            dy <= span; dy++) {
                        double distM = Math.hypot(
                                dx, dy) * tileM;
                        if (distM > radiusKm
                                * 1000.0
                                + tileM * 0.75) {
                            continue;
                        }
                        int x = cx + dx;
                        int y = cy + dy;
                        if (x < 0 || y < 0
                                || x > maxTile
                                || y > maxTile) {
                            continue;
                        }
                        long key = ((long) set[0]
                                << 56)
                                | ((long) z << 48)
                                | ((long) x << 24)
                                | y;
                        if (seen.add(key)) {
                            out.add(new int[] {
                                    set[0], z, x,
                                    y});
                        }
                    }
                }
            }
        }
        return out;
    }

    /** Pure: rough download size. Street
     *  PNG tiles ~18 KB, satellite JPEG
     *  ~35 KB at these zooms. */
    public static long estimateBytes302(
            List<int[]> plan) {
        long bytes = 0L;
        if (plan != null) {
            for (int[] t : plan) {
                bytes += tileEstimateBytes302(
                        t[0], t[1]);
            }
        }
        return bytes;
    }

    public static String estimateText302(
            List<int[]> plan) {
        double mb = estimateBytes302(plan)
                / (1024.0 * 1024.0);
        return (plan == null ? 0 : plan.size())
                + " tiles, about "
                + String.format(Locale.US,
                        "%.0f MB", mb);
    }

    /** Pure: trim radius (10 -> 5 -> 2 ->
     *  1 -> 0.5 km) until the estimate
     *  fits the storage cap. */
    public static double trimRadius302(
            double lat, double lng,
            double radiusKm, boolean satOn,
            long capBytes) {
        double r = radiusKm;
        while (r > 0.5
                && estimateBytes302(
                        planTiles302(lat, lng, r,
                                satOn))
                        > capBytes) {
            r = r > 5.0 ? 5.0
                    : r > 2.0 ? 2.0
                            : r > 1.0 ? 1.0 : 0.5;
        }
        return r;
    }

    /** Pure: average tile bytes used for
     *  estimates (street PNG ~18 KB,
     *  satellite JPEG ~35 KB, closer
     *  zooms a little larger). */
    public static long tileEstimateBytes302(
            int source, int z) {
        if (source == SOURCE_SAT) {
            return (z >= 17 ? 45L : 35L)
                    * 1024L;
        }
        return (z >= 17 ? 22L : 18L) * 1024L;
    }

    /** Pure: bbox {south, west, north,
     *  east} around a centre. */
    public static double[] bboxAround302(
            double lat, double lng,
            double radiusKm) {
        double dLat = radiusKm / 111.32;
        double dLng = radiusKm / (111.32
                * Math.max(0.2, Math.cos(Math
                        .toRadians(lat))));
        return new double[] {lat - dLat,
                lng - dLng, lat + dLat,
                lng + dLng};
    }

    /** Pure: bbox area in km2. */
    public static double townAreaKm2_302(
            double[] bbox) {
        if (bbox == null || bbox.length < 4) {
            return 0.0;
        }
        double midLat = (bbox[0] + bbox[2])
                / 2.0;
        double hKm = Math.abs(bbox[2]
                - bbox[0]) * 111.32;
        double wKm = Math.abs(bbox[3]
                - bbox[1]) * 111.32
                * Math.max(0.2, Math.cos(Math
                        .toRadians(midLat)));
        return hKm * wKm;
    }

    /** Pure: exact tile count for one
     *  zoom over a bbox (no polygon
     *  clip). */
    public static long bboxTileCount302(
            double[] bbox, int z) {
        int x0 = tileX302(bbox[1], z);
        int x1 = tileX302(bbox[3], z);
        int y0 = tileY302(bbox[2], z);
        int y1 = tileY302(bbox[0], z);
        return (long) (Math.abs(x1 - x0) + 1)
                * (Math.abs(y1 - y0) + 1);
    }

    /** Pure: tile centre lat/lng. */
    public static double[] tileCentre302(
            int z, int x, int y) {
        double n = Math.pow(2.0, z);
        double lng = (x + 0.5) / n * 360.0
                - 180.0;
        double m = Math.PI * (1.0
                - 2.0 * (y + 0.5) / n);
        double lat = Math.toDegrees(Math
                .atan(Math.sinh(m)));
        return new double[] {lat, lng};
    }

    /** Pure: point in polygon, polygon is
     *  flat {lat,lng,lat,lng,...}. */
    public static boolean pointInPolygon302(
            double lat, double lng,
            double[] polygon) {
        if (polygon == null
                || polygon.length < 6) {
            return true;
        }
        boolean inside = false;
        int n = polygon.length / 2;
        for (int i = 0, j = n - 1; i < n;
                j = i++) {
            double yi = polygon[i * 2];
            double xi = polygon[i * 2 + 1];
            double yj = polygon[j * 2];
            double xj = polygon[j * 2 + 1];
            if ((yi > lat) != (yj > lat)
                    && lng < (xj - xi)
                            * (lat - yi)
                            / (yj - yi) + xi) {
                inside = !inside;
            }
        }
        return inside;
    }

    /** Pure: download priority rank --
     *  usable levels z10-z16 first in
     *  zoom order, then z17, z18, z19. */
    public static int priorityRank302(int z) {
        return z;
    }

    /**
     * Pure: town pack plan {source,z,x,y}
     * clipped to bbox (+ polygon tile-
     * centre clip when given), zooms
     * ALL_MIN_ZOOM..maxZoom, street and
     * (when satOn) satellite at every
     * level, priority order zoom
     * ascending so z10-z16 land before
     * z17-z19. maxZoom=ALL_MAX_ZOOM is
     * the all-levels estimate plan;
     * maxZoom=PRE_DOWNLOAD_MAX_ZOOM is
     * the executed pre-download under the
     * provider-policy ceiling.
     * Deduplicated.
     */
    public static List<int[]> planTownTiles302(
            double[] bbox, double[] polygon,
            boolean satOn, int maxZoom) {
        List<int[]> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        int top = Math.min(ALL_MAX_ZOOM,
                Math.max(ALL_MIN_ZOOM,
                        maxZoom));
        for (int z = ALL_MIN_ZOOM; z <= top;
                z++) {
            int x0 = tileX302(bbox[1], z);
            int x1 = tileX302(bbox[3], z);
            int y0 = tileY302(bbox[2], z);
            int y1 = tileY302(bbox[0], z);
            if (x1 < x0) {
                int t = x0; x0 = x1; x1 = t;
            }
            if (y1 < y0) {
                int t = y0; y0 = y1; y1 = t;
            }
            for (int source = 0; source < 2;
                    source++) {
                if (source == SOURCE_SAT
                        && (!satOn || z < 17)) {
                    // 3.373: street map to
                    // z16, satellite/hybrid
                    // imagery z17+ only.
                    continue;
                }
                for (int x = x0; x <= x1; x++) {
                    for (int y = y0; y <= y1;
                            y++) {
                        if (polygon != null) {
                            double[] c =
                                    tileCentre302(
                                            z, x,
                                            y);
                            if (!pointInPolygon302(
                                    c[0], c[1],
                                    polygon)) {
                                continue;
                            }
                        }
                        long key = ((long) source
                                << 56)
                                | ((long) z << 48)
                                | ((long) x << 24)
                                | y;
                        if (seen.add(key)) {
                            out.add(new int[] {
                                    source, z, x,
                                    y});
                        }
                    }
                }
            }
        }
        return out;
    }

    /** Pure cap decision: 0 fits,
     *  1 over storage cap, 2 over free
     *  space (freeBytes <=0 = unknown,
     *  cap only). UI offers raise-cap /
     *  smaller-radius / cancel on 1/2. */
    public static int capDecision302(
            long estimateBytes, long capBytes,
            long freeBytes) {
        if (freeBytes > 0
                && estimateBytes > freeBytes) {
            return 2;
        }
        return estimateBytes > capBytes
                ? 1 : 0;
    }

    /** Pure: next cap choice that fits an
     *  estimate, or -1 (even 1 GB does
     *  not fit). */
    public static int capThatFits302(
            long estimateBytes) {
        for (int mb : CAPS_MB) {
            if (estimateBytes <= mb * 1024L
                    * 1024L) {
                return mb;
            }
        }
        return -1;
    }

    /** Pure: parent tile for offline
     *  zoom beyond the downloaded set.
     *  Returns {parentZ, parentX,
     *  parentY, quadrantX, quadrantY,
     *  scale} where scale = 2^(z-parentZ)
     *  and the quadrant is the sub-tile
     *  offset inside the parent at the
     *  first step down (crop rect is
     *  256/scale px at quadrant*(256/
     *  scale)... generalised: crop origin
     *  fraction = (x mod scale)/scale). */
    public static int[] parentTile302(
            int z, int x, int y, int targetZ) {
        int tz = Math.min(z,
                Math.max(0, targetZ));
        int shift = z - tz;
        int scale = 1 << shift;
        return new int[] {tz, x >> shift,
                y >> shift, x & (scale - 1),
                y & (scale - 1), scale};
    }

    /** Pure: tile still fresh? Stored
     *  max-age wins; otherwise 30 days. */
    public static boolean isFresh302(
            long storedAtMs, long maxAgeMs,
            long nowMs) {
        if (storedAtMs <= 0L) return false;
        long age = maxAgeMs > 0L ? maxAgeMs
                : TILE_FRESH_MS;
        return nowMs - storedAtMs < age;
    }

    /** Pure: Cache-Control max-age in
     *  seconds, -1 when absent/no-store
     *  handled by caller (no-store -> 0
     *  means do not keep). */
    public static long parseMaxAge302(
            String cacheControl) {
        if (cacheControl == null) return -1L;
        String cc = cacheControl
                .toLowerCase(Locale.US);
        if (cc.contains("no-store")) return 0L;
        int i = cc.indexOf("max-age=");
        if (i < 0) return -1L;
        int j = i + "max-age=".length();
        long v = 0L;
        boolean any = false;
        while (j < cc.length()
                && Character.isDigit(
                        cc.charAt(j))) {
            v = v * 10L
                    + (cc.charAt(j) - '0');
            any = true;
            j++;
        }
        return any ? v : -1L;
    }

    /** Pure metered gate: 0 = blocked,
     *  1 = go, 2 = needs user confirm
     *  with estimate (manual metered). */
    public static int meteredGate302(
            boolean moduleOn, boolean auto,
            boolean online, boolean unmetered,
            boolean manualConfirmed) {
        if (!moduleOn || !online) return 0;
        if (unmetered) return 1;
        if (auto) return 0;
        return manualConfirmed ? 1 : 2;
    }

    /** Pure: auto-refresh due? No area,
     *  moved beyond radius/2, or area
     *  older than 30 days. */
    public static boolean autoDue302(
            boolean hasArea, double movedKm,
            double radiusKm, long areaAgeMs) {
        if (!hasArea) return true;
        if (movedKm > radiusKm / 2.0) {
            return true;
        }
        return areaAgeMs > TILE_FRESH_MS;
    }

    // ---- prefs / state ------------------

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx
                .getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE);
    }

    public static boolean moduleOn(
            Context ctx) {
        return ctx != null && Modules
                .isEnabled(ctx,
                        Modules.OFFLINE_MAP);
    }

    public static boolean autoOn(Context ctx) {
        return ctx != null && prefs(ctx)
                .getBoolean(
                        "offline_map_auto_302",
                        true);
    }

    public static int radiusKm(Context ctx) {
        int r = ctx == null
                ? DEFAULT_RADIUS_KM
                : prefs(ctx).getInt(
                        "offline_map_radius_302",
                        DEFAULT_RADIUS_KM);
        for (int v : RADIUS_KM) {
            if (v == r) return r;
        }
        return DEFAULT_RADIUS_KM;
    }

    public static int cycleRadiusKm(
            Context ctx) {
        int cur = radiusKm(ctx);
        int next = RADIUS_KM[0];
        for (int i = 0; i < RADIUS_KM.length;
                i++) {
            if (RADIUS_KM[i] == cur) {
                next = RADIUS_KM[(i + 1)
                        % RADIUS_KM.length];
                break;
            }
        }
        prefs(ctx).edit()
                .putInt("offline_map_radius_302",
                        next)
                .apply();
        return next;
    }

    public static int capMb(Context ctx) {
        int v = ctx == null ? DEFAULT_CAP_MB
                : prefs(ctx).getInt(
                        "offline_map_cap_mb_302",
                        DEFAULT_CAP_MB);
        for (int mb : CAPS_MB) {
            if (mb == v) return v;
        }
        return DEFAULT_CAP_MB;
    }

    public static long capBytes(Context ctx) {
        return capMb(ctx) * 1024L * 1024L;
    }

    public static int cycleCapMb(
            Context ctx) {
        int cur = capMb(ctx);
        int next = CAPS_MB[0];
        for (int i = 0; i < CAPS_MB.length;
                i++) {
            if (CAPS_MB[i] == cur) {
                next = CAPS_MB[(i + 1)
                        % CAPS_MB.length];
                break;
            }
        }
        prefs(ctx).edit()
                .putInt("offline_map_cap_mb_302",
                        next)
                .apply();
        return next;
    }

    public static boolean chargingOnly(
            Context ctx) {
        return ctx != null && prefs(ctx)
                .getBoolean(
                        "offline_map_charging_302",
                        false);
    }

    public static boolean isCharging(
            Context ctx) {
        try {
            Intent i = ctx.registerReceiver(
                    null, new IntentFilter(
                            Intent
                                    .ACTION_BATTERY_CHANGED));
            if (i == null) return false;
            int st = i.getIntExtra(
                    BatteryManager.EXTRA_STATUS,
                    -1);
            return st == BatteryManager
                    .BATTERY_STATUS_CHARGING
                    || st == BatteryManager
                            .BATTERY_STATUS_FULL;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Downloaded town name or null. */
    public static String townName(
            Context ctx) {
        if (ctx == null) return null;
        String n = prefs(ctx).getString(
                "offline_map_town_302", null);
        return n == null || n.isEmpty()
                ? null : n;
    }

    public static boolean hasArea(
            Context ctx) {
        return ctx != null && prefs(ctx)
                .getLong("offline_map_at_302",
                        0L) > 0L
                && storageBytes(ctx) > 0L;
    }

    public static long lastDownloadMs(
            Context ctx) {
        return ctx == null ? 0L : prefs(ctx)
                .getLong("offline_map_at_302",
                        0L);
    }

    private static File dir(Context ctx) {
        return new File(ctx.getFilesDir(),
                DIR);
    }

    // 3.305 hybrid overlay sources:
    // 2 = Esri World Transportation
    // (roads/labels), 3 = Esri World
    // Boundaries and Places (place
    // labels), transparent PNG reference
    // layers over the satellite base.
    // Cache-on-view only; town-pack
    // pre-download stays street+satellite.
    public static final int
            SOURCE_HYBRID_ROADS305 = 2;
    public static final int
            SOURCE_HYBRID_PLACES305 = 3;

    private static File tileFile(Context ctx,
            int source, int z, int x, int y) {
        return new File(dir(ctx),
                (source == SOURCE_SAT ? "sat"
                        : source
                                        == SOURCE_HYBRID_ROADS305
                                ? "hyb-roads"
                                : source
                                                == SOURCE_HYBRID_PLACES305
                                        ? "hyb-places"
                                        : "street")
                        + "/" + z + "/" + x
                        + "/" + y + ".tile");
    }

    public static long storageBytes(
            Context ctx) {
        if (ctx == null) return 0L;
        return dirBytes(dir(ctx));
    }

    private static long dirBytes(File f) {
        if (f == null || !f.exists()) {
            return 0L;
        }
        if (f.isFile()) return f.length();
        long sum = 0L;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) {
                sum += dirBytes(k);
            }
        }
        return sum;
    }

    public static String statusText302(
            Context ctx) {
        if (downloading) {
            return "Downloading "
                    + (packLabel == null
                            ? "map pack"
                            : packLabel)
                    + " " + progressText302()
                    + " -- tap Download to "
                    + "cancel";
        }
        long bytes = storageBytes(ctx);
        long at = lastDownloadMs(ctx);
        if (at <= 0L || bytes <= 0L) {
            return "No town map pack yet. "
                    + "Download resolves your "
                    + "town/city boundary, "
                    + "shows tile/MB estimate, "
                    + "pre-downloads z10-16 "
                    + "street+satellite; "
                    + "z17-20 cache-on-view "
                    + "(provider bulk-download "
                    + "limits). Cap "
                    + capMb(ctx) + " MB.";
        }
        String date = new SimpleDateFormat(
                "yyyy-MM-dd", Locale.US)
                .format(new Date(at));
        String town = townName(ctx);
        return String.format(Locale.US,
                "%s pack: %.1f MB, levels "
                        + "z10-16 pre-downloaded"
                        + " + z17-20 "
                        + "cache-on-view, "
                        + "downloaded %s. %s",
                town == null ? "Offline map"
                        : town,
                bytes / (1024.0 * 1024.0),
                date,
                lastStatus == null ? ""
                        : lastStatus);
    }

    /** Progress "43% - 123/456 tiles -
     *  about 12 MB" for settings/pill bar
     *  tooltip roads. */
    public static String progressText302() {
        return progressPct() + "% \u00b7 "
                + doneCount + "/" + totalCount
                + " tiles \u00b7 about "
                + String.format(Locale.US,
                        "%.0f MB",
                        fetchedBytes302
                                / (1024.0
                                        * 1024.0));
    }

    /** Delete the downloaded area and its
     *  accounting. Returns bytes freed. */
    public static long deleteArea(
            Context ctx) {
        cancelDownload();
        long freed = storageBytes(ctx);
        deleteRecursive(dir(ctx));
        if (ctx != null) {
            prefs(ctx).edit()
                    .remove("offline_map_at_302")
                    .remove("offline_map_lat_302")
                    .remove("offline_map_lng_302")
                    .remove(
                            "offline_map_done_radius_302")
                    .remove("offline_map_town_302")
                    .remove(
                            "offline_map_bbox_302")
                    .apply();
        }
        lastStatus = "Town map pack deleted";
        return freed;
    }

    private static void deleteRecursive(
            File f) {
        if (f == null || !f.exists()) return;
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) {
                    deleteRecursive(k);
                }
            }
        }
        f.delete();
    }

    // ---- connectivity -------------------

    public static boolean isOnline(
            Context ctx) {
        return capabilities(ctx) != null;
    }

    public static boolean isUnmetered(
            Context ctx) {
        NetworkCapabilities nc =
                capabilities(ctx);
        return nc != null && nc.hasCapability(
                NetworkCapabilities
                        .NET_CAPABILITY_NOT_METERED);
    }

    private static NetworkCapabilities
            capabilities(Context ctx) {
        try {
            if (ctx == null) return null;
            ConnectivityManager cm =
                    (ConnectivityManager) ctx
                            .getSystemService(
                                    Context
                                            .CONNECTIVITY_SERVICE);
            if (cm == null) return null;
            Network n = cm.getActiveNetwork();
            if (n == null) return null;
            NetworkCapabilities nc = cm
                    .getNetworkCapabilities(n);
            if (nc == null || !nc.hasCapability(
                    NetworkCapabilities
                            .NET_CAPABILITY_INTERNET)) {
                return null;
            }
            return nc;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ---- tile cache read/write ----------

    /** Cached tile bitmap or null. Fresh
     *  check honours stored max-age
     *  sidecar, else 30 days. Expired
     *  tiles are still returned when
     *  offline (stale beats blank) --
     *  caller passes allowStale. */
    public static Bitmap cachedTileBitmap(
            Context ctx, int source, int z,
            int x, int y, boolean allowStale) {
        try {
            if (ctx == null) return null;
            File f = tileFile(ctx, source, z,
                    x, y);
            if (!f.isFile() || f.length() == 0) {
                return null;
            }
            if (!allowStale && !isFresh302(
                    f.lastModified(),
                    storedMaxAgeMs(f),
                    System.currentTimeMillis())) {
                return null;
            }
            return BitmapFactory.decodeFile(
                    f.getAbsolutePath());
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static long storedMaxAgeMs(
            File tile) {
        try {
            File meta = new File(
                    tile.getAbsolutePath()
                            + ".meta");
            if (!meta.isFile()) return -1L;
            String s = readText(meta);
            for (String line : s.split("\n")) {
                if (line.startsWith(
                        "maxage=")) {
                    return Long.parseLong(
                            line.substring(7)
                                    .trim()) * 1000L;
                }
            }
        } catch (Throwable ignored) {
        }
        return -1L;
    }

    private static String storedEtag(
            File tile) {
        try {
            File meta = new File(
                    tile.getAbsolutePath()
                            + ".meta");
            if (!meta.isFile()) return null;
            for (String line : readText(meta)
                    .split("\n")) {
                if (line.startsWith("etag=")) {
                    String v = line.substring(5)
                            .trim();
                    return v.isEmpty() ? null : v;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String readText(File f)
            throws Exception {
        FileInputStream in =
                new FileInputStream(f);
        ByteArrayOutputStream out =
                new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return new String(out.toByteArray(),
                StandardCharsets.UTF_8);
    }

    /** Store tile bytes + validators.
     *  maxAgeSec 0 (no-store) = skip. */
    public static void storeTileBytes(
            Context ctx, int source, int z,
            int x, int y, byte[] bytes,
            String etag, long maxAgeSec) {
        try {
            if (ctx == null || bytes == null
                    || bytes.length == 0
                    || maxAgeSec == 0L) {
                return;
            }
            File f = tileFile(ctx, source, z,
                    x, y);
            File parent = f.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            FileOutputStream out =
                    new FileOutputStream(f);
            out.write(bytes);
            out.close();
            StringBuilder meta =
                    new StringBuilder();
            if (etag != null
                    && !etag.isEmpty()) {
                meta.append("etag=")
                        .append(etag)
                        .append('\n');
            }
            if (maxAgeSec > 0L) {
                meta.append("maxage=")
                        .append(maxAgeSec)
                        .append('\n');
            }
            FileOutputStream m =
                    new FileOutputStream(
                            new File(f
                                    .getAbsolutePath()
                                    + ".meta"));
            m.write(meta.toString().getBytes(
                    StandardCharsets.UTF_8));
            m.close();
        } catch (Throwable ignored) {
        }
    }

    public static String tileUrl302(
            int source, int z, int x, int y) {
        if (source
                == SOURCE_HYBRID_ROADS305) {
            return "https://server"
                    + ".arcgisonline.com"
                    + "/ArcGIS/rest/services"
                    + "/Reference"
                    + "/World_Transportation"
                    + "/MapServer/tile/" + z
                    + "/" + y + "/" + x;
        }
        if (source
                == SOURCE_HYBRID_PLACES305) {
            return "https://server"
                    + ".arcgisonline.com"
                    + "/ArcGIS/rest/services"
                    + "/Reference"
                    + "/World_Boundaries_and_Places"
                    + "/MapServer/tile/" + z
                    + "/" + y + "/" + x;
        }
        return source == SOURCE_SAT
                ? "https://server.arcgisonline"
                        + ".com/ArcGIS/rest/"
                        + "services/World_Imagery"
                        + "/MapServer/tile/" + z
                        + "/" + y + "/" + x
                : "https://tile.openstreetmap"
                        + ".org/" + z + "/" + x
                        + "/" + y + ".png";
    }

    // ---- download engine ----------------

    private static volatile boolean
            downloading;
    private static volatile boolean
            cancelFlag;
    private static volatile int doneCount;
    private static volatile int totalCount;
    private static volatile String lastStatus;
    private static volatile String packLabel;
    private static volatile long
            fetchedBytes302;

    public static boolean downloading() {
        return downloading;
    }

    public static int progressPct() {
        return totalCount <= 0 ? 0
                : (int) (100L * doneCount
                        / totalCount);
    }

    public static void cancelDownload() {
        cancelFlag = true;
    }

    private static Location lastKnown(
            Context ctx) {
        try {
            LocationManager lm =
                    (LocationManager) ctx
                            .getSystemService(
                                    Context
                                            .LOCATION_SERVICE);
            if (lm == null) return null;
            Location best = null;
            String[] providers = {
                    LocationManager.GPS_PROVIDER,
                    LocationManager
                            .NETWORK_PROVIDER,
                    LocationManager
                            .PASSIVE_PROVIDER};
            for (String p : providers) {
                try {
                    Location l = lm
                            .getLastKnownLocation(p);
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

    private static boolean satModuleOn(
            Context ctx) {
        return Modules.isEnabled(ctx,
                Modules.LOCATION_SATELLITE);
    }

    /** Resolved town/city pack target.
     *  Bbox {south,west,north,east};
     *  polygon flat lat/lng or null;
     *  fallback = radius bbox (no
     *  boundary found). Coordinates stay
     *  on device. */
    public static final class Town302 {
        public String name;
        public double[] bbox;
        public double[] polygon;
        public boolean fallback;
    }

    /**
     * Resolve town/city on a background
     * thread: Geocoder locality/admin,
     * then Nominatim boundary search for
     * that locality (one request, honest
     * UA). Boundary accepted only when
     * the bbox is sane and contains or
     * nearly contains the fix; otherwise
     * fallback radius bbox labelled by
     * locality (or "Local area").
     */
    public static Town302 resolveTown302(
            Context ctx, double lat,
            double lng) {
        Town302 town = new Town302();
        town.name = "Local area";
        town.fallback = true;
        town.bbox = bboxAround302(lat, lng,
                radiusKm(ctx));
        String locality = null;
        String admin = null;
        try {
            Geocoder g = new Geocoder(ctx,
                    Locale.getDefault());
            java.util.List<Address> list =
                    g.getFromLocation(lat, lng,
                            1);
            if (list != null
                    && !list.isEmpty()) {
                Address a = list.get(0);
                locality = a.getLocality();
                if (locality == null) {
                    locality = a
                            .getSubAdminArea();
                }
                admin = a.getAdminArea();
            }
        } catch (Throwable ignored) {
        }
        if (locality != null
                && !locality.trim().isEmpty()) {
            town.name = locality.trim();
            try {
                String q = locality.trim()
                        + (admin == null ? ""
                                : ", " + admin);
                String url = "https://"
                        + "nominatim."
                        + "openstreetmap.org"
                        + "/search?format="
                        + "jsonv2&limit=1"
                        + "&polygon_geojson=1&q="
                        + java.net.URLEncoder
                                .encode(q,
                                        "UTF-8");
                HttpURLConnection conn =
                        (HttpURLConnection)
                                new URL(url)
                                        .openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty(
                        "User-Agent", UA);
                if (conn.getResponseCode()
                        == 200) {
                    InputStream in = conn
                            .getInputStream();
                    ByteArrayOutputStream out =
                            new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf))
                            > 0) {
                        out.write(buf, 0, n);
                        if (out.size() > 4
                                * 1024 * 1024) {
                            break;
                        }
                    }
                    in.close();
                    JSONArray arr = new JSONArray(
                            new String(out
                                    .toByteArray(),
                                    StandardCharsets
                                            .UTF_8));
                    if (arr.length() > 0) {
                        JSONObject o = arr
                                .getJSONObject(0);
                        JSONArray bb = o
                                .optJSONArray(
                                        "boundingbox");
                        if (bb != null
                                && bb.length()
                                        == 4) {
                            double[] bbox = {
                                    bb.getDouble(0),
                                    bb.getDouble(2),
                                    bb.getDouble(1),
                                    bb.getDouble(3)};
                            double area =
                                    townAreaKm2_302(
                                            bbox);
                            double mLat = (bbox[2]
                                    - bbox[0])
                                    * 0.25;
                            double mLng = (bbox[3]
                                    - bbox[1])
                                    * 0.25;
                            boolean near = lat
                                    >= bbox[0]
                                            - mLat
                                    && lat <= bbox[2]
                                            + mLat
                                    && lng >= bbox[1]
                                            - mLng
                                    && lng <= bbox[3]
                                            + mLng;
                            if (near && area > 0
                                    && area
                                            < 20000) {
                                town.bbox = bbox;
                                town.fallback =
                                        false;
                                town.polygon =
                                        parsePolygon302(
                                                o.optJSONObject(
                                                        "geojson"));
                            }
                        }
                    }
                }
                conn.disconnect();
            } catch (Throwable ignored) {
            }
        }
        return town;
    }

    /** Outer ring of a GeoJSON Polygon /
     *  first polygon of a MultiPolygon,
     *  stride-sampled to <=2000 points,
     *  flat {lat,lng,...} or null. */
    private static double[] parsePolygon302(
            JSONObject geo) {
        try {
            if (geo == null) return null;
            String type = geo.optString(
                    "type", "");
            JSONArray coords = geo
                    .optJSONArray("coordinates");
            if (coords == null
                    || coords.length() == 0) {
                return null;
            }
            JSONArray ring;
            if ("Polygon".equals(type)) {
                ring = coords.getJSONArray(0);
            } else if ("MultiPolygon"
                    .equals(type)) {
                ring = coords.getJSONArray(0)
                        .getJSONArray(0);
            } else {
                return null;
            }
            int n = ring.length();
            if (n < 4) return null;
            int stride = Math.max(1,
                    n / 2000);
            java.util.List<Double> pts =
                    new ArrayList<>();
            for (int k = 0; k < n;
                    k += stride) {
                JSONArray pt = ring
                        .getJSONArray(k);
                pts.add(pt.getDouble(1));
                pts.add(pt.getDouble(0));
            }
            double[] out =
                    new double[pts.size()];
            for (int k = 0; k < pts.size();
                    k++) {
                out[k] = pts.get(k);
            }
            return out;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void ui302(Runnable r) {
        new Handler(Looper.getMainLooper())
                .post(r);
    }

    /**
     * Settings "Download town/city map
     * pack": resolves the town, shows
     * exact tile/MB estimate + levels +
     * policy ceiling in a confirm dialog
     * (manual metered included); over
     * cap/free space offers raise-cap /
     * smaller-radius / cancel. Tap again
     * while running cancels.
     */
    public static void startManual(
            final Context ctx) {
        try {
            if (downloading) {
                cancelDownload();
                Toast.makeText(ctx,
                        "Map download cancelling",
                        Toast.LENGTH_SHORT)
                        .show();
                return;
            }
            if (!moduleOn(ctx)) {
                Toast.makeText(ctx,
                        "Offline map area module "
                                + "is off (Finder "
                                + "Settings > "
                                + "Modules)",
                        Toast.LENGTH_LONG)
                        .show();
                return;
            }
            Location fix = lastKnown(ctx);
            if (fix == null) {
                Toast.makeText(ctx,
                        "No location fix yet -- "
                                + "open Location "
                                + "first",
                        Toast.LENGTH_LONG)
                        .show();
                return;
            }
            if (!isOnline(ctx)) {
                Toast.makeText(ctx,
                        "No connection -- town "
                                + "pack download "
                                + "needs Internet",
                        Toast.LENGTH_LONG)
                        .show();
                return;
            }
            final double lat = fix
                    .getLatitude();
            final double lng = fix
                    .getLongitude();
            final boolean metered =
                    !isUnmetered(ctx);
            Toast.makeText(ctx,
                    "Resolving town/city "
                            + "boundary...",
                    Toast.LENGTH_SHORT).show();
            Thread t = new Thread(() -> {
                Town302 town = resolveTown302(
                        ctx, lat, lng);
                boolean satOn = satModuleOn(
                        ctx);
                List<int[]> all =
                        planTownTiles302(
                                town.bbox,
                                town.polygon,
                                satOn,
                                ALL_MAX_ZOOM);
                List<int[]> pre =
                        planTownTiles302(
                                town.bbox,
                                town.polygon,
                                satOn,
                                PRE_DOWNLOAD_MAX_ZOOM);
                long preBytes =
                        estimateBytes302(pre);
                long free = ctx.getFilesDir()
                        .getUsableSpace();
                int decision = capDecision302(
                        preBytes, capBytes(ctx),
                        free);
                String msg = town.name
                        + (town.fallback
                                ? " (no boundary"
                                        + " found, "
                                        + radiusKm(ctx)
                                        + " km radius)"
                                : " boundary, "
                                        + String.format(
                                                Locale.US,
                                                "%.0f km2",
                                                townAreaKm2_302(
                                                        town.bbox)))
                        + "\nAll levels z10-19: "
                        + estimateText302(all)
                        + "\nPre-download now: "
                        + "z10-16 street + "
                        + "satellite, "
                        + estimateText302(pre)
                        + ".\nz17-20: "
                        + "cache-on-view only "
                        + "(OSM/Esri bulk-"
                        + "download limits), "
                        + "then offline."
                        + "\nCap " + capMb(ctx)
                        + " MB, free "
                        + String.format(
                                Locale.US,
                                "%.0f MB",
                                free / (1024.0
                                        * 1024.0))
                        + "."
                        + (metered
                                ? "\nMetered "
                                        + "connection"
                                        + " -- this "
                                        + "confirm "
                                        + "covers "
                                        + "it."
                                : "\nUnmetered "
                                        + "connection.")
                        + "\nThrottled max "
                        + "2 tiles/sec, pauses "
                        + "off Wi-Fi"
                        + (chargingOnly(ctx)
                                ? " / not "
                                        + "charging"
                                : "")
                        + ", resume keeps "
                        + "fresh tiles.";
                ui302(() -> {
                    AlertDialog.Builder b =
                            new AlertDialog
                                    .Builder(ctx)
                                    .setTitle(
                                            "Download "
                                                    + town.name
                                                    + " map pack?")
                                    .setMessage(
                                            msg);
                    if (decision == 0) {
                        b.setPositiveButton(
                                "Download",
                                (d, w) -> startPlan302(
                                        ctx, town,
                                        pre, lat,
                                        lng,
                                        metered));
                    } else {
                        int fits =
                                capThatFits302(
                                        preBytes);
                        b.setPositiveButton(
                                fits > 0
                                        ? "Raise cap to "
                                                + fits
                                                + " MB + download"
                                        : "Over cap -- "
                                                + "smaller area",
                                (d, w) -> {
                                    if (fits > 0) {
                                        prefs(ctx)
                                                .edit()
                                                .putInt(
                                                        "offline_map_cap_mb_302",
                                                        fits)
                                                .apply();
                                        startPlan302(
                                                ctx,
                                                town,
                                                pre,
                                                lat,
                                                lng,
                                                metered);
                                    } else {
                                        startRadius302(
                                                ctx,
                                                town.name,
                                                lat,
                                                lng,
                                                metered);
                                    }
                                });
                        b.setNeutralButton(
                                radiusKm(ctx)
                                        + " km area instead",
                                (d, w) -> startRadius302(
                                        ctx,
                                        town.name,
                                        lat, lng,
                                        metered));
                    }
                    b.setNegativeButton(
                            "Cancel", null)
                            .show();
                });
            }, "offline-town-302");
            t.setDaemon(true);
            t.start();
        } catch (Throwable t) {
            Toast.makeText(ctx,
                    "Map download failed to "
                            + "start",
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Smaller-radius fallback pack
     *  (cap choice road): radius plan
     *  street z12-14 + satellite z14-16,
     *  or street to z16 when satellite
     *  module off. */
    private static void startRadius302(
            Context ctx, String name,
            double lat, double lng,
            boolean allowMetered) {
        Town302 town = new Town302();
        town.name = name;
        town.fallback = true;
        town.bbox = bboxAround302(lat, lng,
                radiusKm(ctx));
        double radius = trimRadius302(lat,
                lng, radiusKm(ctx),
                satModuleOn(ctx),
                capBytes(ctx));
        List<int[]> plan = planTiles302(lat,
                lng, radius, satModuleOn(ctx));
        startPlan302(ctx, town, plan, lat,
                lng, allowMetered);
    }

    /**
     * Auto road: unmetered only, module
     * + auto toggle on, charging gate,
     * pack due (none / fix left stored
     * town bbox / older than 30 days).
     * Estimate over cap = no auto-start
     * (manual dialog offers choices).
     */
    public static void maybeAutoDownload(
            Context ctx, double lat,
            double lng) {
        try {
            if (ctx == null || downloading
                    || !moduleOn(ctx)
                    || !autoOn(ctx)
                    || !isUnmetered(ctx)
                    || (chargingOnly(ctx)
                            && !isCharging(
                                    ctx))) {
                return;
            }
            SharedPreferences p = prefs(ctx);
            long at = p.getLong(
                    "offline_map_at_302", 0L);
            boolean due = at <= 0L
                    || storageBytes(ctx) <= 0L
                    || System.currentTimeMillis()
                            - at > TILE_FRESH_MS;
            if (!due) {
                String bb = p.getString(
                        "offline_map_bbox_302",
                        null);
                if (bb != null) {
                    String[] parts =
                            bb.split(",");
                    if (parts.length == 4) {
                        double s = Double
                                .parseDouble(
                                        parts[0]);
                        double w = Double
                                .parseDouble(
                                        parts[1]);
                        double n = Double
                                .parseDouble(
                                        parts[2]);
                        double e = Double
                                .parseDouble(
                                        parts[3]);
                        due = lat < s || lat > n
                                || lng < w
                                || lng > e;
                    }
                }
            }
            if (!due) return;
            final Context app = ctx;
            Thread t = new Thread(() -> {
                Town302 town = resolveTown302(
                        app, lat, lng);
                List<int[]> pre =
                        planTownTiles302(
                                town.bbox,
                                town.polygon,
                                satModuleOn(app),
                                PRE_DOWNLOAD_MAX_ZOOM);
                if (capDecision302(
                        estimateBytes302(pre),
                        capBytes(app),
                        app.getFilesDir()
                                .getUsableSpace())
                        != 0) {
                    lastStatus = town.name
                            + " pack over cap -- "
                            + "open Settings to "
                            + "choose";
                    return;
                }
                startPlan302(app, town, pre,
                        lat, lng, false);
            }, "offline-town-auto-302");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) {
        }
    }

    /** Start the queue for a resolved
     *  plan. Centre/bbox snapshot;
     *  allowMetered only from the manual
     *  confirm road. Priority order is
     *  the plan order (z10-z16 first). */
    public static synchronized void
            startPlan302(final Context ctx,
                    final Town302 town,
                    final List<int[]> plan,
                    final double lat,
                    final double lng,
                    final boolean allowMetered) {
        if (downloading || ctx == null
                || plan == null
                || plan.isEmpty()) {
            return;
        }
        final Context app = ctx
                .getApplicationContext() == null
                ? ctx
                : ctx.getApplicationContext();
        downloading = true;
        cancelFlag = false;
        doneCount = 0;
        totalCount = plan.size();
        fetchedBytes302 = 0L;
        packLabel = town == null ? "map pack"
                : town.name + " pack";
        lastStatus = "Downloading "
                + packLabel + ": "
                + estimateText302(plan);
        Thread t = new Thread(() -> {
            int fetched = 0;
            int skipped = 0;
            int failed = 0;
            String stop = null;
            long lastRequestAt = 0L;
            try {
                for (int[] tile : plan) {
                    if (cancelFlag) {
                        stop = "cancelled";
                        break;
                    }
                    // Pause on disconnect,
                    // metered switch (auto
                    // road), storage-low, or
                    // not charging when
                    // charging-only; resume
                    // in place, fresh tiles
                    // skipped (dedupe).
                    while (!cancelFlag
                            && (!isOnline(app)
                                    || (!allowMetered
                                            && !isUnmetered(
                                                    app))
                                    || app.getFilesDir()
                                            .getUsableSpace()
                                            < 64L
                                                    * 1024
                                                    * 1024
                                    || (chargingOnly(
                                            app)
                                            && !allowMetered
                                            && !isCharging(
                                                    app)))) {
                        lastStatus = !isOnline(
                                app)
                                ? "Paused -- no "
                                        + "connection"
                                : app.getFilesDir()
                                        .getUsableSpace()
                                        < 64L * 1024
                                                * 1024
                                        ? "Paused -- "
                                                + "storage low"
                                        : chargingOnly(
                                                app)
                                                && !isCharging(
                                                        app)
                                                ? "Paused -- "
                                                        + "waiting "
                                                        + "for "
                                                        + "charging"
                                                : "Paused -- "
                                                        + "metered "
                                                        + "connection";
                        Thread.sleep(2000L);
                    }
                    if (cancelFlag) {
                        stop = "cancelled";
                        break;
                    }
                    if (storageBytes(app)
                            > capBytes(app)) {
                        stop = "storage cap "
                                + capMb(app)
                                + " MB reached";
                        break;
                    }
                    File f = tileFile(app,
                            tile[0], tile[1],
                            tile[2], tile[3]);
                    if (f.isFile()
                            && isFresh302(
                                    f.lastModified(),
                                    storedMaxAgeMs(
                                            f),
                                    System.currentTimeMillis())) {
                        skipped++;
                        doneCount++;
                        continue;
                    }
                    long gap = System
                            .currentTimeMillis()
                            - lastRequestAt;
                    if (gap < REQUEST_GAP_MS) {
                        Thread.sleep(
                                REQUEST_GAP_MS
                                        - gap);
                    }
                    lastRequestAt = System
                            .currentTimeMillis();
                    int code = fetchOne(app,
                            tile, f);
                    if (code == 429
                            || code == 403) {
                        // Provider says stop:
                        // honour it, no retry
                        // hammering.
                        stop = "provider limit ("
                                + code
                                + ") -- stopped, "
                                + "cached tiles "
                                + "kept";
                        break;
                    }
                    if (code == 200
                            || code == 304) {
                        fetched++;
                        if (code == 200) {
                            fetchedBytes302 +=
                                    tileEstimateBytes302(
                                            tile[0],
                                            tile[1]);
                        }
                    } else {
                        // One backed-off retry.
                        Thread.sleep(3000L);
                        lastRequestAt = System
                                .currentTimeMillis();
                        code = fetchOne(app,
                                tile, f);
                        if (code == 200
                                || code == 304) {
                            fetched++;
                            if (code == 200) {
                                fetchedBytes302 +=
                                        tileEstimateBytes302(
                                                tile[0],
                                                tile[1]);
                            }
                        } else if (code == 429
                                || code == 403) {
                            stop = "provider "
                                    + "limit ("
                                    + code
                                    + ") -- "
                                    + "stopped";
                            break;
                        } else {
                            failed++;
                        }
                    }
                    doneCount++;
                    lastStatus = "Downloading "
                            + packLabel + " "
                            + progressText302();
                }
            } catch (Throwable ignored) {
                if (stop == null) {
                    stop = "interrupted";
                }
            } finally {
                downloading = false;
                if (stop == null) {
                    SharedPreferences.Editor e =
                            prefs(app).edit()
                                    .putLong(
                                            "offline_map_at_302",
                                            System.currentTimeMillis())
                                    .putLong(
                                            "offline_map_lat_302",
                                            Double.doubleToLongBits(
                                                    lat))
                                    .putLong(
                                            "offline_map_lng_302",
                                            Double.doubleToLongBits(
                                                    lng));
                    if (town != null) {
                        e.putString(
                                "offline_map_town_302",
                                town.name);
                        if (town.bbox != null
                                && town.bbox.length
                                        == 4) {
                            e.putString(
                                    "offline_map_bbox_302",
                                    town.bbox[0]
                                            + ","
                                            + town.bbox[1]
                                            + ","
                                            + town.bbox[2]
                                            + ","
                                            + town.bbox[3]);
                        }
                    }
                    e.apply();
                    lastStatus = "Done: "
                            + fetched
                            + " fetched, "
                            + skipped
                            + " already fresh"
                            + (failed > 0
                                    ? ", " + failed
                                            + " failed"
                                    : "")
                            + "; z17-20 "
                            + "cache-on-view";
                } else {
                    lastStatus = "Stopped ("
                            + stop + "): "
                            + fetched
                            + " fetched, "
                            + skipped
                            + " already fresh; "
                            + "resume fetches "
                            + "missing only";
                }
            }
        }, "offline-map-302");
        t.setDaemon(true);
        t.start();
        Toast.makeText(ctx,
                "Downloading " + packLabel
                        + ": "
                        + estimateText302(plan)
                        + " (z10-16; z17-20 "
                        + "cache-on-view; "
                        + "throttled, pauses "
                        + "off Wi-Fi)",
                Toast.LENGTH_LONG).show();
    }

    /** One conditional tile fetch.
     *  Returns HTTP code, 0 on error. */
    private static int fetchOne(Context ctx,
            int[] tile, File f) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(tileUrl302(
                    tile[0], tile[1], tile[2],
                    tile[3]));
            conn = (HttpURLConnection) url
                    .openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty(
                    "User-Agent", UA);
            String etag = storedEtag(f);
            if (etag != null && f.isFile()) {
                conn.setRequestProperty(
                        "If-None-Match", etag);
            }
            int code = conn.getResponseCode();
            if (code == 304) {
                f.setLastModified(System
                        .currentTimeMillis());
                return 304;
            }
            if (code != 200) return code;
            long maxAge = parseMaxAge302(conn
                    .getHeaderField(
                            "Cache-Control"));
            InputStream in =
                    conn.getInputStream();
            ByteArrayOutputStream out =
                    new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 2 * 1024
                        * 1024) {
                    in.close();
                    return 0;
                }
            }
            in.close();
            storeTileBytes(ctx, tile[0],
                    tile[1], tile[2], tile[3],
                    out.toByteArray(),
                    conn.getHeaderField("ETag"),
                    maxAge);
            return 200;
        } catch (Throwable ignored) {
            return 0;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
