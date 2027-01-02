package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 3.341 App Monitor event log (Tim: clicking app, data
 * inserted/modified database reported in log).
 * Local-only ring buffer per package: clicks, text/input,
 * activity/window, process notes, DB insert/update/delete
 * diffs. Filter/search/export/clear in App Monitor.
 * Privacy: stored in Control private prefs, never sent.
 *
 * 3.347 OOM repair: the old road read the whole 60k log
 * from prefs, concatenated a new 60k string and rewrote
 * prefs on EVERY accessibility event, and ran a full
 * getPackageInfo + signer hash per event to test
 * debuggable. Under a text/scroll event storm that churn
 * helped fill the 256MB heap until a binder
 * AccessibilityEvent allocation OOM'd. Now: debuggable
 * verdict cached per package (60s TTL), text/focus
 * sampled 1/sec, lines kept in a capped in-memory ring
 * and flushed to prefs at most every 3s, detail capped,
 * and logging drops entirely under heap pressure
 * (essential accessibility roads are unaffected).
 */
public final class MonitorLog341 {

    public static final String MARKER =
            "app-monitor-event-db-log-3.341";
    public static final String MARKER_347 =
            "monitor-log-batched-3.347";
    private static final int MAX_CHARS = 30000;
    private static final int MAX_LINES = 400;
    private static final int MAX_DETAIL = 300;
    private static final long FLUSH_EVERY_MS = 3000L;
    private static final long DEBUGGABLE_TTL_MS = 60000L;

    // pkg -> pending lines, newest first.
    private static final Map<String, ArrayDeque<String>>
            PENDING = new HashMap<>();
    private static final Map<String, Integer> PENDING_CHARS =
            new HashMap<>();
    private static final Map<String, Long> LAST_FLUSH =
            new HashMap<>();
    // pkg -> [debuggable?1:0, checkedAtMs]
    private static final Map<String, long[]> DEBUGGABLE =
            new HashMap<>();
    // pkg+kind -> last sampled at ms (text/focus throttle)
    private static final Map<String, Long> LAST_SAMPLE =
            new HashMap<>();

    private MonitorLog341() {
    }

    private static SharedPreferences prefs(Context ctx,
                                           String pkg) {
        return ctx.getSharedPreferences(
                "monitor341_" + pkg, Context.MODE_PRIVATE);
    }

