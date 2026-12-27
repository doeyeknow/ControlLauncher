/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.util.Base64;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import org.json.JSONArray;
import org.json.JSONObject;

public final class WalletStore {
    private static final String FILE_NAME = "wallet-cards.json";
    private static final String KEY_ALIAS = "control-wallet";

    public static final class Card {
        public final int expMonth;
        public final int expYear;
        public final String id;
        public final String last4;
        public final String name;
        public final String network;
        public final String nickname;
        public final String numberCipher;

        Card(String str, String str2, String str3, String str4, int i, int i2, String str5, String str6) {
            this.id = str;
            this.nickname = str2;
            this.name = str3;
            this.network = str4;
            this.expMonth = i;
            this.expYear = i2;
            this.last4 = str5;
            this.numberCipher = str6;
        }
    }

    private WalletStore() {
    }

    private static SecretKey key() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        }
        return generateKey();
    }

    private static SecretKey generateKey() throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
        keyGenerator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS, 3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).setRandomizedEncryptionRequired(true).build());
        return keyGenerator.generateKey();
    }

    public static synchronized void regenerateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        keyStore.deleteEntry(KEY_ALIAS);
        generateKey();
    }

    private static String seal(String str) throws Exception {
        return Base64.encodeToString(WalletCrypto.encrypt(key(), str.getBytes(StandardCharsets.UTF_8)), 2);
    }

    public static String unseal(Card card) throws Exception {
        return new String(WalletCrypto.decrypt(key(), Base64.decode(card.numberCipher, 2)), StandardCharsets.UTF_8);
    }

    public static final class CorruptException extends Exception {
        CorruptException(Throwable th) {
            super(th);
        }
    }

    private static JSONArray raw(Context context) throws Exception {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists()) {
            return new JSONArray();
        }
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            int iMin = (int) Math.min(file.length(), 256000L);
            byte[] bArr = new byte[iMin];
            int i = 0;
            while (i < iMin) {
                int i2 = fileInputStream.read(bArr, i, iMin - i);
                if (i2 < 0) {
                    break;
                }
                i += i2;
            }
            JSONArray jSONArray = new JSONArray(new String(bArr, 0, i, StandardCharsets.UTF_8));
            fileInputStream.close();
            return jSONArray;
        } catch (Throwable th) {
            try {
                fileInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static void write(Context context, JSONArray jSONArray) throws Exception {
        File file = new File(context.getFilesDir(), "wallet-cards.json.tmp");
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(jSONArray.toString().getBytes(StandardCharsets.UTF_8));
            fileOutputStream.close();
            File file2 = new File(context.getFilesDir(), FILE_NAME);
            if (!file.renameTo(file2)) {
                FileOutputStream fileOutputStream2 = new FileOutputStream(file2);
                try {
                    fileOutputStream2.write(jSONArray.toString().getBytes(StandardCharsets.UTF_8));
                    fileOutputStream2.close();
                    file.delete();
                } catch (Throwable th) {
                    try {
                        fileOutputStream2.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
        } catch (Throwable th3) {
            try {
                fileOutputStream.close();
            } catch (Throwable th4) {
                th3.addSuppressed(th4);
            }
            throw th3;
        }
    }

    private static Card fromJson(JSONObject jSONObject) {
        return new Card(jSONObject.optString("id"), jSONObject.optString("nickname"), jSONObject.optString(FinderChrome.SORT_NAME), jSONObject.optString("network", WalletCards.NETWORK_OTHER), jSONObject.optInt("expMonth"), jSONObject.optInt("expYear"), jSONObject.optString("last4"), jSONObject.optString("numberCipher"));
    }

    private static JSONObject toJson(Card card) throws Exception {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("id", card.id);
        jSONObject.put("nickname", card.nickname);
        jSONObject.put(FinderChrome.SORT_NAME, card.name);
        jSONObject.put("network", card.network);
        jSONObject.put("expMonth", card.expMonth);
        jSONObject.put("expYear", card.expYear);
        jSONObject.put("last4", card.last4);
        jSONObject.put("numberCipher", card.numberCipher);
        return jSONObject;
    }

    public static synchronized List<Card> list(Context context) throws CorruptException {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                arrayList.add(fromJson(jSONArrayRaw.getJSONObject(i)));
            }
        } catch (CorruptException e) {
            throw e;
        } catch (Exception e2) {
            throw new CorruptException(e2);
        }
        return arrayList;
    }

    public static synchronized Card add(Context context, String str, String str2, String str3, int i, int i2, String str4) throws Exception {
        Card card;
        JSONArray jSONArrayRaw = raw(context);
        card = new Card(UUID.randomUUID().toString(), str, str2, str3, i, i2, WalletCards.last4(str4), seal(str4));
        jSONArrayRaw.put(toJson(card));
        write(context, jSONArrayRaw);
        return card;
    }

    public static synchronized void updateMeta(Context context, String str, String str2, String str3, String str4, int i, int i2) throws Exception {
        JSONArray jSONArrayRaw = raw(context);
        JSONArray jSONArray = new JSONArray();
        for (int i3 = 0; i3 < jSONArrayRaw.length(); i3++) {
            JSONObject jSONObject = jSONArrayRaw.getJSONObject(i3);
            if (str.equals(jSONObject.optString("id"))) {
                jSONObject.put("nickname", str2);
                jSONObject.put(FinderChrome.SORT_NAME, str3);
                jSONObject.put("network", str4);
                jSONObject.put("expMonth", i);
                jSONObject.put("expYear", i2);
            }
            jSONArray.put(jSONObject);
        }
        write(context, jSONArray);
    }

    public static synchronized void delete(Context context, String str) throws Exception {
        JSONArray jSONArrayRaw = raw(context);
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < jSONArrayRaw.length(); i++) {
            JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
            if (!str.equals(jSONObject.optString("id"))) {
                jSONArray.put(jSONObject);
            }
        }
        write(context, jSONArray);
    }

    public static synchronized void clearAll(Context context) {
        try {
            new File(context.getFilesDir(), FILE_NAME).delete();
            new File(context.getFilesDir(), "wallet-cards.json.tmp").delete();
        } catch (Exception e) {
        }
    }
}
