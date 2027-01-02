package app.control.inject;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.os.FileObserver;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.net.URLStreamHandlerFactory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 3.344 runtime discovery inside the debuggable copy.
 *
 * discover <query>: defined classes from every dex element
 * of the app class loader (DexPathList reflection), loaded
 * state via findLoadedClass, and for matches the reflected
 * methods/fields/constructors of the loaded class. This is
 * runtime truth: dynamically loaded dexes appear once their
 * class loader is reachable from the app loader; native
 * code, obfuscated names and classes in other processes are
 * named limits, never invented.
 *
 * api_log_on/off/status: best-effort in-process hooks where
 * Android allows them without bytecode rewriting —
 * activity lifecycle, window touch/key dispatch (click
 * stack traces), HttpURLConnection through a
 * URLStreamHandlerFactory wrapper, and database file
 * changes via FileObserver. OkHttp/Retrofit clients built
 * before arming, native calls, and SQLite statements inside
 * the app cannot be hooked this way; the log says so.
 */
public final class RuntimeDiscovery {

    private static final String TAG = "ControlInject";
    private static final int MAX_LOG = 400;
    private static final Deque<String> LOG = new ArrayDeque<>();
    private static boolean armed;
    private static boolean factoryInstalled;
    private static Application.ActivityLifecycleCallbacks callbacks;
    private static final WeakHashMap<Window, Window.Callback>
            WRAPPED = new WeakHashMap<>();
    private static final List<FileObserver> OBSERVERS =
            new ArrayList<>();

    private RuntimeDiscovery() {
    }

    private static synchronized void log(String kind,
                                         String detail) {
        String line = System.currentTimeMillis()
                + " [" + kind + "] " + detail;
        LOG.addFirst(line);
        while (LOG.size() > MAX_LOG) LOG.removeLast();
        Log.i(TAG, line);
    }

    private static String stack() {
        StringBuilder sb = new StringBuilder();
        StackTraceElement[] trace =
                Thread.currentThread().getStackTrace();
        int shown = 0;
        for (StackTraceElement e : trace) {
            String cls = e.getClassName();
            if (cls.startsWith("app.control.inject")
                    || cls.startsWith("java.lang.Thread")) {
                continue;
            }
            sb.append("\n    at ").append(e);
            if (++shown >= 18) break;
        }
        return sb.toString();
    }

    // ---- discovery ----

    public static String discover(Context ctx, String query) {
        String q = query == null ? ""
                : query.trim().toLowerCase(Locale.US);
        Set<String> defined = definedClasses(ctx);
        StringBuilder sb = new StringBuilder();
        sb.append("runtime discovery · pkg=")
                .append(ctx.getPackageName())
                .append(" · defined classes=")
                .append(defined.size())
                .append(" · query=\"").append(query)
                .append("\"\n");
        int matches = 0;
        for (String name : defined) {
            if (!q.isEmpty()
                    && !name.toLowerCase(Locale.US)
                            .contains(q)) {
                continue;
            }
            matches++;
            if (matches > 120) continue;
            boolean loaded = isLoaded(ctx, name);
            sb.append(loaded ? "[loaded] " : "[defined] ")
                    .append(name).append('\n');
            if (loaded || !q.isEmpty()) {
                sb.append(reflect(ctx, name));
            }
        }
        if (matches > 120) {
            sb.append("… ").append(matches - 120)
                    .append(" more matches; refine query\n");
        }
        if (matches == 0) {
            sb.append("No defined class matches. Dynamic "
                    + "dex in another class loader, native "
                    + "code, or another process will not "
                    + "appear here.\n");
        }
        sb.append("Limits: obfuscated names as-is; native/"
                + "JNI internals invisible; other processes "
                + "need their own inject copy.\n");
        return sb.toString();
    }

    /** 3.348: defined class names for the injected
     *  reply handler's send-method search. */
    public static Set<String> loadedClassNames(Context ctx) {
        return definedClasses(ctx);
    }

