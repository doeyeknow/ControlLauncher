/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;
import org.webrtc.AudioTrack;
import org.webrtc.DataChannel;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.RtpTransceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.audio.JavaAudioDeviceModule;

public final class DemoCall {
    private static DemoCall active;
    private static volatile long lastSweepAt;
    private JavaAudioDeviceModule adm;
    private final boolean answerer;

    /* JADX INFO: renamed from: app, reason: collision with root package name */
    private final Context f9app;
    private AudioTrack audioTrack;
    private String callId;
    private final StatusCb cb;
    private volatile boolean connected;
    private volatile long connectedAt;
    private long cursor;
    private RelayCore demoCore;
    private String demoNumber;
    private final String expectedCallId;
    private PeerConnectionFactory factory;
    private volatile boolean finished;
    private volatile boolean messageDone;
    private volatile long messageDoneAt;
    private volatile boolean offerSent;
    private String ownPub;
    private PeerConnection pc;
    private float[] pcm;
    private double pcmPos;
    private int pcmRate;
    private String peerPub;
    private final List<IceCandidate> pendingIce;
    private volatile boolean remoteDescriptionSet;
    private volatile boolean remoteEnded;
    private volatile boolean speaking;
    private final long startedAt;
    private TextToSpeech tts;
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface StatusCb {
        void onStatus(String str);
    }

    private DemoCall(Context context, StatusCb statusCb) {
        this(context, statusCb, false, "");
    }

    private DemoCall(Context context, StatusCb statusCb, boolean z, String str) {
        this.callId = "demo-" + String.valueOf(UUID.randomUUID());
        this.peerPub = "";
        this.startedAt = System.currentTimeMillis();
        this.demoNumber = "";
        this.ownPub = "";
        this.pcm = new float[0];
        this.pcmRate = 22050;
        this.pendingIce = new ArrayList();
        this.f9app = context.getApplicationContext();
        this.cb = statusCb;
        this.answerer = z;
        this.expectedCallId = str == null ? "" : str;
        if (!this.expectedCallId.isEmpty()) {
            this.callId = this.expectedCallId;
        }
    }

    public static synchronized boolean isActive() {
        return (active == null || active.finished) ? false : true;
    }

