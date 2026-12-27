/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.net.ssl.HttpsURLConnection;
import org.bouncycastle.asn1.eac.EACTags;
import org.json.JSONObject;

public final class SkyWeather {
    public static final int CLEAR = 1;
    public static final int CLOUDY = 3;
    public static final int FOG = 4;
    private static final long MAX_AGE_MS = 10800000;
    public static final int NONE = 0;
    public static final int PARTLY = 2;
    private static final String PREFS = "sky_weather";
    public static final int RAIN = 5;
    private static final long REFRESH_MS = 900000;
    private static final long RETRY_MS = 300000;
    public static final int SNOW = 6;
    public static final int THUNDER = 7;
    private static volatile Snapshot current;
    private static final AtomicBoolean fetching = new AtomicBoolean(false);
    private static volatile long lastAttemptMs;
    private static volatile boolean locationUnavailable;

    private SkyWeather() {
    }

    public static final class Snapshot {
        public final int cloudCover;
        public final int code;
        public final int condition;
        public final long fetchedAtMs;
        public final float precipMm;
        public final float tempC;
        public final float windKmh;

        Snapshot(int i, int i2, int i3, float f, float f2, float f3, long j) {
            this.condition = i;
            this.code = i2;
            this.cloudCover = i3;
            this.precipMm = f;
            this.windKmh = f2;
            this.tempC = f3;
            this.fetchedAtMs = j;
        }

        public String label() {
            switch (this.condition) {
                case 1:
                    return "Clear";
                case 2:
                    return "Partly cloudy";
                case 3:
                    return "Overcast";
                case 4:
                    return "Fog";
                case 5:
                    return "Rain";
                case 6:
                    return "Snow";
                case 7:
                    return "Thunderstorm";
                default:
                    return "No weather";
            }
        }
    }

    public static Snapshot current(Context context) {
        Snapshot snapshotLoadCache = current;
        if (snapshotLoadCache == null && context != null) {
            snapshotLoadCache = loadCache(context);
            current = snapshotLoadCache;
        }
        if (snapshotLoadCache == null || System.currentTimeMillis() - snapshotLoadCache.fetchedAtMs > MAX_AGE_MS) {
            return null;
        }
        return snapshotLoadCache;
    }

    public static void pollOnUnlock(Context context, Runnable runnable) {
        ensureFresh(context, runnable);
    }

    public static void forceRefresh(Context context, Runnable runnable) {
        fetchNow(context, runnable, true);
    }

    public static void ensureFresh(Context context, Runnable runnable) {
        fetchNow(context, runnable, false);
    }

