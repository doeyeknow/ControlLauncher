/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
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

public final class SfuWalkie {
    private static final long ANNOUNCE_MS = 10000;
    private static final SfuWalkie INSTANCE = new SfuWalkie();
    private static final long POLL_MS = 1000;
    private static final String TAG = "SfuWalkie";
    private static final String TRACK_NAME = "walkie-audio";
    private static final long WARM_MS = 8000;
    private Context ctx;
    private PeerConnectionFactory factory;
    private List<PeerConnection.IceServer> iceServers;
    private volatile long lastPublisherRestart;
    private PeerConnection pubPc;
    private AudioTrack pubTrack;
    private volatile boolean publisherReady;
    private volatile long publisherReadySince;
    private boolean running;
    private volatile boolean transmitting;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private String channelId = "";
    private String pubSessionId = "";
    private final Map<String, Pull> pulls = new HashMap();
    private final Set<String> pullingPubs = new HashSet();
    private final Runnable announceTick = new Runnable() { // from class: app.control.launcher.SfuWalkie.1
        @Override // java.lang.Runnable
        public void run() {
            if (SfuWalkie.this.running) {
                SfuWalkie.this.announce();
                SfuWalkie.this.main.postDelayed(this, 10000L);
            }
        }
    };
    private final Runnable pollTick = new Runnable() { // from class: app.control.launcher.SfuWalkie.2
        @Override // java.lang.Runnable
        public void run() {
            if (SfuWalkie.this.running) {
                SfuWalkie.this.pollPublishers();
                SfuWalkie.this.main.postDelayed(this, 1000L);
            }
        }
    };

    /* JADX INFO: Access modifiers changed from: private */
    static final class Pull {
        PeerConnection pc;
        String pubkey;
        String sessionId;

        private Pull() {
            this.sessionId = "";
            this.pubkey = "";
        }
    }

    private SfuWalkie() {
    }

    public static synchronized void start(Context context, String str) {
        INSTANCE.startLocked(context, str);
    }

    public static synchronized void stop() {
        INSTANCE.stopLocked();
    }

    public static void setTransmitting(boolean z) {
        INSTANCE.transmitting = z;
        AudioTrack audioTrack = INSTANCE.pubTrack;
        if (audioTrack != null) {
            audioTrack.setEnabled(z);
        }
    }

    public static boolean publisherReady() {
        return INSTANCE.publisherReady;
    }

    public static boolean publisherWarm() {
        return INSTANCE.publisherReady && System.currentTimeMillis() - INSTANCE.publisherReadySince > WARM_MS;
    }

    /* JADX WARN: Code duplicated, block: B:11:0x0014  */
    public static synchronized boolean isPulling(String str) {
        boolean z;
        if (str == null) {
            z = false;
        } else if (INSTANCE.pullingPubs.contains(str)) {
            z = true;
        } else {
            z = false;
        }
        return z;
    }