    private static Set<String> definedClasses(Context ctx) {
        Set<String> out = new LinkedHashSet<>();
        ClassLoader loader = ctx.getClassLoader();
        while (loader != null) {
            try {
                Field pathListField = findField(
                        loader.getClass(), "pathList");
                if (pathListField != null) {
                    pathListField.setAccessible(true);
                    Object pathList =
                            pathListField.get(loader);
                    Field elementsField = findField(
                            pathList.getClass(), "dexElements");
                    if (elementsField != null) {
                        elementsField.setAccessible(true);
                        Object[] elements = (Object[])
                                elementsField.get(pathList);
                        if (elements != null) {
                            for (Object element : elements) {
                                collectDex(element, out);
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            loader = loader.getParent();
        }
        return out;
    }

    private static void collectDex(Object element,
                                   Set<String> out) {
        try {
            Field dexField = findField(element.getClass(),
                    "dexFile");
            if (dexField == null) return;
            dexField.setAccessible(true);
            Object dexFile = dexField.get(element);
            if (dexFile == null) return;
            Method entries = dexFile.getClass()
                    .getMethod("entries");
            Enumeration<?> names =
                    (Enumeration<?>) entries.invoke(dexFile);
            while (names.hasMoreElements()) {
                out.add(String.valueOf(names.nextElement()));
            }
        } catch (Throwable ignored) {
        }
    }

    private static Field findField(Class<?> cls, String name) {
        for (Class<?> c = cls; c != null;
                c = c.getSuperclass()) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private static boolean isLoaded(Context ctx, String name) {
        try {
            Method findLoaded = ClassLoader.class
                    .getDeclaredMethod("findLoadedClass",
                            String.class);
            findLoaded.setAccessible(true);
            return findLoaded.invoke(ctx.getClassLoader(),
                    name) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String reflect(Context ctx, String name) {
        StringBuilder sb = new StringBuilder();
        try {
            Class<?> cls = Class.forName(name, false,
                    ctx.getClassLoader());
            sb.append("  ").append(Modifier.toString(
                    cls.getModifiers())).append(" class ")
                    .append(cls.getName());
            if (cls.getSuperclass() != null) {
                sb.append(" extends ")
                        .append(cls.getSuperclass().getName());
            }
            Class<?>[] ifaces = cls.getInterfaces();
            if (ifaces.length > 0) {
                sb.append(" implements");
                for (Class<?> iface : ifaces) {
                    sb.append(' ').append(iface.getName());
                }
            }
            sb.append('\n');
            for (Constructor<?> ctor
                    : cls.getDeclaredConstructors()) {
                sb.append("  ctor ")
                        .append(Modifier.toString(
                                ctor.getModifiers()))
                        .append('(')
                        .append(params(
                                ctor.getParameterTypes()))
                        .append(")\n");
            }
            for (Field f : cls.getDeclaredFields()) {
                sb.append("  field ")
                        .append(Modifier.toString(
                                f.getModifiers()))
                        .append(' ')
                        .append(f.getType().getName())
                        .append(' ').append(f.getName())
                        .append('\n');
            }
            for (Method m : cls.getDeclaredMethods()) {
                sb.append("  method ")
                        .append(Modifier.toString(
                                m.getModifiers()))
                        .append(' ')
                        .append(m.getReturnType().getName())
                        .append(' ').append(m.getName())
                        .append('(')
                        .append(params(
                                m.getParameterTypes()))
                        .append(")\n");
            }
        } catch (Throwable t) {
            sb.append("  reflect failed: ").append(t)
                    .append('\n');
        }
        return sb.toString();
    }

    private static String params(Class<?>[] types) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(types[i].getName());
        }
        return sb.toString();
    }

    public static String stacks() {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<Thread, StackTraceElement[]>
                e : Thread.getAllStackTraces().entrySet()) {
            sb.append("Thread ").append(e.getKey().getName())
                    .append(" ").append(e.getKey().getState())
                    .append('\n');
            int shown = 0;
            for (StackTraceElement frame : e.getValue()) {
                sb.append("    at ").append(frame)
                        .append('\n');
                if (++shown >= 24) break;
            }
        }
        return sb.toString();
    }

    // ---- API / event log hooks ----

    public static synchronized String arm(Context ctx) {
        if (armed) return status();
        armed = true;
        Context app = ctx.getApplicationContext();
        if (app instanceof Application) {
            callbacks =
                    new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityCreated(
                        Activity a, Bundle b) {
                    log("activity", "created "
                            + a.getClass().getName()
                            + stack());
                    wrapWindow(a);
                }
                @Override public void onActivityStarted(
                        Activity a) {
                    log("activity", "started "
                            + a.getClass().getName());
                    wrapWindow(a);
                }
                @Override public void onActivityResumed(
                        Activity a) {
                    log("activity", "resumed "
                            + a.getClass().getName());
                    wrapWindow(a);
                }
                @Override public void onActivityPaused(
                        Activity a) {
                    log("activity", "paused "
                            + a.getClass().getName());
                }
                @Override public void onActivityStopped(
                        Activity a) {
                }
                @Override public void onActivitySaveInstanceState(
                        Activity a, Bundle b) {
                }
                @Override public void onActivityDestroyed(
                        Activity a) {
                    log("activity", "destroyed "
                            + a.getClass().getName());
                }
            };
            ((Application) app)
                    .registerActivityLifecycleCallbacks(
                            callbacks);
        }
        installUrlFactory();
        watchDatabases(ctx);
        log("api-log", "armed in " + ctx.getPackageName()
                + " (lifecycle/click dispatch/"
                + "HttpURLConnection/db files; pre-built "
                + "OkHttp/native/SQLite statements are "
                + "not hookable without bytecode rewrite)");
        return status();
    }

    public static synchronized String disarm(Context ctx) {
        armed = false;
        Context app = ctx.getApplicationContext();
        if (app instanceof Application && callbacks != null) {
            ((Application) app)
                    .unregisterActivityLifecycleCallbacks(
                            callbacks);
            callbacks = null;
        }
        for (FileObserver observer : OBSERVERS) {
            try {
                observer.stopWatching();
            } catch (Throwable ignored) {
            }
        }
        OBSERVERS.clear();
        log("api-log", "disarmed (URL factory stays "
                + "installed for process life, logging "
                + "gated off)");
        return status();
    }

    public static synchronized String status() {
        StringBuilder sb = new StringBuilder();
        sb.append("api log armed=").append(armed)
                .append(" urlFactory=").append(factoryInstalled)
                .append(" events=").append(LOG.size())
                .append('\n');
        for (String line : LOG) {
            sb.append(line).append('\n');
            if (sb.length() > 50000) break;
        }
        return sb.toString();
    }

    private static void wrapWindow(Activity activity) {
        try {
            Window window = activity.getWindow();
            if (window == null) return;
            synchronized (WRAPPED) {
                if (WRAPPED.containsKey(window)) return;
                final Window.Callback original =
                        window.getCallback();
                WRAPPED.put(window, original);
                window.setCallback(new Window.Callback() {
                    @Override public boolean dispatchKeyEvent(
                            android.view.KeyEvent event) {
                        if (armed && event.getAction()
                                == android.view.KeyEvent
                                        .ACTION_DOWN) {
                            log("key", "code="
                                    + event.getKeyCode()
                                    + stack());
                        }
                        return original != null
                                && original.dispatchKeyEvent(
                                        event);
                    }
                    @Override public boolean
                            dispatchKeyShortcutEvent(
                                    android.view.KeyEvent e) {
                        return original != null
                                && original
                                        .dispatchKeyShortcutEvent(e);
                    }
                    @Override public boolean dispatchTouchEvent(
                            MotionEvent event) {
                        if (armed && event.getAction()
                                == MotionEvent.ACTION_UP) {
                            View focus = activity
                                    .getCurrentFocus();
                            log("click/touch", "x="
                                    + event.getX() + " y="
                                    + event.getY()
                                    + " focus=" + (focus == null
                                    ? "?" : focus.getClass()
                                            .getName()
                                            + " id=" + focus.getId())
                                    + stack());
                        }
                        return original != null
                                && original.dispatchTouchEvent(
                                        event);
                    }
                    @Override public boolean
                            dispatchTrackballEvent(
                                    MotionEvent e) {
                        return original != null
                                && original
                                        .dispatchTrackballEvent(e);
                    }
                    @Override public boolean
                            dispatchGenericMotionEvent(
                                    MotionEvent e) {
                        return original != null
                                && original
                                        .dispatchGenericMotionEvent(e);
                    }
                    @Override public boolean
                            dispatchPopulateAccessibilityEvent(
                                    android.view.accessibility
                                            .AccessibilityEvent e) {
                        return original != null
                                && original
                                        .dispatchPopulateAccessibilityEvent(e);
                    }
                    @Override public View onCreatePanelView(
                            int featureId) {
                        return original == null ? null
                                : original.onCreatePanelView(
                                        featureId);
                    }
                    @Override public boolean onCreatePanelMenu(
                            int featureId,
                            android.view.Menu menu) {
                        return original != null
                                && original.onCreatePanelMenu(
                                        featureId, menu);
                    }
                    @Override public boolean onPreparePanel(
                            int featureId, View view,
                            android.view.Menu menu) {
                        return original != null
                                && original.onPreparePanel(
                                        featureId, view, menu);
                    }
                    @Override public boolean onMenuOpened(
                            int featureId,
                            android.view.Menu menu) {
                        return original != null
                                && original.onMenuOpened(
                                        featureId, menu);
                    }
                    @Override public boolean onMenuItemSelected(
                            int featureId,
                            android.view.MenuItem item) {
                        return original != null
                                && original.onMenuItemSelected(
                                        featureId, item);
                    }
                    @Override public void onWindowAttributesChanged(
                            android.view.WindowManager.LayoutParams attrs) {
                        if (original != null) {
                            original.onWindowAttributesChanged(
                                    attrs);
                        }
                    }
                    @Override public void onContentChanged() {
                        if (original != null) {
                            original.onContentChanged();
                        }
                    }
                    @Override public void onWindowFocusChanged(
                            boolean hasFocus) {
                        if (original != null) {
                            original.onWindowFocusChanged(
                                    hasFocus);
                        }
                    }
                    @Override public void onAttachedToWindow() {
                        if (original != null) {
                            original.onAttachedToWindow();
                        }
                    }
                    @Override public void onDetachedFromWindow() {
                        if (original != null) {
                            original.onDetachedFromWindow();
                        }
                    }
                    @Override public void onPanelClosed(
                            int featureId,
                            android.view.Menu menu) {
                        if (original != null) {
                            original.onPanelClosed(
                                    featureId, menu);
                        }
                    }
                    @Override public boolean onSearchRequested() {
                        return original != null
                                && original.onSearchRequested();
                    }
                    @Override public boolean onSearchRequested(
                            android.view.SearchEvent e) {
                        return original != null
                                && original.onSearchRequested(e);
                    }
                    @Override public android.view.ActionMode
                            onWindowStartingActionMode(
                                    android.view.ActionMode
                                            .Callback callback) {
                        return original == null ? null
                                : original
                                        .onWindowStartingActionMode(
                                                callback);
                    }
                    @Override public android.view.ActionMode
                            onWindowStartingActionMode(
                                    android.view.ActionMode
                                            .Callback callback,
                                    int type) {
                        return original == null ? null
                                : original
                                        .onWindowStartingActionMode(
                                                callback, type);
                    }
                    @Override public void onActionModeStarted(
                            android.view.ActionMode mode) {
                        if (original != null) {
                            original.onActionModeStarted(mode);
                        }
                    }
                    @Override public void onActionModeFinished(
                            android.view.ActionMode mode) {
                        if (original != null) {
                            original.onActionModeFinished(mode);
                        }
                    }
                });
            }
        } catch (Throwable ignored) {
        }
    }


    private static void installUrlFactory() {
        if (factoryInstalled) return;
        try {
            URL.setURLStreamHandlerFactory(
                    new URLStreamHandlerFactory() {
                @Override public URLStreamHandler
                        createURLStreamHandler(String protocol) {
                    if (!protocol.equals("http")
                            && !protocol.equals("https")) {
                        return null;
                    }
                    return new URLStreamHandler() {
                        @Override protected URLConnection
                                openConnection(URL url)
                                        throws java.io.IOException {
                            if (armed) {
                                log("network", protocol + " "
                                        + url + stack());
                            }
                            // Delegate to the platform
                            // handler reflectively.
                            try {
                                Class<?> cls = Class.forName(
                                        protocol.equals("https")
                                        ? "com.android.okhttp"
                                                + ".HttpsHandler"
                                        : "com.android.okhttp"
                                                + ".HttpHandler");
                                URLStreamHandler handler =
                                        (URLStreamHandler) cls
                                                .getDeclaredConstructor()
                                                .newInstance();
                                Method open = URLStreamHandler
                                        .class.getDeclaredMethod(
                                                "openConnection",
                                                URL.class);
                                open.setAccessible(true);
                                return (URLConnection) open
                                        .invoke(handler, url);
                            } catch (Throwable t) {
                                throw new java.io.IOException(
                                        "platform handler "
                                                + "unavailable: "
                                                + t);
                            }
                        }
                    };
                }
            });
            factoryInstalled = true;
        } catch (Throwable t) {
            log("network", "URL factory not installed "
                    + "(already set by app?): " + t);
        }
    }

    private static void watchDatabases(Context ctx) {
        try {
            File dir = new File(ctx.getApplicationInfo()
                    .dataDir, "databases");
            if (!dir.isDirectory()) return;
            FileObserver observer = new FileObserver(
                    dir.getAbsolutePath(),
                    FileObserver.MODIFY | FileObserver.CREATE
                            | FileObserver.DELETE
                            | FileObserver.MOVED_TO) {
                @Override public void onEvent(int event,
                                              String path) {
                    if (armed && path != null
                            && !path.endsWith("-shm")) {
                        log("db-file", path + " event="
                                + event + stack());
                    }
                }
            };
            observer.startWatching();
            OBSERVERS.add(observer);
            // Touch SQLite so the class is discoverable.
            log("db", "watching " + dir + " ("
                    + SQLiteDatabase.class.getName()
                    + " statements themselves are not "
                    + "hookable without bytecode rewrite)");
        } catch (Throwable ignored) {
        }
    }
}
