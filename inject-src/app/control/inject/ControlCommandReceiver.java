package app.control.inject;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Command bridge injected by Control into a debuggable repack.
 *
 * Runs inside the target app's own process, so reflection here can
 * reach non-exported / private classes and methods of that app
 * (exported only gates other processes; it does not hide code from
 * code already inside the process). Exported=true in the manifest
 * so Control can deliver the broadcast, but every command must
 * carry the per-package token whose SHA-256 hash is in the
 * receiver's manifest meta-data. The token itself never enters
 * the target APK, so extracting the APK only reveals the hash.
 *
 * Extras: token, cmd, class, method, field, args (String[] of
 * typed values s:/i:/l:/f:/d:/b:/z:/n:), instance
 * (static|app|new|field:Class#name), value (typed, for set_field).
 * Ordered broadcast: result code 1 ok / -1 error, result data =
 * text result. Work runs off the main thread via goAsync().
 */
public final class ControlCommandReceiver extends BroadcastReceiver {

    public static final String ACTION = "app.control.inject.COMMAND";
    public static final String META_TOKEN_HASH =
            "app.control.inject.TOKEN_HASH";
    private static final String TAG = "ControlInject";

    @Override
    public void onReceive(final Context context, final Intent intent) {
        final PendingResult pending = goAsync();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    String out = handle(context, intent);
                    pending.setResultCode(1);
                    pending.setResultData(clip(out));
                } catch (Throwable t) {
                    Throwable cause = t instanceof InvocationTargetException
                            && ((InvocationTargetException) t).getCause() != null
                            ? ((InvocationTargetException) t).getCause() : t;
                    pending.setResultCode(-1);
                    pending.setResultData(clip("ERROR "
                            + cause.getClass().getName() + ": "
                            + cause.getMessage()));
                    Log.w(TAG, "command failed", cause);
                } finally {
                    pending.finish();
                }
            }
        }, "control-inject").start();
    }

    private static String clip(String s) {
        if (s == null) return "null";
        return s.length() > 60000 ? s.substring(0, 60000) + "…[clipped]" : s;
    }

    private String handle(Context ctx, Intent intent) throws Exception {
        authorize(ctx, intent);
        String cmd = str(intent, "cmd", "ping");
        if ("ping".equals(cmd)) {
            ApplicationInfo ai = ctx.getApplicationInfo();
            return "pong pkg=" + ctx.getPackageName()
                    + " debuggable=" + ((ai.flags
                            & ApplicationInfo.FLAG_DEBUGGABLE) != 0)
                    + " process=" + ai.processName
                    + " classLoader=" + ctx.getClassLoader();
        }
        if ("methods".equals(cmd) || "fields".equals(cmd)) {
            Class<?> cls = load(ctx, required(intent, "class"));
            StringBuilder sb = new StringBuilder(cls.getName()).append('\n');
            for (Class<?> c = cls; c != null && c != Object.class;
                    c = c.getSuperclass()) {
                if ("methods".equals(cmd)) {
                    for (Method m : c.getDeclaredMethods())
                        sb.append(Modifier.toString(m.getModifiers()))
                                .append(' ').append(m.getReturnType().getSimpleName())
                                .append(' ').append(m.getName()).append('(')
                                .append(params(m.getParameterTypes()))
                                .append(")  [").append(c.getSimpleName())
                                .append("]\n");
                } else {
                    for (Field f : c.getDeclaredFields())
                        sb.append(Modifier.toString(f.getModifiers()))
                                .append(' ').append(f.getType().getSimpleName())
                                .append(' ').append(f.getName())
                                .append("  [").append(c.getSimpleName())
                                .append("]\n");
                }
            }
            return sb.toString();
        }
        if ("call".equals(cmd)) {
            Class<?> cls = load(ctx, required(intent, "class"));
            String name = required(intent, "method");
            String[] args = intent.getStringArrayExtra("args");
            if (args == null) args = new String[0];
            Method m = findMethod(cls, name, args.length);
            if (m == null)
                throw new NoSuchMethodException(name + "/" + args.length
                        + " on " + cls.getName()
                        + " (exact, possibly obfuscated, name required)");
            m.setAccessible(true);
            Object target = Modifier.isStatic(m.getModifiers())
                    ? null : instance(ctx, cls, str(intent, "instance", "app"));
            Object[] converted = convertAll(args, m.getParameterTypes());
            Object result = m.invoke(target, converted);
            return m.getReturnType() == void.class
                    ? "void (called " + name + ")"
                    : String.valueOf(result);
        }
        if ("get_field".equals(cmd) || "set_field".equals(cmd)) {
            Class<?> cls = load(ctx, required(intent, "class"));
            Field f = findField(cls, required(intent, "field"));
            if (f == null) throw new NoSuchFieldException(
                    required(intent, "field") + " on " + cls.getName());
            f.setAccessible(true);
            Object target = Modifier.isStatic(f.getModifiers())
                    ? null : instance(ctx, cls, str(intent, "instance", "app"));
            if ("get_field".equals(cmd))
                return String.valueOf(f.get(target));
            f.set(target, convert(str(intent, "value", "n:"), f.getType()));
            return "set " + f.getName() + " = " + f.get(target);
        }
        if ("start_activity".equals(cmd)) {
            // Non-exported activities start fine from inside the app.
            Intent launch = new Intent();
            launch.setComponent(new ComponentName(ctx.getPackageName(),
                    required(intent, "class")));
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            putTypedExtras(launch, intent.getStringArrayExtra("args"));
            ctx.startActivity(launch);
            return "started activity " + required(intent, "class");
        }
        if ("start_service".equals(cmd)) {
            Intent svc = new Intent();
            svc.setComponent(new ComponentName(ctx.getPackageName(),
                    required(intent, "class")));
            putTypedExtras(svc, intent.getStringArrayExtra("args"));
            ComponentName started = ctx.startService(svc);
            return "startService -> " + started;
        }
        if ("send_broadcast".equals(cmd)) {
            Intent bc = new Intent(required(intent, "class"));
            bc.setPackage(ctx.getPackageName());
            putTypedExtras(bc, intent.getStringArrayExtra("args"));
            ctx.sendBroadcast(bc);
            return "broadcast sent inside app: " + bc.getAction();
        }
        if ("activities".equals(cmd)) {
            ActivityInfo[] acts = ctx.getPackageManager()
                    .getPackageInfo(ctx.getPackageName(),
                            PackageManager.GET_ACTIVITIES).activities;
            StringBuilder sb = new StringBuilder();
            if (acts != null) for (ActivityInfo a : acts)
                sb.append(a.name).append(" exported=").append(a.exported)
                        .append('\n');
            return sb.toString();
        }
        if ("discover".equals(cmd))
            return RuntimeDiscovery.discover(ctx,
                    str(intent, "class", ""));
        if ("loaded_classes".equals(cmd))
            return RuntimeDiscovery.discover(ctx, "");
        if ("stacks".equals(cmd))
            return RuntimeDiscovery.stacks();
        if ("api_log_on".equals(cmd))
            return RuntimeDiscovery.arm(ctx);
        if ("api_log_off".equals(cmd))
            return RuntimeDiscovery.disarm(ctx);
        if ("api_log".equals(cmd))
            return RuntimeDiscovery.status();
        if ("reply_message".equals(cmd))
            return replyMessage(ctx,
                    str(intent, "address", ""),
                    str(intent, "body", ""));
        if ("ads_scan".equals(cmd)) return AdBypass.scan(ctx);
        if ("ads_bypass".equals(cmd)) return AdBypass.enable(ctx);
        if ("ads_off".equals(cmd)) return AdBypass.disable(ctx);
        if ("ads_status".equals(cmd)) return AdBypass.status(ctx);
        throw new IllegalArgumentException("unknown cmd: " + cmd
                + " (ping|methods|fields|call|get_field|set_field|"
                + "start_activity|start_service|send_broadcast|activities|"
                + "discover|loaded_classes|stacks|api_log_on|"
                + "api_log_off|api_log|ads_scan|ads_bypass|"
                + "ads_off|ads_status|reply_message)");
    }

    /**
     * 3.348 injected reply handler: send a message from
     * inside this (debuggable) app so Control's Messages
     * view never has to leave. Roads: carrier SMS when
     * this app holds SEND_SMS and the address is a number;
     * else a static send/reply method on a loaded app
     * class taking (String, String). No road found is an
     * exact error, never a fake sent.
     */
    private String replyMessage(Context ctx, String address,
                                String body) throws Exception {
        if (body == null || body.trim().isEmpty())
            throw new IllegalArgumentException("empty body");
        String addr = address == null ? "" : address.trim();
        boolean phoneLike = addr.matches("[+0-9][0-9 ()-]{4,}");
        if (phoneLike && ctx.checkSelfPermission(
                "android.permission.SEND_SMS")
                == PackageManager.PERMISSION_GRANTED) {
            android.telephony.SmsManager sms =
                    android.telephony.SmsManager.getDefault();
            sms.sendMultipartTextMessage(addr, null,
                    sms.divideMessage(body), null, null);
            return "sms sent as " + ctx.getPackageName()
                    + " to " + addr;
        }
        String[] names = {"sendMessage", "sendReply",
                "replyMessage", "reply", "sendText"};
        for (String className : RuntimeDiscovery
                .loadedClassNames(ctx)) {
            if (!className.startsWith(ctx.getPackageName()))
                continue;
            Class<?> cls;
            try {
                cls = Class.forName(className, false,
                        ctx.getClassLoader());
            } catch (Throwable t) {
                continue;
            }
            for (Method m : cls.getDeclaredMethods()) {
                if (!Modifier.isStatic(m.getModifiers()))
                    continue;
                boolean nameOk = false;
                for (String n : names)
                    if (n.equals(m.getName())) nameOk = true;
                if (!nameOk) continue;
                Class<?>[] pt = m.getParameterTypes();
                if (pt.length != 2 || pt[0] != String.class
                        || pt[1] != String.class) continue;
                m.setAccessible(true);
                Object r = m.invoke(null, addr, body);
                return "called " + className + "."
                        + m.getName() + "(address, body)"
                        + (r == null ? "" : " -> " + r);
            }
        }
        throw new IllegalStateException(
                "reply handler armed in "
                + ctx.getPackageName()
                + " but no send road: no SEND_SMS for a"
                + " number address and no static"
                + " sendMessage/sendReply/reply(String,"
                + "String) in loaded app classes");
    }

    private void authorize(Context ctx, Intent intent) throws Exception {
        String expected = null;
        try {
            ActivityInfo info = ctx.getPackageManager().getReceiverInfo(
                    new ComponentName(ctx, ControlCommandReceiver.class),
                    PackageManager.GET_META_DATA);
            Bundle meta = info.metaData;
            if (meta != null) expected = meta.getString(META_TOKEN_HASH);
        } catch (Throwable ignored) {
        }
        String token = intent.getStringExtra("token");
        if (expected == null || expected.length() == 0)
            throw new SecurityException(
                    "no token hash in manifest meta-data; refusing");
        if (token == null || !constantTimeEquals(expected, sha256Hex(token)))
            throw new SecurityException("bad or missing token; refusing");
    }

    static String sha256Hex(String s) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) diff |= a.charAt(i) ^ b.charAt(i);
        return diff == 0;
    }

    private static Class<?> load(Context ctx, String name) throws Exception {
        try {
            return Class.forName(name, true, ctx.getClassLoader());
        } catch (ClassNotFoundException e) {
            return Class.forName(name);
        }
    }

    private Object instance(Context ctx, Class<?> cls, String spec)
            throws Exception {
        if ("app".equals(spec)) {
            Object app = ctx.getApplicationContext();
            if (cls.isInstance(app)) return app;
            throw new IllegalArgumentException(cls.getName()
                    + " is not the Application class; use instance=new, "
                    + "instance=field:Class#name, or call a static method");
        }
        if ("new".equals(spec)) {
            Constructor<?> ctor = cls.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        }
        if (spec != null && spec.startsWith("field:")) {
            String rest = spec.substring(6);
            int hash = rest.lastIndexOf('#');
            Class<?> holder = load(ctx, rest.substring(0, hash));
            Field f = findField(holder, rest.substring(hash + 1));
            if (f == null) throw new NoSuchFieldException(rest);
            f.setAccessible(true);
            Object value = f.get(null);
            if (value == null)
                throw new IllegalStateException(rest + " is null right now");
            return value;
        }
        throw new IllegalArgumentException("unknown instance spec: " + spec);
    }

    private static Method findMethod(Class<?> cls, String name, int arity) {
        Method fallback = null;
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(name)
                        || m.getParameterTypes().length != arity) continue;
                if (fallback == null) fallback = m;
                // Prefer the first exact-arity match in the subclass.
                return m;
            }
        }
        return fallback;
    }

    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private static String params(Class<?>[] types) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(types[i].getSimpleName());
        }
        return sb.toString();
    }

    private static Object[] convertAll(String[] args, Class<?>[] types) {
        Object[] out = new Object[args.length];
        for (int i = 0; i < args.length; i++)
            out[i] = convert(args[i], types[i]);
        return out;
    }

    /** Typed value: s:text i:42 l:42 f:1.5 d:1.5 b:7 z:true n: */
    static Object convert(String typed, Class<?> type) {
        if (typed == null) typed = "n:";
        String body = typed.length() >= 2 && typed.charAt(1) == ':'
                ? typed.substring(2) : typed;
        if (typed.startsWith("n:") || "null".equals(body)) return null;
        if (type == String.class || type == CharSequence.class
                || type == Object.class) return body;
        if (type == int.class || type == Integer.class)
            return Integer.valueOf(body.trim());
        if (type == long.class || type == Long.class)
            return Long.valueOf(body.trim());
        if (type == float.class || type == Float.class)
            return Float.valueOf(body.trim());
        if (type == double.class || type == Double.class)
            return Double.valueOf(body.trim());
        if (type == boolean.class || type == Boolean.class)
            return Boolean.valueOf(body.trim());
        if (type == byte.class || type == Byte.class)
            return Byte.valueOf(body.trim());
        if (type == short.class || type == Short.class)
            return Short.valueOf(body.trim());
        if (type == char.class || type == Character.class)
            return body.length() == 0 ? '\0' : body.charAt(0);
        if (type.isEnum()) {
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object v = Enum.valueOf((Class) type, body.trim());
            return v;
        }
        throw new IllegalArgumentException("cannot convert '" + typed
                + "' to " + type.getName()
                + " (supported: String/int/long/float/double/boolean/"
                + "byte/short/char/enum/null)");
    }

    private static void putTypedExtras(Intent target, String[] args) {
        if (args == null) return;
        for (String arg : args) {
            int eq = arg == null ? -1 : arg.indexOf('=');
            if (eq <= 0) continue;
            String key = arg.substring(0, eq);
            String typed = arg.substring(eq + 1);
            Object value = convert(typed, guessType(typed));
            if (value instanceof Integer) target.putExtra(key, (Integer) value);
            else if (value instanceof Long) target.putExtra(key, (Long) value);
            else if (value instanceof Float) target.putExtra(key, (Float) value);
            else if (value instanceof Double) target.putExtra(key, (Double) value);
            else if (value instanceof Boolean)
                target.putExtra(key, (Boolean) value);
            else if (value != null) target.putExtra(key, String.valueOf(value));
        }
    }

    private static Class<?> guessType(String typed) {
        if (typed.startsWith("i:")) return Integer.class;
        if (typed.startsWith("l:")) return Long.class;
        if (typed.startsWith("f:")) return Float.class;
        if (typed.startsWith("d:")) return Double.class;
        if (typed.startsWith("z:")) return Boolean.class;
        return String.class;
    }

    private static String str(Intent intent, String key, String fallback) {
        String v = intent.getStringExtra(key);
        return v == null || v.length() == 0 ? fallback : v;
    }

    private static String required(Intent intent, String key) {
        String v = intent.getStringExtra(key);
        if (v == null || v.length() == 0)
            throw new IllegalArgumentException("missing extra: " + key);
        return v;
    }
}
