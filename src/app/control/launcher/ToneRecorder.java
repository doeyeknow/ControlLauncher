/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCrypto;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.view.Surface;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.compress.harmony.pack200.PackingOptions;
import org.apache.commons.lang3.CharEncoding;

public final class ToneRecorder {
    public static final int MAX_SECONDS = 30;
    private static final int RATE = 22050;

    private ToneRecorder() {
    }

    public static final class Session {
        private volatile float level;
        private AudioRecord mic;
        private volatile boolean recording;
        private Thread thread;
        private int totalSamples;
        private final long startedAt = System.currentTimeMillis();
        private final List<short[]> chunks = new ArrayList();

        public float level() {
            return this.level;
        }

        public int elapsedSeconds() {
            return (int) ((System.currentTimeMillis() - this.startedAt) / 1000);
        }

        public boolean isRecording() {
            return this.recording;
        }

        public short[] stopCapture() {
            this.recording = false;
            try {
                if (this.mic != null) {
                    this.mic.stop();
                }
            } catch (Throwable th) {
            }
            try {
                if (this.thread != null) {
                    this.thread.join(1500L);
                }
            } catch (Throwable th2) {
            }
            try {
                if (this.mic != null) {
                    this.mic.release();
                }
            } catch (Throwable th3) {
            }
            this.mic = null;
            if (this.totalSamples < 11025) {
                return null;
            }
            short[] sArr = new short[this.totalSamples];
            synchronized (this.chunks) {
                int length = 0;
                for (short[] sArr2 : this.chunks) {
                    System.arraycopy(sArr2, 0, sArr, length, sArr2.length);
                    length += sArr2.length;
                }
            }
            return ToneRecorder.trimSilence(sArr);
        }

        public void cancel() {
            this.recording = false;
            try {
                if (this.mic != null) {
                    this.mic.stop();
                }
            } catch (Throwable th) {
            }
            try {
                if (this.mic != null) {
                    this.mic.release();
                }
            } catch (Throwable th2) {
            }
            this.mic = null;
        }
    }

