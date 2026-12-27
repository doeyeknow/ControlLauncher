/* M1 provenance: exact-patch-java. Verbatim from patches/src/DebugCommandReceiver.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import java.io.File;
import java.io.FileWriter;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Embedded debugger command receiver (3.161, Tim: "make
 * calls as the app by embedding a receiver that listens
 * for commands from the debugger").
 *
 * Security model (non-negotiable):
 * - OFF by default. Armed only from Deep view
 *   (HelperPanel) with warning; auto-expires after
 *   30 minutes and on reboot (expiry is wall-clock in
 *   prefs, token cleared on disarm/expire).
 * - Per-session token shown in Deep view; every command
 *   must present it (constant-time compare).
 *   Unauthenticated commands are rejected silently
 *   (no result data) and journaled.
 * - Comprehensive command set (Tim: "I want all
 *   commands"): reflection invocation, components,
 *   providers, files, prefs, shell via helper,
 *   network, notification, clipboard, settings,
 *   package info, logs. Arming + token is the consent;
 *   destructive ops are flagged DESTRUCTIVE in the
 *   journal. Unknown commands still rejected.
 * - Local only: broadcast road, no network listener.
 * - Visible notification while armed; every command
 *   journaled with result (token never journaled).
 *
 * Send (ordered broadcast for result):
 *   action  app.control.launcher.DEBUG_COMMAND
 *   extras  token (String, required)
 *           cmd   (String, allowlisted name)
 *           uri / action / component / method / arg
 *                 (String, per command)
 *           limit (int, provider.query, capped 100)
 * Result: resultCode 200 + resultData text, or
 * 202 "confirm in Deep view" for destructive ops.
 * Example via adb:
 *   adb shell am broadcast -a \
 *     app.control.launcher.DEBUG_COMMAND \
 *     --es token TOKEN --es cmd ping \
 *     -n app.control.launcher/.DebugCommandReceiver
 */
public final class DebugCommandReceiver extends BroadcastReceiver {

    public static final String ACTION =
            "app.control.launcher.DEBUG_COMMAND";
    static final String PREFS = "control_prefs";
    static final String KEY_TOKEN = "debug_cmd_token";
    static final String KEY_EXPIRES = "debug_cmd_expires_at";
    static final String KEY_PENDING = "debug_cmd_pending";
    static final long ARM_MS = 30L * 60L * 1000L;
    private static final int NOTIFICATION_ID = 46161;

    static final Set<String> READ_ONLY = new HashSet<>(
            Arrays.asList("ping", "status", "help",
                    "helper.status", "helper.restart",
                    "helper.stop", "mesh.status",
                    "provider.query", "provider.getType",
                    "reflect.invoke", "activity.start",
                    "service.start", "broadcast.send",
                    "provider.insert", "provider.update",
                    "provider.delete", "provider.call",
                    "file.read", "file.write", "file.list",
                    "file.delete", "prefs.get", "prefs.set",
                    "prefs.remove", "prefs.list",
                    "shell.exec", "network.request",
                    "notification.post", "clipboard.get",
                    "clipboard.set", "settings.get",
                    "settings.set", "package.info",
                    "package.list", "log.read", "window.list",
                    "window.windows", "window.resize",
                    "window.move", "window.mode",
                    "window.explain", "window.circle"));
    static final Set<String> CONFIRM = new HashSet<>();
    static final Set<String> DESTRUCTIVE = new HashSet<>(
            Arrays.asList("provider.insert", "provider.update",
                    "provider.delete", "provider.call",
                    "file.write", "file.delete", "prefs.set",
                    "prefs.remove", "shell.exec",
                    "settings.set", "reflect.invoke", "window.resize",
                    "window.move", "window.mode",
                    "activity.start", "service.start",
                    "broadcast.send"));

    // --------------------------------------------------
    // Pure policy (harness-tested)
    // --------------------------------------------------

    public static boolean isAllowlisted(String cmd) {
        return cmd != null && (READ_ONLY.contains(cmd)
                || CONFIRM.contains(cmd));
    }

