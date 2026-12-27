/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.security.interfaces.RSAPublicKey;
import java.util.ArrayList;

public final class AdbPairing {
    private static final int MAX_PAYLOAD = 16384;
    private static final int PEER_INFO_SIZE = 8192;
    public static final String STAGE_IDENTITY = "Identity accepted";
    public static final String STAGE_SPAKE = "SPAKE2 exchange";
    public static final String STAGE_TLS = "Secure session established";
    private static final int TYPE_PEER_INFO = 1;
    private static final int TYPE_SPAKE2_MSG = 0;

    public interface Listener {
        void onStage(String str, boolean z, String str2);
    }

    public static final class Result {
        public boolean success;
        public InetAddress usedHost;
        public String failedStage = "";
        public String error = "";
        public String deviceGuid = "";
    }

    private AdbPairing() {
    }

    public static Result pair(Context context, InetAddress inetAddress, int i, String str, Listener listener) {
        try {
            return pair(AdbKeyStore.keyPair(context), AdbKeyStore.certificate(context).getEncoded(), inetAddress, i, str, listener);
        } catch (Exception e) {
            Result result = new Result();
            result.failedStage = STAGE_TLS;
            result.error = "Control's ADB key could not be loaded: " + e.getClass().getSimpleName();
            if (listener != null) {
                listener.onStage(STAGE_TLS, false, result.error);
            }
            return result;
        }
    }

    public static Result pair(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, String str, Listener listener) {
        InetAddress[] inetAddressArrCandidates = AdbEndpoints.candidates(inetAddress);
        Result result = null;
        int i2 = 0;
        while (i2 < inetAddressArrCandidates.length) {
            InetAddress inetAddress2 = inetAddressArrCandidates[i2];
            int i3 = AdbEndpoints.isLocalhostProbe(inetAddress2, inetAddress) ? AdbEndpoints.LOCALHOST_CONNECT_TIMEOUT_MS : 10000;
            final ArrayList<String[]> arrayList = new ArrayList();
            Result resultPairOnce = pairOnce(keyPair, bArr, inetAddress2, i, str, i3, new Listener() { // from class: app.control.launcher.AdbPairing$$ExternalSyntheticLambda0
                @Override // app.control.launcher.AdbPairing.Listener
                public final void onStage(String str2, boolean z, String str3) {
                    arrayList.add(new String[]{str2, z ? "1" : "0", str3});
                }
            });
            resultPairOnce.usedHost = inetAddress2;
            boolean z = !resultPairOnce.success && STAGE_TLS.equals(resultPairOnce.failedStage);
            boolean z2 = i2 == inetAddressArrCandidates.length - 1;
            if (z && !z2) {
                i2++;
                result = resultPairOnce;
            } else {
                for (String[] strArr : arrayList) {
                    emit(listener, strArr[0], "1".equals(strArr[1]), strArr[2]);
                }
                return resultPairOnce;
            }
        }
        if (result != null) {
            return result;
        }
        Result result2 = new Result();
        result2.failedStage = STAGE_TLS;
        result2.error = "No pairing address to try.";
        return result2;
    }