    public static synchronized void add(Context ctx,
                                        String pkg,
                                        String kind,
                                        String detail) {
        if (ctx == null || pkg == null) return;
        try {
            if (detail != null
                    && detail.length() > MAX_DETAIL) {
                detail = detail.substring(0, MAX_DETAIL)
                        + "…";
            }
            String time = new SimpleDateFormat(
                    "HH:mm:ss.SSS", Locale.US)
                    .format(new Date());
            String line = time + " [" + kind + "] "
                    + detail + "\n";
            ArrayDeque<String> ring = PENDING.get(pkg);
            if (ring == null) {
                ring = new ArrayDeque<>();
                PENDING.put(pkg, ring);
                PENDING_CHARS.put(pkg, 0);
            }
            ring.addFirst(line);
            int chars = PENDING_CHARS.get(pkg)
                    + line.length();
            while (ring.size() > MAX_LINES
                    || chars > MAX_CHARS) {
                String dropped = ring.pollLast();
                if (dropped == null) break;
                chars -= dropped.length();
            }
            PENDING_CHARS.put(pkg, Math.max(0, chars));
            long now = System.currentTimeMillis();
            Long last = LAST_FLUSH.get(pkg);
            if (last == null
                    || now - last >= FLUSH_EVERY_MS) {
                flushLocked(ctx, pkg);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Caller holds the class lock. */
    private static void flushLocked(Context ctx, String pkg) {
        try {
            ArrayDeque<String> ring = PENDING.get(pkg);
            LAST_FLUSH.put(pkg, System.currentTimeMillis());
            if (ring == null || ring.isEmpty()) return;
            StringBuilder sb = new StringBuilder();
            for (String line : ring) sb.append(line);
            String old = prefs(ctx, pkg)
                    .getString("log", "");
            String next = sb.toString() + old;
            if (next.length() > MAX_CHARS) {
                next = next.substring(0, MAX_CHARS);
            }
            prefs(ctx, pkg).edit()
                    .putString("log", next).apply();
            ring.clear();
            PENDING_CHARS.put(pkg, 0);
        } catch (Throwable ignored) {
        }
    }

    /** 3.347: flush every pending ring (trim/shutdown). */
    public static synchronized void flushAll347(Context ctx) {
        if (ctx == null) return;
        for (String pkg
                : new java.util.ArrayList<>(PENDING.keySet())) {
            flushLocked(ctx, pkg);
        }
    }

    public static synchronized String log(Context ctx,
                                          String pkg) {
        flushLocked(ctx, pkg);
        return prefs(ctx, pkg).getString("log", "");
    }

    public static synchronized void clear(Context ctx,
                                          String pkg) {
        ArrayDeque<String> ring = PENDING.get(pkg);
        if (ring != null) ring.clear();
        PENDING_CHARS.put(pkg, 0);
        prefs(ctx, pkg).edit().remove("log").apply();
    }

    private static synchronized boolean debuggableCached(
            Context ctx, String pkg) {
        long now = System.currentTimeMillis();
        long[] hit = DEBUGGABLE.get(pkg);
        if (hit != null
                && now - hit[1] < DEBUGGABLE_TTL_MS) {
            return hit[0] != 0;
        }
        boolean debuggable = false;
        try {
            debuggable = InstalledAppTruth.of(ctx, pkg)
                    .debuggable;
        } catch (Throwable ignored) {
        }
        if (DEBUGGABLE.size() > 32) DEBUGGABLE.clear();
        DEBUGGABLE.put(pkg,
                new long[]{debuggable ? 1 : 0, now});
        return debuggable;
    }

    /** Accessibility event road (Beta decompiler only). */
    public static void noteEvent(Context ctx,
                                 AccessibilityEvent event) {
        try {
            int type = event.getEventType();
            // 3.382: touch/scroll/selection feed
            // the typing-pause guard only; never
            // monitor-logged (event-storm/OOM).
            if (type == AccessibilityEvent
                            .TYPE_TOUCH_INTERACTION_START
                    || type == AccessibilityEvent
                            .TYPE_TOUCH_INTERACTION_END
                    || type == AccessibilityEvent
                            .TYPE_VIEW_SCROLLED
                    || type == AccessibilityEvent
                            .TYPE_VIEW_TEXT_SELECTION_CHANGED
                    || type == AccessibilityEvent
                            .TYPE_VIEW_LONG_CLICKED) {
                return;
            }
            boolean essential =
                    type == AccessibilityEvent
                            .TYPE_VIEW_CLICKED
                    || type == AccessibilityEvent
                            .TYPE_WINDOW_STATE_CHANGED;
            // 3.347: monitor logging is nonessential.
            // Under heap pressure it drops first so the
            // accessibility service itself survives.
            int pressure = HeapGuard347.pressure();
            if (pressure >= HeapGuard347.CRITICAL
                    || (pressure >= HeapGuard347.WARN
                            && !essential)) {
                HeapGuard347.noteDroppedLog();
                return;
            }
            if (!Debugger341.betaOn(ctx)) return;
            CharSequence pkgCs = event.getPackageName();
            if (pkgCs == null) return;
            String pkg = pkgCs.toString();
            if (pkg.equals(ctx.getPackageName())
                    || pkg.startsWith("com.android.systemui")) {
                return;
            }
            // 3.344: monitor only the debuggable target,
            // never Control/debugger or release apps.
            if (!debuggableCached(ctx, pkg)) {
                return;
            }
            if (pkg.endsWith(".clone")) {
                pkg = pkg.substring(0, pkg.length() - 6);
            }
            String kind;
            if (type == AccessibilityEvent.TYPE_VIEW_CLICKED) {
                kind = "click";
            } else if (type == AccessibilityEvent
                    .TYPE_VIEW_TEXT_CHANGED) {
                kind = "text/input";
            } else if (type == AccessibilityEvent
                    .TYPE_WINDOW_STATE_CHANGED) {
                kind = "activity/window";
            } else if (type == AccessibilityEvent
                    .TYPE_VIEW_FOCUSED) {
                kind = "focus";
            } else {
                return;
            }
            // Sample high-frequency kinds at 1/sec/pkg.
            if (!essential) {
                long now = System.currentTimeMillis();
                synchronized (MonitorLog341.class) {
                    String key = pkg + "|" + kind;
                    Long last = LAST_SAMPLE.get(key);
                    if (last != null && now - last < 1000L) {
                        return;
                    }
                    if (LAST_SAMPLE.size() > 64) {
                        LAST_SAMPLE.clear();
                    }
                    LAST_SAMPLE.put(key, now);
                }
            }
            StringBuilder detail = new StringBuilder();
            if (event.getClassName() != null) {
                detail.append(event.getClassName());
            }
            if (!event.getText().isEmpty()) {
                String text = String.valueOf(
                        event.getText());
                if (text.length() > 120) {
                    text = text.substring(0, 120) + "…";
                }
                detail.append(" \"").append(text)
                        .append('"');
            }
            AccessibilityNodeInfo src = null;
            try {
                src = event.getSource();
                if (src != null) {
                    if (src.getViewIdResourceName() != null) {
                        detail.append(" id=")
                                .append(src
                                        .getViewIdResourceName());
                    }
                    if (src.getContentDescription() != null) {
                        detail.append(" desc=\"")
                                .append(src
                                        .getContentDescription())
                                .append('"');
                    }
                    android.graphics.Rect r =
                            new android.graphics.Rect();
                    src.getBoundsInScreen(r);
                    detail.append(" ")
                            .append(r.toShortString());
                }
            } catch (Throwable ignored) {
            } finally {
                if (src != null) src.recycle();
            }
            add(ctx, pkg, kind, detail.toString());
        } catch (Throwable ignored) {
        }
    }
}
