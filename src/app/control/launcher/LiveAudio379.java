package app.control.launcher;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import java.util.ArrayDeque;

/**
 * 3.379 walkie live-audio jitter player (Tim: "The audio
 * is choppy", channel 17).
 *
 * Root causes fixed here, shared by the tuned/ring road
 * (WalkiePage) and the subscribed/background road
 * (PrivateWalkie271):
 *  - Playback started on the first 250ms chunk with a
 *    ~100ms AudioTrack buffer, while relay chunks arrive
 *    every 250ms of audio plus poll/HTTP latency, so the
 *    track starved between almost every chunk.
 *  - The queue dropped the OLDEST chunk once 8 were
 *    queued, deleting words under burst arrival.
 *  - stop() ran as soon as the queue emptied, cutting
 *    audio still sitting in the track buffer.
 *
 * This player prebuffers ~480ms before starting, uses a
 * 2s track buffer, conceals short underruns with a
 * decayed repeat of the last frame instead of a hard
 * gap/click, caps queued audio at ~4s (dropping oldest
 * only past that), and drains by playback head before
 * stopping. Marker walkie-jitter-3.379.
 */
public final class LiveAudio379 {
    private static final int SAMPLE_RATE = 16000;
    private static final int BYTES_PER_MS = 32; // 16kHz mono PCM16
    private static final int PREBUFFER_BYTES = 320 * BYTES_PER_MS; // 3.380: 480->320ms, Opus 80ms chunks arrive steadier
    private static final int PREBUFFER_MAX_WAIT_MS = 450;
    private static final int MAX_QUEUED_BYTES = 4000 * BYTES_PER_MS;
    private static final int FRAME_BYTES = 20 * BYTES_PER_MS;
    private static final int MAX_CONCEAL_FRAMES = 25; // 500ms
    private static final long IDLE_RELEASE_MS = 3000L;

    private static final Object LOCK = new Object();
    private static final ArrayDeque<byte[]> QUEUE = new ArrayDeque<>();
    private static AudioTrack track;
    private static Thread writer;
    private static Context appCtx;
    private static int queuedBytes;
    private static boolean playing;
    private static boolean endSignalled;
    private static long firstChunkAtMs;
    private static long lastEnqueueAtMs;
    private static long writtenFrames;
    private static long headBase;
    private static byte[] lastFrame;
    private static int underruns;
    private static int droppedChunks;
    private static boolean breadcrumbSent;
    private static boolean begun;
    // 3.383 glitch audit: prebuffer adapts to
    // observed underruns (320ms base, +160ms per
    // starved spurt up to 800ms, decays back on
    // clean spurts) instead of starving at the
    // same point every spurt on a slow link.
    private static int prebufferMs383 = 240;
    // 3.383: volume-down mutes THIS transmission
    // only; cleared when the next spurt begins.
    // Playback-only: chunks still assemble and
    // save to channel history.
    private static boolean muteCurrent383;
    private static int underrunsAtSpurtStart383;

    private LiveAudio379() {
    }

    /** A live spurt is arriving; hold focus/wakelock. */
    public static void begin(Context ctx) {
        if (ctx == null) {
            return;
        }
        boolean first;
        synchronized (LOCK) {
            appCtx = ctx.getApplicationContext();
            if (endSignalled
                    || (!playing && queuedBytes == 0)) {
                // New spurt: last transmission's
                // mute is over (3.385: also when
                // the previous road never signalled
                // end, so mute cannot latch).
                muteCurrent383 = false;
            }
            endSignalled = false;
            if (firstChunkAtMs == 0L) {
                firstChunkAtMs = System.currentTimeMillis();
            }
            first = !begun;
            begun = true;
        }
        if (first) {
            VoicePlayer.raiseToMax(ctx);
            VoicePlayer.holdLive(ctx);
        }
        ensureWriter();
    }

    /** Queue decoded PCM16 mono 16kHz audio. */
    public static void enqueue(Context ctx, byte[] pcm) {
        enqueue(ctx, pcm, 0);
    }

    /** 3.383: channel-tagged for the waveform. */
    public static void enqueue(Context ctx, byte[] pcm,
            int slot) {
        WalkieWave383.feed(ctx, slot, pcm);
        if (pcm == null || pcm.length == 0) {
            return;
        }
        begin(ctx);
        synchronized (LOCK) {
            endSignalled = false;
            if (firstChunkAtMs == 0L) {
                firstChunkAtMs = System.currentTimeMillis();
            }
            lastEnqueueAtMs = System.currentTimeMillis();
            QUEUE.add(pcm);
            queuedBytes += pcm.length;
            while (queuedBytes > MAX_QUEUED_BYTES && QUEUE.size() > 1) {
                byte[] dropped = QUEUE.poll();
                if (dropped == null) {
                    break;
                }
                queuedBytes -= dropped.length;
                droppedChunks++;
            }
            LOCK.notifyAll();
        }
    }

