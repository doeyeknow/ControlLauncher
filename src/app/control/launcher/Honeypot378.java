package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * 3.378 defensive honeypot (Tim). Decoy fake
 * data + canary tokens planted in app external
 * storage. Tamper/debuggable lands on the decoy:
 * real private data is zero-wiped by
 * IntegrityGuard, the decoy stays, and an alert
 * is logged/notified. Purely defensive: no
 * traffic forwarding, no remote access, no
 * install/exploit behavior, no network calls.
 * Module: Finder Settings > Modules >
 * "Honeypot decoy" (default ON; off removes
 * decoys and stops canary checks).
 */
public final class Honeypot378 {

    private Honeypot378() {
    }

    static final String MARKER =
            "honeypot-decoy-3.378";
    private static final String DIR =
            "honeypot-decoy";
    private static final String PREFS =
            "honeypot378";

    static boolean enabled(Context ctx) {
        return Modules.isEnabled(ctx,
                Modules.HONEYPOT);
    }

    private static File decoyDir(Context ctx) {
        File ext = ctx.getExternalFilesDir(null);
        File base = ext != null ? ext
                : ctx.getFilesDir();
        return new File(base, DIR);
    }

    static String canary(Context ctx) {
        SharedPreferences p = ctx
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        String c = p.getString("canary", null);
        if (c == null) {
            byte[] b = new byte[16];
            new SecureRandom().nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) {
                sb.append(String.format("%02x", x));
            }
            c = "CANARY-" + sb;
            p.edit().putString("canary", c).apply();
        }
        return c;
    }

    private static void write(File f, String s) {
        try {
            f.getParentFile().mkdirs();
            FileOutputStream out =
                    new FileOutputStream(f);
            out.write(s.getBytes("UTF-8"));
            out.close();
        } catch (Throwable ignored) {
        }
    }

    private static String hash(File f) {
        try {
            MessageDigest md = MessageDigest
                    .getInstance("SHA-256");
            FileInputStream in =
                    new FileInputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            in.close();
            StringBuilder sb = new StringBuilder();
            for (byte x : md.digest()) {
                sb.append(String.format("%02x", x));
            }
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Plant/refresh decoy fake data. */
    static void plant(Context ctx) {
        String c = canary(ctx);
        File d = decoyDir(ctx);
        write(new File(d, "notes.txt"),
                "Decoy notes. Nothing real here.\n"
                        + "token=" + c + "\n");
        write(new File(d, "wallet-backup.txt"),
                "FAKE decoy wallet. No real keys.\n"
                        + "seed=decoy decoy decoy decoy\n"
                        + "canary=" + c + "\n");
        write(new File(d, "source/Main.java"),
                "// Decoy source. The real code is\n"
                        + "// not stored on this device.\n"
                        + "// " + c + "\n"
                        + "class Main {}\n");
        write(new File(d, "config.json"),
                "{\"decoy\":true,\"canary\":\""
                        + c + "\"}\n");
        SharedPreferences p = ctx
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        SharedPreferences.Editor e = p.edit();
        e.putString("h_notes",
                hash(new File(d, "notes.txt")));
        e.putString("h_wallet", hash(new File(d,
                "wallet-backup.txt")));
        e.putString("h_source", hash(new File(d,
                "source/Main.java")));
        e.putString("h_config",
                hash(new File(d, "config.json")));
        e.putBoolean("planted", true);
        e.apply();
    }

    private static boolean tripped(Context ctx) {
        SharedPreferences p = ctx
                .getSharedPreferences(PREFS,
                        Context.MODE_PRIVATE);
        if (!p.getBoolean("planted", false)) {
            return false;
        }
        File d = decoyDir(ctx);
        String[][] checks = {
            {"h_notes", "notes.txt"},
            {"h_wallet", "wallet-backup.txt"},
            {"h_source", "source/Main.java"},
            {"h_config", "config.json"}};
        for (String[] ch : checks) {
            String want = p.getString(ch[0], null);
            String got = hash(new File(d, ch[1]));
            if (want != null && !want.equals(got)) {
                return true;
            }
        }
        return false;
    }

    private static long lastToastMs;
    private static String lastToastMsg;
    private static long lastToastSameMs;

    /** Toast, throttled + deduped: same
     *  detection once per 60s, any toast at
     *  most once per 10s. Log/alert unthrottled. */
    private static void toast(final Context ctx,
            final String what) {
        long now = System.currentTimeMillis();
        synchronized (Honeypot378.class) {
            if (what.equals(lastToastMsg)
                    && now - lastToastSameMs
                            < 60000) {
                return;
            }
            if (now - lastToastMs < 10000) {
                return;
            }
            lastToastMs = now;
            lastToastMsg = what;
            lastToastSameMs = now;
        }
        new Handler(Looper.getMainLooper()).post(
                () -> {
                    try {
                        Toast.makeText(ctx,
                                "Honeypot: " + what,
                                Toast.LENGTH_LONG)
                                .show();
                    } catch (Throwable ignored) {
                    }
                });
    }

    // 3.392 honeypot menu settings (panel
    // toggles; module toggle stays only in
    // Modules). Log always; toast/notify
    // each switchable, default ON.
    public static final String PREF_TOAST392 =
            "honeypot_toast_392";
    public static final String PREF_NOTIFY392 =
            "honeypot_notify_392";
    public static final String MARKER392 =
            "honeypot-menu-3.392";

    public static boolean pref392(Context ctx,
            String key) {
        try {
            return ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .getBoolean(key, true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setPref392(Context ctx,
            String key, boolean v) {
        try {
            ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).edit()
                    .putBoolean(key, v).apply();
        } catch (Throwable ignored) {
        }
    }

    static void alert(Context ctx, String what) {
        if (pref392(ctx, PREF_TOAST392)) {
            toast(ctx, what);
        }
        try {
            OwnLog.log(ctx, "Honeypot", what);
        } catch (Throwable ignored) {
        }
        try {
            StartupGuard.breadcrumb(ctx,
                    MARKER + " ALERT " + what);
        } catch (Throwable ignored) {
        }
        if (!pref392(ctx, PREF_NOTIFY392)) {
            return;
        }
        try {
            NotificationManager nm =
                    (NotificationManager) ctx
                            .getSystemService(
                                    Context
                                            .NOTIFICATION_SERVICE);
            if (nm == null) return;
            String chId = "honeypot378";
            nm.createNotificationChannel(
                    new NotificationChannel(chId,
                            "Security alerts",
                            NotificationManager
                                    .IMPORTANCE_HIGH));
            Notification n = new Notification
                    .Builder(ctx, chId)
                    .setSmallIcon(android.R.drawable
                            .stat_sys_warning)
                    .setContentTitle(
                            "Control security alert")
                    .setContentText(what)
                    .setAutoCancel(true)
                    .build();
            nm.notify(3781, n);
        } catch (Throwable ignored) {
        }
    }

    /** Startup: plant, canary-check, alert. */
    public static void onStartup(Context ctx) {
        try {
            if (!enabled(ctx)) {
                removeDecoys(ctx);
                return;
            }
            if (tripped(ctx)) {
                alert(ctx, "Honeypot decoy was "
                        + "accessed or modified");
            }
            plant(ctx);
            HoneypotMonitor378.start(ctx);
        } catch (Throwable ignored) {
        }
    }

    /** Tamper road: decoy stays, alert fires,
     *  real data is zero-wiped by caller. */
    static void onTamper(Context ctx) {
        try {
            if (enabled(ctx)) {
                plant(ctx);
                alert(ctx, "Tamper detected: "
                        + "decoy left in place, "
                        + "real data wiped");
            }
        } catch (Throwable ignored) {
        }
    }

    static boolean isDecoyPath(File f) {
        return f != null && DIR.equals(f.getName());
    }

    private static void removeDecoys(Context ctx) {
        try {
            deleteTree(decoyDir(ctx));
            ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).edit()
                    .clear().apply();
        } catch (Throwable ignored) {
        }
    }

    // ---- 3.392 honeypot menu accessors ----
    public static boolean moduleOn392(Context ctx) {
        return enabled(ctx);
    }

    public static boolean planted392(Context ctx) {
        try {
            return ctx.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE)
                    .getBoolean("planted", false);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean tripped392(Context ctx) {
        return tripped(ctx);
    }

    public static java.util.List<String>
            decoyFiles392(Context ctx) {
        java.util.List<String> out =
                new java.util.ArrayList<>();
        try {
            File d = decoyDir(ctx);
            out.add("Folder: " + d.getAbsolutePath());
            collect392(d, d, out);
            if (out.size() == 1) {
                out.add("(no decoy files planted)");
            }
        } catch (Throwable t) {
            out.add("Decoy list failed: " + t);
        }
        return out;
    }

    private static void collect392(File root,
            File f, java.util.List<String> out) {
        File[] kids = f.listFiles();
        if (kids == null) return;
        java.util.Arrays.sort(kids,
                (a, b) -> a.getName()
                        .compareTo(b.getName()));
        for (File k : kids) {
            if (k.isDirectory()) {
                collect392(root, k, out);
            } else {
                String rel = root.toURI()
                        .relativize(k.toURI()).getPath();
                out.add(rel + "  (" + k.length()
                        + " bytes)");
            }
        }
    }

    public static String replant392(Context ctx) {
        if (!enabled(ctx)) {
            return "Honeypot module is OFF "
                    + "(Modules) -- decoys not "
                    + "planted.";
        }
        plant(ctx);
        return "Decoys re-planted, canary "
                + "hashes refreshed.";
    }

    public static String checkNow392(Context ctx) {
        if (!enabled(ctx)) {
            return "Honeypot module is OFF.";
        }
        if (!planted392(ctx)) {
            plant(ctx);
            return "Decoys were not planted; "
                    + "planted now, canary armed.";
        }
        if (tripped(ctx)) {
            alert(ctx, "Honeypot decoy was "
                    + "accessed or modified "
                    + "(menu check)");
            plant(ctx);
            return "TRIPPED: a decoy file "
                    + "changed or vanished. "
                    + "Alert logged; decoys "
                    + "re-planted.";
        }
        return "Canary OK: every decoy file "
                + "matches its planted hash.";
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) deleteTree(k);
        }
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }
}
