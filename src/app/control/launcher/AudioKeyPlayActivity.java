/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONObject;

public class AudioKeyPlayActivity extends ThemedActivity {
    public static final String EXTRA_AUDIT = "audit";
    public static final String EXTRA_MESSAGE = "message";
    public static final String EXTRA_PAYLOAD = "payload";
    public static final String EXTRA_RECIPIENT_PUB = "recipient_pub";
    public static final String EXTRA_TITLE = "title";
    private static final int REQ_MIC = 7802;
    private boolean awaitingReply;
    private boolean contactPayload;
    private int expectedReplyChannels;
    private short[] fastPcm;
    private TextView howText;
    private byte[] payloadBytes;
    private Button playButton;
    private AudioKeyAudio.Player player;
    private ProgressBar progress;
    private SoundPackageAssembler replyAssembler;
    private AudioKeyPayload.Decoded replyContact;
    private byte[] replyContactPayload;
    private boolean replyListening;
    private boolean replyPkgIncomplete;
    private TextView status;
    private String auditLabel = "";
    private String recipientPub = "";
    private final AudioKeyAudio.Listener replyListener = new AudioKeyAudio.Listener();
    private final List<ContactChannelShare.ChannelShare> receivedReplyChannels = new ArrayList();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable replyTimeout = new Runnable() { // from class: app.control.launcher.AudioKeyPlayActivity$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            AudioKeyPlayActivity.this.lambda$new$2();
        }
    };
    private final Runnable nfcPoll = new Runnable() { // from class: app.control.launcher.AudioKeyPlayActivity.4
        @Override // java.lang.Runnable
        public void run() {
            byte[] bArrTakeCompletion = NfcShare.takeCompletion();
            if (bArrTakeCompletion != null) {
                AudioKeyPayload.Decoded decodedDecode = AudioKeyPayload.decode(bArrTakeCompletion);
                AudioKeyPlayActivity.this.status.setText("Contacts exchanged — " + ((decodedDecode == null || decodedDecode.name == null || decodedDecode.name.trim().isEmpty()) ? "the other phone" : decodedDecode.name.trim()) + " saved. You can tap Done.");
            }
            AudioKeyPlayActivity.this.ui.postDelayed(this, 300L);
        }
    };

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    public static Intent channelIntent(Context context, JSONObject jSONObject) {
        String str;
        boolean zIsPrivate = Profile.isPrivate(jSONObject);
        byte[] bArrChannelForSound = AudioKeyPayload.channelForSound(jSONObject.optInt(SubscriptionService.EXTRA_NUMBER), zIsPrivate, jSONObject.optString(AnnotatedPrivateKey.LABEL, ""), jSONObject.optString("key", ""));
        Intent intent = new Intent(context, (Class<?>) AudioKeyPlayActivity.class);
        intent.putExtra("title", Profile.slotDisplayName(jSONObject));
        if (zIsPrivate) {
            str = "This sound IS the key — anyone who hears or records it can capture the key and join this channel. The high-pitched share sound is not inaudible and not secure: most people will hear it. Play it like a key, not like a link.\n\nThe other phone listens from the Walkie page (Listen for invite) or the Channels screen, and lands tuned and ready to talk.\n\nWhat the key does: on Wi-Fi mesh, Bluetooth and LAN the key itself admits and encrypts — no key, no join. On the internet road this channel rides the Control relay: this sound joins the local channel, and relay admission comes from a member's chat invite (it adds them automatically) or manual add. Bursts and texts are sealed with this channel key — the relay stores ciphertext only and never sees the key.";
        } else {
            str = "This sound carries the channel number and label so another Control phone lands on the same open channel. An open channel has no key — anyone nearby on this number can join, like a real radio.";
        }
        intent.putExtra("message", str);
        intent.putExtra(EXTRA_PAYLOAD, bArrChannelForSound);
        intent.putExtra(EXTRA_AUDIT, "Channel join sound for " + Profile.slotDisplayName(jSONObject) + " (" + Profile.slotIdentity(jSONObject) + ")");
        return intent;
    }

    public static Intent myCardIntent(Context context) {
        byte[] bArrContact = AudioKeyPayload.contact(Profile.displayName(context), Profile.relayPub(context), Profile.cardDmKey(context), Profile.encPub(context));
        Intent intent = new Intent(context, (Class<?>) AudioKeyPlayActivity.class);
        intent.putExtra("title", "Your contact card — " + Profile.displayName(context));
        intent.putExtra("message", "Whoever hears this gets your relay public key and a DM key for messaging you — no account, no server holding your contacts. The card carries a key, so share it like one.\n\nTap the phones back to back to exchange both cards automatically — from any Control screen — or play the sound. If you pick channels below and play the sound, those channel keys ride in the sound and anyone who hears or records it can capture them.\n\nYour card shares: name, keys, " + Profile.cardDetails(context).summary() + ". An NFC tap carries the details; a sound syncs them by sealed message after the exchange.");
        intent.putExtra(EXTRA_PAYLOAD, bArrContact);
        intent.putExtra(EXTRA_AUDIT, "Contact card for " + Profile.displayName(context));
        return intent;
    }

    public static Intent exchangeCardIntent(Context context, String str, String str2) {
        byte[] bArrContact = AudioKeyPayload.contact(Profile.displayName(context), Profile.relayPub(context), str2, Profile.encPub(context));
        Intent intent = new Intent(context, (Class<?>) AudioKeyPlayActivity.class);
        intent.putExtra("title", "Exchange card for " + str);
        intent.putExtra("message", "Tap the phones back to back and the cards exchange automatically — or play the sound. The exchange gives them your relay key and the DM key for the two of you — after that you can message each other from Chat, no accounts anywhere. If you pick channels below and play the sound, those channel keys ride in the sound and anyone who hears or records it can capture them.");
        String strRecipientPubFor = recipientPubFor(context, str, str2);
        if (!strRecipientPubFor.isEmpty()) {
            intent.putExtra(EXTRA_RECIPIENT_PUB, strRecipientPubFor);
        }
        intent.putExtra(EXTRA_PAYLOAD, bArrContact);
        intent.putExtra(EXTRA_AUDIT, "Exchange card for " + str);
        return intent;
    }

    private static String recipientPubFor(Context context, String str, String str2) {
        String str3 = "";
        for (JSONObject jSONObject : Profile.contactList(context)) {
            String strOptString = jSONObject.optString("relayKey", "");
            if (RelayMembership.isRelayPub(strOptString)) {
                if (str2 != null && !str2.isEmpty() && str2.equals(jSONObject.optString("dmKey", ""))) {
                    return strOptString;
                }
                if (str != null && str.equalsIgnoreCase(jSONObject.optString(FinderChrome.SORT_NAME, ""))) {
                    str3 = strOptString;
                }
            }
        }
        return str3;
    }

    public static Intent meshIntent(Context context, int i, String str, String str2, String str3, String str4, boolean z) {
        byte[] bArrMesh = AudioKeyPayload.mesh(i, str, str2, str3, str4, z);
        boolean z2 = i == 2;
        Intent intent = new Intent(context, (Class<?>) AudioKeyPlayActivity.class);
        intent.putExtra("title", "Mesh sound — " + str4);
        intent.putExtra("message", "This sound tells another Control phone how to join this mesh (" + (z2 ? "same Wi-Fi network" : "Wi-Fi Direct group") + ", channel " + str4 + "). The other phone listens from the Walkie page (Join by sound) and joins the mesh named in the sound." + (z2 ? "" : "\n\nWi-Fi Direct still needs one system tap: when the other phone asks to connect, accept it on this phone. That tap is Android's, not Control's.") + (z ? "\n\nThis channel is keyed — the other phone needs the channel invite first, or the mesh will turn it away at the door." : ""));
        intent.putExtra(EXTRA_PAYLOAD, bArrMesh);
        intent.putExtra(EXTRA_AUDIT, "Mesh join sound for " + str4 + " via " + (z2 ? "LAN" : "Wi-Fi Direct"));
        return intent;
    }

    public static Intent chatKeyIntent(Context context, String str, String str2) {
        byte[] bArrChatForSound = AudioKeyPayload.chatForSound(str, str2);
        Intent intent = new Intent(context, (Class<?>) AudioKeyPlayActivity.class);
        intent.putExtra("title", "Chat key — " + str);
        intent.putExtra("message", "This sound IS the chat key: whoever hears it can read everything sealed with it. Relay admission still needs a member's chat invite (it adds them automatically) or manual add.\n\nThe other phone listens from Chat (Listen).");
        intent.putExtra(EXTRA_PAYLOAD, bArrChatForSound);
        intent.putExtra(EXTRA_AUDIT, "Chat key for " + str);
        return intent;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        String str;
        super.onCreate(bundle);
        this.payloadBytes = getIntent().getByteArrayExtra(EXTRA_PAYLOAD);
        this.auditLabel = getIntent().getStringExtra(EXTRA_AUDIT);
        if (this.auditLabel == null) {
            this.auditLabel = "";
        }
        String stringExtra = getIntent().getStringExtra(EXTRA_RECIPIENT_PUB);
        if (stringExtra == null) {
            stringExtra = "";
        }
        this.recipientPub = stringExtra;
        if (this.payloadBytes == null || this.payloadBytes.length == 0) {
            Toast.makeText(this, "Couldn't build the sound — the key is missing.", 1).show();
            finish();
            return;
        }
        this.contactPayload = (this.payloadBytes[0] & 255) == 1;
        this.fastPcm = buildSoundPcm();
        if (this.fastPcm == null) {
            Toast.makeText(this, "Couldn't build the sound.", 1).show();
            finish();
            return;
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
        boolean z = this.contactPayload;
        this.howText = Ui.body(this, "");
        this.howText.setGravity(17);
        linearLayoutColumn.addView(this.howText, Ui.wrap(0, 14, 0, 0, this));
        refreshHowText();
        this.progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        this.progress.setMax(1000);
        this.progress.setProgress(0);
        linearLayoutColumn.addView(this.progress, new LinearLayout.LayoutParams(-1, -2));
        if (z) {
            str = "Ready — tap back to back to exchange automatically. Or play the high-pitched share sound.";
        } else {
            str = "Ready — play the high-pitched share sound.";
        }
        this.status = Ui.text(this, str, 14.0f, Ui.DIM);
        this.status.setGravity(17);
        linearLayoutColumn.addView(this.status, Ui.wrap(0, 8, 0, 0, this));
        if (z) {
            addChannelSelection(linearLayoutColumn);
        }
        this.playButton = Ui.button(this, "Play high-pitched share sound", true);
        this.playButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AudioKeyPlayActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AudioKeyPlayActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(this.playButton, Ui.wrap(0, 12, 0, 0, this));
        Button button = Ui.button(this, "Done", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.AudioKeyPlayActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                AudioKeyPlayActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 8, 0, 0, this));
        this.player = new AudioKeyAudio.Player();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        play();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        finish();
    }

    private static String durationText(int i) {
        return i < 1000 ? "under a second" : String.format(Locale.US, "about %.1f seconds", Double.valueOf(((double) i) / 1000.0d));
    }

    private SoundCardPackage.Built soundBuilt() {
        if (this.contactPayload) {
            return SoundCardPackage.buildSound(this, false);
        }
        return null;
    }

    private int soundDurationMs() {
        if (!this.contactPayload) {
            return AudioModem.airTimeFastMs(this.payloadBytes);
        }
        SoundCardPackage.Built builtSoundBuilt = soundBuilt();
        if (builtSoundBuilt == null) {
            return 0;
        }
        return builtSoundBuilt.durationMs();
    }

    private void refreshHowText() {
        String str;
        if (this.howText == null) {
            return;
        }
        String strDurationText = durationText(soundDurationMs());
        TextView textView = this.howText;
        if (this.contactPayload) {
            str = "Tap back to back to exchange automatically (picked channels stay sealed). Or play the high-pitched share sound (" + strDurationText + " for the whole card — photo, websites, notes, and picked channels included; Control 1.94+ on both phones; this phone still hears older Control sounds).";
        } else {
            str = "Play the high-pitched share sound (" + strDurationText + "). It needs Control 1.94 or newer on the listening phone; this phone still hears older Control sounds.";
        }
        textView.setText(str);
    }

    private short[] buildSoundPcm() {
        if (!this.contactPayload) {
            return AudioModem.encodeFast(this.payloadBytes);
        }
        SoundCardPackage.Built builtSoundBuilt = soundBuilt();
        if (builtSoundBuilt == null) {
            return null;
        }
        return builtSoundBuilt.pcm();
    }

    private void play() {
        this.fastPcm = buildSoundPcm();
        if (this.fastPcm == null) {
            this.status.setText("Couldn't build the sound.");
            return;
        }
        this.playButton.setEnabled(false);
        this.progress.setProgress(0);
        this.status.setText("Playing… hold the phones near each other.");
        this.player.play(this.fastPcm, new AudioKeyAudio.Player.Cb() { // from class: app.control.launcher.AudioKeyPlayActivity.1
            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onProgress(float f) {
                AudioKeyPlayActivity.this.progress.setProgress(Math.round(f * 1000.0f));
            }

            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onDone() {
                AudioKeyPlayActivity.this.progress.setProgress(1000);
                AudioKeyPlayActivity.this.playButton.setText("Play high-pitched share sound again");
                if (AudioKeyPlayActivity.this.contactPayload) {
                    NfcExchangeApplier.senderSideForSound(AudioKeyPlayActivity.this, AudioKeyPlayActivity.this.recipientPub, NfcChannelSelection.selectedChannels(AudioKeyPlayActivity.this));
                    OwnLog.log(AudioKeyPlayActivity.this, "Key share", "Played " + AudioKeyPlayActivity.this.auditLabel + " (high-pitched share sound), origin UI");
                    AudioKeyPlayActivity.this.startReplyListen();
                    return;
                }
                AudioKeyPlayActivity.this.status.setText("Played. If the other phone missed it, play it again.");
                AudioKeyPlayActivity.this.playButton.setEnabled(true);
                OwnLog.log(AudioKeyPlayActivity.this, "Key share", "Played " + AudioKeyPlayActivity.this.auditLabel + " (high-pitched share sound), origin UI");
            }

            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onError(String str) {
                AudioKeyPlayActivity.this.status.setText(str);
                AudioKeyPlayActivity.this.playButton.setEnabled(true);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2() {
        if (this.awaitingReply) {
            if (this.replyContact != null) {
                this.replyPkgIncomplete = (this.replyAssembler == null || this.replyAssembler.complete()) ? false : true;
                completeReplyExchange();
            } else {
                this.awaitingReply = false;
                stopReplyListen();
                this.status.setText("Reply not heard — try again closer or quieter.");
                this.playButton.setEnabled(true);
            }
        }
    }

    private boolean replyPackageDone() {
        return this.replyAssembler == null || this.replyAssembler.complete();
    }

    private void maybeCompleteReply() {
        if (this.receivedReplyChannels.size() >= this.expectedReplyChannels && replyPackageDone()) {
            completeReplyExchange();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startReplyListen() {
        this.awaitingReply = true;
        this.replyContactPayload = null;
        this.replyContact = null;
        this.expectedReplyChannels = 0;
        this.receivedReplyChannels.clear();
        this.replyAssembler = null;
        this.replyPkgIncomplete = false;
        this.status.setText("Played. Listening for their reply…");
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, REQ_MIC);
        } else {
            this.ui.postDelayed(new AudioKeyPlayActivity$$ExternalSyntheticLambda1(this), 600L);
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == REQ_MIC && this.awaitingReply) {
            if (iArr.length > 0 && iArr[0] == 0) {
                this.ui.postDelayed(new AudioKeyPlayActivity$$ExternalSyntheticLambda1(this), 600L);
                return;
            }
            this.awaitingReply = false;
            this.status.setText("Microphone permission is needed to hear the reply. Grant it, then play again.");
            this.playButton.setEnabled(true);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void beginReplyListen() {
        if (!this.awaitingReply || this.replyListening) {
            return;
        }
        if (!this.replyListener.start(new AudioKeyAudio.Listener.Cb() { // from class: app.control.launcher.AudioKeyPlayActivity.2
            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onLevel(double d) {
                AudioKeyPlayActivity.this.progress.setProgress((int) Math.round(d * 1000.0d));
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onFrame(byte[] bArr) {
                AudioKeyPlayActivity.this.onReplyFrame(bArr);
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onTypeHeard(int i) {
                if (i == 8) {
                    AudioKeyPlayActivity.this.ui.removeCallbacks(AudioKeyPlayActivity.this.replyTimeout);
                    AudioKeyPlayActivity.this.ui.postDelayed(AudioKeyPlayActivity.this.replyTimeout, 60000L);
                }
                if (AudioKeyPayload.isKnownKind(i)) {
                    AudioKeyPlayActivity.this.status.setText("Hearing a " + AudioKeyPayload.kindName(i) + "…");
                }
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onCrcError() {
                AudioKeyPlayActivity.this.status.setText("A reply sound didn't come through clean — still listening…");
            }

            @Override // app.control.launcher.AudioKeyAudio.Listener.Cb
            public void onError(String str) {
                AudioKeyPlayActivity.this.status.setText(str);
            }
        })) {
            this.awaitingReply = false;
            this.playButton.setEnabled(true);
        } else {
            this.replyListening = true;
            this.status.setText("Listening for their reply…");
            this.ui.postDelayed(this.replyTimeout, 20000L);
        }
    }

    private void stopReplyListen() {
        this.ui.removeCallbacks(this.replyTimeout);
        if (this.replyListening) {
            this.replyListening = false;
            this.replyListener.stop();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onReplyFrame(byte[] bArr) {
        AudioKeyPayload.Decoded decodedDecode;
        if (this.awaitingReply && (decodedDecode = AudioKeyPayload.decode(bArr)) != null) {
            boolean z = true;
            if (this.replyContact != null) {
                if (decodedDecode.kind == 7) {
                    if (this.replyAssembler != null && this.replyAssembler.accept(decodedDecode)) {
                        this.status.setText("Reply card heard — card file " + this.replyAssembler.receivedCount() + " of " + this.replyAssembler.expectedCount() + "…");
                    }
                    maybeCompleteReply();
                    return;
                }
                if (decodedDecode.kind == 2) {
                    ContactChannelShare.ChannelShare channelShareFromAudioDecoded = ContactChannelShare.fromAudioDecoded(decodedDecode);
                    if (channelShareFromAudioDecoded != null) {
                        Iterator<ContactChannelShare.ChannelShare> it = this.receivedReplyChannels.iterator();
                        do {
                            if (!it.hasNext()) {
                                z = false;
                                break;
                            }
                        } while (!it.next().channelId.equals(channelShareFromAudioDecoded.channelId));
                        if (!z) {
                            this.receivedReplyChannels.add(channelShareFromAudioDecoded);
                        }
                    }
                    this.status.setText("Reply card heard — " + this.receivedReplyChannels.size() + " of " + this.expectedReplyChannels + " channel keys heard…");
                    maybeCompleteReply();
                    return;
                }
                return;
            }
            if (!SoundExchange.isReply(decodedDecode)) {
                this.status.setText("Heard a card that wasn't a reply — still listening…");
                return;
            }
            this.replyContactPayload = bArr;
            this.replyContact = decodedDecode;
            this.expectedReplyChannels = decodedDecode.soundChannelCount;
            this.receivedReplyChannels.clear();
            this.replyAssembler = decodedDecode.pkgCount > 0 ? new SoundPackageAssembler(decodedDecode.pkgId, decodedDecode.pkgCount) : null;
            this.replyPkgIncomplete = false;
            if (this.replyAssembler != null) {
                this.ui.removeCallbacks(this.replyTimeout);
                this.ui.postDelayed(this.replyTimeout, decodedDecode.pkgCount == 1 ? 60000L : (((long) decodedDecode.pkgCount) * WalkieMode.TEXT_MIN_RTT_MS) + 15000);
            }
            if (this.expectedReplyChannels == 0 && replyPackageDone()) {
                completeReplyExchange();
            } else {
                this.status.setText("Reply card heard — listening for " + (this.replyAssembler != null ? "the rest of their card file…" : this.expectedReplyChannels + " channel keys…"));
            }
        }
    }

    private void completeReplyExchange() {
        String str;
        if (this.replyContact == null) {
            return;
        }
        this.awaitingReply = false;
        stopReplyListen();
        AudioKeyPayload.SoundPackage soundPackage = this.replyContact.soundPackage;
        if (soundPackage == null && this.replyAssembler != null) {
            byte[] bArrVerifiedBytes = this.replyAssembler.verifiedBytes();
            soundPackage = bArrVerifiedBytes == null ? null : AudioKeyPayload.parseSoundPackage(bArrVerifiedBytes);
            if (soundPackage == null) {
                this.replyPkgIncomplete = true;
            }
        }
        JSONObject jSONObject = ContactCard.parse(SoundCardPackage.cardJsonText(this.replyContact, soundPackage));
        String strApply = jSONObject == null ? null : ContactCard.apply(this, jSONObject);
        ArrayList arrayList = new ArrayList(this.receivedReplyChannels);
        arrayList.addAll(SoundCardPackage.sharesOf(soundPackage));
        NfcExchangeApplier.applySoundChannels(this, arrayList);
        NfcExchangeApplier.senderSideForSound(this, RelayKeys.b64Url(this.replyContact.pub), NfcChannelSelection.selectedChannels(this));
        CardSync.enqueue(this, RelayKeys.b64Url(this.replyContact.pub));
        String strTrim = (this.replyContact.name == null || this.replyContact.name.trim().isEmpty()) ? "the other phone" : this.replyContact.name.trim();
        if (strApply != null && strApply.contains("saved")) {
            str = "Exchange complete — " + strTrim + " saved.";
        } else {
            str = "Reply heard, but the card couldn't be filed.";
        }
        if (this.replyPkgIncomplete) {
            str = str + " Their photo and card details didn't come through clean; they'll sync by message.";
        }
        this.status.setText(str);
        this.playButton.setEnabled(true);
        OwnLog.log(this, "Key share", "Heard reply contact card for " + strTrim + ", origin UI");
        byte[] bArrAck = AudioKeyPayload.ack(RelayKeys.b64UrlDecode(Profile.relayPub(this)), this.replyContact.pub);
        final short[] sArrEncodeFast = bArrAck == null ? null : AudioModem.encodeFast(bArrAck);
        this.replyContactPayload = null;
        this.replyContact = null;
        if (sArrEncodeFast == null) {
            return;
        }
        this.ui.postDelayed(new Runnable() { // from class: app.control.launcher.AudioKeyPlayActivity$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                AudioKeyPlayActivity.this.lambda$completeReplyExchange$3(sArrEncodeFast);
            }
        }, 500L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$completeReplyExchange$3(short[] sArr) {
        this.player.play(sArr, new AudioKeyAudio.Player.Cb() { // from class: app.control.launcher.AudioKeyPlayActivity.3
            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onProgress(float f) {
            }

            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onDone() {
            }

            @Override // app.control.launcher.AudioKeyAudio.Player.Cb
            public void onError(String str) {
            }
        });
    }

    private void addChannelSelection(LinearLayout linearLayout) {
        String str;
        List<ContactChannelShare.ChannelShare> listPrivateChannels = NfcChannelSelection.privateChannels(this);
        if (listPrivateChannels.isEmpty()) {
            str = "No private walkie channels to share.";
        } else {
            str = "Share private channels with this contact — picked channels join automatically on their phone. By NFC tap they stay sealed. If you play the sound, the picked channel keys ride in the sound: anyone who hears or records it can capture them. The high-pitched share sound is not inaudible and not secure: most people will hear it. Keys ride only for channels you pick here.";
        }
        TextView textViewBody = Ui.body(this, str);
        textViewBody.setGravity(17);
        linearLayout.addView(textViewBody, Ui.wrap(0, 12, 0, 0, this));
        if (listPrivateChannels.isEmpty()) {
            return;
        }
        LinearLayout linearLayoutColumn = Ui.column(this);
        Set<Integer> setSelectedNumbers = NfcChannelSelection.selectedNumbers(this);
        for (int i = 1; i <= 50; i++) {
            final int fi = i;
            JSONObject jSONObjectSlot = Profile.slot(this, i);
            if (Profile.isPrivate(jSONObjectSlot)) {
                CheckBox checkBox = new CheckBox(this);
                checkBox.setText(Profile.slotDisplayName(jSONObjectSlot));
                checkBox.setTextColor(Ui.TEXT);
                checkBox.setChecked(setSelectedNumbers.contains(Integer.valueOf(i)));
                checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.AudioKeyPlayActivity$$ExternalSyntheticLambda5
                    @Override // android.widget.CompoundButton.OnCheckedChangeListener
                    public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                        AudioKeyPlayActivity.this.lambda$addChannelSelection$4(fi, compoundButton, z);
                    }
                });
                linearLayoutColumn.addView(checkBox);
            }
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(linearLayoutColumn);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, Ui.dp(this, 160.0f)));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$addChannelSelection$4(int i, CompoundButton compoundButton, boolean z) {
        NfcChannelSelection.setSelected(this, i, z);
        refreshHowText();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.ui.removeCallbacks(this.nfcPoll);
        this.ui.post(this.nfcPoll);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.ui.removeCallbacks(this.nfcPoll);
        this.awaitingReply = false;
        stopReplyListen();
        if (this.player != null) {
            this.player.stop();
        }
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.ui.removeCallbacks(this.nfcPoll);
        this.awaitingReply = false;
        stopReplyListen();
        if (this.player != null) {
            this.player.stop();
        }
        super.onDestroy();
    }
}
