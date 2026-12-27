/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import java.util.Objects;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public final class AudioKeyAudio {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private AudioKeyAudio() {
    }

    public static final class Player {
        private volatile int generation;
        private volatile boolean stopped;
        private AudioTrack track;
        private Thread worker;

        public interface Cb {
            void onDone();

            void onError(String str);

            void onProgress(float f);
        }

        public void play(short[] sArr, final Cb cb) {
        Exception e = null; // M1: jadx dropped catch-variable declaration
            AudioTrack audioTrackBuild; // M2 try/catch assign
            stop();
            if (sArr == null || sArr.length == 0) {
                AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onError("Couldn't play the sound: nothing to play.");
                    }
                });
                return;
            }
            int minBufferSize = 0;
            this.stopped = false;
            final int i = this.generation + 1;
            this.generation = i;
            final int length = sArr.length;
            try {
                minBufferSize = AudioTrack.getMinBufferSize(AudioModem.SAMPLE_RATE, 4, 2);
            } catch (Exception eM1) { e = eM1;
            }
            final int iMax = Math.max(minBufferSize, 8192);
            try {
                audioTrackBuild = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(4).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(AudioModem.SAMPLE_RATE).setEncoding(2).setChannelMask(4).build()).setBufferSizeInBytes(iMax).setTransferMode(1).build();
                try {
                    if (audioTrackBuild.getState() != 1) {
                        final int state = audioTrackBuild.getState();
                        safeRelease(audioTrackBuild);
                        AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda1
                            @Override // java.lang.Runnable
                            public final void run() {
                                cb.onError("Couldn't play the sound: AudioTrack would not initialize" + AudioKeyAudio.Player.detail(state, iMax, PKIFailureInfo.systemUnavail, 0));
                            }
                        });
                        return;
                    } else {
                        this.track = audioTrackBuild;
                        audioTrackBuild.play();
                        final byte[] bytes = toBytes(sArr);
                        final AudioTrack trackFinal = audioTrackBuild;
                        this.worker = new Thread(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda3
                            @Override // java.lang.Runnable
                            public final void run() {
                                Player.this.lambda$play$6(bytes, i, trackFinal, length, cb, iMax);
                            }
                        }, "audio-key-play");
                        this.worker.start();
                        return;
                    }
                } catch (Exception e2) {
                    e = e2;
                }
            } catch (Exception e3) {
                e = e3;
                audioTrackBuild = null;
            }
            if (audioTrackBuild != null) {
                if (this.track == audioTrackBuild) {
                    this.track = null;
                }
                safeRelease(audioTrackBuild);
            }
            final String strValueOf = String.valueOf(e.getMessage());
            AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    cb.onError("Couldn't play the sound: " + strValueOf + AudioKeyAudio.Player.detail(-1, iMax, PKIFailureInfo.systemUnavail, 0));
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$play$6(byte[] bArr, int i, AudioTrack audioTrack, int i2, final Cb cb, final int i3) {
            String str = null;
            int i4 = PKIFailureInfo.systemUnavail;
            int iSafeState = -1;
            boolean z = false;
            int i6 = 0;
            while (i6 < bArr.length && !this.stopped && i == this.generation) {
                int iWrite;
                try {
                    iWrite = audioTrack.write(bArr, i6, Math.min(4096, bArr.length - i6));
                } catch (Exception e) {
                    if (!this.stopped && i == this.generation) {
                        iSafeState = safeState(audioTrack);
                        str = "Playback failed: " + String.valueOf(e.getMessage());
                    }
                    break;
                }
                if (iWrite < 0) {
                    i4 = iWrite;
                    if (!this.stopped && i == this.generation) {
                        iSafeState = safeState(audioTrack);
                        str = "AudioTrack.write failed";
                    }
                    break;
                } else if (iWrite == 0) {
                    try {
                        Thread.sleep(10L);
                    } catch (InterruptedException e) {
                        // stop() interrupts the worker; loop condition re-checks stopped/generation
                    }
                } else {
                    i6 += iWrite;
                    final float fHeadFrac = headFrac(audioTrack, i2);
                    if (i == this.generation && !this.stopped) {
                        AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda4
                            @Override // java.lang.Runnable
                            public final void run() {
                                cb.onProgress(fHeadFrac);
                            }
                        });
                    }
                }
            }
            while (str == null && !this.stopped && i == this.generation) {
                int playbackHeadPosition = audioTrack.getPlaybackHeadPosition();
                final float fMin = Math.min(1.0f, Math.max(SkyCycle.ICE_SOLID_C, playbackHeadPosition / i2));
                AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda5
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onProgress(fMin);
                    }
                });
                if (playbackHeadPosition >= i2) {
                    break;
                }
                try {
                    Thread.sleep(80L);
                } catch (InterruptedException e) {
                    // stop() interrupts the worker; loop condition re-checks stopped/generation
                }
            }
            final String str2 = str;
            final int i5 = i4;
            if (str2 == null && !this.stopped && i == this.generation) {
                z = true;
            }
            releaseTrack(audioTrack);
            if (this.stopped || i != this.generation) {
                return;
            }
            if (str2 != null) {
                final int i7 = iSafeState;
                final int written = i6;
                AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda6
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onError("Couldn't play the sound: " + str2 + AudioKeyAudio.Player.detail(i7, i3, i5, written));
                    }
                });
            } else if (z) {
                Handler handler = AudioKeyAudio.MAIN;
                Objects.requireNonNull(cb);
                handler.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Player$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onDone();
                    }
                });
            }
        }

        public boolean isPlaying() {
            return (this.track == null || this.stopped) ? false : true;
        }

        public void stop() {
            this.stopped = true;
            this.generation++;
            AudioTrack audioTrack = this.track;
            this.track = null;
            safeRelease(audioTrack);
            if (this.worker != null) {
                this.worker.interrupt();
                this.worker = null;
            }
        }

        private void releaseTrack(AudioTrack audioTrack) {
            if (this.track == audioTrack) {
                this.track = null;
            }
            safeRelease(audioTrack);
        }

        private static void safeRelease(AudioTrack audioTrack) {
            if (audioTrack == null) {
                return;
            }
            try {
                audioTrack.stop();
            } catch (Exception e) {
            }
            try {
                audioTrack.release();
            } catch (Exception e2) {
            }
        }

        private static int safeState(AudioTrack audioTrack) {
            try {
                return audioTrack.getState();
            } catch (Exception e) {
                return -1;
            }
        }

        private static float headFrac(AudioTrack audioTrack, int i) {
            try {
                return Math.min(1.0f, Math.max(SkyCycle.ICE_SOLID_C, audioTrack.getPlaybackHeadPosition() / i));
            } catch (Exception e) {
                return SkyCycle.ICE_SOLID_C;
            }
        }

        private static byte[] toBytes(short[] sArr) {
            byte[] bArr = new byte[sArr.length * 2];
            for (int i = 0; i < sArr.length; i++) {
                int i2 = i * 2;
                bArr[i2] = (byte) (sArr[i] & 255);
                bArr[i2 + 1] = (byte) ((sArr[i] >> 8) & 255);
            }
            return bArr;
        }

        private static String detail(int i, int i2, int i3, int i4) {
            StringBuilder sb = new StringBuilder(" (state=");
            if (i == 1) {
                sb.append("initialized");
            } else if (i == 0) {
                sb.append("uninitialized");
            } else if (i < 0) {
                sb.append("unknown");
            } else {
                sb.append(i);
            }
            sb.append(", buffer=").append(i2).append(" bytes");
            sb.append(", rate=").append(AudioModem.SAMPLE_RATE).append(" Hz");
            if (i3 != Integer.MIN_VALUE) {
                sb.append(", write=").append(i3);
            }
            if (i4 > 0) {
                sb.append(", wrote=").append(i4).append(" bytes");
            }
            sb.append(")");
            return sb.toString();
        }
    }

    public static final class Listener {
        private AudioModem.Decoder decoder;
        private Thread reader;
        private AudioRecord recorder;
        private volatile boolean stopped;

        public interface Cb {
            void onCrcError();

            void onError(String str);

            void onFrame(byte[] bArr);

            void onLevel(double d);

            void onTypeHeard(int i);
        }

        public boolean start(final Cb cb) {
            stop();
            this.stopped = false;
            this.decoder = new AudioModem.Decoder(new AnonymousClass1(cb));
            try {
                this.recorder = new AudioRecord(1, AudioModem.SAMPLE_RATE, 16, 2, Math.max(AudioRecord.getMinBufferSize(AudioModem.SAMPLE_RATE, 16, 2), 16384));
                if (this.recorder.getState() != 1) {
                    throw new IllegalStateException("AudioRecord would not initialize");
                }
                this.recorder.startRecording();
                this.reader = new Thread(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Listener$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        Listener.this.lambda$start$1(cb);
                    }
                }, "audio-key-listen");
                this.reader.start();
                return true;
            } catch (Exception e) {
                release();
                cb.onError("Couldn't open the microphone: " + String.valueOf(e.getMessage()));
                return false;
            }
        }

        /* JADX INFO: renamed from: app.control.launcher.AudioKeyAudio$Listener$1, reason: invalid class name */
        class AnonymousClass1 implements AudioModem.Decoder.Listener {
            final /* synthetic */ Cb val$cb;

            AnonymousClass1(Cb cb) {
                this.val$cb = cb;
            }

            @Override // app.control.launcher.AudioModem.Decoder.Listener
            public void onFrame(int i, final byte[] bArr) {
                Handler handler = AudioKeyAudio.MAIN;
                final Cb cb = this.val$cb;
                handler.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Listener$1$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onFrame(bArr);
                    }
                });
            }

            @Override // app.control.launcher.AudioModem.Decoder.Listener
            public void onTypeHeard(final int i) {
                Handler handler = AudioKeyAudio.MAIN;
                final Cb cb = this.val$cb;
                handler.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Listener$1$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onTypeHeard(i);
                    }
                });
            }

            @Override // app.control.launcher.AudioModem.Decoder.Listener
            public void onCrcError() {
                Handler handler = AudioKeyAudio.MAIN;
                final Cb cb = this.val$cb;
                Objects.requireNonNull(cb);
                handler.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Listener$1$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        cb.onCrcError();
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$start$1(final Cb cb) {
            AudioRecord audioRecord;
            short[] sArr = new short[1024];
            long j = 0;
            while (!this.stopped && (audioRecord = this.recorder) != null) {
                try {
                    int i = audioRecord.read(sArr, 0, 1024);
                    if (i > 0) {
                        this.decoder.feed(sArr, 0, i);
                        long jCurrentTimeMillis = System.currentTimeMillis();
                        if (jCurrentTimeMillis - j >= 100) {
                            final double dLevel = this.decoder.level();
                            AudioKeyAudio.MAIN.post(new Runnable() { // from class: app.control.launcher.AudioKeyAudio$Listener$$ExternalSyntheticLambda1
                                @Override // java.lang.Runnable
                                public final void run() {
                                    cb.onLevel(dLevel);
                                }
                            });
                            j = jCurrentTimeMillis;
                        }
                    } else if (i == -3 || i == -2) {
                        return;
                    }
                } catch (Exception e) {
                    return;
                }
            }
        }

        public void stop() {
            this.stopped = true;
            if (this.reader != null) {
                this.reader.interrupt();
                this.reader = null;
            }
            release();
        }

        private void release() {
            AudioRecord audioRecord = this.recorder;
            this.recorder = null;
            if (audioRecord != null) {
                try {
                    audioRecord.stop();
                } catch (Exception e) {
                }
                try {
                    audioRecord.release();
                } catch (Exception e2) {
                }
            }
        }
    }
}
