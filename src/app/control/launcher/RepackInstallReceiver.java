/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Date;
import org.apache.commons.lang3.StringUtils;

public class RepackInstallReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
            int intExtra = intent.getIntExtra("android.content.pm.extra.STATUS", 1);
            String stringExtra = intent.getStringExtra("android.content.pm.extra.STATUS_MESSAGE");
            String stringExtra2 = intent.getStringExtra(ResourceEditorActivity.EXTRA_INSTALL_KIND);
            String stringExtra3 = intent.getStringExtra(ResourceEditorActivity.EXTRA_INSTALL_TARGET);
            String str = ResourceEditorActivity.installStatusName(intExtra) + ((stringExtra == null || stringExtra.isEmpty()) ? "" : " — " + stringExtra);
            SharedPreferences.Editor editorEdit = context.getSharedPreferences("resedit_install", 0).edit();
            if (stringExtra2 == null) {
                stringExtra2 = "install";
            }
            if (stringExtra3 == null) {
                stringExtra3 = "?";
            }
            editorEdit.putString("last", stringExtra2 + StringUtils.SPACE + stringExtra3 + ": " + str + " at " + String.valueOf(new Date())).commit();
        } catch (Exception e) {
        }
        try {
            Intent intent2 = new Intent(context, (Class<?>) ResourceEditorActivity.class);
            intent2.putExtras(intent);
            intent2.addFlags(805306368);
            context.startActivity(intent2);
        } catch (Exception e2) {
        }
    }
}
