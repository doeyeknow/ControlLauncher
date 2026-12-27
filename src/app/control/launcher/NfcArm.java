/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.apache.commons.compress.archivers.tar.TarConstants;

public final class NfcArm {
    public static final String AID_HEX = "F0434F4E54524F4C";
    public static final int SW_NOT_FOUND = 27266;
    public static final int SW_OK = 36864;
    public static final byte[] AID = {-16, 67, 79, 78, 84, 82, 79, TarConstants.LF_GNUTYPE_LONGNAME};
    public static final byte[] ARM_PAYLOAD = "CTL-LISTEN".getBytes(StandardCharsets.US_ASCII);

    private NfcArm() {
    }

    public static byte[] buildSelectApdu() {
        byte[] bArr = new byte[AID.length + 6];
        bArr[0] = 0;
        bArr[1] = -92;
        bArr[2] = 4;
        bArr[3] = 0;
        bArr[4] = (byte) AID.length;
        System.arraycopy(AID, 0, bArr, 5, AID.length);
        bArr[AID.length + 5] = 0;
        return bArr;
    }

    public static byte[] parseSelectApdu(byte[] bArr) {
        int i;
        if (bArr == null || bArr.length < 6 || bArr[0] != 0 || (bArr[1] & 255) != 164 || bArr[2] != 4 || bArr[3] != 0 || (i = bArr[4] & 255) == 0 || bArr.length < i + 5) {
            return null;
        }
        byte[] bArr2 = new byte[i];
        System.arraycopy(bArr, 5, bArr2, 0, i);
        return bArr2;
    }

    public static boolean isSelectForUs(byte[] bArr) {
        byte[] selectApdu = parseSelectApdu(bArr);
        return selectApdu != null && Arrays.equals(selectApdu, AID);
    }

    public static byte[] buildArmResponse() {
        int length = ARM_PAYLOAD.length + 2;
        byte[] bArr = new byte[length];
        System.arraycopy(ARM_PAYLOAD, 0, bArr, 0, ARM_PAYLOAD.length);
        bArr[length - 2] = -112;
        bArr[length - 1] = 0;
        return bArr;
    }

    public static byte[] buildNotFoundResponse() {
        return new byte[]{106, -126};
    }

    public static byte[] parseResponse(byte[] bArr) {
        if (bArr == null || bArr.length < 2 || (((bArr[bArr.length - 2] & 255) << 8) | (bArr[bArr.length - 1] & 255)) != 36864) {
            return null;
        }
        int length = bArr.length - 2;
        byte[] bArr2 = new byte[length];
        System.arraycopy(bArr, 0, bArr2, 0, length);
        return bArr2;
    }

    public static boolean isArmResponse(byte[] bArr) {
        byte[] response = parseResponse(bArr);
        return response != null && Arrays.equals(response, ARM_PAYLOAD);
    }
}