    /** Spurt finished: play out everything queued, then idle. */
    public static void endOfSpurt() {
        synchronized (LOCK) {
            endSignalled = true;
            LOCK.notifyAll();
        }
    }

    /** Mute the playing transmission only. */
    public static boolean muteCurrentSpurt(
            Context ctx) {
        try {
            if (ctx != null && !Modules.isEnabled(
                    ctx, Modules.WALKIE_MUTE_CURRENT)) {
                return false;
            }
        } catch (Throwable ignored) {
        }
        synchronized (LOCK) {
            if (!playing && queuedBytes == 0) {
                return false;
            }
            muteCurrent383 = true;
            return true;
        }
    }

    public static boolean mutedCurrent() {
        synchronized (LOCK) {
            return muteCurrent383;
        }
    }

    /** True while live audio is buffered or playing. */
    public static boolean active() {
        synchronized (LOCK) {
            return playing || queuedBytes > 0;
        }
    }

    public static String diagnostics() {
        synchronized (LOCK) {
            return "walkie-jitter-3.379 queuedMs="
                    + (queuedBytes / BYTES_PER_MS)
                    + " underruns=" + underruns
                    + " dropped=" + droppedChunks
                    + " playing=" + playing
                    + " prebufferMs=" + prebufferMs383;
        }
    }

    private static void ensureWriter() {
        synchronized (LOCK) {
            if (writer != null && writer.isAlive()) {
                return;
            }
            writer = new Thread(new Runnable() {
                @Override
                public void run() {
                    writerLoop();
                }
            }, "walkie-jitter-379");
            writer.setDaemon(true);
            writer.start();
        }
    }

