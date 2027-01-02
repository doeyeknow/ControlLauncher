/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telecom.CallAudioState;
import android.telecom.Connection;
import android.telecom.ConnectionRequest;
import android.telecom.ConnectionService;
import android.telecom.DisconnectCause;
import android.telecom.PhoneAccountHandle;
import android.widget.Toast;
import java.util.UUID;

public class ControlConnectionService extends ConnectionService {
    @Override // android.telecom.ConnectionService
    public Connection onCreateIncomingConnection(PhoneAccountHandle phoneAccountHandle, ConnectionRequest connectionRequest) {
        ControlConnection controlConnection = new ControlConnection(this, connectionRequest.getExtras(), false);
        controlConnection.setRinging();
        controlConnection.armRingTimeout();
        return controlConnection;
    }

    @Override // android.telecom.ConnectionService
    public Connection onCreateOutgoingConnection(PhoneAccountHandle phoneAccountHandle, ConnectionRequest connectionRequest) {
        Bundle extras = connectionRequest.getExtras();
        String schemeSpecificPart = "";
        try {
            if (connectionRequest.getAddress() != null) {
                schemeSpecificPart = connectionRequest.getAddress().getSchemeSpecificPart();
            }
        } catch (Throwable th) {
        }
        ControlConnection controlConnection = new ControlConnection(extras, true, schemeSpecificPart);
        controlConnection.setDialing();
        controlConnection.beginOutgoing();
        return controlConnection;
    }

    @Override // android.telecom.ConnectionService
    public void onCreateIncomingConnectionFailed(PhoneAccountHandle phoneAccountHandle, ConnectionRequest connectionRequest) {
        OwnLog.log(this, "Telecom", "incoming connection failed");
    }

    @Override // android.telecom.ConnectionService
    public void onCreateOutgoingConnectionFailed(PhoneAccountHandle phoneAccountHandle, ConnectionRequest connectionRequest) {
        OwnLog.log(this, "Telecom", "outgoing connection failed");
    }

    public class ControlConnection extends Connection {
        private boolean answered;
        private String callId;
        private final String offer;
        private final boolean outgoing;
        private String peerName;
        private String peerNumber;
        private String peerPub;
        private boolean sessionStarted;
        private final boolean video;

        ControlConnection(ControlConnectionService controlConnectionService, Bundle bundle, boolean z) {
            this(bundle, z, "");
        }

        ControlConnection(Bundle bundle, boolean z, String str) {
            String str2;
            this.outgoing = z;
            this.callId = bundle != null ? bundle.getString(TelecomCalls.EXTRA_CALL_ID, "") : "";
            if (this.callId == null || this.callId.isEmpty()) {
                this.callId = UUID.randomUUID().toString();
            }
            this.peerPub = bundle != null ? bundle.getString(TelecomCalls.EXTRA_PEER_PUB, "") : "";
            this.peerName = bundle != null ? bundle.getString(TelecomCalls.EXTRA_PEER_NAME, "") : "";
            this.peerNumber = bundle != null ? bundle.getString(TelecomCalls.EXTRA_PEER_NUMBER, "") : "";
            if ((this.peerNumber == null || this.peerNumber.isEmpty()) && str != null) {
                String strReplaceAll = str.replaceAll("[^0-9]", "");
                if (strReplaceAll.matches("[1-9][0-9]{4}([0-9]{2})?")) {
                    this.peerNumber = strReplaceAll;
                }
            }
            if ((this.peerName == null || this.peerName.isEmpty()) && this.peerNumber != null && !this.peerNumber.isEmpty()) {
                this.peerName = this.peerNumber;
            }
            this.offer = bundle != null ? bundle.getString(TelecomCalls.EXTRA_OFFER, "") : "";
            boolean z2 = false;
            if (bundle != null && bundle.getBoolean(TelecomCalls.EXTRA_VIDEO, false)) {
                z2 = true;
            }
            this.video = z2;
            if (this.peerNumber != null && !this.peerNumber.isEmpty()) {
                str2 = this.peerNumber;
            } else {
                str2 = (this.peerName == null || this.peerName.isEmpty()) ? "Control" : this.peerName;
            }
            setAddress(Uri.fromParts("tel", str2, null), 1);
            setCallerDisplayName(this.peerName, 1);
            setConnectionCapabilities(66);
            if (this.video) {
                setVideoState(3);
            }
            TelecomCalls.LIVE.put(this.callId, this);
        }

        void beginOutgoing() {
            String strDemoPub = DemoCall.demoPub(ControlConnectionService.this);
            if (!strDemoPub.isEmpty() && (strDemoPub.equals(this.peerPub) || DemoCall.demoNumber(ControlConnectionService.this).equals(this.peerNumber))) {
                this.peerPub = strDemoPub;
                this.peerNumber = DemoCall.demoNumber(ControlConnectionService.this);
                this.peerName = "Control Demo " + this.peerNumber;
                setCallerDisplayName(this.peerName, 1);
                DemoCall.recordAttempt(ControlConnectionService.this, "Dialing demo number " + this.peerNumber + " — starting answerer");
                DemoCall.startAnswerer(ControlConnectionService.this, this.callId, null);
                startSessionHeadless();
                return;
            }
            if (this.peerPub != null && !this.peerPub.isEmpty()) {
                startSessionHeadless();
            } else if (this.peerNumber != null && this.peerNumber.matches("[1-9][0-9]{4}([0-9]{2})?")) {
                final String str = this.peerNumber;
                CallManager.lookup(ControlConnectionService.this, str, new CallManager.Cb<String>() { // from class: app.control.launcher.ControlConnectionService.ControlConnection.1
                    @Override // app.control.launcher.CallManager.Cb
                    public void ok(String str2) {
                        if (str2 == null || str2.isEmpty()) {
                            ControlConnection.this.failOutgoing("No Control phone holds " + str);
                        } else {
                            ControlConnection.this.peerPub = str2;
                            ControlConnection.this.beginOutgoing();
                        }
                    }

                    @Override // app.control.launcher.CallManager.Cb
                    public void err(String str2) {
                        ControlConnection.this.failOutgoing(str2);
                    }
                });
            } else {
                failOutgoing("Control calling account dials 5-digit Control numbers (old 7-digit aliases still work)");
            }
        }

