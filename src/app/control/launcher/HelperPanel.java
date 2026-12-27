/* M1 provenance: exact-patch-java. Verbatim from patches/src/HelperPanel.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Privileged helper control panel inside Deep view
 * (3.161, Tim: "the privileged helper isn't working" /
 * "build the helper into deep view").
 *
 * Honest architecture: the helper process itself must
 * run as shell uid (2000) via the ADB bridge +
 * app_process; it cannot literally run inside the app
 * process with the same privileges. Deep view is its
 * control panel: status, exact failure reason,
 * start/restart/stop, test transaction, pairing state,
 * auto-start toggle, recent logs, and backoff retry
 * when the bridge comes up. In-app fallback roads
 * (Shizuku, direct APIs) remain where they already
 * exist.
 *
 * Chain audited: deep_view_on gate ->
 * BridgeWatchdogService -> ADB connect (paired key) ->
 * shell bridge ping CURRENT (version >= 20) ->
 * START_HELPER -> app_process PrivilegedHelperMain
 * (expected app uid arg) -> HelperBinderProvider
 * (caller must be shell uid 2000) -> binder ->
 * ping tx1 (version >= 2) -> transactions incl.
 * shellContent tx19. Likely failure after the signer
 * reinstall: deep_view_on + ADB keys wiped, profile
 * carries no prefs, so watchdog/helper never attempt
 * until one wireless-debugging re-pair; stale bridge/
 * helper processes from the old install also hold the
 * old app uid/token and refuse the new install.
 */
public final class HelperPanel {

    private static final String TAG = "helper-panel";
    private static TextView statusView;
    private static TextView logView;
    private static int retryStep;
    private static Handler handler;

    private static Handler handler() {
        if (handler == null) {
            handler = new Handler(Looper.getMainLooper());
        }
        return handler;
    }

    private HelperPanel() {
    }

    // --------------------------------------------------
    // Pure diagnosis (harness-tested)
    // --------------------------------------------------

    public static String diagnose(boolean deepOn, boolean paired,
                                  String bridgeState,
                                  boolean helperRunning,
                                  String lastError) {
        if (helperRunning) {
            return "Helper running. Chain healthy: Deep view "
                    + "on, bridge current, binder delivered.";
        }
        if (!deepOn && !paired) {
            return "Not running: Deep view auto-start is off "
                    + "and the ADB key is not paired. This is "
                    + "the usual state after a reinstall "
                    + "(prefs and keys wiped). Turn auto-start "
                    + "on below, enable wireless debugging, "
                    + "then Enter pairing code once.";
        }
        if (!deepOn) {
            return "Not running: Deep view auto-start "
                    + "(deep_view_on) is off, so the watchdog "
                    + "and helper never attempt. Turn it on "
                    + "below.";
        }
        if (!paired) {
            return "Not running: ADB key not paired, so the "
                    + "bridge cannot start and the helper has "
                    + "no road in. Enable wireless debugging "
                    + "and Enter pairing code once.";
        }
        if ("STALE".equals(bridgeState)) {
            return "Not running: bridge is running old code "
                    + "(ping version < 20), so helper start "
                    + "is refused. Restart bridge/helper "
                    + "below; an old process from a previous "
                    + "install may hold the old app uid.";
        }
        if (!"CURRENT".equals(bridgeState)) {
            return "Not running: bridge is down (ping state "
                    + bridgeState + "). The helper starts "
                    + "only after the bridge answers CURRENT. "
                    + "Check wireless debugging is on and "
                    + "same Wi-Fi; watchdog retries with "
                    + "backoff.";
        }
        if (lastError != null && !lastError.isEmpty()) {
            return "Not running: bridge is current but helper "
                    + "start failed: " + lastError;
        }
        return "Not running: bridge is current; tap Restart "
                + "helper. If its binder never arrives, the "
                + "provider hand-off was rejected (caller "
                + "must be shell uid 2000) or an old helper "
                + "holds a stale app uid.";
    }

