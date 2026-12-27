/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

final class DexDis {
    private static final boolean LOADED;

    static native String disassemble(byte[] bArr, String str, int i);

    static native String[] listMethods(byte[] bArr, String str);

    static {
        boolean z;
        try {
            System.loadLibrary("dexdis");
            z = true;
        } catch (Throwable th) {
            z = false;
        }
        LOADED = z;
    }

    private DexDis() {
    }

    static boolean available() {
        return LOADED;
    }
}
