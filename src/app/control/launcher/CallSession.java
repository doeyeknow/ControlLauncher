/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import org.json.JSONObject;
import org.webrtc.AudioTrack;
import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraVideoCapturer;
import org.webrtc.DataChannel;
import org.webrtc.DefaultVideoDecoderFactory;
import org.webrtc.DefaultVideoEncoderFactory;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.MediaConstraints;
import org.webrtc.MediaStream;
import org.webrtc.PeerConnection;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.RtpReceiver;
import org.webrtc.RtpTransceiver;
import org.webrtc.SdpObserver;
import org.webrtc.SessionDescription;
import org.webrtc.SurfaceTextureHelper;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoSource;
import org.webrtc.VideoTrack;

public final class CallSession {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static CallSession active;
    private static EglBase sharedEgl;
    public volatile boolean answered;

    /* JADX INFO: renamed from: app, reason: collision with root package name */
    private final Context f4app;
    private AudioTrack audioTrack;
    public final String callId;
    private CameraVideoCapturer capturer;
    public volatile boolean connected;
    public volatile boolean ended;
    private PeerConnectionFactory factory;
    public volatile boolean held;
    private SurfaceViewRenderer localSink;
    public volatile boolean muted;
    private String offerPayload;
    public final boolean outgoing;
    private PeerConnection pc;
    public final String peerName;
    public final String peerPub;
    private Thread poller;
    private volatile boolean remoteDescriptionSet;
    private SurfaceViewRenderer remoteSink;
    private VideoTrack remoteVideoTrack;
    public volatile boolean speaker;
    public volatile String status;
    public final boolean telecom;
    private SurfaceTextureHelper textureHelper;
    private Ui ui;
    public volatile boolean video;
    private VideoTrack videoTrack;
    private boolean vmFinalized;
    private Voicemail.Recording vmRecording;
    public volatile boolean voicemailMode;
    private String vmReason = "no-answer";
    private final List<IceCandidate> pendingIce = new ArrayList();

    public interface Ui {
        void onState();
    }

    public static synchronized CallSession active() {
        return (active == null || active.ended) ? null : active;
    }

    public static boolean inCall() {
        return active() != null;
    }

    public static CallSession activeFor(String str) {
        CallSession callSessionActive = active();
        if (callSessionActive == null || str == null || !str.equals(callSessionActive.callId)) {
            return null;
        }
        return callSessionActive;
    }

    public static boolean hasMediaPermissions(Context context, boolean z) {
        try {
            if (context.checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
                return false;
            }
            return !z || context.checkSelfPermission("android.permission.CAMERA") == 0;
        } catch (Throwable th) {
            return false;
        }
    }

    public static synchronized CallSession start(Context context, String str, String str2, String str3, boolean z, boolean z2, String str4, boolean z3, boolean z4) {
        CallSession callSessionActiveFor = activeFor(str);
        if (callSessionActiveFor != null) {
            if (z4 && !callSessionActiveFor.answered) {
                callSessionActiveFor.answer();
            }
            return callSessionActiveFor;
        }
        CallSession callSession = new CallSession(context, str, str2, str3, z, z2, str4, z3);
        active = callSession;
        callSession.begin(z4);
        return callSession;
    }

    public static void endFromTelecom(String str) {
        CallSession callSessionActiveFor = activeFor(str);
        if (callSessionActiveFor != null) {
            callSessionActiveFor.endInternal(false, false, "Call ended");
        }
    }

    public static void onTelecomAudioRoute(String str, boolean z) {
        CallSession callSessionActiveFor = activeFor(str);
        if (callSessionActiveFor != null) {
            callSessionActiveFor.speaker = z;
            callSessionActiveFor.notifyUi();
        }
    }

    public static void onTelecomMute(String str, boolean z) {
        CallSession callSessionActiveFor = activeFor(str);
        if (callSessionActiveFor != null) {
            callSessionActiveFor.setMuted(z);
        }
    }

    public static void onTelecomHold(String str, boolean z) {
        CallSession callSessionActiveFor = activeFor(str);
        if (callSessionActiveFor != null) {
            callSessionActiveFor.setHeld(z);
        }
    }

