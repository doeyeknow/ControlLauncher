/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.util.Base64;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ModuleAdmin {
    private static final String ALIAS = "control-module-admin";
    private static final String API = "https://api.github.com/repos/doeyeknow/ControlLauncher";
    private static final String KEY_TOKEN = "token";
    public static final String OWNER = "doeyeknow";
    private static final String PREFS = "module-admin";

    private ModuleAdmin() {
    }

    public static boolean signedIn(Context context) {
        return token(context) != null;
    }

    public static String signIn(Context context, String str) {
        try {
            if (!OWNER.equals(request("GET", "https://api.github.com/user", str, null).optString("login", ""))) {
                return "That token is not the repository owner";
            }
            prefs(context).edit().putString(KEY_TOKEN, encrypt(str)).apply();
            return "";
        } catch (Exception e) {
            return "GitHub did not accept that token";
        }
    }

    public static void signOut(Context context) {
        prefs(context).edit().remove(KEY_TOKEN).apply();
    }

    public static String approve(Context context, int i) {
        return act(context, i, true);
    }

    public static String deny(Context context, int i) {
        return act(context, i, false);
    }

    private static String act(Context context, int i, boolean z) {
        String str = token(context);
        if (str == null) {
            return "Admin sign-in required";
        }
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("labels", new JSONArray().put(z ? "module-approved" : "module-denied"));
            request("POST", "https://api.github.com/repos/doeyeknow/ControlLauncher/issues/" + i + "/labels", str, jSONObject.toString());
            if (!z) {
                JSONObject jSONObject2 = new JSONObject();
                jSONObject2.put("state", "closed");
                request("PATCH", "https://api.github.com/repos/doeyeknow/ControlLauncher/issues/" + i, str, jSONObject2.toString());
                return "";
            }
            return "";
        } catch (Exception e) {
            return "GitHub refused the change";
        }
    }

    private static JSONObject request(String str, String str2, String str3, String str4) throws Exception {
        HttpsURLConnection httpsURLConnection = (HttpsURLConnection) new URL(str2).openConnection();
        httpsURLConnection.setRequestMethod(str);
        httpsURLConnection.setConnectTimeout(15000);
        httpsURLConnection.setReadTimeout(20000);
        httpsURLConnection.setRequestProperty("Authorization", "Bearer " + str3);
        httpsURLConnection.setRequestProperty("User-Agent", "Control-Launcher");
        httpsURLConnection.setRequestProperty("Accept", "application/vnd.github+json");
        try {
            if (str4 != null) {
                httpsURLConnection.setDoOutput(true);
                httpsURLConnection.setRequestProperty("Content-Type", "application/json");
                // M2: restore the try-with-resources jadx expanded into
                // close+throw-Throwable layers (and a stray disconnect+throw
                // inside the read loop below, which killed every response
                // after its first line). disconnect() is the finally.
                try (OutputStream outputStream = httpsURLConnection.getOutputStream()) {
                    outputStream.write(str4.getBytes(StandardCharsets.UTF_8));
                }
            }
            int responseCode = httpsURLConnection.getResponseCode();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(responseCode < 400 ? httpsURLConnection.getInputStream() : httpsURLConnection.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = bufferedReader.readLine()) != null) {
                    sb.append(line);
                }
            }
            if (responseCode >= 400) {
                throw new Exception("HTTP " + responseCode);
            }
            String strTrim = sb.toString().trim();
            return strTrim.startsWith("{") ? new JSONObject(strTrim) : new JSONObject();
        } finally {
            httpsURLConnection.disconnect();
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    private static String token(Context context) {
        try {
            String string = prefs(context).getString(KEY_TOKEN, null);
            if (string == null) {
                return null;
            }
            return decrypt(string);
        } catch (Exception e) {
            return null;
        }
    }

    private static SecretKey key() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (!keyStore.containsAlias(ALIAS)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            keyGenerator.init(new KeyGenParameterSpec.Builder(ALIAS, 3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
            return keyGenerator.generateKey();
        }
        return (SecretKey) keyStore.getKey(ALIAS, null);
    }

    private static String encrypt(String str) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(1, key());
        byte[] iv = cipher.getIV();
        byte[] bArrDoFinal = cipher.doFinal(str.getBytes(StandardCharsets.UTF_8));
        byte[] bArr = new byte[iv.length + bArrDoFinal.length];
        System.arraycopy(iv, 0, bArr, 0, iv.length);
        System.arraycopy(bArrDoFinal, 0, bArr, iv.length, bArrDoFinal.length);
        return Base64.encodeToString(bArr, 2);
    }

    private static String decrypt(String str) throws Exception {
        byte[] bArrDecode = Base64.decode(str, 2);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(2, key(), new GCMParameterSpec(128, bArrDecode, 0, 12));
        return new String(cipher.doFinal(bArrDecode, 12, bArrDecode.length - 12), StandardCharsets.UTF_8);
    }
}
