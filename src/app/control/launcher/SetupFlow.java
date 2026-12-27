/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class SetupFlow {
    public static final int STEP_ADB_PAIR = 1;
    public static final int STEP_COUNT = 6;
    public static final int STEP_DEVICE_OWNER = 0;
    public static final int STEP_ENABLE_ALL = 2;
    public static final int STEP_IMPORT = 4;
    public static final int STEP_NAME = 3;
    public static final int STEP_THEME = 5;

    public static int migrateV2Step(int i) {
        switch (i) {
            case 0:
                return 1;
            case 1:
                return 0;
            default:
                return clampStep(i);
        }
    }

    public static int migrateOldStep(int i) {
        switch (i) {
            case 0:
                return 3;
            case 1:
                return 2;
            case 2:
                return 4;
            case 3:
                return 5;
            default:
                return clampStep(i);
        }
    }

    private SetupFlow() {
    }

    public static boolean shouldShowSetup(boolean z) {
        return !z;
    }

    public static int nextStep(int i) {
        if (i < 0) {
            return 0;
        }
        if (i >= 5) {
            return 5;
        }
        return i + 1;
    }

    public static boolean completesSetup(int i) {
        return i >= 5;
    }

    public static int prevStep(int i) {
        if (i <= 0) {
            return 0;
        }
        if (i > 5) {
            return 5;
        }
        return i - 1;
    }

    public static int clampStep(int i) {
        if (i < 0) {
            return 0;
        }
        if (i > 5) {
            return 5;
        }
        return i;
    }

    public static String stepLabel(int i) {
        switch (i) {
            case 0:
                return "Device owner";
            case 1:
                return "Wireless ADB";
            case 2:
                return "Enable everything";
            case 3:
                return "Name";
            case 4:
                return "Import";
            case 5:
                return "Theme";
            default:
                return "Setup";
        }
    }

    public static String effectiveDisplayName(String str, String str2, boolean z) {
        if (z) {
            return str2 == null ? "" : str2;
        }
        return str == null ? "" : str;
    }
}
