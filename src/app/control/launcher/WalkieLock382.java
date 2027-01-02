package app.control.launcher;

import android.content.Context;

/**
 * 3.382 (Tim): swipe over the selected walkie
 * channel number locks to that channel. Locked:
 * spin/slider/tilt/volume tuning and tapping
 * another channel cannot retune; volume keys go
 * back to media volume; pressure/tap select still
 * opens the channel submenu, PTT still talks,
 * back still returns. Swipe over the number
 * again (or Lock/Unlock in the submenu) unlocks.
 * Lock persists across ring close/reopen until
 * unlocked. Module walkie_channel_lock default
 * ON; off: no lock gesture and any stored lock
 * is ignored (prior tuning exactly).
 */
public final class WalkieLock382 {

    public static final String MARKER =
            "walkie-channel-lock-3.382";
    private static final String PREF =
            "walkie_locked_encoded_382";

    private WalkieLock382() {}

    public static boolean moduleOn(Context ctx) {
        return ctx != null && Modules.isEnabled(ctx,
                Modules.WALKIE_CHANNEL_LOCK);
    }

    /** Locked encoded channel, 0 = unlocked. */
    public static int lockedEncoded(Context ctx) {
        if (!moduleOn(ctx)) return 0;
        try {
            int v = Prefs.get(ctx).getInt(PREF, 0);
            int slot = PrivateWalkie271.decodeSlot(v);
            return slot >= 1 && slot <= 50 ? v : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean isLocked(Context ctx,
            int encoded) {
        return encoded != 0
                && lockedEncoded(ctx) == encoded;
    }

    /** Toggle; returns locked encoded or 0. */
    public static int toggle(Context ctx,
            int encoded) {
        if (!moduleOn(ctx) || encoded == 0) {
            return 0;
        }
        int next = isLocked(ctx, encoded)
                ? 0 : encoded;
        set(ctx, next);
        return next;
    }

    public static void set(Context ctx, int encoded) {
        try {
            Prefs.get(ctx).edit()
                    .putInt(PREF, encoded).apply();
        } catch (Throwable ignored) {
        }
        try {
            StartupGuard.breadcrumb(ctx, MARKER
                    + (encoded == 0
                            ? " unlock"
                            : " lock ch"
                                    + PrivateWalkie271
                                            .decodeSlot(
                                                    encoded)
                                    + (PrivateWalkie271
                                            .isPublicEncoded(
                                                    encoded)
                                            ? " public"
                                            : "")));
        } catch (Throwable ignored) {
        }
    }
}
