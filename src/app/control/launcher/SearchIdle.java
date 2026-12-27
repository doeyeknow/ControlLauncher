/* M1 provenance: exact-patch-java. Verbatim from patches/src/SearchIdle.java. Baseline 3.294/499. */
package app.control.launcher;

/**
 * Search keyboard inactivity auto-close (3.151): 5 seconds,
 * per Tim. RingSearchBox.noteSearchActivity previously
 * borrowed CamProxy.ANNOUNCE_INTERVAL_MS (2000ms, shared —
 * unchanged); the smali hook now posts idleHide after
 * SEARCH_IDLE_HIDE_MS. No other search surface
 * (BrowserSearchPanel, Finder search, MessagesPage search)
 * has an idle-hide pattern.
 */
public final class SearchIdle {
    public static final long SEARCH_IDLE_HIDE_MS = 5000L;

    private SearchIdle() {}
}
