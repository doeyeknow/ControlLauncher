package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 3.341 App Monitor event log (Tim: clicking app, data
 * inserted/modified database reported in log).
 * Local-only ring buffer per package: clicks, text/input,
 * activity/window, process notes, DB insert/update/delete
 * diffs. Filter/search/export/clear in App Monitor.
 * Privacy: stored in Control private prefs, never sent.
 */
public final class MonitorLog341 {

    public static final String MARKER =
            "app-monitor-event-db-log-3.341";
    private static final int MAX_CHARS = 60000;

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
            String time = new SimpleDateFormat(
                    "HH:mm:ss.SSS", Locale.US)
                    .format(new Date());
            String line = time + " [" + kind + "] "
                    + detail + "\n";
            String old = prefs(ctx, pkg)
                    .getString("log", "");
            String next = line + old;
            if (next.length() > MAX_CHARS) {
                next = next.substring(0, MAX_CHARS);
            }
            prefs(ctx, pkg).edit()
                    .putString("log", next).apply();
        } catch (Throwable ignored) {
        }
    }

    public static String log(Context ctx, String pkg) {
        return prefs(ctx, pkg).getString("log", "");
    }

    public static void clear(Context ctx, String pkg) {
        prefs(ctx, pkg).edit().remove("log").apply();
    }

    /** Accessibility event road (Beta decompiler only). */
    public static void noteEvent(Context ctx,
                                 AccessibilityEvent event) {
        try {
            if (!Debugger341.betaOn(ctx)) return;
            CharSequence pkgCs = event.getPackageName();
            if (pkgCs == null) return;
            String pkg = pkgCs.toString();
            if (pkg.equals(ctx.getPackageName())
                    || pkg.startsWith("com.android.systemui")) {
                return;
            }
            int type = event.getEventType();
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
            StringBuilder detail = new StringBuilder();
            if (event.getClassName() != null) {
                detail.append(event.getClassName());
            }
            if (!event.getText().isEmpty()) {
                detail.append(" \"")
                        .append(event.getText()).append('"');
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
