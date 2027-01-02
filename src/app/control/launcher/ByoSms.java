/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ByoSms {
    private static final String KEY_ALIAS = "control_byo_sms";
    private static final String PREFS = "byo_sms";
    public static final String TELNYX = "telnyx";
    public static final String TWILIO = "twilio";
    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static final class Available {
        public String number = "";
        public String priceLine = "";
    }

    public interface Cb<T> {
        void err(String str);

        void ok(T t);
    }

    public static final class Entry {
        public boolean mine;
        public long seq;
        public long time;
        public String from = "";
        public String to = "";
        public String body = "";
        public String kind = "message";
    }

    public static final class Owned {
        public String id = "";
        public String number = "";
    }

    private ByoSms() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    public static String provider(Context context) {
        return prefs(context).getString("provider", TELNYX);
    }

    public static String accountSid(Context context) {
        return prefs(context).getString("accountSid", "");
    }

    public static String number(Context context) {
        return prefs(context).getString(SubscriptionService.EXTRA_NUMBER, "");
    }

    public static String numberId(Context context) {
        return prefs(context).getString("numberId", "");
    }

    public static boolean hasKey(Context context) {
        return !prefs(context).getString("encKey", "").isEmpty();
    }

    public static boolean configured(Context context) {
        return (!hasKey(context) || number(context).isEmpty() || numberId(context).isEmpty()) ? false : true;
    }

    public static String statusLine(Context context) {
        if (!hasKey(context)) {
            return "No provider connected";
        }
        String strNumber = number(context);
        String str = TELNYX.equals(provider(context)) ? "Telnyx" : "Twilio";
        return strNumber.isEmpty() ? str + " connected — no number yet" : strNumber + " via " + str;
    }

    public static void saveCredentials(Context context, String str, String str2, String str3) throws Exception {
        prefs(context).edit().putString("provider", str).putString("accountSid", str2 == null ? "" : str2.trim()).putString("encKey", encrypt(str3.trim())).apply();
    }

    public static void forgetLocal(Context context) {
        prefs(context).edit().clear().apply();
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            keyStore.deleteEntry(KEY_ALIAS);
        } catch (Exception e) {
        }
    }

    private static SecretKey keystoreKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            keyGenerator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS, 3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());
            return keyGenerator.generateKey();
        }
        return ((KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null)).getSecretKey();
    }

    private static String encrypt(String str) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(1, keystoreKey());
        byte[] iv = cipher.getIV();
        byte[] bArrDoFinal = cipher.doFinal(str.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(iv, 2) + ":" + Base64.encodeToString(bArrDoFinal, 2);
    }

    private static String secret(Context context) throws Exception {
        String string = prefs(context).getString("encKey", "");
        int iIndexOf = string.indexOf(58);
        if (iIndexOf < 0) {
            throw new Exception("No provider key saved.");
        }
        byte[] bArrDecode = Base64.decode(string.substring(0, iIndexOf), 2);
        byte[] bArrDecode2 = Base64.decode(string.substring(iIndexOf + 1), 2);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(2, keystoreKey(), new GCMParameterSpec(128, bArrDecode));
        return new String(cipher.doFinal(bArrDecode2), StandardCharsets.UTF_8);
    }

    public static synchronized List<Entry> entries(Context context) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(prefs(context).getString("messages", "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObject = jSONArray.getJSONObject(i);
                Entry entry = new Entry();
                entry.seq = jSONObject.optLong("seq");
                entry.time = jSONObject.optLong("time");
                entry.from = jSONObject.optString("from");
                entry.to = jSONObject.optString("to");
                entry.body = jSONObject.optString(SceneStats.EL_BODY);
                entry.kind = jSONObject.optString("kind", "message");
                entry.mine = jSONObject.optBoolean("mine");
                arrayList.add(entry);
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private static synchronized void append(Context context, Entry entry) {
        try {
            JSONArray jSONArray = new JSONArray(prefs(context).getString("messages", "[]"));
            for (int i = 0; i < jSONArray.length(); i++) {
                if (entry.seq != 0 && jSONArray.getJSONObject(i).optLong("seq") == entry.seq) {
                    return;
                }
            }
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("seq", entry.seq);
            jSONObject.put("time", entry.time);
            jSONObject.put("from", entry.from);
            jSONObject.put("to", entry.to);
            jSONObject.put(SceneStats.EL_BODY, entry.body);
            jSONObject.put("kind", entry.kind);
            jSONObject.put("mine", entry.mine);
            jSONArray.put(jSONObject);
            while (jSONArray.length() > 500) {
                jSONArray.remove(0);
            }
            prefs(context).edit().putString("messages", jSONArray.toString()).apply();
        } catch (Exception e) {
        }
    }

    /** 3.390: clear stored BYO mail. */
    public static synchronized int clearEntries390(
            Context context) {
        int n = entries(context).size();
        prefs(context).edit()
                .putString("messages", "[]")
                .commit();
        return n;
    }

    public static void syncQuiet(Context context) {
        if (configured(context)) {
            final Context applicationContext = context.getApplicationContext();
            POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda22
                @Override // java.lang.Runnable
                public final void run() {
                    ByoSms.lambda$syncQuiet$0(applicationContext);
                }
            });
        }
    }

    static /* synthetic */ void lambda$syncQuiet$0(Context context) {
        try {
            RelayCore relayCoreCore = RelayClient.core(context);
            relayCoreCore.register();
            long j = prefs(context).getLong("cursor", 0L);
            Iterator<Object> it = RelayJson.arr(relayCoreCore.smsInbox(j).get("messages")).iterator();
            long j2 = j;
            while (it.hasNext()) {
                Map<String, Object> mapObj = RelayJson.obj(it.next());
                Entry entry = new Entry();
                entry.seq = RelayJson.lng(mapObj, "seq", 0L);
                entry.time = RelayJson.lng(mapObj, "at", System.currentTimeMillis());
                entry.from = RelayJson.str(mapObj, "from");
                entry.to = RelayJson.str(mapObj, "to");
                entry.body = RelayJson.str(mapObj, SceneStats.EL_BODY);
                entry.kind = RelayJson.str(mapObj, "kind");
                if (entry.kind.isEmpty()) {
                    entry.kind = "message";
                }
                append(context, entry);
                notifyIncoming(context, entry);
                if (entry.seq > j2) {
                    j2 = entry.seq;
                }
            }
            if (j2 > j) {
                prefs(context).edit().putLong("cursor", j2).apply();
                relayCoreCore.smsAck(j2);
            }
        } catch (Exception e) {
        }
    }

    private static void notifyIncoming(Context context, Entry entry) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class);
            if (notificationManager == null) {
                return;
            }
            notificationManager.createNotificationChannel(new NotificationChannel("control-byo-sms", "Text messages (your number)", 4));
            Intent intent = new Intent(context, (Class<?>) MainActivity.class);
            intent.setFlags(335544320);
            notificationManager.notify(((int) (entry.seq % 1000)) + 9100, new Notification.Builder(context, "control-byo-sms").setSmallIcon(R.drawable.ic_notify_chat).setColor(Ui.alertColor()).setContentTitle(entry.from.isEmpty() ? "Text message" : entry.from).setContentText(entry.body).setStyle(new Notification.BigTextStyle().bigText(entry.body)).setContentIntent(PendingIntent.getActivity(context, 9101, intent, 201326592)).setAutoCancel(true).build());
        } catch (Exception e) {
        }
    }

    public static void send(Context context, final String str, final String str2, final Cb<String> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$send$3(str, applicationContext, str2, cb);
            }
        });
    }

    static /* synthetic */ void lambda$send$3(String str, Context context, String str2, final Cb cb) {
        try {
            String strNormalize = normalize(str);
            RelayCore relayCoreCore = RelayClient.core(context);
            relayCoreCore.register();
            if (relayCoreCore.smsOptedOut(numberId(context), strNormalize)) {
                throw new Exception(strNormalize + " replied STOP to your number. Control will not text them until they text START.");
            }
            final String strProviderSend = providerSend(context, strNormalize, str2);
            Entry entry = new Entry();
            entry.time = System.currentTimeMillis();
            entry.from = number(context);
            entry.to = strNormalize;
            entry.body = str2;
            entry.mine = true;
            append(context, entry);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda20
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(strProviderSend);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    public static String normalize(String str) throws Exception {
        String strReplaceAll = str != null ? str.replaceAll("[\\s()\\-]", "") : "";
        if (strReplaceAll.matches("\\d{10}")) {
            strReplaceAll = "+1" + strReplaceAll;
        }
        if (!strReplaceAll.matches("\\+[1-9]\\d{6,14}")) {
            throw new Exception("Number must be like +15055551234.");
        }
        return strReplaceAll;
    }

    private static String friendly(Exception exc) {
        String message = exc.getMessage();
        return (message == null || message.isEmpty()) ? exc.getClass().getSimpleName() : message;
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class HttpResult {
        JSONObject json;
        int status;
        String text;

        private HttpResult() {
            this.json = new JSONObject();
            this.text = "";
        }
    }

    private static HttpResult http(String str, String str2, Map<String, String> map, String str3, String str4) throws Exception {
        HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(str2).openConnection();
        httpURLConnection.setRequestMethod(str);
        httpURLConnection.setConnectTimeout(15000);
        httpURLConnection.setReadTimeout(30000);
        for (Map.Entry<String, String> entry : map.entrySet()) {
            httpURLConnection.setRequestProperty(entry.getKey(), entry.getValue());
        }
        if (str3 != null) {
            httpURLConnection.setDoOutput(true);
            httpURLConnection.setRequestProperty("Content-Type", str4);
            OutputStream outputStream = httpURLConnection.getOutputStream();
            try {
                outputStream.write(str3.getBytes(StandardCharsets.UTF_8));
                if (outputStream != null) {
                    outputStream.close();
                }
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
        HttpResult httpResult = new HttpResult();
        httpResult.status = httpURLConnection.getResponseCode();
        httpResult.text = readAll((httpResult.status < 200 || httpResult.status >= 300) ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream());
        try {
            httpResult.json = new JSONObject(httpResult.text);
        } catch (Exception e) {
        }
        return httpResult;
    }

    private static String readAll(InputStream inputStream) throws Exception {
        if (inputStream == null) {
            return "";
        }
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int i = inputStream.read(bArr);
                if (i <= 0) {
                    break;
                }
                byteArrayOutputStream.write(bArr, 0, i);
            }
            String string = byteArrayOutputStream.toString(StandardCharsets.UTF_8.name());
            if (inputStream != null) {
                inputStream.close();
            }
            return string;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }

    private static Map<String, String> telnyxHeaders(Context context) throws Exception {
        return ByoSms$$ExternalSyntheticBackport0.m(new Map.Entry[]{new AbstractMap.SimpleEntry("Authorization", "Bearer " + secret(context)), new AbstractMap.SimpleEntry("Accept", "application/json")});
    }

    private static Map<String, String> twilioHeaders(Context context) throws Exception {
        return ByoSms$$ExternalSyntheticBackport0.m(new Map.Entry[]{new AbstractMap.SimpleEntry("Authorization", "Basic " + Base64.encodeToString((accountSid(context) + ":" + secret(context)).getBytes(StandardCharsets.UTF_8), 2)), new AbstractMap.SimpleEntry("Accept", "application/json")});
    }

    private static String providerError(String str, HttpResult httpResult) {
        String strOptString;
        String str2 = "";
        try {
            if (TELNYX.equals(str)) {
                JSONArray jSONArrayOptJSONArray = httpResult.json.optJSONArray("errors");
                if (jSONArrayOptJSONArray == null || jSONArrayOptJSONArray.length() <= 0) {
                    strOptString = "";
                } else {
                    JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(0);
                    strOptString = jSONObject.optString("title") + StringUtils.SPACE + jSONObject.optString("detail");
                }
            } else {
                strOptString = httpResult.json.optString("message");
            }
        } catch (Exception e) {
            strOptString = "";
        }
        int i = httpResult.status;
        if (!strOptString.trim().isEmpty()) {
            str2 = ": " + strOptString.trim();
        }
        return str + " answered HTTP " + i + str2;
    }

    private static void requireOk(String str, HttpResult httpResult) throws Exception {
        if (httpResult.status < 200 || httpResult.status >= 300) {
            throw new Exception(providerError(str, httpResult));
        }
    }

    public static void validate(Context context, final Cb<String> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda17
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$validate$6(applicationContext, cb);
            }
        });
    }

    static /* synthetic */ void lambda$validate$6(Context context, final Cb cb) {
        final String str;
        String str2;
        try {
            if (TELNYX.equals(provider(context))) {
                HttpResult httpResultHttp = http("GET", "https://api.telnyx.com/v2/balance", telnyxHeaders(context), null, null);
                requireOk("Telnyx", httpResultHttp);
                JSONObject jSONObjectOptJSONObject = httpResultHttp.json.optJSONObject("data");
                if (jSONObjectOptJSONObject == null) {
                    str2 = "?";
                } else {
                    str2 = jSONObjectOptJSONObject.optString("balance") + StringUtils.SPACE + jSONObjectOptJSONObject.optString("currency");
                }
                str = "Telnyx key works. Balance: " + str2;
            } else {
                if (accountSid(context).isEmpty()) {
                    throw new Exception("Twilio needs the Account SID too.");
                }
                HttpResult httpResultHttp2 = http("GET", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + ".json", twilioHeaders(context), null, null);
                requireOk("Twilio", httpResultHttp2);
                str = "Twilio credentials work. Account: " + httpResultHttp2.json.optString("friendly_name") + " (" + httpResultHttp2.json.optString("status") + ")";
            }
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(str);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    public static void search(Context context, final String str, final Cb<List<Available>> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$search$9(str, applicationContext, cb);
            }
        });
    }

    static /* synthetic */ void lambda$search$9(String str, Context context, final Cb cb) {
        String str2;
        try {
            final ArrayList arrayList = new ArrayList();
            String str3 = "";
            String strTrim = str == null ? "" : str.trim();
            int i = 0;
            if (TELNYX.equals(provider(context))) {
                if (!strTrim.isEmpty()) {
                    str3 = "&filter[national_destination_code]=" + strTrim;
                }
                HttpResult httpResultHttp = http("GET", "https://api.telnyx.com/v2/available_phone_numbers?filter[country_code]=US&filter[limit]=10" + str3, telnyxHeaders(context), null, null);
                requireOk("Telnyx", httpResultHttp);
                JSONArray jSONArrayOptJSONArray = httpResultHttp.json.optJSONArray("data");
                while (jSONArrayOptJSONArray != null && i < jSONArrayOptJSONArray.length()) {
                    JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(i);
                    Available available = new Available();
                    available.number = jSONObject.optString("phone_number");
                    JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("cost_information");
                    if (jSONObjectOptJSONObject == null) {
                        str2 = "price at checkout";
                    } else {
                        str2 = "$" + jSONObjectOptJSONObject.optString("monthly_cost") + "/month, $" + jSONObjectOptJSONObject.optString("upfront_cost") + " upfront";
                    }
                    available.priceLine = str2;
                    if (!available.number.isEmpty()) {
                        arrayList.add(available);
                    }
                    i++;
                }
            } else {
                HttpResult httpResultHttp2 = http("GET", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + "/AvailablePhoneNumbers/US/Local.json?SmsEnabled=true&PageSize=10" + (strTrim.isEmpty() ? "" : "&AreaCode=" + strTrim), twilioHeaders(context), null, null);
                requireOk("Twilio", httpResultHttp2);
                JSONArray jSONArrayOptJSONArray2 = httpResultHttp2.json.optJSONArray("available_phone_numbers");
                while (jSONArrayOptJSONArray2 != null && i < jSONArrayOptJSONArray2.length()) {
                    JSONObject jSONObject2 = jSONArrayOptJSONArray2.getJSONObject(i);
                    Available available2 = new Available();
                    available2.number = jSONObject2.optString("phone_number");
                    available2.priceLine = "monthly rental billed by Twilio (see console pricing)";
                    if (!available2.number.isEmpty()) {
                        arrayList.add(available2);
                    }
                    i++;
                }
            }
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda23
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(arrayList);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda24
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    public static void owned(Context context, final Cb<List<Owned>> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$owned$12(applicationContext, cb);
            }
        });
    }

    static /* synthetic */ void lambda$owned$12(Context context, final Cb cb) {
        try {
            final List<Owned> listOwnedSync = ownedSync(context);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(listOwnedSync);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda15
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    private static List<Owned> ownedSync(Context context) throws Exception {
        ArrayList arrayList = new ArrayList();
        int i = 0;
        if (TELNYX.equals(provider(context))) {
            HttpResult httpResultHttp = http("GET", "https://api.telnyx.com/v2/phone_numbers?page[size]=50", telnyxHeaders(context), null, null);
            requireOk("Telnyx", httpResultHttp);
            JSONArray jSONArrayOptJSONArray = httpResultHttp.json.optJSONArray("data");
            while (jSONArrayOptJSONArray != null && i < jSONArrayOptJSONArray.length()) {
                JSONObject jSONObject = jSONArrayOptJSONArray.getJSONObject(i);
                Owned owned = new Owned();
                owned.id = jSONObject.optString("id");
                owned.number = jSONObject.optString("phone_number");
                if (!owned.number.isEmpty()) {
                    arrayList.add(owned);
                }
                i++;
            }
        } else {
            HttpResult httpResultHttp2 = http("GET", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + "/IncomingPhoneNumbers.json?PageSize=50", twilioHeaders(context), null, null);
            requireOk("Twilio", httpResultHttp2);
            JSONArray jSONArrayOptJSONArray2 = httpResultHttp2.json.optJSONArray("incoming_phone_numbers");
            while (jSONArrayOptJSONArray2 != null && i < jSONArrayOptJSONArray2.length()) {
                JSONObject jSONObject2 = jSONArrayOptJSONArray2.getJSONObject(i);
                Owned owned2 = new Owned();
                owned2.id = jSONObject2.optString("sid");
                owned2.number = jSONObject2.optString("phone_number");
                if (!owned2.number.isEmpty()) {
                    arrayList.add(owned2);
                }
                i++;
            }
        }
        return arrayList;
    }

    public static void buy(Context context, final String str, final Cb<String> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$buy$15(applicationContext, str, cb);
            }
        });
    }

    static /* synthetic */ void lambda$buy$15(Context context, String str, final Cb cb) {
        try {
            final String strBuySync = buySync(context, str);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda18
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(strBuySync);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda19
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    private static String buySync(Context context, String str) throws Exception {
        String strNormalize = normalize(str);
        RelayCore relayCoreCore = RelayClient.core(context);
        relayCoreCore.register();
        String str2 = "";
        Map<String, Object> mapSmsRegister = relayCoreCore.smsRegister(provider(context), strNormalize, "");
        String str3 = RelayJson.str(mapSmsRegister, "webhookUrl");
        String str4 = RelayJson.str(mapSmsRegister, "id");
        if (TELNYX.equals(provider(context))) {
            String strTelnyxProfile = telnyxProfile(context, str3);
            JSONObject jSONObject = new JSONObject();
            JSONArray jSONArray = new JSONArray();
            jSONArray.put(new JSONObject().put("phone_number", strNormalize));
            jSONObject.put("phone_numbers", jSONArray);
            jSONObject.put("messaging_profile_id", strTelnyxProfile);
            requireOk("Telnyx", http("POST", "https://api.telnyx.com/v2/number_orders", telnyxHeaders(context), jSONObject.toString(), "application/json"));
            for (int i = 0; i < 6 && str2.isEmpty(); i++) {
                for (Owned owned : ownedSync(context)) {
                    if (strNormalize.equals(owned.number)) {
                        str2 = owned.id;
                    }
                }
                if (str2.isEmpty()) {
                    Thread.sleep(3000L);
                }
            }
            if (!str2.isEmpty()) {
                telnyxAssign(context, str2, strTelnyxProfile);
            }
            saveNumber(context, strNormalize, str4, str2);
            if (str2.isEmpty()) {
                return strNormalize + " ordered — activation pending at Telnyx. Use Attach existing number once it appears.";
            }
            return strNormalize + " is yours and wired to Control.";
        }
        HttpResult httpResultHttp = http("POST", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + "/IncomingPhoneNumbers.json", twilioHeaders(context), "PhoneNumber=" + enc(strNormalize) + "&SmsUrl=" + enc(str3) + "&SmsMethod=POST&FriendlyName=" + enc("Control"), "application/x-www-form-urlencoded");
        requireOk("Twilio", httpResultHttp);
        saveNumber(context, strNormalize, str4, httpResultHttp.json.optString("sid"));
        return strNormalize + " is yours and wired to Control.";
    }

    public static void attach(Context context, final Owned owned, final Cb<String> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$attach$18(owned, applicationContext, cb);
            }
        });
    }

    static /* synthetic */ void lambda$attach$18(Owned owned, Context context, final Cb cb) {
        try {
            String strNormalize = normalize(owned.number);
            RelayCore relayCoreCore = RelayClient.core(context);
            relayCoreCore.register();
            Map<String, Object> mapSmsRegister = relayCoreCore.smsRegister(provider(context), strNormalize, owned.id);
            String str = RelayJson.str(mapSmsRegister, "webhookUrl");
            String str2 = RelayJson.str(mapSmsRegister, "id");
            if (TELNYX.equals(provider(context))) {
                telnyxAssign(context, owned.id, telnyxProfile(context, str));
            } else {
                requireOk("Twilio", http("POST", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + "/IncomingPhoneNumbers/" + owned.id + ".json", twilioHeaders(context), "SmsUrl=" + enc(str) + "&SmsMethod=POST", "application/x-www-form-urlencoded"));
            }
            saveNumber(context, strNormalize, str2, owned.id);
            final String str3 = strNormalize + " attached — incoming texts land in Control.";
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(str3);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    private static void saveNumber(Context context, String str, String str2, String str3) {
        prefs(context).edit().putString(SubscriptionService.EXTRA_NUMBER, str).putString("numberId", str2).putString("providerNumberId", str3).apply();
    }

    private static String telnyxProfile(Context context, String str) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put(FinderChrome.SORT_NAME, "Control " + System.currentTimeMillis());
        jSONObject.put("webhook_url", str);
        jSONObject.put("webhook_api_version", "2");
        HttpResult httpResultHttp = http("POST", "https://api.telnyx.com/v2/messaging_profiles", telnyxHeaders(context), jSONObject.toString(), "application/json");
        requireOk("Telnyx", httpResultHttp);
        JSONObject jSONObjectOptJSONObject = httpResultHttp.json.optJSONObject("data");
        String strOptString = jSONObjectOptJSONObject == null ? "" : jSONObjectOptJSONObject.optString("id");
        if (strOptString.isEmpty()) {
            throw new Exception("Telnyx did not return a messaging profile.");
        }
        prefs(context).edit().putString("profileId", strOptString).apply();
        return strOptString;
    }

    private static void telnyxAssign(Context context, String str, String str2) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("messaging_profile_id", str2);
        requireOk("Telnyx", http("PATCH", "https://api.telnyx.com/v2/phone_numbers/" + str + "/messaging", telnyxHeaders(context), jSONObject.toString(), "application/json"));
    }

    public static void remove(Context context, final boolean z, final Cb<String> cb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                ByoSms.lambda$remove$21(applicationContext, z, cb);
            }
        });
    }

    static /* synthetic */ void lambda$remove$21(Context context, boolean z, final Cb cb) {
        final String str;
        try {
            String string = prefs(context).getString("providerNumberId", "");
            if (z && !string.isEmpty()) {
                if (TELNYX.equals(provider(context))) {
                    requireOk("Telnyx", http("DELETE", "https://api.telnyx.com/v2/phone_numbers/" + string, telnyxHeaders(context), null, null));
                } else {
                    requireOk("Twilio", http("DELETE", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + "/IncomingPhoneNumbers/" + string + ".json", twilioHeaders(context), null, null));
                }
            }
            String strNumberId = numberId(context);
            if (!strNumberId.isEmpty()) {
                RelayCore relayCoreCore = RelayClient.core(context);
                relayCoreCore.register();
                relayCoreCore.smsRemoveNumber(strNumberId);
            }
            prefs(context).edit().remove(SubscriptionService.EXTRA_NUMBER).remove("numberId").remove("providerNumberId").remove("profileId").apply();
            if (z) {
                str = "Number released at the provider and removed from Control.";
            } else {
                str = "Removed from Control. The number stays on your provider account and keeps renting until you release it there.";
            }
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(str);
                }
            });
        } catch (Exception e) {
            final String strFriendly = friendly(e);
            MAIN.post(new Runnable() { // from class: app.control.launcher.ByoSms$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err(strFriendly);
                }
            });
        }
    }

    private static String providerSend(Context context, String str, String str2) throws Exception {
        if (TELNYX.equals(provider(context))) {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("from", number(context));
            jSONObject.put("to", str);
            jSONObject.put("text", str2);
            String string = prefs(context).getString("profileId", "");
            if (!string.isEmpty()) {
                jSONObject.put("messaging_profile_id", string);
            }
            HttpResult httpResultHttp = http("POST", "https://api.telnyx.com/v2/messages", telnyxHeaders(context), jSONObject.toString(), "application/json");
            requireOk("Telnyx", httpResultHttp);
            JSONObject jSONObjectOptJSONObject = httpResultHttp.json.optJSONObject("data");
            return jSONObjectOptJSONObject == null ? "" : jSONObjectOptJSONObject.optString("id");
        }
        HttpResult httpResultHttp2 = http("POST", "https://api.twilio.com/2010-04-01/Accounts/" + accountSid(context) + "/Messages.json", twilioHeaders(context), "From=" + enc(number(context)) + "&To=" + enc(str) + "&Body=" + enc(str2), "application/x-www-form-urlencoded");
        requireOk("Twilio", httpResultHttp2);
        return httpResultHttp2.json.optString("sid");
    }

    private static String enc(String str) throws Exception {
        return URLEncoder.encode(str, StandardCharsets.UTF_8.name());
    }
}