    public static Session start(Context context) {
        try {
            int minBufferSize = AudioRecord.getMinBufferSize(RATE, 16, 2);
            if (minBufferSize <= 0) {
                return null;
            }
            AudioRecord audioRecord = new AudioRecord(1, RATE, 16, 2, Math.max(minBufferSize, RATE));
            if (audioRecord.getState() != 1) {
                audioRecord.release();
                return null;
            }
            final Session session = new Session();
            session.mic = audioRecord;
            session.recording = true;
            audioRecord.startRecording();
            session.thread = new Thread(new Runnable() { // from class: app.control.launcher.ToneRecorder$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ToneRecorder.captureLoop(session);
                }
            }, "tone-recorder");
            session.thread.start();
            return session;
        } catch (Throwable th) {
            OwnLog.log(context, "ToneRecorder", "start failed: " + String.valueOf(th));
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void captureLoop(Session session) {
        short[] sArr = new short[2205];
        while (true) {
            if (!session.recording || session.totalSamples >= 661500) {
                break;
            }
            try {
                int i = session.mic.read(sArr, 0, 2205);
                if (i > 0) {
                    short[] sArr2 = new short[i];
                    int i2 = 0;
                    for (int i3 = 0; i3 < i; i3++) {
                        sArr2[i3] = sArr[i3];
                        int iAbs = Math.abs((int) sArr[i3]);
                        if (iAbs > i2) {
                            i2 = iAbs;
                        }
                    }
                    synchronized (session.chunks) {
                        session.chunks.add(sArr2);
                    }
                    session.totalSamples += i;
                    session.level = Math.max(i2 / 32768.0f, session.level * 0.7f);
                }
            } catch (Throwable th) {
            }
        }
        session.recording = false;
        session.level = SkyCycle.ICE_SOLID_C;
    }

    static short[] trimSilence(short[] sArr) {
        int i = 0;
        for (short s : sArr) {
            int iAbs = Math.abs((int) s);
            if (iAbs > i) {
                i = iAbs;
            }
        }
        if (i < 300) {
            return null;
        }
        int iMax = Math.max(200, i / 50);
        int i2 = 0;
        while (i2 < sArr.length && Math.abs((int) sArr[i2]) < iMax) {
            i2++;
        }
        int length = sArr.length - 1;
        while (length > i2 && Math.abs((int) sArr[length]) < iMax) {
            length--;
        }
        int iMax2 = Math.max(0, i2 - 2646);
        int iMin = Math.min(sArr.length - 1, length + 2646) - iMax2;
        if (iMin < 5512) {
            return null;
        }
        int i3 = iMin + 1;
        short[] sArr2 = new short[i3];
        System.arraycopy(sArr, iMax2, sArr2, 0, i3);
        return sArr2;
    }

    public static double secondsOf(short[] sArr) {
        if (sArr == null) {
            return 0.0d;
        }
        return ((double) sArr.length) / 22050.0d;
    }

    public static File save(Context context, short[] sArr, File file) {
        if (sArr == null || sArr.length == 0) {
            return null;
        }
        try {
            if (encodeAac(sArr, file) && file.isFile() && file.length() > 512) {
                return file;
            }
        } catch (Throwable th) {
            OwnLog.log(context, "ToneRecorder", "AAC encode failed: " + String.valueOf(th));
        }
        try {
            String name = file.getName();
            int iLastIndexOf = name.lastIndexOf(46);
            File parentFile = file.getParentFile();
            if (iLastIndexOf > 0) {
                name = name.substring(0, iLastIndexOf);
            }
            File file2 = new File(parentFile, name + ".wav");
            writeWav(sArr, file2);
            if (!file2.isFile() || file2.length() <= 512) {
                return null;
            }
            return file2;
        } catch (Throwable th2) {
            OwnLog.log(context, "ToneRecorder", "WAV write failed: " + String.valueOf(th2));
            return null;
        }
    }

    private static boolean encodeAac(short[] sArr, File file) throws Exception {
        // M2: jadx duplicated the finally cleanup into the success and inner-catch
        // roads and left an outer catch that swallowed failures with no return.
        // Restored one try/finally: codec/muxer always stopped+released, failures
        // propagate to save() which falls back to WAV.
        long j;
        int i;
        int iDequeueInputBuffer;
        int i2;
        MediaFormat mediaFormatCreateAudioFormat = MediaFormat.createAudioFormat("audio/mp4a-latm", RATE, 1);
        mediaFormatCreateAudioFormat.setInteger("aac-profile", 2);
        mediaFormatCreateAudioFormat.setInteger("bitrate", AudioModem.SAMPLE_RATE);
        mediaFormatCreateAudioFormat.setInteger("max-input-size", 44100);
        MediaCodec mediaCodecCreateEncoderByType = MediaCodec.createEncoderByType("audio/mp4a-latm");
        MediaMuxer mediaMuxer = null;
        try {
            mediaCodecCreateEncoderByType.configure(mediaFormatCreateAudioFormat, (Surface) null, (MediaCrypto) null, 1);
            mediaCodecCreateEncoderByType.start();
            int i3 = 0;
            mediaMuxer = new MediaMuxer(file.getAbsolutePath(), 0);
            MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
            int i4 = -1;
            int i5 = 0;
            int i6 = 0;
            boolean z = false;
            boolean z2 = false;
            for (long jCurrentTimeMillis = System.currentTimeMillis() + 20000; !z && System.currentTimeMillis() < jCurrentTimeMillis; jCurrentTimeMillis = jCurrentTimeMillis) {
                if (i5 != 0 || (iDequeueInputBuffer = mediaCodecCreateEncoderByType.dequeueInputBuffer(SoundExchange.ACK_WINDOW_MS)) < 0) {
                    j = 10000;
                } else {
                    ByteBuffer inputBuffer = mediaCodecCreateEncoderByType.getInputBuffer(iDequeueInputBuffer);
                    int iMin = Math.min(inputBuffer.capacity() / 2, sArr.length - i6);
                    ByteBuffer byteBufferOrder = inputBuffer.order(ByteOrder.LITTLE_ENDIAN);
                    for (int i7 = i3; i7 < iMin; i7++) {
                        byteBufferOrder.putShort(sArr[i6 + i7]);
                    }
                    long j2 = (((long) i6) * PackingOptions.SEGMENT_LIMIT) / 22050;
                    int i8 = i6 + iMin;
                    int i9 = i8 >= sArr.length ? 1 : i3;
                    int i10 = iMin * 2;
                    if (i9 != 0) {
                        i2 = 4;
                    } else {
                        i2 = i3;
                    }
                    j = SoundExchange.ACK_WINDOW_MS;
                    mediaCodecCreateEncoderByType.queueInputBuffer(iDequeueInputBuffer, 0, i10, j2, i2);
                    i6 = i8;
                    i5 = i9;
                }
                int iDequeueOutputBuffer = mediaCodecCreateEncoderByType.dequeueOutputBuffer(bufferInfo, j);
                if (iDequeueOutputBuffer == -2) {
                    int iAddTrack = mediaMuxer.addTrack(mediaCodecCreateEncoderByType.getOutputFormat());
                    mediaMuxer.start();
                    i4 = iAddTrack;
                    i = 0;
                    z2 = true;
                } else if (iDequeueOutputBuffer < 0) {
                    i = 0;
                } else {
                    ByteBuffer outputBuffer = mediaCodecCreateEncoderByType.getOutputBuffer(iDequeueOutputBuffer);
                    if (bufferInfo.size > 0 && z2) {
                        mediaMuxer.writeSampleData(i4, outputBuffer, bufferInfo);
                    }
                    i = 0;
                    mediaCodecCreateEncoderByType.releaseOutputBuffer(iDequeueOutputBuffer, false);
                    if ((bufferInfo.flags & 4) != 0) {
                        z = true;
                    }
                }
                i3 = i;
            }
            return z && z2;
        } finally {
            try {
                mediaCodecCreateEncoderByType.stop();
            } catch (Throwable th) {
            }
            mediaCodecCreateEncoderByType.release();
            if (mediaMuxer != null) {
                try {
                    mediaMuxer.stop();
                } catch (Throwable th2) {
                }
                mediaMuxer.release();
            }
        }
    }


    private static void writeWav(short[] sArr, File file) throws Exception {
        int length = sArr.length * 2;
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            ByteBuffer byteBufferOrder = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
            byteBufferOrder.put("RIFF".getBytes(CharEncoding.US_ASCII));
            byteBufferOrder.putInt(length + 36);
            byteBufferOrder.put("WAVE".getBytes(CharEncoding.US_ASCII));
            byteBufferOrder.put("fmt ".getBytes(CharEncoding.US_ASCII));
            byteBufferOrder.putInt(16);
            byteBufferOrder.putShort((short) 1);
            byteBufferOrder.putShort((short) 1);
            byteBufferOrder.putInt(RATE);
            byteBufferOrder.putInt(44100);
            byteBufferOrder.putShort((short) 2);
            byteBufferOrder.putShort((short) 16);
            byteBufferOrder.put("data".getBytes(CharEncoding.US_ASCII));
            byteBufferOrder.putInt(length);
            fileOutputStream.write(byteBufferOrder.array());
            ByteBuffer byteBufferOrder2 = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN);
            for (short s : sArr) {
                byteBufferOrder2.putShort(s);
            }
            fileOutputStream.write(byteBufferOrder2.array());
            fileOutputStream.close();
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }
}