    private CallSession(Context context, String str, String str2, String str3, boolean z, boolean z2, String str4, boolean z3) {
        this.f4app = context.getApplicationContext();
        this.callId = (str == null || str.isEmpty()) ? UUID.randomUUID().toString() : str;
        this.peerPub = str2 == null ? "" : str2;
        this.peerName = (str3 == null || str3.isEmpty()) ? "Control user" : str3;
        this.video = z;
        this.outgoing = z2;
        this.offerPayload = str4 == null ? "" : str4;
        this.telecom = z3;
        this.status = z2 ? "Calling…" : "Incoming call";
    }

    public static synchronized EglBase.Context sharedEglContext() {
        if (sharedEgl == null) {
            sharedEgl = EglBase.create();
        }
        return sharedEgl.getEglBaseContext();
    }

    public EglBase.Context eglContext() {
        return sharedEglContext();
    }

    public synchronized void attachUi(Ui ui, SurfaceViewRenderer surfaceViewRenderer, SurfaceViewRenderer surfaceViewRenderer2) {
        detachUiLocked();
        this.ui = ui;
        this.remoteSink = surfaceViewRenderer;
        this.localSink = surfaceViewRenderer2;
        try {
            if (this.remoteVideoTrack != null && this.remoteSink != null) {
                this.remoteVideoTrack.addSink(this.remoteSink);
            }
            if (this.videoTrack != null && this.localSink != null) {
                this.videoTrack.addSink(this.localSink);
            }
        } catch (Throwable th) {
        }
        notifyUi();
    }

    public synchronized void detachUi(Ui ui) {
        if (this.ui == ui) {
            detachUiLocked();
        }
    }

    private void detachUiLocked() {
        try {
            if (this.remoteVideoTrack != null && this.remoteSink != null) {
                this.remoteVideoTrack.removeSink(this.remoteSink);
            }
            if (this.videoTrack != null && this.localSink != null) {
                this.videoTrack.removeSink(this.localSink);
            }
        } catch (Throwable th) {
        }
        this.ui = null;
        this.remoteSink = null;
        this.localSink = null;
    }

