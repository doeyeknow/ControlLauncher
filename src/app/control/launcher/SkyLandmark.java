/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import java.lang.reflect.Array;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bouncycastle.asn1.eac.CertificateBody;

public final class SkyLandmark {
    private static final Object[][] BIOMES;
    private static final long CACHE_MAX_MS = 86400000;
    private static final Object[][] CATALOG;
    private static final int K_ADOBE = 1;
    private static final int K_ARCH = 7;
    private static final int K_BAYOU = 20;
    private static final int K_ARCHES = 21;
    public static final String MARKER_371 =
            "themes-detailed-distinct-3.371";
    private static final int K_CANYON = 18;
    private static final int K_FOREST = 16;
    private static final int K_GEYSER = 13;
    private static final int K_GOLDEN = 10;
    private static final int K_GORGE = 2;
    private static final int K_HALFDOME = 14;
    private static final int K_LIGHTHOUSE = 5;
    private static final int K_MESA = 3;
    private static final int K_MONUMENT = 8;
    private static final int K_NEEDLE = 9;
    private static final int K_PALM = 11;
    private static final int K_PEAKS = 15;
    private static final int K_PLAINS = 17;
    private static final int K_SAGUARO = 4;
    private static final int K_SKYLINE = 6;
    private static final int K_STATUE = 19;
    private static final int K_VOLCANO = 12;
    private static final double MOVED_KM = 20.0d;
    private static final String PREFS = "sky_landmark";
    private static final AtomicBoolean resolving;

    private SkyLandmark() {
    }

    static {
        Double dValueOf = Double.valueOf(36.44d);
        Double dValueOf2 = Double.valueOf(-105.54d);
        Double dValueOf3 = Double.valueOf(45.0d);
        Object[] objArr = {"taos_pueblo", "Taos Pueblo adobe", 1, dValueOf, dValueOf2, dValueOf3};
        Object[] objArr2 = {"rio_grande_gorge", "Rio Grande Gorge Bridge", 2, Double.valueOf(36.48d), Double.valueOf(-105.73d), Double.valueOf(28.0d)};
        Object[] objArr3 = {"santa_fe", "Santa Fe adobe & Sangre de Cristo", 1, Double.valueOf(35.69d), Double.valueOf(-105.94d), dValueOf3};
        Double dValueOf4 = Double.valueOf(35.08d);
        Double dValueOf5 = Double.valueOf(-106.65d);
        Double dValueOf6 = Double.valueOf(55.0d);
        Double dValueOf7 = Double.valueOf(36.98d);
        Double dValueOf8 = Double.valueOf(-110.11d);
        Double dValueOf9 = Double.valueOf(90.0d);
        Object[] objArr4 = {"monument_valley", "Monument Valley mesas", 3, dValueOf7, dValueOf8, dValueOf9};
        Double dValueOf10 = Double.valueOf(36.1d);
        Double dValueOf11 = Double.valueOf(-112.11d);
        Double dValueOf12 = Double.valueOf(110.0d);
        Object[] objArr5 = {"grand_canyon", "Grand Canyon", 18, dValueOf10, dValueOf11, dValueOf12};
        Object[] objArr6 = {"sedona", "Sedona red rocks", 3, Double.valueOf(34.98d), Double.valueOf(-111.79d), dValueOf6};
        Double dValueOf13 = Double.valueOf(33.45d);
        Double dValueOf14 = Double.valueOf(-112.07d);
        Double dValueOf15 = Double.valueOf(70.0d);
        Object[] objArr7 = {"phoenix", "Phoenix Sonoran saguaros", 4, dValueOf13, dValueOf14, dValueOf15};
        Double dValueOf16 = Double.valueOf(32.22d);
        Double dValueOf17 = Double.valueOf(-110.97d);
        Double dValueOf18 = Double.valueOf(60.0d);
        Object[] objArr8 = {"tucson", "Tucson Sonoran saguaros", 4, dValueOf16, dValueOf17, dValueOf18};
        Object[] objArr9 = {"las_vegas", "Las Vegas skyline", 6, Double.valueOf(36.17d), Double.valueOf(-115.14d), dValueOf6};
        Object[] objArr10 = {"denver", "Denver & the Front Range", 15, Double.valueOf(39.74d), Double.valueOf(-104.99d), dValueOf18};
        Object[] objArr11 = {"salt_lake", "Wasatch peaks", 15, Double.valueOf(40.76d), Double.valueOf(-111.89d), dValueOf18};
        Object[] objArr12 = {"yellowstone", "Yellowstone geyser", 13, Double.valueOf(44.46d), Double.valueOf(-110.83d), Double.valueOf(120.0d)};
        Object[] objArr13 = {"yosemite", "Yosemite Half Dome", 14, Double.valueOf(37.75d), Double.valueOf(-119.59d), dValueOf9};
        Object[] objArr14 = {"zion", "Zion cliffs", 18, Double.valueOf(37.3d), Double.valueOf(-113.03d), dValueOf15};
        Object[] objArr15 = {"arches", "Delicate Arch — Arches desert", 21, Double.valueOf(38.72d), Double.valueOf(-109.59d), Double.valueOf(80.0d)};
        Object[] objArr16 = {"san_francisco", "Golden Gate Bridge", 10, Double.valueOf(37.82d), Double.valueOf(-122.48d), dValueOf6};
        Object[] objArr17 = {"seattle", "Seattle Space Needle", 9, Double.valueOf(47.62d), Double.valueOf(-122.35d), dValueOf6};
        Object[] objArr18 = {"portland", "Cascade peaks & pines", 15, Double.valueOf(45.52d), Double.valueOf(-122.68d), dValueOf18};
        Object[] objArr19 = {"los_angeles", "Los Angeles palms & skyline", 11, Double.valueOf(34.05d), Double.valueOf(-118.24d), dValueOf18};
        Double dValueOf19 = Double.valueOf(32.72d);
        Double dValueOf20 = Double.valueOf(-117.16d);
        Double dValueOf21 = Double.valueOf(50.0d);
        CATALOG = new Object[][]{objArr, objArr2, objArr3, new Object[]{"albuquerque", "Sandia Mountains", 15, dValueOf4, dValueOf5, dValueOf6}, objArr4, objArr5, objArr6, objArr7, objArr8, objArr9, objArr10, objArr11, objArr12, objArr13, objArr14, objArr15, objArr16, objArr17, objArr18, objArr19, new Object[]{"san_diego", "San Diego coast palms", 11, dValueOf19, dValueOf20, dValueOf21}, new Object[]{"honolulu", "Hawai'i palms & volcano", 12, Double.valueOf(21.31d), Double.valueOf(-157.86d), dValueOf9}, new Object[]{"anchorage", "Denali & Alaska peaks", 15, Double.valueOf(61.22d), Double.valueOf(-149.9d), Double.valueOf(160.0d)}, new Object[]{"new_york", "Statue of Liberty", 19, Double.valueOf(40.69d), Double.valueOf(-74.04d), dValueOf6}, new Object[]{"washington_dc", "Washington Monument", 8, Double.valueOf(38.89d), Double.valueOf(-77.04d), dValueOf21}, new Object[]{"chicago", "Chicago skyline", 6, Double.valueOf(41.88d), Double.valueOf(-87.63d), dValueOf6}, new Object[]{"st_louis", "Gateway Arch", 7, Double.valueOf(38.62d), Double.valueOf(-90.18d), dValueOf6}, new Object[]{"nashville", "Nashville skyline", 6, Double.valueOf(36.16d), Double.valueOf(-86.78d), dValueOf21}, new Object[]{"new_orleans", "Bayou oaks", 20, Double.valueOf(29.95d), Double.valueOf(-90.07d), dValueOf18}, new Object[]{"miami", "Miami palms & skyline", 11, Double.valueOf(25.76d), Double.valueOf(-80.19d), dValueOf6}, new Object[]{"austin", "Austin skyline", 6, Double.valueOf(30.27d), Double.valueOf(-97.74d), dValueOf21}, new Object[]{"dallas", "Dallas skyline", 6, Double.valueOf(32.78d), Double.valueOf(-96.8d), dValueOf6}, new Object[]{"houston", "Houston skyline", 6, Double.valueOf(29.76d), Double.valueOf(-95.37d), dValueOf6}, new Object[]{"atlanta", "Atlanta skyline & pines", 6, Double.valueOf(33.75d), Double.valueOf(-84.39d), dValueOf6}, new Object[]{"boston", "Boston harbor skyline", 6, Double.valueOf(42.36d), Double.valueOf(-71.06d), dValueOf21}, new Object[]{"maine_coast", "Maine lighthouse", 5, Double.valueOf(43.66d), Double.valueOf(-70.2d), dValueOf9}, new Object[]{"outer_banks", "Outer Banks lighthouse", 5, Double.valueOf(35.25d), Double.valueOf(-75.53d), Double.valueOf(80.0d)}, new Object[]{"great_lakes", "Great Lakes lighthouse", 5, Double.valueOf(44.76d), Double.valueOf(-85.62d), dValueOf12}, new Object[]{"key_west", "Keys palms", 11, Double.valueOf(24.56d), Double.valueOf(-81.78d), dValueOf15}};
        BIOMES = new Object[][]{new Object[]{"biome_desert", "Desert mesa & saguaro", 4}, new Object[]{"biome_coast", "Coastal lighthouse", 5}, new Object[]{"biome_city", "City skyline", 6}, new Object[]{"biome_forest", "Forest", 16}, new Object[]{"biome_plains", "Plains barn & windmill", 17}, new Object[]{"biome_mountains", "Mountain peaks", 15}, new Object[]{"biome_palms", "Palm coast", 11}, new Object[]{"biome_adobe", "Adobe village", 1}, new Object[]{"biome_arches", "Arches desert", 21}, new Object[]{"biome_gorge", "Gorge bridge & river", 2}};
        resolving = new AtomicBoolean(false);
    }

    public static String[][] options() {
        return options(null);
    }

    public static String[][] options(
            Context context) {
        java.util.Set<String> known371 =
                new java.util.HashSet<>();
        known371.add("auto");
        for (Object[] o : BIOMES) {
            known371.add((String) o[0]);
        }
        for (Object[] o : CATALOG) {
            known371.add((String) o[0]);
        }
        java.util.List<ThemePack371.Entry>
                extra371 = context == null
                ? java.util.Collections.emptyList()
                : ThemePack371.extraEntries(
                        context, known371);
        String[][] strArr = (String[][]) Array.newInstance((Class<?>) String.class, BIOMES.length + 1 + CATALOG.length + extra371.size(), 2);
        strArr[0] = new String[]{"auto", "Auto — wherever I am"};
        Object[][] objArr = BIOMES;
        int length = objArr.length;
        int i = 1;
        int i2 = 0;
        while (i2 < length) {
            Object[] objArr2 = objArr[i2];
            strArr[i] = new String[]{(String) objArr2[0], (String) objArr2[1]};
            i2++;
            i++;
        }
        Object[][] objArr3 = CATALOG;
        int length2 = objArr3.length;
        int i3 = 0;
        while (i3 < length2) {
            Object[] objArr4 = objArr3[i3];
            strArr[i] = new String[]{(String) objArr4[0], (String) objArr4[1]};
            i3++;
            i++;
        }
        for (ThemePack371.Entry e371 : extra371) {
            strArr[i] = new String[]{e371.id,
                    e371.label};
            i++;
        }
        return strArr;
    }

    public static String labelFor(String str) {
        if (str == null) {
            return "";
        }
        for (Object[] objArr : BIOMES) {
            if (str.equals(objArr[0])) {
                return (String) objArr[1];
            }
        }
        for (Object[] objArr2 : CATALOG) {
            if (str.equals(objArr2[0])) {
                return (String) objArr2[1];
            }
        }
        ThemePack371.Entry e371 =
                ThemePack371.entry(
                        lastContext371, str);
        return e371 == null ? "" : e371.label;
    }

    private static volatile Context
            lastContext371;

    public static final String MARKER_375 =
            "themes-animated-whole-scene-3.375";

    public static final String MARKER_376 =
            "taos-scene-revert-pre375-3.376";

    public static int kindFor375(String str) {
        return kindFor(str);
    }

    private static int kindFor(String str) {
        if (str == null) {
            return 0;
        }
        for (Object[] objArr : BIOMES) {
            if (str.equals(objArr[0])) {
                return ((Integer) objArr[2]).intValue();
            }
        }
        for (Object[] objArr2 : CATALOG) {
            if (str.equals(objArr2[0])) {
                return ((Integer) objArr2[2]).intValue();
            }
        }
        ThemePack371.Entry e371 =
                ThemePack371.entry(
                        lastContext371, str);
        return e371 == null ? 0 : e371.kind;
    }