    public static String demoPub(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_DEMO_CALL_SEED, "");
            if (string.isEmpty()) {
                return "";
            }
            return new RelayCore(RelayKeys.b64StdDecode(string)).pubB64;
        } catch (Throwable th) {
            return "";
        }
    }

    public static String demoNumber(Context context) {
        try {
            return Prefs.get(context).getString(Prefs.KEY_DEMO_CALL_NUMBER, "");
        } catch (Throwable th) {
            return "";
        }
    }

    public static void recordAttempt(Context context, String str) {
        try {
            Prefs.get(context).edit().putString(Prefs.KEY_DEMO_LAST_ATTEMPT, str + " at " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date())).apply();
        } catch (Throwable th) {
        }
        OwnLog.log(context, "DemoCall", str);
    }

    public static String lastAttemptLine(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_DEMO_LAST_ATTEMPT, "");
            if (string.isEmpty()) {
                return "Last demo attempt: none recorded yet.";
            }
            return "Last demo attempt: " + string + ".";
        } catch (Throwable th) {
            return "Last demo attempt: unknown.";
        }
    }

    public static String displayName(Context context, String str) {
        if (str != null && !str.isEmpty() && str.equals(demoPub(context))) {
            String strDemoNumber = demoNumber(context);
            return strDemoNumber.isEmpty() ? "Control Demo" : "Control Demo " + strDemoNumber;
        }
        return null;
    }

    public static void start(Context context, StatusCb statusCb) {
        synchronized (DemoCall.class) {
            if (active != null && !active.finished) {
                if (statusCb != null) {
                    statusCb.onStatus("Demo call already running…");
                }
                return;
            }
            final DemoCall demoCall = new DemoCall(context, statusCb);
            active = demoCall;
            ExecutorService executorService = POOL;
            Objects.requireNonNull(demoCall);
            executorService.execute(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    demoCall.run();
                }
            });
        }
    }

    public static boolean startAnswerer(Context context, String str, StatusCb statusCb) {
        synchronized (DemoCall.class) {
            if (active != null && !active.finished) {
                if (str != null && !str.isEmpty() && str.equals(active.callId)) {
                    return true;
                }
                recordAttempt(context, "Demo answerer not started — another demo call is already running");
                return false;
            }
            final DemoCall demoCall = new DemoCall(context, statusCb, true, str);
            active = demoCall;
            ExecutorService executorService = POOL;
            Objects.requireNonNull(demoCall);
            executorService.execute(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    demoCall.runAnswerer();
                }
            });
            return true;
        }
    }

    public static void sweepInbox(Context context) {
        try {
            if (isActive() || Prefs.get(context).getString(Prefs.KEY_DEMO_CALL_SEED, "").isEmpty()) {
                return;
            }
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (jCurrentTimeMillis - lastSweepAt < 120000) {
                return;
            }
            lastSweepAt = jCurrentTimeMillis;
            final Context applicationContext = context.getApplicationContext();
            POOL.execute(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    DemoCall.lambda$sweepInbox$0(applicationContext);
                }
            });
        } catch (Throwable th) {
        }
    }

    static /* synthetic */ void lambda$sweepInbox$0(Context context) {
        try {
            if (isActive()) {
                return;
            }
            boolean z = true;
            DemoCall demoCall = new DemoCall(context, null, true, "");
            demoCall.demoCore = demoCall.demoIdentity();
            long jMax = Prefs.get(context).getLong(Prefs.KEY_DEMO_CALL_SEQ, 0L);
            Iterator<RelayCore.Signal> it = demoCall.demoCore.inboxSignals(jMax).iterator();
            while (true) {
                if (!it.hasNext()) {
                    z = false;
                    break;
                }
                RelayCore.Signal next = it.next();
                if ("offer".equals(next.kind)) {
                    break;
                } else {
                    jMax = Math.max(jMax, next.seq);
                }
            }
            if (z) {
                startAnswerer(context, "", null);
            } else {
                Prefs.get(context).edit().putLong(Prefs.KEY_DEMO_CALL_SEQ, jMax).apply();
            }
        } catch (Throwable th) {
        }
    }

    public static void callDemoNumber(Context context, final StatusCb statusCb) {
        final Context applicationContext = context.getApplicationContext();
        POOL.execute(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                DemoCall.lambda$callDemoNumber$5(applicationContext, statusCb);
            }
        });
    }

    static /* synthetic */ void lambda$callDemoNumber$5(final Context context, final StatusCb statusCb) {
        try {
            DemoCall demoCall = new DemoCall(context, statusCb);
            demoCall.demoCore = demoCall.demoIdentity();
            demoCall.demoCore.register();
            String str = RelayJson.str(demoCall.demoCore.claimNumber(5), SubscriptionService.EXTRA_NUMBER);
            if (str != null && str.matches("[1-9][0-9]{4}([0-9]{2})?")) {
                Prefs.get(context).edit().putString(Prefs.KEY_DEMO_CALL_NUMBER, str).apply();
            } else {
                str = demoNumber(context);
            }
            if (str != null && !str.isEmpty()) {
                final String strCall = str; // M2: capture copy; str is reassigned above
                if (statusCb != null) {
                    MAIN.post(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda5
                        @Override // java.lang.Runnable
                        public final void run() {
                            statusCb.onStatus("Calling Control Demo " + strCall + " — it answers with the spoken message.");
                        }
                    });
                }
                MAIN.post(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda6
                    @Override // java.lang.Runnable
                    public final void run() {
                        CallManager.dialNumber(context, strCall, false);
                    }
                });
                return;
            }
            recordAttempt(context, "Couldn't claim a demo number — check the relay connection");
            if (statusCb != null) {
                MAIN.post(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        statusCb.onStatus("Couldn't claim a demo number — check the relay connection.");
                    }
                });
            }
        } catch (Throwable th) {
            if (statusCb != null) {
                MAIN.post(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda7
                    @Override // java.lang.Runnable
                    public final void run() {
                        statusCb.onStatus("Demo number setup failed: " + th.getMessage());
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void status(final String str) {
        recordAttempt(this.f9app, str);
        if (this.cb != null) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    DemoCall.this.lambda$status$6(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$status$6(String str) {
        this.cb.onStatus(str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void run() {
        String str;
        try {
            status("Preparing demo caller…");
            this.ownPub = Profile.relayPub(this.f9app);
            this.peerPub = this.ownPub;
            this.demoCore = demoIdentity();
            this.demoCore.register();
            this.demoNumber = RelayJson.str(this.demoCore.claimNumber(5), SubscriptionService.EXTRA_NUMBER);
            if (this.demoNumber != null && this.demoNumber.matches("[1-9][0-9]{4}([0-9]{2})?")) {
                Prefs.get(this.f9app).edit().putString(Prefs.KEY_DEMO_CALL_NUMBER, this.demoNumber).apply();
            } else {
                this.demoNumber = demoNumber(this.f9app);
            }
            this.cursor = Prefs.get(this.f9app).getLong(Prefs.KEY_DEMO_CALL_SEQ, 0L);
            Iterator<RelayCore.Signal> it = this.demoCore.inboxSignals(this.cursor).iterator();
            while (it.hasNext()) {
                this.cursor = Math.max(this.cursor, it.next().seq);
            }
            saveCursor();
            synthesizeAsync();
            setupPeer(this.demoCore.iceServers(), true);
            if (this.finished) {
                return;
            }
            if (this.demoNumber.isEmpty()) {
                str = "";
            } else {
                str = StringUtils.SPACE + this.demoNumber;
            }
            status("Calling you from Control Demo" + str + " — answer when it rings.");
            pollLoop();
        } catch (Throwable th) {
            status("Demo call failed: " + friendly(th));
            finish(false);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void runAnswerer() {
        try {
            status("Demo number answering…");
            this.demoCore = demoIdentity();
            this.demoCore.register();
            this.demoNumber = RelayJson.str(this.demoCore.claimNumber(5), SubscriptionService.EXTRA_NUMBER);
            if (this.demoNumber != null && this.demoNumber.matches("[1-9][0-9]{4}([0-9]{2})?")) {
                Prefs.get(this.f9app).edit().putString(Prefs.KEY_DEMO_CALL_NUMBER, this.demoNumber).apply();
            }
            this.cursor = Prefs.get(this.f9app).getLong(Prefs.KEY_DEMO_CALL_SEQ, 0L);
            if (!this.expectedCallId.isEmpty()) {
                this.cursor = Math.max(0L, this.cursor - 200);
            }
            synthesizeAsync();
            setupPeer(this.demoCore.iceServers(), false);
            if (this.finished) {
                return;
            }
            status("Demo answerer ready — waiting for the call.");
            pollLoop();
        } catch (Throwable th) {
            status("Demo answerer failed: " + friendly(th));
            finish(false);
        }
    }

    private RelayCore demoIdentity() {
        String string = Prefs.get(this.f9app).getString(Prefs.KEY_DEMO_CALL_SEED, "");
        byte[] bArrB64StdDecode = null;
        try {
            if (!string.isEmpty()) {
                bArrB64StdDecode = RelayKeys.b64StdDecode(string);
            }
        } catch (Throwable th) {
        }
        if (bArrB64StdDecode == null || bArrB64StdDecode.length != 32) {
            bArrB64StdDecode = RelayKeys.generate()[0];
            Prefs.get(this.f9app).edit().putString(Prefs.KEY_DEMO_CALL_SEED, RelayKeys.b64Std(bArrB64StdDecode)).putLong(Prefs.KEY_DEMO_CALL_SEQ, 0L).apply();
        }
        return new RelayCore(bArrB64StdDecode);
    }

    private void saveCursor() {
        Prefs.get(this.f9app).edit().putLong(Prefs.KEY_DEMO_CALL_SEQ, this.cursor).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public String friendly(Throwable th) {
        String strValueOf = th == null ? "" : String.valueOf(th.getMessage());
        return (strValueOf.isEmpty() || "null".equals(strValueOf)) ? th.getClass().getSimpleName() : strValueOf;
    }

    private void synthesizeAsync() {
        Thread thread = new Thread(new Runnable() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                DemoCall.this.synthesizeMessage();
            }
        }, "demo-tts");
        thread.setDaemon(true);
        thread.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void synthesizeMessage() {
        String strTrim;
        String strMyNumber = CallManager.myNumber(this.f9app);
        if (strMyNumber == null || strMyNumber.isEmpty()) {
            try {
                RelayClient.core(this.f9app).register();
                strMyNumber = RelayClient.core(this.f9app).claimNumber();
                if (NumberMigration389.isFiveDigit(strMyNumber)) {
                    NumberMigration389.applyClaimed(this.f9app, strMyNumber, null);
                } else {
                    strMyNumber = CallManager.myNumber(this.f9app);
                }
            } catch (Throwable th) {
            }
        }
        if (strMyNumber == null || strMyNumber.isEmpty()) {
            strTrim = "unknown";
        } else {
            strTrim = strMyNumber.replaceAll(".", "$0 ").trim();
        }
        final String str = "You have reached the Control Launcher's test calling account. This means you have successfully configured your device and have the number " + strTrim + ".";
        final File file = new File(this.f9app.getCacheDir(), "control-demo-call.wav");
        final Object obj = new Object();
        final boolean[] zArr = {false};
        final boolean[] zArr2 = {false};
        try {
            this.tts = new TextToSpeech(this.f9app, new TextToSpeech.OnInitListener() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda11
                @Override // android.speech.tts.TextToSpeech.OnInitListener
                public final void onInit(int i) {
                    DemoCall.this.lambda$synthesizeMessage$7(obj, zArr, zArr2, str, file, i);
                }
            });
            synchronized (obj) {
                long jCurrentTimeMillis = System.currentTimeMillis() + 15000;
                while (!zArr[0] && System.currentTimeMillis() < jCurrentTimeMillis) {
                    obj.wait(Math.max(1L, jCurrentTimeMillis - System.currentTimeMillis()));
                }
            }
            if (!zArr2[0] || !decodeWav(file)) {
                try {
                    if (this.tts != null) {
                        this.tts.shutdown();
                    }
                } catch (Throwable th2) {
                }
                this.tts = null;
                status("No speech engine found — demo will play tones instead.");
                makeTonePhrase();
                return;
            }
            try {
                if (this.tts != null) {
                    this.tts.shutdown();
                }
            } catch (Throwable th3) {
            }
            this.tts = null;
        } catch (Throwable th4) {
            try {
                if (this.tts != null) {
                    this.tts.shutdown();
                }
            } catch (Throwable th5) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$synthesizeMessage$7(final Object obj, final boolean[] zArr, final boolean[] zArr2, String str, File file, int i) {
        synchronized (obj) {
            if (i != 0) {
                zArr[0] = true;
                obj.notifyAll();
                return;
            }
            try {
                this.tts.setLanguage(Locale.US);
                this.tts.setOnUtteranceProgressListener(new UtteranceProgressListener() { // from class: app.control.launcher.DemoCall.1
                    @Override // android.speech.tts.UtteranceProgressListener
                    public void onStart(String str2) {
                    }

                    @Override // android.speech.tts.UtteranceProgressListener
                    public void onDone(String str2) {
                        synchronized (obj) {
                            zArr2[0] = true;
                            zArr[0] = true;
                            obj.notifyAll();
                        }
                    }

                    @Override // android.speech.tts.UtteranceProgressListener
                    public void onError(String str2) {
                        synchronized (obj) {
                            zArr[0] = true;
                            obj.notifyAll();
                        }
                    }
                });
                if (this.tts.synthesizeToFile(str, new Bundle(), file, "control-demo") != 0) {
                    zArr[0] = true;
                    obj.notifyAll();
                }
            } catch (Throwable th) {
                zArr[0] = true;
                obj.notifyAll();
            }
        }
    }

    private boolean decodeWav(File file) {
        int i;
        int iMin;
        try {
            FileInputStream fileInputStream = new FileInputStream(file);
            try {
                byte[] allBytes = fileInputStream.readAllBytes();
                if (allBytes.length < 44) {
                    fileInputStream.close();
                    return false;
                }
                int iU32le = 22050;
                int i2 = 12;
                int iU16le = 16;
                int iMax = 1;
                while (true) {
                    i = i2 + 8;
                    if (i > allBytes.length) {
                        i = -1;
                        iMin = 0;
                        break;
                    }
                    String str = new String(allBytes, i2, 4, StandardCharsets.US_ASCII);
                    long jU32le = u32le(allBytes, i2 + 4);
                    if (!"fmt ".equals(str) || i + 16 > allBytes.length) {
                        if ("data".equals(str)) {
                            iMin = (int) Math.min(jU32le, allBytes.length - i);
                            break;
                        }
                    } else {
                        iMax = Math.max(1, u16le(allBytes, i + 2));
                        iU32le = (int) u32le(allBytes, i + 4);
                        iU16le = u16le(allBytes, i + 14);
                    }
                    i2 = ((jU32le & 1) == 1 ? 1 : 0) + i + ((int) jU32le);
                }
                if (i >= 0 && iU16le == 16 && iU32le > 0) {
                    int i3 = iMin / (iMax * 2);
                    if (i3 <= 0) {
                        fileInputStream.close();
                        return false;
                    }
                    float[] fArr = new float[i3];
                    for (int i4 = 0; i4 < i3; i4++) {
                        int i5 = 0;
                        for (int i6 = 0; i6 < iMax; i6++) {
                            int i7 = (((i4 * iMax) + i6) * 2) + i;
                            i5 += (short) ((allBytes[i7 + 1] << 8) | (allBytes[i7] & 255));
                        }
                        fArr[i4] = (i5 / iMax) / 32768.0f;
                    }
                    this.pcm = fArr;
                    this.pcmRate = iU32le;
                    fileInputStream.close();
                    return true;
                }
                fileInputStream.close();
                return false;
            } catch (Throwable th) {
                try {
                    fileInputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Throwable th3) {
            return false;
        }
    }

    private static int u16le(byte[] bArr, int i) {
        return ((bArr[i + 1] & 255) << 8) | (bArr[i] & 255);
    }

    private static long u32le(byte[] bArr, int i) {
        return ((((long) bArr[i + 3]) & 255) << 24) | (((long) bArr[i]) & 255) | ((((long) bArr[i + 1]) & 255) << 8) | ((((long) bArr[i + 2]) & 255) << 16);
    }

    private void makeTonePhrase() {
        this.pcmRate = VoicePlayer.SAMPLE_RATE;
        double[] dArr = {660.0d, 880.0d, 660.0d, 990.0d};
        int i = this.pcmRate / 2;
        this.pcm = new float[i * 4];
        for (int i2 = 0; i2 < 4; i2++) {
            for (int i3 = 0; i3 < i; i3++) {
                this.pcm[(i2 * i) + i3] = (float) (Math.min(1.0d, ((double) Math.min(i3, i - i3)) / (((double) this.pcmRate) * 0.03d)) * 0.35d * Math.sin(((dArr[i2] * 6.283185307179586d) * ((double) i3)) / ((double) this.pcmRate)));
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public long onAudioBuffer(ByteBuffer byteBuffer, int i, int i2, int i3, int i4, long j) {
        float f;
        try {
            int iMin = Math.min(i4, byteBuffer.capacity());
            if (this.speaking && !this.messageDone && this.pcm.length != 0 && i == 2) {
                int iMax = Math.max(1, i2);
                int i5 = iMin / (iMax * 2);
                double dMax = ((double) this.pcmRate) / ((double) Math.max(1, i3));
                for (int i6 = 0; i6 < i5; i6++) {
                    if (this.pcmPos >= this.pcm.length - 1) {
                        if (!this.messageDone) {
                            this.messageDone = true;
                            this.messageDoneAt = System.currentTimeMillis();
                        }
                        f = SkyCycle.ICE_SOLID_C;
                    } else {
                        int i7 = (int) this.pcmPos;
                        double d = this.pcmPos - ((double) i7);
                        f = (float) ((((double) this.pcm[i7]) * (1.0d - d)) + (((double) this.pcm[i7 + 1]) * d));
                        this.pcmPos += dMax;
                    }
                    short sMax = (short) Math.max(-32768, Math.min(32767, Math.round(f * 32767.0f)));
                    for (int i8 = 0; i8 < iMax; i8++) {
                        int i9 = ((i6 * iMax) + i8) * 2;
                        byteBuffer.put(i9, (byte) (sMax & 255));
                        byteBuffer.put(i9 + 1, (byte) ((sMax >> 8) & 255));
                    }
                }
                return j;
            }
            for (int i10 = 0; i10 < iMin; i10++) {
                byteBuffer.put(i10, (byte) 0);
            }
            return j;
        } catch (Throwable th) {
            return j; // M2: jadx dropped the catch-road return; both success roads return j
        }
    }

    private void setupPeer(List<RelayCore.IceServer> list, boolean z) {
        PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(this.f9app).createInitializationOptions());
        this.adm = JavaAudioDeviceModule.builder(this.f9app).setAudioBufferCallback(new JavaAudioDeviceModule.AudioBufferCallback() { // from class: app.control.launcher.DemoCall$$ExternalSyntheticLambda10
            public final long onBuffer(ByteBuffer byteBuffer, int i, int i2, int i3, int i4, long j) {
                return DemoCall.this.onAudioBuffer(byteBuffer, i, i2, i3, i4, j);
            }
        }).createAudioDeviceModule();
        this.adm.setSpeakerMute(true);
        this.factory = PeerConnectionFactory.builder().setAudioDeviceModule(this.adm).createPeerConnectionFactory();
        ArrayList arrayList = new ArrayList();
        for (RelayCore.IceServer iceServer : list) {
            PeerConnection.IceServer.Builder builder = PeerConnection.IceServer.builder(iceServer.urls);
            if (!iceServer.username.isEmpty()) {
                builder.setUsername(iceServer.username).setPassword(iceServer.credential);
            }
            arrayList.add(builder.createIceServer());
        }
        if (arrayList.isEmpty()) {
            arrayList.add(PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer());
        }
        this.pc = this.factory.createPeerConnection(new PeerConnection.RTCConfiguration(arrayList), new AnonymousClass2());
        if (this.pc == null) {
            throw new IllegalStateException("couldn't start the call engine");
        }
        this.audioTrack = this.factory.createAudioTrack("demo-audio", this.factory.createAudioSource(new MediaConstraints()));
        this.pc.addTrack(this.audioTrack, Collections.singletonList("stream"));
        if (z) {
            this.pc.createOffer(new SdpObserver() { // from class: app.control.launcher.DemoCall.3
                public void onCreateSuccess(SessionDescription sessionDescription) {
                    DemoCall.this.pc.setLocalDescription(new SimpleSdp(), sessionDescription);
                    try {
                        JSONObject jSONObject = new JSONObject();
                        jSONObject.put("sdp", sessionDescription.description);
                        jSONObject.put("video", false);
                        jSONObject.put("demo", true);
                        jSONObject.put("demoNumber", DemoCall.this.demoNumber);
                        DemoCall.this.send("offer", jSONObject.toString());
                        DemoCall.this.offerSent = true;
                    } catch (Throwable th) {
                        DemoCall.this.status("Demo call failed to ring: " + DemoCall.this.friendly(th));
                        DemoCall.this.finish(false);
                    }
                }

                public void onCreateFailure(String str) {
                    DemoCall.this.status("Demo call failed to create its offer.");
                    DemoCall.this.finish(false);
                }

                public void onSetSuccess() {
                }

                public void onSetFailure(String str) {
                }
            }, new MediaConstraints());
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.DemoCall$2, reason: invalid class name */
    class AnonymousClass2 implements PeerConnection.Observer {
        AnonymousClass2() {
        }

        public void onIceCandidate(IceCandidate iceCandidate) {
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("candidate", iceCandidate.sdp);
                jSONObject.put("sdpMid", iceCandidate.sdpMid);
                jSONObject.put("sdpMLineIndex", iceCandidate.sdpMLineIndex);
                DemoCall.this.send("ice", jSONObject.toString());
            } catch (Throwable th) {
            }
        }

        public void onIceConnectionChange(PeerConnection.IceConnectionState iceConnectionState) {
            if (iceConnectionState == PeerConnection.IceConnectionState.CONNECTED || iceConnectionState == PeerConnection.IceConnectionState.COMPLETED) {
                if (!DemoCall.this.connected) {
                    DemoCall.this.connected = true;
                    DemoCall.this.connectedAt = System.currentTimeMillis();
                    DemoCall.this.status("Demo call connected — playing message.");
                    DemoCall.MAIN.postDelayed(new Runnable() { // from class: app.control.launcher.DemoCall$2$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            AnonymousClass2.this.lambda$onIceConnectionChange$0();
                        }
                    }, 800L);
                    return;
                }
                return;
            }
            if (iceConnectionState == PeerConnection.IceConnectionState.FAILED) {
                DemoCall.this.status("Demo call connection failed.");
                DemoCall.this.finish(true);
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onIceConnectionChange$0() {
            DemoCall.this.speaking = true;
        }

        public void onSignalingChange(PeerConnection.SignalingState signalingState) {
        }

        public void onIceConnectionReceivingChange(boolean z) {
        }

        public void onIceGatheringChange(PeerConnection.IceGatheringState iceGatheringState) {
        }

        public void onIceCandidatesRemoved(IceCandidate[] iceCandidateArr) {
        }

        public void onAddStream(MediaStream mediaStream) {
        }

        public void onRemoveStream(MediaStream mediaStream) {
        }

        public void onDataChannel(DataChannel dataChannel) {
        }

        public void onRenegotiationNeeded() {
        }

        public void onAddTrack(RtpReceiver rtpReceiver, MediaStream[] mediaStreamArr) {
        }

        public void onTrack(RtpTransceiver rtpTransceiver) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void send(String str, String str2) throws Exception {
        this.demoCore.postSignal(this.callId, this.peerPub, str, "p:" + str2);
    }

    private void pollLoop() {
        while (!this.finished) {
            long jCurrentTimeMillis = System.currentTimeMillis();
            if (this.answerer && !this.offerSent && !this.connected && jCurrentTimeMillis - this.startedAt > 30000) {
                status("Demo answerer saw no offer within 30s — the dialing side never sent one (check the dial path / relay)");
                finish(false);
                return;
            }
            if (!this.connected && jCurrentTimeMillis - this.startedAt > 75000) {
                status("Demo call timed out — no answer.");
                finish(true);
                return;
            }
            if (this.connected && jCurrentTimeMillis - this.connectedAt > 60000) {
                status("Demo call ended.");
                finish(true);
                return;
            }
            if (this.messageDone && jCurrentTimeMillis - this.messageDoneAt > WalkieMode.TEXT_MIN_RTT_MS) {
                status("Demo message finished — hanging up.");
                finish(true);
                return;
            }
            try {
                Iterator<RelayCore.Signal> it = this.demoCore.inboxSignals(this.cursor).iterator();
                while (it.hasNext()) {
                    RelayCore.Signal next = it.next();
                    this.cursor = Math.max(this.cursor, next.seq);
                    if ((this.answerer && "offer".equals(next.kind) && (this.expectedCallId.isEmpty() || this.expectedCallId.equals(next.callId))) || this.callId.equals(next.callId)) {
                        handle(next);
                    }
                    if (this.finished) {
                        break;
                    }
                }
                saveCursor();
            } catch (Throwable th) {
            }
            try {
                Thread.sleep(700L);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void handle(RelayCore.Signal signal) {
        try {
            if ("decline".equals(signal.kind)) {
                this.remoteEnded = true;
                status("Demo call declined.");
                finish(false);
                return;
            }
            if ("end".equals(signal.kind)) {
                this.remoteEnded = true;
                status("Demo call ended.");
                finish(false);
                return;
            }
            String strSubstring = (signal.payload == null || !signal.payload.startsWith("p:")) ? signal.payload : signal.payload.substring(2);
            if (strSubstring == null) {
                return;
            }
            JSONObject jSONObject = new JSONObject(strSubstring);
            if ("offer".equals(signal.kind) && this.answerer && this.pc != null) {
                this.callId = signal.callId;
                this.peerPub = signal.sender;
                this.pc.setRemoteDescription(new SimpleSdp() { // from class: app.control.launcher.DemoCall.4
                    @Override // app.control.launcher.DemoCall.SimpleSdp
                    public void onSetSuccess() {
                        DemoCall.this.remoteDescriptionSet = true;
                        DemoCall.this.applyPendingIce();
                        DemoCall.this.pc.createAnswer(new SdpObserver() { // from class: app.control.launcher.DemoCall.4.1
                            public void onCreateSuccess(SessionDescription sessionDescription) {
                                DemoCall.this.pc.setLocalDescription(new SimpleSdp(), sessionDescription);
                                try {
                                    JSONObject jSONObject2 = new JSONObject();
                                    jSONObject2.put("sdp", sessionDescription.description);
                                    DemoCall.this.send("answer", jSONObject2.toString());
                                    DemoCall.this.offerSent = true;
                                    DemoCall.this.status("Demo answered — playing message when connected.");
                                } catch (Throwable th) {
                                    DemoCall.this.finish(false);
                                }
                            }

                            public void onCreateFailure(String str) {
                                DemoCall.this.status("Demo answer failed.");
                                DemoCall.this.finish(true);
                            }

                            public void onSetSuccess() {
                            }

                            public void onSetFailure(String str) {
                            }
                        }, new MediaConstraints());
                    }

                    @Override // app.control.launcher.DemoCall.SimpleSdp
                    public void onSetFailure(String str) {
                        DemoCall.this.status("Demo offer was rejected: " + str);
                        DemoCall.this.finish(false);
                    }
                }, new SessionDescription(SessionDescription.Type.OFFER, jSONObject.optString("sdp", "")));
            } else {
                if ("answer".equals(signal.kind) && this.pc != null) {
                    this.pc.setRemoteDescription(new SimpleSdp() { // from class: app.control.launcher.DemoCall.5
                        @Override // app.control.launcher.DemoCall.SimpleSdp
                        public void onSetSuccess() {
                            DemoCall.this.remoteDescriptionSet = true;
                            DemoCall.this.applyPendingIce();
                        }

                        @Override // app.control.launcher.DemoCall.SimpleSdp
                        public void onSetFailure(String str) {
                            DemoCall.this.status("Demo call answer was rejected: " + str);
                            DemoCall.this.finish(true);
                        }
                    }, new SessionDescription(SessionDescription.Type.ANSWER, jSONObject.optString("sdp", "")));
                    return;
                }
                if ("ice".equals(signal.kind)) {
                    IceCandidate iceCandidate = new IceCandidate(jSONObject.optString("sdpMid", ""), jSONObject.optInt("sdpMLineIndex", 0), jSONObject.optString("candidate", ""));
                    if (this.pc != null && this.remoteDescriptionSet) {
                        this.pc.addIceCandidate(iceCandidate);
                        return;
                    }
                    synchronized (this.pendingIce) {
                        this.pendingIce.add(iceCandidate);
                    }
                }
            }
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyPendingIce() {
        ArrayList arrayList;
        if (this.pc == null || !this.remoteDescriptionSet) {
            return;
        }
        synchronized (this.pendingIce) {
            arrayList = new ArrayList(this.pendingIce);
            this.pendingIce.clear();
        }
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            this.pc.addIceCandidate((IceCandidate) it.next());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public synchronized void finish(boolean z) {
        if (this.finished) {
            return;
        }
        this.finished = true;
        this.speaking = false;
        if (z && this.offerSent && !this.remoteEnded && this.demoCore != null) {
            try {
                send("end", "");
            } catch (Throwable th) {
            }
        }
        try {
            if (this.pc != null) {
                this.pc.close();
            }
        } catch (Throwable th2) {
        }
        try {
            if (this.audioTrack != null) {
                this.audioTrack.dispose();
            }
        } catch (Throwable th3) {
        }
        try {
            if (this.factory != null) {
                this.factory.dispose();
            }
        } catch (Throwable th4) {
        }
        try {
            if (this.adm != null) {
                this.adm.release();
            }
        } catch (Throwable th5) {
        }
        synchronized (DemoCall.class) {
            if (active == this) {
                active = null;
            }
        }
    }

    private static class SimpleSdp implements SdpObserver {
        private SimpleSdp() {
        }

        public void onCreateSuccess(SessionDescription sessionDescription) {
        }

        public void onSetSuccess() {
        }

        public void onCreateFailure(String str) {
        }

        public void onSetFailure(String str) {
        }
    }
}