        void failOutgoing(String str) {
            OwnLog.log(ControlConnectionService.this, "Telecom", "outgoing failed: " + str);
            if (this.peerNumber != null && this.peerNumber.equals(DemoCall.demoNumber(ControlConnectionService.this))) {
                DemoCall.recordAttempt(ControlConnectionService.this, "Demo call-back failed: " + str);
            }
            Toast.makeText(ControlConnectionService.this, str, 1).show();
            setDisconnected(new DisconnectCause(1, str));
            destroy();
            TelecomCalls.LIVE.remove(this.callId);
        }

        void startSessionHeadless() {
            if (this.sessionStarted) {
                return;
            }
            this.sessionStarted = true;
            if (!CallSession.hasMediaPermissions(ControlConnectionService.this, this.video)) {
                OwnLog.log(ControlConnectionService.this, "Telecom", "media permission missing — opening Control screen to ask");
                launchPermissionScreen();
            } else {
                CallSession.start(ControlConnectionService.this, this.callId, this.peerPub, this.peerName, this.video, this.outgoing, this.offer, true, this.answered);
                OwnLog.log(ControlConnectionService.this, "Telecom", (this.outgoing ? "outgoing" : "answered") + " session headless; stock in-call UI owns the screen");
            }
        }

        void launchPermissionScreen() {
            try {
                Intent intent = new Intent(ControlConnectionService.this, (Class<?>) CallActivity.class);
                intent.putExtra("peer_pub", this.peerPub);
                intent.putExtra("peer_name", this.peerName);
                intent.putExtra("video", this.video);
                intent.putExtra("outgoing", this.outgoing);
                intent.putExtra("call_id", this.callId);
                intent.putExtra("offer_payload", this.offer);
                intent.putExtra("telecom", true);
                intent.putExtra(CallActivity.EXTRA_AUTO_ANSWER, this.answered);
                intent.addFlags(335544320);
                ControlConnectionService.this.startActivity(intent);
            } catch (Throwable th) {
                OwnLog.log(ControlConnectionService.this, "Telecom", "permission screen launch failed: " + String.valueOf(th));
            }
        }

        void armRingTimeout() {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: app.control.launcher.ControlConnectionService$ControlConnection$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    ControlConnection.this.lambda$armRingTimeout$0();
                }
            }, 60000L);
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$armRingTimeout$0() {
            if (!this.answered && getState() == 2) {
                CallManager.recordMissedCall(ControlConnectionService.this, this.peerPub);
                setDisconnected(new DisconnectCause(5));
                destroy();
                TelecomCalls.LIVE.remove(this.callId);
            }
        }

        @Override // android.telecom.Connection
        public void onAnswer() {
            this.answered = true;
            setActive();
            startSessionHeadless();
        }

        @Override // android.telecom.Connection
        public void onAnswer(int i) {
            onAnswer();
        }

        @Override // android.telecom.Connection
        public void onHold() {
            setOnHold();
            CallSession.onTelecomHold(this.callId, true);
        }

        @Override // android.telecom.Connection
        public void onUnhold() {
            setActive();
            CallSession.onTelecomHold(this.callId, false);
        }

        @Override // android.telecom.Connection
        public void onReject() {
            CallSession.endFromTelecom(this.callId);
            CallManager.sendSignal(ControlConnectionService.this, this.callId, this.peerPub, "decline", "");
            CallManager.recordMissedCall(ControlConnectionService.this, this.peerPub);
            setDisconnected(new DisconnectCause(6));
            destroy();
            TelecomCalls.LIVE.remove(this.callId);
        }

        @Override // android.telecom.Connection
        public void onDisconnect() {
            if (!TelecomCalls.LOCAL_END.remove(this.callId)) {
                CallManager.sendSignal(ControlConnectionService.this, this.callId, this.peerPub, "end", "");
                CallSession.endFromTelecom(this.callId);
            }
            setDisconnected(new DisconnectCause(2));
            destroy();
            TelecomCalls.LIVE.remove(this.callId);
        }

        @Override // android.telecom.Connection
        public void onAbort() {
            onDisconnect();
        }

        @Override // android.telecom.Connection
        public void onCallAudioStateChanged(CallAudioState callAudioState) {
            try {
                CallSession.onTelecomAudioRoute(this.callId, callAudioState.getRoute() == 8);
            } catch (Throwable th) {
            }
        }

        @Override // android.telecom.Connection
        public void onMuteStateChanged(boolean z) {
            CallSession.onTelecomMute(this.callId, z);
        }
    }
}
