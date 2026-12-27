/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.UUID;
import org.webrtc.EglBase;
import org.webrtc.RendererCommon;
import org.webrtc.SurfaceViewRenderer;

public class CallActivity extends ThemedActivity implements CallSession.Ui {
    public static final String EXTRA_AUTO_ANSWER = "auto_answer";
    public static final String EXTRA_CALL_ID = "call_id";
    public static final String EXTRA_OFFER = "offer_payload";
    public static final String EXTRA_OUTGOING = "outgoing";
    public static final String EXTRA_PEER_NAME = "peer_name";
    public static final String EXTRA_PEER_PUB = "peer_pub";
    public static final String EXTRA_TELECOM = "telecom";
    public static final String EXTRA_VIDEO = "video";
    private boolean autoAnswer;
    private LinearLayout controls;
    private boolean finishingFromSession;
    private SurfaceViewRenderer localView;
    private boolean outgoing;
    private SurfaceViewRenderer remoteView;
    private CallSession session;
    private TextView status;
    private boolean telecom;
    private boolean video;
    private String peerPub = "";
    private String peerName = "";
    private String callId = "";
    private String offerPayload = "";

    public static void endFromTelecom(String str) {
        CallSession.endFromTelecom(str);
    }

    public static void onTelecomAudioRoute(String str, boolean z) {
        CallSession.onTelecomAudioRoute(str, z);
    }

    public static void onTelecomMute(String str, boolean z) {
        CallSession.onTelecomMute(str, z);
    }

    public static boolean inCall() {
        return CallSession.inCall();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        try {
            this.peerPub = getIntent().getStringExtra("peer_pub");
            this.peerName = getIntent().getStringExtra("peer_name");
            this.video = getIntent().getBooleanExtra("video", false);
            this.outgoing = getIntent().getBooleanExtra("outgoing", true);
            this.callId = getIntent().getStringExtra("call_id");
            this.offerPayload = getIntent().getStringExtra("offer_payload");
            this.telecom = getIntent().getBooleanExtra("telecom", false);
            this.autoAnswer = getIntent().getBooleanExtra(EXTRA_AUTO_ANSWER, false);
            if (this.peerPub == null) {
                this.peerPub = "";
            }
            if (this.peerName == null || this.peerName.isEmpty()) {
                this.peerName = "Control user";
            }
            if (this.callId == null || this.callId.isEmpty()) {
                this.callId = UUID.randomUUID().toString();
            }
        } catch (Throwable th) {
        }
        this.session = CallSession.activeFor(this.callId);
        buildUi();
        if (this.session != null) {
            attach();
        } else {
            requestMediaPermissions();
        }
    }

    private void attach() {
        if (this.session == null) {
            return;
        }
        this.session.attachUi(this, this.remoteView, this.localView);
        onState();
    }