    private static AudioTrack ensureTrackLocked() {
        if (track != null
                && track.getState() == AudioTrack.STATE_INITIALIZED) {
            return track;
        }
        int min = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT);
        int buf = Math.max(min, 2000 * BYTES_PER_MS);
        track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(
                                AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setBufferSizeInBytes(buf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build();
        writtenFrames = 0L;
        return track;
    }

    private static void writerLoop() {
        // 3.383 background-pause audit: audio
        // writer at audio priority so Doze/app
        // standby CPU throttling and foreground
        // work cannot starve playback.
        try {
            android.os.Process.setThreadPriority(
                    android.os.Process
                            .THREAD_PRIORITY_AUDIO);
        } catch (Throwable ignored) {
        }
        int concealRun = 0;
        while (true) {
            byte[] chunk = null;
            boolean startNow = false;
            boolean conceal = false;
            boolean idleRelease = false;
            synchronized (LOCK) {
                long now = System.currentTimeMillis();
                if (!playing) {
                    boolean enough = queuedBytes
                            >= prebufferMs383
                                    * BYTES_PER_MS;
                    boolean waited = firstChunkAtMs != 0L
                            && now - firstChunkAtMs
                                    >= PREBUFFER_MAX_WAIT_MS;
                    if (queuedBytes > 0
                            && (enough || waited || endSignalled)) {
                        startNow = true;
                    } else if (queuedBytes == 0 && endSignalled
                            && track == null) {
                        // Nothing ever arrived; stay parked.
                        endSignalled = false;
                        firstChunkAtMs = 0L;
                    }
                }
                if (playing || startNow) {
                    chunk = QUEUE.poll();
                    if (chunk != null) {
                        queuedBytes -= chunk.length;
                        concealRun = 0;
                    } else if (!endSignalled) {
                        conceal = true;
                    }
                }
                if (chunk == null && !conceal && !startNow) {
                    // Drain check: end signalled and queue
                    // empty -- pause only once the playback
                    // head has played what was written (old
                    // code stop()ed here and cut the tail).
                    if (playing && endSignalled && track != null) {
                        long head = 0L;
                        try {
                            head = track.getPlaybackHeadPosition();
                        } catch (Throwable ignored) {
                        }
                        if (head - headBase >= writtenFrames
                                - SAMPLE_RATE / 20) {
                            playing = false;
                            firstChunkAtMs = 0L;
                            // 3.383: learn from this
                            // spurt's underruns.
                            if (underruns
                                    > underrunsAtSpurtStart383) {
                                prebufferMs383 = Math.min(
                                        800,
                                        prebufferMs383
                                                + 160);
                            } else if (prebufferMs383
                                    > 240) {
                                prebufferMs383 = Math.max(
                                        240,
                                        prebufferMs383
                                                - 80);
                            }
                            underrunsAtSpurtStart383 =
                                    underruns;
                            muteCurrent383 = false;
                            try {
                                track.pause();
                                track.flush();
                            } catch (Throwable ignored) {
                            }
                            writtenFrames = 0L;
                        }
                    }
                    // Idle: release track + live hold after a
                    // quiet spell so the next spurt restarts
                    // clean but back-to-back spurts don't click.
                    if (track != null && endSignalled
                            && now - lastEnqueueAtMs
                                    >= IDLE_RELEASE_MS) {
                        idleRelease = true;
                    } else {
                        try {
                            LOCK.wait(100L);
                        } catch (InterruptedException ignored) {
                        }
                        continue;
                    }
                }
            }
            if (idleRelease) {
                releaseTrack();
                continue;
            }
            AudioTrack t;
            synchronized (LOCK) {
                t = ensureTrackLocked();
                if (startNow && !playing) {
                    playing = true;
                    writtenFrames = 0L;
                    try {
                        headBase = t.getPlaybackHeadPosition();
                    } catch (Throwable ignored) {
                        headBase = 0L;
                    }
                    try {
                        t.play();
                    } catch (Throwable ignored) {
                    }
                    breadcrumb();
                }
            }
            if (t == null) {
                continue;
            }
            if (chunk != null) {
                if (mutedCurrent()) {
                    writeAll(t,
                            new byte[chunk.length]);
                } else {
                    writeAll(t, chunk);
                }
                rememberFrame(chunk);
            } else if (conceal) {
                // Only conceal when the track is about to
                // starve; writing silence far ahead into
                // the 2s buffer would bury real audio
                // behind it when it arrives.
                long aheadFrames;
                synchronized (LOCK) {
                    long head = 0L;
                    try {
                        head = t.getPlaybackHeadPosition();
                    } catch (Throwable ignored) {
                    }
                    aheadFrames = writtenFrames - (head - headBase);
                }
                if (aheadFrames < SAMPLE_RATE * 3L / 10L) {
                    concealRun++;
                    synchronized (LOCK) {
                        underruns++;
                    }
                    writeAll(t, concealFrame(concealRun));
                }
                try {
                    Thread.sleep(15L);
                } catch (InterruptedException ignored) {
                }
            }
        }
    }

    private static void writeAll(AudioTrack t, byte[] pcm) {
        int off = 0;
        while (off < pcm.length) {
            int n;
            try {
                n = t.write(pcm, off, pcm.length - off);
            } catch (Throwable e) {
                return;
            }
            if (n <= 0) {
                try {
                    Thread.sleep(10L);
                } catch (InterruptedException ignored) {
                }
                continue;
            }
            off += n;
            synchronized (LOCK) {
                writtenFrames += n / 2;
            }
        }
    }

    private static void rememberFrame(byte[] chunk) {
        if (chunk.length < FRAME_BYTES) {
            return;
        }
        byte[] frame = new byte[FRAME_BYTES];
        System.arraycopy(chunk, chunk.length - FRAME_BYTES,
                frame, 0, FRAME_BYTES);
        synchronized (LOCK) {
            lastFrame = frame;
        }
    }

    /** Decayed repeat of the last 20ms; silence past 500ms. */
    private static byte[] concealFrame(int run) {
        byte[] frame = new byte[FRAME_BYTES];
        byte[] last;
        synchronized (LOCK) {
            last = lastFrame;
        }
        if (last == null || run > MAX_CONCEAL_FRAMES) {
            return frame;
        }
        double gain = Math.pow(0.82, run);
        for (int i = 0; i + 1 < FRAME_BYTES; i += 2) {
            int s = (short) ((last[i] & 0xff) | (last[i + 1] << 8));
            int v = (int) (s * gain);
            frame[i] = (byte) (v & 0xff);
            frame[i + 1] = (byte) ((v >> 8) & 0xff);
        }
        return frame;
    }

    private static void releaseTrack() {
        Context ctx;
        synchronized (LOCK) {
            if (track != null) {
                try {
                    track.stop();
                    track.release();
                } catch (Throwable ignored) {
                }
                track = null;
            }
            playing = false;
            endSignalled = false;
            muteCurrent383 = false;
            begun = false;
            firstChunkAtMs = 0L;
            writtenFrames = 0L;
            ctx = appCtx;
        }
        if (ctx != null) {
            VoicePlayer.releaseLive(ctx);
        }
    }

    private static void breadcrumb() {
        Context ctx;
        String line;
        synchronized (LOCK) {
            if (breadcrumbSent) {
                return;
            }
            breadcrumbSent = true;
            ctx = appCtx;
            line = diagnostics();
        }
        if (ctx != null) {
            try {
                OwnLog.log(ctx, "walkie", line);
            } catch (Throwable ignored) {
            }
        }
    }
}