    public static String currentId(Context context) {
        if (context != null) {
            lastContext371 =
                    context.getApplicationContext();
        }
        if (context == null || !Backgrounds.landmarkEnabled(context)) {
            return null;
        }
        String strLandmarkOverride = Backgrounds.landmarkOverride(context);
        if ("auto".equals(strLandmarkOverride)) {
            String string = context.getSharedPreferences(PREFS, 0).getString("id", null);
            if (kindFor(string) != 0) {
                return string;
            }
            return null;
        }
        if (kindFor(strLandmarkOverride) != 0) {
            return strLandmarkOverride;
        }
        return null;
    }

    public static String placeLabel(Context context) {
        return context == null ? "" : context.getSharedPreferences(PREFS, 0).getString("place", "");
    }

    public static String describe(Context context) {
        if (!Backgrounds.landmarkEnabled(context)) {
            return "Location landmark is off.";
        }
        String strLandmarkOverride = Backgrounds.landmarkOverride(context);
        if (!"auto".equals(strLandmarkOverride)) {
            return "Landmark: " + labelFor(strLandmarkOverride) + " (picked by hand in Themes).";
        }
        String strCurrentId = currentId(context);
        if (strCurrentId != null) {
            String strPlaceLabel = placeLabel(context);
            return "Landmark: " + labelFor(strCurrentId) + (strPlaceLabel.isEmpty() ? "" : " — detected near " + strPlaceLabel) + ". Coarse location only, checked once per unlock, no history kept.";
        }
        if (!locationGranted(context)) {
            return "Landmark: none yet — Control does not have location permission, and the sky never asks for it. Grant location for another feature (or pick a landmark by hand in Themes) and it will appear.";
        }
        return "Landmark: none detected yet — waiting for a recent coarse location fix at unlock.";
    }

