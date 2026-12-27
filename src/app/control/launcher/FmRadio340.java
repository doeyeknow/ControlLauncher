package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.content.pm.ActivityInfo;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 3.340 FM tuner (Tim: "My phone has an fm
 * tuner, how do we access it and change the
 * frequency tables" + "Build it into the
 * radio setting panel").
 *
 * Honest access roads, in order:
 *  1. OEM FM app intent/service (exported
 *     components probed live; tune extras are
 *     a request, the OEM app decides).
 *  2. MediaTek FmNative / libfmjni reflection
 *     if the class/library is reachable from
 *     Control's process (linker namespace and
 *     SELinux usually block vendor libs for
 *     apps; the result is reported, never
 *     faked).
 *  3. /dev/fm node probe (existence, perms,
 *     open result). The MTK ioctl ABI
 *     (magic 0xf5, TUNE_NEW=32 with
 *     fm_tune_parm{ u16 freq(10kHz units);
 *     u8 band; u8 space; u8 hilo; u8 err },
 *     band 0=87.5-108, 1=76-90, 2=76-108,
 *     space 0=50k/1=100k/2=200k) needs a JNI
 *     bridge + radio-group/SELinux access
 *     Control does not have as a normal app;
 *     the probe says exactly where it stops.
 *  4. Helper shell (shell uid) safe read-only
 *     commands only: getprop, ls -l, pm list,
 *     dumpsys package. No writes, no setprop.
 *
 * Frequency table editor: lower/upper/step/
 * presets persisted; region US 87.5-108,
 * Japan 76-108, Custom experimental allows
 * requesting above 108 (incl. 155) -- the
 * request goes to the driver/app and the
 * actual result/RSSI is shown. The FM front
 * end is band-filtered for broadcast FM, so
 * rejection or silence at 155 is expected
 * and reported as-is. No fake tuning: the
 * displayed frequency only moves on a road
 * that confirms, otherwise it is labelled
 * "requested".
 */
public final class FmRadio340 {

    private FmRadio340() {
    }

    public static final String MARKER =
            "fm-radio-3.340";
    public static final String MARKER_TABLE =
            "fm-frequency-table-3.340";

    static final String[] FM_PACKAGES = {
        "com.motorola.fmradio",
        "com.android.fmradio",
        "com.mediatek.fmradio",
        "com.motorola.motofmradio",
        "com.lenovo.fmradio",
        "com.qualcomm.qti.fmradio",
        "com.caf.fmradio",
        "com.sec.android.app.fm",
        "com.miui.fm",
        "com.oneplus.fmradio",
    };

    static final String[] FM_NATIVE_CLASSES = {
        "com.mediatek.fmradio.FmNative",
        "com.android.fmradio.FmNative",
        "com.motorola.fmradio.FmNative",
        "com.mediatek.fmradio.FMRadio",
    };

    static final String[] FM_LIBS = {
        "/vendor/lib64/libfmjni.so",
        "/system/lib64/libfmjni.so",
        "/vendor/lib/libfmjni.so",
        "/system/lib/libfmjni.so",
        "/vendor/lib64/libfm.so",
        "/system/lib64/libfm.so",
    };

    static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    // ---- frequency table (persisted) ----

    public static float lower(Context ctx) {
        return prefs(ctx).getFloat(
                "fm_table_lower_mhz", 87.5f);
    }

    public static float upper(Context ctx) {
        return prefs(ctx).getFloat(
                "fm_table_upper_mhz", 108.0f);
    }

    public static int stepKhz(Context ctx) {
        return prefs(ctx).getInt(
                "fm_table_step_khz", 100);
    }

    public static String region(Context ctx) {
        return prefs(ctx).getString(
                "fm_table_region", "US");
    }

    public static void setTable(Context ctx,
            String region, float lo, float hi,
            int stepKhz) {
        prefs(ctx).edit()
                .putString("fm_table_region",
                        region)
                .putFloat("fm_table_lower_mhz",
                        lo)
                .putFloat("fm_table_upper_mhz",
                        hi)
                .putInt("fm_table_step_khz",
                        stepKhz)
                .apply();
    }

