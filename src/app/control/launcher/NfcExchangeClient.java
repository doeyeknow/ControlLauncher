/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.nfc.tech.IsoDep;
import java.util.ArrayList;
import java.util.List;

public final class NfcExchangeClient {
    public static final int ARM_ONLY = 2;
    public static final int FAILED = 0;
    public static final int NOT_CONTROL = 3;
    public static final int SUCCESS = 1;

    public static final class Result {
        public final boolean detailsDeferred;
        public final byte[] presenterPayload;
        public final List<ContactChannelShare.ChannelShare> receivedChannels;
        public final CardDetails receivedDetails;
        public final List<ContactChannelShare.ChannelShare> sentChannels;
        public final int status;

        Result(int i, byte[] bArr, List<ContactChannelShare.ChannelShare> list, List<ContactChannelShare.ChannelShare> list2) {
            this(i, bArr, list, list2, null, false);
        }

        Result(int i, byte[] bArr, List<ContactChannelShare.ChannelShare> list, List<ContactChannelShare.ChannelShare> list2, CardDetails cardDetails, boolean z) {
            this.status = i;
            this.presenterPayload = bArr;
            this.receivedChannels = list == null ? new ArrayList<>() : list;
            this.sentChannels = list2 == null ? new ArrayList<>() : list2;
            this.receivedDetails = cardDetails;
            this.detailsDeferred = z;
        }
    }

    private NfcExchangeClient() {
    }

    private static Result fail(int i) {
        return new Result(i, null, null, null);
    }

    public static Result exchange(IsoDep isoDep, Context context) throws Exception {
        byte[] bArrTransceive = isoDep.transceive(NfcArm.buildSelectApdu());
        if (NfcArm.isArmResponse(bArrTransceive)) {
            return fail(2);
        }
        if (!NfcShare.isReadyResponse(bArrTransceive)) {
            return fail(3);
        }
        byte[] bArrOwnCardPayload = NfcExchangeApplier.ownCardPayload(context);
        if (bArrOwnCardPayload != null && upload(isoDep, bArrOwnCardPayload, true)) {
            NfcShare.Header headerResponse = NfcShare.parseHeaderResponse(isoDep.transceive(NfcShare.buildGetHeaderCommand()));
            if (headerResponse == null) {
                abortQuietly(isoDep);
                return fail(0);
            }
            byte[] bArrDownload = download(isoDep, headerResponse, true);
            if (bArrDownload == null) {
                abortQuietly(isoDep);
                return fail(0);
            }
            AudioKeyPayload.Decoded decodedDecode = AudioKeyPayload.decode(bArrDownload);
            NfcExchangeApplier.OutgoingBundle outgoingBundleBuildBundleFor = NfcExchangeApplier.buildBundleFor(context, decodedDecode);
            if (outgoingBundleBuildBundleFor == null || !upload(isoDep, outgoingBundleBuildBundleFor.bundle, false)) {
                abortQuietly(isoDep);
                return fail(0);
            }
            NfcShare.Header bundleHeaderResponse = NfcShare.parseBundleHeaderResponse(isoDep.transceive(NfcShare.buildGetBundleHeaderCommand()));
            if (bundleHeaderResponse == null) {
                abortQuietly(isoDep);
                return fail(0);
            }
            byte[] bArrDownload2 = download(isoDep, bundleHeaderResponse, false);
            if (bArrDownload2 == null) {
                abortQuietly(isoDep);
                return fail(0);
            }
            ContactChannelShare.BundleResult bundleResultOpenBundle = NfcExchangeApplier.openBundle(context, decodedDecode, bArrDownload2);
            if (bundleResultOpenBundle == null) {
                abortQuietly(isoDep);
                return fail(0);
            }
            if (!NfcShare.isCommitOkResponse(isoDep.transceive(NfcShare.buildCommitCommand(headerResponse)))) {
                return fail(0);
            }
            return new Result(1, bArrDownload, bundleResultOpenBundle.channels, outgoingBundleBuildBundleFor.picks, bundleResultOpenBundle.details, outgoingBundleBuildBundleFor.detailsDeferred);
        }
        return fail(0);
    }

    private static boolean upload(IsoDep isoDep, byte[] bArr, boolean z) throws Exception {
        byte[] bArrBuildPutBundleHeaderCommand;
        byte[] bArrBuildPutBundleChunkCommand;
        if (z) {
            bArrBuildPutBundleHeaderCommand = NfcShare.buildPutHeaderCommand(bArr);
        } else {
            bArrBuildPutBundleHeaderCommand = NfcShare.buildPutBundleHeaderCommand(bArr);
        }
        if (!NfcShare.isOkResponse(isoDep.transceive(bArrBuildPutBundleHeaderCommand))) {
            return false;
        }
        int iChunkCountFor = NfcShare.chunkCountFor(bArr.length);
        for (int i = 0; i < iChunkCountFor; i++) {
            int i2 = i * 48;
            int iMin = Math.min(48, bArr.length - i2);
            byte[] bArr2 = new byte[iMin];
            System.arraycopy(bArr, i2, bArr2, 0, iMin);
            if (z) {
                bArrBuildPutBundleChunkCommand = NfcShare.buildPutChunkCommand(i, bArr2);
            } else {
                bArrBuildPutBundleChunkCommand = NfcShare.buildPutBundleChunkCommand(i, bArr2);
            }
            if (!NfcShare.isOkResponse(isoDep.transceive(bArrBuildPutBundleChunkCommand))) {
                return false;
            }
        }
        return true;
    }

    private static byte[] download(IsoDep isoDep, NfcShare.Header header, boolean z) throws Exception {
        byte[] bArrBuildBundleChunkCommand;
        ArrayList arrayList = new ArrayList();
        for (int i = 0; i < header.chunkCount; i++) {
            if (z) {
                bArrBuildBundleChunkCommand = NfcShare.buildChunkCommand(i);
            } else {
                bArrBuildBundleChunkCommand = NfcShare.buildBundleChunkCommand(i);
            }
            byte[] chunkResponse = NfcShare.parseChunkResponse(isoDep.transceive(bArrBuildBundleChunkCommand), i);
            if (chunkResponse == null) {
                return null;
            }
            arrayList.add(chunkResponse);
        }
        if (z) {
            return NfcShare.assemble(header, arrayList);
        }
        return NfcShare.assembleBundle(header, arrayList);
    }

    public static void abortQuietly(IsoDep isoDep) {
        try {
            isoDep.transceive(NfcShare.buildAbortCommand());
        } catch (Exception e) {
        }
    }
}
