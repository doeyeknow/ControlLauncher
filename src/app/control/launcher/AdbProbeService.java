/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import org.apache.commons.lang3.StringUtils;

public class AdbProbeService extends Service {
    public static final String RESULT_FILE = "adb-probe.txt";

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i, final int i2) {
        writeResult("RUNNING", "Separate-process probe running…");
        AdbStarter.runShellCommand(this, "id", new AdbStarter.ShellCallback() { // from class: app.control.launcher.AdbProbeService.1
            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onStatus(String str) {
                AdbProbeService.this.writeResult("RUNNING", str);
            }

            @Override // app.control.launcher.AdbStarter.ShellCallback
            public void onDone(boolean z, String str, String str2) {
                if (!z) {
                    AdbProbeService.this.writeResult("DONE", "Probe connect failed from the :adbprobe process: " + str2);
                } else {
                    AdbProbeService.this.writeResult("DONE", "Probe connect succeeded from the :adbprobe process. id output: " + (str == null ? "" : str.trim()));
                }
                AdbProbeService.this.stopSelf(i2);
            }
        });
        return 2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void writeResult(String str, String str2) {
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(new File(getFilesDir(), RESULT_FILE));
            try {
                fileOutputStream.write((str + StringUtils.LF + str2).getBytes(StandardCharsets.UTF_8));
                fileOutputStream.close();
            } catch (Throwable th) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
        }
    }
}