    private void buildUi() {
        String str;
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Ui.BG);
        try {
            EglBase.Context contextSharedEglContext = CallSession.sharedEglContext();
            this.remoteView = new SurfaceViewRenderer(this);
            this.remoteView.init(contextSharedEglContext, (RendererCommon.RendererEvents) null);
            this.remoteView.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL);
            frameLayout.addView(this.remoteView, new FrameLayout.LayoutParams(-1, -1));
            this.localView = new SurfaceViewRenderer(this);
            this.localView.init(contextSharedEglContext, (RendererCommon.RendererEvents) null);
            this.localView.setMirror(true);
            FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(Ui.dp(this, 120.0f), Ui.dp(this, 160.0f));
            layoutParams.gravity = 8388661;
            layoutParams.setMargins(0, Ui.dp(this, 16.0f), Ui.dp(this, 16.0f), 0);
            frameLayout.addView(this.localView, layoutParams);
        } catch (Throwable th) {
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 12.0f), iDp, Ui.dp(this, 20.0f));
        linearLayoutColumn.addView(Ui.screenTitle(this, (this.video ? "Video call — " : "Voice call — ") + this.peerName));
        this.status = Ui.text(this, this.outgoing ? "Calling…" : "Incoming call", 15.0f, Ui.DIM);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 6, 0, 0, this));
        if (this.telecom) {
            if (this.video) {
                str = "The stock phone app can't show this video, so it opens here when you tap the call notification. Closing this screen returns to the stock in-call UI; the call keeps running.";
            } else {
                str = "Controls are in the stock phone app. Closing this screen returns there; the call keeps running.";
            }
            linearLayoutColumn.addView(Ui.body(this, str), Ui.wrap(0, 6, 0, 0, this));
        }
        this.controls = new LinearLayout(this);
        this.controls.setOrientation(0);
        linearLayoutColumn.addView(this.controls, Ui.wrap(0, 12, 0, 0, this));
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(-1, -2);
        layoutParams2.gravity = 80;
        frameLayout.addView(linearLayoutColumn, layoutParams2);
        setContentView(frameLayout);
        showControls();
    }

    @Override // app.control.launcher.CallSession.Ui
    public void onState() {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                CallActivity.this.lambda$onState$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onState$0() {
        if (this.session == null) {
            return;
        }
        if (this.status != null) {
            this.status.setText(this.session.status);
        }
        showControls();
        if (this.session.ended && !this.finishingFromSession) {
            this.finishingFromSession = true;
            new Handler(getMainLooper()).postDelayed(new Runnable() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    CallActivity.this.finish();
                }
            }, WalkieMode.TEXT_MIN_RTT_MS);
        }
    }

    private void showControls() {
        if (this.controls == null) {
            return;
        }
        this.controls.removeAllViews();
        boolean z = this.session != null && this.session.answered;
        if (!this.outgoing && !z && !this.autoAnswer) {
            Button button = Ui.button(this, "Answer", true);
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    CallActivity.this.lambda$showControls$1(view);
                }
            });
            this.controls.addView(button, weight());
            Button button2 = Ui.button(this, "Decline", false);
            button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    CallActivity.this.lambda$showControls$2(view);
                }
            });
            this.controls.addView(button2, weight());
            return;
        }
        Button button3 = Ui.button(this, this.session != null && this.session.muted ? "Unmute" : "Mute", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CallActivity.this.lambda$showControls$3(view);
            }
        });
        this.controls.addView(button3, weight());
        Button button4 = Ui.button(this, this.session != null && this.session.speaker ? "Earpiece" : "Speaker", false);
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CallActivity.this.lambda$showControls$4(view);
            }
        });
        this.controls.addView(button4, weight());
        if (this.video) {
            Button button5 = Ui.button(this, "Video on/off", false);
            button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    CallActivity.this.lambda$showControls$5(view);
                }
            });
            this.controls.addView(button5, weight());
        }
        Button button6 = Ui.button(this, "End call", true);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.CallActivity$$ExternalSyntheticLambda5
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CallActivity.this.lambda$showControls$6(view);
            }
        });
        this.controls.addView(button6, weight());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControls$1(View view) {
        ensureSession(true);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControls$2(View view) {
        if (this.session != null) {
            this.session.decline();
        } else {
            CallManager.sendSignal(this, this.callId, this.peerPub, "decline", "");
            finish();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControls$3(View view) {
        if (this.session != null) {
            this.session.setMuted(!this.session.muted);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControls$4(View view) {
        if (this.session != null) {
            this.session.toggleSpeaker();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControls$5(View view) {
        if (this.session != null) {
            this.session.toggleVideo();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$showControls$6(View view) {
        if (this.session == null) {
            finish();
        } else {
            this.session.endLocal();
        }
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this, 4.0f), 0, Ui.dp(this, 4.0f), 0);
        return layoutParams;
    }

    private void requestMediaPermissions() {
        try {
            ArrayList arrayList = new ArrayList();
            if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
                arrayList.add("android.permission.RECORD_AUDIO");
            }
            if (this.video && checkSelfPermission("android.permission.CAMERA") != 0) {
                arrayList.add("android.permission.CAMERA");
            }
            if (!arrayList.isEmpty()) {
                requestPermissions((String[]) arrayList.toArray(new String[0]), 8804);
                return;
            }
        } catch (Throwable th) {
        }
        ensureSession(this.autoAnswer || this.outgoing);
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        ensureSession(this.autoAnswer || this.outgoing);
    }

    private void ensureSession(boolean z) {
        if (this.session == null) {
            this.session = CallSession.start(this, this.callId, this.peerPub, this.peerName, this.video, this.outgoing, this.offerPayload, this.telecom, z && !this.outgoing);
            attach();
        } else if (z && !this.outgoing) {
            this.session.answer();
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.session != null) {
            this.session.detachUi(this);
            if (!this.session.telecom && !this.session.ended && isFinishing()) {
                this.session.endLocal();
            }
        }
        try {
            if (this.remoteView != null) {
                this.remoteView.release();
            }
        } catch (Throwable th) {
        }
        try {
            if (this.localView != null) {
                this.localView.release();
            }
        } catch (Throwable th2) {
        }
        super.onDestroy();
    }
}
