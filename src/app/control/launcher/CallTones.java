/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public final class CallTones {
    public static final String[] IDS = {"classic", "chime", "marimba", "pulse", "silent", "custom", "recorded"};
    public static final String[] LABELS = {"Classic ring", "Chime melody", "Marimba arpeggio", "Soft pulse", "Silent", "My audio file", "My recording"};
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Player incoming;
    private static Player preview;
    private static Player ringback;

    private CallTones() {
    }

    public static String ringbackId(Context context) {
        return Prefs.get(context).getString(Prefs.KEY_RINGBACK_TONE, "classic");
    }

    public static String ringtoneId(Context context) {
        return Prefs.get(context).getString(Prefs.KEY_RINGTONE_TONE, "classic");
    }

    public static void setRingbackId(Context context, String str) {
        Prefs.get(context).edit().putString(Prefs.KEY_RINGBACK_TONE, str).apply();
    }

    public static void setRingtoneId(Context context, String str) {
        Prefs.get(context).edit().putString(Prefs.KEY_RINGTONE_TONE, str).apply();
    }

    public static String labelFor(String str) {
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(str)) {
                return LABELS[i];
            }
        }
        return LABELS[0];
    }

    public static File customFile(Context context) {
        return new File(context.getFilesDir(), "calltone-custom.audio");
    }

    public static File recordedFile(Context context, boolean z) {
        String str = z ? "calltone-ringback" : "calltone-ringtone";
        File file = new File(context.getFilesDir(), str + ".m4a");
        if (file.isFile() && file.length() > 0) {
            return file;
        }
        File file2 = new File(context.getFilesDir(), str + ".wav");
        return (!file2.isFile() || file2.length() <= 0) ? file : file2;
    }

    public static boolean hasRecorded(Context context, boolean z) {
        File fileRecordedFile = recordedFile(context, z);
        return fileRecordedFile.isFile() && fileRecordedFile.length() > 0;
    }

    public static boolean hasCustomFile(Context context) {
        File fileCustomFile = customFile(context);
        return fileCustomFile.isFile() && fileCustomFile.length() > 0;
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop,
    // unreachable tail). Restored: null stream / >20MB / error = false,
    // success = bytes written > 0.
    public static boolean importCustomFile(Context context, Uri uri) {
        try (InputStream inputStreamOpenInputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStreamOpenInputStream == null) {
                return false;
            }
            try (FileOutputStream fileOutputStream = new FileOutputStream(customFile(context))) {
                byte[] bArr = new byte[8192];
                long j = 0;
                int i;
                while ((i = inputStreamOpenInputStream.read(bArr)) > 0) {
                    j += (long) i;
                    if (j > 20971520) {
                        return false;
                    }
                    fileOutputStream.write(bArr, 0, i);
                }
                return j > 0;
            }
        } catch (Throwable th) {
            return false;
        }
    }

    public static synchronized void startRingback(Context context) {
        stopRingback();
        ringback = new Player(context.getApplicationContext(), ringbackId(context), 0, 0.5f, recordedFile(context, true));
        ringback.start();
    }

    public static synchronized void stopRingback() {
        if (ringback != null) {
            ringback.stop();
            ringback = null;
        }
    }

    public static synchronized void startIncoming(Context context) {
        stopIncoming();
        incoming = new Player(context.getApplicationContext(), ringtoneId(context), 2, 0.9f, recordedFile(context, false));
        incoming.start();
    }

    public static synchronized void stopIncoming() {
        if (incoming != null) {
            incoming.stop();
            incoming = null;
        }
    }

    public static synchronized void preview(Context context, String str) {
        preview(context, str, true);
    }

    public static synchronized void preview(Context context, String str, boolean z) {
        stopPreview();
        preview = new Player(context.getApplicationContext(), str, 3, 0.7f, recordedFile(context, z));
        preview.start();
        final Player player = preview;
        MAIN.postDelayed(new Runnable() { // from class: app.control.launcher.CallTones$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                CallTones.lambda$preview$0(player);
            }
        }, NotifyPolicy.TALKING_REFRESH_MS);
    }

    static /* synthetic */ void lambda$preview$0(Player player) {
        synchronized (CallTones.class) {
            if (preview == player) {
                stopPreview();
            }
        }
    }

    public static synchronized void stopPreview() {
        if (preview != null) {
            preview.stop();
            preview = null;
        }
    }

    public static synchronized void stopAll() {
        stopRingback();
        stopIncoming();
        stopPreview();
    }

    /* JADX INFO: Access modifiers changed from: private */
    static final class Player {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        private final Context f5app;
        private final float gain;
        private final String id;
        private MediaPlayer media;
        private final File recorded;
        private volatile boolean running;
        private final int stream;
        private Thread thread;

        Player(Context context, String str, int i, float f, File file) {
            this.f5app = context;
            this.id = str == null ? "classic" : str;
            this.stream = i;
            this.gain = f;
            this.recorded = file;
        }

        void start() {
            File fileCustomFile;
            if ("silent".equals(this.id)) {
                return;
            }
            this.running = true;
            if ("custom".equals(this.id) && CallTones.hasCustomFile(this.f5app)) {
                fileCustomFile = CallTones.customFile(this.f5app);
            } else {
                fileCustomFile = (!"recorded".equals(this.id) || this.recorded == null || !this.recorded.isFile() || this.recorded.length() <= 0) ? null : this.recorded;
            }
            if (fileCustomFile != null) {
                try {
                    this.media = new MediaPlayer();
                    this.media.setAudioAttributes(new AudioAttributes.Builder().setLegacyStreamType(this.stream).build());
                    this.media.setDataSource(fileCustomFile.getAbsolutePath());
                    this.media.setLooping(true);
                    this.media.setVolume(this.gain, this.gain);
                    this.media.prepare();
                    this.media.start();
                    return;
                } catch (Throwable th) {
                    this.media = null;
                }
            }
            this.thread = new Thread(new Runnable() { // from class: app.control.launcher.CallTones$Player$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    Player.this.synthLoop();
                }
            }, "call-tone");
            this.thread.start();
        }

        void stop() {
            this.running = false;
            try {
                if (this.media != null) {
                    this.media.stop();
                    this.media.release();
                }
            } catch (Throwable th) {
            }
            this.media = null;
            if (this.thread != null) {
                this.thread.interrupt();
            }
            this.thread = null;
        }

        /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
        /* JADX WARN: Code duplicated, block: B:14:0x0029  */
        private double[][] cycle() {
            switch (this.id) {
                case "chime":
                    return new double[][]{new double[]{1318.5d, 0.45d, 1.0d}, new double[]{1568.0d, 0.45d, 1.0d}, new double[]{2093.0d, 0.9d, 1.0d}, new double[]{0.0d, 1.6d, 0.0d}};
                case "marimba":
                    return new double[][]{new double[]{523.3d, 0.35d, 1.0d}, new double[]{659.3d, 0.35d, 1.0d}, new double[]{784.0d, 0.35d, 1.0d}, new double[]{659.3d, 0.35d, 1.0d}, new double[]{523.3d, 0.7d, 1.0d}, new double[]{0.0d, 1.4d, 0.0d}};
                case "pulse":
                    return new double[][]{new double[]{880.0d, 0.25d, 0.0d}, new double[]{0.0d, 0.25d, 0.0d}, new double[]{880.0d, 0.25d, 0.0d}, new double[]{0.0d, 2.25d, 0.0d}};
                default:
                    return new double[][]{new double[]{440.0d, 2.0d, 0.0d}, new double[]{0.0d, 4.0d, 0.0d}};
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* JADX WARN: Code duplicated, block: B:64:0x0156 A[Catch: all -> 0x015d, TRY_LEAVE, TryCatch #4 {all -> 0x015d, blocks: (B:64:0x0156, B:59:0x0149), top: B:79:0x0007 }] */
        /* JADX WARN: Code duplicated, block: B:96:? A[RETURN, SYNTHETIC] */
        public void synthLoop() {
            AudioTrack audioTrack;
            char c;
            char c2;
            char c3 = 2;
            AudioTrack audioTrackBuild = null;
            try {
                try {
                    char c4 = 1;
                    audioTrackBuild = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setLegacyStreamType(this.stream).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(22050).setChannelMask(4).setEncoding(2).build()).setBufferSizeInBytes(Math.max(AudioTrack.getMinBufferSize(22050, 4, 2), 22050)).setTransferMode(1).build();
                    try {
                        audioTrackBuild.play();
                        double[][] dArrCycle = cycle();
                        int i = 0;
                        boolean z = ("chime".equals(this.id) || "marimba".equals(this.id) || "pulse".equals(this.id)) ? false : true;
                        while (this.running) {
                            int length = dArrCycle.length;
                            int i2 = i;
                            while (i2 < length) {
                                double[] dArr = dArrCycle[i2];
                                if (!this.running) {
                                    break;
                                }
                                double d = 22050.0d;
                                int i3 = (int) (dArr[c4] * 22050.0d);
                                short[] sArr = new short[i3];
                                int i4 = i;
                                while (i4 < i3) {
                                    AudioTrack audioTrack2 = audioTrackBuild;
                                    double d2 = ((double) i4) / d;
                                    try {
                                        double d3 = 0.0d;
                                        if (dArr[i] > 0.0d) {
                                            double dSin = Math.sin(dArr[i] * 6.283185307179586d * d2);
                                            if (z) {
                                                dSin = (dSin + Math.sin(3015.928947446201d * d2)) / 2.0d;
                                            }
                                            double dMin = Math.min(1.0d, ((double) Math.min(i4, i3 - i4)) / 441.0d);
                                            c = 2;
                                            if (dArr[2] > 0.0d) {
                                                c2 = 1;
                                                dMin *= Math.exp(((-3.0d) * d2) / dArr[1]);
                                            } else {
                                                c2 = 1;
                                            }
                                            d3 = dSin * dMin;
                                        } else {
                                            c = c3;
                                            c2 = 1;
                                        }
                                        sArr[i4] = (short) (16000.0d * d3 * ((double) this.gain));
                                        i4++;
                                        c3 = c;
                                        c4 = c2;
                                        audioTrackBuild = audioTrack2;
                                        i = 0;
                                        d = 22050.0d;
                                    } catch (Throwable th) {
                                        audioTrackBuild = audioTrack2;
                                    }
                                }
                                char c5 = c4;
                                AudioTrack audioTrack3 = audioTrackBuild;
                                char c6 = c3;
                                int i5 = 0;
                                while (true) {
                                    try {
                                        if (!this.running || i5 >= i3) {
                                            audioTrack = audioTrack3;
                                            break;
                                        }
                                        audioTrack = audioTrack3;
                                        try {
                                            int iWrite = audioTrack.write(sArr, i5, i3 - i5);
                                            if (iWrite <= 0) {
                                                break;
                                            }
                                            i5 += iWrite;
                                            audioTrack3 = audioTrack;
                                        } catch (Throwable th2) {
                                            audioTrackBuild = audioTrack;
                                            if (audioTrackBuild != null) {
                                                audioTrackBuild.stop();
                                                audioTrackBuild.release();
                                            }
                                            return;
                                        }
                                    } catch (Throwable th3) {
                                        audioTrack = audioTrack3;
                                    }
                                }
                                i2++;
                                c3 = c6;
                                c4 = c5;
                                audioTrackBuild = audioTrack;
                                i = 0;
                                if (audioTrackBuild != null) {
                                    audioTrackBuild.stop();
                                    audioTrackBuild.release();
                                }
                                return;
                            }
                            c3 = c3;
                            c4 = c4;
                            audioTrackBuild = audioTrackBuild;
                            i = 0;
                        }
                        AudioTrack audioTrack4 = audioTrackBuild;
                        if (audioTrack4 != null) {
                            audioTrack4.stop();
                            audioTrack4.release();
                        }
                    } catch (Throwable th4) {
                    }
                } catch (Throwable th5) {
                }
            } catch (Throwable th6) {
            }
        }
    }
}