    private void startLocked(Context context, String str) {
        if (str == null || str.isEmpty()) {
            return;
        }
        if (this.running && str.equals(this.channelId)) {
            return;
        }
        stopLocked();
        this.ctx = context.getApplicationContext();
        this.channelId = str;
        this.running = true;
        this.io.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SfuWalkie.this.lambda$startLocked$0();
            }
        });
        this.main.postDelayed(this.announceTick, 10000L);
        this.main.postDelayed(this.pollTick, 500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startLocked$0() {
        try {
            ensureFactory();
            startPublisher();
        } catch (Exception e) {
            Log.w(TAG, "publisher start failed: " + e.getMessage());
        }
    }

    private void stopLocked() {
        this.running = false;
        this.main.removeCallbacks(this.announceTick);
        this.main.removeCallbacks(this.pollTick);
        this.publisherReady = false;
        this.transmitting = false;
        final String str = this.pubSessionId;
        this.pubSessionId = "";
        if (this.pubPc != null) {
            this.pubPc.close();
            this.pubPc = null;
        }
        this.pubTrack = null;
        final ArrayList arrayList = new ArrayList();
        for (Pull pull : this.pulls.values()) {
            if (pull.pc != null) {
                pull.pc.close();
            }
            arrayList.add(pull.sessionId);
        }
        this.pulls.clear();
        this.pullingPubs.clear();
        restoreAudioRoute();
        if (this.ctx != null && (!str.isEmpty() || !arrayList.isEmpty())) {
            final Context context = this.ctx;
            this.io.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    SfuWalkie.lambda$stopLocked$1(context, str, arrayList);
                }
            });
        }
        this.channelId = "";
    }

    static /* synthetic */ void lambda$stopLocked$1(Context context, String str, List list) {
        try {
            RelayCore relayCoreCore = RelayClient.core(context);
            if (!str.isEmpty()) {
                relayCoreCore.sfuDeleteSession(str);
            }
            Iterator it = list.iterator();
            while (it.hasNext()) {
                String str2 = (String) it.next();
                if (!str2.isEmpty()) {
                    relayCoreCore.sfuDeleteSession(str2);
                }
            }
        } catch (Exception e) {
        }
    }

    private void ensureFactory() throws Exception {
        if (this.factory == null || this.iceServers == null) {
            PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(this.ctx).createInitializationOptions());
            this.factory = PeerConnectionFactory.builder().createPeerConnectionFactory();
            this.iceServers = new ArrayList();
            for (RelayCore.IceServer iceServer : RelayClient.core(this.ctx).iceServers()) {
                PeerConnection.IceServer.Builder builder = PeerConnection.IceServer.builder(iceServer.urls);
                if (iceServer.username != null && !iceServer.username.isEmpty()) {
                    builder.setUsername(iceServer.username);
                }
                if (iceServer.credential != null && !iceServer.credential.isEmpty()) {
                    builder.setPassword(iceServer.credential);
                }
                this.iceServers.add(builder.createIceServer());
            }
        }
    }

    private PeerConnection newPc(PeerConnection.Observer observer) {
        PeerConnection.RTCConfiguration rTCConfiguration = new PeerConnection.RTCConfiguration(this.iceServers);
        rTCConfiguration.sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN;
        return this.factory.createPeerConnection(rTCConfiguration, observer);
    }

    private static final class NoopSdp implements SdpObserver {
        private NoopSdp() {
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

    private static PeerConnection.Observer observer(final Consumer<PeerConnection.PeerConnectionState> consumer) {
        return new PeerConnection.Observer() { // from class: app.control.launcher.SfuWalkie.3
            public void onSignalingChange(PeerConnection.SignalingState signalingState) {
            }

            public void onIceConnectionChange(PeerConnection.IceConnectionState iceConnectionState) {
            }

            public void onIceConnectionReceivingChange(boolean z) {
            }

            public void onIceGatheringChange(PeerConnection.IceGatheringState iceGatheringState) {
            }

            public void onIceCandidate(IceCandidate iceCandidate) {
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

            public void onConnectionChange(PeerConnection.PeerConnectionState peerConnectionState) {
                if (consumer != null) {
                    consumer.accept(peerConnectionState);
                }
            }
        };
    }

    private void startPublisher() throws Exception {
        this.pubSessionId = RelayClient.core(this.ctx).sfuCreateSession(this.channelId);
        this.pubPc = newPc(observer(new Consumer() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda1
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                SfuWalkie.this.lambda$startPublisher$2((PeerConnection.PeerConnectionState) obj);
            }
        }));
        this.pubTrack = this.factory.createAudioTrack(TRACK_NAME, this.factory.createAudioSource(new MediaConstraints()));
        this.pubTrack.setEnabled(this.transmitting);
        final RtpTransceiver rtpTransceiverAddTransceiver = this.pubPc.addTransceiver(this.pubTrack, new RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.SEND_ONLY));
        this.pubPc.createOffer(new SdpObserver() { // from class: app.control.launcher.SfuWalkie.4

            /* JADX INFO: renamed from: app.control.launcher.SfuWalkie$4$1, reason: invalid class name */
            class AnonymousClass1 implements SdpObserver {
                final /* synthetic */ SessionDescription val$offer;

                AnonymousClass1(SessionDescription sessionDescription) {
                    this.val$offer = sessionDescription;
                }

                /* JADX INFO: Access modifiers changed from: private */
                public /* synthetic */ void lambda$onSetSuccess$0(SessionDescription sessionDescription, RtpTransceiver rtpTransceiver) {
                    SfuWalkie.this.publishOffer(sessionDescription, rtpTransceiver);
                }

                public void onSetSuccess() {
                    ExecutorService executorService = SfuWalkie.this.io;
                    final SessionDescription sessionDescription = this.val$offer;
                    final RtpTransceiver rtpTransceiver = rtpTransceiverAddTransceiver;
                    executorService.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$4$1$$ExternalSyntheticLambda0
                        @Override // java.lang.Runnable
                        public final void run() {
                            AnonymousClass1.this.lambda$onSetSuccess$0(sessionDescription, rtpTransceiver);
                        }
                    });
                }

                public void onCreateSuccess(SessionDescription sessionDescription) {
                }

                public void onCreateFailure(String str) {
                }

                public void onSetFailure(String str) {
                    Log.w(SfuWalkie.TAG, "publisher setLocal failed: " + str);
                }
            }

            public void onCreateSuccess(SessionDescription sessionDescription) {
                SfuWalkie.this.pubPc.setLocalDescription(new AnonymousClass1(sessionDescription), sessionDescription);
            }

            public void onSetSuccess() {
            }

            public void onCreateFailure(String str) {
                Log.w(SfuWalkie.TAG, "publisher offer failed: " + str);
            }

            public void onSetFailure(String str) {
            }
        }, new MediaConstraints());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startPublisher$2(PeerConnection.PeerConnectionState peerConnectionState) {
        if (peerConnectionState == PeerConnection.PeerConnectionState.CONNECTED) {
            this.publisherReady = true;
            this.publisherReadySince = System.currentTimeMillis();
            announce();
        } else if (peerConnectionState == PeerConnection.PeerConnectionState.FAILED || peerConnectionState == PeerConnection.PeerConnectionState.CLOSED) {
            this.publisherReady = false;
            schedulePublisherRestart();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void publishOffer(SessionDescription sessionDescription, RtpTransceiver rtpTransceiver) {
        try {
            String mid = rtpTransceiver.getMid();
            if (mid == null || mid.isEmpty()) {
                mid = "0";
            }
            String str = RelayJson.str(RelayJson.obj(RelayClient.core(this.ctx).sfuTracks(this.pubSessionId, "{\"sessionDescription\":{\"type\":\"offer\",\"sdp\":\"" + RelayCore.esc(sessionDescription.description) + "\"},\"tracks\":[{\"location\":\"local\",\"mid\":\"" + RelayCore.esc(mid) + "\",\"trackName\":\"walkie-audio\"}]}").get("sessionDescription")), "sdp");
            if (str.isEmpty()) {
                Log.w(TAG, "publisher: no answer SDP");
            } else {
                this.pubPc.setRemoteDescription(new NoopSdp(), new SessionDescription(SessionDescription.Type.ANSWER, str));
            }
        } catch (Exception e) {
            Log.w(TAG, "publish failed: " + e.getMessage());
        }
    }

    private void schedulePublisherRestart() {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (!this.running || jCurrentTimeMillis - this.lastPublisherRestart < NotifyPolicy.TALKING_REFRESH_MS) {
            return;
        }
        this.lastPublisherRestart = jCurrentTimeMillis;
        final String str = this.channelId;
        this.main.postDelayed(new Runnable() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                SfuWalkie.this.lambda$schedulePublisherRestart$4(str);
            }
        }, 3000L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$schedulePublisherRestart$4(String str) {
        if (!this.running || !str.equals(this.channelId) || this.publisherReady) {
            return;
        }
        this.io.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                SfuWalkie.this.lambda$schedulePublisherRestart$3();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$schedulePublisherRestart$3() {
        try {
            if (this.pubPc != null) {
                this.pubPc.close();
                this.pubPc = null;
            }
            this.pubTrack = null;
            ensureFactory();
            startPublisher();
        } catch (Exception e) {
            Log.w(TAG, "publisher restart failed: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void announce() {
        if (!this.running || this.pubSessionId.isEmpty()) {
            return;
        }
        final String str = this.channelId;
        final String str2 = this.pubSessionId;
        this.io.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                SfuWalkie.this.lambda$announce$5(str, str2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$announce$5(String str, String str2) {
        try {
            RelayClient.core(this.ctx).sfuAnnounce(str, str2, TRACK_NAME);
        } catch (Exception e) {
            Log.w(TAG, "announce failed: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void pollPublishers() {
        if (this.running) {
            final String str = this.channelId;
            this.io.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    SfuWalkie.this.lambda$pollPublishers$6(str);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$pollPublishers$6(String str) {
        try {
            ensureFactory();
            String strMyPub = RelayClient.myPub(this.ctx);
            List<RelayCore.SfuPublisher> listSfuPublishers = RelayClient.core(this.ctx).sfuPublishers(str);
            HashSet hashSet = new HashSet();
            for (RelayCore.SfuPublisher sfuPublisher : listSfuPublishers) {
                if (!sfuPublisher.pubkey.equals(strMyPub)) {
                    hashSet.add(sfuPublisher.sessionId);
                    synchronized (this) {
                        if (!this.pulls.containsKey(sfuPublisher.sessionId)) {
                            startPull(sfuPublisher);
                        }
                    }
                }
            }
            synchronized (this) {
                ArrayList arrayList = new ArrayList();
                for (Map.Entry<String, Pull> entry : this.pulls.entrySet()) {
                    if (!hashSet.contains(entry.getKey())) {
                        arrayList.add(entry.getKey());
                    }
                }
                Iterator it = arrayList.iterator();
                while (it.hasNext()) {
                    Pull pullRemove = this.pulls.remove((String) it.next());
                    if (pullRemove != null) {
                        this.pullingPubs.remove(pullRemove.pubkey);
                        if (pullRemove.pc != null) {
                            pullRemove.pc.close();
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "publisher poll failed: " + e.getMessage());
        }
    }

    private void startPull(final RelayCore.SfuPublisher sfuPublisher) {
        try {
            Pull pull = new Pull();
            pull.pubkey = sfuPublisher.pubkey;
            pull.sessionId = RelayClient.core(this.ctx).sfuCreateSession(this.channelId);
            pull.pc = newPc(observer(new Consumer() { // from class: app.control.launcher.SfuWalkie$$ExternalSyntheticLambda4
                @Override // java.util.function.Consumer
                public final void accept(Object obj) {
                    SfuWalkie.this.lambda$startPull$7(sfuPublisher, (PeerConnection.PeerConnectionState) obj);
                }
            }));
            this.pulls.put(sfuPublisher.sessionId, pull);
            Map<String, Object> mapObj = RelayJson.obj(RelayClient.core(this.ctx).sfuTracks(pull.sessionId, "{\"tracks\":[{\"location\":\"remote\",\"sessionId\":\"" + RelayCore.esc(sfuPublisher.sessionId) + "\",\"trackName\":\"" + RelayCore.esc(sfuPublisher.trackName) + "\"}]}").get("sessionDescription"));
            String str = RelayJson.str(mapObj, "sdp");
            String str2 = RelayJson.str(mapObj, FinderChrome.SORT_TYPE);
            if (str.isEmpty()) {
                Log.w(TAG, "pull: no session description");
            } else if ("answer".equals(str2)) {
                pull.pc.setRemoteDescription(new NoopSdp(), new SessionDescription(SessionDescription.Type.ANSWER, str));
            } else {
                pull.pc.setRemoteDescription(new AnonymousClass5(pull), new SessionDescription(SessionDescription.Type.OFFER, str));
            }
        } catch (Exception e) {
            Log.w(TAG, "pull start failed: " + e.getMessage());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$startPull$7(RelayCore.SfuPublisher sfuPublisher, PeerConnection.PeerConnectionState peerConnectionState) {
        if (peerConnectionState == PeerConnection.PeerConnectionState.CONNECTED) {
            synchronized (this) {
                this.pullingPubs.add(sfuPublisher.pubkey);
            }
            routeAudioToSpeaker();
        } else if (peerConnectionState == PeerConnection.PeerConnectionState.FAILED || peerConnectionState == PeerConnection.PeerConnectionState.CLOSED) {
            synchronized (this) {
                this.pullingPubs.remove(sfuPublisher.pubkey);
                Pull pullRemove = this.pulls.remove(sfuPublisher.sessionId);
                if (pullRemove != null && pullRemove.pc != null) {
                    pullRemove.pc.close();
                }
            }
        }
    }

    /* JADX INFO: renamed from: app.control.launcher.SfuWalkie$5, reason: invalid class name */
    class AnonymousClass5 implements SdpObserver {
        final /* synthetic */ Pull val$pull;

        AnonymousClass5(Pull pull) {
            this.val$pull = pull;
        }

        public void onSetSuccess() {
            this.val$pull.pc.createAnswer(new SdpObserver() { // from class: app.control.launcher.SfuWalkie.5.1

                /* JADX INFO: renamed from: app.control.launcher.SfuWalkie$5$1$1, reason: invalid class name and collision with other inner class name */
                class C00011 implements SdpObserver {
                    final /* synthetic */ SessionDescription val$answer;

                    C00011(SessionDescription sessionDescription) {
                        this.val$answer = sessionDescription;
                    }

                    public void onSetSuccess() {
                        ExecutorService executorService = SfuWalkie.this.io;
                        final Pull pull = AnonymousClass5.this.val$pull;
                        final SessionDescription sessionDescription = this.val$answer;
                        executorService.execute(new Runnable() { // from class: app.control.launcher.SfuWalkie$5$1$1$$ExternalSyntheticLambda0
                            @Override // java.lang.Runnable
                            public final void run() {
                                C00011.this.lambda$onSetSuccess$0(pull, sessionDescription);
                            }
                        });
                    }

                    /* JADX INFO: Access modifiers changed from: private */
                    public /* synthetic */ void lambda$onSetSuccess$0(Pull pull, SessionDescription sessionDescription) {
                        try {
                            RelayClient.core(SfuWalkie.this.ctx).sfuRenegotiate(pull.sessionId, sessionDescription.description);
                        } catch (Exception e) {
                            Log.w(SfuWalkie.TAG, "renegotiate failed: " + e.getMessage());
                        }
                    }

                    public void onCreateSuccess(SessionDescription sessionDescription) {
                    }

                    public void onCreateFailure(String str) {
                    }

                    public void onSetFailure(String str) {
                    }
                }

                public void onCreateSuccess(SessionDescription sessionDescription) {
                    AnonymousClass5.this.val$pull.pc.setLocalDescription(new C00011(sessionDescription), sessionDescription);
                }

                public void onSetSuccess() {
                }

                public void onCreateFailure(String str) {
                }

                public void onSetFailure(String str) {
                }
            }, new MediaConstraints());
        }

        public void onCreateSuccess(SessionDescription sessionDescription) {
        }

        public void onCreateFailure(String str) {
        }

        public void onSetFailure(String str) {
            Log.w(SfuWalkie.TAG, "pull setRemote failed: " + str);
        }
    }

    private void routeAudioToSpeaker() {
        try {
            AudioManager audioManager = (AudioManager) this.ctx.getSystemService("audio");
            if (audioManager != null) {
                audioManager.setMode(3);
                audioManager.setSpeakerphoneOn(true);
            }
        } catch (Exception e) {
        }
    }

    private void restoreAudioRoute() {
        AudioManager audioManager;
        try {
            if (this.ctx != null && (audioManager = (AudioManager) this.ctx.getSystemService("audio")) != null) {
                audioManager.setSpeakerphoneOn(false);
                audioManager.setMode(0);
            }
        } catch (Exception e) {
        }
    }
}