    public static void pollOnUnlock(Context context, final Runnable runnable) {
        Location locationLastKnown;
        if (context != null) {
            lastContext371 =
                    context.getApplicationContext();
            ThemePack371.maybeFetch(context);
        }
        if (context == null || !Backgrounds.landmarkEnabled(context) || !"auto".equals(Backgrounds.landmarkOverride(context)) || (locationLastKnown = lastKnown(context)) == null) {
            return;
        }
        final double latitude = locationLastKnown.getLatitude();
        final double longitude = locationLastKnown.getLongitude();
        SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
        long j = sharedPreferences.getLong("at", 0L);
        double d = sharedPreferences.getFloat("lat1", 999.0f);
        if (!(j > 0 && System.currentTimeMillis() - j < 86400000 && d < 900.0d && distanceKm(latitude, longitude, d, (double) sharedPreferences.getFloat("lon1", 999.0f)) < MOVED_KM) && resolving.compareAndSet(false, true)) {
            final Context applicationContext = context.getApplicationContext();
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.SkyLandmark$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SkyLandmark.lambda$pollOnUnlock$0(applicationContext, latitude, longitude, runnable);
                }
            }, "sky-landmark");
            thread.setDaemon(true);
            thread.start();
        }
    }

    static /* synthetic */ void lambda$pollOnUnlock$0(Context context, double d, double d2, Runnable runnable) {
        try {
            resolve(context, d, d2);
            if (runnable != null) {
                runnable.run();
            }
        } catch (Throwable th) {
        }
        resolving.set(false);
    }

    private static void resolve(Context context, double d, double d2) {
        String strNearestLandmark = nearestLandmark(d, d2);
        String strReverseGeocode = reverseGeocode(context, d, d2);
        if (strNearestLandmark == null) {
            strNearestLandmark = biomeFor(d, d2, strReverseGeocode);
        }
        context.getSharedPreferences(PREFS, 0).edit().putString("id", strNearestLandmark).putString("place", strReverseGeocode).putFloat("lat1", (float) (Math.round(d * 10.0d) / 10.0d)).putFloat("lon1", (float) (Math.round(d2 * 10.0d) / 10.0d)).putLong("at", System.currentTimeMillis()).apply();
    }

    static String nearestLandmark(double d, double d2) {
        String str = null;
        double d3 = Double.MAX_VALUE;
        for (Object[] objArr : CATALOG) {
            double dDistanceKm = distanceKm(d, d2, ((Double) objArr[3]).doubleValue(), ((Double) objArr[4]).doubleValue());
            if (dDistanceKm <= ((Double) objArr[5]).doubleValue() && dDistanceKm < d3) {
                str = (String) objArr[0];
                d3 = dDistanceKm;
            }
        }
        return str;
    }

    static String biomeFor(double d, double d2, String str) {
        if (d < 27.0d && d2 > -125.0d && d2 < -66.0d) {
            return "biome_palms";
        }
        if (d2 >= -125.0d && d2 <= -114.0d && d >= 31.0d && d <= 42.0d) {
            return "biome_desert";
        }
        if (d2 >= -114.0d && d2 <= -103.0d && d >= 31.0d && d <= 42.0d) {
            return "biome_desert";
        }
        if (d2 >= -125.0d && d2 <= -122.0d && d >= 42.0d) {
            return "biome_forest";
        }
        if (d2 <= -122.0d && d >= 32.0d && d <= 42.0d) {
            return "biome_coast";
        }
        if (d2 >= -82.0d && d >= 25.0d && d <= 47.0d) {
            return "biome_coast";
        }
        if (d2 >= -105.0d && d2 <= -94.0d && d >= 35.0d && d <= 49.0d) {
            return "biome_plains";
        }
        if (d2 < -117.0d || d2 > -104.0d || d < 42.0d) {
            return (d2 < -94.0d || d2 > -82.0d || d >= 35.0d) ? "biome_forest" : "biome_forest";
        }
        return "biome_mountains";
    }

    private static String reverseGeocode(Context context, double d, double d2) {
        try {
            if (!Geocoder.isPresent()) {
                return "";
            }
            List<Address> fromLocation = new Geocoder(context, Locale.US).getFromLocation(Math.round(d * 100.0d) / 100.0d, Math.round(d2 * 100.0d) / 100.0d, 1);
            if (fromLocation != null && !fromLocation.isEmpty()) {
                Address address = fromLocation.get(0);
                String locality = address.getLocality();
                if (locality == null) {
                    locality = address.getSubAdminArea();
                }
                String adminArea = address.getAdminArea();
                if (locality != null && adminArea != null) {
                    return locality + ", " + adminArea;
                }
                if (locality != null) {
                    return locality;
                }
                return adminArea == null ? "" : adminArea;
            }
            return "";
        } catch (Throwable th) {
            return "";
        }
    }

    private static boolean locationGranted(Context context) {
        try {
            return context.checkSelfPermission("android.permission.ACCESS_COARSE_LOCATION") == 0 || context.checkSelfPermission("android.permission.ACCESS_FINE_LOCATION") == 0;
        } catch (Throwable th) {
            return false;
        }
    }

    private static Location lastKnown(Context context) {
        if (!locationGranted(context)) {
            return null;
        }
        try {
            LocationManager locationManager = (LocationManager) context.getSystemService("location");
            if (locationManager == null) {
                return null;
            }
            Iterator<String> it = locationManager.getProviders(true).iterator();
            Location location = null;
            while (it.hasNext()) {
                Location lastKnownLocation = locationManager.getLastKnownLocation(it.next());
                if (lastKnownLocation != null && (location == null || lastKnownLocation.getTime() > location.getTime())) {
                    location = lastKnownLocation;
                }
            }
            return location;
        } catch (Throwable th) {
            return null;
        }
    }

    static double distanceKm(double d, double d2, double d3, double d4) {
        double radians = Math.toRadians(d3 - d);
        double d5 = radians / 2.0d;
        double radians2 = Math.toRadians(d4 - d2) / 2.0d;
        double dSin = (Math.sin(d5) * Math.sin(d5)) + (Math.cos(Math.toRadians(d)) * Math.cos(Math.toRadians(d3)) * Math.sin(radians2) * Math.sin(radians2));
        return Math.atan2(Math.sqrt(dSin), Math.sqrt(1.0d - dSin)) * 12742.0d;
    }

    public static void draw(Canvas canvas, int i, int i2, float f, float f2, int i3, float f3, String str, float f4) {
        int iKindFor = kindFor(str);
        if (iKindFor == 0 || i <= 0 || i2 <= 0) {
            return;
        }
        float fMax = Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, f4));
        if (fMax <= SkyCycle.ICE_SOLID_C) {
        }
        Paint paint = new Paint(1);
        float f5 = 0.7f * i;
        float f6 = i2;
        float f7 = ((1.0f - fMax) * f6 * 0.03f) + f + (0.004f * f6);
        float f8 = f6 / 100.0f;
        int iShade = shade(-7704747, f2);
        int iShade2 = shade(-14011320, f2);
        int iShade3 = shade(-4958931, f2);
        int iShade4 = shade(SkyCycle.canopyColor(i3), f2);
        int iShade5 = shade(-14793168, f2);
        paint.setColor(-15722464);
        paint.setAlpha(Math.round(70.0f * fMax));
        paint.setStyle(Paint.Style.FILL);
        float f9 = 15.0f * f8;
        canvas.drawOval(f5 - f9, f7 - (0.5f * f8), f5 + f9, f7 + (1.1f * f8), paint);
        paint.setAlpha(Math.round(fMax * 255.0f));
        switch (iKindFor) {
            case 1:
                drawAdobe(canvas, paint, f5, f7, f8, iShade, iShade2, f2);
                break;
            case 2:
                drawGorge(canvas, paint, f5, f7, f8, iShade2, iShade3, f2);
                break;
            case 3:
                drawMesa(canvas, paint, f5, f7, f8, iShade3, iShade, f2);
                break;
            case 4:
                drawSaguaro(canvas, paint, f5, f7, f8, iShade5, iShade3, f2);
                break;
            case 5:
                drawLighthouse(canvas, paint, f5, f7, f8, iShade, iShade3, f2);
                break;
            case 6:
                drawSkyline(canvas, paint, f5, f7, f8, iShade2, f2);
                break;
            case 7:
                drawArch(canvas, paint, f5, f7, f8, iShade, f2);
                break;
            case 8:
                drawMonument(canvas, paint, f5, f7, f8, iShade, f2);
                break;
            case 9:
                drawNeedle(canvas, paint, f5, f7, f8, iShade2, f2);
                break;
            case 10:
                drawGolden(canvas, paint, f5, f7, f8, iShade3, f2);
                break;
            case 11:
                drawPalms(canvas, paint, f5, f7, f8, iShade5, iShade4, f2);
                break;
            case 12:
                drawVolcano(canvas, paint, f5, f7, f8, iShade2, iShade3, f2);
                break;
            case 13:
                drawGeyser(canvas, paint, f5, f7, f8, iShade, iShade5, f2);
                break;
            case 14:
                drawHalfDome(canvas, paint, f5, f7, f8, iShade, iShade5, f2);
                break;
            case 15:
                drawPeaks(canvas, paint, f5, f7, f8, iShade2, f3, f2);
                break;
            case 16:
                drawForest(canvas, paint, f5, f7, f8, iShade5, iShade4, f2);
                break;
            case 17:
                drawPlains(canvas, paint, f5, f7, f8, iShade3, iShade, f2);
                break;
            case 18:
                drawCanyon(canvas, paint, f5, f7, f8, iShade3, iShade, f2);
                break;
            case 19:
                drawStatue(canvas, paint, f5, f7, f8, shade(-11629958, f2), f2);
                break;
            case 20:
                drawBayou(canvas, paint, f5, f7, f8, iShade5, iShade4, f2);
                break;
            case 21:
                drawArches371(canvas, paint, f5, f7, f8, iShade3, iShade, f2);
                break;
        }
        drawDetail371(canvas, paint, f5, f7, f8,
                iKindFor, str, f2);
    }


    // ---- 3.371 detailed distinct themes ----
    // Every Themes entry gets its own detail
    // layer over its kind drawing: seeded
    // foreground (birds/rocks/tufts), plus
    // id-specific landmarks, Palm beach +
    // ocean waves, Gorge flowing river (not
    // lake), Arches desert, city road with
    // traffic + lights in the foreground.
    private static int seed371(String str) {
        int h = str == null ? 7 : str.hashCode();
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    private static float rnd371(int seed, int i) {
        long j = (seed * 2654435761L)
                + (i * 40503L);
        return ((j >>> 20) % 1000) / 1000f;
    }

    private static void drawArches371(Canvas c,
            Paint p, float cx, float base,
            float u, int rock, int dark,
            float night) {
        // distant mesas + desert floor
        drawMesa(c, p, cx - 9f * u, base,
                u * 0.55f, tone(rock, 0.8f),
                dark, night);
        // Delicate Arch: thick curved span
        p.setColor(rock);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(2.6f * u);
        Path arch = new Path();
        arch.moveTo(cx - 6.5f * u, base);
        arch.quadTo(cx - 6.8f * u,
                base - 10.5f * u, cx - 1f * u,
                base - 11.5f * u);
        arch.quadTo(cx + 5.5f * u,
                base - 12f * u, cx + 6.2f * u,
                base - 6f * u);
        arch.lineTo(cx + 6.8f * u, base);
        c.drawPath(arch, p);
        p.setStrokeWidth(0.5f * u);
        p.setColor(tone(rock, 1.25f));
        Path rim = new Path();
        rim.moveTo(cx - 6.5f * u, base - 1f * u);
        rim.quadTo(cx - 6.6f * u,
                base - 11f * u, cx - 1f * u,
                base - 12.6f * u);
        rim.quadTo(cx + 5.5f * u,
                base - 13f * u, cx + 6.4f * u,
                base - 6.5f * u);
        c.drawPath(rim, p);
        p.setStyle(Paint.Style.FILL);
        // strata bands on the legs
        for (int i = 1; i <= 4; i++) {
            rect(c, p, tone(rock, 0.75f),
                    cx - 7.6f * u,
                    base - i * 2.2f * u,
                    2.2f * u, 0.35f * u);
            rect(c, p, tone(rock, 0.75f),
                    cx + 5.6f * u,
                    base - i * 1.5f * u,
                    2.2f * u, 0.35f * u);
        }
        // balanced rock + shrubs + stones
        c.drawOval(cx + 9f * u, base - 5.2f * u,
                cx + 12.4f * u, base - 3.4f * u, p);
        tri(c, p, tone(rock, 0.85f),
                cx + 9.8f * u, base,
                cx + 11.6f * u, base,
                cx + 10.7f * u, base - 3.6f * u);
        texture(c, p, tone(rock, 0.7f),
                cx - 14f * u, base - 1.2f * u,
                28f * u, 1.2f * u, 16, u);
    }

    private static void drawDetail371(Canvas c,
            Paint p, float cx, float base,
            float u, int kind, String id,
            float night) {
        int seed = seed371(id);
        ThemePack371.Entry pack371 =
                ThemePack371.entry(
                        lastContext371, id);
        if (pack371 != null
                && pack371.seed != 0) {
            seed = pack371.seed;
            if (pack371.accent != 0) {
                rect(c, p, shade(
                        pack371.accent, night),
                        cx - 15f * u,
                        base + 2.9f * u, 30f * u,
                        0.35f * u);
            }
        }
        long now = System.currentTimeMillis();
        float phase = (now % 4000L) / 4000f;
        int sand = shade(-3384556, night);
        int ocean = shade(-14145592, night);
        int foam = shade(-986896, night);
        int green = shade(-14793168, night);
        // seeded birds
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 3; i++) {
            float bx = cx + (rnd371(seed, i)
                    * 24f - 12f) * u;
            float by = base - (11f
                    + rnd371(seed, i + 9) * 4f) * u;
            float w = (0.7f
                    + rnd371(seed, i + 20) * 0.5f) * u;
            line(c, p, shade(-11184811, night),
                    bx - w, by, bx, by - 0.35f * u,
                    0.16f * u);
            line(c, p, shade(-11184811, night),
                    bx, by - 0.35f * u, bx + w, by,
                    0.16f * u);
        }
        // seeded foreground rocks/tufts
        for (int i = 0; i < 7; i++) {
            float gx = cx + (rnd371(seed, i + 40)
                    * 30f - 15f) * u;
            if (i % 2 == 0) {
                p.setColor(shade(-10197916, night));
                p.setStyle(Paint.Style.FILL);
                c.drawOval(gx, base - 0.45f * u,
                        gx + 1.1f * u, base, p);
            } else {
                line(c, p, green, gx, base,
                        gx - 0.3f * u,
                        base - 0.9f * u, 0.14f * u);
                line(c, p, green, gx, base,
                        gx + 0.3f * u,
                        base - 1f * u, 0.14f * u);
            }
        }
        if (kind == 11) {
            // Palm coast: sand beach in front,
            // ocean with moving wave foam.
            p.setColor(sand);
            p.setStyle(Paint.Style.FILL);
            c.drawOval(cx - 16f * u, base - 0.7f * u,
                    cx + 16f * u, base + 1.1f * u, p);
            rect(c, p, ocean, cx - 17f * u,
                    base + 0.55f * u, 34f * u,
                    2.3f * u);
            for (int r = 0; r < 3; r++) {
                float wy = base + (0.85f + r * 0.75f
                        + phase * 0.5f) * u;
                p.setColor(foam);
                p.setAlpha(200 - r * 45);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.28f * u);
                Path wave = new Path();
                for (int x = 0; x <= 16; x++) {
                    float wx = cx + (x * 2f - 16f) * u;
                    float yy = wy + (float) Math.sin(
                            x * 1.4 + phase * 6.28
                                    + r) * 0.22f * u;
                    if (x == 0) wave.moveTo(wx, yy);
                    else wave.lineTo(wx, yy);
                }
                c.drawPath(wave, p);
            }
            p.setAlpha(255);
            // shells + starfish dots on sand
            for (int i = 0; i < 6; i++) {
                p.setColor(i % 2 == 0 ? foam
                        : shade(-33825, night));
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx + (rnd371(seed, i + 60)
                        * 26f - 13f) * u,
                        base + 0.25f * u, 0.22f * u, p);
            }
        }
        if (kind == 2) {
            // Gorge: flowing river at the
            // bottom (not the lake), rapids
            // dashes moving downstream.
            p.setColor(ocean);
            p.setStyle(Paint.Style.FILL);
            Path river = new Path();
            river.moveTo(cx - 3.6f * u, base);
            river.quadTo(cx - 1f * u,
                    base - 1.6f * u, cx + 1.5f * u,
                    base - 1.2f * u);
            river.quadTo(cx + 3.4f * u,
                    base - 0.9f * u, cx + 3.8f * u,
                    base);
            river.close();
            c.drawPath(river, p);
            for (int i = 0; i < 5; i++) {
                float t = (phase + i / 5f) % 1f;
                float rx = cx + (t * 6.4f - 3.2f) * u;
                float ry = base - (0.35f
                        + (float) Math.sin(t * 3.14)
                                * 0.8f) * u;
                line(c, p, foam, rx, ry,
                        rx + 0.9f * u, ry + 0.12f * u,
                        0.22f * u);
            }
            // cottonwoods on the banks
            for (int i = 0; i < 4; i++) {
                float tx = cx + (i * 2.6f - 4f) * u;
                p.setColor(green);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(tx, base - 1.7f * u,
                        0.85f * u, p);
            }
        }
        if (kind == 6 || kind == 9
                || "las_vegas".equals(id)
                || "denver".equals(id)) {
            // City foreground: road, moving
            // traffic with headlights, street
            // lights.
            rect(c, p, shade(-14540254, night),
                    cx - 17f * u, base + 0.3f * u,
                    34f * u, 2.1f * u);
            for (int i = 0; i < 8; i++) {
                float dx = cx + (i * 4.4f - 15.5f
                        + phase * 4.4f) * u;
                if (dx > cx + 16f * u) dx -= 35f * u;
                rect(c, p, foam, dx,
                        base + 1.25f * u, 1.7f * u,
                        0.22f * u);
            }
            int[] carColors = {-65536, -16776961,
                    -256, -16711936, -65281};
            for (int i = 0; i < 3; i++) {
                float dir = i % 2 == 0 ? 1f : -1f;
                float t = (phase * (0.7f + i * 0.23f)
                        + i / 3f) % 1f;
                float carX = cx + dir
                        * (t * 34f - 17f) * u;
                float carY = base + (i % 2 == 0
                        ? 0.55f : 1.65f) * u;
                rect(c, p, shade(carColors[
                        (seed + i) % carColors.length],
                        night), carX, carY,
                        2.4f * u, 0.62f * u);
                rect(c, p, shade(-11184811, night),
                        carX + 0.5f * u,
                        carY - 0.42f * u, 1.3f * u,
                        0.45f * u);
                p.setColor(-5720);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(carX + (dir > 0
                        ? 2.5f : -0.1f) * u,
                        carY + 0.35f * u, 0.2f * u, p);
                if (night > 0.25f) {
                    p.setAlpha(70);
                    c.drawCircle(carX + (dir > 0
                            ? 2.9f : -0.5f) * u,
                            carY + 0.35f * u,
                            0.65f * u, p);
                    p.setAlpha(255);
                }
            }
            for (int i = 0; i < 4; i++) {
                float lx = cx + (i * 9f - 13.5f) * u;
                line(c, p, shade(-11184811, night),
                        lx, base + 0.3f * u, lx,
                        base - 2.6f * u, 0.18f * u);
                p.setColor(-5720);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(lx, base - 2.75f * u,
                        0.3f * u, p);
                if (night > 0.25f) {
                    p.setAlpha(55);
                    c.drawCircle(lx, base - 2.75f * u,
                            1.1f * u, p);
                    p.setAlpha(255);
                }
            }
        }
        // id-specific landmark detail
        if (id == null) return;
        int ink = shade(-11184811, night);
        switch (id) {
            case "las_vegas": // Stratosphere + neon
                line(c, p, ink, cx + 11f * u, base,
                        cx + 11f * u, base - 11f * u,
                        0.5f * u);
                p.setColor(shade(-65281, night));
                p.setStyle(Paint.Style.FILL);
                c.drawOval(cx + 9.8f * u,
                        base - 12.2f * u, cx + 12.2f * u,
                        base - 10.8f * u, p);
                rect(c, p, shade(-16776961, night),
                        cx - 13f * u, base - 4.5f * u,
                        3.4f * u, 1.6f * u);
                break;
            case "denver": // skyline before peaks
                drawSkyline(c, p, cx, base, u * 0.7f,
                        shade(-14011320, night), night);
                break;
            case "salt_lake": // temple spires
                for (int i = 0; i < 3; i++) {
                    float tx = cx + (i * 2.6f - 2.6f) * u;
                    tri(c, p, shade(-986896, night),
                            tx - 0.8f * u, base - 3f * u,
                            tx + 0.8f * u, base - 3f * u,
                            tx, base - 7.5f * u);
                }
                break;
            case "sedona": // cathedral spires
                for (int i = 0; i < 4; i++) {
                    float tx = cx + (i * 3.4f - 5f) * u;
                    tri(c, p, shade(-4958931, night),
                            tx - 1.1f * u, base,
                            tx + 1.1f * u, base, tx,
                            base - (6f + (i % 2) * 2.5f) * u);
                }
                break;
            case "santa_fe": // church twin towers
                rect(c, p, shade(-7704747, night),
                        cx - 4.6f * u, base - 6f * u,
                        1.8f * u, 6f * u);
                rect(c, p, shade(-7704747, night),
                        cx + 2.8f * u, base - 6f * u,
                        1.8f * u, 6f * u);
                break;
            case "taos_pueblo": // ladders
                for (int i = 0; i < 3; i++) {
                    float lx = cx + (i * 5f - 5f) * u;
                    line(c, p, ink, lx, base, lx,
                            base - 5f * u, 0.2f * u);
                    line(c, p, ink, lx + 0.8f * u,
                            base, lx + 0.8f * u,
                            base - 5f * u, 0.2f * u);
                    for (int r = 1; r < 5; r++) {
                        line(c, p, ink, lx,
                                base - r * u,
                                lx + 0.8f * u,
                                base - r * u, 0.14f * u);
                    }
                }
                break;
            case "albuquerque": // tram line
                line(c, p, ink, cx - 14f * u,
                        base - 2f * u, cx + 12f * u,
                        base - 10f * u, 0.16f * u);
                rect(c, p, shade(-65536, night),
                        cx + (phase * 20f - 10f) * u,
                        base - (5.5f + phase * 3f) * u,
                        1.6f * u, 1.1f * u);
                break;
            case "grand_canyon":
            case "zion": // strata bands
                for (int i = 1; i <= 4; i++) {
                    rect(c, p, shade(i % 2 == 0
                            ? -3384556 : -4958931,
                            night), cx - 15f * u,
                            base - i * 1.7f * u,
                            30f * u, 0.4f * u);
                }
                break;
            case "monument_valley": // lone butte
                tri(c, p, shade(-4958931, night),
                        cx + 8f * u, base, cx + 14f * u,
                        base, cx + 11f * u,
                        base - 8f * u);
                break;
            case "chicago": // bean
                p.setColor(shade(-986896, night));
                p.setStyle(Paint.Style.FILL);
                c.drawOval(cx + 8f * u, base - 3f * u,
                        cx + 12.5f * u, base - 0.6f * u, p);
                break;
            case "nashville": // batman towers
                tri(c, p, ink, cx - 2f * u,
                        base - 8f * u, cx - 0.8f * u,
                        base - 8f * u, cx - 1.4f * u,
                        base - 11f * u);
                tri(c, p, ink, cx + 0.8f * u,
                        base - 8f * u, cx + 2f * u,
                        base - 8f * u, cx + 1.4f * u,
                        base - 11f * u);
                break;
            case "austin": // capitol dome
                p.setColor(shade(-3384556, night));
                p.setStyle(Paint.Style.FILL);
                c.drawArc(cx - 2.4f * u, base - 8f * u,
                        cx + 2.4f * u, base - 3.5f * u,
                        180, 180, true, p);
                break;
            case "dallas": // reunion ball
                p.setColor(shade(-16776961, night));
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx + 9f * u,
                        base - 8.5f * u, 1.5f * u, p);
                line(c, p, ink, cx + 9f * u, base,
                        cx + 9f * u, base - 7f * u,
                        0.4f * u);
                break;
            case "boston":
            case "san_diego": // sailboat
                tri(c, p, foam, cx + 9f * u,
                        base + 0.4f * u, cx + 9f * u,
                        base - 3.4f * u, cx + 11.6f * u,
                        base + 0.4f * u);
                rect(c, p, shade(-65536, night),
                        cx + 8.2f * u, base + 0.4f * u,
                        4f * u, 0.6f * u);
                break;
            case "miami": // art-deco stripes
                for (int i = 0; i < 3; i++) {
                    rect(c, p, shade(i % 2 == 0
                            ? -65281 : -16776961, night),
                            cx + (i * 3f - 12f) * u,
                            base - 4.5f * u, 2f * u,
                            4.5f * u);
                }
                break;
            case "key_west": // buoy
                tri(c, p, shade(-65536, night),
                        cx + 10f * u, base,
                        cx + 12.6f * u, base,
                        cx + 11.3f * u, base - 3.6f * u);
                break;
            case "honolulu": // rainbow
                int[] rb = {-65536, -26368, -256,
                        -16711936, -16776961};
                p.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < rb.length; i++) {
                    p.setColor(shade(rb[i], night));
                    p.setAlpha(150);
                    p.setStrokeWidth(0.45f * u);
                    c.drawArc(cx - (10f - i * 0.6f) * u,
                            base - (10f - i * 0.6f) * u,
                            cx + (10f - i * 0.6f) * u,
                            base + (2f - i * 0.6f) * u,
                            180, 180, false, p);
                }
                p.setAlpha(255);
                p.setStyle(Paint.Style.FILL);
                break;
            case "new_orleans": // streetcar
                rect(c, p, shade(-16711936, night),
                        cx + (phase * 24f - 12f) * u,
                        base - 1.8f * u, 4.4f * u,
                        1.7f * u);
                break;
            case "portland": // bridge
                line(c, p, ink, cx - 15f * u,
                        base - 3f * u, cx + 15f * u,
                        base - 3f * u, 0.4f * u);
                line(c, p, ink, cx - 8f * u, base,
                        cx - 8f * u, base - 6f * u,
                        0.4f * u);
                line(c, p, ink, cx + 8f * u, base,
                        cx + 8f * u, base - 6f * u,
                        0.4f * u);
                break;
            default:
                break;
        }
    }

    private static int shade(int i, float f) {
        float fMax = 1.0f - (Math.max(SkyCycle.ICE_SOLID_C, Math.min(1.0f, f)) * 0.62f);
        return Math.round((i & 255) * fMax) | (Math.round(((i >> 16) & 255) * fMax) << 16) | (-16777216) | (Math.round(((i >> 8) & 255) * fMax) << 8);
    }

    private static void rect(Canvas canvas, Paint paint, int i, float f, float f2, float f3, float f4) {
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(f, f2, f + f3, f2 + f4, paint);
    }

    private static void tri(Canvas canvas, Paint paint, int i, float f, float f2, float f3, float f4, float f5, float f6) {
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        Path path = new Path();
        path.moveTo(f, f2);
        path.lineTo(f3, f4);
        path.lineTo(f5, f6);
        path.close();
        canvas.drawPath(path, paint);
    }

    private static void line(Canvas canvas, Paint paint, int i, float f, float f2, float f3, float f4, float f5) {
        paint.setColor(i);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(f5);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(f, f2, f3, f4, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private static int tone(int i, float f) {
        return Math.min(255, Math.round((i & 255) * f)) | (-16777216) | (Math.min(255, Math.round(((i >> 16) & 255) * f)) << 16) | (Math.min(255, Math.round(((i >> 8) & 255) * f)) << 8);
    }

    private static void window(Canvas canvas, Paint paint, float f, float f2, float f3, float f4, float f5, int i) {
        boolean z = f5 > 0.2f && ((float) (((((long) i) * 2654435761L) >>> 24) % 100)) < (60.0f * f5) + 30.0f;
        rect(canvas, paint, z ? -9846 : -14405570, f, f2, f3, f4);
        if (z && f5 > 0.55f) {
            paint.setColor(-5720);
            paint.setAlpha(60);
            canvas.drawCircle(f + (f3 / 2.0f), f2 + (f4 / 2.0f), f3 * 1.6f, paint);
            paint.setAlpha(255);
        }
    }

    private static void texture(Canvas canvas, Paint paint, int i, float f, float f2, float f3, float f4, int i2, float f5) {
        for (int i3 = 0; i3 < i2; i3++) {
            long j = (i3 * 37) + ((int) ((3.0f * f) + f2));
            float f6 = f + (((((2654435761L * j) >>> 20) % 1000) / 1000.0f) * f3);
            float f7 = f2 + (((((j * 40503) >>> 8) % 1000) / 1000.0f) * f4);
            line(canvas, paint, i, f6, f7, f6 + (0.7f * f5), f7 + (0.18f * f5), f5 * 0.14f);
        }
    }

    private static void drawAdobe(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float[][] fArr = {new float[]{-11.0f, 3.2f, 7.0f}, new float[]{-8.5f, 5.2f, 6.0f}, new float[]{-5.5f, 7.2f, 5.0f}, new float[]{-2.0f, 8.6f, 5.5f}, new float[]{2.5f, 6.4f, 5.0f}, new float[]{6.0f, 4.4f, 5.0f}, new float[]{9.5f, 2.8f, 4.5f}};
        int i3 = 0;
        int i4 = 0;
        while (i4 < 7) {
            float[] fArr2 = fArr[i4];
            int i5 = i3 + 1;
            rect(canvas, paint, tone(i, 1.12f), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, fArr2[1] * f3);
            rect(canvas, paint, tone(i, 0.72f), f + (((fArr2[0] + fArr2[2]) - 0.9f) * f3), f2 - (fArr2[1] * f3), f3 * 0.9f, fArr2[1] * f3);
            rect(canvas, paint, tone(i, 1.25f), f + ((fArr2[0] - 0.15f) * f3), f2 - ((fArr2[1] + 0.28f) * f3), (fArr2[2] + 0.3f) * f3, f3 * 0.3f);
            texture(canvas, paint, tone(i, 0.85f), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, fArr2[1] * f3, 5, f3);
            rect(canvas, paint, i2, f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, f3 * 0.35f);
            for (int i6 = 0; i6 < 3; i6++) {
                float f5 = f3 * 0.45f;
                rect(canvas, paint, i2, f + ((fArr2[0] + 0.8f + (i6 * 1.6f)) * f3), f2 - ((fArr2[1] - 0.9f) * f3), f5, f5);
            }
            float f6 = f3 * 1.7f;
            rect(canvas, paint, shade(-13730422, f4), f + (((fArr2[0] + (fArr2[2] / 2.0f)) - 0.4f) * f3), f2 - f6, f3 * 0.8f, f6);
            float f7 = f3 * 0.65f;
            float f8 = f3 * 0.85f;
            window(canvas, paint, f + ((fArr2[0] + 0.7f) * f3), f2 - ((fArr2[1] - 1.9f) * f3), f7, f8, f4, i5 * 7);
            if (fArr2[1] > 5.0f) {
                window(canvas, paint, f + (((fArr2[0] + fArr2[2]) - 1.6f) * f3), f2 - ((fArr2[1] - 3.4f) * f3), f7, f8, f4, i5 * 13);
            }
            i4++;
            i3 = i5;
        }
        float f9 = 0.9f;
        float[] fArr3 = {-10.2f, 5.2f, 11.8f};
        int i7 = 0;
        while (i7 < 3) {
            float f10 = fArr3[i7];
            paint.setColor(tone(i, f9));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawOval(f + (f10 * f3), f2 - (1.5f * f3), f + ((f10 + 1.7f) * f3), f2, paint);
            rect(canvas, paint, i2, f + ((f10 + 0.55f) * f3), f2 - (0.95f * f3), f3 * 0.6f, f3 * 0.7f);
            i7++;
            f9 = f9;
        }
        float[] fArr4 = {-3.4f, 3.6f};
        for (int i8 = 0; i8 < 2; i8++) {
            float f11 = fArr4[i8];
            for (int i9 = 0; i9 < 5; i9++) {
                paint.setColor(shade(-4179669, f4));
                canvas.drawCircle(f + (f11 * f3), f2 - ((2.6f - (i9 * 0.32f)) * f3), f3 * 0.2f, paint);
            }
        }
        float f12 = f2 - (8.2f * f3);
        float f13 = f3 * 0.28f;
        line(canvas, paint, i2, f + (f3 * 1.2f), f2, f + (2.2f * f3), f12, f13);
        line(canvas, paint, i2, f + (f3 * 2.4f), f2, f + (f3 * 3.4f), f12, f13);
        for (int i10 = 1; i10 < 6; i10++) {
            float f14 = i10;
            float f15 = f2 - ((1.35f * f14) * f3);
            float f16 = f14 * 0.17f;
            line(canvas, paint, i2, f + ((f16 + 1.2f) * f3), f15, f + ((f16 + 2.4f) * f3), f15, f3 * 0.2f);
        }
    }

    private static void drawGorge(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        int i3;
        float f5 = f2 - (6.5f * f3);
        float f6 = f3 * 15.0f;
        float f7 = f - f6;
        float f8 = f3 * 6.0f;
        tri(canvas, paint, i2, f7, f2, f7, f5, f - f8, f2);
        float f9 = f6 + f;
        float f10 = f + f8;
        tri(canvas, paint, i2, f9, f2, f9, f5, f10, f2);
        float f11 = f3 * 9.0f;
        texture(canvas, paint, tone(i2, 0.7f), f7, f5, f11, f8, 8, f3);
        texture(canvas, paint, tone(i2, 0.7f), f10, f5, f11, f8, 8, f3);
        float f12 = f3 * 0.55f;
        rect(canvas, paint, shade(-12685682, f4), f - (3.4f * f3), f2 - f12, f3 * 6.8f, f12);
        float f13 = f3 * 0.5f;
        rect(canvas, paint, i, f7, f5, f3 * 30.0f, f13);
        paint.setColor(i);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(0.45f * f3);
        Path path = new Path();
        float f14 = f5 + f13;
        path.moveTo(f - f11, f14);
        path.quadTo(f, f2 + (1.5f * f3), f + f11, f14);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
        int i4 = -3;
        while (true) {
            if (i4 >= 3) {
                break;
            }
            float f15 = i4;
            float f16 = f + (f15 * 2.6f * f3);
            int i5 = i4 + 1;
            float f17 = i5;
            float f18 = f + (2.6f * f17 * f3);
            float f19 = f15 / 3.6f;
            float f20 = f17 / 3.6f;
            float f21 = f3 * 0.18f;
            float f22 = f14;
            line(canvas, paint, i, f16, f14 + ((1.0f - (f19 * f19)) * 4.2f * f3), f18, f14, f21);
            line(canvas, paint, i, f16, f22, f18, f22 + ((1.0f - (f20 * f20)) * 4.2f * f3), f21);
            i4 = i5;
            f14 = f22;
        }
        float f23 = f14;
        int i6 = -3;
        for (i3 = 3; i6 <= i3; i3 = i3) {
            float f24 = i6;
            float f25 = f + (f24 * 2.6f * f3);
            float f26 = f24 / 3.6f;
            line(canvas, paint, i, f25, f23, f25, f23 + ((1.0f - (f26 * f26)) * 4.2f * f3), 0.22f * f3);
            i6++;
        }
        for (int i7 = -7; i7 <= 7; i7++) {
            float f27 = f + (i7 * 2.0f * f3);
            line(canvas, paint, i, f27, f5, f27, f5 - (f3 * 0.7f), f3 * 0.14f);
        }
        float f28 = f5 - (f3 * 0.7f);
        line(canvas, paint, i, f7, f28, f9, f28, f3 * 0.16f);
        rect(canvas, paint, shade(-4179669, f4), f + (3.2f * f3), f5 - (1.15f * f3), f3 * 2.2f, f3 * 0.65f);
        rect(canvas, paint, i, f + (3.7f * f3), f5 - (1.6f * f3), f3 * 1.2f, f13);
        if (f4 > 0.3f) {
            paint.setColor(-5720);
            canvas.drawCircle((5.6f * f3) + f, f5 - (0.8f * f3), f3 * 0.22f, paint);
        }
    }

    private static void drawMesa(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float[][] fArr = {new float[]{-13.0f, 6.5f, 11.0f}, new float[]{1.0f, 9.0f, 13.0f}};
        for (int i3 = 0; i3 < 2; i3++) {
            float[] fArr2 = fArr[i3];
            Path path = new Path();
            path.moveTo(f + (fArr2[0] * f3), f2);
            path.lineTo(f + ((fArr2[0] + 1.6f) * f3), f2 - (fArr2[1] * f3));
            path.lineTo(f + (((fArr2[0] + fArr2[2]) - 1.6f) * f3), f2 - (fArr2[1] * f3));
            path.lineTo(f + ((fArr2[0] + fArr2[2]) * f3), f2);
            path.close();
            paint.setColor(i);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawPath(path, paint);
            rect(canvas, paint, tone(i, 1.18f), f + ((fArr2[0] + 1.4f) * f3), f2 - ((fArr2[1] + 0.35f) * f3), (fArr2[2] - 2.8f) * f3, f3 * 0.4f);
            for (int i4 = 1; i4 <= 3; i4++) {
                float f5 = i4;
                float f6 = f3 * 1.6f * (1.0f - (f5 / 4.0f));
                rect(canvas, paint, i4 % 2 == 0 ? i2 : tone(i, 0.8f), f + (fArr2[0] * f3) + f6, f2 - (((fArr2[1] * f3) * f5) / 4.0f), (fArr2[2] * f3) - (f6 * 2.0f), f3 * 0.38f);
            }
            texture(canvas, paint, tone(i, 0.72f), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, fArr2[1] * f3, 10, f3);
            tri(canvas, paint, tone(i, 0.78f), f + (fArr2[0] * f3), f2, f + ((fArr2[0] + 3.2f) * f3), f2, f + ((fArr2[0] + 1.2f) * f3), f2 - (f3 * 1.6f));
        }
        for (int i5 = 0; i5 < 6; i5++) {
            float f7 = f + (((i5 * 5.1f) - 13.0f) * f3);
            paint.setColor(shade(-10850746, f4));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawOval(f7, f2 - (f3 * 0.8f), f7 + (1.5f * f3), f2, paint);
        }
    }

    private static void drawSaguaro(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float f5 = f3 * 4.0f;
        drawMesa(canvas, paint, f - f5, f2, f3 * 0.7f, i2, i2, f4);
        saguaro(canvas, paint, f + f5, f2, f3 * 9.0f, i);
        saguaro(canvas, paint, f + (9.5f * f3), f2, f3 * 6.5f, i);
        saguaro(canvas, paint, f - (1.0f * f3), f2, f3 * 5.0f, i);
        float[] fArr = {-6.5f, 7.2f, 12.5f};
        for (int i3 = 0; i3 < 3; i3++) {
            float f6 = fArr[i3];
            paint.setColor(tone(i, 1.15f));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawOval(f + (f6 * f3), f2 - (f3 * 1.3f), f + ((1.3f + f6) * f3), f2, paint);
            paint.setColor(shade(-1531590, f4));
            canvas.drawCircle(f + ((f6 + 0.65f) * f3), f2 - (1.35f * f3), 0.28f * f3, paint);
        }
    }

    private static void saguaro(Canvas canvas, Paint paint, float f, float f2, float f3, int i) {
        float f4 = f3 * 0.16f;
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        float f5 = f4 / 2.0f;
        float f6 = f - f5;
        float f7 = f2 - f3;
        float f8 = f + f5;
        canvas.drawRoundRect(f6, f7, f8, f2, f5, f5, paint);
        float f9 = f4 * 0.75f;
        float f10 = f6 - (f3 * 0.22f);
        float f11 = f2 - (0.38f * f3);
        float f12 = f9 / 2.0f;
        canvas.drawRoundRect(f10, f2 - (f3 * 0.72f), f10 + f9, f11, f12, f12, paint);
        canvas.drawRect(f10, f2 - (0.45f * f3), f, f11, paint);
        float f13 = f8 + (0.2f * f3);
        float f14 = f2 - (0.52f * f3);
        canvas.drawRoundRect(f13 - f9, f2 - (0.82f * f3), f13, f14, f12, f12, paint);
        canvas.drawRect(f, f2 - (0.59f * f3), f13, f14, paint);
        float f15 = f4 * 0.22f;
        float f16 = f - f15;
        float f17 = f2 - (0.94f * f3);
        float f18 = f2 - (0.06f * f3);
        float f19 = f3 * 0.018f;
        line(canvas, paint, tone(i, 0.72f), f16, f17, f16, f18, f19);
        float f20 = f + f15;
        line(canvas, paint, tone(i, 0.72f), f20, f17, f20, f18, f19);
        paint.setColor(-859208);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(f, f7 - (0.02f * f3), 0.045f * f3, paint);
    }

    private static void drawLighthouse(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float f5 = 8.0f * f3;
        float f6 = f - f5;
        float f7 = f3 * 2.0f;
        float f8 = f3 * 2.2f;
        float f9 = f2 - f8;
        tri(canvas, paint, i, f6, f2, f + f5, f2, f + f7, f9);
        float f10 = f + (1.0f * f3);
        float f11 = f2 - (11.0f * f3);
        for (int i3 = 0; i3 < 4; i3++) {
            float f12 = i3;
            float f13 = (2.6f - (f12 * 0.28f)) * f3;
            float f14 = f3 * 2.1f;
            rect(canvas, paint, i3 % 2 == 0 ? -1514796 : i2, f10 - (f13 / 2.0f), ((f2 - f7) - ((f12 * 2.1f) * f3)) - f14, f13, f14);
        }
        float f15 = f10 - (0.32f * f3);
        float f16 = f3 * 0.64f;
        float f17 = f3 * 0.9f;
        window(canvas, paint, f15, f2 - (5.6f * f3), f16, f17, f4, 31);
        window(canvas, paint, f15, f2 - (8.4f * f3), f16, f17, f4, 47);
        float f18 = f3 * 0.15f;
        float f19 = f11 + f18;
        float f20 = f3 * 3.0f;
        rect(canvas, paint, i, f10 - (1.5f * f3), f19, f20, f3 * 0.35f);
        for (int i4 = -3; i4 <= 3; i4++) {
            float f21 = f10 + (i4 * 0.45f * f3);
            line(canvas, paint, i, f21, f19, f21, f11 - (f3 * 0.55f), f3 * 0.12f);
        }
        float f22 = f3 * 0.8f;
        float f23 = f3 * 1.6f;
        rect(canvas, paint, f4 > 0.25f ? -5720 : -6306600, f10 - f22, f11 - (f3 * 0.45f), f23, f3 * 0.95f);
        float f24 = f3 * 1.1f;
        float f25 = f11 - (0.4f * f3);
        float f26 = f3 * 0.5f;
        rect(canvas, paint, i, f10 - f24, f25, f8, f26);
        float f27 = 1.3f * f3;
        tri(canvas, paint, i2, f10 - f27, f25, f10 + f27, f25, f10, f11 - (1.8f * f3));
        if (f4 > 0.25f) {
            paint.setColor(-5720);
            paint.setAlpha(Math.round(200.0f * f4));
            float f28 = f11 + (0.6f * f3);
            canvas.drawCircle(f10, f28, f3 * 0.55f, paint);
            Path path = new Path();
            path.moveTo(f10, f28);
            float f29 = f10 - (13.0f * f3);
            path.lineTo(f29, f11 - f23);
            path.lineTo(f29, f11 + (f3 * 2.8f));
            path.close();
            paint.setAlpha(Math.round(70.0f * f4));
            canvas.drawPath(path, paint);
            Path path2 = new Path();
            path2.moveTo(f10, f28);
            float f30 = f10 + (12.0f * f3);
            path2.lineTo(f30, f11 - f22);
            path2.lineTo(f30, f11 + f8);
            path2.close();
            paint.setAlpha(Math.round(45.0f * f4));
            canvas.drawPath(path2, paint);
            paint.setAlpha(255);
        }
        float f31 = f2 - (3.4f * f3);
        rect(canvas, paint, i, f - (5.5f * f3), f31, f3 * 4.0f, f8);
        tri(canvas, paint, i2, f - (5.9f * f3), f31, f - f24, f31, f - (3.5f * f3), f2 - (4.8f * f3));
        float f32 = f2 - (2.9f * f3);
        float f33 = f3 * 0.7f;
        window(canvas, paint, f - (4.9f * f3), f32, f33, f22, f4, 61);
        window(canvas, paint, f - (f3 * 2.8f), f32, f33, f22, f4, 67);
        texture(canvas, paint, tone(i, 0.65f), f6, f9, f3 * 16.0f, f8, 8, f3);
        float f34 = f2 - f26;
        tri(canvas, paint, i2, f + (6.2f * f3), f34, f + (9.4f * f3), f34, f + (8.6f * f3), f2 + f18);
        float f35 = f + (7.8f * f3);
        line(canvas, paint, i, f35, f34, f35, f2 - (3.1f * f3), f3 * 0.18f);
        float f36 = f + (7.9f * f3);
        float f37 = f2 - f22;
        tri(canvas, paint, -1514796, f36, f2 - f20, f36, f37, f + (9.1f * f3), f37);
    }

    private static void drawSkyline(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4) {
        int i2;
        float[][] fArr = {new float[]{-14.0f, 6.0f, 3.4f}, new float[]{-10.2f, 9.5f, 3.6f}, new float[]{-6.2f, 7.5f, 3.2f}, new float[]{-2.6f, 12.0f, 3.8f}, new float[]{1.6f, 8.5f, 3.4f}, new float[]{5.4f, 10.5f, 3.6f}, new float[]{9.4f, 6.5f, 3.2f}, new float[]{13.0f, 8.0f, 3.0f}};
        int i3 = 0;
        int i4 = 0;
        while (i4 < 8) {
            float[] fArr2 = fArr[i4];
            int i5 = i3 + 1;
            int i6 = i5 % 3;
            rect(canvas, paint, tone(i, (i6 * 0.14f) + 0.82f), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, fArr2[1] * f3);
            if (i6 == 0) {
                rect(canvas, paint, tone(i, 1.2f), f + ((fArr2[0] + 0.5f) * f3), f2 - ((fArr2[1] + 0.9f) * f3), (fArr2[2] - 1.0f) * f3, f3 * 0.9f);
                i2 = -9846;
            } else if (i6 == 1) {
                float f5 = f3 * 1.1f;
                rect(canvas, paint, tone(i, 1.25f), f + (((fArr2[0] + (fArr2[2] / 2.0f)) - 0.55f) * f3), f2 - ((fArr2[1] + 1.1f) * f3), f5, f5);
                i2 = -9846;
                tri(canvas, paint, tone(i, 1.4f), f + (((fArr2[0] + (fArr2[2] / 2.0f)) - 0.7f) * f3), f2 - ((fArr2[1] + 1.1f) * f3), f + ((fArr2[0] + (fArr2[2] / 2.0f) + 0.7f) * f3), f2 - ((fArr2[1] + 1.1f) * f3), f + ((fArr2[0] + (fArr2[2] / 2.0f)) * f3), f2 - ((fArr2[1] + 1.8f) * f3));
            } else {
                i2 = -9846;
            }
            if (f4 > 0.3f && i5 % 2 == 0) {
                paint.setColor(-1553862);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(f + ((fArr2[0] + (fArr2[2] / 2.0f)) * f3), f2 - ((fArr2[1] + 0.35f) * f3), 0.2f * f3, paint);
            }
            paint.setColor(i2);
            for (int i7 = 0; i7 < ((int) fArr2[1]); i7++) {
                for (int i8 = 0; i8 < 3; i8++) {
                    if (((((long) ((((int) (fArr2[0] * 10.0f)) + (i7 * 7)) + (i8 * 13))) * 2654435761L) >>> 24) % 100 < (f4 * 55.0f) + 22.0f) {
                        float f6 = i8 * 0.95f;
                        float f7 = i7;
                        canvas.drawRect(f + ((fArr2[0] + 0.5f + f6) * f3), f2 - ((f7 + 1.1f) * f3), f + ((fArr2[0] + 0.95f + f6) * f3), f2 - ((f7 + 0.55f) * f3), paint);
                    }
                }
            }
            i4++;
            i3 = i5;
        }
        float f8 = f - (f3 * 0.7f);
        line(canvas, paint, i, f8, f2 - (12.0f * f3), f8, f2 - (14.0f * f3), f3 * 0.25f);
        if (f4 > 0.25f) {
            paint.setColor(-9846);
            paint.setAlpha(Math.round(55.0f * f4));
            paint.setStyle(Paint.Style.FILL);
            float f9 = 16.0f * f3;
            canvas.drawOval(f - f9, f2 - (1.6f * f3), f + f9, f2 + (0.8f * f3), paint);
            paint.setAlpha(255);
        }
    }

    private static void drawArch(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4) {
        float[][] fArr = {new float[]{1.5f, 0.78f}, new float[]{1.1f, 1.12f}};
        for (int i2 = 0; i2 < 2; i2++) {
            float[] fArr2 = fArr[i2];
            paint.setColor(tone(i, fArr2[1]));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(fArr2[0] * f3);
            Path path = new Path();
            float f5 = 8.0f * f3;
            float f6 = f - f5;
            path.moveTo(f6, f2);
            float f7 = f2 - (11.0f * f3);
            float f8 = f + f5;
            path.cubicTo(f6, f7, f8, f7, f8, f2);
            canvas.drawPath(path, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (int i3 = -2; i3 <= 2; i3++) {
            window(canvas, paint, (f + ((i3 * 1.5f) * f3)) - (0.3f * f3), f2 - ((11.6f - (Math.abs(i3) * 0.55f)) * f3), f3 * 0.6f, f3 * 0.5f, f4, i3 + 80);
        }
        float f9 = f3 * 0.8f;
        float f10 = f2 - f9;
        float f11 = f3 * 2.4f;
        rect(canvas, paint, tone(i, 0.8f), f - (9.2f * f3), f10, f11, f9);
        rect(canvas, paint, tone(i, 0.8f), f + (6.8f * f3), f10, f11, f9);
        float f12 = f3 * 12.0f;
        pineTree(canvas, paint, f - f12, f2, f3 * 5.5f, shade(-13739462, f4));
        pineTree(canvas, paint, f + f12, f2, f3 * 6.5f, shade(-13739462, f4));
    }

    private static void drawMonument(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4) {
        Path path = new Path();
        float f5 = 1.3f * f3;
        path.moveTo(f - f5, f2);
        float f6 = f3 * 0.85f;
        float f7 = f2 - (11.5f * f3);
        path.lineTo(f - f6, f7);
        float f8 = f2 - (13.5f * f3);
        path.lineTo(f, f8);
        float f9 = f + f6;
        path.lineTo(f9, f7);
        float f10 = f5 + f;
        path.lineTo(f10, f2);
        path.close();
        paint.setColor(tone(i, 1.1f));
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(path, paint);
        Path path2 = new Path();
        path2.moveTo(f, f8);
        path2.lineTo(f9, f7);
        path2.lineTo(f10, f2);
        path2.lineTo(f, f2);
        path2.close();
        paint.setColor(tone(i, 0.78f));
        canvas.drawPath(path2, paint);
        rect(canvas, paint, tone(i, 0.88f), f - (1.16f * f3), f2 - (4.6f * f3), f3 * 2.32f, f3 * 0.35f);
        float f11 = f2 - (11.3f * f3);
        float f12 = f3 * 0.45f;
        float f13 = f3 * 0.6f;
        window(canvas, paint, f - (0.55f * f3), f11, f12, f13, f4, 91);
        window(canvas, paint, f + (0.12f * f3), f11, f12, f13, f4, 97);
        float f14 = f3 * 0.7f;
        rect(canvas, paint, i, f - (2.2f * f3), f2 - f14, f3 * 4.4f, f14);
        for (int i2 = -3; i2 <= 3; i2++) {
            if (i2 != 0) {
                float f15 = f + (i2 * 2.6f * f3);
                float f16 = f2 - (3.4f * f3);
                line(canvas, paint, tone(i, 0.7f), f15, f2, f15, f16, f3 * 0.14f);
                rect(canvas, paint, shade(-12952932, f4), f15, f16, f6, f3 * 0.5f);
                rect(canvas, paint, shade(-4179669, f4), f15, f2 - (3.15f * f3), f6, f3 * 0.25f);
            }
        }
    }

    private static void drawNeedle(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4) {
        float f5 = f3 * 3.4f;
        float f6 = f3 * 0.5f;
        float f7 = f2 - (9.0f * f3);
        float f8 = f3 * 0.55f;
        line(canvas, paint, i, f - f5, f2, f - f6, f7, f8);
        line(canvas, paint, i, f + f5, f2, f + f6, f7, f8);
        line(canvas, paint, i, f, f2, f, f7, f8);
        for (int i2 = 1; i2 <= 3; i2++) {
            float f9 = i2;
            float f10 = f2 - ((2.4f * f9) * f3);
            float f11 = (1.0f - (f9 * 0.24f)) * f5;
            line(canvas, paint, tone(i, 1.3f), f - f11, f10, f + f11, f10 - (1.2f * f3), f3 * 0.16f);
        }
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        float f12 = f3 * 3.6f;
        float f13 = f - f12;
        canvas.drawOval(f13, f2 - (11.2f * f3), f + f12, f2 - (8.8f * f3), paint);
        for (int i3 = -3; i3 <= 3; i3++) {
            window(canvas, paint, (((i3 * 0.95f) * f3) + f) - (0.34f * f3), f2 - (10.55f * f3), f3 * 0.68f, f3 * 0.62f, f4, i3 + 110);
        }
        float f14 = f3 * 0.3f;
        rect(canvas, paint, tone(i, 1.35f), f13, f2 - (9.15f * f3), f3 * 7.2f, f14);
        line(canvas, paint, i, f, f2 - (11.0f * f3), f, f2 - (14.5f * f3), f14);
        if (f4 > 0.3f) {
            paint.setColor(-1553862);
            canvas.drawCircle(f, f2 - (14.6f * f3), f3 * 0.24f, paint);
        }
        float f15 = f2 - f12;
        rect(canvas, paint, tone(i, 0.85f), f - (13.0f * f3), f15, f5, f12);
        float f16 = f3 * 4.6f;
        rect(canvas, paint, tone(i, 0.95f), f + (9.6f * f3), f2 - f16, f3 * 3.8f, f16);
        float f17 = f3 * 0.6f;
        float f18 = f3 * 0.7f;
        window(canvas, paint, f - (12.2f * f3), f2 - (2.8f * f3), f17, f18, f4, 121);
        window(canvas, paint, f + (10.8f * f3), f15, f17, f18, f4, CertificateBody.profileType);
    }

    private static void drawGolden(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4) {
        float f5 = f2 - (4.5f * f3);
        float f6 = f3 * 15.0f;
        float f7 = f - f6;
        float f8 = f3 * 30.0f;
        float f9 = f3 * 0.55f;
        rect(canvas, paint, i, f7, f5, f8, f9);
        float[] fArr = {-7.5f, 7.5f};
        int i2 = 0;
        for (int i3 = 2; i2 < i3; i3 = i3) {
            float f10 = fArr[i2];
            float f11 = 12.5f * f3;
            float f12 = f2 - f11;
            float f13 = f3 * 0.62f;
            rect(canvas, paint, tone(i, 1.1f), f + ((f10 - 0.95f) * f3), f12, f13, f11);
            rect(canvas, paint, tone(i, 0.82f), f + ((f10 + 0.33f) * f3), f12, f13, f11);
            float f14 = f + ((f10 - 0.9f) * f3);
            float f15 = f3 * 1.8f;
            float f16 = f3 * 0.5f;
            rect(canvas, paint, i, f14, f2 - (9.5f * f3), f15, f16);
            rect(canvas, paint, i, f14, f2 - (f3 * 6.5f), f15, f16);
            i2++;
            fArr = fArr;
        }
        paint.setColor(i);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(0.32f * f3);
        Path path = new Path();
        path.moveTo(f7, f5);
        float f17 = 7.5f * f3;
        float f18 = f2 - (f3 * 12.5f);
        path.lineTo(f - f17, f18);
        float f19 = f3 * 3.4f;
        path.quadTo(f, f2 - f19, f17 + f, f18);
        path.lineTo(f + f6, f5);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
        for (int i4 = -12; i4 < 12; i4++) {
            float f20 = f + (i4 * 1.2f * f3);
            line(canvas, paint, tone(i, 0.8f), f20, f5 + f9, f20 + (f3 * 1.2f), f5 + (1.5f * f3), f3 * 0.14f);
        }
        rect(canvas, paint, tone(i, 0.75f), f7, f5 + (1.45f * f3), f8, f3 * 0.3f);
        if (f4 > 0.25f) {
            for (int i5 = 0; i5 < 7; i5++) {
                paint.setColor(i5 % 2 == 0 ? -5720 : -1553862);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle((((i5 * 3.9f) - 12.0f) * f3) + f, f5 - (0.35f * f3), 0.2f * f3, paint);
            }
        }
        float f21 = f3 * 16.0f;
        float f22 = f - f21;
        float f23 = f5 + (f3 * 1.0f);
        float f24 = f3 * 10.0f;
        tri(canvas, paint, shade(-11904440, f4), f22, f2, f22, f23, f - f24, f2);
        float f25 = f + f21;
        tri(canvas, paint, shade(-11904440, f4), f25, f2, f25, f23, f + f24, f2);
        paint.setColor(-2563350);
        paint.setAlpha(46);
        paint.setStyle(Paint.Style.FILL);
        float f26 = 14.0f * f3;
        canvas.drawOval(f - f26, (f3 * 1.2f) + f5, f + f26, f5 + f19, paint);
        paint.setAlpha(255);
        for (int i6 = -6; i6 <= 6; i6++) {
            float f27 = i6;
            float f28 = f + (1.15f * f27 * f3);
            float f29 = f27 / 6.5f;
            line(canvas, paint, i, f28, f2 - ((12.5f - ((1.0f - (f29 * f29)) * 9.1f)) * f3), f28, f5, f3 * 0.16f);
        }
    }

    private static void drawPalms(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        palm(canvas, paint, f - (6.0f * f3), f2, f3 * 10.0f, i, i2, 1);
        palm(canvas, paint, f + (1.0f * f3), f2, f3 * 12.0f, i, i2, -1);
        palm(canvas, paint, f + (8.0f * f3), f2, f3 * 8.5f, i, i2, 1);
        float f5 = f + (5.1f * f3);
        line(canvas, paint, i, f + (4.6f * f3), f2, f5, f2 - (3.2f * f3), f3 * 0.2f);
        float f6 = f2 - (3.1f * f3);
        tri(canvas, paint, shade(-1531590, f4), f + (2.9f * f3), f6, f + (7.3f * f3), f6, f5, f2 - (4.5f * f3));
        float f7 = f3 * 0.35f;
        rect(canvas, paint, shade(-12940619, f4), f + (3.4f * f3), f2 - f7, f3 * 2.6f, f7);
    }

    private static void palm(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, int i3) {
        float f4 = i3 * f3;
        float f5 = f4 * 0.16f;
        float f6 = f + f5;
        float f7 = f2 - f3;
        paint.setColor(i);
        paint.setStyle(Paint.Style.STROKE);
        float f8 = f3 * 0.055f;
        paint.setStrokeWidth(f8);
        paint.setStrokeCap(Paint.Cap.ROUND);
        Path path = new Path();
        path.moveTo(f, f2);
        path.quadTo((f4 * 0.03f) + f, f2 - (0.55f * f3), f6, f7);
        canvas.drawPath(path, paint);
        paint.setColor(i2);
        float f9 = f3 * 0.045f;
        paint.setStrokeWidth(f9);
        int i4 = 0;
        while (i4 < 7) {
            double d = ((((double) i4) * 0.14d) + 0.08d) * 3.141592653589793d;
            float f10 = f5;
            float fCos = f6 + (((float) Math.cos(d)) * f3 * 0.42f);
            float fSin = (f7 - ((((float) Math.sin(d)) * f3) * 0.2f)) + (0.1f * f3);
            Path path2 = new Path();
            path2.moveTo(f6, f7);
            float f11 = fCos - f6;
            path2.quadTo((0.6f * f11) + f6, f7 - (f3 * 0.16f), fCos, fSin);
            canvas.drawPath(path2, paint);
            line(canvas, paint, i2, fCos, fSin, fCos + (f11 * 0.16f), fSin + (0.07f * f3), f3 * 0.02f);
            i4++;
            f9 = f9;
            f8 = f8;
            f5 = f10;
            f7 = f7;
        }
        float f12 = f7;
        float f13 = f5;
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        float f14 = 0.04f * f3;
        canvas.drawCircle(f6 - (0.035f * f3), f12 + f9, f14, paint);
        canvas.drawCircle(f6 + f14, f12 + f8, f14, paint);
        for (int i5 = 1; i5 <= 4; i5++) {
            float f15 = i5;
            float f16 = f2 - ((f3 * f15) * 0.18f);
            float f17 = f + (f13 * f15 * 0.18f);
            float f18 = f3 * 0.03f;
            line(canvas, paint, tone(i, 0.7f), f17 - f18, f16, f17 + f18, f16, f3 * 0.016f);
        }
    }

    private static void drawVolcano(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        Path path = new Path();
        float f5 = 13.0f * f3;
        path.moveTo(f - f5, f2);
        float f6 = 2.2f * f3;
        float f7 = f - f6;
        float f8 = f3 * 10.0f;
        float f9 = f2 - f8;
        path.lineTo(f7, f9);
        path.lineTo(f6 + f, f9);
        path.lineTo(f5 + f, f2);
        path.close();
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(path, paint);
        rect(canvas, paint, i2, f7, f2 - (10.4f * f3), f3 * 4.4f, f3 * 0.7f);
        float f10 = f3 * 2.6f;
        tri(canvas, paint, i2, f - (0.5f * f3), f9, f + (f3 * 0.9f), f9, f + f10, f2 - (3.5f * f3));
        float f11 = f3 * 8.0f;
        texture(canvas, paint, tone(i, 1.35f), f - f8, f2 - f11, f3 * 20.0f, f11, 12, f3);
        paint.setColor(-4668724);
        paint.setStyle(Paint.Style.FILL);
        for (int i3 = 0; i3 < 5; i3++) {
            paint.setAlpha(120 - (i3 * 18));
            float f12 = i3;
            canvas.drawCircle((((1.5f * f12) + 0.8f) * f3) + f, f2 - (((0.75f * f12) + 11.2f) * f3), ((f12 * 0.42f) + 0.9f) * f3, paint);
        }
        paint.setAlpha(255);
        if (f4 > 0.3f) {
            paint.setColor(-34262);
            paint.setAlpha(Math.round(90.0f * f4));
            canvas.drawCircle(f, f2 - (10.2f * f3), f10, paint);
            paint.setAlpha(255);
        }
        palm(canvas, paint, f - (11.0f * f3), f2, f3 * 6.0f, i, i, 1);
        palm(canvas, paint, f + (11.5f * f3), f2, f3 * 5.0f, i, i, -1);
    }

    private static void drawGeyser(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        float f5 = f3 * 7.0f;
        float f6 = f - f5;
        canvas.drawOval(f6, f2 - (2.4f * f3), f + f5, f2 + (0.6f * f3), paint);
        paint.setColor(-2298892);
        Path path = new Path();
        float f7 = f3 * 1.1f;
        float f8 = f2 - (1.8f * f3);
        path.moveTo(f - f7, f8);
        float f9 = 2.6f * f3;
        float f10 = f3 * 8.0f;
        float f11 = f2 - f10;
        path.quadTo(f - f9, f11, f, f2 - (12.5f * f3));
        path.quadTo(f9 + f, f11, f + f7, f8);
        path.close();
        canvas.drawPath(path, paint);
        for (int i3 = 0; i3 < 6; i3++) {
            canvas.drawCircle(((((i3 * 37) % 9) - 4) * 0.9f * f3) + f, f2 - ((((i3 * 29) % 5) + 9) * f3), f3 * 0.4f, paint);
        }
        paint.setColor(-1379592);
        paint.setStyle(Paint.Style.FILL);
        for (int i4 = 0; i4 < 4; i4++) {
            paint.setAlpha(150 - (i4 * 28));
            float f12 = i4;
            canvas.drawCircle(((f12 - 1.5f) * 1.7f * f3) + f, f2 - ((((i4 % 2) * 0.7f) + 12.6f) * f3), ((f12 * 0.3f) + 1.5f) * f3, paint);
        }
        paint.setAlpha(255);
        float f13 = f3 * 8.5f;
        float f14 = f3 * 0.45f;
        rect(canvas, paint, shade(-2578336, f4), f - f13, f2 - (f3 * 0.7f), f3 * 17.0f, f14);
        float f15 = f3 * 14.0f;
        rect(canvas, paint, shade(-4883896, f4), f6, f2 - (1.15f * f3), f15, f14);
        rect(canvas, paint, tone(i, 0.75f), f - f15, f2 - (0.55f * f3), f5, f3 * 0.35f);
        int iShade = shade(-12964316, f4);
        paint.setColor(iShade);
        canvas.drawOval(f + (8.2f * f3), f2 - (2.3f * f3), f + (11.6f * f3), f2 - (f3 * 0.9f), paint);
        canvas.drawCircle(f + f13, f2 - (f3 * 1.7f), 0.85f * f3, paint);
        float f16 = f2 - f7;
        float f17 = f3 * 0.4f;
        rect(canvas, paint, iShade, f + (8.7f * f3), f16, f17, f7);
        rect(canvas, paint, iShade, f + (10.9f * f3), f16, f17, f7);
        float f18 = f3 * 10.0f;
        pineTree(canvas, paint, f - f18, f2, f5, i2);
        pineTree(canvas, paint, f + f18, f2, f10, i2);
    }

    private static void pineTree(Canvas canvas, Paint paint, float f, float f2, float f3, int i) {
        float f4 = f3 * 0.18f;
        rect(canvas, paint, i, f - (0.03f * f3), f2 - f4, f3 * 0.06f, f4);
        for (int i2 = 0; i2 < 3; i2++) {
            float f5 = i2;
            float f6 = f2 - (((0.26f * f5) + 0.12f) * f3);
            float f7 = f3 * (0.3f - (f5 * 0.07f));
            tri(canvas, paint, i, f - f7, f6, f + f7, f6, f, f6 - (0.42f * f3));
        }
    }

    private static void drawHalfDome(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        Path path = new Path();
        float f5 = 11.0f * f3;
        float f6 = f - f5;
        path.moveTo(f6, f2);
        float f7 = f3 * 3.0f;
        float f8 = f - f7;
        float f9 = f2 - f5;
        path.lineTo(f8, f9);
        float f10 = 6.0f * f3;
        float f11 = f3 * 12.5f;
        path.quadTo(f + f10, f2 - f11, f + (8.0f * f3), f2 - f10);
        path.lineTo(f + f5, f2);
        path.close();
        paint.setColor(tone(i, 1.08f));
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(path, paint);
        Path path2 = new Path();
        path2.moveTo(f6, f2);
        path2.lineTo(f8, f9);
        path2.lineTo(f - (0.5f * f3), f2 - (11.6f * f3));
        path2.lineTo(f - (4.5f * f3), f2);
        path2.close();
        paint.setColor(tone(i, 0.66f));
        canvas.drawPath(path2, paint);
        for (int i3 = 0; i3 < 3; i3++) {
            paint.setColor(tone(i, 0.85f));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(0.22f * f3);
            Path path3 = new Path();
            float f12 = i3;
            float f13 = 2.2f * f12;
            path3.moveTo(f + ((f13 + 1.0f) * f3), f2 - (1.0f * f3));
            path3.quadTo(f + ((f13 + 3.5f) * f3), f2 - (7.0f * f3), f + (((f12 * 1.6f) + 2.0f) * f3), f2 - (11.4f * f3));
            canvas.drawPath(path3, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        float f14 = f3 * 6.5f;
        line(canvas, paint, shade(-4203284, f4), f - (8.6f * f3), f2 - f14, f - (9.4f * f3), f2, f3 * 0.3f);
        texture(canvas, paint, tone(i, 0.8f), f6, f2 - f7, f3 * 22.0f, f7, 10, f3);
        pineTree(canvas, paint, f - f11, f2, f3 * 7.5f, i2);
        pineTree(canvas, paint, f + f11, f2, f14, i2);
    }

    private static void drawPeaks(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4, float f5) {
        float[][] fArr = {new float[]{-14.0f, 8.0f}, new float[]{-6.0f, 12.5f}, new float[]{3.0f, 10.0f}, new float[]{11.0f, 7.5f}};
        int i2 = 0;
        int i3 = 0;
        while (i3 < 4) {
            float[] fArr2 = fArr[i3];
            int i4 = i2 + 1;
            tri(canvas, paint, tone(i, (i4 * 0.09f) + 0.85f), f + ((fArr2[0] - 7.0f) * f3), f2, f + ((fArr2[0] + 7.0f) * f3), f2, f + (fArr2[0] * f3), f2 - (fArr2[1] * f3));
            tri(canvas, paint, tone(i, 0.68f), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), f + ((fArr2[0] + 7.0f) * f3), f2, f + ((fArr2[0] + 1.2f) * f3), f2);
            float f6 = f3 * 0.18f;
            line(canvas, paint, tone(i, 1.3f), f + (fArr2[0] * f3), f2 - (fArr2[1] * 0.92f), f + ((fArr2[0] - 3.4f) * f3), f2 - (fArr2[1] * 0.35f), f6);
            line(canvas, paint, tone(i, 1.2f), f + (fArr2[0] * f3), f2 - (fArr2[1] * 0.85f), f + ((fArr2[0] + 3.8f) * f3), f2 - (fArr2[1] * 0.3f), f6);
            float f7 = (f4 * 0.18f) + 0.22f;
            float f8 = 7.0f * f7;
            float f9 = 1.0f - f7;
            tri(canvas, paint, -1511690, f + ((fArr2[0] - f8) * f3), f2 - ((fArr2[1] * f9) * f3), f + ((fArr2[0] + f8) * f3), f2 - ((fArr2[1] * f9) * f3), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3));
            i3++;
            i2 = i4;
        }
        for (int i5 = 0; i5 < 9; i5++) {
            pineTree(canvas, paint, f + (((i5 * 3.8f) - 15.0f) * f3), f2, (((i5 * 29) % 3) + 3.2f) * f3, shade(-14793168, f5));
        }
        float f10 = f3 * 1.9f;
        float f11 = f2 - f10;
        rect(canvas, paint, shade(-9549266, f5), f + (5.6f * f3), f11, f3 * 3.2f, f10);
        tri(canvas, paint, shade(-11914208, f5), f + (5.3f * f3), f11, f + (9.1f * f3), f11, f + (7.2f * f3), f2 - (3.1f * f3));
        window(canvas, paint, f + (6.7f * f3), f2 - (1.5f * f3), f3 * 0.75f, f3 * 0.8f, f5, 139);
        paint.setColor(-3616036);
        paint.setStyle(Paint.Style.FILL);
        for (int i6 = 0; i6 < 3; i6++) {
            paint.setAlpha(110 - (i6 * 30));
            float f12 = i6;
            canvas.drawCircle(f + (((0.55f * f12) + 8.3f) * f3), f2 - (((f12 * 0.8f) + 3.4f) * f3), ((f12 * 0.2f) + 0.42f) * f3, paint);
        }
        paint.setAlpha(255);
    }

    private static void drawForest(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        for (int i3 = 0; i3 < 6; i3++) {
            pineTree(canvas, paint, f + (((i3 * 5.4f) - 14.0f) * f3), f2, (((i3 * 23) % 4) + 9.5f) * f3, tone(i, 1.45f));
        }
        for (int i4 = 0; i4 < 7; i4++) {
            float f5 = f + (((i4 * 4.3f) - 13.0f) * f3);
            float f6 = (((i4 * 31) % 5) + 7) * f3;
            if (i4 % 2 == 0) {
                pineTree(canvas, paint, f5, f2, f6, i);
            } else {
                float f7 = 0.45f * f6;
                float f8 = f2 - f7;
                rect(canvas, paint, i, f5 - (0.25f * f3), f8, f3 * 0.5f, f7);
                paint.setColor(i2);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(f5, f2 - (0.72f * f6), 0.3f * f6, paint);
                float f9 = f6 * 0.2f;
                float f10 = f2 - (0.55f * f6);
                canvas.drawCircle(f5 - f9, f10, f9, paint);
                canvas.drawCircle(f5 + f9, f10, f9, paint);
                float f11 = f6 * 0.22f;
                float f12 = f2 - (f6 * 0.66f);
                float f13 = f3 * 0.2f;
                line(canvas, paint, i, f5, f8, f5 - f11, f12, f13);
                line(canvas, paint, i, f5, f8, f5 + f11, f12, f13);
            }
        }
        for (int i5 = 0; i5 < 8; i5++) {
            float f14 = f + (((i5 * 3.9f) - 14.0f) * f3);
            paint.setColor(tone(i2, 0.8f));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawOval(f14, f2 - (1.1f * f3), f14 + (2.2f * f3), f2, paint);
        }
        if (f4 > 0.45f) {
            paint.setColor(-5750);
            for (int i6 = 0; i6 < 10; i6++) {
                int i7 = i6 * 53;
                paint.setAlpha((i7 % Voicemail.MAX_SECONDS) + Voicemail.MAX_SECONDS);
                canvas.drawCircle(f + (((i7 % 26) - 13) * f3), f2 - ((((i7 / 26) % 5) + 1.5f) * f3), 0.17f * f3, paint);
            }
            paint.setAlpha(255);
        }
    }

    private static void drawPlains(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float f5 = f3 * 9.0f;
        float f6 = f - f5;
        float f7 = f3 * 5.0f;
        float f8 = f2 - f7;
        float f9 = f3 * 8.0f;
        rect(canvas, paint, i, f6, f8, f9, f7);
        float f10 = f3 * 9.6f;
        float f11 = f3 * 0.4f;
        float f12 = f - f11;
        float f13 = f - f7;
        float f14 = f2 - f9;
        tri(canvas, paint, i2, f - f10, f8, f12, f8, f13, f14);
        tri(canvas, paint, tone(i2, 0.8f), f13, f14, f12, f8, f13, f8);
        float f15 = f - (6.2f * f3);
        float f16 = f3 * 3.4f;
        float f17 = f2 - f16;
        rect(canvas, paint, -1514796, f15, f17, f3 * 2.4f, f16);
        float f18 = f - (3.8f * f3);
        float f19 = f3 * 0.22f;
        line(canvas, paint, i, f15, f17, f18, f2, f19);
        line(canvas, paint, i, f15, f2, f18, f17, f19);
        float f20 = f3 * 0.9f;
        window(canvas, paint, f - (5.45f * f3), f2 - (6.3f * f3), f20, f20, f4, 149);
        texture(canvas, paint, tone(i, 0.75f), f6, f8, f9, f7, 8, f3);
        float f21 = f3 * 0.5f;
        float f22 = f + f21;
        float f23 = f3 * 8.5f;
        float f24 = f3 * 2.6f;
        rect(canvas, paint, i2, f22, f2 - f23, f24, f23);
        paint.setColor(i2);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawOval(f22, f2 - f10, f + (3.1f * f3), f2 - (8.2f * f3), paint);
        float f25 = f + f5;
        float f26 = f2 - (10.5f * f3);
        float f27 = f3 * 2.2f;
        float f28 = f3 * 0.35f;
        line(canvas, paint, i2, f25 - f27, f2, f25, f26, f28);
        line(canvas, paint, i2, f25 + f27, f2, f25, f26, f28);
        int i3 = 0;
        while (i3 < 8) {
            double d = ((((double) i3) * 3.141592653589793d) / 4.0d) + 0.4d;
            line(canvas, paint, i2, f25, f26, f25 + (((float) Math.cos(d)) * 2.6f * f3), f26 + (((float) Math.sin(d)) * 2.6f * f3), f3 * 0.3f);
            int i4 = i3 + 1;
            double d2 = ((((double) i4) * 3.141592653589793d) / 4.0d) + 0.4d;
            line(canvas, paint, tone(i2, 0.8f), (((float) Math.cos(d)) * 2.6f * f3) + f25, f26 + (((float) Math.sin(d)) * 2.6f * f3), (((float) Math.cos(d2)) * 2.6f * f3) + f25, f26 + (((float) Math.sin(d2)) * 2.6f * f3), f3 * 0.14f);
            i3 = i4;
        }
        float f29 = f25 + f24;
        tri(canvas, paint, i, f25 + f11, f26 - f21, f29, f26 - (1.1f * f3), f29, f26 + f11);
        float f30 = 1.5f * f3;
        float f31 = f2 - (3.6f * f3);
        line(canvas, paint, tone(i2, 0.8f), f25 - f30, f31, f25 + f30, f31, f3 * 0.18f);
        for (int i5 = 0; i5 < 5; i5++) {
            float f32 = f3 * 1.7f;
            rect(canvas, paint, tone(i2, 0.85f), f + (((i5 * 3.4f) - 14.0f) * f3), f2 - f32, f3 * 0.32f, f32);
        }
        float f33 = f - (14.0f * f3);
        float f34 = f2 - (1.45f * f3);
        float f35 = f - f21;
        float f36 = f3 * 0.16f;
        line(canvas, paint, tone(i2, 0.85f), f33, f34, f35, f34, f36);
        float f37 = f2 - (f3 * 0.8f);
        line(canvas, paint, tone(i2, 0.85f), f33, f37, f35, f37, f36);
        float[] fArr = {4.2f, 13.2f};
        for (int i6 = 0; i6 < 2; i6++) {
            float f38 = fArr[i6];
            paint.setColor(shade(-2575266, f4));
            paint.setStyle(Paint.Style.FILL);
            float f39 = f + (f38 * f3);
            float f40 = f3 * 0.85f;
            float f41 = f2 - f40;
            canvas.drawCircle(f39, f41, f40, paint);
            paint.setColor(shade(-4878530, f4));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(f36);
            canvas.drawCircle(f39, f41, f21, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }

    private static void drawCanyon(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float[][] fArr = {new float[]{-16.0f, 10.0f, 12.0f}, new float[]{-9.0f, 7.5f, 10.0f}, new float[]{-3.0f, 5.0f, 9.0f}, new float[]{4.0f, 7.5f, 10.0f}, new float[]{10.0f, 10.0f, 8.0f}};
        int[] iArr = {i, i2, i, i2, i};
        for (int i3 = 0; i3 < 5; i3++) {
            float[] fArr2 = fArr[i3];
            rect(canvas, paint, iArr[i3], f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, fArr2[1] * f3);
            for (int i4 = 1; i4 <= 3; i4++) {
                rect(canvas, paint, tone(iArr[i3], i4 % 2 == 0 ? 0.82f : 1.14f), f + (fArr2[0] * f3), f2 - (((fArr2[1] * f3) * i4) / 4.0f), fArr2[2] * f3, f3 * 0.34f);
            }
            texture(canvas, paint, tone(iArr[i3], 0.7f), f + (fArr2[0] * f3), f2 - (fArr2[1] * f3), fArr2[2] * f3, fArr2[1] * f3, 9, f3);
            rect(canvas, paint, tone(iArr[i3], 0.62f), f + (((fArr2[0] + fArr2[2]) - 1.1f) * f3), f2 - (fArr2[1] * f3), f3 * 1.1f, fArr2[1] * f3);
        }
        float f5 = f3 * 0.6f;
        rect(canvas, paint, shade(-12681586, f4), f - (2.6f * f3), f2 - f5, f3 * 5.2f, f5);
        float f6 = f + (6.5f * f3);
        float f7 = f2 - (12.6f * f3);
        float f8 = f3 * 1.5f;
        float f9 = f7 + (0.35f * f3);
        float f10 = f3 * 0.3f;
        line(canvas, paint, shade(-14013902, f4), f6 - f8, f9, f6, f7, f10);
        line(canvas, paint, shade(-14013902, f4), f6, f7, f6 + f8, f9, f10);
    }

    private static void drawStatue(Canvas canvas, Paint paint, float f, float f2, float f3, int i, float f4) {
        float f5 = f3 * 3.4f;
        float f6 = f2 - f5;
        rect(canvas, paint, i, f - (2.4f * f3), f6, f3 * 4.8f, f5);
        Path path = new Path();
        float f7 = 1.9f * f3;
        path.moveTo(f - f7, f6);
        float f8 = f3 * 0.8f;
        float f9 = f2 - (9.6f * f3);
        path.lineTo(f - f8, f9);
        path.lineTo(f + f8, f9);
        path.lineTo(f7 + f, f6);
        path.close();
        paint.setColor(i);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawPath(path, paint);
        canvas.drawCircle(f, f2 - (10.3f * f3), f3 * 0.85f, paint);
        for (int i2 = -2; i2 <= 2; i2++) {
            float f10 = i2;
            line(canvas, paint, i, f + (0.42f * f10 * f3), f2 - (11.0f * f3), f + (f10 * 0.62f * f3), f2 - (12.1f * f3), f3 * 0.24f);
        }
        float f11 = f3 * 0.7f;
        float f12 = f3 * 2.6f;
        float f13 = f3 * 0.55f;
        line(canvas, paint, i, f + f11, f2 - (9.4f * f3), f + f12, f2 - (12.2f * f3), f13);
        paint.setColor(-9846);
        float f14 = f + (2.8f * f3);
        float f15 = f2 - (12.7f * f3);
        canvas.drawCircle(f14, f15, f13, paint);
        float f16 = f - f11;
        float f17 = f2 - (9.2f * f3);
        line(canvas, paint, i, f16, f17, f - (2.2f * f3), f2 - (7.4f * f3), f13);
        for (int i3 = -2; i3 <= 2; i3++) {
            float f18 = i3;
            line(canvas, paint, tone(i, 0.7f), f + (f18 * 0.55f * f3), f17, f + (f18 * 0.85f * f3), f2 - (3.6f * f3), f3 * 0.18f);
        }
        float f19 = f3 * 1.7f;
        rect(canvas, paint, tone(i, 1.2f), f - (3.1f * f3), f2 - (8.3f * f3), f3 * 1.3f, f19);
        float f20 = f2 - f12;
        float f21 = f3 * 0.6f;
        window(canvas, paint, f - (1.5f * f3), f20, f21, f8, f4, 151);
        float f22 = f3 * 0.9f;
        window(canvas, paint, f + f22, f20, f21, f8, f4, 157);
        float f23 = 5.2f * f3;
        float f24 = f2 - (1.1f * f3);
        tri(canvas, paint, tone(i, 0.75f), f - f23, f2, f + f23, f2, f, f24);
        if (f4 > 0.3f) {
            paint.setColor(-9846);
            paint.setAlpha(Math.round(80.0f * f4));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(f14, f15, f19, paint);
            paint.setAlpha(255);
        }
        rect(canvas, paint, shade(-7714258, f4), f + (7.5f * f3), f24, f3 * 4.6f, f22);
        rect(canvas, paint, -1514796, f + (8.1f * f3), f2 - (2.0f * f3), f3 * 3.2f, f22);
        float f25 = f2 - (1.85f * f3);
        window(canvas, paint, f + (8.7f * f3), f25, f13, f13, f4, 163);
        window(canvas, paint, f + (9.9f * f3), f25, f13, f13, f4, 167);
    }

    private static void drawBayou(Canvas canvas, Paint paint, float f, float f2, float f3, int i, int i2, float f4) {
        float[][] fArr = {new float[]{-8.0f, 9.0f}, new float[]{2.0f, 11.0f}, new float[]{10.0f, 8.0f}};
        int i3 = 0;
        while (true) {
            int i4 = 3;
            if (i3 >= 3) {
                break;
            }
            float[] fArr2 = fArr[i3];
            float f5 = f + (fArr2[0] * f3);
            float f6 = fArr2[1] * f3;
            float f7 = f6 * 0.5f;
            float f8 = f2 - f7;
            rect(canvas, paint, i, f5 - (f3 * 0.4f), f8, f3 * 0.8f, f7);
            paint.setColor(i2);
            paint.setStyle(Paint.Style.FILL);
            float f9 = 0.48f * f6;
            canvas.drawOval(f5 - f9, f2 - f6, f5 + f9, f2 - f9, paint);
            paint.setColor(i);
            int i5 = 0;
            while (i5 < 9) {
                float f10 = f5 + (((i5 * 0.1f) - 0.4f) * f6);
                float f11 = f2 - (0.58f * f6);
                float f12 = f3 * 0.15f;
                line(canvas, paint, tone(i2, 0.75f), f10, f11, f10 + f12, f11 + (((((i5 * 29) % i4) * 0.07f) + 0.2f) * f6), f12);
                i5++;
                i4 = i4;
            }
            float f13 = f6 * 0.34f;
            float f14 = f2 - (f6 * 0.72f);
            float f15 = f3 * 0.3f;
            line(canvas, paint, i, f5, f8, f5 - f13, f14, f15);
            line(canvas, paint, i, f5, f8, f5 + f13, f14, f15);
            i3++;
        }
        for (int i6 = 0; i6 < 6; i6++) {
            float f16 = f + (((i6 * 5.2f) - 13.0f) * f3);
            tri(canvas, paint, i, f16, f2, f16 + (f3 * 0.8f), f2, f16 + (f3 * 0.4f), f2 - (1.2f * f3));
        }
        float f17 = f2 - (3.6f * f3);
        float f18 = f3 * 2.6f;
        rect(canvas, paint, shade(-8758722, f4), f - (4.6f * f3), f17, f3 * 4.4f, f18);
        tri(canvas, paint, shade(-11650520, f4), f - (5.0f * f3), f17, f + (f3 * 0.2f), f17, f - (2.4f * f3), f2 - (5.1f * f3));
        float f19 = f - (4.2f * f3);
        float f20 = f2 - (1.0f * f3);
        float f21 = f3 * 0.25f;
        line(canvas, paint, i, f19, f2, f19, f20, f21);
        float f22 = f - (0.6f * f3);
        line(canvas, paint, i, f22, f2, f22, f20, f21);
        float f23 = f2 - (3.1f * f3);
        window(canvas, paint, f - (3.2f * f3), f23, f3 * 0.85f, f3 * 0.95f, f4, 173);
        if (f4 > 0.35f) {
            paint.setColor(-9846);
            paint.setAlpha(Math.round(70.0f * f4));
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(f - (2.8f * f3), f2 - f18, 1.9f * f3, paint);
            paint.setAlpha(255);
        }
        paint.setColor(-855832);
        paint.setStyle(Paint.Style.FILL);
        float f24 = f2 - (1.3f * f3);
        canvas.drawOval(f + (12.6f * f3), f2 - (2.2f * f3), f + (14.3f * f3), f24, paint);
        line(canvas, paint, -855832, f + (14.1f * f3), f2 - (2.0f * f3), f + (14.7f * f3), f23, f3 * 0.28f);
        float f25 = f + (13.4f * f3);
        line(canvas, paint, i, f25, f2, f25, f24, f3 * 0.14f);
    }
}
