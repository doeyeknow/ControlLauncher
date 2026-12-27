/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.io.BufferedReader;
import java.io.Closeable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class HoldWatchClient {
    public static final long HOLD_MS = 1000;
    public static final float HOLD_RADIUS_DP = 12.0f;

    /* JADX INFO: renamed from: app, reason: collision with root package name */
    private final Context f10app;
    private final Callback callback;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile Closeable socket;
    private volatile boolean stopped;
    private Thread worker;

    public interface Callback {
        void onEnded(String str);

        void onHold(float f, float f2);
    }

    public HoldWatchClient(Context context, Callback callback) {
        this.f10app = context.getApplicationContext();
        this.callback = callback;
    }

    public synchronized void start() {
        if (this.worker == null || !this.worker.isAlive()) {
            this.stopped = false;
            this.worker = new Thread(new Runnable() { // from class: app.control.launcher.HoldWatchClient$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    HoldWatchClient.this.run();
                }
            }, "hold-watch");
            this.worker.setDaemon(true);
            this.worker.start();
        }
    }

    public synchronized void stop() {
        this.stopped = true;
        try {
            if (this.socket != null) {
                this.socket.close();
            }
        } catch (Exception e) {
        }
        if (this.worker != null) {
            this.worker.interrupt();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void run() {
        String strRunStream; // M2: assigned in try, catch, and the stopped check; capture copy below
        try {
            strRunStream = runStream();
        } catch (Exception e) {
            strRunStream = "The hold watch failed: " + (e.getMessage() == null ? "connection error" : e.getMessage());
        }
        if (this.stopped) {
            strRunStream = "The hold watch was stopped.";
        }
        final String strRunStreamCapture = strRunStream;
        this.mainHandler.post(new Runnable() { // from class: app.control.launcher.HoldWatchClient$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                HoldWatchClient.this.lambda$run$0(strRunStreamCapture);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$run$0(String str) {
        this.callback.onEnded(str);
    }

    private String runStream() throws Exception {
        String line;
        DisplayMetrics displayMetrics = this.f10app.getResources().getDisplayMetrics();
        double dRadiusNorm = HoldCoordinateMapper.radiusNorm(displayMetrics.density, displayMetrics.widthPixels, displayMetrics.heightPixels, 12.0f);
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("op", "HOLD_WATCH");
        jSONObject.put("token", ShellBridgeClient.token(this.f10app));
        jSONObject.put("radiusNorm", dRadiusNorm);
        jSONObject.put("holdMs", 1000L);
        Stream streamConnect = connect();
        if (streamConnect == null) {
            return "The bridge is not running.";
        }
        this.socket = streamConnect.closeable;
        if (this.stopped) {
            try {
                streamConnect.closeable.close();
            } catch (Exception e) {
            }
            return "The hold watch was stopped.";
        }
        OutputStream outputStream = streamConnect.out;
        outputStream.write((jSONObject.toString() + StringUtils.LF).getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(streamConnect.in, StandardCharsets.UTF_8));
        String line2 = bufferedReader.readLine();
        if (line2 == null) {
            return "The bridge closed the hold watch.";
        }
        try {
            JSONObject jSONObject2 = new JSONObject(line2);
            if (!jSONObject2.optBoolean("ok", false)) {
                if (BridgeGate.isStaleRefusal(jSONObject2)) {
                    return "The bridge is too old — restart it (Deep view → Restart).";
                }
                String strOptString = jSONObject2.optString("error", "");
                return strOptString.isEmpty() ? "The bridge refused the hold watch." : strOptString;
            }
            while (!this.stopped && (line = bufferedReader.readLine()) != null) {
                try {
                    JSONObject jSONObject3 = new JSONObject(line);
                    if (jSONObject3.optBoolean("hold", false)) {
                        double dOptDouble = jSONObject3.optDouble("nx", -1.0d);
                        double dOptDouble2 = jSONObject3.optDouble("ny", -1.0d);
                        if (dOptDouble >= 0.0d && dOptDouble <= 1.0d && dOptDouble2 >= 0.0d && dOptDouble2 <= 1.0d) {
                            final float[] fArrMapHold = mapHold(dOptDouble, dOptDouble2);
                            this.mainHandler.post(new Runnable() { // from class: app.control.launcher.HoldWatchClient$$ExternalSyntheticLambda0
                                @Override // java.lang.Runnable
                                public final void run() {
                                    HoldWatchClient.this.lambda$runStream$1(fArrMapHold);
                                }
                            });
                        }
                    }
                } catch (Exception e2) {
                }
            }
            return this.stopped ? "The hold watch was stopped." : "The bridge ended the hold watch.";
        } catch (Exception e3) {
            return "The bridge answered the hold watch with bad data.";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$runStream$1(float[] fArr) {
        this.callback.onHold(fArr[0], fArr[1]);
    }

    private float[] mapHold(double d, double d2) {
        int rotation;
        try {
            WindowManager windowManager = (WindowManager) this.f10app.getSystemService("window");
            rotation = windowManager != null ? windowManager.getDefaultDisplay().getRotation() : 0;
        } catch (Exception e) {
            rotation = 0;
        }
        DisplayMetrics displayMetrics = this.f10app.getResources().getDisplayMetrics();
        return HoldCoordinateMapper.map(d, d2, rotation, displayMetrics.widthPixels, displayMetrics.heightPixels);
    }

    private static final class Stream {
        Closeable closeable;
        InputStream in;
        OutputStream out;

        private Stream() {
        }
    }

    private Stream connect() {
        LocalSocket localSocket = new LocalSocket();
        try {
            localSocket.connect(new LocalSocketAddress(ShellBridgeMain.SOCKET_NAME, LocalSocketAddress.Namespace.ABSTRACT), 2500);
            Stream stream = new Stream();
            stream.in = localSocket.getInputStream();
            stream.out = localSocket.getOutputStream();
            stream.closeable = localSocket;
            return stream;
        } catch (Exception e) {
            try {
                localSocket.close();
            } catch (Exception e2) {
            }
            try {
                Socket socket = new Socket(InetAddress.getByName("127.0.0.1"), ShellBridgeMain.TCP_PORT);
                Stream stream2 = new Stream();
                stream2.in = socket.getInputStream();
                stream2.out = socket.getOutputStream();
                stream2.closeable = socket;
                return stream2;
            } catch (Exception e3) {
                return null;
            }
        }
    }
}
