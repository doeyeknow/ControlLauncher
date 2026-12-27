/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Set;

public final class Blocklist {
    private static final String TAG = "Blocklist";
    private static Set<String> domains;
    private static int rawCount;

    private Blocklist() {
    }

    // M2: try-with-resources corrupted by jadx; restored to the 1.44
    // original form (identical logic/strings in the 3.294 body).
    public static synchronized Set<String> load(Context context) {
        if (domains != null) {
            return domains;
        }
        HashSet hashSet = new HashSet(65536);
        try (InputStream inputStreamOpen = context.getAssets().open("blocklist.txt");
             BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStreamOpen))) {
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                String strTrim = line.trim();
                if (!strTrim.isEmpty()) {
                    hashSet.add(strTrim);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "failed to load blocklist", e);
        }
        domains = hashSet;
        rawCount = hashSet.size();
        Log.i(TAG, "blocklist loaded: " + rawCount + " domains");
        return domains;
    }

    public static int size(Context context) {
        load(context);
        return rawCount;
    }

    public static boolean isBlocked(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        Set<String> setLoad = load(context);
        String lowerCase = str.toLowerCase();
        if (lowerCase.endsWith(".")) {
            lowerCase = lowerCase.substring(0, lowerCase.length() - 1);
        }
        while (!setLoad.contains(lowerCase)) {
            int iIndexOf = lowerCase.indexOf(46);
            if (iIndexOf < 0) {
                return false;
            }
            lowerCase = lowerCase.substring(iIndexOf + 1);
            if (lowerCase.indexOf(46) < 0) {
                return setLoad.contains(lowerCase);
            }
        }
        return true;
    }
}
