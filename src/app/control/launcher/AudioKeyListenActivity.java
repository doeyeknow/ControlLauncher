/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.IsoDep;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONObject;

public class AudioKeyListenActivity extends ThemedActivity {
    public static final String EXPECT_ANY = "any";
    public static final String EXPECT_CHANNEL = "channel";
    public static final String EXPECT_CONTACT = "contact";
    public static final String EXPECT_MESH = "mesh";
    public static final String EXTRA_EXPECT = "expect";
    public static final String EXTRA_MESSAGE = "message";
    public static final String EXTRA_TITLE = "title";
    private static final long LISTEN_TIMEOUT_MS = 30000;
    private static final int REQ_MIC = 7801;
    public static final String RESULT_TEXT = "audio_text";
    private Button againButton;
    private boolean awaitingAck;
    private boolean done;
    private int expectedSoundChannels;
    private AudioKeyPayload.SoundPackage heardPackage;
    private boolean heardPkgIncomplete;
    private ProgressBar levelBar;
    private boolean listening;
    private SoundPackageAssembler pendingAssembler;
    private AudioKeyPayload.Decoded pendingContact;
    private byte[] pendingContactPayload;
    private boolean readerArmed;
    private AudioKeyPayload.Decoded stagedInitiator;
    private byte[] stagedInitiatorPayload;
    private TextView status;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AudioKeyAudio.Listener listener = new AudioKeyAudio.Listener();
    private final ListenArm arm = new ListenArm();
    private String expect = EXPECT_ANY;
    private final List<ContactChannelShare.ChannelShare> receivedSoundChannels = new ArrayList();
    private final AudioKeyAudio.Player replyPlayer = new AudioKeyAudio.Player();
    private final Runnable timeout = new Runnable() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda6
        @Override // java.lang.Runnable
        public final void run() {
            AudioKeyListenActivity.this.lambda$new$3();
        }
    };
    private final Runnable ackTimeout = new Runnable() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda7
        @Override // java.lang.Runnable
        public final void run() {
            AudioKeyListenActivity.this.lambda$new$6();
        }
    };

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean nfcContactExchangeEnabled() {
        return EXPECT_CONTACT.equals(this.expect) || EXPECT_ANY.equals(this.expect);
    }

    @Override // app.control.launcher.ThemedActivity
    protected void onNfcTagDiscovered(Tag tag) {
        if (this.done) {
            return;
        }
        if (nfcContactExchangeEnabled()) {
            super.onNfcTagDiscovered(tag);
            return;
        }
        final IsoDep isoDep = IsoDep.get(tag);
        if (isoDep == null) {
            return;
        }
        new Thread(new Runnable() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                AudioKeyListenActivity.this.lambda$onNfcTagDiscovered$2(isoDep);
            }
        }).start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onNfcTagDiscovered$2(IsoDep isoDep) {
        try {
            isoDep.setTimeout(2000);
            isoDep.connect();
            byte[] bArrTransceive = isoDep.transceive(NfcArm.buildSelectApdu());
            isoDep.close();
            if (NfcArm.isArmResponse(bArrTransceive)) {
                runOnUiThread(new Runnable() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AudioKeyListenActivity.this.lambda$onNfcTagDiscovered$0();
                    }
                });
            } else if (NfcShare.isReadyResponse(bArrTransceive)) {
                runOnUiThread(new Runnable() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        AudioKeyListenActivity.this.lambda$onNfcTagDiscovered$1();
                    }
                });
            }
        } catch (Exception e) {
            try {
                isoDep.close();
            } catch (Exception e2) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onNfcTagDiscovered$0() {
        if (this.arm.tap()) {
            this.status.setText("Tap heard — listening for the sound…");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onNfcTagDiscovered$1() {
        this.arm.tap();
        this.status.setText("That phone can exchange a contact card — still listening for " + expectedName() + ".");
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // app.control.launcher.ThemedActivity
    /* JADX INFO: renamed from: onNfcExchangeResult */
    public void lambda$onNfcTagDiscovered$4(NfcExchangeClient.Result result) {
        if (this.done || result == null) {
            return;
        }
        if (result.status == 1 && result.presenterPayload != null) {
            NfcExchangeApplier.applyChannels(this, result.receivedChannels);
            NfcExchangeApplier.senderSideAfterSuccess(this, AudioKeyPayload.decode(result.presenterPayload), result.sentChannels);
            onHeard(result.presenterPayload);
        } else if (result.status == 2) {
            this.status.setText("Tap heard — the other phone needs a Control profile to exchange.");
        } else {
            if (result.status == 3) {
                return;
            }
            this.status.setText("Tap didn't exchange — keep the backs together and try again, or play the sound.");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$3() {
        if (this.done) {
            return;
        }
        if (this.pendingContact != null) {
            finishWithPendingContact();
            return;
        }
        this.arm.timeout();
        stopListening();
        this.status.setText("Nothing heard in 30 seconds. Make sure the other phone is playing, the phones are close, and the room is reasonably quiet — then listen again.");
        this.againButton.setVisibility(0);
    }

    public static Intent channelIntent(Context context) {
        Intent intent = new Intent(context, (Class<?>) AudioKeyListenActivity.class);
        intent.putExtra(EXTRA_EXPECT, EXPECT_CHANNEL);
        intent.putExtra("title", "Listen for a channel invite");
        intent.putExtra("message", "Ask the other phone to play the channel's join sound (Walkie page → Show join code, or the play button at the bottom of the radio). Hold the phones near each other in a reasonably quiet room.");
        return intent;
    }

    public static Intent contactIntent(Context context) {
        Intent intent = new Intent(context, (Class<?>) AudioKeyListenActivity.class);
        intent.putExtra(EXTRA_EXPECT, EXPECT_CONTACT);
        intent.putExtra("title", "Listen for a contact card");
        intent.putExtra("message", "Tap the phones back to back to exchange both cards automatically — or have them play the sound. While this screen listens, a heard card sound gets your reply card back automatically. Anyone who hears or records a sound can capture what it carries. Hold the phones near each other in a reasonably quiet room.");
        return intent;
    }

    public static Intent meshIntent(Context context) {
        Intent intent = new Intent(context, (Class<?>) AudioKeyListenActivity.class);
        intent.putExtra(EXTRA_EXPECT, EXPECT_MESH);
        intent.putExtra("title", "Join a mesh by sound");
        intent.putExtra("message", "Ask the phone hosting the mesh to play its mesh sound (Walkie page → Share mesh by sound). This phone joins the mesh named in the sound. Hold the phones near each other in a reasonably quiet room — or tap them back to back first, then play the sound.");
        return intent;
    }

    public static Intent anyIntent(Context context) {
        Intent intent = new Intent(context, (Class<?>) AudioKeyListenActivity.class);
        intent.putExtra(EXTRA_EXPECT, EXPECT_ANY);
        intent.putExtra("title", "Listen for a key");
        intent.putExtra("message", "For a contact card: tap the phones back to back to exchange both cards automatically. For a chat key, ask the other phone to play it. Hold the phones near each other in a reasonably quiet room.");
        return intent;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        String stringExtra = getIntent().getStringExtra(EXTRA_EXPECT);
        if (stringExtra != null) {
            this.expect = stringExtra;
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 24.0f), iDp, iDp);
        linearLayoutColumn.setGravity(1);
        setContentView(linearLayoutColumn);
        TextView textViewText = Ui.text(this, String.valueOf(getIntent().getStringExtra("title")), 22.0f, Ui.TEXT);
        textViewText.setGravity(17);
        linearLayoutColumn.addView(textViewText);
        TextView textViewBody = Ui.body(this, String.valueOf(getIntent().getStringExtra("message")));
        textViewBody.setGravity(17);
        linearLayoutColumn.addView(textViewBody, Ui.wrap(0, 10, 0, 0, this));
        this.levelBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.levelBar.setMax(1000);
        this.levelBar.setProgress(0);
        linearLayoutColumn.addView(this.levelBar, new LinearLayout.LayoutParams(-1, -2));
        this.status = Ui.text(this, "Listening…", 14.0f, Ui.DIM);
        this.status.setGravity(17);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 8, 0, 0, this));
        this.againButton = Ui.button(this, "Listen again", true);
        this.againButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AudioKeyListenActivity.this.lambda$onCreate$4(view);
            }
        });
        this.againButton.setVisibility(8);
        linearLayoutColumn.addView(this.againButton, Ui.wrap(0, 12, 0, 0, this));
        Button button = Ui.button(this, "Cancel", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AudioKeyListenActivity.this.lambda$onCreate$5(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 0, this));
        this.readerArmed = NfcAdapter.getDefaultAdapter(this) != null;
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, REQ_MIC);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$4(View view) {
        this.againButton.setVisibility(8);
        startListening();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$5(View view) {
        finish();
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == REQ_MIC) {
            if (iArr.length > 0 && iArr[0] == 0) {
                startListening();
            } else {
                this.status.setText("Microphone permission is needed to hear a key. Grant it in Settings → Apps → Control → Permissions, then try again.");
                Toast.makeText(this, "Microphone permission is needed to listen.", 1).show();
            }
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        if (!this.done && !this.listening && checkSelfPermission("android.permission.RECORD_AUDIO") == 0) {
            startListening();
        }
        if (this.listening) {
            refreshIdleStatus();
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.arm.disarm();
        this.awaitingAck = false;
        this.replyPlayer.stop();
        stopListening();
        super.onPause();
    }

    private void refreshIdleStatus() {
        if (!this.readerArmed) {
            this.status.setText("Listening…");
        } else if (EXPECT_CONTACT.equals(this.expect) || EXPECT_ANY.equals(this.expect)) {
            this.status.setText("Listening… Tap back to back to exchange cards, or play the sound.");
        } else {
            this.status.setText("Listening… You can also tap the phones back to back.");
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.awaitingAck = false;
        this.replyPlayer.stop();
        stopListening();
        super.onDestroy();
    }

    private void startListening() {
        if (this.listening || this.done) {
            return;
        }
        refreshIdleStatus();
        this.levelBar.setProgress(0);
        if (this.listener.start(new AudioKeyAudio.Listener.Cb() { // from class: app.control.launcher.AudioKeyListenActivity.1
            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onLevel(double d) {
                AudioKeyListenActivity.this.levelBar.setProgress((int) Math.round(d * 1000.0d));
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onFrame(byte[] bArr) {
                AudioKeyListenActivity.this.onHeard(bArr);
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onTypeHeard(int i) {
                if (i == 8) {
                    AudioKeyListenActivity.this.ui.removeCallbacks(AudioKeyListenActivity.this.timeout);
                    AudioKeyListenActivity.this.ui.postDelayed(AudioKeyListenActivity.this.timeout, 60000L);
                }
                if (AudioKeyPayload.isKnownKind(i)) {
                    AudioKeyListenActivity.this.status.setText("Hearing a " + AudioKeyPayload.kindName(i) + "…");
                    return;
                }
                AudioKeyListenActivity.this.status.setText("Hearing a packet type this version doesn't know — it will be ignored. Still listening…");
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onCrcError() {
                String str;
                TextView textView = AudioKeyListenActivity.this.status;
                if (AudioKeyListenActivity.this.pendingContact != null) {
                    str = "A channel key didn't come through clean — ask them to play it again. Still listening…";
                } else {
                    str = "That sound didn't come through clean — ask them to play it again. Still listening…";
                }
                textView.setText(str);
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onError(String str) {
                AudioKeyListenActivity.this.status.setText(str);
            }
        })) {
            this.arm.arm();
            this.listening = true;
            this.ui.postDelayed(this.timeout, LISTEN_TIMEOUT_MS);
        }
    }

    private void stopListening() {
        this.ui.removeCallbacks(this.timeout);
        this.ui.removeCallbacks(this.ackTimeout);
        if (this.listening) {
            this.listening = false;
            this.listener.stop();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onHeard(byte[] bArr) {
        String str;
        AudioKeyPayload.Decoded decodedDecode = AudioKeyPayload.decode(bArr);
        if (decodedDecode == null) {
            this.status.setText("Heard something that wasn't a Control key — still listening…");
            return;
        }
        boolean z = false;
        if (this.pendingContact != null) {
            if (decodedDecode.kind == 7) {
                if (this.pendingAssembler != null && this.pendingAssembler.accept(decodedDecode)) {
                    this.status.setText("Card heard — card file " + this.pendingAssembler.receivedCount() + " of " + this.pendingAssembler.expectedCount() + "…");
                }
                if (this.receivedSoundChannels.size() >= this.expectedSoundChannels) {
                    if (this.pendingAssembler == null || this.pendingAssembler.complete()) {
                        finishWithPendingContact();
                        return;
                    }
                    return;
                }
                return;
            }
            if (decodedDecode.kind == 2) {
                ContactChannelShare.ChannelShare channelShareFromAudioDecoded = ContactChannelShare.fromAudioDecoded(decodedDecode);
                if (channelShareFromAudioDecoded != null) {
                    Iterator<ContactChannelShare.ChannelShare> it = this.receivedSoundChannels.iterator();
                    while (it.hasNext()) {
                        if (it.next().channelId.equals(channelShareFromAudioDecoded.channelId)) {
                            z = true;
                            break;
                        }
                    }
                    if (!z) {
                        this.receivedSoundChannels.add(channelShareFromAudioDecoded);
                    }
                }
                this.status.setText("Card heard — " + this.receivedSoundChannels.size() + " of " + this.expectedSoundChannels + " channel keys heard…");
                if (this.receivedSoundChannels.size() >= this.expectedSoundChannels) {
                    if (this.pendingAssembler == null || this.pendingAssembler.complete()) {
                        finishWithPendingContact();
                        return;
                    }
                    return;
                }
                return;
            }
            this.status.setText("Card heard — still listening for " + this.expectedSoundChannels + " channel keys…");
            return;
        }
        if (!(EXPECT_ANY.equals(this.expect) || (EXPECT_CHANNEL.equals(this.expect) && decodedDecode.kind == 2) || ((EXPECT_CONTACT.equals(this.expect) && decodedDecode.kind == 1) || (EXPECT_MESH.equals(this.expect) && decodedDecode.kind == 4)))) {
            this.status.setText("That was a " + AudioKeyPayload.kindName(decodedDecode.kind) + " — still listening for " + expectedName() + ".");
            return;
        }
        if (decodedDecode.kind == 1 && decodedDecode.soundPackage != null) {
            this.heardPackage = decodedDecode.soundPackage;
            this.heardPkgIncomplete = false;
            NfcExchangeApplier.applySoundChannels(this, SoundCardPackage.sharesOf(this.heardPackage));
            if (SoundExchange.shouldAutoReply(decodedDecode, this.listening)) {
                stageAndReply(bArr, decodedDecode);
                return;
            } else {
                finishHeard(bArr, decodedDecode);
                return;
            }
        }
        if (decodedDecode.kind == 1 && (decodedDecode.soundChannelCount > 0 || decodedDecode.pkgCount > 0)) {
            this.pendingContactPayload = bArr;
            this.pendingContact = decodedDecode;
            this.expectedSoundChannels = decodedDecode.soundChannelCount;
            this.receivedSoundChannels.clear();
            this.pendingAssembler = decodedDecode.pkgCount > 0 ? new SoundPackageAssembler(decodedDecode.pkgId, decodedDecode.pkgCount) : null;
            this.heardPackage = null;
            this.heardPkgIncomplete = false;
            TextView textView = this.status;
            if (this.pendingAssembler != null) {
                str = "the rest of their card file…";
            } else {
                str = this.expectedSoundChannels + " channel keys…";
            }
            textView.setText("Card heard — listening for " + str);
            this.ui.removeCallbacks(this.timeout);
            this.ui.postDelayed(this.timeout, decodedDecode.pkgCount == 1 ? 60000L : (((long) decodedDecode.pkgCount) * WalkieMode.TEXT_MIN_RTT_MS) + 15000);
            return;
        }
        if (decodedDecode.kind == 1) {
            this.heardPackage = null;
            this.heardPkgIncomplete = false;
        }
        if (SoundExchange.shouldAutoReply(decodedDecode, this.listening)) {
            stageAndReply(bArr, decodedDecode);
        } else {
            finishHeard(bArr, decodedDecode);
        }
    }

    private void finishWithPendingContact() {
        AudioKeyPayload.SoundPackage soundPackage;
        if (this.pendingContact == null) {
            return;
        }
        byte[] bArr = this.pendingContactPayload;
        AudioKeyPayload.Decoded decoded = this.pendingContact;
        this.heardPackage = null;
        this.heardPkgIncomplete = false;
        if (this.pendingAssembler != null) {
            byte[] bArrVerifiedBytes = this.pendingAssembler.verifiedBytes();
            if (bArrVerifiedBytes == null) {
                soundPackage = null;
            } else {
                soundPackage = AudioKeyPayload.parseSoundPackage(bArrVerifiedBytes);
            }
            this.heardPackage = soundPackage;
            this.heardPkgIncomplete = this.heardPackage == null;
        }
        ArrayList arrayList = new ArrayList(this.receivedSoundChannels);
        arrayList.addAll(SoundCardPackage.sharesOf(this.heardPackage));
        NfcExchangeApplier.applySoundChannels(this, arrayList);
        this.pendingContactPayload = null;
        this.pendingContact = null;
        this.expectedSoundChannels = 0;
        this.receivedSoundChannels.clear();
        this.pendingAssembler = null;
        if (SoundExchange.shouldAutoReply(decoded, this.listening)) {
            stageAndReply(bArr, decoded);
        } else {
            finishHeard(bArr, decoded);
        }
    }

    private void stageAndReply(byte[] bArr, AudioKeyPayload.Decoded decoded) {
        this.stagedInitiatorPayload = bArr;
        this.stagedInitiator = decoded;
        JSONObject jSONObject = ContactCard.parse(SoundCardPackage.cardJsonText(decoded, this.heardPackage));
        if (jSONObject != null) {
            ContactCard.apply(this, jSONObject);
        }
        CardSync.enqueue(this, RelayKeys.b64Url(decoded.pub));
        stopListening();
        this.status.setText("Card heard — sending your reply…");
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.AudioKeyListenActivity$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                AudioKeyListenActivity.this.playReply();
            }
        }, 700L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void playReply() {
        if (this.done || this.stagedInitiator == null) {
            return;
        }
        short[] sArrBuildReplyPcm = buildReplyPcm();
        if (sArrBuildReplyPcm == null) {
            this.status.setText("Couldn't build the reply sound — exchange incomplete.");
            this.againButton.setVisibility(0);
        } else {
            this.replyPlayer.play(sArrBuildReplyPcm, new AudioKeyAudio.Player.Cb() { // from class: app.control.launcher.AudioKeyListenActivity.2
                @Override // app.control.launcher.AudioKeyAudio.Player.Cb
                public void onProgress(float f) {
                    AudioKeyListenActivity.this.levelBar.setProgress(Math.round(f * 1000.0f));
                }

                @Override // app.control.launcher.AudioKeyAudio.Player.Cb
                public void onDone() {
                    AudioKeyListenActivity.this.status.setText("Reply sent — listening for confirmation…");
                    AudioKeyListenActivity.this.listenForAck();
                }

                @Override // app.control.launcher.AudioKeyAudio.Player.Cb
                public void onError(String str) {
                    AudioKeyListenActivity.this.status.setText(str + " Exchange incomplete.");
                    AudioKeyListenActivity.this.againButton.setVisibility(0);
                }
            });
        }
    }

    private short[] buildReplyPcm() {
        SoundCardPackage.Built builtBuildSound = SoundCardPackage.buildSound(this, true);
        if (builtBuildSound == null) {
            return null;
        }
        return builtBuildSound.pcm();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$6() {
        if (this.done || !this.awaitingAck) {
            return;
        }
        this.awaitingAck = false;
        stopListening();
        this.status.setText("Reply sent, but the other phone didn't confirm — exchange incomplete. Try again closer or quieter.");
        this.againButton.setVisibility(0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void listenForAck() {
        this.awaitingAck = true;
        if (!this.listener.start(new AudioKeyAudio.Listener.Cb() { // from class: app.control.launcher.AudioKeyListenActivity.3
            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onLevel(double d) {
                AudioKeyListenActivity.this.levelBar.setProgress((int) Math.round(d * 1000.0d));
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onFrame(byte[] bArr) {
                AudioKeyListenActivity.this.onAckFrame(bArr);
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onTypeHeard(int i) {
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onCrcError() {
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onError(String str) {
                AudioKeyListenActivity.this.status.setText(str);
            }
        })) {
            this.awaitingAck = false;
            this.status.setText("Couldn't listen for confirmation — exchange incomplete.");
            this.againButton.setVisibility(0);
        } else {
            this.listening = true;
            this.ui.postDelayed(this.ackTimeout, SoundExchange.ACK_WINDOW_MS);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onAckFrame(byte[] bArr) {
        String str;
        if (!this.awaitingAck || this.stagedInitiator == null) {
            return;
        }
        if (!SoundExchange.ackMatches(AudioKeyPayload.decode(bArr), this.stagedInitiator.pub, RelayKeys.b64UrlDecode(Profile.relayPub(this)))) {
            return;
        }
        this.awaitingAck = false;
        this.ui.removeCallbacks(this.ackTimeout);
        TextView textView = this.status;
        if (this.heardPkgIncomplete) {
            str = "Exchange complete. Their photo and card details didn't come through clean; they'll sync by message.";
        } else {
            str = "Exchange complete.";
        }
        textView.setText(str);
        CardSync.enqueue(this, RelayKeys.b64Url(this.stagedInitiator.pub));
        finishHeard(this.stagedInitiatorPayload, this.stagedInitiator);
    }

    private void finishHeard(byte[] bArr, AudioKeyPayload.Decoded decoded) {
        this.done = true;
        this.arm.disarm();
        stopListening();
        OwnLog.log(this, "Key share", "Heard " + describe(decoded) + ", origin UI");
        if (this.heardPkgIncomplete) {
            Toast.makeText(this, "Card saved. Their photo and details didn't come through clean; they'll sync by message.", 1).show();
        }
        Intent intent = new Intent();
        intent.putExtra(RESULT_TEXT, SoundCardPackage.cardJsonText(decoded, this.heardPackage));
        setResult(-1, intent);
        finish();
    }

    private String expectedName() {
        if (EXPECT_CHANNEL.equals(this.expect)) {
            return "a channel invite";
        }
        if (EXPECT_CONTACT.equals(this.expect)) {
            return "a contact card";
        }
        return EXPECT_MESH.equals(this.expect) ? "a mesh invite" : "a key";
    }

    private static String describe(AudioKeyPayload.Decoded decoded) {
        String str;
        switch (decoded.kind) {
            case 1:
                String str2 = decoded.name;
                if (decoded.soundChannelCount > 0) {
                    str = " with " + decoded.soundChannelCount + " channel keys";
                } else {
                    str = "";
                }
                return "contact card for " + str2 + str;
            case 2:
                return "channel invite for Channel " + decoded.number;
            case 3:
                return "chat key for " + decoded.name;
            case 4:
                return "mesh invite for " + decoded.channelName + " via " + (decoded.road == 2 ? "LAN" : "Wi-Fi Direct");
            default:
                return "key";
        }
    }
}
