/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class OwnLog {
    private static final String FILE_NAME = "own-log.json";
    private static final int MAX = 240;

    public static final class Entry {
        public final String area;
        public final String message;
        public final long time;

        Entry(long j, String str, String str2) {
            this.time = j;
            this.area = str;
            this.message = str2;
        }
    }

    private OwnLog() {
    }

    // M2: jadx duplicated this method's tail into a corrupted else-branch
    // (no try, uninitialized loop var, no MAX cap) plus a stray throw th.
    // Restored single road: normalize, log, prepend entry, keep MAX total.
    public static synchronized void log(Context context, String str, String str2) {
        if (str == null || str.isEmpty()) {
            str = "Control";
        }
        if (str2 == null) {
            str2 = "";
        }
        Log.i("ControlOwnLog", str + ": " + str2);
        try {
            JSONArray jSONArrayRaw = raw(context);
            JSONArray jSONArray = new JSONArray();
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("time", System.currentTimeMillis());
            jSONObject.put("area", str);
            jSONObject.put("message", str2);
            jSONArray.put(jSONObject);
            for (int i = 0; i < jSONArrayRaw.length() && jSONArray.length() < MAX; i++) {
                jSONArray.put(jSONArrayRaw.get(i));
            }
            write(context, jSONArray);
        } catch (Exception e) {
        }
    }

    public static synchronized List<Entry> entries(Context context) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        try {
            JSONArray jSONArrayRaw = raw(context);
            for (int i = 0; i < jSONArrayRaw.length(); i++) {
                JSONObject jSONObject = jSONArrayRaw.getJSONObject(i);
                arrayList.add(new Entry(jSONObject.optLong("time"), jSONObject.optString("area"), jSONObject.optString("message")));
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static synchronized void clear(Context context) {
        try {
            write(context, new JSONArray());
        } catch (Exception e) {
        }
    }

    public static synchronized void wipe(Context context) {
        try {
            new File(context.getFilesDir(), FILE_NAME).delete();
        } catch (Exception e) {
        }
    }

    private static JSONArray raw(Context context) throws Exception {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (!file.exists()) {
            return new JSONArray();
        }
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            int iMin = (int) Math.min(file.length(), 512000L);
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
        File file = new File(context.getFilesDir(), "own-log.json.tmp");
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
}
