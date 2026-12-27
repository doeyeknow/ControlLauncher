/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONObject;

public final class DictStore {
    private static final long CHECK_INTERVAL_MS = 3600000;
    private static final int DICT_MAX_BYTES = 16777216;
    private static final String DICT_URL = "https://raw.githubusercontent.com/doeyeknow/ControlDictionary/main/dictionary.txt";
    private static final int DOWNLOAD_CONNECT_MS = 30000;
    private static final int DOWNLOAD_READ_MS = 60000;
    private static final String FILE_BASE = "dict-base.blob";
    private static final String FILE_LEARNED = "dict-learned.txt";
    private static final String FILE_SUBMITTED = "dict-submitted.txt";
    private static final String FILE_TAUGHT = "dict-taught.txt";
    private static final int MANIFEST_CONNECT_MS = 15000;
    private static final int MANIFEST_MAX_BYTES = 65536;
    private static final int MANIFEST_READ_MS = 20000;
    private static final int MAX_REDIRECTS = 5;
    private static final int SMALL_FILE_MAX_BYTES = 2097152;
    private static final String VERSION_URL = "https://raw.githubusercontent.com/doeyeknow/ControlDictionary/main/version.json";
    private static volatile Context appContext;
    private static volatile boolean building;
    private static volatile ExecutorService executor;
    private static volatile boolean fetching;
    private static volatile boolean hasFull;
    private static volatile boolean loaded;
    private static volatile boolean submitting;
    private static final Object LOCK = new Object();
    private static final TaughtStore taughtStore = new TaughtStore();
    private static final Set<String> submitted = new HashSet();

    private DictStore() {
    }

