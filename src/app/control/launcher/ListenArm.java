/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class ListenArm {
    public static final int IDLE = 0;
    public static final int LISTENING = 1;
    public static final int TAP_CONFIRMED = 2;
    private int state = 0;

    public int state() {
        return this.state;
    }

    public boolean isListening() {
        return this.state == 1 || this.state == 2;
    }

    public boolean tapConfirmed() {
        return this.state == 2;
    }

    public boolean arm() {
        if (this.state != 0) {
            return false;
        }
        this.state = 1;
        return true;
    }

    public boolean tap() {
        if (this.state == 0) {
            return false;
        }
        this.state = 2;
        return true;
    }

    public boolean timeout() {
        if (this.state == 0) {
            return false;
        }
        this.state = 0;
        return true;
    }

    public void disarm() {
        this.state = 0;
    }
}
