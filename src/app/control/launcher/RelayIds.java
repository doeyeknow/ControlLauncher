/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class RelayIds {
    private RelayIds() {
    }

    public static String walkieChannelId(int i, boolean z, String str) {
        if (!z) {
            return "open:" + i;
        }
        byte[] bArrDecodeKey = decodeKey(str);
        if (bArrDecodeKey == null) {
            return null;
        }
        return "priv:" + i + ":" + RelayKeys.fingerprint(bArrDecodeKey);
    }

    public static String chatChannelId(String str) {
        byte[] bArrDecodeKey = decodeKey(str);
        if (bArrDecodeKey == null) {
            return null;
        }
        return "chat:" + RelayKeys.fingerprint(bArrDecodeKey);
    }

    public static String dmChannelId(String str) {
        byte[] bArrDecodeKey = decodeKey(str);
        if (bArrDecodeKey == null) {
            return null;
        }
        return "dm:" + RelayKeys.fingerprint(bArrDecodeKey);
    }

    public static int wireNumber(int i, String str) {
        if (str != null && !str.isEmpty()) {
            String[] strArrSplit = str.split(":");
            if (strArrSplit.length >= 2) {
                try {
                    return Integer.parseInt(strArrSplit[1]);
                } catch (Exception e) {
                }
            }
        }
        return i;
    }

    public static byte[] decodeKey(String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        try {
            byte[] bArrB64StdDecode = RelayKeys.b64StdDecode(str.trim());
            if (bArrB64StdDecode.length == 32) {
                return bArrB64StdDecode;
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}
