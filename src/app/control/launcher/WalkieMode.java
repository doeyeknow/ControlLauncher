/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class WalkieMode {
    public static final long PROBE_INTERVAL_MS = 60000;
    public static final String STORE_AUTO = "auto";
    public static final String STORE_TEXT = "text";
    public static final String STORE_VOICE = "voice";
    public static final long TEXT_MIN_RTT_MS = 1200;
    public static final long VOICE_MAX_RTT_MS = 400;

    public enum Choice {
        AUTO,
        VOICE,
        TEXT
    }

    public enum Mode {
        VOICE,
        TEXT
    }

    public enum Probe {
        NONE,
        OK,
        FAILED
    }

    private WalkieMode() {
    }

    public static Choice parseChoice(String str) {
        if (STORE_VOICE.equals(str)) {
            return Choice.VOICE;
        }
        return "text".equals(str) ? Choice.TEXT : Choice.AUTO;
    }

    public static String storeChoice(Choice choice) {
        switch (choice) {
            case AUTO:
                return "auto";
            case TEXT:
                return "text";
            default:
                return STORE_VOICE;
        }
    }

    public static Mode decide(Choice choice, Mode mode, boolean z, Probe probe, long j) {
        if (mode == null) {
            mode = Mode.VOICE;
        }
        if (choice == Choice.VOICE) {
            return Mode.VOICE;
        }
        if (choice == Choice.TEXT) {
            return Mode.TEXT;
        }
        if (z) {
            return Mode.VOICE;
        }
        if (probe != Probe.OK) {
            return mode;
        }
        if (j <= 400) {
            return Mode.VOICE;
        }
        return j >= TEXT_MIN_RTT_MS ? Mode.TEXT : mode;
    }

    public static int signalBars(Probe probe, long j, boolean z) {
        if (z) {
            return 3;
        }
        switch (probe) {
            case OK:
                if (j <= 400) {
                    return 3;
                }
                return j >= TEXT_MIN_RTT_MS ? 1 : 2;
            case FAILED:
                return 0;
            default:
                return -1;
        }
    }

    public static String signalText(Probe probe, long j, boolean z) {
        switch (signalBars(probe, j, z)) {
            case 0:
                return "✕";
            case 1:
                return "▂";
            case 2:
                return "▂▄";
            case 3:
                return "▂▄▆";
            default:
                return "···";
        }
    }

    public static String describe(Choice choice, Mode mode, Probe probe, long j, boolean z, boolean z2) {
        StringBuilder sb = new StringBuilder();
        switch (choice) {
            case TEXT:
                sb.append("Text");
                break;
            case VOICE:
                sb.append("Voice");
                break;
            default:
                sb.append("Auto · ");
                if (z) {
                    sb.append("nearby link");
                } else if (probe == Probe.OK) {
                    sb.append(j).append(" ms");
                } else if (probe == Probe.FAILED) {
                    sb.append("unreachable");
                } else {
                    sb.append("no probe yet");
                }
                sb.append(" · ").append(mode == Mode.TEXT ? "Text" : "Voice");
                break;
        }
        if (mode == Mode.TEXT && z2) {
            sb.append(" · model not downloaded");
        }
        return sb.toString();
    }
}
