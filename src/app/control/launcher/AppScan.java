/* M1 provenance: exact-patch-java. Verbatim from patches/src/AppScan.java. Baseline 3.294/499. */
package app.control.launcher;

import java.util.Locale;

/**
 * Static scan classifiers (3.218, Tim: "scan app database
 * entries/modifications, external API/service calls, listeners
 * for external calls"). Pure string/class-name matching over
 * dex strings and class hierarchy; no execution. Ceilings:
 * obfuscated/encrypted strings and runtime-built URLs/SQL are
 * invisible; matches are leads, not proof of a live call.
 */
public final class AppScan {

    private AppScan() {}

    public static boolean isDbString(String s) {
        if (s == null) return false;
        String v = s.trim();
        String low = v.toLowerCase(Locale.US);
        return low.startsWith("create table")
                || low.startsWith("create index")
                || low.startsWith("insert into")
                || low.startsWith("insert or")
                || low.startsWith("update ")
                || low.startsWith("delete from")
                || low.startsWith("select ")
                || low.startsWith("drop table")
                || low.startsWith("alter table")
                || low.contains("sqlite")
                || low.endsWith(".db")
                || low.endsWith(".sqlite")
                || low.contains("roomdatabase")
                || low.contains("content://")
                || low.contains("shared_prefs")
                || low.contains("datastore");
    }

    public static boolean isApiString(String s) {
        if (s == null) return false;
        String low = s.trim().toLowerCase(Locale.US);
        return low.startsWith("http://")
                || low.startsWith("https://")
                || low.startsWith("wss://")
                || low.startsWith("ws://")
                || low.contains("://api.")
                || low.contains("/api/")
                || low.matches(".*/(v\\d+)/.*")
                || low.contains("retrofit")
                || low.contains("okhttp")
                || low.contains("graphql")
                || low.contains("websocket");
    }

    public static boolean isDbClass(String name, String superclass) {
        String n = name == null ? "" : name;
        String sup = superclass == null ? "" : superclass;
        return sup.contains("SQLiteOpenHelper")
                || sup.contains("RoomDatabase")
                || sup.contains("ContentProvider")
                || n.endsWith("Dao") || n.endsWith("DAO")
                || n.endsWith("Database")
                || n.endsWith("Repository");
    }

    public static boolean isApiClass(String name, String superclass) {
        String n = name == null ? "" : name;
        String sup = superclass == null ? "" : superclass;
        return n.endsWith("Api") || n.endsWith("API")
                || n.endsWith("ApiService")
                || n.endsWith("ServiceClient")
                || sup.contains("WebSocket")
                || n.contains("Retrofit")
                || n.contains("OkHttp");
    }

    public static boolean isListenerClass(String name,
                                          String superclass,
                                          Iterable<String> interfaces) {
        String sup = superclass == null ? "" : superclass;
        if (sup.contains("BroadcastReceiver")
                || sup.contains("ContentObserver")
                || sup.contains("Service")
                        && name != null
                        && name.endsWith("Service")) {
            return true;
        }
        if (interfaces != null) {
            for (String iface : interfaces) {
                if (iface != null
                        && (iface.endsWith("Listener")
                                || iface.endsWith("Callback")
                                || iface.contains("Observer"))) {
                    return true;
                }
            }
        }
        return name != null && (name.endsWith("Receiver")
                || name.endsWith("Listener"));
    }

    public static boolean isListenerMethod(String name) {
        if (name == null) return false;
        return name.equals("onReceive")
                || name.equals("registerReceiver")
                || name.equals("registerContentObserver")
                || name.startsWith("add") && name.endsWith("Listener")
                || name.startsWith("setOn") && name.endsWith("Listener")
                || name.equals("onMessageReceived")
                || name.equals("onNewIntent");
    }

    public static boolean isDbMethod(String className, String method) {
        if (method == null) return false;
        boolean provider = className != null
                && (className.endsWith("Provider")
                        || className.endsWith("Dao")
                        || className.endsWith("Database"));
        return provider && (method.equals("query")
                || method.equals("insert")
                || method.equals("update")
                || method.equals("delete")
                || method.equals("onCreate")
                || method.equals("onUpgrade"));
    }
}
