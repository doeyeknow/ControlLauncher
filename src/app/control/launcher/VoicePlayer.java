/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.PowerManager;

public final class VoicePlayer {
    private static final Object LOCK = new Object();
    public static final int SAMPLE_RATE = 16000;
    private static AudioFocusRequest liveFocus;
    private static PowerManager.WakeLock liveLock;

    private VoicePlayer() {
    }

    private static AudioAttributes speechAttributes() {
        return new AudioAttributes.Builder().setUsage(1).setContentType(1).build();
    }

    public static void raiseToMax(Context context) {
        try {
            AudioManager audioManager = (AudioManager) context.getSystemService("audio");
            if (audioManager == null) {
                return;
            }
            audioManager.setStreamVolume(3, audioManager.getStreamMaxVolume(3), 0);
        } catch (Exception e) {
        }
    }

    private static PowerManager.WakeLock acquireWakeLock(Context context, String str, long j) {
        try {
            PowerManager powerManager = (PowerManager) context.getSystemService("power");
            if (powerManager == null) {
                return null;
            }
            PowerManager.WakeLock wakeLockNewWakeLock = powerManager.newWakeLock(1, str);
            wakeLockNewWakeLock.setReferenceCounted(false);
            wakeLockNewWakeLock.acquire(Math.max(1000L, j));
            return wakeLockNewWakeLock;
        } catch (Exception e) {
            return null;
        }
    }

    private static void releaseWakeLock(PowerManager.WakeLock wakeLock) {
        if (wakeLock != null) {
            try {
                if (wakeLock.isHeld()) {
                    wakeLock.release();
                }
            } catch (Exception e) {
            }
        }
    }

    private static AudioFocusRequest requestFocus(Context context) {
        try {
            AudioManager audioManager = (AudioManager) context.getSystemService("audio");
            if (audioManager == null) {
                return null;
            }
            AudioFocusRequest audioFocusRequestBuild = new AudioFocusRequest.Builder(2).setAudioAttributes(speechAttributes()).setOnAudioFocusChangeListener(new AudioManager.OnAudioFocusChangeListener() { // from class: app.control.launcher.VoicePlayer$$ExternalSyntheticLambda0
                @Override // android.media.AudioManager.OnAudioFocusChangeListener
                public final void onAudioFocusChange(int i) {
                    VoicePlayer.lambda$requestFocus$0(i);
                }
            }).build();
            audioManager.requestAudioFocus(audioFocusRequestBuild);
            return audioFocusRequestBuild;
        } catch (Exception e) {
            return null;
        }
    }

    static /* synthetic */ void lambda$requestFocus$0(int i) {
    }

    private static void abandonFocus(Context context, AudioFocusRequest audioFocusRequest) {
        if (audioFocusRequest == null) {
            return;
        }
        try {
            AudioManager audioManager = (AudioManager) context.getSystemService("audio");
            if (audioManager != null) {
                audioManager.abandonAudioFocusRequest(audioFocusRequest);
            }
        } catch (Exception e) {
        }
    }

    public static void holdLive(Context context) {
        synchronized (LOCK) {
            if (liveLock == null) {
                liveLock = acquireWakeLock(context, "control:walkie-live", 600000L);
            }
            if (liveFocus == null) {
                liveFocus = requestFocus(context);
            }
        }
    }

    public static void releaseLive(Context context) {
        synchronized (LOCK) {
            releaseWakeLock(liveLock);
            liveLock = null;
            abandonFocus(context, liveFocus);
            liveFocus = null;
        }
    }

    public static void playAdpcmMax(Context context, final byte[] bArr, int i, final Runnable runnable) {
        if (bArr == null || bArr.length == 0) {
            return;
        }
        raiseToMax(context);
        if (i <= 0) {
            i = bArr.length * 2;
        }
        final int i2 = i;
        final Context applicationContext = context.getApplicationContext();
        final PowerManager.WakeLock wakeLockAcquireWakeLock = acquireWakeLock(applicationContext, "control:voice-autoplay", ((((long) i2) * 1000) / 16000) + NotifyPolicy.TALKING_REFRESH_MS);
        final AudioFocusRequest audioFocusRequestRequestFocus = requestFocus(applicationContext);
        new Thread(new Runnable() { // from class: app.control.launcher.VoicePlayer$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                VoicePlayer.lambda$playAdpcmMax$1(bArr, i2, runnable, applicationContext, audioFocusRequestRequestFocus, wakeLockAcquireWakeLock);
            }
        }, "voice-autoplay").start();
    }

    static /* synthetic */ void lambda$playAdpcmMax$1(byte[] bArr, int i, Runnable runnable, Context context, AudioFocusRequest audioFocusRequest, PowerManager.WakeLock wakeLock) {
        AudioTrack audioTrackBuild = null;
        try {
            short[] sArrDecodeBurst = Adpcm.decodeBurst(bArr, i);
            int length = sArrDecodeBurst.length * 2;
            byte[] bArr2 = new byte[length];
            for (int i2 = 0; i2 < sArrDecodeBurst.length; i2++) {
                int i3 = i2 * 2;
                bArr2[i3] = (byte) (sArrDecodeBurst[i2] & 255);
                bArr2[i3 + 1] = (byte) ((sArrDecodeBurst[i2] >> 8) & 255);
            }
            audioTrackBuild = new AudioTrack.Builder().setAudioAttributes(speechAttributes()).setAudioFormat(new AudioFormat.Builder().setEncoding(2).setSampleRate(SAMPLE_RATE).setChannelMask(4).build()).setBufferSizeInBytes(Math.max(AudioTrack.getMinBufferSize(SAMPLE_RATE, 4, 2), SAMPLE_RATE)).setTransferMode(1).build();
            if (audioTrackBuild.getState() != 1) {
                if (audioTrackBuild != null) {
                    try {
                        audioTrackBuild.stop();
                    } catch (Exception e) {
                    }
                    try {
                        audioTrackBuild.release();
                    } catch (Exception e2) {
                    }
                }
                abandonFocus(context, audioFocusRequest);
                releaseWakeLock(wakeLock);
                return;
            }
            audioTrackBuild.play();
            audioTrackBuild.write(bArr2, 0, length);
            Thread.sleep((((long) (length / 32000)) * 1000) + 250);
            if (runnable != null) {
                runnable.run();
            }
            if (audioTrackBuild != null) {
                try {
                    audioTrackBuild.stop();
                } catch (Exception e3) {
                }
                try {
                    audioTrackBuild.release();
                } catch (Exception e4) {
                }
            }
        } catch (Exception e5) {
            if (audioTrackBuild != null) {
                try {
                    audioTrackBuild.stop();
                } catch (Exception e6) {
                }
                try {
                    audioTrackBuild.release();
                } catch (Exception e7) {
                }
            }
        } catch (Throwable th) {
            if (audioTrackBuild != null) {
                try {
                    audioTrackBuild.stop();
                } catch (Exception e8) {
                }
                try {
                    audioTrackBuild.release();
                } catch (Exception e9) {
                }
            }
            abandonFocus(context, audioFocusRequest);
            releaseWakeLock(wakeLock);
            throw th;
        }
        abandonFocus(context, audioFocusRequest);
        releaseWakeLock(wakeLock);
    }
}