    private static Result pairOnce(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, String str, int i2, Listener listener) {
        Exception e = null; // M1: jadx dropped catch-variable declaration
        String str2;
        String str3 = STAGE_IDENTITY;
        Result result = new Result();
        AdbTls.Connection connectionConnect = null;
        try {
            try {
                connectionConnect = AdbTls.connect(keyPair, bArr, inetAddress, i, i2, 20000);
                byte[] bArrExportedKeyMaterial = connectionConnect.exportedKeyMaterial();
                if (bArrExportedKeyMaterial == null || bArrExportedKeyMaterial.length != 64) {
                    throw new IOException("TLS exporter returned no key material");
                }
                emit(listener, STAGE_TLS, true, "TLS 1.3, mutual certificates");
                try {
                    Spake2 spake2 = new Spake2(true, Spake2.concat(str.getBytes(StandardCharsets.UTF_8), bArrExportedKeyMaterial), new SecureRandom());
                    InputStream inputStream = connectionConnect.inputStream();
                    OutputStream outputStream = connectionConnect.outputStream();
                    writePacket(outputStream, 0, spake2.msg());
                    byte[] bArrProcessMsg = spake2.processMsg(readPacket(inputStream, 0));
                    emit(listener, STAGE_SPAKE, true, "shared secret derived from the code");
                    try {
                        PairingCipher pairingCipher = new PairingCipher(bArrProcessMsg);
                        byte[] bArr2 = new byte[8192];
                        bArr2[0] = 0;
                        byte[] bytes = AndroidPubkey.encode((RSAPublicKey) keyPair.getPublic()).getBytes(StandardCharsets.US_ASCII);
                        if (bytes.length > 8191) {
                            throw new IOException("public key string too long");
                        }
                        System.arraycopy(bytes, 0, bArr2, 1, bytes.length);
                        writePacket(outputStream, 1, pairingCipher.seal(bArr2));
                        byte[] bArrOpen = pairingCipher.open(readPacket(inputStream, 1));
                        if (bArrOpen.length != 8192) {
                            throw new IOException("unexpected PeerInfo size " + bArrOpen.length);
                        }
                        if (bArrOpen[0] != 1) {
                            throw new IOException("phone replied with PeerInfo type " + (bArrOpen[0] & 255) + ", not the device GUID");
                        }
                        result.deviceGuid = cString(bArrOpen, 1);
                        if (result.deviceGuid.isEmpty()) {
                            str2 = "";
                        } else {
                            str2 = " (device " + result.deviceGuid + ")";
                        }
                        emit(listener, STAGE_IDENTITY, true, "phone stored Control's key" + str2);
                        result.success = true;
                        if (connectionConnect != null) {
                            connectionConnect.close();
                        }
                        return result;
                    } catch (Exception eM1) { e = eM1;
                        e = e;
                        result.failedStage = str3;
                        result.error = plainError(str3, e);
                        emit(listener, str3, false, result.error);
                        if (connectionConnect != null) {
                            connectionConnect.close();
                        }
                        return result;
                    }
                } catch (Exception e2) {
                    e = e2;
                    str3 = STAGE_SPAKE;
                }
            } catch (Throwable th) {
                if (0 != 0) {
                    connectionConnect.close();
                }
                throw th;
            }
        } catch (Exception e3) {
            e = e3;
            str3 = STAGE_TLS;
        }
        // M2: jadx dropped the shared failure tail after the outer catches;
        // restored from the inner-catch copy of the same tail.
        result.failedStage = str3;
        result.error = plainError(str3, e);
        emit(listener, str3, false, result.error);
        if (connectionConnect != null) {
            connectionConnect.close();
        }
        return result;
    }

    private static String plainError(String str, Exception exc) {
        String simpleName = exc.getClass().getSimpleName();
        String message = exc.getMessage();
        if (STAGE_IDENTITY.equals(str) && (simpleName.contains("AEADBadTag") || simpleName.contains("BadTag") || simpleName.contains("InvalidCipherText") || simpleName.contains("BadPadding") || simpleName.contains("NoCloseNotify") || (exc instanceof EOFException))) {
            return "the phone could not decrypt our identity — almost always a mistyped or already-used pairing code. Open a fresh pairing code on the phone and try again.";
        }
        if (exc instanceof SocketTimeoutException) {
            return "the phone stopped answering (" + simpleName + ") — keep the pairing-code dialog open and try again.";
        }
        if (exc instanceof ConnectException) {
            return "could not connect to the pairing service (" + simpleName + ").";
        }
        if (message != null && !message.isEmpty()) {
            simpleName = simpleName + ": " + message;
        }
        return simpleName.length() > 180 ? simpleName.substring(0, 180) : simpleName;
    }

    private static void emit(Listener listener, String str, boolean z, String str2) {
        if (listener != null) {
            listener.onStage(str, z, str2);
        }
    }

    private static String cString(byte[] bArr, int i) {
        int i2 = i;
        while (i2 < bArr.length && bArr[i2] != 0) {
            i2++;
        }
        return new String(bArr, i, i2 - i, StandardCharsets.US_ASCII);
    }

    private static void writePacket(OutputStream outputStream, int i, byte[] bArr) throws IOException {
        int length = bArr.length;
        outputStream.write(new byte[]{1, (byte) i, (byte) (length >>> 24), (byte) (length >>> 16), (byte) (length >>> 8), (byte) length});
        outputStream.write(bArr);
        outputStream.flush();
    }

    private static byte[] readPacket(InputStream inputStream, int i) throws IOException {
        byte[] fully = readFully(inputStream, 6);
        if ((fully[0] & 255) != 1) {
            throw new IOException("pairing packet version " + (fully[0] & 255));
        }
        int i2 = fully[1] & 255;
        int i3 = (fully[5] & 255) | ((fully[2] & 255) << 24) | ((fully[3] & 255) << 16) | ((fully[4] & 255) << 8);
        if (i3 <= 0 || i3 > 16384) {
            throw new IOException("pairing packet length " + i3);
        }
        if (i2 != i) {
            throw new IOException("unexpected pairing packet type " + i2);
        }
        return readFully(inputStream, i3);
    }

    private static byte[] readFully(InputStream inputStream, int i) throws IOException {
        byte[] bArr = new byte[i];
        int i2 = 0;
        while (i2 < i) {
            int i3 = inputStream.read(bArr, i2, i - i2);
            if (i3 < 0) {
                throw new IOException("pairing stream closed early");
            }
            i2 += i3;
        }
        return bArr;
    }
}
