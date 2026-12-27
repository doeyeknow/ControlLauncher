/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;

final class NativeAdb {

    static final class Output {
        int exit = -1;
        String text = "";
        String error = "";

        Output() {
        }
    }

    private NativeAdb() {
    }

    static File binary(Context context) {
        return new File(context.getApplicationInfo().nativeLibraryDir, "libadb.so");
    }

    static boolean available(Context context) {
        File fileBinary = binary(context);
        return fileBinary.exists() && fileBinary.length() > 0;
    }

    static Output run(Context context, long j, String... strArr) {
        Output output = new Output();
        try {
            File file = new File(context.getFilesDir(), "adb-home");
            if (!file.exists()) {
                file.mkdirs();
            }
            ArrayList arrayList = new ArrayList();
            arrayList.add(binary(context).getAbsolutePath());
            for (String str : strArr) {
                arrayList.add(str);
            }
            ProcessBuilder processBuilder = new ProcessBuilder(arrayList);
            processBuilder.environment().put("HOME", file.getAbsolutePath());
            processBuilder.environment().put("LD_LIBRARY_PATH", context.getApplicationInfo().nativeLibraryDir);
            processBuilder.environment().put("TMPDIR", context.getCacheDir().getAbsolutePath());
            processBuilder.redirectErrorStream(true);
            final Process processStart = processBuilder.start();
            final StringBuilder sb = new StringBuilder();
            Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.NativeAdb$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    NativeAdb.lambda$run$0(processStart, sb);
                }
            }, "native-adb-reader");
            thread.setDaemon(true);
            thread.start();
            boolean zWaitFor = processStart.waitFor(j, TimeUnit.MILLISECONDS);
            if (!zWaitFor) {
                processStart.destroyForcibly();
                output.error = "native adb timed out";
            } else {
                output.exit = processStart.exitValue();
            }
            thread.join(1000L);
            synchronized (sb) {
                output.text = sb.toString().trim();
            }
            if (!zWaitFor && output.text.isEmpty()) {
                output.text = output.error;
            }
        } catch (Exception e) {
            output.error = e.getClass().getSimpleName() + ": " + (e.getMessage() == null ? "" : e.getMessage());
            output.text = output.error;
        }
        return output;
    }

    static /* synthetic */ void lambda$run$0(Process process, StringBuilder sb) {
        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            while (true) {
                try {
                    String line = bufferedReader.readLine();
                    if (line != null) {
                        synchronized (sb) {
                            try {
                                sb.append(line).append('\n');
                            } catch (Throwable th) {
                                throw th;
                            }
                        }
                    } else {
                        bufferedReader.close();
                        return;
                    }
                } catch (Throwable th2) {
                    try {
                        bufferedReader.close();
                    } catch (Throwable th3) {
                        th2.addSuppressed(th3);
                    }
                    throw th2;
                }
            }
        } catch (Exception e) {
        }
    }

    static Output pair(Context context, InetAddress inetAddress, int i, String str) {
        return run(context, 30000L, "pair", inetAddress.getHostAddress() + ":" + i, str);
    }

    static Output tcpip(Context context, InetAddress inetAddress, int i, int i2) {
        return run(context, 20000L, "-s", inetAddress.getHostAddress() + ":" + i, "tcpip", String.valueOf(i2));
    }

    static Output disconnect(Context context, InetAddress inetAddress, int i) {
        return run(context, SoundExchange.ACK_WINDOW_MS, "disconnect", inetAddress.getHostAddress() + ":" + i);
    }

    static boolean pairSucceeded(Output output) {
        return output.exit == 0 && output.text.contains("Successfully paired");
    }

    static AdbClient.Result shell(Context context, InetAddress inetAddress, int i, String str, int i2) {
        AdbClient.Result result = new AdbClient.Result();
        result.usedHost = inetAddress;
        String str2 = inetAddress.getHostAddress() + ":" + i;
        Output outputRun = run(context, 20000L, "connect", str2);
        String str3 = outputRun.text == null ? "" : outputRun.text;
        if (!(str3.contains("connected to") || str3.contains("already connected"))) {
            result.error = "[native adb] connect failed: " + firstLine(str3);
            return result;
        }
        result.connected = true;
        Output outputRun2 = run(context, i2, "-s", str2, "shell", str);
        String str4 = outputRun2.text != null ? outputRun2.text : "";
        if (str4.contains("device unauthorized") || str4.contains("device offline") || str4.contains("no devices/emulators found")) {
            result.error = "[native adb] " + firstLine(str4);
            return result;
        }
        result.authorized = true;
        result.output = str4;
        if (outputRun2.exit != 0 && str4.isEmpty()) {
            result.error = "[native adb] shell exited " + outputRun2.exit;
        }
        return result;
    }

    static final class Session {
        private volatile boolean alive;
        private int counter;
        private BufferedWriter in;
        private final BlockingQueue<String> lines = new LinkedBlockingQueue();
        private Process process;

        Session() {
        }

        static Session open(Context context, InetAddress inetAddress, int i) {
            String str = inetAddress.getHostAddress() + ":" + i;
            Output outputRun = NativeAdb.run(context, 20000L, "connect", str);
            String str2 = outputRun.text == null ? "" : outputRun.text;
            if (!str2.contains("connected to") && !str2.contains("already connected")) {
                return null;
            }
            final Session session = new Session();
            try {
                File file = new File(context.getFilesDir(), "adb-home");
                if (!file.exists()) {
                    file.mkdirs();
                }
                ProcessBuilder processBuilder = new ProcessBuilder(NativeAdb.binary(context).getAbsolutePath(), "-s", str, "shell");
                processBuilder.environment().put("HOME", file.getAbsolutePath());
                processBuilder.environment().put("LD_LIBRARY_PATH", context.getApplicationInfo().nativeLibraryDir);
                processBuilder.environment().put("TMPDIR", context.getCacheDir().getAbsolutePath());
                processBuilder.redirectErrorStream(true);
                session.process = processBuilder.start();
                session.in = new BufferedWriter(new OutputStreamWriter(session.process.getOutputStream(), StandardCharsets.UTF_8));
                session.alive = true;
                Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.NativeAdb$Session$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        NativeAdb.Session.lambda$open$0(session);
                    }
                }, "native-adb-session");
                thread.setDaemon(true);
                thread.start();
                session.exec("true", 8000L);
                if (session.alive) {
                    return session;
                }
                return null;
            } catch (Exception e) {
                return null;
            }
        }

        static /* synthetic */ void lambda$open$0(Session session) {
            try {
                BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(session.process.getInputStream(), StandardCharsets.UTF_8));
                while (true) {
                    try {
                        String line = bufferedReader.readLine();
                        if (line == null) {
                            break;
                        } else {
                            session.lines.offer(line);
                        }
                        session.alive = false;
                    } catch (Throwable th) {
                        try {
                            bufferedReader.close();
                        } catch (Throwable th2) {
                            th.addSuppressed(th2);
                        }
                        throw th;
                    }
                }
                bufferedReader.close();
            } catch (Exception e) {
            }
            session.alive = false;
        }

        boolean alive() {
            return this.alive && this.process != null && this.process.isAlive();
        }

        synchronized String exec(String str, long j) {
            try {
                if (!alive()) {
                    return null;
                }
                int i = this.counter + 1;
                this.counter = i;
                String str2 = "__CTRL_DONE_" + i + "__";
                try {
                    this.in.write(str);
                    this.in.write(StringUtils.LF);
                    this.in.write("echo " + str2);
                    this.in.write(StringUtils.LF);
                    this.in.flush();
                    StringBuilder sb = new StringBuilder();
                    long jCurrentTimeMillis = System.currentTimeMillis() + j;
                    while (System.currentTimeMillis() < jCurrentTimeMillis) {
                        try {
                            String strPoll = this.lines.poll(500L, TimeUnit.MILLISECONDS);
                            if (strPoll == null) {
                                if (!alive()) {
                                    break;
                                }
                            } else {
                                if (strPoll.contains(str2)) {
                                    return sb.toString().trim();
                                }
                                if (sb.length() > 0) {
                                    sb.append('\n');
                                }
                                sb.append(strPoll);
                            }
                        } catch (InterruptedException e) {
                        }
                    }
                    return sb.length() != 0 ? sb.toString().trim() : null;
                } catch (Exception e2) {
                    this.alive = false;
                    return null;
                }
            } catch (Throwable th) {
                throw th;
            }
        }

        void close() {
            this.alive = false;
            try {
                if (this.in != null) {
                    this.in.close();
                }
            } catch (Exception e) {
            }
            if (this.process != null) {
                this.process.destroy();
            }
        }
    }

    private static String firstLine(String str) {
        if (str == null || str.isEmpty()) {
            return "(no output)";
        }
        int iIndexOf = str.indexOf(10);
        if (iIndexOf >= 0) {
            str = str.substring(0, iIndexOf);
        }
        return str.length() > 200 ? str.substring(0, 200) : str;
    }
}