    public static long retryDelayMs(int step) {
        long[] delays = {5000L, 15000L, 30000L, 60000L, 120000L};
        if (step < 0) step = 0;
        return delays[Math.min(step, delays.length - 1)];
    }

    // --------------------------------------------------
    // Deep view integration
    // --------------------------------------------------

    public static void onDeepResume(final Activity activity) {
        try {
            if (activity == null) return;
            ensurePanel(activity);
            refresh(activity);
            scheduleRetry(activity);
        } catch (Throwable ignored) {
        }
    }

    private static void ensurePanel(final Activity activity) {
        View decor = activity.getWindow().getDecorView();
        if (decor.findViewWithTag(TAG) != null) return;
        LinearLayout column = findColumn(decor);
        if (column == null) return;
        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag(TAG);
        TextView title = new TextView(activity);
        title.setText("Privileged helper");
        title.setTextSize(18.0f);
        panel.addView(title);
        TextView note = new TextView(activity);
        note.setText("Runs as shell uid via the bridge; "
                + "Deep view is its control panel. It stops "
                + "at reboot and restarts with the bridge.");
        note.setTextSize(13.0f);
        panel.addView(note);
        statusView = new TextView(activity);
        statusView.setTextSize(14.0f);
        panel.addView(statusView);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(button(activity, "Restart helper",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        restart(activity);
                    }
                }));
        row.addView(button(activity, "Stop",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        stop(activity);
                    }
                }));
        row.addView(button(activity, "Test",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        test(activity);
                    }
                }));
        panel.addView(row);

        final Switch auto = new Switch(activity);
        auto.setText("Auto-start bridge + helper (Deep view)");
        auto.setChecked(deepOn(activity));
        auto.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        setDeepOn(activity, checked);
                        if (checked) {
                            kickWatchdog(activity);
                            ensureHelper(activity);
                        }
                        refresh(activity);
                    }
                });
        panel.addView(auto);
        final TextView debugStatus = new TextView(activity);
        debugStatus.setTextSize(13.0f);
        debugStatus.setText(DebugCommandReceiver
                .statusLine(activity)
                + " " + DebugCommandReceiver
                        .pendingLine(activity));
        panel.addView(debugStatus);
        LinearLayout debugRow = new LinearLayout(activity);
        debugRow.setOrientation(LinearLayout.HORIZONTAL);
        debugRow.addView(button(activity, "Arm debugger (30m)",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        DebugCommandReceiver.arm(activity);
                        debugStatus.setText(DebugCommandReceiver
                                .statusLine(activity));
                        refresh(activity);
                    }
                }));
        debugRow.addView(button(activity, "Disarm",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        DebugCommandReceiver.disarm(activity);
                        debugStatus.setText(DebugCommandReceiver
                                .statusLine(activity));
                    }
                }));
        debugRow.addView(button(activity, "Approve pending",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String result = DebugCommandReceiver
                                .approvePending(activity);
                        debugStatus.setText(result + "\n"
                                + DebugCommandReceiver
                                        .statusLine(activity));
                    }
                }));
        debugRow.addView(button(activity, "Reject pending",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        DebugCommandReceiver
                                .rejectPending(activity);
                        debugStatus.setText(DebugCommandReceiver
                                .statusLine(activity));
                    }
                }));
        panel.addView(debugRow);
        panel.addView(button(activity, "Sensor space (3D)",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activity.startActivity(new android.content
                                .Intent(activity,
                                        SensorSpaceActivity.class));
                    }
                }));
        panel.addView(button(activity,
                "System traffic monitor / VPN passthrough",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        activity.startActivity(new android.content
                                .Intent(activity,
                                        TrafficMonitorActivity
                                                .class));
                    }
                }));
        logView = new TextView(activity);
        logView.setTextSize(12.0f);
        panel.addView(logView);
        column.addView(panel);
    }

    private static Button button(Activity activity, String text,
                                 View.OnClickListener listener) {
        Button button = new Button(activity);
        button.setText(text);
        button.setOnClickListener(listener);
        return button;
    }

    private static LinearLayout findColumn(View view) {
        if (view instanceof ScrollView) {
            ScrollView scroll = (ScrollView) view;
            if (scroll.getChildCount() > 0
                    && scroll.getChildAt(0) instanceof LinearLayout) {
                return (LinearLayout) scroll.getChildAt(0);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                LinearLayout found = findColumn(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void scheduleRetry(final Activity activity) {
        handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (activity.isFinishing()) return;
                    if (helperRunning()) {
                        retryStep = 0;
                        refresh(activity);
                        return;
                    }
                    if (deepOn(activity)) {
                        ensureHelper(activity);
                    }
                    refresh(activity);
                    retryStep++;
                    if (retryStep <= 5) scheduleRetry(activity);
                } catch (Throwable ignored) {
                }
            }
        }, retryDelayMs(retryStep));
    }

    private static void refresh(final Activity activity) {
        if (statusView == null) return;
        statusView.setText("Checking helper chain…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String line = statusLine(activity);
                final String logs = recentLogs(activity);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (statusView != null) {
                            statusView.setText(line);
                        }
                        if (logView != null) {
                            logView.setText(logs);
                        }
                    }
                });
            }
        }, "helper-panel-refresh").start();
    }

    static String statusLine(Context context) {
        boolean deep = deepOn(context);
        boolean paired = paired(context);
        String bridge = bridgeState(context);
        boolean running = helperRunning();
        String helper = helperStatusLine(context);
        return diagnose(deep, paired, bridge, running, "")
                + "\nDeep view auto-start: " + (deep ? "on" : "off")
                + " · ADB key: " + (paired ? "paired" : "not paired")
                + " · Bridge: " + bridge
                + "\nHelper: " + helper;
    }

    private static void restart(final Activity activity) {
        statusView.setText("Restarting helper…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                stopHeld();
                kickWatchdog(activity);
                final String result = startHelper(activity);
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (statusView != null) {
                            statusView.setText(result);
                        }
                        refresh(activity);
                    }
                });
            }
        }, "helper-panel-restart").start();
    }

    private static void stop(final Activity activity) {
        stopHeld();
        refresh(activity);
    }

    private static void test(final Activity activity) {
        statusView.setText("Testing helper transaction…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String result;
                if (!helperRunning()) {
                    result = "Test failed: helper not running. "
                            + diagnose(deepOn(activity),
                                    paired(activity),
                                    bridgeState(activity),
                                    false, "");
                } else {
                    result = "Ping (tx1) ok. procNet (tx18): "
                            + callHelper("procNet")
                            + " shellContent (tx19): "
                            + shellContentTest();
                }
                final String line = result;
                activity.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (statusView != null) {
                            statusView.setText(line);
                        }
                    }
                });
            }
        }, "helper-panel-test").start();
    }

    // --------------------------------------------------
    // Reflection roads to original classes
    // --------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("control_prefs",
                Context.MODE_PRIVATE);
    }

    static boolean deepOn(Context context) {
        try {
            return prefs(context).getBoolean("deep_view_on", false);
        } catch (Throwable t) {
            return false;
        }
    }

    private static void setDeepOn(Context context, boolean on) {
        try {
            prefs(context).edit().putBoolean("deep_view_on", on)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    static boolean paired(Context context) {
        try {
            return prefs(context).getBoolean("adb_paired", false);
        } catch (Throwable t) {
            return false;
        }
    }

    private static Object callStatic(String className,
                                     String method,
                                     Class<?>[] types,
                                     Object... args) {
        try {
            Class<?> cls = Class.forName(
                    "app.control.launcher." + className);
            Method m = cls.getMethod(method, types);
            return m.invoke(null, args);
        } catch (Throwable t) {
            return null;
        }
    }

    static boolean helperRunning() {
        Object result = callStatic("PrivilegedHelperClient",
                "helperRunning", new Class<?>[0]);
        return result instanceof Boolean
                && ((Boolean) result).booleanValue();
    }

    private static String helperStatusLine(Context context) {
        Object result = callStatic("PrivilegedHelperClient",
                "statusLine", new Class<?>[]{Context.class},
                context);
        return result == null ? "status unavailable"
                : String.valueOf(result);
    }

    static String bridgeState(Context context) {
        try {
            Object response = callStatic("ShellBridgeClient",
                    "ping", new Class<?>[]{Context.class}, context);
            if (response == null) return "UNKNOWN";
            Field okField = response.getClass().getField("ok");
            Field versionField =
                    response.getClass().getField("bridgeVersion");
            boolean ok = okField.getBoolean(response);
            int version = versionField.getInt(response);
            if (!ok) return "NOT_RUNNING";
            return version >= 20 ? "CURRENT (v" + version + ")"
                    : "STALE";
        } catch (Throwable t) {
            return "UNKNOWN";
        }
    }

    private static void kickWatchdog(Context context) {
        callStatic("BridgeWatchdogService", "kick",
                new Class<?>[]{Context.class}, context);
    }

    private static void ensureHelper(Context context) {
        try {
            Class<?> client = Class.forName(
                    "app.control.launcher.PrivilegedHelperClient");
            Method ensure = client.getMethod("ensureAutoStarted",
                    Context.class, String.class, boolean.class,
                    Runnable.class);
            ensure.invoke(null, context, "deep-view-panel",
                    Boolean.TRUE, null);
        } catch (Throwable ignored) {
        }
    }

    private static String startHelper(Context context) {
        Object result = callStatic("PrivilegedHelperClient",
                "start", new Class<?>[]{Context.class}, context);
        return resultMessage(result,
                "Helper start returned no result.");
    }

    private static void stopHeld() {
        callStatic("PrivilegedHelperClient", "stopHeld",
                new Class<?>[0]);
    }

    private static String callHelper(String method) {
        Object result = callStatic("PrivilegedHelperClient",
                method, new Class<?>[0]);
        return resultMessage(result, "no result");
    }

    private static String shellContentTest() {
        Object result = callStatic("PrivilegedHelperClient",
                "shellContent", new Class<?>[]{String.class},
                "content query --uri "
                        + "'content://settings/global' "
                        + "--projection name");
        String message = resultMessage(result, "no result");
        return message.length() > 160
                ? message.substring(0, 160) + "…" : message;
    }

    private static String resultMessage(Object result,
                                        String fallback) {
        if (result == null) return fallback;
        try {
            Field ok = result.getClass().getField("ok");
            Field message = result.getClass().getField("message");
            return (ok.getBoolean(result) ? "ok: " : "failed: ")
                    + String.valueOf(message.get(result));
        } catch (Throwable t) {
            return String.valueOf(result);
        }
    }

    private static String recentLogs(Context context) {
        try {
            Object entries = callStatic("OwnLog", "entries",
                    new Class<?>[]{Context.class}, context);
            if (!(entries instanceof List)) return "";
            StringBuilder sb = new StringBuilder();
            int shown = 0;
            List<?> list = (List<?>) entries;
            for (int i = list.size() - 1; i >= 0 && shown < 6;
                 i--) {
                Object entry = list.get(i);
                String text = String.valueOf(entry);
                if (text.toLowerCase().contains("helper")
                        || text.toLowerCase().contains("bridge")) {
                    sb.append(text).append('\n');
                    shown++;
                }
            }
            return sb.length() == 0 ? ""
                    : "Recent helper/bridge log:\n" + sb;
        } catch (Throwable t) {
            return "";
        }
    }
}
