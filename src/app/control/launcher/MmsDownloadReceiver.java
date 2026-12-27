/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.apache.commons.lang3.StringUtils;

public class MmsDownloadReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        String stringExtra = intent.getStringExtra("row");
        String stringExtra2 = intent.getStringExtra("file");
        String str = "MMS received";
        if (stringExtra2 != null) {
            try {
                String strTrim = new String(Files.readAllBytes(new File(stringExtra2).toPath()), StandardCharsets.UTF_8).replaceAll("[^\\x20-\\x7E\\n]", StringUtils.SPACE).replaceAll("\\s+", StringUtils.SPACE).trim();
                if (strTrim.length() > 8) {
                    if (strTrim.length() > 300) {
                        strTrim = strTrim.substring(0, DeviceMeterReads.CPU_SAMPLE_DELAY_MS);
                    }
                    str = strTrim;
                }
            } catch (Exception e) {
            }
        }
        if (stringExtra != null) {
            try {
                ContentValues contentValues = new ContentValues();
                contentValues.put("sub", str);
                context.getContentResolver().update(Uri.parse(stringExtra), contentValues, null, null);
            } catch (Exception e2) {
            }
        }
    }
}