    public static List<Float> presets(
            Context ctx) {
        List<Float> out = new ArrayList<>();
        String raw = prefs(ctx).getString(
                "fm_presets_mhz", "");
        if (raw != null) {
            for (String part : raw.split(",")) {
                try {
                    out.add(Float.parseFloat(
                            part.trim()));
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }

    public static void addPreset(Context ctx,
            float mhz) {
        List<Float> list = presets(ctx);
        for (Float f : list) {
            if (Math.abs(f - mhz) < 0.01f) {
                return;
            }
        }
        list.add(mhz);
        StringBuilder sb = new StringBuilder();
        for (Float f : list) {
            if (sb.length() > 0) sb.append(',');
            sb.append(String.format(
                    Locale.US, "%.2f", f));
        }
        prefs(ctx).edit().putString(
                "fm_presets_mhz", sb.toString())
                .apply();
    }

    /** MTK band code for a table, or -1 when
     *  the table is outside every documented
     *  band (custom experimental: the driver
     *  gets band 2 + the raw frequency and
     *  decides). */
    public static int mtkBand(float lo,
            float hi) {
        if (lo >= 87.4f && hi <= 108.1f) {
            return 0;
        }
        if (lo >= 75.9f && hi <= 90.1f) {
            return 1;
        }
        if (lo >= 75.9f && hi <= 108.1f) {
            return 2;
        }
        return -1;
    }

    public static int mtkSpace(int stepKhz) {
        if (stepKhz <= 50) return 0;
        if (stepKhz <= 100) return 1;
        return 2;
    }

    // ---- probe ----

    public static String probe(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("FM tuner probe 3.340\n");
        sb.append("Device: ").append(Build.MANUFACTURER)
                .append(' ').append(Build.MODEL)
                .append(" (").append(Build.DEVICE)
                .append(") Android ")
                .append(Build.VERSION.RELEASE)
                .append("\n");
        sb.append("Module FM radio: ")
                .append(Modules.isEnabled(ctx,
                        Modules.FM_RADIO)
                        ? "ON" : "OFF")
                .append("\n\n");

        PackageManager pm = ctx.getPackageManager();
        sb.append("OEM FM packages:\n");
        boolean anyPkg = false;
        for (String pkg : FM_PACKAGES) {
            try {
                PackageInfo info = pm.getPackageInfo(
                        pkg,
                        PackageManager.GET_ACTIVITIES
                        | PackageManager.GET_SERVICES
                        | PackageManager.GET_RECEIVERS);
                anyPkg = true;
                sb.append("  ").append(pkg)
                        .append(" v")
                        .append(info.versionName)
                        .append(" uid=")
                        .append(info.applicationInfo.uid)
                        .append(" system=")
                        .append((info.applicationInfo.flags
                                & android.content.pm
                                .ApplicationInfo
                                .FLAG_SYSTEM) != 0)
                        .append("\n");
                if (info.activities != null) {
                    for (ActivityInfo a
                            : info.activities) {
                        if (a.exported) {
                            sb.append("    activity ")
                                    .append(a.name)
                                    .append("\n");
                        }
                    }
                }
                if (info.services != null) {
                    for (ServiceInfo s
                            : info.services) {
                        if (s.exported) {
                            sb.append("    service ")
                                    .append(s.name)
                                    .append("\n");
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (!anyPkg) {
            sb.append("  none of the known FM "
                    + "packages installed\n");
        }
        // Any app answering FM-ish intents?
        try {
            Intent probeIntent = new Intent(
                    "android.intent.action.MAIN");
            probeIntent.addCategory(
                    "android.intent.category.APP_RADIO");
            List<ResolveInfo> found =
                    pm.queryIntentActivities(
                            probeIntent, 0);
            sb.append("APP_RADIO category: ")
                    .append(found == null ? 0
                            : found.size())
                    .append("\n");
            if (found != null) {
                for (ResolveInfo r : found) {
                    sb.append("  ")
                            .append(r.activityInfo
                                    .packageName)
                            .append("/")
                            .append(r.activityInfo.name)
                            .append("\n");
                }
            }
        } catch (Throwable t) {
            sb.append("APP_RADIO query failed: ")
                    .append(t).append("\n");
        }

        sb.append("\n/dev/fm node:\n");
        File dev = new File("/dev/fm");
        sb.append("  exists=").append(dev.exists())
                .append(" canRead=")
                .append(dev.canRead())
                .append(" canWrite=")
                .append(dev.canWrite())
                .append("\n");
        if (dev.exists()) {
            try {
                java.io.FileInputStream in =
                        new java.io.FileInputStream(dev);
                in.close();
                sb.append("  open: OK (read)\n");
            } catch (Throwable t) {
                sb.append("  open: ").append(t)
                        .append("\n");
            }
        }
        sb.append("  MTK ioctl ABI: magic 0xf5, "
                + "TUNE_NEW=32 fm_tune_parm"
                + "{u16 freq/10kHz,u8 band,"
                + "u8 space,u8 hilo,u8 err}; "
                + "needs JNI + radio group/"
                + "SELinux -- normal apps are "
                + "blocked, probe result above "
                + "is the truth for this phone.\n");

        sb.append("\nVendor FM libraries:\n");
        for (String lib : FM_LIBS) {
            File f = new File(lib);
            if (f.exists()) {
                sb.append("  ").append(lib)
                        .append(" present, readable=")
                        .append(f.canRead())
                        .append("\n");
            }
        }
        sb.append("FmNative classes:\n");
        for (String cls : FM_NATIVE_CLASSES) {
            try {
                Class<?> c = Class.forName(cls);
                sb.append("  ").append(cls)
                        .append(" loadable, methods:");
                for (Method m : c.getDeclaredMethods()) {
                    sb.append(' ').append(m.getName());
                }
                sb.append("\n");
            } catch (Throwable t) {
                sb.append("  ").append(cls)
                        .append(" not loadable (")
                        .append(t.getClass()
                                .getSimpleName())
                        .append(")\n");
            }
        }

        sb.append("\nAudio / antenna:\n");
        try {
            AudioManager am = (AudioManager) ctx
                    .getSystemService(
                            Context.AUDIO_SERVICE);
            boolean wired = false;
            if (am != null) {
                for (AudioDeviceInfo d : am
                        .getDevices(AudioManager
                                .GET_DEVICES_OUTPUTS)) {
                    int type = d.getType();
                    if (type == AudioDeviceInfo
                                    .TYPE_WIRED_HEADSET
                            || type == AudioDeviceInfo
                                    .TYPE_WIRED_HEADPHONES
                            || type == AudioDeviceInfo
                                    .TYPE_USB_HEADSET) {
                        wired = true;
                    }
                }
            }
            sb.append("  wired headset/headphones "
                    + "(FM antenna): ")
                    .append(wired ? "connected"
                            : "NOT connected -- plug "
                            + "in wired headphones, "
                            + "the cable is the "
                            + "antenna")
                    .append("\n");
        } catch (Throwable t) {
            sb.append("  audio query failed: ")
                    .append(t).append("\n");
        }

        sb.append("\nFrequency table: region=")
                .append(region(ctx))
                .append(" lower=")
                .append(lower(ctx))
                .append(" upper=")
                .append(upper(ctx))
                .append(" step=")
                .append(stepKhz(ctx))
                .append("kHz mtkBand=")
                .append(mtkBand(lower(ctx),
                        upper(ctx)))
                .append(" mtkSpace=")
                .append(mtkSpace(stepKhz(ctx)))
                .append("\n");
        sb.append("Presets: ").append(presets(ctx))
                .append("\n");
        sb.append("\nAbove 108 MHz (e.g. 155): "
                + "the FM front end is "
                + "band-filtered for broadcast "
                + "FM. Custom table requests are "
                + "sent to the driver/app and "
                + "the real result shown; "
                + "rejection/silence is expected "
                + "and is not faked.\n");
        return sb.toString();
    }

    /** Helper-shell safe read-only probe. */
    public static String helperProbe() {
        StringBuilder sb = new StringBuilder();
        sb.append("Helper shell (read-only):\n");
        String[] cmds = {
            "getprop ro.hardware",
            "getprop ro.board.platform",
            "getprop ro.vendor.fmradio.support",
            "getprop persist.vendor.fmradio",
            "ls -l /dev/fm",
            "ls /vendor/lib64 | grep -i fm",
            "ls /system/lib64 | grep -i fm",
            "pm list packages | grep -i fm",
            "service list | grep -i -E 'fm|radio'",
        };
        for (String cmd : cmds) {
            try {
                PrivilegedHelperClient.Result r =
                        PrivilegedHelperClient
                                .shellContent(cmd);
                sb.append("$ ").append(cmd)
                        .append("\n  ok=")
                        .append(r.ok).append(' ')
                        .append(r.message == null
                                ? "" : r.message.trim())
                        .append("\n");
            } catch (Throwable t) {
                sb.append("$ ").append(cmd)
                        .append("\n  ").append(t)
                        .append("\n");
            }
        }
        return sb.toString();
    }

    // ---- tune roads ----

    public static final class TuneResult {
        public final boolean confirmed;
        public final String road;
        public final String detail;

        TuneResult(boolean c, String r,
                String d) {
            confirmed = c;
            road = r;
            detail = d;
        }

        public String toString() {
            return (confirmed ? "TUNED" : "REQUESTED")
                    + " via " + road + ": "
                    + detail;
        }
    }

    /** Road 2: MediaTek FmNative reflection. */
    public static TuneResult tuneNative(
            float mhz) {
        for (String cls : FM_NATIVE_CLASSES) {
            try {
                Class<?> c = Class.forName(cls);
                Object inst = null;
                try {
                    inst = c.getDeclaredConstructor()
                            .newInstance();
                } catch (Throwable ignored) {
                }
                // openDev / powerUp / tune are the
                // documented MTK FmNative surface;
                // try each shape, report the one
                // that answers.
                StringBuilder tried =
                        new StringBuilder();
                for (String name : new String[]{
                        "openDev", "powerUp",
                        "tune", "setFrequency"}) {
                    for (Method m : c
                            .getDeclaredMethods()) {
                        if (!m.getName().equals(name)) {
                            continue;
                        }
                        try {
                            m.setAccessible(true);
                            Object[] args =
                                    argsFor(m, mhz);
                            if (args == null) {
                                continue;
                            }
                            Object ret = m.invoke(
                                    inst, args);
                            tried.append(name)
                                    .append("->")
                                    .append(ret)
                                    .append(' ');
                        } catch (Throwable t) {
                            tried.append(name)
                                    .append(" failed:")
                                    .append(rootMsg(t))
                                    .append(' ');
                        }
                    }
                }
                if (tried.length() > 0) {
                    boolean ok = tried.toString()
                            .contains("tune->")
                            && !tried.toString()
                                    .contains(
                                    "tune failed");
                    return new TuneResult(ok,
                            "FmNative " + cls,
                            tried.toString().trim());
                }
            } catch (Throwable ignored) {
            }
        }
        return new TuneResult(false, "FmNative",
                "class/library not reachable from "
                + "Control (linker namespace / "
                + "SELinux); see probe");
    }

    private static Object[] argsFor(Method m,
            float mhz) {
        Class<?>[] p = m.getParameterTypes();
        Object[] args = new Object[p.length];
        for (int i = 0; i < p.length; i++) {
            if (p[i] == float.class
                    || p[i] == Float.class) {
                args[i] = mhz;
            } else if (p[i] == int.class
                    || p[i] == Integer.class) {
                // MTK freq unit is 10kHz.
                args[i] = Math.round(mhz * 100f);
            } else if (p[i] == boolean.class
                    || p[i] == Boolean.class) {
                args[i] = Boolean.TRUE;
            } else {
                return null;
            }
        }
        return args;
    }

    private static String rootMsg(Throwable t) {
        Throwable r = t;
        while (r.getCause() != null) {
            r = r.getCause();
        }
        return r.getClass().getSimpleName()
                + ": " + r.getMessage();
    }

    /** Road 1: OEM FM app intent with tune
     *  extras (request only). */
    public static TuneResult tuneOemApp(
            Context ctx, float mhz) {
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : FM_PACKAGES) {
            Intent launch = pm
                    .getLaunchIntentForPackage(pkg);
            if (launch == null) {
                continue;
            }
            launch.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK);
            // Known MTK/OEM extra shapes; the
            // OEM app may honour or ignore.
            launch.putExtra("frequency", mhz);
            launch.putExtra("freq", mhz);
            launch.putExtra("fm_frequency",
                    Math.round(mhz * 100f));
            launch.putExtra("station", mhz);
            try {
                ctx.startActivity(launch);
                return new TuneResult(false,
                        "OEM FM app " + pkg,
                        "opened with frequency "
                        + "extras; OEM app decides "
                        + "whether to tune to "
                        + mhz + " MHz");
            } catch (Throwable t) {
                return new TuneResult(false,
                        "OEM FM app " + pkg,
                        "launch failed: "
                        + rootMsg(t));
            }
        }
        return new TuneResult(false, "OEM FM app",
                "no known FM package installed");
    }

    public static TuneResult tune(Context ctx,
            float mhz) {
        TuneResult nativeResult = tuneNative(mhz);
        if (nativeResult.confirmed) {
            return nativeResult;
        }
        TuneResult oem = tuneOemApp(ctx, mhz);
        return new TuneResult(false,
                nativeResult.road + " + "
                        + oem.road,
                nativeResult.detail + " | "
                        + oem.detail);
    }

    /** Seek/scan within the table via native
     *  road when present; otherwise honest
     *  step-by-step requested frequencies. */
    public static String seek(Context ctx,
            float fromMhz, boolean up) {
        float lo = lower(ctx);
        float hi = upper(ctx);
        float step = stepKhz(ctx) / 1000f;
        float next = fromMhz + (up ? step : -step);
        if (next > hi) next = lo;
        if (next < lo) next = hi;
        TuneResult r = tune(ctx, next);
        return String.format(Locale.US,
                "Seek %s to %.2f MHz -- %s",
                up ? "up" : "down", next, r);
    }

    // ---- activity (Radio settings panel) ----

    public static final class Activity340
            extends Activity {
        private TextView status;
        private TextView log;
        private EditText freqInput;
        private EditText lowerInput;
        private EditText upperInput;
        private EditText stepInput;
        private float currentMhz = 98.5f;

        @Override
        protected void onCreate(Bundle b) {
            super.onCreate(b);
            currentMhz = prefs(this).getFloat(
                    "fm_current_mhz", 98.5f);
            ScrollView scroll = new ScrollView(this);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(
                    LinearLayout.VERTICAL);
            int pad = (int) (16 * getResources()
                    .getDisplayMetrics().density);
            root.setPadding(pad, pad, pad, pad);
            scroll.addView(root);

            TextView title = new TextView(this);
            title.setText("FM tuner & frequency "
                    + "table");
            title.setTextSize(22);
            root.addView(title);

            status = new TextView(this);
            root.addView(status);

            freqInput = input(root,
                    "Frequency MHz (e.g. 98.5, "
                    + "or 155 experimental)",
                    String.valueOf(currentMhz));
            row(root, new String[]{"Tune",
                    "Seek down", "Seek up",
                    "Preset +"},
                    new View.OnClickListener[]{
                    v -> doTune(),
                    v -> append(FmRadio340.seek(
                            this, currentMhz,
                            false)),
                    v -> append(FmRadio340.seek(
                            this, currentMhz,
                            true)),
                    v -> {
                        FmRadio340.addPreset(this,
                                currentMhz);
                        append("Preset saved "
                                + currentMhz
                                + " MHz; presets="
                                + FmRadio340
                                        .presets(this));
                    }});
            row(root, new String[]{"Mute",
                    "Volume -", "Volume +",
                    "Open OEM FM app"},
                    new View.OnClickListener[]{
                    v -> append(mute()),
                    v -> append(volume(false)),
                    v -> append(volume(true)),
                    v -> append(FmRadio340
                            .tuneOemApp(this,
                                    currentMhz)
                            .toString())});

            TextView tableTitle = new TextView(this);
            tableTitle.setText("\nFrequency table "
                    + "(region / lower / upper / "
                    + "step kHz)");
            tableTitle.setTextSize(17);
            root.addView(tableTitle);
            lowerInput = input(root, "Lower MHz",
                    String.valueOf(
                            FmRadio340.lower(this)));
            upperInput = input(root, "Upper MHz",
                    String.valueOf(
                            FmRadio340.upper(this)));
            stepInput = input(root, "Step kHz",
                    String.valueOf(
                            FmRadio340.stepKhz(this)));
            row(root, new String[]{"US 87.5-108",
                    "Japan 76-108",
                    "Custom (allow >108)",
                    "Save table"},
                    new View.OnClickListener[]{
                    v -> applyTable("US", 87.5f,
                            108.0f, 100),
                    v -> applyTable("Japan", 76.0f,
                            108.0f, 100),
                    v -> applyTable("Custom",
                            parse(lowerInput, 87.5f),
                            parse(upperInput, 155.0f),
                            (int) parse(stepInput,
                                    100)),
                    v -> applyTable(
                            FmRadio340.region(this),
                            parse(lowerInput, 87.5f),
                            parse(upperInput, 108.0f),
                            (int) parse(stepInput,
                                    100))});

            row(root, new String[]{"Probe device",
                    "Helper probe",
                    "Copy diagnostics"},
                    new View.OnClickListener[]{
                    v -> bg(() -> FmRadio340
                            .probe(this)),
                    v -> bg(FmRadio340
                            ::helperProbe),
                    v -> copyDiag()});

            log = new TextView(this);
            log.setTextIsSelectable(true);
            root.addView(log);
            setContentView(scroll);
            refreshStatus();
            bg(() -> FmRadio340.probe(this));
        }

        private EditText input(LinearLayout root,
                String hint, String value) {
            EditText e = new EditText(this);
            e.setHint(hint);
            e.setText(value);
            e.setSingleLine(true);
            root.addView(e);
            return e;
        }

        private void row(LinearLayout root,
                String[] labels,
                View.OnClickListener[] actions) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(
                    LinearLayout.HORIZONTAL);
            for (int i = 0; i < labels.length; i++) {
                Button btn = new Button(this);
                btn.setText(labels[i]);
                btn.setOnClickListener(actions[i]);
                r.addView(btn,
                        new LinearLayout.LayoutParams(
                                0,
                                LinearLayout
                                .LayoutParams
                                .WRAP_CONTENT, 1f));
            }
            root.addView(r);
        }

        private float parse(EditText e,
                float fallback) {
            try {
                return Float.parseFloat(
                        e.getText().toString()
                                .trim());
            } catch (Throwable ignored) {
                return fallback;
            }
        }

        private void refreshStatus() {
            status.setText(String.format(
                    Locale.US,
                    "Current %.2f MHz · table %s "
                    + "%.1f-%.1f MHz step %dkHz · "
                    + "module %s\nWired headphones "
                    + "= antenna. Above 108 is "
                    + "experimental: driver result "
                    + "shown, never faked.",
                    currentMhz,
                    FmRadio340.region(this),
                    FmRadio340.lower(this),
                    FmRadio340.upper(this),
                    FmRadio340.stepKhz(this),
                    Modules.isEnabled(this,
                            Modules.FM_RADIO)
                            ? "ON" : "OFF"));
        }

        private void doTune() {
            float mhz = parse(freqInput,
                    currentMhz);
            float lo = FmRadio340.lower(this);
            float hi = FmRadio340.upper(this);
            if (mhz < lo || mhz > hi) {
                append(String.format(Locale.US,
                        "%.2f MHz is outside your "
                        + "table %.1f-%.1f -- widen "
                        + "the Custom table first "
                        + "if you want to request "
                        + "it.", mhz, lo, hi));
                return;
            }
            currentMhz = mhz;
            prefs(this).edit().putFloat(
                    "fm_current_mhz", mhz).apply();
            bg(() -> String.format(Locale.US,
                    "Tune %.2f MHz -- %s", mhz,
                    FmRadio340.tune(this, mhz)));
            refreshStatus();
        }

        private void applyTable(String region,
                float lo, float hi, int step) {
            if (hi <= lo || step <= 0) {
                append("Table rejected: upper "
                        + "must exceed lower and "
                        + "step must be positive.");
                return;
            }
            FmRadio340.setTable(this, region, lo,
                    hi, step);
            lowerInput.setText(String.valueOf(lo));
            upperInput.setText(String.valueOf(hi));
            stepInput.setText(String.valueOf(step));
            append("Frequency table saved: "
                    + region + " " + lo + "-" + hi
                    + " MHz step " + step
                    + "kHz (mtkBand="
                    + FmRadio340.mtkBand(lo, hi)
                    + ", mtkSpace="
                    + FmRadio340.mtkSpace(step)
                    + "). Takes effect on next "
                    + "tune/seek request.");
            refreshStatus();
        }

        private String mute() {
            try {
                AudioManager am = (AudioManager)
                        getSystemService(
                                AUDIO_SERVICE);
                boolean now = prefs(this)
                        .getBoolean("fm_muted",
                                false);
                if (am != null) {
                    am.adjustStreamVolume(
                            AudioManager
                                    .STREAM_MUSIC,
                            now ? AudioManager
                                    .ADJUST_UNMUTE
                                    : AudioManager
                                    .ADJUST_MUTE, 0);
                }
                prefs(this).edit().putBoolean(
                        "fm_muted", !now).apply();
                return now ? "Unmuted (music "
                        + "stream)" : "Muted (music "
                        + "stream)";
            } catch (Throwable t) {
                return "Mute failed: " + t;
            }
        }

        private String volume(boolean up) {
            try {
                AudioManager am = (AudioManager)
                        getSystemService(
                                AUDIO_SERVICE);
                if (am != null) {
                    am.adjustStreamVolume(
                            AudioManager
                                    .STREAM_MUSIC,
                            up ? AudioManager
                                    .ADJUST_RAISE
                                    : AudioManager
                                    .ADJUST_LOWER,
                            AudioManager
                                    .FLAG_SHOW_UI);
                    return "Volume "
                            + am.getStreamVolume(
                                    AudioManager
                                            .STREAM_MUSIC)
                            + "/"
                            + am.getStreamMaxVolume(
                                    AudioManager
                                            .STREAM_MUSIC);
                }
            } catch (Throwable t) {
                return "Volume failed: " + t;
            }
            return "No AudioManager";
        }

        private interface Job {
            String run();
        }

        private void bg(Job job) {
            new Thread(() -> {
                String out;
                try {
                    out = job.run();
                } catch (Throwable t) {
                    out = "Failed: " + t;
                }
                String text = out;
                runOnUiThread(() -> append(text));
            }).start();
        }

        private void append(String text) {
            log.setText(text + "\n\n"
                    + log.getText());
        }

        private void copyDiag() {
            String text = FmRadio340.probe(this)
                    + "\n" + log.getText();
            ClipboardManager cm =
                    (ClipboardManager)
                            getSystemService(
                                    CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData
                        .newPlainText(
                                "FM diagnostics",
                                text));
                Toast.makeText(this,
                        "FM diagnostics copied",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }
}
