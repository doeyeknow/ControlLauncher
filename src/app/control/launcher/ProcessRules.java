/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import com.google.zxing.pdf417.PDF417Common;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.apache.commons.io.FileUtils;
import org.bouncycastle.asn1.eac.EACTags;
import org.bouncycastle.i18n.ErrorBundle;

public final class ProcessRules {
    public static final Set<String> REFUSE_ALL = new HashSet(Arrays.asList(ProtectedOverride.OWN_PACKAGE, "android", "com.android.systemui", "com.android.settings", "com.android.shell", "com.android.phone", "com.android.server.telecom", "com.android.packageinstaller", "com.google.android.packageinstaller", "com.android.permissioncontroller", "com.google.android.permissioncontroller"));
    public static final Set<String> REFUSE_DESTRUCTIVE = new HashSet(Arrays.asList("com.google.android.gms", "com.google.android.gsf", "com.android.vending", "com.google.android.packageinstaller", "com.android.providers.settings", "com.android.providers.telephony", "com.android.providers.media", "com.android.providers.downloads", "com.android.bluetooth", "com.android.nfc", "com.android.networkstack", "com.android.networkstack.tethering", "com.google.android.networkstack", "com.android.wifi.resources", "com.google.android.wifi.resources", "com.android.ons", "com.android.stk", "com.google.android.euicc", "com.android.providers.blockednumber", "com.android.providers.userdictionary"));
    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$");
    private static final Pattern APP_USER_PATTERN = Pattern.compile("^u\\d+_[ai]\\d+$");

    public enum Group {
        CONTROLLABLE,
        SYSTEM
    }

    public static final class Row {
        public final double cpuPercent;
        public final double memPercent;
        public final String name;
        public final String packageName;
        public final int pid;
        public final int ppid;
        public final String refuseReason;
        public final long rssKb;
        public final String state;
        public final boolean systemUser;
        public final String user;
        public final long vszKb;
        public final boolean warning;

        Row(String str, int i, int i2, long j, long j2, double d, double d2, String str2, String str3, String str4, boolean z, String str5) {
            this.user = str;
            this.pid = i;
            this.ppid = i2;
            this.vszKb = j;
            this.rssKb = j2;
            this.cpuPercent = d;
            this.memPercent = d2;
            this.state = str2;
            this.name = str3;
            this.packageName = str4;
            this.systemUser = z;
            this.refuseReason = str5;
            this.warning = z || str5 != null;
        }
    }

    private ProcessRules() {
    }

    public static List<Row> parse(String str, Set<String> set) {
        String str2;
        ArrayList arrayList = new ArrayList();
        if (str == null) {
            return arrayList;
        }
        if (!str.contains("%CPU") || !str.contains("PID")) {
            for (String str3 : str.split("\\n")) {
                String strTrim = str3.trim();
                if (!strTrim.isEmpty()) {
                    String[] strArrSplit = strTrim.split("\\s+", 9);
                    if (strArrSplit.length >= 9 && !"USER".equals(strArrSplit[0])) {
                        try {
                            int i = Integer.parseInt(strArrSplit[1]);
                            int i2 = Integer.parseInt(strArrSplit[2]);
                            long j = Long.parseLong(strArrSplit[3]);
                            long j2 = Long.parseLong(strArrSplit[4]);
                            String str4 = strArrSplit[0];
                            String str5 = strArrSplit[7];
                            String strTrim2 = strArrSplit[8].trim();
                            if (!strTrim2.isEmpty()) {
                                String strPackageCandidate = packageCandidate(strTrim2);
                                if (strPackageCandidate != null && set != null && set.contains(strPackageCandidate)) {
                                    str2 = strPackageCandidate;
                                } else {
                                    str2 = null;
                                }
                                arrayList.add(new Row(str4, i, i2, j, j2, -1.0d, -1.0d, str5, strTrim2, str2, !APP_USER_PATTERN.matcher(str4).matches(), str2 == null ? null : refuseReason(str2)));
                            }
                        } catch (NumberFormatException e) {
                        }
                    }
                }
            }
            return arrayList;
        }
        return parseTop(str, set);
    }

