/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

public final class WalletKeyRecovery {

    public enum Action {
        REGENERATE_SILENTLY,
        ASK_BEFORE_REGENERATE,
        GIVE_UP
    }

    private WalletKeyRecovery() {
    }

    public static Action decide(boolean z, Integer num, boolean z2) {
        if (!z || z2) {
            return Action.GIVE_UP;
        }
        return (num == null || num.intValue() > 0) ? Action.ASK_BEFORE_REGENERATE : Action.REGENERATE_SILENTLY;
    }

    public static String confirmTitle() {
        return "Create a new encryption key?";
    }

    public static String confirmBody() {
        return "The encryption key can't be used. Creating a new key means previously saved cards will stop opening and will need to be re-added.";
    }
}
