/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;

public final class UnlockTimeline {
    private static final int MAX_LINES = 40;

    private UnlockTimeline() {
    }

    public static synchronized void begin(Context context, String str) {
        Prefs.get(context).edit().putString(Prefs.KEY_UNLOCK_TIMELINE, stamp(str)).apply();
        OwnLog.log(context, "Unlock timeline", str);
    }

    public static synchronized void event(Context context, String str) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_UNLOCK_TIMELINE, "");
            String strStamp = (string == null || string.isEmpty()) ? stamp(str) : string + StringUtils.LF + stamp(str);
            String[] strArrSplit = strStamp.split(StringUtils.LF);
            if (strArrSplit.length > 40) {
                StringBuilder sb = new StringBuilder();
                for (int length = strArrSplit.length - 40; length < strArrSplit.length; length++) {
                    if (sb.length() > 0) {
                        sb.append('\n');
                    }
                    sb.append(strArrSplit[length]);
                }
                strStamp = sb.toString();
            }
            Prefs.get(context).edit().putString(Prefs.KEY_UNLOCK_TIMELINE, strStamp).apply();
        } catch (Throwable th) {
        }
        OwnLog.log(context, "Unlock timeline", str);
    }

    public static String read(Context context) {
        String string = Prefs.get(context).getString(Prefs.KEY_UNLOCK_TIMELINE, "");
        return (string == null || string.isEmpty()) ? "none yet" : string;
    }

    private static String stamp(String str) {
        return new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date()) + "  " + str;
    }
}
