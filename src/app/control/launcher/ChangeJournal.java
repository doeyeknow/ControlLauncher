/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ChangeJournal {
    public static final String FILE_NAME = "change-journal.json";
    public static final int MAX_ENTRIES = 500;
    public static final String OP_DEVICE_CONFIG_PUT = "DEVICE_CONFIG_PUT";
    public static final String OP_LAUNCHER_SETTING = "SET_LAUNCHER_SETTING";
    public static final String OP_SETTING_PUT = "SETTING_PUT";
    private final File file;
    private final List<Entry> entries = new ArrayList();
    private long nextId = 1;

    public static final class Entry {
        public final boolean applied;
        public final String current;
        public final String detail;
        public final long id;
        public final String key;
        public final String namespace;
        public final String op;
        public final String pkg;
        public final String previous;
        public final boolean restorable;
        public final boolean restored;
        public final String target;
        public final long timeMs;
        public final String unrestorableReason;

        Entry(long j, long j2, String str, String str2, String str3, String str4, boolean z, String str5, boolean z2, boolean z3, String str6, String str7, String str8, String str9) {
            this.id = j;
            this.timeMs = j2;
            this.op = str;
            this.target = str2;
            this.previous = str3;
            this.current = str4;
            this.restorable = z;
            this.unrestorableReason = str5;
            this.restored = z2;
            this.applied = z3;
            this.pkg = str6;
            this.namespace = str7;
            this.key = str8;
            this.detail = str9;
        }

        Entry withApplied(boolean z) {
            return new Entry(this.id, this.timeMs, this.op, this.target, this.previous, this.current, this.restorable, this.unrestorableReason, this.restored, z, this.pkg, this.namespace, this.key, this.detail);
        }

        Entry withRestored(boolean z) {
            return new Entry(this.id, this.timeMs, this.op, this.target, this.previous, this.current, this.restorable, this.unrestorableReason, z, this.applied, this.pkg, this.namespace, this.key, this.detail);
        }
    }

    public ChangeJournal(File file) {
        this.file = file;
        load();
    }

    private void load() {
        this.entries.clear();
        String str = null;
        try {
            if (this.file != null && this.file.isFile()) {
                str = new String(Files.readAllBytes(this.file.toPath()), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
        }
        long j = 0;
        for (Entry entry : str == null ? new ArrayList<Entry>() : decode(str)) {
            if (entry.id > j) {
                j = entry.id;
            }
            if (entry.applied) {
                this.entries.add(entry);
            }
        }
        this.nextId = j + 1;
    }

    private void save() {
        if (this.file == null) {
            return;
        }
        try {
            Files.write(this.file.toPath(), encode(this.entries).getBytes(StandardCharsets.UTF_8), new OpenOption[0]);
        } catch (Exception e) {
        }
    }

    private void pruneLocked() {
        while (this.entries.size() > 500) {
            int i = 0;
            int i2 = 0;
            while (true) {
                if (i2 >= this.entries.size()) {
                    i2 = -1;
                    break;
                } else if (this.entries.get(i2).restored) {
                    break;
                } else {
                    i2++;
                }
            }
            if (i2 >= 0) {
                i = i2;
            }
            this.entries.remove(i);
        }
    }

    public synchronized Entry record(String str, String str2, String str3, String str4, boolean z, String str5, String str6, String str7, String str8, String str9) {
        Entry entry;
        long j = this.nextId;
        this.nextId = 1 + j;
        entry = new Entry(j, System.currentTimeMillis(), str, str2, str3, str4, z, str5, false, false, str6, str7, str8, str9);
        this.entries.add(entry);
        pruneLocked();
        save();
        return entry;
    }

    public synchronized void markApplied(long j) {
        replace(j, true, false);
    }

    public synchronized void drop(long j) {
        for (int i = 0; i < this.entries.size(); i++) {
            if (this.entries.get(i).id == j) {
                this.entries.remove(i);
                save();
                return;
            }
        }
    }

    public synchronized void markRestored(long j) {
        replace(j, false, true);
    }

    private void replace(long j, boolean z, boolean z2) {
        for (int i = 0; i < this.entries.size(); i++) {
            Entry entryWithRestored = this.entries.get(i);
            if (entryWithRestored.id == j) {
                if (z) {
                    entryWithRestored = entryWithRestored.withApplied(true);
                }
                if (z2) {
                    entryWithRestored = entryWithRestored.withRestored(true);
                }
                this.entries.set(i, entryWithRestored);
                save();
                return;
            }
        }
    }

    public synchronized void markRestoredFor(String str, String str2) {
        boolean z = false;
        for (int i = 0; i < this.entries.size(); i++) {
            Entry entry = this.entries.get(i);
            if (entry.applied && isFlagOp(entry.op) && equalsOrNull(entry.namespace, str) && equalsOrNull(entry.key, str2) && !entry.restored) {
                this.entries.set(i, entry.withRestored(true));
                z = true;
            }
        }
        if (z) {
            save();
        }
    }

    private static boolean equalsOrNull(String str, String str2) {
        if (str == null) {
            return str2 == null;
        }
        return str.equals(str2);
    }

    public synchronized List<Entry> newestFirst() {
        ArrayList arrayList;
        arrayList = new ArrayList();
        for (int size = this.entries.size() - 1; size >= 0; size--) {
            Entry entry = this.entries.get(size);
            if (entry.applied) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public synchronized List<Entry> restorePlan() {
        ArrayList arrayList;
        arrayList = new ArrayList();
        for (int size = this.entries.size() - 1; size >= 0; size--) {
            Entry entry = this.entries.get(size);
            if (entry.applied && entry.restorable && !entry.restored) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public synchronized List<Entry> flagRestorePlan() {
        ArrayList arrayList;
        arrayList = new ArrayList();
        for (Entry entry : restorePlan()) {
            if (isFlagOp(entry.op)) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public static boolean isFlagOp(String str) {
        return OP_DEVICE_CONFIG_PUT.equals(str) || OP_SETTING_PUT.equals(str) || OP_LAUNCHER_SETTING.equals(str);
    }

    public synchronized String recordedDefault(String str, String str2) {
        for (Entry entry : this.entries) {
            if (entry.applied && !entry.restored && isFlagOp(entry.op) && equalsOrNull(entry.namespace, str) && equalsOrNull(entry.key, str2)) {
                if (entry.restorable && entry.previous != null) {
                    return entry.previous;
                }
                return null;
            }
        }
        return null;
    }

    public synchronized List<Entry> entriesFor(String str, String str2) {
        ArrayList arrayList;
        arrayList = new ArrayList();
        for (Entry entry : this.entries) {
            if (entry.applied && isFlagOp(entry.op) && equalsOrNull(entry.namespace, str) && equalsOrNull(entry.key, str2)) {
                arrayList.add(entry);
            }
        }
        return arrayList;
    }

    public synchronized Entry byId(long j) {
        for (Entry entry : this.entries) {
            if (entry.id == j) {
                return entry;
            }
        }
        return null;
    }

    public synchronized int appliedCount() {
        int i;
        Iterator<Entry> it = this.entries.iterator();
        i = 0;
        while (it.hasNext()) {
            if (it.next().applied) {
                i++;
            }
        }
        return i;
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:89:0x0140  */
    /* JADX WARN: Failed to restore switch over string. Please report as a decompilation issue */
    public static String opLabel(String str) {
        byte b;
        if (str == null) {
            return "Change";
        }
        switch (str.hashCode()) {
            case -2016587526:
                if (!str.equals("CLEAR_APP_DATA")) {
                    b = -1;
                } else {
                    b = 21;
                }
                break;
            case -1980171689:
                if (!str.equals("WIFI_FORGET")) {
                    b = -1;
                } else {
                    b = 22;
                }
                break;
            case -1644355289:
                if (!str.equals("WM_SET_SIZE")) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case -1346138840:
                if (!str.equals("UNINSTALL_USER")) {
                    b = -1;
                } else {
                    b = 1;
                }
                break;
            case -1238832290:
                if (!str.equals("SUSPEND_APP")) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case -1206692568:
                if (!str.equals("REVOKE_PERMISSION")) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case -1203291154:
                if (!str.equals("TRIM_CACHES")) {
                    b = -1;
                } else {
                    b = 24;
                }
                break;
            case -786297106:
                if (!str.equals(OP_LAUNCHER_SETTING)) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case -709637575:
                if (!str.equals("BATTERY_UNPLUG")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case -537133573:
                if (!str.equals(OP_DEVICE_CONFIG_PUT)) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case -378733227:
                if (!str.equals("BATTERY_SET_LEVEL")) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case -223906202:
                if (!str.equals(ProtectedOverride.OVERRIDE_OP)) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case -141353093:
                if (!str.equals("NIGHT_SET")) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case -122035216:
                if (!str.equals("USER_CREATE")) {
                    b = -1;
                } else {
                    b = 25;
                }
                break;
            case 2104566:
                if (!str.equals("DOZE")) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case 2795832:
                if (!str.equals("INSTALL_APK")) {
                    b = -1;
                } else {
                    b = 26;
                }
                break;
            case 295648120:
                if (!str.equals("USER_REMOVE")) {
                    b = -1;
                } else {
                    b = 23;
                }
                break;
            case 381733808:
                if (!str.equals("SET_PRIVATE_DNS")) {
                    b = -1;
                } else {
                    b = 18;
                }
                break;
            case 400469879:
                if (!str.equals("WM_SET_OVERSCAN")) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case 573638898:
                if (!str.equals("GRANT_PERMISSION")) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 855801314:
                if (!str.equals("WM_SET_DENSITY")) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 1024794512:
                if (!str.equals("STANDBY_SET")) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 1070233381:
                if (!str.equals("UNSUSPEND_APP")) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            case 1366717000:
                if (!str.equals("SET_DEVICE_IDLE_WHITELIST")) {
                    b = -1;
                } else {
                    b = 20;
                }
                break;
            case 1426879356:
                if (!str.equals("SET_APP_OP")) {
                    b = -1;
                } else {
                    b = 17;
                }
                break;
            case 1761984030:
                if (!str.equals("SET_BACKGROUND_DATA")) {
                    b = -1;
                } else {
                    b = 19;
                }
                break;
            case 2032035936:
                if (!str.equals(OP_SETTING_PUT)) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                return "App enabled / disabled";
            case 1:
                return "App removed for user 0";
            case 2:
                return "App suspended";
            case 3:
                return "App unsuspended";
            case 4:
                return "Setting changed";
            case 5:
                return "Setting changed";
            case 6:
                return "Flag changed";
            case 7:
                return "Display size";
            case 8:
                return "Display density";
            case 9:
                return "Overscan";
            case 10:
                return "Night mode";
            case 11:
                return "Battery level simulated";
            case 12:
                return "Battery unplug simulated";
            case 13:
                return "Standby bucket";
            case 14:
                return "Doze state forced";
            case 15:
                return "Permission granted";
            case 16:
                return "Permission revoked";
            case 17:
                return "AppOp changed";
            case 18:
                return "Private DNS";
            case 19:
                return "Background data policy";
            case 20:
                return "Doze exemption";
            case 21:
                return "App data cleared";
            case 22:
                return "Wi-Fi network forgotten";
            case 23:
                return "User removed";
            case 24:
                return "Caches trimmed";
            case 25:
                return "User created";
            case 26:
                return "APK installed";
            default:
                return str;
        }
    }

    public static String formatValue(Entry entry, String str) {
        BridgeOps.SettingDef settingDefFindSetting;
        if (str == null) {
            return "unknown";
        }
        if (ProtectedOverride.OVERRIDE_OP.equals(entry.op)) {
            return "true".equals(str) ? "enabled" : "disabled";
        }
        if ("NIGHT_SET".equals(entry.op)) {
            return BridgeOps.nightModeDisplay(str);
        }
        if ((OP_SETTING_PUT.equals(entry.op) || OP_LAUNCHER_SETTING.equals(entry.op)) && entry.namespace != null && entry.key != null && (settingDefFindSetting = BridgeOps.findSetting(entry.namespace, entry.key)) != null) {
            return BridgeOps.settingDisplay(settingDefFindSetting, str);
        }
        if ("SET_PRIVATE_DNS".equals(entry.op)) {
            int iIndexOf = str.indexOf(124);
            String strSubstring = iIndexOf < 0 ? str : str.substring(0, iIndexOf);
            String strSubstring2 = iIndexOf < 0 ? "" : str.substring(iIndexOf + 1);
            if ("hostname".equals(strSubstring) && !strSubstring2.isEmpty()) {
                return "hostname (" + strSubstring2 + ")";
            }
            if ("opportunistic".equals(strSubstring)) {
                return "Automatic";
            }
            return "off".equals(strSubstring) ? "Off" : str;
        }
        if (OP_DEVICE_CONFIG_PUT.equals(entry.op) && str.isEmpty()) {
            return "(cleared)";
        }
        return str;
    }

    public static String describe(Entry entry) {
        StringBuilder sb = new StringBuilder();
        sb.append(opLabel(entry.op)).append(" — ").append(entry.target).append('\n');
        sb.append("Was: ").append(formatValue(entry, entry.previous)).append(" → Now: ").append(formatValue(entry, entry.current));
        sb.append(StringUtils.LF).append(formatTime(entry.timeMs));
        if (entry.restored) {
            sb.append(" · Restored");
        } else if (!entry.restorable) {
            sb.append(" · Cannot be undone");
            if (entry.unrestorableReason != null) {
                sb.append(": ").append(entry.unrestorableReason);
            }
        }
        return sb.toString();
    }

    public static String formatTime(long j) {
        try {
            return new SimpleDateFormat("MMM d, h:mm a", Locale.US).format(new Date(j));
        } catch (Exception e) {
            return "";
        }
    }

    static String encode(List<Entry> list) {
        JSONArray jSONArray = new JSONArray();
        for (Entry entry : list) {
            try {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("id", entry.id);
                jSONObject.put("time", entry.timeMs);
                String str = "";
                jSONObject.put("op", entry.op == null ? "" : entry.op);
                if (entry.target != null) {
                    str = entry.target;
                }
                jSONObject.put("target", str);
                putNullable(jSONObject, "previous", entry.previous);
                putNullable(jSONObject, "current", entry.current);
                jSONObject.put("restorable", entry.restorable);
                putNullable(jSONObject, "reason", entry.unrestorableReason);
                jSONObject.put("restored", entry.restored);
                jSONObject.put("applied", entry.applied);
                putNullable(jSONObject, "pkg", entry.pkg);
                putNullable(jSONObject, "namespace", entry.namespace);
                putNullable(jSONObject, "key", entry.key);
                putNullable(jSONObject, "detail", entry.detail);
                jSONArray.put(jSONObject);
            } catch (Exception e) {
            }
        }
        return jSONArray.toString();
    }

    private static void putNullable(JSONObject jSONObject, String str, String str2) throws Exception {
        if (str2 != null) {
            jSONObject.put(str, str2);
        } else {
            jSONObject.put(str, JSONObject.NULL);
        }
    }

    static List<Entry> decode(String str) {
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        try {
            JSONArray jSONArray = new JSONArray(str);
            boolean z = false;
            int i = 0;
            while (i < jSONArray.length()) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    arrayList.add(new Entry(jSONObjectOptJSONObject.optLong("id", 0L), jSONObjectOptJSONObject.optLong("time", 0L), jSONObjectOptJSONObject.optString("op", ""), jSONObjectOptJSONObject.optString("target", ""), optNullable(jSONObjectOptJSONObject, "previous"), optNullable(jSONObjectOptJSONObject, "current"), jSONObjectOptJSONObject.optBoolean("restorable", z), optNullable(jSONObjectOptJSONObject, "reason"), jSONObjectOptJSONObject.optBoolean("restored", z), jSONObjectOptJSONObject.optBoolean("applied", true), optNullable(jSONObjectOptJSONObject, "pkg"), optNullable(jSONObjectOptJSONObject, "namespace"), optNullable(jSONObjectOptJSONObject, "key"), optNullable(jSONObjectOptJSONObject, "detail")));
                }
                i++;
                z = false;
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    private static String optNullable(JSONObject jSONObject, String str) {
        if (jSONObject.isNull(str)) {
            return null;
        }
        return jSONObject.optString(str, null);
    }
}
