/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.net.ssl.HttpsURLConnection;
import org.apache.commons.lang3.concurrent.AbstractCircuitBreaker;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ModuleStore {
    public static final String INDEX_URL = "https://raw.githubusercontent.com/doeyeknow/ControlLauncher/main/modules/index.json";
    private static final int MAX_BYTES = 262144;
    public static final String REPO_URL = "https://github.com/doeyeknow/ControlLauncher";

    private ModuleStore() {
    }

    public static final class Module {
        public final String description;
        public final String id;
        public final String name;
        public final String sha256;
        public final String status;
        public final String type;
        public final String url;
        public final String usage;
        public final String version;

        Module(String str, String str2, String str3, String str4, String str5, String str6) {
            this(str, str2, str3, str4, str5, str6, "", "", "data");
        }

        Module(String str, String str2, String str3, String str4, String str5, String str6, String str7, String str8) {
            this(str, str2, str3, str4, str5, str6, str7, str8, "data");
        }

        Module(String str, String str2, String str3, String str4, String str5, String str6, String str7, String str8, String str9) {
            this.id = str;
            this.name = str2;
            this.version = str3;
            this.description = str4;
            this.sha256 = str5;
            this.url = str6;
            this.usage = str7;
            this.status = str8;
            this.type = "code".equals(str9) ? "code" : "data";
        }

        public boolean isCode() {
            return "code".equals(this.type);
        }
    }

    public static String displayName(Module module) {
        String lowerCase = module.id == null ? "" : module.id.toLowerCase(Locale.US);
        if (lowerCase.contains("popup")) {
            return "Popup Apps";
        }
        if (lowerCase.contains("dock")) {
            return "Dock";
        }
        if (lowerCase.contains("widget")) {
            return "Home Widgets";
        }
        if (lowerCase.contains(KeyInvite.KIND_WALKIE) && lowerCase.contains(AnnotatedPrivateKey.LABEL)) {
            return "Walkie Labels";
        }
        if (lowerCase.contains("home-greeting")) {
            return "Home Greeting";
        }
        String strTrim = module.name != null ? module.name.trim() : "";
        if (!strTrim.isEmpty() && strTrim.split("\\s+").length <= 4) {
            return strTrim;
        }
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (String str : lowerCase.split("-")) {
            if (!str.isEmpty() && i < 3) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(Character.toUpperCase(str.charAt(0)));
                if (str.length() > 1) {
                    sb.append(str.substring(1));
                }
                i++;
            }
        }
        return sb.length() > 0 ? sb.toString() : "Module";
    }

    public static String cleanIssueTitle(String str) {
        String strReplaceAll = str != null ? str.trim().replaceAll("^\\[[^\\]]+\\]\\s*", "") : "";
        if (strReplaceAll.length() > 64) {
            strReplaceAll = strReplaceAll.substring(0, 64).trim() + "…";
        }
        return strReplaceAll.isEmpty() ? "Request" : strReplaceAll;
    }

    private static SharedPreferences enabledPrefs(Context context) {
        return context.getSharedPreferences("module_enabled", 0);
    }

    public static boolean isEnabled(Context context, String str) {
        return enabledPrefs(context).getBoolean(str, true);
    }

    public static void setEnabled(Context context, String str, boolean z) {
        enabledPrefs(context).edit().putBoolean(str, z).apply();
        try {
            File fileFileFor = fileFor(context, str);
            if (fileFileFor.isFile()) {
                JSONObject jSONObjectOptJSONObject = new JSONObject(new String(readFile(fileFileFor), StandardCharsets.UTF_8)).optJSONObject("effects");
                if (z) {
                    applyEffects(context, jSONObjectOptJSONObject);
                } else {
                    unapplyEffects(context, jSONObjectOptJSONObject);
                }
            }
        } catch (Exception e) {
        }
        ModuleDockService.reconcile(context);
    }

    private static void unapplyEffects(Context context, JSONObject jSONObject) {
        if (jSONObject == null) {
            return;
        }
        try {
            String strOptString = jSONObject.optString("browserHomepage", "");
            if (!strOptString.isEmpty() && strOptString.equals(Profile.browserHomepage(context))) {
                Profile.setBrowserHomepage(context, Profile.DEFAULT_HOMEPAGE);
            }
            JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("mutedApps");
            if (jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 0) {
                HashSet hashSet = new HashSet(Profile.mutedApps(context));
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    hashSet.remove(jSONArrayOptJSONArray.optString(i, ""));
                }
                Profile.setMutedApps(context, hashSet);
            }
            JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("channelLabels");
            if (jSONObjectOptJSONObject != null) {
                Iterator<String> itKeys = jSONObjectOptJSONObject.keys();
                while (itKeys.hasNext()) {
                    String next = itKeys.next();
                    try {
                        int i2 = Integer.parseInt(next);
                        if (i2 >= 1 && i2 <= 50) {
                            JSONObject jSONObjectSlot = Profile.slot(context, i2);
                            if (jSONObjectOptJSONObject.optString(next, "").equals(jSONObjectSlot.optString(AnnotatedPrivateKey.LABEL, ""))) {
                                jSONObjectSlot.put(AnnotatedPrivateKey.LABEL, "");
                                Profile.saveSlot(context, jSONObjectSlot);
                            }
                        }
                    } catch (Exception e) {
                    }
                }
            }
        } catch (Exception e2) {
        }
    }

    private static File dir(Context context) {
        File file = new File(context.getFilesDir(), "modules");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    private static File fileFor(Context context, String str) {
        return new File(dir(context), (str == null ? "" : str.replaceAll("[^A-Za-z0-9._-]", "_")) + ".json");
    }

    public static boolean isInstalled(Context context, String str) {
        return fileFor(context, str).isFile() || CodeModuleHost.isInstalled(context, str);
    }

    public static boolean updateAvailable(Context context, Module module) {
        try {
            if (module.isCode()) {
                if (!CodeModuleHost.isInstalled(context, module.id)) {
                    return false;
                }
                return !CodeModuleHost.installedVersion(context, module.id).equals(module.version);
            }
            File fileFileFor = fileFor(context, module.id);
            if (!fileFileFor.isFile()) {
                return false;
            }
            return !sha256Hex(readFile(fileFileFor)).equalsIgnoreCase(module.sha256);
        } catch (Exception e) {
            return false;
        }
    }

    public static String installedVersion(Context context, String str) {
        try {
            String strInstalledVersion = CodeModuleHost.installedVersion(context, str);
            if (!strInstalledVersion.isEmpty()) {
                return strInstalledVersion;
            }
            File fileFileFor = fileFor(context, str);
            if (!fileFileFor.isFile()) {
                return "";
            }
            return new JSONObject(new String(readFile(fileFileFor), StandardCharsets.UTF_8)).optString("version", "");
        } catch (Exception e) {
            return "";
        }
    }

    public static List<Module> fetchIndex() throws Exception {
        JSONArray jSONArrayOptJSONArray = new JSONObject(new String(fetchBytes(INDEX_URL), StandardCharsets.UTF_8)).optJSONArray("modules");
        ArrayList arrayList = new ArrayList();
        if (jSONArrayOptJSONArray == null) {
            return arrayList;
        }
        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null) {
                String strOptString = jSONObjectOptJSONObject.optString("id", "");
                String strOptString2 = jSONObjectOptJSONObject.optString("sha256", "");
                String strOptString3 = jSONObjectOptJSONObject.optString("url", "");
                if (!strOptString.isEmpty() && UpdateVerify.isValidSha256Hex(strOptString2) && strOptString3.startsWith("https://")) {
                    arrayList.add(new Module(strOptString, jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, strOptString), jSONObjectOptJSONObject.optString("version", ""), jSONObjectOptJSONObject.optString("description", ""), strOptString2, strOptString3, jSONObjectOptJSONObject.optString("usage", ""), jSONObjectOptJSONObject.optString("status", ""), jSONObjectOptJSONObject.optString(FinderChrome.SORT_TYPE, "data")));
                }
            }
        }
        return arrayList;
    }

    public static boolean hasEffectiveEffect(JSONObject jSONObject) {
        if (jSONObject == null) {
            return false;
        }
        Iterator<String> itKeys = jSONObject.keys();
        while (itKeys.hasNext()) {
            Object objOpt = jSONObject.opt(itKeys.next());
            if (Boolean.TRUE.equals(objOpt)) {
                return true;
            }
            if ((objOpt instanceof JSONArray) && ((JSONArray) objOpt).length() > 0) {
                return true;
            }
            if ((objOpt instanceof JSONObject) && ((JSONObject) objOpt).length() > 0) {
                return true;
            }
            if ((objOpt instanceof String) && !((String) objOpt).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static String install(Context context, Module module) {
        try {
            if (module.isCode()) {
                return installCode(context, module);
            }
            byte[] bArrFetchBytes = fetchBytes(module.url);
            if (!sha256Hex(bArrFetchBytes).equalsIgnoreCase(module.sha256)) {
                return "the module failed its checksum and was not kept";
            }
            JSONObject jSONObject = new JSONObject(new String(bArrFetchBytes, StandardCharsets.UTF_8));
            if (!module.id.equals(jSONObject.optString("id", ""))) {
                return "the module did not match the index";
            }
            if (!hasEffectiveEffect(jSONObject.optJSONObject("effects"))) {
                return "this module needs a Control update and was not installed";
            }
            FileOutputStream fileOutputStream = new FileOutputStream(fileFor(context, module.id));
            try {
                fileOutputStream.write(bArrFetchBytes);
                fileOutputStream.close();
                if (isEnabled(context, module.id)) {
                    applyEffects(context, jSONObject.optJSONObject("effects"));
                }
                ModuleDockService.reconcile(context);
                return "";
            } catch (Throwable th) {
                try {
                    fileOutputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
                throw th;
            }
        } catch (Exception e) {
            return "the module could not be downloaded";
        }
    }

    private static String installCode(Context context, Module module) {
        String str;
        try {
            byte[] bArrFetchBytes = fetchBytes(module.url);
            if (!sha256Hex(bArrFetchBytes).equalsIgnoreCase(module.sha256)) {
                return "the module failed its checksum and was not kept";
            }
            String str2 = new String(bArrFetchBytes, StandardCharsets.UTF_8);
            CodeModuleVerify.Manifest manifest = CodeModuleVerify.parse(str2);
            if (manifest != null && module.id.equals(manifest.id)) {
                if (module.url.endsWith("module.json")) {
                    str = module.url.substring(0, module.url.length() - "module.json".length()) + "classes.dex";
                } else {
                    str = module.url + ".dex";
                }
                return CodeModuleHost.installVerified(context, str2, fetchBytes(str, 4194304));
            }
            return "the module did not match the index";
        } catch (Exception e) {
            return "the module could not be downloaded";
        }
    }

    public static void remove(Context context, String str) {
        try {
            File fileFileFor = fileFor(context, str);
            if (fileFileFor.exists()) {
                fileFileFor.delete();
            }
        } catch (Exception e) {
        }
        enabledPrefs(context).edit().remove(str).apply();
        CodeModuleHost.remove(context, str);
        ModuleDockService.reconcile(context);
    }

    public static boolean dockEnabled(Context context) {
        return moduleFeature(context, "dock");
    }

    public static boolean widgetsEnabled(Context context) {
        return moduleFeature(context, "widgets");
    }

    private static boolean moduleFeature(Context context, String str) {
        File[] fileArrListFiles = dir(context).listFiles();
        if (fileArrListFiles == null) {
            return false;
        }
        for (File file : fileArrListFiles) {
            try {
                JSONObject jSONObject = new JSONObject(new String(readFile(file), StandardCharsets.UTF_8));
                if (isEnabled(context, jSONObject.optString("id", ""))) {
                    JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("effects");
                    if (jSONObjectOptJSONObject != null && jSONObjectOptJSONObject.optBoolean(str, false)) {
                        return true;
                    }
                    JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("features");
                    if (jSONArrayOptJSONArray != null) {
                        for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                            if (str.equals(jSONArrayOptJSONArray.optString(i, ""))) {
                                return true;
                            }
                            JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i);
                            if (jSONObjectOptJSONObject2 != null && str.equals(jSONObjectOptJSONObject2.optString(FinderChrome.SORT_TYPE, ""))) {
                                return true;
                            }
                        }
                    } else {
                        continue;
                    }
                }
            } catch (Exception e) {
            }
        }
        return false;
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    private static byte[] readFile(File file) throws Exception {
        try (BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(file));
             ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            byte[] bArr = new byte[8192];
            int i;
            while ((i = bufferedInputStream.read(bArr)) >= 0) {
                if (i > 0) {
                    byteArrayOutputStream.write(bArr, 0, i);
                }
            }
            return byteArrayOutputStream.toByteArray();
        }
    }

    private static void applyEffects(Context context, JSONObject jSONObject) {
        if (jSONObject == null) {
            return;
        }
        try {
            String strOptString = jSONObject.optString("browserHomepage", "");
            if (strOptString.startsWith("https://")) {
                Profile.setBrowserHomepage(context, strOptString);
            }
            JSONArray jSONArrayOptJSONArray = jSONObject.optJSONArray("mutedApps");
            if (jSONArrayOptJSONArray != null && jSONArrayOptJSONArray.length() > 0) {
                HashSet hashSet = new HashSet(Profile.mutedApps(context));
                for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                    String strOptString2 = jSONArrayOptJSONArray.optString(i, "");
                    if (!strOptString2.isEmpty()) {
                        hashSet.add(strOptString2);
                    }
                }
                Profile.setMutedApps(context, hashSet);
            }
            JSONObject jSONObjectOptJSONObject = jSONObject.optJSONObject("channelLabels");
            if (jSONObjectOptJSONObject != null) {
                Iterator<String> itKeys = jSONObjectOptJSONObject.keys();
                while (itKeys.hasNext()) {
                    String next = itKeys.next();
                    try {
                        int i2 = Integer.parseInt(next);
                        if (i2 >= 1 && i2 <= 50) {
                            JSONObject jSONObjectSlot = Profile.slot(context, i2);
                            jSONObjectSlot.put(AnnotatedPrivateKey.LABEL, jSONObjectOptJSONObject.optString(next, ""));
                            Profile.saveSlot(context, jSONObjectSlot);
                        }
                    } catch (Exception e) {
                    }
                }
            }
        } catch (Exception e2) {
        }
    }

    public static final class BuilderIssue {
        public final Set<String> labels;
        public final String moduleId;
        public final int number;
        public final boolean open;
        public final String title;

        BuilderIssue(int i, String str, String str2, boolean z, Set<String> set) {
            this.number = i;
            this.title = str;
            this.moduleId = str2;
            this.open = z;
            this.labels = set;
        }

        public boolean pending() {
            return (!this.open || this.labels.contains("module-approved") || this.labels.contains("module-denied") || this.labels.contains("module-needs-update")) ? false : true;
        }
    }

    public static List<BuilderIssue> fetchBuilderIssues() {
        ArrayList arrayList = new ArrayList();
        try {
            JSONArray jSONArray = new JSONArray(new String(fetchBytes("https://api.github.com/repos/doeyeknow/ControlLauncher/issues?state=all&per_page=100"), StandardCharsets.UTF_8));
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null && !jSONObjectOptJSONObject.has("pull_request")) {
                    String strOptString = jSONObjectOptJSONObject.optString("title", "");
                    HashSet hashSet = new HashSet();
                    JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray("labels");
                    if (jSONArrayOptJSONArray != null) {
                        for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                            JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i2);
                            if (jSONObjectOptJSONObject2 != null) {
                                hashSet.add(jSONObjectOptJSONObject2.optString(FinderChrome.SORT_NAME, ""));
                            }
                        }
                    }
                    if (hashSet.contains("module-request") || hashSet.contains("module-update") || strOptString.startsWith("[Control request]") || strOptString.startsWith("[Module update]")) {
                        arrayList.add(new BuilderIssue(jSONObjectOptJSONObject.optInt(SubscriptionService.EXTRA_NUMBER, 0), strOptString, moduleIdFromTitle(strOptString), AbstractCircuitBreaker.PROPERTY_NAME.equals(jSONObjectOptJSONObject.optString("state", "")), hashSet));
                    }
                }
            }
        } catch (Exception e) {
        }
        return arrayList;
    }

    public static String fetchBuilderResponse(int i) {
        try {
            JSONArray jSONArray = new JSONArray(new String(fetchBytes("https://api.github.com/repos/doeyeknow/ControlLauncher/issues/" + i + "/comments?per_page=20"), StandardCharsets.UTF_8));
            for (int length = jSONArray.length() - 1; length >= 0; length--) {
                JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(length);
                if (jSONObjectOptJSONObject != null) {
                    return jSONObjectOptJSONObject.optString(SceneStats.EL_BODY, "");
                }
            }
        } catch (Exception e) {
        }
        return "";
    }

    private static String moduleIdFromTitle(String str) {
        if (str.startsWith("[Module update] ")) {
            String strSubstring = str.substring("[Module update] ".length());
            int iIndexOf = strSubstring.indexOf(" —");
            if (iIndexOf > 0) {
                strSubstring = strSubstring.substring(0, iIndexOf);
            }
            return strSubstring.trim();
        }
        if (str.startsWith("[Control request] ")) {
            return slugify(str.substring("[Control request] ".length()));
        }
        return "";
    }

    private static String slugify(String str) {
        String strReplaceAll = str.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return strReplaceAll.length() > 48 ? strReplaceAll.substring(0, 48) : strReplaceAll;
    }

    private static byte[] fetchBytes(String str) throws Exception {
        return fetchBytes(str, 262144);
    }

    private static byte[] fetchBytes(String str, int i) throws Exception {
        HttpsURLConnection httpsURLConnection = (HttpsURLConnection) new URL(str).openConnection();
        httpsURLConnection.setConnectTimeout(15000);
        httpsURLConnection.setReadTimeout(20000);
        httpsURLConnection.setInstanceFollowRedirects(true);
        httpsURLConnection.setRequestProperty("User-Agent", "Control-Launcher");
        try {
            BufferedInputStream bufferedInputStream = new BufferedInputStream(httpsURLConnection.getInputStream());
            try {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                try {
                    byte[] bArr = new byte[8192];
                    while (true) {
                        int i2 = bufferedInputStream.read(bArr);
                        if (i2 >= 0) {
                            if (i2 > 0) {
                                byteArrayOutputStream.write(bArr, 0, i2);
                                if (byteArrayOutputStream.size() > i) {
                                    throw new Exception("too large");
                                }
                            }
                        } else {
                            byte[] byteArray = byteArrayOutputStream.toByteArray();
                            byteArrayOutputStream.close();
                            bufferedInputStream.close();
                            httpsURLConnection.disconnect();
                            return byteArray;
                        }
                    }
                } catch (Throwable th) {
                    try {
                        byteArrayOutputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                try {
                    bufferedInputStream.close();
                } catch (Throwable th4) {
                    th3.addSuppressed(th4);
                }
                throw th3;
            }
        } catch (Throwable th5) {
            httpsURLConnection.disconnect();
            throw th5;
        }
    }

    private static String sha256Hex(byte[] bArr) throws Exception {
        byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(bArr);
        StringBuilder sb = new StringBuilder();
        for (byte b : bArrDigest) {
            sb.append(String.format("%02x", Byte.valueOf(b)));
        }
        return sb.toString();
    }
}