    private static List<Row> parseTop(String str, Set<String> set) {
        String str2;
        ArrayList arrayList = new ArrayList();
        boolean z = false;
        for (String str3 : str.split("\\n")) {
            String strTrim = str3.trim();
            if (!strTrim.isEmpty()) {
                if (!z) {
                    if (strTrim.startsWith("PID") && strTrim.contains("%CPU")) {
                        z = true;
                    }
                } else {
                    String[] strArrSplit = strTrim.split("\\s+", 12);
                    if (strArrSplit.length >= 12) {
                        try {
                            int i = Integer.parseInt(strArrSplit[0]);
                            long sizeKb = parseSizeKb(strArrSplit[4]);
                            long sizeKb2 = parseSizeKb(strArrSplit[5]);
                            double d = Double.parseDouble(strArrSplit[8]);
                            double d2 = Double.parseDouble(strArrSplit[9]);
                            String str4 = strArrSplit[1];
                            String str5 = strArrSplit[7];
                            String str6 = strArrSplit[11].trim().split("\\s+", 2)[0];
                            if (!str6.isEmpty()) {
                                String strPackageCandidate = packageCandidate(str6);
                                if (strPackageCandidate != null && set != null && set.contains(strPackageCandidate)) {
                                    str2 = strPackageCandidate;
                                } else {
                                    str2 = null;
                                }
                                arrayList.add(new Row(str4, i, 0, sizeKb, sizeKb2, d, d2, str5, str6, str2, !APP_USER_PATTERN.matcher(str4).matches(), str2 == null ? null : refuseReason(str2)));
                            }
                        } catch (NumberFormatException e) {
                        }
                    }
                }
            }
        }
        return arrayList;
    }

    private static long parseSizeKb(String str) {
        double d;
        String upperCase = str.trim().toUpperCase(Locale.US);
        if (upperCase.endsWith("G")) {
            upperCase = upperCase.substring(0, upperCase.length() - 1);
            d = 1048576.0d;
        } else if (upperCase.endsWith("M")) {
            upperCase = upperCase.substring(0, upperCase.length() - 1);
            d = 1024.0d;
        } else if (!upperCase.endsWith("K")) {
            d = 1.0d;
        } else {
            upperCase = upperCase.substring(0, upperCase.length() - 1);
            d = 1.0d;
        }
        return Math.round(Double.parseDouble(upperCase) * d);
    }

    public static String packageCandidate(String str) {
        if (str == null) {
            return null;
        }
        int iIndexOf = str.indexOf(58);
        if (iIndexOf >= 0) {
            str = str.substring(0, iIndexOf);
        }
        if (!str.isEmpty() && PACKAGE_PATTERN.matcher(str).matches()) {
            return str;
        }
        return null;
    }

    public static String refuseReason(String str) {
        if (str == null) {
            return null;
        }
        if (REFUSE_ALL.contains(str)) {
            return "No bridge write may touch this package — it is on the bridge refuse-list.";
        }
        if (!REFUSE_DESTRUCTIVE.contains(str)) {
            return null;
        }
        return "Force-stop, disable, and clear-data are protected for this package by the bridge refuse-list.";
    }

    public static String statusLine(Row row) {
        StringBuilder sb = new StringBuilder();
        sb.append("PID ").append(row.pid).append(" · ").append(row.state);
        if (row.cpuPercent >= 0.0d) {
            sb.append(" · ").append(String.format(Locale.US, "%.1f%% CPU", Double.valueOf(row.cpuPercent)));
        }
        sb.append(" · ").append(humanKb(row.rssKb));
        if (row.systemUser) {
            sb.append(" · system process");
        }
        if (row.refuseReason != null) {
            sb.append(" · protected");
        }
        return sb.toString();
    }

    public static String detailText(Row row) {
        StringBuilder sb = new StringBuilder();
        sb.append("Process: ").append(row.name).append('\n');
        sb.append("PID: ").append(row.pid);
        if (row.ppid > 0) {
            sb.append(" · Parent PID: ").append(row.ppid);
        }
        sb.append('\n');
        if (row.cpuPercent >= 0.0d) {
            sb.append("CPU: ").append(String.format(Locale.US, "%.1f%%", Double.valueOf(row.cpuPercent))).append(" · Memory share: ").append(String.format(Locale.US, "%.1f%%", Double.valueOf(row.memPercent))).append('\n');
        }
        sb.append("User: ").append(row.user).append('\n');
        sb.append("State: ").append(stateWord(row.state)).append('\n');
        sb.append("Memory: ").append(humanKb(row.rssKb)).append(" resident · ").append(humanKb(row.vszKb)).append(" virtual\n");
        if (row.packageName != null) {
            sb.append("Package: ").append(row.packageName).append('\n');
        } else {
            sb.append("Package: no package mapping is known for this process — commands that need a package are not offered.\n");
        }
        if (row.refuseReason != null) {
            sb.append("Protected: ").append(row.refuseReason).append('\n');
        } else if (row.systemUser) {
            sb.append("This is a system process, not an app process.\n");
        }
        return sb.toString().trim();
    }

