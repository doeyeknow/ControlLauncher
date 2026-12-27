/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class NfcShare {
    public static final int CHUNK_SIZE = 48;
    public static final int INS_ABORT = 211;
    public static final int INS_COMMIT = 210;
    public static final int INS_GET_BUNDLE_CHUNK = 218;
    public static final int INS_GET_BUNDLE_HEADER = 217;
    public static final int INS_GET_CHUNK = 176;
    public static final int INS_GET_HEADER = 214;
    public static final int INS_PUT_BUNDLE_CHUNK = 216;
    public static final int INS_PUT_BUNDLE_HEADER = 215;
    public static final int INS_PUT_CHUNK = 209;
    public static final int INS_PUT_HEADER = 208;
    public static final long SESSION_TTL_MS = 15000;
    public static final int SW_COMMIT_FAILED = 28416;
    public static final int SW_CONDITIONS_NOT_SATISFIED = 27013;
    public static final int SW_DATA_INVALID = 27264;
    public static final int SW_WRONG_INDEX = 27270;
    public static final int VERSION = 4;
    private static byte[][] bundleChunks;
    private static Header bundleHeader;
    private static boolean bundleReady;
    private static boolean bundleValidated;
    private static long lastCompletedAtMs;
    private static byte[] lastCompletedPayload;
    private static byte[] pendingBundlePayload;
    private static byte[] pendingCommitPayload;
    private static byte[] presenterBundle;
    private static byte[][] readerChunks;
    private static Header readerHeader;
    private static boolean[] servedBundleChunks;
    private static boolean[] servedPresenterChunks;
    private static boolean sessionActive;
    private static long sessionLastAtMs;
    private static byte[] sessionPresenterPayload;
    private static byte[] stagedBundle;
    private static byte[] stagedReaderPayload;
    private static boolean stagedReady;
    public static final byte[] CARD_MAGIC = "CTL-CARD".getBytes(StandardCharsets.US_ASCII);
    public static final byte[] BUNDLE_MAGIC = "CTL-BND".getBytes(StandardCharsets.US_ASCII);
    public static final byte[] READY_MAGIC = "CTL-RDY".getBytes(StandardCharsets.US_ASCII);
    public static final byte[] COMMIT_MAGIC = "CTL-DONE".getBytes(StandardCharsets.US_ASCII);

    private NfcShare() {
    }

    public static final class Header {
        public final int chunkCount;
        public final int crc;
        public final int totalLen;

        Header(int i, int i2, int i3) {
            this.totalLen = i;
            this.chunkCount = i2;
            this.crc = i3;
        }
    }

    public static final class PutChunk {
        public final byte[] chunk;
        public final int index;

        PutChunk(int i, byte[] bArr) {
            this.index = i;
            this.chunk = bArr;
        }
    }

    public static synchronized void clearSession() {
        clearSessionLocked();
    }

    private static void clearSessionLocked() {
        sessionActive = false;
        sessionLastAtMs = 0L;
        sessionPresenterPayload = null;
        readerHeader = null;
        readerChunks = null;
        stagedReaderPayload = null;
        stagedReady = false;
        servedPresenterChunks = null;
        bundleHeader = null;
        bundleChunks = null;
        stagedBundle = null;
        bundleReady = false;
        bundleValidated = false;
        presenterBundle = null;
        servedBundleChunks = null;
        pendingCommitPayload = null;
        pendingBundlePayload = null;
    }

    private static boolean sessionExpired(long j) {
        return sessionActive && j - sessionLastAtMs > 15000;
    }

    private static byte[] sw(int i) {
        return new byte[]{(byte) (i >> 8), (byte) i};
    }

    public static byte[] buildOkResponse() {
        return sw(36864);
    }

    public static boolean isOkResponse(byte[] bArr) {
        if (bArr == null || bArr.length < 2) {
            return false;
        }
        return ((bArr[bArr.length - 1] & 255) | ((bArr[bArr.length - 2] & 255) << 8)) == 36864;
    }

    public static byte[] buildCommitFailedResponse() {
        return sw(SW_COMMIT_FAILED);
    }

    public static byte[] buildDataInvalidResponse() {
        return sw(SW_DATA_INVALID);
    }

    private static boolean validContact(byte[] bArr) {
        AudioKeyPayload.Decoded decodedDecode;
        return (bArr == null || bArr.length == 0 || (decodedDecode = AudioKeyPayload.decode(bArr)) == null || decodedDecode.kind != 1) ? false : true;
    }

    public static synchronized byte[] processCommandApdu(byte[] bArr, byte[] bArr2, long j) {
        byte[] bArrCopyOf;
        if (NfcArm.isSelectForUs(bArr)) {
            clearSessionLocked();
            if (!validContact(bArr2)) {
                return NfcArm.buildArmResponse();
            }
            sessionActive = true;
            sessionLastAtMs = j;
            sessionPresenterPayload = Arrays.copyOf(bArr2, bArr2.length);
            servedPresenterChunks = new boolean[chunkCountFor(bArr2.length)];
            return buildReadyResponse();
        }
        if (isAbortCommand(bArr)) {
            clearSessionLocked();
            return buildOkResponse();
        }
        if (sessionActive && !sessionExpired(j)) {
            sessionLastAtMs = j;
            Header putHeaderCommand = parsePutHeaderCommand(bArr);
            int i = 0;
            if (putHeaderCommand != null) {
                readerHeader = putHeaderCommand;
                readerChunks = new byte[putHeaderCommand.chunkCount][];
                stagedReaderPayload = null;
                stagedReady = false;
                return buildOkResponse();
            }
            if (isPutHeaderCommand(bArr)) {
                return sw(SW_DATA_INVALID);
            }
            PutChunk putChunkCommand = parsePutChunkCommand(bArr);
            if (putChunkCommand != null) {
                if (readerHeader == null) {
                    return sw(SW_CONDITIONS_NOT_SATISFIED);
                }
                if (putChunkCommand.index >= 0 && putChunkCommand.index < readerHeader.chunkCount) {
                    if (putChunkCommand.chunk.length != expectedChunkLength(readerHeader, putChunkCommand.index)) {
                        return sw(SW_DATA_INVALID);
                    }
                    readerChunks[putChunkCommand.index] = Arrays.copyOf(putChunkCommand.chunk, putChunkCommand.chunk.length);
                    if (allChunksPresent(readerChunks)) {
                        ArrayList arrayList = new ArrayList();
                        byte[][] bArr3 = readerChunks;
                        int length = bArr3.length;
                        while (i < length) {
                            arrayList.add(bArr3[i]);
                            i++;
                        }
                        byte[] bArrAssemble = assemble(readerHeader, arrayList);
                        if (bArrAssemble == null) {
                            clearSessionLocked();
                            return sw(SW_DATA_INVALID);
                        }
                        stagedReaderPayload = bArrAssemble;
                        stagedReady = true;
                    }
                    return buildOkResponse();
                }
                return sw(SW_WRONG_INDEX);
            }
            if (isPutChunkCommand(bArr)) {
                return sw(SW_DATA_INVALID);
            }
            if (isGetHeaderCommand(bArr)) {
                if (stagedReady) {
                    return buildHeaderResponse(sessionPresenterPayload);
                }
                return sw(SW_CONDITIONS_NOT_SATISFIED);
            }
            int chunkIndex = parseChunkIndex(bArr);
            if (chunkIndex >= 0) {
                if (!stagedReady) {
                    return sw(SW_CONDITIONS_NOT_SATISFIED);
                }
                byte[] bArrBuildChunkResponse = buildChunkResponse(sessionPresenterPayload, chunkIndex);
                if (isOkResponse(bArrBuildChunkResponse)) {
                    servedPresenterChunks[chunkIndex] = true;
                }
                return bArrBuildChunkResponse;
            }
            Header putBundleHeaderCommand = parsePutBundleHeaderCommand(bArr);
            if (putBundleHeaderCommand != null) {
                if (!stagedReady) {
                    return sw(SW_CONDITIONS_NOT_SATISFIED);
                }
                bundleHeader = putBundleHeaderCommand;
                bundleChunks = new byte[putBundleHeaderCommand.chunkCount][];
                stagedBundle = null;
                bundleReady = false;
                bundleValidated = false;
                if (putBundleHeaderCommand.totalLen == 0) {
                    stagedBundle = new byte[0];
                    bundleReady = true;
                    bundleValidated = true;
                }
                return buildOkResponse();
            }
            if (isPutBundleHeaderCommand(bArr)) {
                return sw(SW_DATA_INVALID);
            }
            PutChunk putBundleChunkCommand = parsePutBundleChunkCommand(bArr);
            if (putBundleChunkCommand != null) {
                if (bundleHeader == null) {
                    return sw(SW_CONDITIONS_NOT_SATISFIED);
                }
                if (putBundleChunkCommand.index >= 0 && putBundleChunkCommand.index < bundleHeader.chunkCount) {
                    if (putBundleChunkCommand.chunk.length != expectedChunkLength(bundleHeader, putBundleChunkCommand.index)) {
                        return sw(SW_DATA_INVALID);
                    }
                    bundleChunks[putBundleChunkCommand.index] = Arrays.copyOf(putBundleChunkCommand.chunk, putBundleChunkCommand.chunk.length);
                    if (allChunksPresent(bundleChunks)) {
                        ArrayList arrayList2 = new ArrayList();
                        byte[][] bArr4 = bundleChunks;
                        int length2 = bArr4.length;
                        while (i < length2) {
                            arrayList2.add(bArr4[i]);
                            i++;
                        }
                        byte[] bArrAssembleBundle = assembleBundle(bundleHeader, arrayList2);
                        if (bArrAssembleBundle == null) {
                            clearSessionLocked();
                            return sw(SW_DATA_INVALID);
                        }
                        stagedBundle = bArrAssembleBundle;
                        bundleReady = true;
                    }
                    return buildOkResponse();
                }
                return sw(SW_WRONG_INDEX);
            }
            if (isPutBundleChunkCommand(bArr)) {
                return sw(SW_DATA_INVALID);
            }
            if (isGetBundleHeaderCommand(bArr)) {
                if (bundleReady) {
                    return buildBundleHeaderResponse(presenterBundle);
                }
                return sw(SW_CONDITIONS_NOT_SATISFIED);
            }
            int bundleChunkIndex = parseBundleChunkIndex(bArr);
            if (bundleChunkIndex >= 0) {
                if (bundleReady && presenterBundle != null) {
                    byte[] bArrBuildChunkResponse2 = buildChunkResponse(presenterBundle, bundleChunkIndex);
                    if (isOkResponse(bArrBuildChunkResponse2)) {
                        servedBundleChunks[bundleChunkIndex] = true;
                    }
                    return bArrBuildChunkResponse2;
                }
                return sw(SW_CONDITIONS_NOT_SATISFIED);
            }
            int commitCrc = parseCommitCrc(bArr);
            if (commitCrc >= 0) {
                int iCrc16 = AudioModem.crc16(sessionPresenterPayload, 0, sessionPresenterPayload.length);
                if (stagedReady && allServed() && bundleReady && bundleValidated && allBundleServed() && commitCrc == iCrc16) {
                    pendingCommitPayload = Arrays.copyOf(stagedReaderPayload, stagedReaderPayload.length);
                    if (stagedBundle == null) {
                        bArrCopyOf = new byte[0];
                    } else {
                        bArrCopyOf = Arrays.copyOf(stagedBundle, stagedBundle.length);
                    }
                    pendingBundlePayload = bArrCopyOf;
                    return buildCommitOkResponse();
                }
                clearSessionLocked();
                return sw(SW_CONDITIONS_NOT_SATISFIED);
            }
            return NfcArm.buildNotFoundResponse();
        }
        clearSessionLocked();
        return NfcArm.buildNotFoundResponse();
    }

    private static boolean allChunksPresent(byte[][] bArr) {
        if (bArr == null) {
            return false;
        }
        for (byte[] bArr2 : bArr) {
            if (bArr2 == null) {
                return false;
            }
        }
        return true;
    }

    private static boolean allServed() {
        if (servedPresenterChunks == null) {
            return false;
        }
        for (boolean z : servedPresenterChunks) {
            if (!z) {
                return false;
            }
        }
        return true;
    }

    private static boolean allBundleServed() {
        if (servedBundleChunks == null) {
            return false;
        }
        for (boolean z : servedBundleChunks) {
            if (!z) {
                return false;
            }
        }
        return true;
    }

    private static int expectedChunkLength(Header header, int i) {
        return Math.min(48, header.totalLen - (i * 48));
    }

    public static synchronized boolean hasStagedReaderCard(long j) {
        if (sessionExpired(j)) {
            clearSessionLocked();
        }
        return stagedReady && stagedReaderPayload != null;
    }

    public static synchronized byte[] stagedReaderCard() {
        if (stagedReady && stagedReaderPayload != null) {
            return Arrays.copyOf(stagedReaderPayload, stagedReaderPayload.length);
        }
        return null;
    }

    public static synchronized byte[] stagedBundleBytes() {
        if (bundleReady && stagedBundle != null) {
            return Arrays.copyOf(stagedBundle, stagedBundle.length);
        }
        return null;
    }

    public static synchronized void markBundleValidated(boolean z) {
        if (bundleReady) {
            bundleValidated = z;
        }
    }

    public static synchronized void offerPresenterBundle(byte[] bArr) {
        try {
            presenterBundle = bArr == null ? new byte[0] : Arrays.copyOf(bArr, bArr.length);
            servedBundleChunks = new boolean[chunkCountFor(presenterBundle.length)];
        } catch (Throwable th) {
            throw th;
        }
    }

    public static synchronized byte[] takePendingCommit() {
        if (pendingCommitPayload == null) {
            return null;
        }
        byte[] bArrCopyOf = Arrays.copyOf(pendingCommitPayload, pendingCommitPayload.length);
        pendingCommitPayload = null;
        return bArrCopyOf;
    }

    public static synchronized byte[] takePendingBundle() {
        if (pendingBundlePayload == null) {
            return null;
        }
        byte[] bArrCopyOf = Arrays.copyOf(pendingBundlePayload, pendingBundlePayload.length);
        pendingBundlePayload = null;
        return bArrCopyOf;
    }

    public static synchronized void confirmCommitApplied(byte[] bArr, long j) {
        if (bArr != null) {
            lastCompletedPayload = Arrays.copyOf(bArr, bArr.length);
            lastCompletedAtMs = j;
        }
        clearSessionLocked();
    }

    public static synchronized void rollbackCommit() {
        clearSessionLocked();
    }

    public static synchronized byte[] takeCompletion() {
        if (lastCompletedPayload == null) {
            return null;
        }
        byte[] bArrCopyOf = Arrays.copyOf(lastCompletedPayload, lastCompletedPayload.length);
        lastCompletedPayload = null;
        lastCompletedAtMs = 0L;
        return bArrCopyOf;
    }

    public static int chunkCountFor(int i) {
        if (i <= 0) {
            return 0;
        }
        return ((i + 48) - 1) / 48;
    }

    public static byte[] buildReadyResponse() {
        int length = READY_MAGIC.length + 2;
        byte[] bArr = new byte[length];
        System.arraycopy(READY_MAGIC, 0, bArr, 0, READY_MAGIC.length);
        bArr[length - 2] = -112;
        bArr[length - 1] = 0;
        return bArr;
    }

    public static boolean isReadyResponse(byte[] bArr) {
        byte[] response = NfcArm.parseResponse(bArr);
        return response != null && Arrays.equals(response, READY_MAGIC);
    }

    private static byte[] headerBody(byte[] bArr, byte[] bArr2) {
        byte[] bArr3 = new byte[bArr2.length + 7];
        System.arraycopy(bArr2, 0, bArr3, 0, bArr2.length);
        int length = bArr2.length + 0;
        int i = length + 1;
        bArr3[length] = 4;
        int length2 = bArr == null ? 0 : bArr.length;
        int i2 = i + 1;
        bArr3[i] = (byte) (length2 >> 8);
        int i3 = i2 + 1;
        bArr3[i2] = (byte) length2;
        int iChunkCountFor = chunkCountFor(length2);
        int i4 = i3 + 1;
        bArr3[i3] = (byte) (iChunkCountFor >> 8);
        int i5 = i4 + 1;
        bArr3[i4] = (byte) iChunkCountFor;
        int iCrc16 = length2 != 0 ? AudioModem.crc16(bArr, 0, length2) : 0;
        bArr3[i5] = (byte) (iCrc16 >> 8);
        bArr3[i5 + 1] = (byte) iCrc16;
        return bArr3;
    }

    private static Header parseHeaderBody(byte[] bArr, byte[] bArr2, boolean z) {
        if (bArr == null || bArr.length != bArr2.length + 7) {
            return null;
        }
        for (int i = 0; i < bArr2.length; i++) {
            if (bArr[i] != bArr2[i]) {
                return null;
            }
        }
        int length = bArr2.length;
        int i2 = length + 1;
        if ((bArr[length] & 255) != 4) {
            return null;
        }
        int i3 = i2 + 1;
        int i4 = i3 + 1;
        int i5 = (bArr[i3] & 255) | ((bArr[i2] & 255) << 8);
        int i6 = i4 + 1;
        int i7 = i6 + 1;
        int i8 = (bArr[i6] & 255) | ((bArr[i4] & 255) << 8);
        int i9 = (bArr[i7 + 1] & 255) | ((bArr[i7] & 255) << 8);
        if (z && i5 == 0) {
            if (i8 != 0 || i9 != 0) {
                return null;
            }
            return new Header(0, 0, 0);
        }
        int i10 = z ? 8192 : 200;
        if (i5 < 1 || i5 > i10 || i8 != chunkCountFor(i5)) {
            return null;
        }
        return new Header(i5, i8, i9);
    }

    public static byte[] buildHeaderResponse(byte[] bArr) {
        byte[] bArrHeaderBody = headerBody(bArr, CARD_MAGIC);
        int length = bArrHeaderBody.length + 2;
        byte[] bArr2 = new byte[length];
        System.arraycopy(bArrHeaderBody, 0, bArr2, 0, bArrHeaderBody.length);
        bArr2[length - 2] = -112;
        bArr2[length - 1] = 0;
        return bArr2;
    }

    public static Header parseHeaderResponse(byte[] bArr) {
        return parseHeaderBody(NfcArm.parseResponse(bArr), CARD_MAGIC, false);
    }

    public static byte[] buildBundleHeaderResponse(byte[] bArr) {
        byte[] bArrHeaderBody = headerBody(bArr, BUNDLE_MAGIC);
        int length = bArrHeaderBody.length + 2;
        byte[] bArr2 = new byte[length];
        System.arraycopy(bArrHeaderBody, 0, bArr2, 0, bArrHeaderBody.length);
        bArr2[length - 2] = -112;
        bArr2[length - 1] = 0;
        return bArr2;
    }

    public static Header parseBundleHeaderResponse(byte[] bArr) {
        return parseHeaderBody(NfcArm.parseResponse(bArr), BUNDLE_MAGIC, true);
    }

    private static byte[] commandWithData(int i, int i2, int i3, byte[] bArr) {
        int length = bArr.length + 5 + 1;
        byte[] bArr2 = new byte[length];
        bArr2[0] = 0;
        bArr2[1] = (byte) i;
        bArr2[2] = (byte) i2;
        bArr2[3] = (byte) i3;
        bArr2[4] = (byte) bArr.length;
        System.arraycopy(bArr, 0, bArr2, 5, bArr.length);
        bArr2[length - 1] = 0;
        return bArr2;
    }

    private static byte[] commandData(byte[] bArr, int i) {
        int i2;
        if (bArr == null || bArr.length < 6 || bArr[0] != 0 || (bArr[1] & 255) != i || (i2 = bArr[4] & 255) == 0 || bArr.length < i2 + 5) {
            return null;
        }
        byte[] bArr2 = new byte[i2];
        System.arraycopy(bArr, 5, bArr2, 0, i2);
        return bArr2;
    }

    private static boolean isCommand(byte[] bArr, int i) {
        return bArr != null && bArr.length >= 2 && bArr[0] == 0 && (bArr[1] & 255) == i;
    }

    public static byte[] buildGetHeaderCommand() {
        return new byte[]{0, -42, 0, 0, 0};
    }

    public static boolean isGetHeaderCommand(byte[] bArr) {
        return isCommand(bArr, INS_GET_HEADER);
    }

    public static byte[] buildPutHeaderCommand(byte[] bArr) {
        return commandWithData(INS_PUT_HEADER, 0, 0, headerBody(bArr, CARD_MAGIC));
    }

    public static boolean isPutHeaderCommand(byte[] bArr) {
        return isCommand(bArr, INS_PUT_HEADER);
    }

    public static Header parsePutHeaderCommand(byte[] bArr) {
        if (isPutHeaderCommand(bArr) && bArr[2] == 0 && bArr[3] == 0) {
            return parseHeaderBody(commandData(bArr, INS_PUT_HEADER), CARD_MAGIC, false);
        }
        return null;
    }

    public static byte[] buildPutChunkCommand(int i, byte[] bArr) {
        return commandWithData(INS_PUT_CHUNK, i >> 8, i, bArr);
    }

    public static boolean isPutChunkCommand(byte[] bArr) {
        return isCommand(bArr, INS_PUT_CHUNK);
    }

    public static PutChunk parsePutChunkCommand(byte[] bArr) {
        byte[] bArrCommandData;
        if (isPutChunkCommand(bArr) && (bArrCommandData = commandData(bArr, INS_PUT_CHUNK)) != null) {
            return new PutChunk((bArr[3] & 255) | ((bArr[2] & 255) << 8), bArrCommandData);
        }
        return null;
    }

    public static byte[] buildChunkCommand(int i) {
        return new byte[]{0, -80, (byte) (i >> 8), (byte) i, 0};
    }

    public static int parseChunkIndex(byte[] bArr) {
        if (bArr == null || bArr.length < 4 || bArr[0] != 0 || (bArr[1] & 255) != 176) {
            return -1;
        }
        return (bArr[3] & 255) | ((bArr[2] & 255) << 8);
    }

    public static byte[] buildPutBundleHeaderCommand(byte[] bArr) {
        return commandWithData(INS_PUT_BUNDLE_HEADER, 0, 0, headerBody(bArr, BUNDLE_MAGIC));
    }

    public static boolean isPutBundleHeaderCommand(byte[] bArr) {
        return isCommand(bArr, INS_PUT_BUNDLE_HEADER);
    }

    public static Header parsePutBundleHeaderCommand(byte[] bArr) {
        if (isPutBundleHeaderCommand(bArr) && bArr[2] == 0 && bArr[3] == 0) {
            return parseHeaderBody(commandData(bArr, INS_PUT_BUNDLE_HEADER), BUNDLE_MAGIC, true);
        }
        return null;
    }

    public static byte[] buildPutBundleChunkCommand(int i, byte[] bArr) {
        return commandWithData(INS_PUT_BUNDLE_CHUNK, i >> 8, i, bArr);
    }

    public static boolean isPutBundleChunkCommand(byte[] bArr) {
        return isCommand(bArr, INS_PUT_BUNDLE_CHUNK);
    }

    public static PutChunk parsePutBundleChunkCommand(byte[] bArr) {
        byte[] bArrCommandData;
        if (isPutBundleChunkCommand(bArr) && (bArrCommandData = commandData(bArr, INS_PUT_BUNDLE_CHUNK)) != null) {
            return new PutChunk((bArr[3] & 255) | ((bArr[2] & 255) << 8), bArrCommandData);
        }
        return null;
    }

    public static byte[] buildGetBundleHeaderCommand() {
        return new byte[]{0, -39, 0, 0, 0};
    }

    public static boolean isGetBundleHeaderCommand(byte[] bArr) {
        return isCommand(bArr, INS_GET_BUNDLE_HEADER);
    }

    public static byte[] buildBundleChunkCommand(int i) {
        return new byte[]{0, -38, (byte) (i >> 8), (byte) i, 0};
    }

    public static int parseBundleChunkIndex(byte[] bArr) {
        if (bArr == null || bArr.length < 4 || bArr[0] != 0 || (bArr[1] & 255) != 218) {
            return -1;
        }
        return (bArr[3] & 255) | ((bArr[2] & 255) << 8);
    }

    public static byte[] buildChunkResponse(byte[] bArr, int i) {
        if (bArr == null || i < 0 || i >= chunkCountFor(bArr.length)) {
            return sw(SW_WRONG_INDEX);
        }
        int i2 = i * 48;
        int iMin = Math.min(48, bArr.length - i2);
        int i3 = iMin + 3 + 2;
        byte[] bArr2 = new byte[i3];
        bArr2[0] = (byte) (i >> 8);
        bArr2[1] = (byte) i;
        bArr2[2] = (byte) iMin;
        System.arraycopy(bArr, i2, bArr2, 3, iMin);
        bArr2[i3 - 2] = -112;
        bArr2[i3 - 1] = 0;
        return bArr2;
    }

    public static byte[] parseChunkResponse(byte[] bArr, int i) {
        int i2;
        byte[] response = NfcArm.parseResponse(bArr);
        if (response == null || response.length < 3 || (((response[0] & 255) << 8) | (response[1] & 255)) != i || (i2 = response[2] & 255) < 1 || i2 > 48 || i2 != response.length - 3) {
            return null;
        }
        byte[] bArr2 = new byte[i2];
        System.arraycopy(response, 3, bArr2, 0, i2);
        return bArr2;
    }

    public static byte[] buildCommitCommand(Header header) {
        int i = header == null ? 0 : header.crc;
        return new byte[]{0, -46, (byte) (i >> 8), (byte) i, 0};
    }

    public static int parseCommitCrc(byte[] bArr) {
        if (bArr == null || bArr.length < 4 || bArr[0] != 0 || (bArr[1] & 255) != 210) {
            return -1;
        }
        return (bArr[3] & 255) | ((bArr[2] & 255) << 8);
    }

    public static boolean isCommitCommand(byte[] bArr) {
        return parseCommitCrc(bArr) >= 0;
    }

    public static byte[] buildCommitOkResponse() {
        int length = COMMIT_MAGIC.length + 2;
        byte[] bArr = new byte[length];
        System.arraycopy(COMMIT_MAGIC, 0, bArr, 0, COMMIT_MAGIC.length);
        bArr[length - 2] = -112;
        bArr[length - 1] = 0;
        return bArr;
    }

    public static boolean isCommitOkResponse(byte[] bArr) {
        byte[] response = NfcArm.parseResponse(bArr);
        return response != null && Arrays.equals(response, COMMIT_MAGIC);
    }

    public static byte[] buildAbortCommand() {
        return new byte[]{0, -45, 0, 0, 0};
    }

    public static boolean isAbortCommand(byte[] bArr) {
        return isCommand(bArr, INS_ABORT);
    }

    private static byte[] assembleBytes(Header header, List<byte[]> list) {
        if (header == null || list == null || list.size() != header.chunkCount) {
            return null;
        }
        int i = header.totalLen;
        byte[] bArr = new byte[i];
        int length = 0;
        for (int i2 = 0; i2 < list.size(); i2++) {
            byte[] bArr2 = list.get(i2);
            if (bArr2 == null || bArr2.length < 1 || bArr2.length > 48) {
                return null;
            }
            if ((i2 < list.size() - 1 && bArr2.length != 48) || bArr2.length + length > i) {
                return null;
            }
            System.arraycopy(bArr2, 0, bArr, length, bArr2.length);
            length += bArr2.length;
        }
        if (length != i || AudioModem.crc16(bArr, 0, i) != header.crc) {
            return null;
        }
        return bArr;
    }

    public static byte[] assemble(Header header, List<byte[]> list) {
        byte[] bArrAssembleBytes = assembleBytes(header, list);
        if (bArrAssembleBytes != null && validContact(bArrAssembleBytes)) {
            return bArrAssembleBytes;
        }
        return null;
    }

    public static byte[] assembleBundle(Header header, List<byte[]> list) {
        return (header == null || header.totalLen != 0) ? assembleBytes(header, list) : new byte[0];
    }
}