    public static void init(Context context) {
        if (context == null) {
            return;
        }
        synchronized (LOCK) {
            if (appContext != null) {
                return;
            }
            appContext = context.getApplicationContext();
            executor().execute(new Runnable() { // from class: app.control.launcher.DictStore$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    DictStore.loadLocal();
                }
            });
        }
    }

    private static ExecutorService executor() {
        ExecutorService executorServiceNewSingleThreadExecutor = executor;
        if (executorServiceNewSingleThreadExecutor == null) {
            synchronized (LOCK) {
                executorServiceNewSingleThreadExecutor = executor;
                if (executorServiceNewSingleThreadExecutor == null) {
                    executorServiceNewSingleThreadExecutor = Executors.newSingleThreadExecutor();
                    executor = executorServiceNewSingleThreadExecutor;
                }
            }
        }
        return executorServiceNewSingleThreadExecutor;
    }

    private static boolean initialized() {
        return appContext != null;
    }

    public static void onAppLaunch(Context context) {
        init(context);
        if (initialized()) {
            executor().execute(new Runnable() { // from class: app.control.launcher.DictStore$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    DictStore.lambda$onAppLaunch$0();
                }
            });
        }
    }

    static /* synthetic */ void lambda$onAppLaunch$0() {
        try {
            boolean z = System.currentTimeMillis() - Prefs.get(appContext).getLong(Prefs.KEY_DICT_LAST_CHECK, 0L) > 3600000;
            if (!PowerSaver.isActive(appContext) && (z || !hasFull)) {
                checkForUpdate();
            }
        } catch (Exception e) {
        }
        if (!PowerSaver.isActive(appContext)) {
            maybeSubmitProposals();
        }
    }

    public static void checkNow(final Runnable runnable) {
        if (!initialized()) {
            postMain(runnable);
        } else {
            executor().execute(new Runnable() { // from class: app.control.launcher.DictStore$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    DictStore.lambda$checkNow$1(runnable);
                }
            });
        }
    }

    static /* synthetic */ void lambda$checkNow$1(Runnable runnable) {
        checkForUpdate();
        postMain(runnable);
    }

    private static void postMain(Runnable runnable) {
        if (runnable == null) {
            return;
        }
        try {
            new Handler(Looper.getMainLooper()).post(runnable);
        } catch (Exception e) {
            try {
                runnable.run();
            } catch (Exception e2) {
            }
        }
    }

    public static String statusLine() {
        String str;
        try {
            if (!initialized()) {
                return "Using the built-in list";
            }
            if (building) {
                return "Building…";
            }
            SharedPreferences sharedPreferences = Prefs.get(appContext);
            String string = sharedPreferences.getString(Prefs.KEY_DICT_LAST_ERROR, null);
            int i = sharedPreferences.getInt(Prefs.KEY_DICT_SUBMITTED_COUNT, 0);
            if (i > 0) {
                str = " · " + group(i) + " proposed";
            } else {
                str = "";
            }
            if (hasFull) {
                long j = sharedPreferences.getLong(Prefs.KEY_DICT_VERSION, 0L);
                long j2 = sharedPreferences.getLong(Prefs.KEY_DICT_COUNT, 0L);
                int iLearnedCount = WordDict.activeTable().learnedCount();
                String str2 = "Ready — v" + j + " · " + group(j2) + " words";
                if (iLearnedCount > 0) {
                    str2 = str2 + " · " + group(iLearnedCount) + " learned";
                }
                String str3 = str2 + str;
                return (string == null || string.isEmpty()) ? str3 : str3 + " · last check failed";
            }
            if (string == null || string.isEmpty()) {
                return !loaded ? "Building…" : "Using the built-in list" + str;
            }
            return "Check failed — using the built-in list" + str;
        } catch (Exception e) {
            return "Using the built-in list";
        }
    }

    private static String group(long j) {
        String string = Long.toString(j);
        StringBuilder sb = new StringBuilder();
        int length = string.length() % 3;
        int i = length != 0 ? length : 3;
        sb.append((CharSequence) string, 0, i);
        while (i < string.length()) {
            int i2 = i + 3;
            sb.append(',').append((CharSequence) string, i, i2);
            i = i2;
        }
        return sb.toString();
    }

    public static WordDict.Encoded encodeForScope(String str, String str2) {
        if (str2 == null || str2.isEmpty()) {
            return null;
        }
        if (!initialized()) {
            return fallbackEncode(str2);
        }
        try {
            WordTable wordTableActiveTable = WordDict.activeTable();
            if (wordTableActiveTable.learnFromText(str2) > 0) {
                persistLearnedAsync(wordTableActiveTable);
                queueSubmitTick();
            }
            if (str != null && !str.isEmpty() && TaughtStore.validScope(str)) {
                WordDict.Encoded encodedEncodeScoped = WordDict.encodeScoped(str2, taughtStore.forScope(str));
                if (encodedEncodeScoped == null) {
                    return null;
                }
                if (!encodedEncodeScoped.newlyTaught.isEmpty()) {
                    taughtStore.markTaught(str, encodedEncodeScoped.newlyTaught);
                    persistTaughtAsync();
                }
                return encodedEncodeScoped;
            }
            return fallbackEncode(str2);
        } catch (Exception e) {
            return fallbackEncode(str2);
        }
    }

    private static WordDict.Encoded fallbackEncode(String str) {
        try {
            WordDict.Encoded encodedEncodeScoped = WordDict.encodeScoped(str, new HashSet());
            if (encodedEncodeScoped == null) {
                return null;
            }
            return new WordDict.Encoded(encodedEncodeScoped.wire, encodedEncodeScoped.version, "", new HashSet());
        } catch (Exception e) {
            return null;
        }
    }

    public static void noteReceived(String str, WordDict.Result result) {
        if (result == null || !initialized()) {
            return;
        }
        try {
            if (result.note == null && result.text != null && !result.text.isEmpty()) {
                WordTable wordTableActiveTable = WordDict.activeTable();
                if (wordTableActiveTable.learnFromText(result.text) > 0) {
                    persistLearnedAsync(wordTableActiveTable);
                    queueSubmitTick();
                }
            }
            if (str != null && !str.isEmpty() && TaughtStore.validScope(str) && result.adopted != null && !result.adopted.isEmpty()) {
                taughtStore.markTaught(str, result.adopted);
                persistTaughtAsync();
            }
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code duplicated, block: B:27:0x007b  */
    public static void loadLocal() {
        WordTable wordTable;
        DictFile.Parsed parsed;
        try {
            Context context = appContext;
            if (context == null) {
                return;
            }
            byte[] file = readFile(context, FILE_TAUGHT, 2097152);
            if (file != null) {
                taughtStore.load(new String(file, StandardCharsets.UTF_8));
            }
            byte[] file2 = readFile(context, FILE_SUBMITTED, 2097152);
            if (file2 != null) {
                for (String str : new String(file2, StandardCharsets.UTF_8).split(StringUtils.LF)) {
                    String strTrim = str.trim();
                    if (DictSubmit.submittable(strTrim)) {
                        submitted.add(strTrim);
                    }
                }
            }
            byte[] file3 = readFile(context, FILE_BASE, 33554432);
            if (file3 != null && (parsed = DictFile.parse(file3)) != null) {
                long j = Prefs.get(context).getLong(Prefs.KEY_DICT_COUNT, -1L);
                if (j == -1 || parsed.count() == j) {
                    wordTable = new WordTable(parsed);
                } else {
                    wordTable = null;
                }
            } else {
                wordTable = null;
            }
            if (wordTable != null) {
                byte[] file4 = readFile(context, FILE_LEARNED, 2097152);
                if (file4 != null) {
                    wordTable.loadLearned(new String(file4, StandardCharsets.UTF_8));
                }
                WordDict.setActiveTable(wordTable);
                hasFull = true;
            } else if (file3 != null) {
                executor().execute(new Runnable() { // from class: app.control.launcher.DictStore$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        DictStore.checkForUpdate();
                    }
                });
            }
        } catch (Exception e) {
        } finally {
            loaded = true;
        }
    }

    private static void persistLearnedAsync(WordTable wordTable) {
        try {
            persistAsync(FILE_LEARNED, wordTable.serializeLearned().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
    }

    private static void persistTaughtAsync() {
        try {
            persistAsync(FILE_TAUGHT, taughtStore.serialize().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
    }

    private static void queueSubmitTick() {
        if (initialized()) {
            try {
                executor().execute(new Runnable() { // from class: app.control.launcher.DictStore$$ExternalSyntheticLambda1
                    @Override // java.lang.Runnable
                    public final void run() {
                        DictStore.maybeSubmitProposals();
                    }
                });
            } catch (Exception e) {
            }
        }
    }

    private static void persistSubmittedAsync() {
        try {
            ArrayList arrayList = new ArrayList(submitted);
            Collections.sort(arrayList);
            StringBuilder sb = new StringBuilder();
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                sb.append((String) it.next()).append('\n');
            }
            persistAsync(FILE_SUBMITTED, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void maybeSubmitProposals() {
        Context context = appContext;
        if (context == null || !loaded) {
            return;
        }
        synchronized (LOCK) {
            if (submitting) {
                return;
            }
            submitting = true;
            try {
                try {
                    SharedPreferences sharedPreferences = Prefs.get(context);
                    if (!sharedPreferences.getBoolean(Prefs.KEY_RELAY_REGISTERED, false)) {
                        synchronized (LOCK) {
                            submitting = false;
                        }
                        return;
                    }
                    DictSubmit.Plan plan = DictSubmit.plan(WordDict.activeTable().learnedWordsByIndex(), submitted, System.currentTimeMillis(), sharedPreferences.getLong(Prefs.KEY_DICT_LAST_SUBMIT, 0L), 100);
                    if (!plan.due) {
                        synchronized (LOCK) {
                            submitting = false;
                        }
                        return;
                    }
                    sharedPreferences.edit().putLong(Prefs.KEY_DICT_LAST_SUBMIT, System.currentTimeMillis()).apply();
                    if (RelayClient.core(context).proposeWords(plan.batch) <= 0) {
                        synchronized (LOCK) {
                            submitting = false;
                        }
                    } else {
                        submitted.addAll(plan.batch);
                        persistSubmittedAsync();
                        sharedPreferences.edit().putInt(Prefs.KEY_DICT_SUBMITTED_COUNT, submitted.size()).apply();
                        synchronized (LOCK) {
                            submitting = false;
                        }
                    }
                } catch (Throwable th) {
                    synchronized (LOCK) {
                        submitting = false;
                        throw th;
                    }
                }
            } catch (RelayCore.RelayException e) {
                if ("unregistered_device".equals(e.code)) {
                    try {
                        Prefs.get(context).edit().putBoolean(Prefs.KEY_RELAY_REGISTERED, false).apply();
                    } catch (Exception e2) {
                    }
                }
                synchronized (LOCK) {
                    submitting = false;
                }
            } catch (Exception e3) {
                synchronized (LOCK) {
                    submitting = false;
                }
            }
        }
    }

    private static void persistAsync(final String str, final byte[] bArr) {
        final Context context = appContext;
        if (context == null) {
            return;
        }
        executor().execute(new Runnable() { // from class: app.control.launcher.DictStore$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                try {
                    DictStore.writeAtomically(context, str, bArr);
                } catch (Exception ignored) {
                }
            }
        });
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    private static byte[] readFile(Context context, String str, int i) {
        File file = new File(context.getFilesDir(), str);
        if (!file.isFile() || file.length() > i) {
            return null;
        }
        try (FileInputStream fileInputStream = new FileInputStream(file);
             ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            byte[] bArr = new byte[8192];
            int i2;
            while ((i2 = fileInputStream.read(bArr)) >= 0) {
                byteArrayOutputStream.write(bArr, 0, i2);
                if (byteArrayOutputStream.size() > i) {
                    return null;
                }
            }
            return byteArrayOutputStream.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void writeAtomically(Context context, String str, byte[] bArr) throws Exception {
        File filesDir = context.getFilesDir();
        File file = new File(filesDir, str + ".tmp");
        File file2 = new File(filesDir, str);
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(bArr);
            fileOutputStream.getFD().sync();
            fileOutputStream.close();
            if (!file.renameTo(file2)) {
                file.delete();
                throw new Exception("Could not save the dictionary file.");
            }
        } catch (Throwable th) {
            try {
                fileOutputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void checkForUpdate() {
        Context context = appContext;
        if (context == null) {
            return;
        }
        synchronized (LOCK) {
            if (fetching) {
                return;
            }
            fetching = true;
            building = true;
            try {
                try {
                    String str = "?t=" + System.currentTimeMillis();
                    JSONObject jSONObject = new JSONObject(new String(fetchBytes(VERSION_URL + str, MANIFEST_CONNECT_MS, MANIFEST_READ_MS, 65536), StandardCharsets.UTF_8));
                    int i = jSONObject.getInt("version");
                    long j = jSONObject.getLong("count");
                    String string = jSONObject.getString("sha256");
                    int iOptInt = jSONObject.optInt("format", 1);
                    if (i < 1 || j < 1 || j > 2000000 || string == null || !string.matches("[0-9a-f]{64}") || iOptInt != 1) {
                        throw new Exception("The dictionary list was not in the expected form.");
                    }
                    SharedPreferences sharedPreferences = Prefs.get(context);
                    long j2 = sharedPreferences.getLong(Prefs.KEY_DICT_VERSION, 0L);
                    String string2 = sharedPreferences.getString(Prefs.KEY_DICT_SHA, null);
                    if (hasFull && i == j2 && string.equals(string2)) {
                        markChecked(sharedPreferences, null);
                        building = false;
                        synchronized (LOCK) {
                            fetching = false;
                        }
                        return;
                    }
                    byte[] bArrFetchBytes = fetchBytes(DICT_URL + str, DOWNLOAD_CONNECT_MS, 60000, DICT_MAX_BYTES);
                    if (!sha256Hex(bArrFetchBytes).equals(string)) {
                        throw new Exception("The dictionary download did not match its checksum.");
                    }
                    byte[] bArrBuild = DictFile.build(bArrFetchBytes);
                    if (bArrBuild == null) {
                        throw new Exception("The dictionary list could not be built.");
                    }
                    DictFile.Parsed parsed = DictFile.parse(bArrBuild);
                    if (parsed == null || parsed.count() != j) {
                        throw new Exception("The dictionary list had the wrong word count.");
                    }
                    writeAtomically(context, FILE_BASE, bArrBuild);
                    sharedPreferences.edit().putLong(Prefs.KEY_DICT_VERSION, i).putLong(Prefs.KEY_DICT_COUNT, j).putString(Prefs.KEY_DICT_SHA, string).apply();
                    WordTable wordTable = new WordTable(parsed);
                    wordTable.restoreLearned(WordDict.activeTable().snapshotLearned());
                    WordDict.setActiveTable(wordTable);
                    hasFull = true;
                    markChecked(sharedPreferences, null);
                    building = false;
                    synchronized (LOCK) {
                        fetching = false;
                    }
                } catch (Exception e) {
                    try {
                        markChecked(Prefs.get(context), shortReason(e));
                    } catch (Exception e2) {
                    }
                    building = false;
                    synchronized (LOCK) {
                        fetching = false;
                    }
                }
            } catch (Throwable th) {
                building = false;
                synchronized (LOCK) {
                    fetching = false;
                    throw th;
                }
            }
        }
    }

    private static void markChecked(SharedPreferences sharedPreferences, String str) {
        sharedPreferences.edit().putLong(Prefs.KEY_DICT_LAST_CHECK, System.currentTimeMillis()).putString(Prefs.KEY_DICT_LAST_ERROR, str).apply();
    }

    private static String shortReason(Exception exc) {
        String message = exc == null ? null : exc.getMessage();
        if (message == null || message.isEmpty()) {
            return "Check failed";
        }
        return message.length() > 80 ? message.substring(0, 80) : message;
    }

    private static HttpsURLConnection openHttps(String str, int i, int i2) throws Exception {
        for (int i3 = 0; i3 <= 5; i3++) {
            if (!str.startsWith("https://")) {
                throw new Exception("The dictionary address is not a secure (HTTPS) address.");
            }
            URL url = new URL(str);
            URLConnection uRLConnectionOpenConnection = url.openConnection();
            if (!(uRLConnectionOpenConnection instanceof HttpsURLConnection)) {
                throw new Exception("The dictionary address is not a secure (HTTPS) address.");
            }
            HttpsURLConnection httpsURLConnection = (HttpsURLConnection) uRLConnectionOpenConnection;
            httpsURLConnection.setInstanceFollowRedirects(false);
            httpsURLConnection.setConnectTimeout(i);
            httpsURLConnection.setReadTimeout(i2);
            httpsURLConnection.setRequestProperty("Accept", "*/*");
            httpsURLConnection.connect();
            int responseCode = httpsURLConnection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return httpsURLConnection;
            }
            if (responseCode == 301 || responseCode == 302 || responseCode == 303 || responseCode == 307 || responseCode == 308) {
                String headerField = httpsURLConnection.getHeaderField("Location");
                httpsURLConnection.disconnect();
                if (headerField == null || headerField.isEmpty()) {
                    throw new Exception("The dictionary server redirected without an address.");
                }
                str = new URL(url, headerField).toString();
            } else {
                httpsURLConnection.disconnect();
                throw new Exception("The dictionary server answered HTTP " + responseCode + ".");
            }
        }
        throw new Exception("The dictionary server redirected too many times.");
    }

    private static byte[] fetchBytes(String str, int i, int i2, int i3) throws Exception {
        // M2: restored try-with-resources/finally-disconnect; jadx rendered it as
        // close+disconnect+throw-th inside the read loop with no return on error roads.
        HttpsURLConnection httpsURLConnectionOpenHttps = openHttps(str, i, i2);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            try (BufferedInputStream bufferedInputStream = new BufferedInputStream(httpsURLConnectionOpenHttps.getInputStream())) {
                byte[] bArr = new byte[8192];
                int i4;
                while ((i4 = bufferedInputStream.read(bArr)) >= 0) {
                    byteArrayOutputStream.write(bArr, 0, i4);
                    if (byteArrayOutputStream.size() > i3) {
                        throw new Exception("The dictionary file was too large.");
                    }
                }
            }
            return byteArrayOutputStream.toByteArray();
        } finally {
            httpsURLConnectionOpenHttps.disconnect();
        }
    }

    private static String sha256Hex(byte[] bArr) throws Exception {
        byte[] bArrDigest = MessageDigest.getInstance("SHA-256").digest(bArr);
        char[] charArray = "0123456789abcdef".toCharArray();
        StringBuilder sb = new StringBuilder(64);
        for (byte b : bArrDigest) {
            sb.append(charArray[(b >> 4) & 15]).append(charArray[b & 15]);
        }
        return sb.toString();
    }
}