    public static boolean needsConfirm(String cmd) {
        return cmd != null && CONFIRM.contains(cmd);
    }

    public static boolean isDestructive(String cmd) {
        return cmd != null && DESTRUCTIVE.contains(cmd);
    }

    /** Typed arg spec: s:text|i:5|l:5|b:true|f:1.5|d:1.5 */
    public static Object[] parseTypedArgs(String spec) {
        if (spec == null || spec.isEmpty()) {
            return new Object[0];
        }
        String[] parts = spec.split("\\|", -1);
        Object[] out = new Object[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            int colon = part.indexOf(':');
            if (colon < 1) {
                out[i] = part;
                continue;
            }
            String type = part.substring(0, colon);
            String value = part.substring(colon + 1);
            if ("i".equals(type)) {
                out[i] = Integer.valueOf(value);
            } else if ("l".equals(type)) {
                out[i] = Long.valueOf(value);
            } else if ("b".equals(type)) {
                out[i] = Boolean.valueOf(value);
            } else if ("f".equals(type)) {
                out[i] = Float.valueOf(value);
            } else if ("d".equals(type)) {
                out[i] = Double.valueOf(value);
            } else {
                out[i] = value;
            }
        }
        return out;
    }

    public static Class<?>[] typedArgClasses(Object[] args) {
        Class<?>[] classes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg instanceof Integer) classes[i] = int.class;
            else if (arg instanceof Long) classes[i] = long.class;
            else if (arg instanceof Boolean) {
                classes[i] = boolean.class;
            } else if (arg instanceof Float) {
                classes[i] = float.class;
            } else if (arg instanceof Double) {
                classes[i] = double.class;
            } else classes[i] = String.class;
        }
        return classes;
    }

    public static final String HELP =
            "Commands (extras token+cmd): ping, status, "
            + "help, helper.status/restart/stop, "
            + "mesh.status, reflect.invoke(class,method,"
            + "args=s:x|i:5|b:true), activity.start"
            + "(component|action), service.start, "
            + "broadcast.send(action,component), "
            + "provider.query/insert/update/delete/call/"
            + "getType(uri,values=k=v;k2:int=5,method,arg,"
            + "selection), file.read/write/list/delete"
            + "(path,data), prefs.get/set/remove/list"
            + "(key,value), shell.exec(command,pkg), "
            + "network.request(url,method,body), "
            + "notification.post(title,text), "
            + "clipboard.get/set(text), settings.get/set"
            + "(namespace,key,value), package.info(pkg), "
            + "package.list, log.read, window.list, "
            + "window.windows, window.resize(task,left,"
            + "top,right,bottom), window.move(task,x,y), "
            + "window.mode(task,mode 1=full 5=freeform), "
            + "window.explain";

    public static boolean tokenMatches(String expected,
                                       String presented) {
        if (expected == null || expected.isEmpty()
                || presented == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(java.nio.charset
                        .StandardCharsets.UTF_8),
                presented.getBytes(java.nio.charset
                        .StandardCharsets.UTF_8));
    }

    public static boolean armedAt(String token, long expiresAt,
                                  long nowMs) {
        return token != null && !token.isEmpty()
                && expiresAt > nowMs;
    }

    public static String authorize(String cmd, String expected,
                                   String presented,
                                   long expiresAt, long nowMs) {
        if (!armedAt(expected, expiresAt, nowMs)) {
            return "reject-not-armed";
        }
        if (!tokenMatches(expected, presented)) {
            return "reject-token";
        }
        if (!isAllowlisted(cmd)) return "reject-unknown-cmd";
        if (needsConfirm(cmd)) return "confirm";
        return "run";
    }

    // --------------------------------------------------
    // Arm / disarm (Deep view)
    // --------------------------------------------------

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE);
    }

    public static String arm(Context context) {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        StringBuilder token = new StringBuilder();
        for (byte b : bytes) {
            token.append(String.format("%02x", b & 0xff));
        }
        long expires = System.currentTimeMillis() + ARM_MS;
        prefs(context).edit()
                .putString(KEY_TOKEN, token.toString())
                .putLong(KEY_EXPIRES, expires)
                .remove(KEY_PENDING).apply();
        showArmedNotification(context, expires);
        journal(context, "armed (30 min)");
        return token.toString();
    }

    public static void disarm(Context context) {
        prefs(context).edit().remove(KEY_TOKEN)
                .remove(KEY_EXPIRES).remove(KEY_PENDING)
                .apply();
        try {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(NOTIFICATION_ID);
        } catch (Throwable ignored) {
        }
        journal(context, "disarmed");
    }

    public static boolean isArmed(Context context) {
        try {
            SharedPreferences p = prefs(context);
            boolean armed = armedAt(p.getString(KEY_TOKEN, ""),
                    p.getLong(KEY_EXPIRES, 0),
                    System.currentTimeMillis());
            if (!armed && p.contains(KEY_TOKEN)) {
                disarm(context);
            }
            return armed;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String statusLine(Context context) {
        if (!isArmed(context)) {
            return "Debugger commands: OFF (default). Arm "
                    + "in Deep view to get a 30-minute token.";
        }
        long left = prefs(context).getLong(KEY_EXPIRES, 0)
                - System.currentTimeMillis();
        return "Debugger commands: ARMED, token "
                + prefs(context).getString(KEY_TOKEN, "")
                + " (expires in " + Math.max(0, left / 60000)
                + " min). Action " + ACTION
                + " extras token/cmd. Destructive ops need "
                + "in-app confirmation.";
    }

    public static String pendingLine(Context context) {
        String pending = prefs(context).getString(KEY_PENDING, "");
        return pending == null || pending.isEmpty() ? ""
                : "Pending confirmation: " + pending
                        .split("\\|", -1)[0];
    }

    /** Deep view Approve button executes the pending op. */
    public static String approvePending(Context context) {
        String pending = prefs(context).getString(KEY_PENDING, "");
        prefs(context).edit().remove(KEY_PENDING).apply();
        if (pending == null || pending.isEmpty()) {
            return "Nothing pending.";
        }
        String[] parts = pending.split("\\|", -1);
        Intent intent = new Intent(ACTION);
        intent.putExtra("cmd", parts[0]);
        if (parts.length > 1) intent.putExtra("uri", parts[1]);
        if (parts.length > 2) {
            intent.putExtra("action", parts[2]);
        }
        if (parts.length > 3) {
            intent.putExtra("component", parts[3]);
        }
        if (parts.length > 4) {
            intent.putExtra("method", parts[4]);
        }
        if (parts.length > 5) intent.putExtra("arg", parts[5]);
        String result = execute(context, parts[0], intent);
        journal(context, "confirmed " + parts[0] + " -> "
                + truncate(result));
        return result;
    }

    public static void rejectPending(Context context) {
        String pending = prefs(context).getString(KEY_PENDING, "");
        prefs(context).edit().remove(KEY_PENDING).apply();
        journal(context, "rejected pending "
                + (pending == null ? "" : pending.split("\\|", -1)[0]));
    }

    private static void showArmedNotification(Context context,
                                              long expires) {
        try {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel channel = new NotificationChannel(
                    "debug-commands", "Debugger commands",
                    NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(channel);
            Notification notification = new Notification.Builder(
                    context, "debug-commands")
                    .setSmallIcon(android.R.drawable
                            .stat_sys_warning)
                    .setContentTitle(
                            "Debugger commands ARMED")
                    .setContentText("Token commands accepted "
                            + "until expiry. Disarm in Deep view.")
                    .setOngoing(true)
                    .setWhen(expires)
                    .build();
            nm.notify(NOTIFICATION_ID, notification);
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------
    // Receiver
    // --------------------------------------------------

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            String cmd = intent == null ? null
                    : intent.getStringExtra("cmd");
            SharedPreferences p = prefs(context);
            String decision = authorize(cmd,
                    p.getString(KEY_TOKEN, ""),
                    intent == null ? null
                            : intent.getStringExtra("token"),
                    p.getLong(KEY_EXPIRES, 0),
                    System.currentTimeMillis());
            if (decision.startsWith("reject")) {
                // Silent reject + journal. No result data.
                journal(context, decision + " cmd=" + cmd);
                if (isOrderedBroadcast()) setResultCode(0);
                return;
            }
            if ("confirm".equals(decision)) {
                String pending = cmd
                        + "|" + safe(intent.getStringExtra("uri"))
                        + "|" + safe(intent.getStringExtra("action"))
                        + "|" + safe(intent
                                .getStringExtra("component"))
                        + "|" + safe(intent.getStringExtra("method"))
                        + "|" + safe(intent.getStringExtra("arg"));
                p.edit().putString(KEY_PENDING, pending).apply();
                journal(context, "pending confirm " + cmd);
                if (isOrderedBroadcast()) {
                    setResultCode(202);
                    setResultData("confirm in Deep view");
                }
                return;
            }
            String result = execute(context, cmd, intent);
            journal(context, (isDestructive(cmd) ? "DESTRUCTIVE " : "") + cmd + " -> " + truncate(result));
            if (isOrderedBroadcast()) {
                setResultCode(200);
                setResultData(truncate(result));
            }
        } catch (Throwable t) {
            journal(context, "error " + t.getClass().getSimpleName());
            if (isOrderedBroadcast()) setResultCode(0);
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value.replace("|", "");
    }

    private static String truncate(String value) {
        if (value == null) return "";
        return value.length() > 2000
                ? value.substring(0, 2000) + "…" : value;
    }

    private static String execute(Context context, String cmd,
                                  Intent intent) {
        try {
            if ("ping".equals(cmd)) return "pong";
            if ("help".equals(cmd)) return HELP;
            if ("status".equals(cmd)) {
                return HelperPanel.statusLine(context) + "\n"
                        + statusLine(context);
            }
            if ("helper.status".equals(cmd)) {
                return HelperPanel.statusLine(context);
            }
            if ("helper.restart".equals(cmd)) {
                return restartHelper(context);
            }
            if ("helper.stop".equals(cmd)) {
                callHelperVoid("stopHeld");
                return "helper stop sent";
            }
            if ("mesh.status".equals(cmd)) {
                return MeshRouter.statusLine(context) + " "
                        + MeshHotspotGuard.upstreamDiag(context);
            }
            if ("reflect.invoke".equals(cmd)) {
                return reflectInvoke(intent);
            }
            if ("activity.start".equals(cmd)
                    || "service.start".equals(cmd)) {
                Intent launch = componentIntent(intent);
                if ("activity.start".equals(cmd)) {
                    launch.addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(launch);
                    return "activity started";
                }
                context.startService(launch);
                return "service started";
            }
            if ("broadcast.send".equals(cmd)) {
                context.sendBroadcast(componentIntent(intent));
                return "broadcast sent";
            }
            if (cmd.startsWith("provider.")) {
                return providerOp(context, cmd, intent);
            }
            if (cmd.startsWith("file.")) {
                return fileOp(cmd, intent);
            }
            if (cmd.startsWith("prefs.")) {
                return prefsOp(context, cmd, intent);
            }
            if ("shell.exec".equals(cmd)) {
                return shellExec(context, intent);
            }
            if ("network.request".equals(cmd)) {
                return networkRequest(intent);
            }
            if ("notification.post".equals(cmd)) {
                return notificationPost(context, intent);
            }
            if (cmd.startsWith("clipboard.")) {
                return clipboardOp(context, cmd, intent);
            }
            if (cmd.startsWith("settings.")) {
                return settingsOp(context, cmd, intent);
            }
            if ("package.info".equals(cmd)) {
                String pkg = extra(intent, "pkg",
                        context.getPackageName());
                android.content.pm.PackageInfo info = context
                        .getPackageManager()
                        .getPackageInfo(pkg, 0);
                return pkg + " versionName=" + info.versionName
                        + " versionCode="
                        + info.getLongVersionCode()
                        + " uid=" + info.applicationInfo.uid;
            }
            if ("package.list".equals(cmd)) {
                StringBuilder sb = new StringBuilder();
                for (android.content.pm.ApplicationInfo app
                        : context.getPackageManager()
                                .getInstalledApplications(0)) {
                    sb.append(app.packageName).append('\n');
                    if (sb.length() > 1800) break;
                }
                return sb.toString();
            }
            if (cmd.startsWith("window.")) {
                return windowOp(context, cmd, intent);
            }
            if ("log.read".equals(cmd)) {
                return logRead(context);
            }
            return "unknown command";
        } catch (Throwable t) {
            return "failed: " + t.getClass().getSimpleName()
                    + ": " + t.getMessage();
        }
    }

    private static String extra(Intent intent, String key,
                                String fallback) {
        String value = intent.getStringExtra(key);
        return value == null ? fallback : value;
    }

    private static Intent componentIntent(Intent intent) {
        Intent out = new Intent();
        String action = intent.getStringExtra("action");
        if (action != null) out.setAction(action);
        String component = intent.getStringExtra("component");
        if (component != null && component.contains("/")) {
            String[] parts = component.split("/", 2);
            String cls = parts[1].startsWith(".")
                    ? parts[0] + parts[1] : parts[1];
            out.setClassName(parts[0], cls);
        }
        String data = intent.getStringExtra("data");
        if (data != null) out.setData(Uri.parse(data));
        return out;
    }

    private static String reflectInvoke(Intent intent)
            throws Exception {
        String className = intent.getStringExtra("class");
        String methodName = intent.getStringExtra("method");
        Object[] args = parseTypedArgs(
                intent.getStringExtra("args"));
        Class<?> cls = Class.forName(className);
        java.lang.reflect.Method method = null;
        try {
            method = cls.getMethod(methodName,
                    typedArgClasses(args));
        } catch (NoSuchMethodException e) {
            for (java.lang.reflect.Method candidate
                    : cls.getMethods()) {
                if (candidate.getName().equals(methodName)
                        && candidate.getParameterCount()
                                == args.length) {
                    method = candidate;
                    break;
                }
            }
            if (method == null) throw e;
        }
        Object target = null;
        if (!java.lang.reflect.Modifier.isStatic(
                method.getModifiers())) {
            target = cls.getDeclaredConstructor().newInstance();
        }
        Object result = method.invoke(target, args);
        return "result: " + result;
    }

    private static android.content.ContentValues parseValues(
            String spec) {
        android.content.ContentValues values =
                new android.content.ContentValues();
        if (spec == null || spec.isEmpty()) return values;
        for (String pair : spec.split(";")) {
            int eq = pair.indexOf('=');
            if (eq < 0) continue;
            String key = pair.substring(0, eq);
            String value = pair.substring(eq + 1);
            if (key.endsWith(":int")) {
                values.put(key.substring(0, key.length() - 4),
                        Integer.valueOf(value));
            } else if (key.endsWith(":long")) {
                values.put(key.substring(0, key.length() - 5),
                        Long.valueOf(value));
            } else if (key.endsWith(":bool")) {
                values.put(key.substring(0, key.length() - 5),
                        Boolean.valueOf(value) ? 1 : 0);
            } else {
                values.put(key, value);
            }
        }
        return values;
    }

    private static String providerOp(Context context, String cmd,
                                     Intent intent)
            throws Exception {
        Uri uri = Uri.parse(intent.getStringExtra("uri"));
        android.content.ContentResolver resolver =
                context.getContentResolver();
        if ("provider.getType".equals(cmd)) {
            return String.valueOf(resolver.getType(uri));
        }
        if ("provider.query".equals(cmd)) {
            return providerQuery(context,
                    intent.getStringExtra("uri"),
                    intent.getIntExtra("limit", 20));
        }
        if ("provider.insert".equals(cmd)) {
            return "inserted " + resolver.insert(uri,
                    parseValues(intent.getStringExtra("values")));
        }
        if ("provider.update".equals(cmd)) {
            return "updated " + resolver.update(uri,
                    parseValues(intent.getStringExtra("values")),
                    intent.getStringExtra("selection"), null);
        }
        if ("provider.delete".equals(cmd)) {
            return "deleted " + resolver.delete(uri,
                    intent.getStringExtra("selection"), null);
        }
        if ("provider.call".equals(cmd)) {
            Bundle result = resolver.call(uri,
                    intent.getStringExtra("method"),
                    intent.getStringExtra("arg"), null);
            return "call result: " + result;
        }
        return "unknown provider op";
    }

    private static String fileOp(String cmd, Intent intent)
            throws Exception {
        java.io.File file = new java.io.File(
                intent.getStringExtra("path"));
        if ("file.list".equals(cmd)) {
            String[] names = file.list();
            return names == null ? "not a directory"
                    : Arrays.toString(names);
        }
        if ("file.read".equals(cmd)) {
            byte[] bytes = java.nio.file.Files
                    .readAllBytes(file.toPath());
            int cap = Math.min(bytes.length, 1800);
            return new String(bytes, 0, cap,
                    java.nio.charset.StandardCharsets.UTF_8);
        }
        if ("file.write".equals(cmd)) {
            String data = extra(intent, "data", "");
            java.nio.file.Files.write(file.toPath(),
                    data.getBytes(java.nio.charset
                            .StandardCharsets.UTF_8));
            return "wrote " + data.length() + " chars";
        }
        if ("file.delete".equals(cmd)) {
            return "deleted=" + file.delete();
        }
        return "unknown file op";
    }

    private static String prefsOp(Context context, String cmd,
                                  Intent intent) {
        SharedPreferences p = prefs(context);
        String key = intent.getStringExtra("key");
        if ("prefs.list".equals(cmd)) {
            StringBuilder sb = new StringBuilder();
            for (java.util.Map.Entry<String, ?> entry
                    : p.getAll().entrySet()) {
                if (KEY_TOKEN.equals(entry.getKey())) continue;
                sb.append(entry.getKey()).append('=')
                        .append(entry.getValue()).append('\n');
                if (sb.length() > 1800) break;
            }
            return sb.toString();
        }
        if ("prefs.get".equals(cmd)) {
            return key + "=" + p.getAll().get(key);
        }
        if ("prefs.set".equals(cmd)) {
            String value = extra(intent, "value", "");
            Object[] typed = parseTypedArgs(value.contains(":")
                    && value.length() > 2
                    && "ilbfd".contains(value.substring(0, 1))
                    && value.charAt(1) == ':' ? value
                    : "s:" + value);
            SharedPreferences.Editor editor = p.edit();
            Object v = typed[0];
            if (v instanceof Integer) {
                editor.putInt(key, (Integer) v);
            } else if (v instanceof Long) {
                editor.putLong(key, (Long) v);
            } else if (v instanceof Boolean) {
                editor.putBoolean(key, (Boolean) v);
            } else if (v instanceof Float) {
                editor.putFloat(key, (Float) v);
            } else {
                editor.putString(key, String.valueOf(v));
            }
            editor.apply();
            return "set " + key;
        }
        if ("prefs.remove".equals(cmd)) {
            p.edit().remove(key).apply();
            return "removed " + key;
        }
        return "unknown prefs op";
    }

    private static String windowOp(Context context,
                                   String cmd,
                                   Intent intent) {
        if ("window.circle".equals(cmd)) {
            android.util.DisplayMetrics dm = context
                    .getResources().getDisplayMetrics();
            float fraction = 0.8f;
            try {
                fraction = Float.parseFloat(extra(intent,
                        "fraction", "0.8"));
            } catch (Throwable ignored) {
            }
            return WindowCommands.zoomCircleWindow(
                    context, intExtra(intent, "task", -1),
                    dm.widthPixels, dm.heightPixels,
                    fraction);
        }
        if ("window.explain".equals(cmd)) {
            return WindowCommands.explanation();
        }
        String command;
        if ("window.list".equals(cmd)) {
            command = WindowCommands.listTasksCommand();
        } else if ("window.windows".equals(cmd)) {
            command = WindowCommands
                    .listWindowsCommand();
        } else if ("window.resize".equals(cmd)) {
            command = WindowCommands.resizeTaskCommand(
                    intExtra(intent, "task", -1),
                    intExtra(intent, "left", 0),
                    intExtra(intent, "top", 0),
                    intExtra(intent, "right", 800),
                    intExtra(intent, "bottom", 800));
        } else if ("window.move".equals(cmd)) {
            command = WindowCommands.moveTaskCommand(
                    intExtra(intent, "task", -1),
                    intExtra(intent, "x", 0),
                    intExtra(intent, "y", 0));
        } else if ("window.mode".equals(cmd)) {
            command = WindowCommands
                    .windowingModeCommand(
                            intExtra(intent, "task", -1),
                            intExtra(intent, "mode", 5));
        } else {
            return "unknown window op";
        }
        return WindowCommands.runViaHelper(context,
                command);
    }

    private static int intExtra(Intent intent,
                                String key, int fallback) {
        try {
            String v = intent.getStringExtra(key);
            return v == null ? fallback
                    : Integer.parseInt(v.trim());
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static String shellExec(Context context,
                                    Intent intent) {
        String command = intent.getStringExtra("command");
        String pkg = extra(intent, "pkg",
                context.getPackageName());
        try {
            Class<?> client = Class.forName(
                    "app.control.launcher.PrivilegedHelperClient");
            Object result = client.getMethod("runAsExec",
                    String.class, String.class)
                    .invoke(null, pkg, command);
            java.lang.reflect.Field message =
                    result.getClass().getField("message");
            java.lang.reflect.Field ok =
                    result.getClass().getField("ok");
            return (ok.getBoolean(result) ? "ok: " : "failed: ")
                    + message.get(result)
                    + " (helper road; helper must be running)";
        } catch (Throwable t) {
            return "shell failed: "
                    + t.getClass().getSimpleName()
                    + " — helper road unavailable";
        }
    }

    private static String networkRequest(Intent intent)
            throws Exception {
        java.net.HttpURLConnection conn =
                (java.net.HttpURLConnection) new java.net.URL(
                        intent.getStringExtra("url"))
                        .openConnection();
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        String method = extra(intent, "method", "GET");
        conn.setRequestMethod(method);
        String body = intent.getStringExtra("body");
        if (body != null && !body.isEmpty()) {
            conn.setDoOutput(true);
            conn.getOutputStream().write(body.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        java.io.InputStream in = code >= 400
                ? conn.getErrorStream() : conn.getInputStream();
        String text = "";
        if (in != null) {
            byte[] buffer = new byte[1800];
            int read = in.read(buffer);
            if (read > 0) {
                text = new String(buffer, 0, read,
                        java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return "HTTP " + code + " " + text;
    }

    private static String notificationPost(Context context,
                                           Intent intent) {
        NotificationManager nm = (NotificationManager)
                context.getSystemService(
                        Context.NOTIFICATION_SERVICE);
        NotificationChannel channel = new NotificationChannel(
                "debug-commands", "Debugger commands",
                NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(channel);
        Notification notification = new Notification.Builder(
                context, "debug-commands")
                .setSmallIcon(android.R.drawable
                        .stat_sys_warning)
                .setContentTitle(extra(intent, "title",
                        "Debugger"))
                .setContentText(extra(intent, "text", ""))
                .build();
        nm.notify((int) (System.currentTimeMillis() % 100000),
                notification);
        return "notification posted";
    }

    private static String clipboardOp(Context context, String cmd,
                                      Intent intent) {
        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager) context
                        .getSystemService(Context.CLIPBOARD_SERVICE);
        if ("clipboard.set".equals(cmd)) {
            clipboard.setPrimaryClip(android.content.ClipData
                    .newPlainText("debug",
                            extra(intent, "text", "")));
            return "clipboard set";
        }
        android.content.ClipData clip =
                clipboard.getPrimaryClip();
        return clip == null || clip.getItemCount() == 0
                ? "clipboard empty"
                : String.valueOf(clip.getItemAt(0)
                        .coerceToText(context));
    }

    private static String settingsOp(Context context, String cmd,
                                     Intent intent)
            throws Exception {
        String namespace = extra(intent, "namespace", "system");
        String key = intent.getStringExtra("key");
        android.net.Uri uri;
        if ("secure".equals(namespace)) {
            uri = android.provider.Settings.Secure
                    .getUriFor(key);
        } else if ("global".equals(namespace)) {
            uri = android.provider.Settings.Global
                    .getUriFor(key);
        } else {
            uri = android.provider.Settings.System
                    .getUriFor(key);
        }
        if ("settings.get".equals(cmd)) {
            String value;
            if ("secure".equals(namespace)) {
                value = android.provider.Settings.Secure
                        .getString(context.getContentResolver(),
                                key);
            } else if ("global".equals(namespace)) {
                value = android.provider.Settings.Global
                        .getString(context.getContentResolver(),
                                key);
            } else {
                value = android.provider.Settings.System
                        .getString(context.getContentResolver(),
                                key);
            }
            return namespace + "/" + key + "=" + value;
        }
        String value = extra(intent, "value", "");
        boolean ok;
        if ("secure".equals(namespace)) {
            ok = android.provider.Settings.Secure.putString(
                    context.getContentResolver(), key, value);
        } else if ("global".equals(namespace)) {
            ok = android.provider.Settings.Global.putString(
                    context.getContentResolver(), key, value);
        } else {
            ok = android.provider.Settings.System.putString(
                    context.getContentResolver(), key, value);
        }
        return "settings set " + namespace + "/" + key
                + " ok=" + ok + " uri=" + uri;
    }

    private static String logRead(Context context)
            throws Exception {
        java.io.File journal = new java.io.File(
                new java.io.File(context.getFilesDir(),
                        "debug-commands"), "journal.log");
        StringBuilder sb = new StringBuilder();
        if (journal.exists()) {
            byte[] bytes = java.nio.file.Files
                    .readAllBytes(journal.toPath());
            int start = Math.max(0, bytes.length - 1500);
            sb.append(new String(bytes, start,
                    bytes.length - start,
                    java.nio.charset.StandardCharsets.UTF_8));
        }
        return sb.length() == 0 ? "journal empty"
                : sb.toString();
    }

    private static void callHelperVoid(String method) {
        try {
            Class.forName(
                    "app.control.launcher.PrivilegedHelperClient")
                    .getMethod(method).invoke(null);
        } catch (Throwable ignored) {
        }
    }


    private static String providerQuery(Context context,
                                        String uri, int limit) {
        int cap = Math.max(1, Math.min(100, limit));
        Cursor cursor = context.getContentResolver()
                .query(Uri.parse(uri), null, null, null, null);
        if (cursor == null) return "null cursor";
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("count=").append(cursor.getCount())
                    .append(" cols=")
                    .append(Arrays.toString(
                            cursor.getColumnNames()));
            int rows = 0;
            while (cursor.moveToNext() && rows < cap) {
                sb.append('\n');
                for (int i = 0; i < cursor.getColumnCount(); i++) {
                    if (i > 0) sb.append(" | ");
                    String value;
                    try {
                        value = cursor.getString(i);
                    } catch (Throwable t) {
                        value = "<blob>";
                    }
                    sb.append(value == null ? "null"
                            : value.length() > 80
                                    ? value.substring(0, 80)
                                    : value);
                }
                rows++;
            }
            return sb.toString();
        } finally {
            cursor.close();
        }
    }

    private static String restartHelper(Context context) {
        try {
            Class<?> client = Class.forName(
                    "app.control.launcher.PrivilegedHelperClient");
            client.getMethod("stopHeld").invoke(null);
            Object result = client.getMethod("start",
                    Context.class).invoke(null, context);
            java.lang.reflect.Field message =
                    result.getClass().getField("message");
            return String.valueOf(message.get(result));
        } catch (Throwable t) {
            return "helper restart failed: "
                    + t.getClass().getSimpleName();
        }
    }

    static void journal(Context context, String line) {
        try {
            File dir = new File(context.getFilesDir(),
                    "debug-commands");
            if (!dir.exists()) dir.mkdirs();
            FileWriter writer = new FileWriter(
                    new File(dir, "journal.log"), true);
            writer.write(System.currentTimeMillis() + " "
                    + line + "\n");
            writer.close();
        } catch (Throwable ignored) {
        }
    }
}
