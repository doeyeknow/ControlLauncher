/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HoldEventParser {
    public static final int ABS_MT_POSITION_X = 53;
    public static final int ABS_MT_POSITION_Y = 54;
    public static final int ABS_MT_SLOT = 47;
    public static final int ABS_MT_TRACKING_ID = 57;
    public static final int ABS_X = 0;
    public static final int ABS_Y = 1;
    public static final int BTN_TOUCH = 330;
    public static final int EV_ABS = 3;
    public static final int EV_KEY = 1;
    public static final int EV_SYN = 0;
    private static final Pattern LINE = Pattern.compile("\\[\\s*(\\d+)\\.(\\d{1,6})\\]\\s+\\S+:\\s+([0-9a-fA-F]+)\\s+([0-9a-fA-F]+)\\s+([0-9a-fA-F]+)");
    public static final int SYN_REPORT = 0;
    private long anchorMs;
    private double anchorNx;
    private double anchorNy;
    private boolean anchorSet;
    private boolean cancelled;
    private boolean down;
    private boolean fired;
    private long framesSeen;
    private boolean havePos;
    private final long holdMs;
    private long holdsFired;
    private final Listener listener;
    private final int maxX;
    private final int maxY;
    private final int minX;
    private final int minY;
    private int posX;
    private int posY;
    private final double radiusNorm;
    private boolean seenMt;
    private int slot;

    public interface Listener {
        void onHold(Hold hold);
    }

    public static final class Hold {
        public final long atMs;
        public final double nx;
        public final double ny;

        public Hold(double d, double d2, long j) {
            this.nx = d;
            this.ny = d2;
            this.atMs = j;
        }
    }

    public HoldEventParser(int i, int i2, int i3, int i4, double d, long j, Listener listener) {
        this.minX = i;
        this.maxX = i2;
        this.minY = i3;
        this.maxY = i4;
        this.radiusNorm = d;
        this.holdMs = j;
        this.listener = listener;
    }

    public void feedLine(String str) {
        if (str == null) {
            return;
        }
        Matcher matcher = LINE.matcher(str.trim());
        if (matcher.find()) {
            try {
                feedEvent(Integer.parseInt(matcher.group(3), 16), Integer.parseInt(matcher.group(4), 16), (int) Long.parseLong(matcher.group(5), 16), (Long.parseLong(matcher.group(1)) * 1000) + fracToMs(matcher.group(2)));
            } catch (Exception e) {
            }
        }
    }

    private static long fracToMs(String str) {
        while (str.length() < 6) {
            str = str + "0";
        }
        return Long.parseLong(str) / 1000;
    }

    public synchronized void feedEvent(int i, int i2, int i3, long j) {
        try {
            if (i == 0 && i2 == 0) {
                evaluateFrame(j);
                return;
            }
            if (i == 3) {
                switch (i2) {
                    case 0:
                        if (!this.seenMt) {
                            this.posX = i3;
                            this.havePos = true;
                        }
                        return;
                    case 1:
                        if (!this.seenMt) {
                            this.posY = i3;
                            this.havePos = true;
                        }
                        return;
                    case 47:
                        this.slot = i3;
                        return;
                    case 53:
                        this.seenMt = true;
                        if (this.slot == 0) {
                            this.posX = i3;
                            this.havePos = true;
                        }
                        return;
                    case 54:
                        this.seenMt = true;
                        if (this.slot == 0) {
                            this.posY = i3;
                            this.havePos = true;
                        }
                        return;
                    case 57:
                        this.seenMt = true;
                        if (this.slot != 0) {
                            return;
                        }
                        if (i3 >= 0) {
                            press();
                        } else {
                            release();
                        }
                        return;
                    default:
                        return;
                }
            }
            if (i == 1 && i2 == 330 && !this.seenMt) {
                if (i3 != 0) {
                    press();
                } else {
                    release();
                }
            }
        } catch (Throwable th) {
            throw th;
        }
    }

    private void press() {
        if (this.down) {
            return;
        }
        this.down = true;
        this.cancelled = false;
        this.fired = false;
        this.anchorSet = false;
    }

    private void release() {
        this.down = false;
        this.cancelled = false;
        this.fired = false;
        this.anchorSet = false;
        this.havePos = false;
    }

    private void evaluateFrame(long j) {
        this.framesSeen++;
        evaluate(j);
    }

    public synchronized void evaluateAt(long j) {
        evaluate(j);
    }

    private void evaluate(long j) {
        if (!this.down || this.cancelled || this.fired || !this.havePos) {
            return;
        }
        if (!this.anchorSet) {
            this.anchorNx = normX(this.posX);
            this.anchorNy = normY(this.posY);
            this.anchorMs = j;
            this.anchorSet = true;
            return;
        }
        double dNormX = normX(this.posX) - this.anchorNx;
        double dNormY = normY(this.posY) - this.anchorNy;
        if ((dNormX * dNormX) + (dNormY * dNormY) > this.radiusNorm * this.radiusNorm) {
            this.cancelled = true;
            return;
        }
        if (j - this.anchorMs > this.holdMs) {
            this.fired = true;
            this.holdsFired++;
            if (this.listener != null) {
                this.listener.onHold(new Hold(this.anchorNx, this.anchorNy, j));
            }
        }
    }

    private double normX(int i) {
        if (this.maxX <= this.minX) {
            return 0.0d;
        }
        return ((double) (i - this.minX)) / ((double) (this.maxX - this.minX));
    }

    private double normY(int i) {
        if (this.maxY <= this.minY) {
            return 0.0d;
        }
        return ((double) (i - this.minY)) / ((double) (this.maxY - this.minY));
    }

    public synchronized long framesSeen() {
        return this.framesSeen;
    }

    public synchronized long holdsFired() {
        return this.holdsFired;
    }

    public synchronized void reset() {
        this.seenMt = false;
        this.slot = 0;
        this.down = false;
        this.cancelled = false;
        this.fired = false;
        this.havePos = false;
        this.anchorSet = false;
        this.framesSeen = 0L;
        this.holdsFired = 0L;
    }
}
