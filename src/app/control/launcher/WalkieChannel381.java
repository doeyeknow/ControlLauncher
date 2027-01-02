package app.control.launcher;

import android.content.Context;

import java.util.HashSet;
import java.util.Set;

/**
 * 3.381 (Tim): walkie channel submenu -- selecting a
 * channel in the ring enters Talk / Private-Public /
 * Listeners / Message board / Invite / Subscribe /
 * Mute / History / Settings. Module
 * walkie_channel_submenu (default ON); off: prior
 * tap-to-tune + LCD-tap settings exactly.
 *
 * Per-channel mute lives here: muted slots still
 * store thread/board entries, but background live
 * audio, read-aloud, autoplay and notifications are
 * silenced in SubscriptionService. Tuned-channel
 * audio in the ring/page is not muted (you chose to
 * be there); Quiet still governs read-aloud.
 */
public final class WalkieChannel381 {

    public static final String MARKER =
            "walkie-channel-submenu-3.381";
    private static final String PREF =
            "walkie_muted_slots_381";

    private WalkieChannel381() {}

    public static synchronized boolean isMuted(
            Context ctx, int slot) {
        if (ctx == null || slot < 1 || slot > 50) {
            return false;
        }
        try {
            return Prefs.get(ctx)
                    .getStringSet(PREF, null) != null
                    && Prefs.get(ctx)
                            .getStringSet(PREF, null)
                            .contains(String.valueOf(slot));
        } catch (Throwable t) {
            return false;
        }
    }

    public static synchronized boolean setMuted(
            Context ctx, int slot, boolean muted) {
        if (ctx == null || slot < 1 || slot > 50) {
            return false;
        }
        try {
            Set<String> cur = Prefs.get(ctx)
                    .getStringSet(PREF, null);
            Set<String> next = cur == null
                    ? new HashSet<String>()
                    : new HashSet<String>(cur);
            if (muted) {
                next.add(String.valueOf(slot));
            } else {
                next.remove(String.valueOf(slot));
            }
            Prefs.get(ctx).edit()
                    .putStringSet(PREF, next).apply();
            return muted;
        } catch (Throwable t) {
            return isMuted(ctx, slot);
        }
    }
}
