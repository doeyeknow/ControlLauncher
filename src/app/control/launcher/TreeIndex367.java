package app.control.launcher;

import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 3.367 persistent decompiler tree index (Tim: "The
 * decompiler needs a database for the tree index that
 * can be searched and saved so it doesn't need to
 * reindex everytime").
 *
 * One SQLite database in app-private storage
 * (files/decompiler-index/tree-index.db) keyed by
 * package + version + APK SHA-256 (per base/split
 * file). Tables: apps, apk_files, entries (classes /
 * methods / calls / fields / resources / strings /
 * manifest / receivers / database schema) with an
 * FTS4 full-text index over title/detail/class/member
 * (LIKE fallback if FTS4 is unavailable), calls
 * (caller -> callee per invoke site), and the call
 * tree snapshot (tree_dexes / tree_classes /
 * tree_methods) so DebuggerTree347 opens from the
 * saved index instead of rescanning every dex.
 *
 * Incremental: each APK file is hashed; unchanged
 * files load from the database, only a changed
 * base/split is reindexed and its rows replaced.
 * An app update changes the hash, so stale rows for
 * the old hash are pruned on the next save. Edits
 * staged in the tree/class editor mark the app
 * stale, forcing one reindex on next open.
 * Database row values are never persisted (schema
 * only: database/table/column names), matching the
 * 3.344 privacy rule; rows stay live in memory.
 */
public final class TreeIndex367 {

    public static final String MARKER =
            "decompiler-tree-index-db-3.367";

    private TreeIndex367() {
    }

    // ---------- identity ----------

    static final class ApkId {
        String path;
        long size;
        long mtime;
        String hash;
        boolean base;
    }

    static final class Identity {
        String pkg;
        long versionCode;
        String versionName;
        String apkHash; // combined hash of all files
        final List<ApkId> apks = new ArrayList<>();
    }

    private static final Map<String, Identity> ID_CACHE =
            new HashMap<>();

    /** Package + version + real SHA-256 of each APK
     *  file. Cached per process by path/size/mtime so
     *  repeat opens in one session do not rehash. */
    static synchronized Identity identity(Context ctx,
                                          String pkg)
            throws Exception {
        PackageInfo pi = ctx.getPackageManager()
                .getPackageInfo(pkg, 0);
        ApplicationInfo info = pi.applicationInfo;
        List<String> paths = new ArrayList<>();
        List<Boolean> bases = new ArrayList<>();
        if (info.sourceDir != null) {
            paths.add(info.sourceDir);
            bases.add(true);
        }
        if (info.splitSourceDirs != null) {
            for (String s : info.splitSourceDirs) {
                paths.add(s);
                bases.add(false);
            }
        }
        StringBuilder sig = new StringBuilder(pkg);
        for (String p : paths) {
            File f = new File(p);
            sig.append('|').append(p).append(':')
                    .append(f.length()).append(':')
                    .append(f.lastModified());
        }
        Identity cached = ID_CACHE.get(sig.toString());
        if (cached != null) return cached;
        Identity id = new Identity();
        id.pkg = pkg;
        id.versionCode = pi.getLongVersionCode();
        id.versionName = pi.versionName;
        StringBuilder combined = new StringBuilder();
        for (int i = 0; i < paths.size(); i++) {
            File f = new File(paths.get(i));
            ApkId a = new ApkId();
            a.path = paths.get(i);
            a.size = f.length();
            a.mtime = f.lastModified();
            a.hash = sha256File(f);
            a.base = bases.get(i);
            id.apks.add(a);
            combined.append(a.hash).append('|');
        }
        id.apkHash = sha256(combined.toString());
        if (ID_CACHE.size() > 8) ID_CACHE.clear();
        ID_CACHE.put(sig.toString(), id);
        return id;
    }

    private static String sha256File(File f)
            throws Exception {
        MessageDigest md = MessageDigest
                .getInstance("SHA-256");
        try (InputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        }
        return hex(md.digest());
    }

    private static String sha256(String s) {
        try {
            return hex(MessageDigest.getInstance("SHA-256")
                    .digest(s.getBytes(
                            StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return String.valueOf(s.hashCode());
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    // ---------- database ----------

    private static File dbFile(Context ctx) {
        File dir = new File(ctx.getFilesDir(),
                "decompiler-index");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return new File(dir, "tree-index.db");
    }

    private static boolean ftsOk;

    private static synchronized SQLiteDatabase open(
            Context ctx) {
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(
                dbFile(ctx), null);
        db.execSQL("PRAGMA journal_mode=WAL");
        db.execSQL("CREATE TABLE IF NOT EXISTS meta("
                + "key TEXT PRIMARY KEY, value TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS apps("
                + "pkg TEXT, version_code INTEGER,"
                + "version_name TEXT, apk_hash TEXT,"
                + "indexed_at INTEGER, entry_count INTEGER,"
                + "call_count INTEGER, stale INTEGER,"
                + "note TEXT, PRIMARY KEY(pkg, apk_hash))");
        db.execSQL("CREATE TABLE IF NOT EXISTS apk_files("
                + "pkg TEXT, apk_hash TEXT, path TEXT,"
                + "size INTEGER, mtime INTEGER,"
                + "file_hash TEXT, base INTEGER,"
                + "indexed_at INTEGER,"
                + "entry_count INTEGER,"
                + "PRIMARY KEY(pkg, path))");
        db.execSQL("CREATE TABLE IF NOT EXISTS entries("
                + "id INTEGER PRIMARY KEY, pkg TEXT,"
                + "apk_hash TEXT, apk_path TEXT, grp TEXT,"
                + "title TEXT, detail TEXT, dex_name TEXT,"
                + "class_name TEXT, member TEXT,"
                + "res_mode TEXT, res_query TEXT,"
                + "db_path TEXT, db_rel TEXT,"
                + "db_table TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS"
                + " idx_entries_pkg ON entries"
                + "(pkg, apk_hash, grp)");
        db.execSQL("CREATE INDEX IF NOT EXISTS"
                + " idx_entries_apk ON entries"
                + "(pkg, apk_path)");
        db.execSQL("CREATE TABLE IF NOT EXISTS calls("
                + "id INTEGER PRIMARY KEY, pkg TEXT,"
                + "apk_hash TEXT, apk_path TEXT,"
                + "dex_name TEXT, caller_class TEXT,"
                + "caller_member TEXT, callee TEXT,"
                + "opcode TEXT, code_unit_off INTEGER)");
        db.execSQL("CREATE INDEX IF NOT EXISTS"
                + " idx_calls_caller ON calls"
                + "(pkg, apk_hash, caller_class,"
                + "caller_member)");
        db.execSQL("CREATE TABLE IF NOT EXISTS"
                + " tree_dexes(pkg TEXT, apk_hash TEXT,"
                + "dex_idx INTEGER, apk_path TEXT,"
                + "entry TEXT, base INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS"
                + " tree_classes(pkg TEXT, apk_hash TEXT,"
                + "desc TEXT, pkg_name TEXT,"
                + "dex_idx INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS"
                + " tree_methods(pkg TEXT, apk_hash TEXT,"
                + "class_desc TEXT, name TEXT, proto TEXT,"
                + "access INTEGER, code_off INTEGER,"
                + "call_count INTEGER, dex_idx INTEGER)");
        db.execSQL("CREATE INDEX IF NOT EXISTS"
                + " idx_tree_methods ON tree_methods"
                + "(pkg, apk_hash, class_desc)");
        try {
            db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS"
                    + " entries_fts USING fts4(title,"
                    + "detail, class_name, member, grp)");
            ftsOk = true;
        } catch (Throwable t) {
            ftsOk = false;
        }
        ContentValues marker = new ContentValues();
        marker.put("key", "marker");
        marker.put("value", MARKER);
        db.insertWithOnConflict("meta", null, marker,
                SQLiteDatabase.CONFLICT_REPLACE);
        return db;
    }

    private static boolean isStale(SQLiteDatabase db,
                                   Identity id) {
        try (Cursor c = db.rawQuery(
                "SELECT stale FROM apps WHERE pkg=?"
                        + " AND apk_hash=?",
                new String[]{id.pkg, id.apkHash})) {
            return c.moveToFirst() && c.getInt(0) != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void touchApp(SQLiteDatabase db,
                                 Identity id, String note) {
        long entries = count(db, "entries", id);
        long calls = count(db, "calls", id);
        ContentValues v = new ContentValues();
        v.put("pkg", id.pkg);
        v.put("version_code", id.versionCode);
        v.put("version_name", id.versionName);
        v.put("apk_hash", id.apkHash);
        v.put("indexed_at", System.currentTimeMillis());
        v.put("entry_count", entries);
        v.put("call_count", calls);
        v.put("stale", 0);
        v.put("note", note);
        db.insertWithOnConflict("apps", null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
        // Prune rows from older APK hashes (app update).
        String[] args = {id.pkg, id.apkHash};
        db.execSQL("DELETE FROM entries_fts WHERE rowid"
                + " IN (SELECT id FROM entries WHERE"
                + " pkg=? AND apk_hash<>?)", args);
        for (String table : new String[]{"entries",
                "calls", "tree_dexes", "tree_classes",
                "tree_methods", "apps"}) {
            db.delete(table, "pkg=? AND apk_hash<>?",
                    args);
        }
    }

    private static long count(SQLiteDatabase db,
                              String table, Identity id) {
        try (Cursor c = db.rawQuery("SELECT COUNT(*)"
                + " FROM " + table
                + " WHERE pkg=? AND apk_hash=?",
                new String[]{id.pkg, id.apkHash})) {
            return c.moveToFirst() ? c.getLong(0) : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    // ---------- entries ----------

    private static long insertEntry(SQLiteDatabase db,
                                    Identity id,
                                    String apkPath,
                                    DecompilerSearch344.Entry e) {
        ContentValues v = new ContentValues();
        v.put("pkg", id.pkg);
        v.put("apk_hash", id.apkHash);
        v.put("apk_path", apkPath);
        v.put("grp", e.group);
        v.put("title", e.title);
        v.put("detail", e.detail);
        v.put("dex_name", e.dexName);
        v.put("class_name", e.className);
        v.put("member", e.member);
        v.put("res_mode", e.resMode);
        v.put("res_query", e.resQuery);
        v.put("db_path", e.dbPath);
        v.put("db_rel", e.dbRel);
        v.put("db_table", e.dbTable);
        long rowId = db.insert("entries", null, v);
        if (ftsOk && rowId > 0) {
            ContentValues f = new ContentValues();
            f.put("rowid", rowId);
            f.put("title", e.title);
            f.put("detail", e.detail);
            f.put("class_name", e.className);
            f.put("member", e.member);
            f.put("grp", e.group);
            try {
                db.insert("entries_fts", null, f);
            } catch (Throwable ignored) {
            }
        }
        return rowId;
    }

    private static DecompilerSearch344.Entry readEntry(
            Cursor c) {
        DecompilerSearch344.Entry e =
                new DecompilerSearch344.Entry();
        e.group = c.getString(0);
        e.title = c.getString(1);
        e.detail = c.getString(2);
        e.apkPath = c.getString(3);
        e.dexName = c.getString(4);
        e.className = c.getString(5);
        e.member = c.getString(6);
        e.resMode = c.getString(7);
        e.resQuery = c.getString(8);
        e.dbPath = c.getString(9);
        e.dbRel = c.getString(10);
        e.dbTable = c.getString(11);
        e.dbSchema = "Database".equals(e.group)
                && (e.apkPath == null
                        || e.apkPath.isEmpty());
        return e;
    }

    private static final String ENTRY_COLS =
            "grp,title,detail,apk_path,dex_name,"
                    + "class_name,member,res_mode,"
                    + "res_query,db_path,db_rel,db_table";

    /** Saved entries for one APK file, or null when
     *  that file changed / was never indexed / the
     *  app was marked stale by an edit. Calls rows
     *  are capped in memory; FTS search reaches all. */
    static List<DecompilerSearch344.Entry> loadApkEntries(
            Context ctx, Identity id, ApkId apk,
            int callCap) {
        SQLiteDatabase db = open(ctx);
        try {
            if (isStale(db, id)) return null;
            try (Cursor c = db.rawQuery(
                    "SELECT file_hash FROM apk_files"
                            + " WHERE pkg=? AND path=?",
                    new String[]{id.pkg, apk.path})) {
                if (!c.moveToFirst()
                        || !apk.hash.equals(
                                c.getString(0))) {
                    return null;
                }
            }
            List<DecompilerSearch344.Entry> out =
                    new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT " + ENTRY_COLS
                            + " FROM entries WHERE pkg=?"
                            + " AND apk_path=?"
                            + " AND grp<>'Calls'"
                            + " ORDER BY id",
                    new String[]{id.pkg, apk.path})) {
                while (c.moveToNext()) {
                    out.add(readEntry(c));
                }
            }
            try (Cursor c = db.rawQuery(
                    "SELECT " + ENTRY_COLS
                            + " FROM entries WHERE pkg=?"
                            + " AND apk_path=?"
                            + " AND grp='Calls'"
                            + " ORDER BY id LIMIT " + callCap,
                    new String[]{id.pkg, apk.path})) {
                while (c.moveToNext()) {
                    out.add(readEntry(c));
                }
            }
            return out.isEmpty() ? null : out;
        } catch (Throwable t) {
            return null;
        } finally {
            db.close();
        }
    }

    /** Replace one APK file's saved entries (its Calls
     *  rows are streamed separately by CallSink). */
    static void saveApkEntries(Context ctx, Identity id,
                               ApkId apk,
                               List<DecompilerSearch344.Entry>
                                       entries) {
        SQLiteDatabase db = open(ctx);
        try {
            db.beginTransaction();
            String[] args = {id.pkg, apk.path};
            db.execSQL("DELETE FROM entries_fts WHERE"
                    + " rowid IN (SELECT id FROM entries"
                    + " WHERE pkg=? AND apk_path=?"
                    + " AND grp<>'Calls')", args);
            db.delete("entries",
                    "pkg=? AND apk_path=?"
                            + " AND grp<>'Calls'", args);
            for (DecompilerSearch344.Entry e : entries) {
                if (!"Calls".equals(e.group)) {
                    insertEntry(db, id, apk.path, e);
                }
            }
            ContentValues v = new ContentValues();
            v.put("pkg", id.pkg);
            v.put("apk_hash", id.apkHash);
            v.put("path", apk.path);
            v.put("size", apk.size);
            v.put("mtime", apk.mtime);
            v.put("file_hash", apk.hash);
            v.put("base", apk.base ? 1 : 0);
            v.put("indexed_at",
                    System.currentTimeMillis());
            v.put("entry_count", entries.size());
            db.insertWithOnConflict("apk_files", null, v,
                    SQLiteDatabase.CONFLICT_REPLACE);
            touchApp(db, id, "saved index");
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    /** Database schema entries (names/tables/columns,
     *  never row values), saved under apk_path=''. */
    static List<DecompilerSearch344.Entry> loadDbSchema(
            Context ctx, Identity id) {
        SQLiteDatabase db = open(ctx);
        try {
            if (isStale(db, id)) return null;
            List<DecompilerSearch344.Entry> out =
                    new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT " + ENTRY_COLS
                            + " FROM entries WHERE pkg=?"
                            + " AND apk_hash=?"
                            + " AND apk_path=''"
                            + " AND grp='Database'"
                            + " ORDER BY id",
                    new String[]{id.pkg, id.apkHash})) {
                while (c.moveToNext()) {
                    out.add(readEntry(c));
                }
            }
            return out.isEmpty() ? null : out;
        } catch (Throwable t) {
            return null;
        } finally {
            db.close();
        }
    }

    static void saveDbSchema(Context ctx, Identity id,
                             List<DecompilerSearch344.Entry>
                                     schema) {
        SQLiteDatabase db = open(ctx);
        try {
            db.beginTransaction();
            String[] args = {id.pkg};
            db.execSQL("DELETE FROM entries_fts WHERE"
                    + " rowid IN (SELECT id FROM entries"
                    + " WHERE pkg=? AND apk_path=''"
                    + " AND grp='Database')", args);
            db.delete("entries",
                    "pkg=? AND apk_path=''"
                            + " AND grp='Database'", args);
            for (DecompilerSearch344.Entry e : schema) {
                insertEntry(db, id, "", e);
            }
            touchApp(db, id, "saved index");
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    // ---------- calls (streamed) ----------

    /** Streams invoke sites for one dex into calls +
     *  Calls entries + FTS, replacing that dex's old
     *  rows. Used by both the search indexer and the
     *  call-tree indexer so either road fills it. */
    static final class CallSink {
        private final SQLiteDatabase db;
        private final Identity id;
        private final String apkPath;
        private final String dexName;
        private final SQLiteStatement callStmt;
        private final SQLiteStatement entryStmt;
        private final SQLiteStatement ftsStmt;
        int count;

        CallSink(Context ctx, Identity id, String apkPath,
                 String dexName) {
            this.id = id;
            this.apkPath = apkPath;
            this.dexName = dexName;
            db = open(ctx);
            db.beginTransaction();
            String[] args = {id.pkg, apkPath, dexName};
            db.execSQL("DELETE FROM entries_fts WHERE"
                    + " rowid IN (SELECT id FROM entries"
                    + " WHERE pkg=? AND apk_path=?"
                    + " AND dex_name=? AND grp='Calls')",
                    args);
            db.delete("entries",
                    "pkg=? AND apk_path=? AND dex_name=?"
                            + " AND grp='Calls'", args);
            db.delete("calls",
                    "pkg=? AND apk_path=? AND dex_name=?",
                    args);
            callStmt = db.compileStatement(
                    "INSERT INTO calls(pkg,apk_hash,"
                            + "apk_path,dex_name,"
                            + "caller_class,caller_member,"
                            + "callee,opcode,code_unit_off)"
                            + " VALUES(?,?,?,?,?,?,?,?,?)");
            entryStmt = db.compileStatement(
                    "INSERT INTO entries(pkg,apk_hash,"
                            + "apk_path,grp,title,detail,"
                            + "dex_name,class_name,member,"
                            + "res_query) VALUES"
                            + "(?,?,?,'Calls',?,?,?,?,?,?)");
            ftsStmt = ftsOk ? db.compileStatement(
                    "INSERT INTO entries_fts(rowid,title,"
                            + "detail,class_name,member,grp)"
                            + " VALUES(?,?,?,?,?,'Calls')")
                    : null;
        }

        void add(String callerClass, String callerMember,
                 String callee, String opcode,
                 int codeUnitOff) {
            try {
                callStmt.bindString(1, id.pkg);
                callStmt.bindString(2, id.apkHash);
                callStmt.bindString(3, apkPath);
                callStmt.bindString(4, dexName);
                callStmt.bindString(5, callerClass);
                callStmt.bindString(6, callerMember);
                callStmt.bindString(7, callee);
                callStmt.bindString(8, opcode);
                callStmt.bindLong(9, codeUnitOff);
                callStmt.executeInsert();
                String title = callerClass + "#"
                        + callerMember + " → " + callee;
                String detail = opcode + " @+"
                        + codeUnitOff + " · " + dexName;
                entryStmt.bindString(1, id.pkg);
                entryStmt.bindString(2, id.apkHash);
                entryStmt.bindString(3, apkPath);
                entryStmt.bindString(4, title);
                entryStmt.bindString(5, detail);
                entryStmt.bindString(6, dexName);
                entryStmt.bindString(7, callerClass);
                entryStmt.bindString(8, callerMember);
                entryStmt.bindString(9, callee);
                long rowId = entryStmt.executeInsert();
                if (ftsStmt != null && rowId > 0) {
                    ftsStmt.bindLong(1, rowId);
                    ftsStmt.bindString(2, title);
                    ftsStmt.bindString(3, detail);
                    ftsStmt.bindString(4, callerClass);
                    ftsStmt.bindString(5, callerMember);
                    ftsStmt.executeInsert();
                }
                count++;
            } catch (Throwable ignored) {
            }
        }

        void commit() {
            try {
                touchApp(db, id, "saved index");
                db.setTransactionSuccessful();
            } catch (Throwable ignored) {
            } finally {
                db.endTransaction();
                db.close();
            }
        }
    }

    /** Saved invoke sites for one caller method:
     *  rows of {callee, opcode, codeUnitOff}, or null
     *  when the index has none (caller falls back to
     *  reading the dex). */
    static List<String[]> callsFor(Context ctx,
                                   Identity id,
                                   String callerClass,
                                   String callerMember) {
        if (id == null) return null;
        SQLiteDatabase db = open(ctx);
        try {
            if (isStale(db, id)) return null;
            List<String[]> out = new ArrayList<>();
            try (Cursor c = db.rawQuery(
                    "SELECT callee, opcode,"
                            + " code_unit_off FROM calls"
                            + " WHERE pkg=? AND apk_hash=?"
                            + " AND caller_class=?"
                            + " AND caller_member=?"
                            + " ORDER BY code_unit_off",
                    new String[]{id.pkg, id.apkHash,
                            callerClass, callerMember})) {
                while (c.moveToNext()) {
                    out.add(new String[]{c.getString(0),
                            c.getString(1),
                            String.valueOf(c.getInt(2))});
                }
            }
            return out.isEmpty() ? null : out;
        } catch (Throwable t) {
            return null;
        } finally {
            db.close();
        }
    }

    // ---------- FTS search ----------

    /** Full-text search over the saved index. Plain
     *  words become prefix terms; returns null when
     *  no saved index exists for this hash. */
    static List<DecompilerSearch344.Entry> search(
            Context ctx, Identity id, String query,
            int limit) {
        if (id == null || query == null
                || query.trim().isEmpty()) {
            return null;
        }
        SQLiteDatabase db = open(ctx);
        try {
            if (count(db, "entries", id) == 0) return null;
            List<DecompilerSearch344.Entry> out =
                    new ArrayList<>();
            String match = ftsQuery(query);
            if (ftsOk && match != null) {
                try (Cursor c = db.rawQuery(
                        "SELECT " + prefixedCols("e")
                                + " FROM entries_fts f"
                                + " JOIN entries e"
                                + " ON e.id=f.rowid"
                                + " WHERE f.entries_fts"
                                + " MATCH ? AND e.pkg=?"
                                + " AND e.apk_hash=?"
                                + " LIMIT " + limit,
                        new String[]{match, id.pkg,
                                id.apkHash})) {
                    while (c.moveToNext()) {
                        out.add(readEntry(c));
                    }
                }
                if (!out.isEmpty()) return out;
                // FTS found nothing: fall through to
                // substring LIKE (exact dotted names).
            }
            String like = "%" + query.trim()
                    .replace("%", "").replace("_", "")
                    + "%";
            try (Cursor c = db.rawQuery(
                    "SELECT " + ENTRY_COLS
                            + " FROM entries WHERE pkg=?"
                            + " AND apk_hash=? AND (title"
                            + " LIKE ? OR detail LIKE ?"
                            + " OR class_name LIKE ?"
                            + " OR member LIKE ?)"
                            + " LIMIT " + limit,
                    new String[]{id.pkg, id.apkHash, like,
                            like, like, like})) {
                while (c.moveToNext()) {
                    out.add(readEntry(c));
                }
            }
            return out;
        } catch (Throwable t) {
            return null;
        } finally {
            db.close();
        }
    }

    private static String prefixedCols(String alias) {
        StringBuilder sb = new StringBuilder();
        for (String col : ENTRY_COLS.split(",")) {
            if (sb.length() > 0) sb.append(',');
            sb.append(alias).append('.').append(col);
        }
        return sb.toString();
    }

    private static String ftsQuery(String query) {
        // Split on punctuation too: FTS tokenizes
        // com.example.Foo as com/example/Foo, so a
        // dotted name must become ANDed prefix terms.
        StringBuilder sb = new StringBuilder();
        for (String token : query.trim()
                .split("[^A-Za-z0-9_$]+")) {
            if (token.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append('"').append(token).append("\"*");
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    // ---------- call-tree snapshot ----------

    static void saveSnapshot(Context ctx, Identity id,
                             DebuggerTree347.Snapshot snap) {
        SQLiteDatabase db = open(ctx);
        try {
            db.beginTransaction();
            String[] args = {id.pkg, id.apkHash};
            db.delete("tree_dexes",
                    "pkg=? AND apk_hash=?", args);
            db.delete("tree_classes",
                    "pkg=? AND apk_hash=?", args);
            db.delete("tree_methods",
                    "pkg=? AND apk_hash=?", args);
            SQLiteStatement dexStmt = db.compileStatement(
                    "INSERT INTO tree_dexes VALUES"
                            + "(?,?,?,?,?,?)");
            for (int i = 0; i < snap.dexes.size(); i++) {
                DebuggerTree347.DexRef ref =
                        snap.dexes.get(i);
                dexStmt.bindString(1, id.pkg);
                dexStmt.bindString(2, id.apkHash);
                dexStmt.bindLong(3, i);
                dexStmt.bindString(4, ref.apkPath);
                dexStmt.bindString(5, ref.entry);
                dexStmt.bindLong(6, ref.base ? 1 : 0);
                dexStmt.executeInsert();
            }
            SQLiteStatement clsStmt = db.compileStatement(
                    "INSERT INTO tree_classes VALUES"
                            + "(?,?,?,?,?)");
            SQLiteStatement mStmt = db.compileStatement(
                    "INSERT INTO tree_methods VALUES"
                            + "(?,?,?,?,?,?,?,?,?)");
            for (List<DebuggerTree347.ClassData> classes
                    : snap.packages.values()) {
                for (DebuggerTree347.ClassData cd
                        : classes) {
                    clsStmt.bindString(1, id.pkg);
                    clsStmt.bindString(2, id.apkHash);
                    clsStmt.bindString(3, cd.desc);
                    clsStmt.bindString(4, cd.pkg);
                    clsStmt.bindLong(5, cd.dexIdx);
                    clsStmt.executeInsert();
                    for (DebuggerTree347.MethodData md
                            : cd.methods) {
                        mStmt.bindString(1, id.pkg);
                        mStmt.bindString(2, id.apkHash);
                        mStmt.bindString(3, md.classDesc);
                        mStmt.bindString(4, md.name);
                        mStmt.bindString(5, md.proto);
                        mStmt.bindLong(6, md.access);
                        mStmt.bindLong(7, md.codeOff);
                        mStmt.bindLong(8, md.callCount);
                        mStmt.bindLong(9, md.dexIdx);
                        mStmt.executeInsert();
                    }
                }
            }
            touchApp(db, id, "saved index");
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
        } finally {
            db.endTransaction();
            db.close();
        }
    }

    static DebuggerTree347.Snapshot loadSnapshot(
            Context ctx, Identity id) {
        SQLiteDatabase db = open(ctx);
        try {
            if (isStale(db, id)) return null;
            DebuggerTree347.Snapshot snap =
                    new DebuggerTree347.Snapshot();
            try (Cursor c = db.rawQuery(
                    "SELECT apk_path, entry, base FROM"
                            + " tree_dexes WHERE pkg=?"
                            + " AND apk_hash=?"
                            + " ORDER BY dex_idx",
                    new String[]{id.pkg, id.apkHash})) {
                while (c.moveToNext()) {
                    DebuggerTree347.DexRef ref =
                            new DebuggerTree347.DexRef();
                    ref.apkPath = c.getString(0);
                    ref.entry = c.getString(1);
                    ref.base = c.getInt(2) != 0;
                    snap.dexes.add(ref);
                }
            }
            if (snap.dexes.isEmpty()) return null;
            Map<String, DebuggerTree347.ClassData> byKey =
                    new HashMap<>();
            try (Cursor c = db.rawQuery(
                    "SELECT desc, pkg_name, dex_idx FROM"
                            + " tree_classes WHERE pkg=?"
                            + " AND apk_hash=? ORDER BY desc",
                    new String[]{id.pkg, id.apkHash})) {
                while (c.moveToNext()) {
                    DebuggerTree347.ClassData cd =
                            new DebuggerTree347.ClassData();
                    cd.desc = c.getString(0);
                    cd.pkg = c.getString(1);
                    cd.dexIdx = c.getInt(2);
                    byKey.put(cd.desc + "@" + cd.dexIdx,
                            cd);
                    snap.classByDesc.putIfAbsent(
                            cd.desc, cd);
                    List<DebuggerTree347.ClassData> inPkg =
                            snap.packages.get(cd.pkg);
                    if (inPkg == null) {
                        inPkg = new ArrayList<>();
                        snap.packages.put(cd.pkg, inPkg);
                    }
                    inPkg.add(cd);
                    snap.classCount++;
                }
            }
            if (snap.classCount == 0) return null;
            try (Cursor c = db.rawQuery(
                    "SELECT class_desc, name, proto,"
                            + " access, code_off,"
                            + " call_count, dex_idx FROM"
                            + " tree_methods WHERE pkg=?"
                            + " AND apk_hash=?",
                    new String[]{id.pkg, id.apkHash})) {
                while (c.moveToNext()) {
                    DebuggerTree347.MethodData md =
                            new DebuggerTree347.MethodData();
                    md.classDesc = c.getString(0);
                    md.name = c.getString(1);
                    md.proto = c.getString(2);
                    md.access = c.getInt(3);
                    md.codeOff = c.getInt(4);
                    md.callCount = c.getInt(5);
                    md.dexIdx = c.getInt(6);
                    DebuggerTree347.ClassData cd = byKey
                            .get(md.classDesc + "@"
                                    + md.dexIdx);
                    if (cd == null) {
                        cd = snap.classByDesc
                                .get(md.classDesc);
                    }
                    if (cd != null) cd.methods.add(md);
                    snap.methodByKey.putIfAbsent(
                            md.key(), md);
                    snap.methodCount++;
                }
            }
            for (List<DebuggerTree347.ClassData> classes
                    : snap.packages.values()) {
                classes.sort((a, b) ->
                        a.desc.compareTo(b.desc));
                for (DebuggerTree347.ClassData cd
                        : classes) {
                    cd.methods.sort((a, b) ->
                            (a.name + a.proto).compareTo(
                                    b.name + b.proto));
                }
            }
            snap.note = snap.classCount + " classes · "
                    + snap.methodCount + " methods · "
                    + snap.dexes.size() + " dex · "
                    + snap.packages.size()
                    + " packages (saved index — "
                    + "no reindex)";
            return snap;
        } catch (Throwable t) {
            return null;
        } finally {
            db.close();
        }
    }

    // ---------- status / delete / invalidate ----------

    static String status(Context ctx, String pkg) {
        SQLiteDatabase db = open(ctx);
        try {
            try (Cursor c = db.rawQuery(
                    "SELECT version_name, version_code,"
                            + " indexed_at, entry_count,"
                            + " call_count, stale FROM apps"
                            + " WHERE pkg=? ORDER BY"
                            + " indexed_at DESC LIMIT 1",
                    new String[]{pkg})) {
                if (!c.moveToFirst()) {
                    return "no saved index yet";
                }
                String when = new SimpleDateFormat(
                        "yyyy-MM-dd HH:mm", Locale.US)
                        .format(new Date(c.getLong(2)));
                long kb = dbFile(ctx).length() / 1024;
                return "saved index: " + c.getLong(3)
                        + " entries, " + c.getLong(4)
                        + " calls · v" + c.getString(0)
                        + " (" + c.getLong(1) + ") · "
                        + when + " · index db " + kb
                        + " KB"
                        + (c.getInt(5) != 0
                        ? " · STALE (edit/update — "
                        + "reindex on open)" : "");
            }
        } catch (Throwable t) {
            return "index status unavailable: " + t;
        } finally {
            db.close();
        }
    }

    static void deleteIndex(Context ctx, String pkg) {
        SQLiteDatabase db = open(ctx);
        try {
            db.beginTransaction();
            String[] args = {pkg};
            db.execSQL("DELETE FROM entries_fts WHERE"
                    + " rowid IN (SELECT id FROM entries"
                    + " WHERE pkg=?)", args);
            for (String table : new String[]{"entries",
                    "calls", "tree_dexes", "tree_classes",
                    "tree_methods", "apk_files", "apps"}) {
                db.delete(table, "pkg=?", args);
            }
            db.setTransactionSuccessful();
        } catch (Throwable ignored) {
        } finally {
            db.endTransaction();
            db.close();
        }
        synchronized (TreeIndex367.class) {
            ID_CACHE.keySet().removeIf(
                    k -> k.startsWith(pkg + "|"));
        }
    }

    /** An edit was staged against this app: the saved
     *  index no longer matches what will be repacked,
     *  so the next open reindexes once. */
    static void invalidate(Context ctx, String pkg,
                           String reason) {
        SQLiteDatabase db = open(ctx);
        try {
            ContentValues v = new ContentValues();
            v.put("stale", 1);
            v.put("note", reason);
            db.update("apps", v, "pkg=?",
                    new String[]{pkg});
        } catch (Throwable ignored) {
        } finally {
            db.close();
        }
    }
}
