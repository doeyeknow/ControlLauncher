/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.nfc.cardemulation.HostApduService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public class ControlHceService extends HostApduService {
    private boolean bundleOffered;
    private List<ContactChannelShare.ChannelShare> pendingChannels;
    private CardDetails pendingDetails;
    private boolean sentDetailsDeferred;
    private List<ContactChannelShare.ChannelShare> sentPicks;

    @Override // android.nfc.cardemulation.HostApduService
    public byte[] processCommandApdu(byte[] bArr, Bundle bundle) {
        byte[] bArrTakePendingCommit;
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (NfcArm.isSelectForUs(bArr)) {
            this.bundleOffered = false;
            this.pendingChannels = null;
            this.pendingDetails = null;
            this.sentPicks = null;
            this.sentDetailsDeferred = false;
        }
        byte[] bArrProcessCommandApdu = NfcShare.processCommandApdu(bArr, NfcExchangeApplier.ownCardPayload(this), jCurrentTimeMillis);
        if (!this.bundleOffered && NfcShare.hasStagedReaderCard(jCurrentTimeMillis)) {
            NfcExchangeApplier.OutgoingBundle outgoingBundleBuildBundleFor = NfcExchangeApplier.buildBundleFor(this, AudioKeyPayload.decode(NfcShare.stagedReaderCard()));
            if (outgoingBundleBuildBundleFor == null) {
                NfcShare.clearSession();
                return NfcShare.buildDataInvalidResponse();
            }
            this.sentPicks = outgoingBundleBuildBundleFor.picks;
            this.sentDetailsDeferred = outgoingBundleBuildBundleFor.detailsDeferred;
            NfcShare.offerPresenterBundle(outgoingBundleBuildBundleFor.bundle);
            this.bundleOffered = true;
        }
        byte[] bArrStagedBundleBytes = NfcShare.stagedBundleBytes();
        if (bArrStagedBundleBytes != null && this.pendingChannels == null) {
            ContactChannelShare.BundleResult bundleResultOpenBundle = NfcExchangeApplier.openBundle(this, AudioKeyPayload.decode(NfcShare.stagedReaderCard()), bArrStagedBundleBytes);
            if (bundleResultOpenBundle == null) {
                NfcShare.clearSession();
                return NfcShare.buildDataInvalidResponse();
            }
            this.pendingChannels = bundleResultOpenBundle.channels;
            this.pendingDetails = bundleResultOpenBundle.details;
            NfcShare.markBundleValidated(true);
        }
        if (!NfcShare.isCommitCommand(bArr) || (bArrTakePendingCommit = NfcShare.takePendingCommit()) == null) {
            return bArrProcessCommandApdu;
        }
        NfcShare.takePendingBundle();
        NfcExchangeApplier.ApplyResult applyResultApplyReceived = NfcExchangeApplier.applyReceived(this, bArrTakePendingCommit, this.pendingChannels == null ? new ArrayList() : this.pendingChannels, this.pendingDetails);
        if (applyResultApplyReceived.contactSaved) {
            AudioKeyPayload.Decoded decodedDecode = AudioKeyPayload.decode(bArrTakePendingCommit);
            NfcExchangeApplier.senderSideAfterSuccess(this, decodedDecode, this.sentPicks);
            if (this.sentDetailsDeferred && decodedDecode != null && decodedDecode.pub != null) {
                CardSync.enqueue(this, RelayKeys.b64Url(decodedDecode.pub));
            }
            NfcShare.confirmCommitApplied(bArrTakePendingCommit, jCurrentTimeMillis);
            toastExchanged(decodedDecode, applyResultApplyReceived.channelsAdded);
            return bArrProcessCommandApdu;
        }
        NfcShare.rollbackCommit();
        return NfcShare.buildCommitFailedResponse();
    }

    private void toastExchanged(AudioKeyPayload.Decoded decoded, int i) {
        String strTrim = (decoded == null || decoded.name == null || decoded.name.trim().isEmpty()) ? "the other phone" : decoded.name.trim();
        String str = "";
        if (i > 0) {
            str = " — " + i + " private channel" + (i != 1 ? "s" : "") + " added";
        }
        final String str2 = "Contacts exchanged with " + strTrim + str;
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: app.control.launcher.ControlHceService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ControlHceService.this.lambda$toastExchanged$0(str2);
            }
        });
        OwnLog.log(this, "Key share", "NFC exchanged contact card for " + strTrim + ", origin NFC");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$toastExchanged$0(String str) {
        Toast.makeText(getApplicationContext(), str, 1).show();
    }

    @Override // android.nfc.cardemulation.HostApduService
    public void onDeactivated(int i) {
        NfcShare.clearSession();
        this.bundleOffered = false;
        this.pendingChannels = null;
        this.pendingDetails = null;
        this.sentPicks = null;
        this.sentDetailsDeferred = false;
    }
}