    private static void fetchNow(Context context, final Runnable runnable, boolean z) {
        Snapshot snapshotCurrent;
        if (context == null) {
            return;
        }
        long jCurrentTimeMillis = System.currentTimeMillis();
        if ((z || (((snapshotCurrent = current(context)) == null || jCurrentTimeMillis - snapshotCurrent.fetchedAtMs >= 900000) && jCurrentTimeMillis - lastAttemptMs >= 300000)) && fetching.compareAndSet(false, true)) {
            lastAttemptMs = jCurrentTimeMillis;
            final Context applicationContext = context.getApplicationContext();
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.SkyWeather$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    SkyWeather.lambda$fetchNow$0(applicationContext, runnable);
                }
            }, "sky-weather");
            thread.setDaemon(true);
            thread.start();
        }
    }

    static /* synthetic */ void lambda$fetchNow$0(Context context, Runnable runnable) {
        try {
            Snapshot snapshotFetch = fetch(context);
            if (snapshotFetch != null) {
                current = snapshotFetch;
                saveCache(context, snapshotFetch);
                if (runnable != null) {
                    runnable.run();
                }
            }
        } catch (Throwable th) {
        }
        fetching.set(false);
    }

    public static String describe(Context context) {
        String str;
        String str2;
        Snapshot snapshotCurrent = current(context);
        if (snapshotCurrent != null) {
            long jMax = Math.max(0L, (System.currentTimeMillis() - snapshotCurrent.fetchedAtMs) / 60000);
            String lowerCase = snapshotCurrent.label().toLowerCase(Locale.US);
            String str3 = "";
            if (Float.isNaN(snapshotCurrent.tempC)) {
                str = "";
            } else {
                str = ", " + Backgrounds.formatTemp(context, snapshotCurrent.tempC) + " outside";
            }
            if (snapshotCurrent.cloudCover >= 0) {
                str3 = ", " + snapshotCurrent.cloudCover + "% cloud cover";
            }
            if (jMax == 0) {
                str2 = "just now";
            } else {
                str2 = jMax + (jMax == 1 ? " minute" : " minutes") + " ago";
            }
            return "Weather right now: " + lowerCase + str + str3 + " (checked " + str2 + "; scene data polls once per unlock, so this can be stale between unlocks).";
        }
        if (!locationGranted(context)) {
            return "Weather is not showing right now: Control does not have location permission, and the sky never asks for it. If you grant location to Control for another feature, the weather will start appearing here on its own.";
        }
        if (locationUnavailable) {
            return "Weather is not showing right now: Android has no recent location fix to ask about, so the scene is drawn without weather until one exists.";
        }
        return "Weather is not showing right now — no reading yet (offline, or the first check has not finished). The scene is drawn without weather until one arrives.";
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

    private static Snapshot fetch(Context context) throws Exception {
        Location locationLastKnown = lastKnown(context);
        if (locationLastKnown == null) {
            locationUnavailable = true;
            return null;
        }
        locationUnavailable = false;
        HttpsURLConnection httpsURLConnection = (HttpsURLConnection) new URL("https://api.open-meteo.com/v1/forecast?latitude=" + (Math.round(locationLastKnown.getLatitude() * 100.0d) / 100.0d) + "&longitude=" + (Math.round(locationLastKnown.getLongitude() * 100.0d) / 100.0d) + "&current=temperature_2m,weather_code,cloud_cover,precipitation,wind_speed_10m&timezone=auto").openConnection();
        try {
            httpsURLConnection.setConnectTimeout(8000);
            httpsURLConnection.setReadTimeout(8000);
            httpsURLConnection.setRequestProperty("Accept", "application/json");
            if (httpsURLConnection.getResponseCode() != 200) {
                httpsURLConnection.disconnect();
                return null;
            }
            StringBuilder sb = new StringBuilder();
            InputStream inputStream = httpsURLConnection.getInputStream();
            try {
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
                try {
                    char[] cArr = new char[4096];
                    do {
                        int i = bufferedReader.read(cArr);
                        if (i < 0) {
                            break;
                        }
                        sb.append(cArr, 0, i);
                    } while (sb.length() <= 64000);
                    bufferedReader.close();
                    if (inputStream != null) {
                        inputStream.close();
                    }
                    JSONObject jSONObjectOptJSONObject = new JSONObject(sb.toString()).optJSONObject("current");
                    if (jSONObjectOptJSONObject != null && jSONObjectOptJSONObject.has("weather_code")) {
                        int iOptInt = jSONObjectOptJSONObject.optInt("weather_code", -1);
                        int iOptInt2 = jSONObjectOptJSONObject.has(SceneStats.CLOUD_COVER) ? jSONObjectOptJSONObject.optInt(SceneStats.CLOUD_COVER, -1) : -1;
                        Snapshot snapshot = new Snapshot(conditionForCode(iOptInt, iOptInt2), iOptInt, iOptInt2, (float) jSONObjectOptJSONObject.optDouble("precipitation", 0.0d), (float) jSONObjectOptJSONObject.optDouble("wind_speed_10m", 0.0d), jSONObjectOptJSONObject.has("temperature_2m") ? (float) jSONObjectOptJSONObject.optDouble("temperature_2m", Double.NaN) : Float.NaN, System.currentTimeMillis());
                        httpsURLConnection.disconnect();
                        return snapshot;
                    }
                    httpsURLConnection.disconnect();
                    return null;
                } catch (Throwable th) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                if (inputStream != null) {
                    try {
                        inputStream.close();
                    } catch (Throwable th4) {
                        th3.addSuppressed(th4);
                    }
                }
                throw th3;
            }
        } catch (Throwable th5) {
            httpsURLConnection.disconnect();
            throw th5;
        }
    }

    static int conditionForCode(int i, int i2) {
        switch (i) {
            case 0:
                return 1;
            case 1:
                return i2 >= 60 ? 2 : 1;
            case 2:
                return 2;
            case 3:
                return 3;
            case EACTags.LANGUAGE_PREFERENCES /* 45 */:
            case 48:
                return 4;
            case EACTags.TRANSACTION_DATE /* 51 */:
            case 53:
            case 55:
            case 56:
            case 57:
            case 61:
            case 63:
            case EACTags.ELEMENT_LIST /* 65 */:
            case EACTags.ADDRESS /* 66 */:
            case 67:
            case EACTags.UNIFORM_RESOURCE_LOCATOR /* 80 */:
            case EACTags.ANSWER_TO_RESET /* 81 */:
            case EACTags.HISTORICAL_BYTES /* 82 */:
                return 5;
            case EACTags.MESSAGE_REFERENCE /* 71 */:
            case 73:
            case 75:
            case EACTags.INTEGRATED_CIRCUIT_MANUFACTURER_ID /* 77 */:
            case 85:
            case 86:
                return 6;
            case 95:
            case 96:
            case 99:
                return 7;
            default:
                if (i2 >= 85) {
                    return 3;
                }
                return i2 >= 35 ? 2 : 1;
        }
    }

    private static Snapshot loadCache(Context context) {
        try {
            SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS, 0);
            long j = sharedPreferences.getLong("fetchedAt", 0L);
            if (j <= 0) {
                return null;
            }
            int i = sharedPreferences.getInt("code", -1);
            int i2 = sharedPreferences.getInt("cloud", -1);
            return new Snapshot(conditionForCode(i, i2), i, i2, sharedPreferences.getFloat("precip", SkyCycle.ICE_SOLID_C), sharedPreferences.getFloat("wind", SkyCycle.ICE_SOLID_C), sharedPreferences.getFloat("tempC", Float.NaN), j);
        } catch (Throwable th) {
            return null;
        }
    }

    private static void saveCache(Context context, Snapshot snapshot) {
        try {
            context.getSharedPreferences(PREFS, 0).edit().putInt("code", snapshot.code).putInt("cloud", snapshot.cloudCover).putFloat("precip", snapshot.precipMm).putFloat("wind", snapshot.windKmh).putFloat("tempC", snapshot.tempC).putLong("fetchedAt", snapshot.fetchedAtMs).apply();
        } catch (Throwable th) {
        }
    }
}
