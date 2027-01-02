package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** 3.371 (Tim): location-based dynamic
 *  landmark themes from a new GitHub
 *  themes repo, downloaded whenever the
 *  app updates. Manifest client + cache
 *  + bundled fallback; scenes generate
 *  dynamically from kind/seed/detail in
 *  SkyLandmark. Repo prepared locally
 *  (workspace/projects/control-themes),
 *  not pushed unasked; until it exists
 *  the download fails soft to cache /
 *  bundled manifest. */
public final class ThemePack371 {
    public static final String MARKER =
            "theme-pack-github-3.371";
    public static final String MANIFEST_URL =
            "https://raw.githubusercontent.com/"
            + "doeyeknow/ControlThemes/main/"
            + "themes.json";
    private static final String PREFS =
            "theme_pack_371";
    private static volatile Map<String, Entry>
            cache371;
    private static volatile boolean
            fetching371;

    public static final class Entry {
        public String id;
        public String label;
        public int kind;
        public int seed;
        public int accent;
    }

    private ThemePack371() {
    }

    static int kindOf(String kind) {
        if (kind == null) return 0;
        switch (kind) {
            case "adobe": return 1;
            case "gorge": return 2;
            case "mesa": return 3;
            case "saguaro": return 4;
            case "lighthouse": return 5;
            case "skyline": return 6;
            case "arch": return 7;
            case "monument": return 8;
            case "needle": return 9;
            case "golden": return 10;
            case "palm": return 11;
            case "volcano": return 12;
            case "geyser": return 13;
            case "halfdome": return 14;
            case "peaks": return 15;
            case "forest": return 16;
            case "plains": return 17;
            case "canyon": return 18;
            case "statue": return 19;
            case "bayou": return 20;
            case "arches": return 21;
            default: return 0;
        }
    }

    private static File cacheFile(Context c) {
        File dir = new File(c.getFilesDir(),
                "theme-pack");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "themes.json");
    }

    private static String readAll(
            InputStream in) throws Exception {
        ByteArrayOutputStream out =
                new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
            if (out.size() > 512 * 1024) {
                throw new IllegalStateException(
                        "manifest too large");
            }
        }
        return out.toString("UTF-8");
    }

    static Map<String, Entry> parse(
            String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (root.optInt("schema", 0) != 1) {
            throw new IllegalStateException(
                    "schema");
        }
        JSONArray arr = root.getJSONArray(
                "themes");
        Map<String, Entry> map =
                new LinkedHashMap<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            Entry e = new Entry();
            e.id = o.optString("id", "");
            e.label = o.optString("label", e.id);
            e.kind = kindOf(o.optString(
                    "kind", ""));
            e.seed = o.optInt("seed", 0);
            String accent = o.optString(
                    "accent", "");
            try {
                e.accent = accent.isEmpty() ? 0
                        : (int) Long.parseLong(
                                accent.replace("#", ""),
                                16) | 0xff000000;
            } catch (Throwable ignored) {
                e.accent = 0;
            }
            if (!e.id.isEmpty() && e.kind != 0
                    && !map.containsKey(e.id)) {
                map.put(e.id, e);
            }
        }
        if (map.isEmpty()) {
            throw new IllegalStateException(
                    "empty");
        }
        return map;
    }

    /** Cached/downloaded pack, else bundled
     *  asset, else empty (built-in catalog
     *  still works). */
    public static Map<String, Entry> entries(
            Context c) {
        Map<String, Entry> m = cache371;
        if (m != null) return m;
        if (c == null) {
            return new LinkedHashMap<>();
        }
        try {
            File f = cacheFile(c);
            if (f.exists()) {
                m = parse(readAll(
                        new FileInputStream(f)));
                cache371 = m;
                return m;
            }
        } catch (Throwable ignored) {
        }
        try {
            m = parse(readAll(c.getAssets().open(
                    "themes/manifest.json")));
            cache371 = m;
            return m;
        } catch (Throwable ignored) {
        }
        return new LinkedHashMap<>();
    }

    public static Entry entry(Context c,
            String id) {
        return id == null ? null
                : entries(c).get(id);
    }

    public static List<Entry> extraEntries(
            Context c, java.util.Set<String>
                    known) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries(c).values()) {
            if (!known.contains(e.id)) {
                out.add(e);
            }
        }
        return out;
    }

    /** Download on app update (versionCode
     *  change) and at most daily otherwise.
     *  Fail-soft: cache/bundled stay. */
    public static void maybeFetch(Context c) {
        if (c == null || fetching371) return;
        final Context app =
                c.getApplicationContext();
        SharedPreferences prefs =
                app.getSharedPreferences(
                        PREFS, 0);
        int version = 0;
        try {
            version = app.getPackageManager()
                    .getPackageInfo(
                            app.getPackageName(),
                            0).versionCode;
        } catch (Throwable ignored) {
        }
        long now = System.currentTimeMillis();
        boolean updated = prefs.getInt(
                "version", 0) != version;
        boolean stale = now - prefs.getLong(
                "fetchedAt", 0L) > 86400000L;
        if (!updated && !stale) return;
        fetching371 = true;
        final int versionF = version;
        Thread t = new Thread(() -> {
            try {
                HttpURLConnection conn =
                        (HttpURLConnection)
                                new URL(MANIFEST_URL)
                                        .openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty(
                        "User-Agent",
                        "ControlLauncher");
                if (conn.getResponseCode()
                        == 200) {
                    String json = readAll(
                            conn.getInputStream());
                    Map<String, Entry> parsed =
                            parse(json);
                    FileOutputStream out =
                            new FileOutputStream(
                                    cacheFile(app));
                    out.write(json.getBytes(
                            "UTF-8"));
                    out.close();
                    cache371 = parsed;
                    prefs.edit()
                            .putInt("version",
                                    versionF)
                            .putLong("fetchedAt",
                                    System
                                    .currentTimeMillis())
                            .apply();
                    HomeScene280
                            .invalidateAllScenes292(
                                    app);
                }
            } catch (Throwable ignored) {
                // offline / repo not pushed yet:
                // cache + bundled fallback.
                if (updated) {
                    prefs.edit()
                            .putInt("version",
                                    versionF)
                            .apply();
                }
            } finally {
                fetching371 = false;
            }
        }, "theme-pack-fetch");
        t.setDaemon(true);
        t.start();
    }

    public static String describe(Context c) {
        int n = entries(c).size();
        File f = c == null ? null
                : cacheFile(c);
        boolean downloaded = f != null
                && f.exists();
        return MARKER + " themes=" + n
                + (downloaded
                        ? " downloaded"
                        : " bundled");
    }
}
