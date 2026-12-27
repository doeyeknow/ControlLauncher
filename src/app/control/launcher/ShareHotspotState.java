/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;

public final class ShareHotspotState {
    private State state = State.IDLE;

    public enum State {
        IDLE,
        STARTING,
        RUNNING,
        STOPPING
    }

    public static final class Iface {
        public final List<String> ipv4Addresses;
        public final String name;
        public final boolean up;

        public Iface(String str, boolean z, List<String> list) {
            this.name = str;
            this.up = z;
            this.ipv4Addresses = list;
        }
    }

    public State state() {
        return this.state;
    }

    public boolean requestStart() {
        if (this.state != State.IDLE) {
            return false;
        }
        this.state = State.STARTING;
        return true;
    }

    public boolean onStarted() {
        if (this.state != State.STARTING) {
            return false;
        }
        this.state = State.RUNNING;
        return true;
    }

    public boolean onFailed() {
        if (this.state != State.STARTING) {
            return false;
        }
        this.state = State.IDLE;
        return true;
    }

    public boolean requestStop() {
        if (this.state != State.STARTING && this.state != State.RUNNING) {
            return false;
        }
        this.state = State.STOPPING;
        return true;
    }

    public boolean onStopped() {
        if (this.state == State.IDLE) {
            return false;
        }
        this.state = State.IDLE;
        return true;
    }

    public static String pickAddress(List<Iface> list) {
        if (list == null) {
            return null;
        }
        String[] strArr = {"ap", "softap", "swlan", "wlan", "p2p"};
        for (int i = 0; i < 5; i++) {
            String strFirstSiteLocal = firstSiteLocal(list, strArr[i]);
            if (strFirstSiteLocal != null) {
                return strFirstSiteLocal;
            }
        }
        return firstSiteLocal(list, null);
    }

    private static String firstSiteLocal(List<Iface> list, String str) {
        for (int i = 0; i < 2; i++) {
            for (Iface iface : list) {
                if (iface != null && iface.up && iface.name != null && (str == null || iface.name.startsWith(str))) {
                    if (iface.ipv4Addresses == null) {
                        continue;
                    } else {
                        for (String str2 : iface.ipv4Addresses) {
                            if (isSiteLocal(str2) && (i != 0 || str2.endsWith(".1"))) {
                                return str2;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    static boolean isSiteLocal(String str) {
        if (str == null) {
            return false;
        }
        String[] strArrSplit = str.split("\\.", -1);
        if (strArrSplit.length != 4) {
            return false;
        }
        int[] iArr = new int[4];
        for (int i = 0; i < 4; i++) {
            if (strArrSplit[i].isEmpty() || strArrSplit[i].length() > 3) {
                return false;
            }
            int i2 = 0;
            for (int i3 = 0; i3 < strArrSplit[i].length(); i3++) {
                char cCharAt = strArrSplit[i].charAt(i3);
                if (cCharAt < '0' || cCharAt > '9') {
                    return false;
                }
                i2 = (i2 * 10) + (cCharAt - '0');
            }
            if (i2 > 255) {
                return false;
            }
            iArr[i] = i2;
        }
        if (iArr[0] == 10) {
            return true;
        }
        if (iArr[0] != 172 || iArr[1] < 16 || iArr[1] > 31) {
            return iArr[0] == 192 && iArr[1] == 168;
        }
        return true;
    }
}