    private void notifyUi() {
        Ui ui = this.ui;
        if (ui != null) {
            Handler handler = MAIN;
            Objects.requireNonNull(ui);
            handler.post(ui::onState);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setStatus(String str) {
        this.status = str;
        notifyUi();
    }

    private void begin(boolean z) {
        if (this.outgoing && this.peerPub.isEmpty()) {
            OwnLog.log(this.f4app, "Call", "outgoing session with no peer — failing fast");
            endInternal(false, true, "Couldn't resolve who to call");
            return;
        }
        startEngineService();
        startPoller();
        if (this.outgoing) {
            setStatus("Connecting…");
            CallTones.startRingback(this.f4app);
            createPeer(true);
        } else {
            if (z) {
                answer();
                return;
            }
            setStatus("Incoming call — tap Answer");
            if (!this.telecom) {
                CallTones.startIncoming(this.f4app);
            }
            MAIN.postDelayed(new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    CallSession.this.lambda$begin$0();
                }
            }, 60000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$begin$0() {
        if (!this.answered && !this.ended) {
            CallManager.recordMissedCall(this.f4app, this.peerPub);
            endInternal(false, true, "Missed call");
        }
    }

    private void startEngineService() {
        try {
            Intent intent = new Intent(this.f4app, (Class<?>) CallEngineService.class);
            intent.putExtra("call_id", this.callId);
            intent.putExtra("peer_pub", this.peerPub);
            intent.putExtra("peer_name", this.peerName);
            intent.putExtra("video", this.video);
            intent.putExtra("outgoing", this.outgoing);
            intent.putExtra("offer_payload", this.offerPayload);
            intent.putExtra("telecom", this.telecom);
            this.f4app.startForegroundService(intent);
        } catch (Throwable th) {
            OwnLog.log(this.f4app, "Call", "engine service start failed: " + String.valueOf(th));
        }
    }

    public void answer() {
        if (this.answered || this.ended) {
            return;
        }
        this.answered = true;
        CallTones.stopIncoming();
        setStatus("Connecting…");
        createPeer(false);
        notifyUi();
    }

    public void decline() {
        CallManager.sendSignal(this.f4app, this.callId, this.peerPub, "decline", "");
        endInternal(false, true, "Declined");
    }

    public void endLocal() {
        CallManager.sendSignal(this.f4app, this.callId, this.peerPub, "end", "");
        endInternal(false, true, "Call ended");
    }

    public void setMuted(boolean z) {
        this.muted = z;
        applyAudioEnabled();
        notifyUi();
    }

    public void setHeld(boolean z) {
        String str;
        this.held = z;
        applyAudioEnabled();
        if (z) {
            str = "On hold";
        } else {
            str = this.connected ? "Connected" : this.status;
        }
        setStatus(str);
        notifyUi();
    }

    private void applyAudioEnabled() {
        try {
            if (this.audioTrack != null) {
                this.audioTrack.setEnabled((this.muted || this.held) ? false : true);
            }
        } catch (Throwable th) {
        }
    }

    public void toggleSpeaker() {
        this.speaker = !this.speaker;
        if (!this.telecom || !TelecomCalls.setSpeaker(this.callId, this.speaker)) {
            setSpeakerRoute(this.speaker);
        }
        notifyUi();
    }

    private void setSpeakerRoute(boolean z) {
        try {
            AudioManager audioManager = (AudioManager) this.f4app.getSystemService(AudioManager.class);
            if (audioManager != null) {
                audioManager.setMode(3);
                audioManager.setSpeakerphoneOn(z);
            }
        } catch (Throwable th) {
        }
    }

    public void toggleVideo() {
        try {
            if (this.videoTrack != null) {
                this.videoTrack.setEnabled(!this.videoTrack.enabled());
            }
        } catch (Throwable th) {
        }
        notifyUi();
    }

    public boolean videoEnabled() {
        try {
            return this.videoTrack != null && this.videoTrack.enabled();
        } catch (Throwable th) {
            return false;
        }
    }

    private void createPeer(final boolean z) {
        CallManager.iceServers(this.f4app, new CallManager.Cb<List<RelayCore.IceServer>>() { // from class: app.control.launcher.CallSession.1
            @Override // app.control.launcher.CallManager.Cb
            public void ok(List<RelayCore.IceServer> list) {
                CallSession.this.setupPeer(list, z);
            }

            @Override // app.control.launcher.CallManager.Cb
            public void err(String str) {
                ArrayList arrayList = new ArrayList();
                RelayCore.IceServer iceServer = new RelayCore.IceServer();
                iceServer.urls.add("stun:stun.l.google.com:19302");
                arrayList.add(iceServer);
                CallSession.this.setupPeer(arrayList, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setupPeer(List<RelayCore.IceServer> list, boolean z) {
        if (this.ended) {
            return;
        }
        try {
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(this.f4app).createInitializationOptions());
            this.factory = PeerConnectionFactory.builder().setVideoEncoderFactory(new DefaultVideoEncoderFactory(eglContext(), true, true)).setVideoDecoderFactory(new DefaultVideoDecoderFactory(eglContext())).createPeerConnectionFactory();
            ArrayList arrayList = new ArrayList();
            for (RelayCore.IceServer iceServer : list) {
                PeerConnection.IceServer.Builder builder = PeerConnection.IceServer.builder(iceServer.urls);
                if (!iceServer.username.isEmpty()) {
                    builder.setUsername(iceServer.username).setPassword(iceServer.credential);
                }
                arrayList.add(builder.createIceServer());
            }
            this.pc = this.factory.createPeerConnection(new PeerConnection.RTCConfiguration(arrayList), new AnonymousClass2());
            if (this.pc == null) {
                endInternal(false, true, "Couldn't start the call engine");
                return;
            }
            this.audioTrack = this.factory.createAudioTrack("audio", this.factory.createAudioSource(new MediaConstraints()));
            applyAudioEnabled();
            this.pc.addTrack(this.audioTrack, Collections.singletonList("stream"));
            if (this.video) {
                startVideo();
            }
            if (z) {
                this.pc.createOffer(new AnonymousClass3(), new MediaConstraints());
                MAIN.postDelayed(new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        CallSession.this.lambda$setupPeer$1();
                    }
                }, 60000L);
            } else {
                applyRemoteOffer();
            }
        } catch (Throwable th) {
            endInternal(false, true, "Call failed to start");
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.CallSession$2, reason: invalid class name */
    class AnonymousClass2 implements PeerConnection.Observer {
        AnonymousClass2() {
        }

        public void onIceCandidate(IceCandidate iceCandidate) {
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("candidate", iceCandidate.sdp);
                jSONObject.put("sdpMid", iceCandidate.sdpMid);
                jSONObject.put("sdpMLineIndex", iceCandidate.sdpMLineIndex);
                CallManager.sendSignal(CallSession.this.f4app, CallSession.this.callId, CallSession.this.peerPub, "ice", jSONObject.toString());
            } catch (Throwable th) {
            }
        }

        public void onIceConnectionChange(final PeerConnection.IceConnectionState iceConnectionState) {
            CallSession.MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$2$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass2.this.lambda$onIceConnectionChange$0(iceConnectionState);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onIceConnectionChange$0(PeerConnection.IceConnectionState iceConnectionState) {
            if (iceConnectionState == PeerConnection.IceConnectionState.CONNECTED || iceConnectionState == PeerConnection.IceConnectionState.COMPLETED) {
                CallSession.this.connected = true;
                CallTones.stopRingback();
                CallSession.this.setStatus("Connected");
                if (CallSession.this.telecom) {
                    TelecomCalls.setActive(CallSession.this.callId);
                    return;
                }
                return;
            }
            if (iceConnectionState == PeerConnection.IceConnectionState.FAILED) {
                CallSession.this.endInternal(false, true, "Connection failed — the phones couldn't reach each other (a TURN server may be needed)");
            } else if (iceConnectionState == PeerConnection.IceConnectionState.DISCONNECTED) {
                CallSession.this.setStatus("Connection lost…");
            }
        }

        public void onAddTrack(RtpReceiver rtpReceiver, MediaStream[] mediaStreamArr) {
            try {
                if (rtpReceiver.track() instanceof VideoTrack) {
                    CallSession.this.remoteVideoTrack = (VideoTrack) rtpReceiver.track();
                    synchronized (CallSession.this) {
                        if (CallSession.this.remoteSink != null) {
                            CallSession.this.remoteVideoTrack.addSink(CallSession.this.remoteSink);
                        }
                    }
                }
            } catch (Throwable th) {
            }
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

        public void onTrack(RtpTransceiver rtpTransceiver) {
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.CallSession$3, reason: invalid class name */
    class AnonymousClass3 implements SdpObserver {
        AnonymousClass3() {
        }

        public void onCreateSuccess(SessionDescription sessionDescription) {
            CallSession.this.pc.setLocalDescription(new SimpleSdp(), sessionDescription);
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("sdp", sessionDescription.description);
                jSONObject.put("video", CallSession.this.video);
                CallManager.sendSignal(CallSession.this.f4app, CallSession.this.callId, CallSession.this.peerPub, "offer", jSONObject.toString());
                CallSession.MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$3$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass3.this.lambda$onCreateSuccess$0();
                    }
                });
            } catch (Throwable th) {
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCreateSuccess$0() {
            CallSession.this.setStatus("Ringing…");
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onCreateFailure$1() {
            CallSession.this.endInternal(false, true, "Couldn't create the call offer");
        }

        public void onCreateFailure(String str) {
            CallSession.MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$3$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass3.this.lambda$onCreateFailure$1();
                }
            });
        }

        public void onSetSuccess() {
        }

        public void onSetFailure(String str) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setupPeer$1() {
        if (!this.connected && !this.ended && !this.voicemailMode) {
            if (Voicemail.enabled(this.f4app)) {
                enterVoicemail("no-answer");
            } else {
                CallManager.sendSignal(this.f4app, this.callId, this.peerPub, "end", "");
                endInternal(false, true, "No answer");
            }
        }
    }

    private void applyRemoteOffer() {
        try {
            String strOpenFrom = CallManager.openFrom(this.f4app, this.peerPub, this.offerPayload);
            if (strOpenFrom == null) {
                OwnLog.log(this.f4app, "Call", "Offer payload could not be opened");
                endInternal(false, true, "Couldn't read the call offer");
                return;
            }
            JSONObject jSONObject = new JSONObject(strOpenFrom);
            if (jSONObject.optBoolean("video", this.video) && !this.video) {
                this.video = true;
            }
            this.pc.setRemoteDescription(new AnonymousClass4(), new SessionDescription(SessionDescription.Type.OFFER, jSONObject.optString("sdp", "")));
        } catch (Throwable th) {
            endInternal(false, true, "Couldn't read the call offer");
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.CallSession$4, reason: invalid class name */
    class AnonymousClass4 extends SimpleSdp {
        AnonymousClass4() {
            super();
        }

        @Override // app.control.launcher.CallSession.SimpleSdp
        public void onSetSuccess() {
            CallSession.this.remoteDescriptionSet = true;
            CallSession.this.applyPendingIce();
            CallSession.this.pc.createAnswer(new AnonymousClass1(), new MediaConstraints());
        }

        /* JADX INFO: renamed from: app.control.launcher.CallSession$4$1, reason: invalid class name */
        class AnonymousClass1 implements SdpObserver {
            AnonymousClass1() {
            }

            public void onCreateSuccess(SessionDescription sessionDescription) {
                CallSession.this.pc.setLocalDescription(new SimpleSdp(), sessionDescription);
                try {
                    JSONObject jSONObject = new JSONObject();
                    jSONObject.put("sdp", sessionDescription.description);
                    CallManager.sendSignal(CallSession.this.f4app, CallSession.this.callId, CallSession.this.peerPub, "answer", jSONObject.toString());
                } catch (Throwable th) {
                }
            }

            /* JADX INFO: Access modifiers changed from: private */
            public /* synthetic */ void lambda$onCreateFailure$0() {
                CallSession.this.endInternal(false, true, "Couldn't answer the call");
            }

            public void onCreateFailure(String str) {
                CallSession.MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$4$1$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AnonymousClass1.this.lambda$onCreateFailure$0();
                    }
                });
            }

            public void onSetSuccess() {
            }

            public void onSetFailure(String str) {
            }
        }

        @Override // app.control.launcher.CallSession.SimpleSdp
        public void onSetFailure(String str) {
            OwnLog.log(CallSession.this.f4app, "Call", "Offer SDP rejected: " + str);
            CallSession.MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$4$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass4.this.lambda$onSetFailure$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSetFailure$0() {
            CallSession.this.endInternal(false, true, "Couldn't answer the call");
        }
    }

    private void startVideo() {
        String str;
        try {
            if (hasMediaPermissions(this.f4app, true)) {
                VideoSource videoSourceCreateVideoSource = this.factory.createVideoSource(false);
                this.textureHelper = SurfaceTextureHelper.create("CaptureThread", eglContext());
                Camera2Enumerator camera2Enumerator = new Camera2Enumerator(this.f4app);
                String[] deviceNames = camera2Enumerator.getDeviceNames();
                int length = deviceNames.length;
                int i = 0;
                while (true) {
                    if (i >= length) {
                        str = null;
                        break;
                    }
                    str = deviceNames[i];
                    if (camera2Enumerator.isFrontFacing(str)) {
                        break;
                    } else {
                        i++;
                    }
                }
                if (str == null && camera2Enumerator.getDeviceNames().length > 0) {
                    str = camera2Enumerator.getDeviceNames()[0];
                }
                if (str == null) {
                    return;
                }
                this.capturer = camera2Enumerator.createCapturer(str, (CameraVideoCapturer.CameraEventsHandler) null);
                this.capturer.initialize(this.textureHelper, this.f4app, videoSourceCreateVideoSource.getCapturerObserver());
                this.capturer.startCapture(640, 480, 24);
                this.videoTrack = this.factory.createVideoTrack("video", videoSourceCreateVideoSource);
                synchronized (this) {
                    if (this.localSink != null) {
                        this.videoTrack.addSink(this.localSink);
                    }
                }
                this.pc.addTrack(this.videoTrack, Collections.singletonList("stream"));
            }
        } catch (Throwable th) {
        }
    }

    private void startPoller() {
        this.poller = new Thread(new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                CallSession.this.lambda$startPoller$2();
            }
        }, "call-signaling");
        this.poller.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startPoller$2() {
        while (!this.ended) {
            try {
                Iterator<RelayCore.Signal> it = CallManager.drainSignals(this.callId).iterator();
                while (it.hasNext()) {
                    handleSignal(it.next());
                }
                for (RelayCore.Signal signal : CallManager.pollInbox(this.f4app)) {
                    if (!this.callId.equals(signal.callId)) {
                        CallManager.stashSignal(signal);
                    } else {
                        handleSignal(signal);
                    }
                }
            } catch (Throwable th) {
            }
            try {
                Thread.sleep(1500L);
            } catch (InterruptedException e) {
                return;
            }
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

    private void handleSignal(RelayCore.Signal signal) {
        try {
            if ("end".equals(signal.kind)) {
                MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda8
                    @Override // java.lang.Runnable
                    public final void run() {
                        CallSession.this.lambda$handleSignal$3();
                    }
                });
                return;
            }
            if (!"decline".equals(signal.kind) && !"busy".equals(signal.kind)) {
                String strOpenFrom = CallManager.openFrom(this.f4app, signal.sender, signal.payload);
                if (strOpenFrom == null) {
                    return;
                }
                JSONObject jSONObject = new JSONObject(strOpenFrom);
                if ("answer".equals(signal.kind)) {
                    if (this.pc == null) {
                        CallManager.stashSignal(signal);
                        return;
                    }
                    this.pc.setRemoteDescription(new AnonymousClass5(), new SessionDescription(SessionDescription.Type.ANSWER, jSONObject.optString("sdp", "")));
                } else if ("ice".equals(signal.kind)) {
                    IceCandidate iceCandidate = new IceCandidate(jSONObject.optString("sdpMid", ""), jSONObject.optInt("sdpMLineIndex", 0), jSONObject.optString("candidate", ""));
                    if (this.pc == null || !this.remoteDescriptionSet) {
                        synchronized (this.pendingIce) {
                            this.pendingIce.add(iceCandidate);
                        }
                    } else {
                        this.pc.addIceCandidate(iceCandidate);
                    }
                }
                return;
            }
            final String str = "busy".equals(signal.kind) ? "busy" : "declined";
            MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    CallSession.this.lambda$handleSignal$4(str);
                }
            });
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleSignal$3() {
        endInternal(false, true, "Call ended");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleSignal$4(String str) {
        if (this.outgoing && !this.connected && !this.voicemailMode && Voicemail.enabled(this.f4app)) {
            enterVoicemail(str);
        } else {
            endInternal(false, true, "busy".equals(str) ? "Busy" : "Declined");
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.CallSession$5, reason: invalid class name */
    class AnonymousClass5 extends SimpleSdp {
        AnonymousClass5() {
            super();
        }

        @Override // app.control.launcher.CallSession.SimpleSdp
        public void onSetSuccess() {
            CallSession.this.remoteDescriptionSet = true;
            CallSession.this.applyPendingIce();
        }

        @Override // app.control.launcher.CallSession.SimpleSdp
        public void onSetFailure(String str) {
            OwnLog.log(CallSession.this.f4app, "Call", "Answer SDP rejected: " + str);
            CallSession.MAIN.post(new Runnable() { // from class: app.control.launcher.CallSession$5$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    AnonymousClass5.this.lambda$onSetFailure$0();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onSetFailure$0() {
            CallSession.this.endInternal(false, true, "Couldn't connect the call");
        }
    }

    private void enterVoicemail(String str) {
        if (this.ended || this.voicemailMode) {
            return;
        }
        this.voicemailMode = true;
        this.vmReason = str;
        CallTones.stopRingback();
        CallManager.sendSignal(this.f4app, this.callId, this.peerPub, "end", "");
        if (this.telecom) {
            TelecomCalls.setActive(this.callId);
        }
        setStatus("Voicemail — listen for the greeting…");
        OwnLog.log(this.f4app, "Voicemail", "entering voicemail (" + str + ")");
        Voicemail.fetchGreeting(this.f4app, this.peerPub, new Consumer() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda7
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                CallSession.this.lambda$enterVoicemail$8((Voicemail.Greeting) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enterVoicemail$8(Voicemail.Greeting greeting) {
        if (this.ended || !this.voicemailMode) {
            return;
        }
        Voicemail.playGreeting(this.f4app, greeting, this.peerName, new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                CallSession.this.lambda$enterVoicemail$7();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enterVoicemail$7() {
        if (this.ended || !this.voicemailMode) {
            return;
        }
        setStatus("Voicemail — beep, then leave a message");
        Voicemail.beepThen(this.f4app, new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                CallSession.this.lambda$enterVoicemail$6();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enterVoicemail$6() {
        if (this.ended || !this.voicemailMode) {
            return;
        }
        setStatus("Voicemail — recording, hang up to send");
        this.vmRecording = Voicemail.startRecording(this.f4app, new File(this.f4app.getCacheDir(), "vm-out-" + this.callId + ".m4a"), Voicemail.MAX_SECONDS);
        if (this.vmRecording == null) {
            endInternal(false, true, "Voicemail unavailable (microphone)");
        } else {
            MAIN.postDelayed(new Runnable() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    CallSession.this.lambda$enterVoicemail$5();
                }
            }, 120000L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$enterVoicemail$5() {
        if (this.voicemailMode && !this.ended) {
            finishVoicemail();
            endInternal(false, true, "Voicemail sent");
        }
    }

    private void finishVoicemail() {
        if (this.vmFinalized) {
            return;
        }
        this.vmFinalized = true;
        Voicemail.Recording recording = this.vmRecording;
        this.vmRecording = null;
        if (recording == null) {
            return;
        }
        int iMax = Math.max(1, recording.seconds());
        File fileStop = recording.stop();
        Voicemail.beep(this.f4app);
        if (fileStop == null || iMax < 2) {
            OwnLog.log(this.f4app, "Voicemail", "message too short, dropped");
        } else {
            Voicemail.deposit(this.f4app, this.peerPub, this.callId, this.vmReason, fileStop, iMax, new Voicemail.Cb() { // from class: app.control.launcher.CallSession$$ExternalSyntheticLambda0
                @Override // app.control.launcher.Voicemail.Cb
                public final void done(String str) {
                    CallSession.this.lambda$finishVoicemail$9(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$finishVoicemail$9(String str) {
        OwnLog.log(this.f4app, "Voicemail", str);
    }

    void endInternal(boolean z, boolean z2, String str) {
        synchronized (CallSession.class) {
            if (this.ended) {
                return;
            }
            this.ended = true;
            if (active == this) {
                active = null;
            }
            if (this.voicemailMode) {
                finishVoicemail();
            }
            CallTones.stopRingback();
            CallTones.stopIncoming();
            if (z) {
                CallManager.sendSignal(this.f4app, this.callId, this.peerPub, "end", "");
            }
            setStatus(str);
            Ui ui = this.ui;
            if (this.telecom && z2) {
                TelecomCalls.disconnect(this.callId, 2);
            }
            cleanup();
            try {
                this.f4app.stopService(new Intent(this.f4app, (Class<?>) CallEngineService.class));
            } catch (Throwable th) {
            }
            if (ui != null) {
                Handler handler = MAIN;
                Objects.requireNonNull(ui);
                handler.post(ui::onState);
            }
        }
    }

    private void cleanup() {
        try {
            if (this.poller != null) {
                this.poller.interrupt();
            }
        } catch (Throwable th) {
        }
        synchronized (this) {
            detachUiLocked();
        }
        try {
            if (this.capturer != null) {
                this.capturer.stopCapture();
            }
        } catch (Throwable th2) {
        }
        try {
            if (this.capturer != null) {
                this.capturer.dispose();
            }
        } catch (Throwable th3) {
        }
        try {
            if (this.textureHelper != null) {
                this.textureHelper.dispose();
            }
        } catch (Throwable th4) {
        }
        try {
            if (this.pc != null) {
                this.pc.close();
            }
        } catch (Throwable th5) {
        }
        try {
            if (this.factory != null) {
                this.factory.dispose();
            }
        } catch (Throwable th6) {
        }
        if (!this.telecom) {
            setSpeakerRoute(false);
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
