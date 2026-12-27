/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

public final class SoundPackageAssembler {
    private final byte[][] chunks;
    private int crc;
    private final int expectedCount;
    private final int expectedId;
    private boolean poisoned;
    private int received;
    private int totalLen = -1;

    public SoundPackageAssembler(int i, int i2) {
        this.expectedId = i;
        this.expectedCount = Math.max(0, i2);
        this.chunks = new byte[this.expectedCount][];
    }

    public boolean accept(AudioKeyPayload.Decoded decoded) {
        if (decoded == null || decoded.kind != 7 || this.poisoned || decoded.pkgId != this.expectedId || decoded.pkgCount != this.expectedCount || decoded.pkgIndex < 0 || decoded.pkgIndex >= this.expectedCount || decoded.pkgData == null) {
            return false;
        }
        if (this.totalLen < 0) {
            this.totalLen = decoded.pkgTotal;
            this.crc = decoded.pkgCrc;
        } else if (decoded.pkgTotal != this.totalLen || decoded.pkgCrc != this.crc) {
            this.poisoned = true;
            return false;
        }
        byte[] bArr = this.chunks[decoded.pkgIndex];
        if (bArr != null) {
            if (bArr.length != decoded.pkgData.length) {
                this.poisoned = true;
                return false;
            }
            for (int i = 0; i < bArr.length; i++) {
                if (bArr[i] != decoded.pkgData[i]) {
                    this.poisoned = true;
                    return false;
                }
            }
            return true;
        }
        this.chunks[decoded.pkgIndex] = (byte[]) decoded.pkgData.clone();
        this.received++;
        return true;
    }

    public int receivedCount() {
        return this.received;
    }

    public int expectedCount() {
        return this.expectedCount;
    }

    public boolean complete() {
        return !this.poisoned && this.expectedCount > 0 && this.received == this.expectedCount;
    }

    public byte[] verifiedBytes() {
        if (!complete()) {
            return null;
        }
        byte[] bArr = new byte[this.totalLen];
        int length = 0;
        for (byte[] bArr2 : this.chunks) {
            if (bArr2.length + length > this.totalLen) {
                return null;
            }
            System.arraycopy(bArr2, 0, bArr, length, bArr2.length);
            length += bArr2.length;
        }
        if (length == this.totalLen && ((int) AudioKeyPayload.crc32(bArr)) == this.crc) {
            return bArr;
        }
        return null;
    }
}
