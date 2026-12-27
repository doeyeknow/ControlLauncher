/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.nio.charset.StandardCharsets;

public final class SentText {
    public final String mid;
    public final int plainBytes;
    public final String wire;
    public final int wireBytes;

    public SentText(String str, String str2, String str3) {
        this.mid = str == null ? "" : str;
        this.wire = str2 == null ? "" : str2;
        this.wireBytes = this.wire.getBytes(StandardCharsets.UTF_8).length;
        this.plainBytes = str3 == null ? 0 : str3.getBytes(StandardCharsets.UTF_8).length;
    }
}