    public static String stateWord(String str) {
        if (str == null || str.isEmpty()) {
            return "unknown";
        }
        switch (str.charAt(0)) {
            case EACTags.APPLICATION_IMAGE /* 68 */:
                return "Waiting on disk";
            case 'I':
                return "Idle";
            case EACTags.HISTORICAL_BYTES /* 82 */:
                return "Running";
            case 'S':
                return "Sleeping";
            case 'T':
                return "Stopped";
            case WalkieLayout.DISPLAY_DP /* 88 */:
                return "Dead";
            case PDF417Common.MAX_ROWS_IN_BARCODE /* 90 */:
                return "Zombie";
            default:
                return "State " + str;
        }
    }

    public static String humanKb(long j) {
        if (j < FileUtils.ONE_KB) {
            return j + " KB";
        }
        return Math.round(j / 1024.0d) + " MB";
    }

    public static Group groupFor(Row row) {
        if (row != null && row.packageName != null && row.refuseReason == null && !row.systemUser) {
            return Group.CONTROLLABLE;
        }
        return Group.SYSTEM;
    }

    public static List<Row> inGroup(List<Row> list, Group group) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (Row row : list) {
            if (groupFor(row) == group) {
                arrayList.add(row);
            }
        }
        return arrayList;
    }

    public static int countGroup(List<Row> list, Group group) {
        return inGroup(list, group).size();
    }

    public static String listStatus(List<Row> list, Group group, int i) {
        int size = list == null ? 0 : list.size();
        int iCountGroup = countGroup(list, Group.CONTROLLABLE);
        int i2 = size - iCountGroup;
        StringBuilder sb = new StringBuilder();
        if (group == null) {
            sb.append(size).append(" processes — ").append(iCountGroup).append(" can be controlled · ").append(i2).append(" system");
            if (i < size) {
                sb.append(" — showing the first ").append(i);
            }
        } else if (group == Group.CONTROLLABLE) {
            sb.append(iCountGroup).append(" processes you can control · ").append(i2).append(" system (").append(size).append(" loaded)");
            if (i < iCountGroup) {
                sb.append(" — showing the first ").append(i).append(" of this group");
            }
        } else {
            sb.append(i2).append(" system processes · ").append(iCountGroup).append(" you can control (").append(size).append(" loaded)");
            if (i < i2) {
                sb.append(" — showing the first ").append(i).append(" of this group");
            }
        }
        return sb.toString();
    }

    public static String emptyGroupText(Group group) {
        if (group == Group.CONTROLLABLE) {
            return "No processes you can control in this load — Refresh to load a fresh list.";
        }
        return "No system processes in this load — Refresh to load a fresh list.";
    }

    public static final class MenuItem {
        public final String action;
        public final boolean enabled;
        public final String label;

        MenuItem(String str, boolean z, String str2) {
            this.label = str;
            this.enabled = z;
            this.action = str2;
        }
    }

    public static List<MenuItem> menuItems(Row row, Boolean bool) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new MenuItem("Details", true, ErrorBundle.DETAIL_ENTRY));
        if (row == null || row.packageName == null) {
            arrayList.add(new MenuItem("No package found for this process — nothing to disable", false, HardwarePower.PROFILE_NONE));
            return arrayList;
        }
        if (ProtectedOverride.isOwnPackage(row.packageName)) {
            arrayList.add(new MenuItem("Control itself can never be disabled", false, HardwarePower.PROFILE_NONE));
            return arrayList;
        }
        arrayList.add(new MenuItem("Kill", true, "kill"));
        arrayList.add(new MenuItem(ProtectedOverride.menuLabel(bool == null || bool.booleanValue(), ProtectedOverride.isProtected(row.packageName)), true, "toggle"));
        return arrayList;
    }
}
