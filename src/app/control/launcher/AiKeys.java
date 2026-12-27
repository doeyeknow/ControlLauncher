/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.json.JSONArray;
import org.json.JSONObject;

public final class AiKeys {
    private static final String BASE = "https://relay.eyeknow.app";
    public static final String[] PROVIDERS = {"openai", "xai", "perplexity", "anthropic", "meta", "google"};
    public static final String[] LABELS = {"OpenAI", "Grok (xAI)", "Perplexity", "Claude (Anthropic)", "Muse (Meta)", "Gemini (Google)"};

    public static final class Shared {
        public String id = "";
        public String provider = "";
        public String revokeToken = "";
    }

    private AiKeys() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("aikeys", 0);
    }

    public static List<Shared> shared(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(prefs(context).getString("shared", "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    Shared shared = new Shared();
                    shared.id = jSONObjectOptJSONObject.optString("id", "");
                    shared.provider = jSONObjectOptJSONObject.optString("provider", "");
                    shared.revokeToken = jSONObjectOptJSONObject.optString("revokeToken", "");
                    arrayList.add(shared);
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private static void save(Context context, List<Shared> list) {
        JSONArray jSONArray = new JSONArray();
        for (Shared shared : list) {
            try {
                jSONArray.put(new JSONObject().put("id", shared.id).put("provider", shared.provider).put("revokeToken", shared.revokeToken));
            } catch (Exception e) {
            }
        }
        prefs(context).edit().putString("shared", jSONArray.toString()).apply();
    }

    private static JSONObject post(String str, JSONObject jSONObject) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL("https://relay.eyeknow.app" + str).openConnection();
        httpURLConnection.setRequestMethod("POST");
        httpURLConnection.setRequestProperty("Content-Type", "application/json");
        httpURLConnection.setConnectTimeout(15000);
        httpURLConnection.setReadTimeout(20000);
        httpURLConnection.setDoOutput(true);
        OutputStream outputStream = httpURLConnection.getOutputStream();
        try {
            outputStream.write(jSONObject.toString().getBytes(StandardCharsets.UTF_8));
            if (outputStream != null) {
                outputStream.close();
            }
            int responseCode = httpURLConnection.getResponseCode();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(responseCode >= 400 ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            while (true) {
                String line = bufferedReader.readLine();
                if (line == null) {
                    break;
                }
                sb.append(line);
            }
            JSONObject jSONObject2 = new JSONObject(sb.toString());
            if (responseCode >= 400) {
                throw new Exception(jSONObject2.optString("message", "Request failed (" + responseCode + ")"));
            }
            return jSONObject2;
        } catch (Throwable th) {
            if (outputStream != null) {
                try {
                    outputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    public static String share(Context context, String str, String str2) {
        try {
            JSONObject jSONObjectPost = post("/v1/aikeys", new JSONObject().put("provider", str).put("key", str2.trim()));
            if (jSONObjectPost.optBoolean("duplicate", false)) {
                return "That key is already in the shared pool.";
            }
            Shared shared = new Shared();
            shared.id = jSONObjectPost.optString("id", "");
            shared.provider = str;
            shared.revokeToken = jSONObjectPost.optString("revokeToken", "");
            List<Shared> listShared = shared(context);
            listShared.add(shared);
            save(context, listShared);
            return "Key shared. The builder will rotate to it when needed.";
        } catch (Exception e) {
            return "Could not share the key: " + e.getMessage();
        }
    }

    public static String revoke(Context context, final Shared shared) {
        try {
            post("/v1/aikeys/revoke", new JSONObject().put("id", shared.id).put("revokeToken", shared.revokeToken));
            List<Shared> listShared = shared(context);
            listShared.removeIf(new Predicate() { // from class: app.control.launcher.AiKeys$$ExternalSyntheticLambda0
                @Override // java.util.function.Predicate
                public final boolean test(Object obj) {
                    return ((AiKeys.Shared) obj).id.equals(shared.id);
                }
            });
            save(context, listShared);
            return "Key removed from the shared pool.";
        } catch (Exception e) {
            return "Could not revoke: " + e.getMessage();
        }
    }
}
