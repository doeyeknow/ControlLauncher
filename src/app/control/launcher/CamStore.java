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
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import org.json.JSONArray;
import org.json.JSONObject;

public final class CamStore {
    private static final String FILE_NAME = "cameras.json";
    private static final String KEY_ALIAS = "control-cameras";
    private static final String LAST_DIR = "cam-last";
    private static final int MAX_FILE_BYTES = 256000;

    private CamStore() {
    }

    private static SecretKey key() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
            keyGenerator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS, 3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).setRandomizedEncryptionRequired(true).build());
            return keyGenerator.generateKey();
        }
        return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
    }

    public static String sealCreds(String str, String str2) throws Exception {
        if ((str == null || str.isEmpty()) && (str2 == null || str2.isEmpty())) {
            return "";
        }
        return Base64.encodeToString(WalletCrypto.encrypt(key(), CamRecord.joinCreds(str, str2).getBytes(StandardCharsets.UTF_8)), 2);
    }

    public static String[] unsealCreds(String str) throws Exception {
        if (str == null || str.isEmpty()) {
            return new String[]{"", ""};
        }
        return CamRecord.splitCreds(new String(WalletCrypto.decrypt(key(), Base64.decode(str, 2)), StandardCharsets.UTF_8));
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
        File file = new File(context.getFilesDir(), "cameras.json.tmp");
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

    public static synchronized List<CamRecord> list(Context context) throws CorruptException {
        ArrayList arrayList;
        try {
            arrayList = new ArrayList();
            try {
                JSONArray jSONArrayRaw = raw(context);
                for (int i = 0; i < jSONArrayRaw.length(); i++) {
                    CamRecord camRecordFromJson = CamRecord.fromJson(jSONArrayRaw.getJSONObject(i));
                    if (camRecordFromJson != null) {
                        arrayList.add(camRecordFromJson);
                    }
                }
            } catch (CorruptException e) {
                throw e;
            } catch (Exception e2) {
                throw new CorruptException(e2);
            }
        } catch (Throwable th) {
            throw th;
        }
        return arrayList;
    }

    public static synchronized CamRecord byId(Context context, String str) {
        try {
            for (CamRecord camRecord : list(context)) {
                if (camRecord.id.equals(str)) {
                    return camRecord;
                }
            }
        } catch (Exception e) {
        }
        return null;
    }

    public static synchronized void save(Context context, CamRecord camRecord) throws Exception {
        JSONArray jSONArrayRaw = raw(context);
        JSONArray jSONArray = new JSONArray();
        boolean z = false;
        for (int i = 0; i < jSONArrayRaw.length(); i++) {
            JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
            if (camRecord.id.equals(jSONObject.optString("id"))) {
                jSONArray.put(camRecord.toJson());
                z = true;
            } else {
                jSONArray.put(jSONObject);
            }
        }
        if (!z) {
            jSONArray.put(camRecord.toJson());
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
        deleteLastImage(context, str);
    }

    public static synchronized void markGood(Context context, String str, long j) {
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                if (str.equals(jSONObject.optString("id"))) {
                    jSONObject.put("lastGoodAt", j);
                    break;
                }
            }
            write(context, jSONArrayRaw);
        } catch (Exception e) {
        }
    }

    private static File lastImageFile(Context context, String str) {
        return new File(new File(context.getFilesDir(), LAST_DIR), str + ".jpg");
    }

    public static void storeLastImage(Context context, String str, byte[] bArr) {
        try {
            File file = new File(context.getFilesDir(), LAST_DIR);
            file.mkdirs();
            File file2 = new File(file, str + ".tmp");
            FileOutputStream fileOutputStream = new FileOutputStream(file2);
            try {
                fileOutputStream.write(bArr);
                fileOutputStream.close();
                File fileLastImageFile = lastImageFile(context, str);
                if (!file2.renameTo(fileLastImageFile)) {
                    FileOutputStream fileOutputStream2 = new FileOutputStream(fileLastImageFile);
                    try {
                        fileOutputStream2.write(bArr);
                        fileOutputStream2.close();
                        file2.delete();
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
        } catch (Exception e) {
        }
    }

    public static byte[] lastImage(Context context, String str) {
        try {
            File fileLastImageFile = lastImageFile(context, str);
            if (fileLastImageFile.exists() && fileLastImageFile.length() <= 8388608) {
                int length = (int) fileLastImageFile.length();
                byte[] bArr = new byte[length];
                FileInputStream fileInputStream = new FileInputStream(fileLastImageFile);
                int i = 0;
                while (i < length) {
                    try {
                        int i2 = fileInputStream.read(bArr, i, length - i);
                        if (i2 < 0) {
                            break;
                        }
                        i += i2;
                    } catch (Throwable th) {
                        try {
                            fileInputStream.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                }
                fileInputStream.close();
                return bArr;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static void deleteLastImage(Context context, String str) {
        try {
            lastImageFile(context, str).delete();
            new File(new File(context.getFilesDir(), LAST_DIR), str + ".tmp").delete();
        } catch (Exception e) {
        }
    }
}
