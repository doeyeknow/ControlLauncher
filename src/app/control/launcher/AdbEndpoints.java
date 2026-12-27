/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import java.net.InetAddress;

public final class AdbEndpoints {
    public static final int LOCALHOST_CONNECT_TIMEOUT_MS = 3000;

    private AdbEndpoints() {
    }

    public static InetAddress[] candidates(InetAddress inetAddress) {
        InetAddress loopbackAddress = InetAddress.getLoopbackAddress();
        if (inetAddress == null || inetAddress.equals(loopbackAddress)) {
            return new InetAddress[]{loopbackAddress};
        }
        return new InetAddress[]{loopbackAddress, inetAddress};
    }

    public static boolean isLocalhostProbe(InetAddress inetAddress, InetAddress inetAddress2) {
        return inetAddress != null && inetAddress.isLoopbackAddress() && (inetAddress2 == null || !inetAddress.equals(inetAddress2));
    }

    public static String describe(InetAddress inetAddress) {
        if (inetAddress == null) {
            return "unknown";
        }
        return inetAddress.isLoopbackAddress() ? "localhost" : inetAddress.getHostAddress();
    }
}
