/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;
import org.vosk.Recognizer;

public final class SpeechTranscriber {
    private static final String DIR_TMP = "vosk-model.tmp";
    private static final String MODEL_DIR = "vosk-model";
    public static final String MODEL_DISPLAY_SIZE = "39 MB";
    private static final String[] MODEL_MARKERS = {"am/final.mdl", "graph/Gr.fst", "conf/model.conf"};
    public static final String MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip";
    public static final long MODEL_ZIP_BYTES = 41205931;
    public static final String MODEL_ZIP_SHA256 = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498";
    private static final String ZIP_TMP = "vosk-model.zip.tmp";
    private String engineFailure;
    private Model model;
    private final ExecutorService exec = Executors.newSingleThreadExecutor(new ThreadFactory() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda4
        @Override // java.util.concurrent.ThreadFactory
        public final Thread newThread(Runnable runnable) {
            return SpeechTranscriber.lambda$new$0(runnable);
        }
    });
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AtomicBoolean cancelDownload = new AtomicBoolean(false);

    public interface DownloadCb {
        void onDone();

        void onError(String str);

        void onProgress(long j, long j2);
    }

    public interface TranscribeCb {
        void onError(String str);

        void onResult(VoskResult voskResult);
    }

    static /* synthetic */ Thread lambda$new$0(Runnable runnable) {
        Thread thread = new Thread(runnable, "vosk");
        thread.setDaemon(true);
        return thread;
    }

    public static File modelDir(Context context) {
        return new File(context.getFilesDir(), MODEL_DIR);
    }

    public static boolean isModelReady(Context context) {
        File fileModelDir = modelDir(context);
        if (!fileModelDir.isDirectory()) {
            return false;
        }
        for (String str : MODEL_MARKERS) {
            if (!new File(fileModelDir, str).isFile()) {
                return false;
            }
        }
        return true;
    }

    public void downloadModel(Context context, final DownloadCb downloadCb) {
        final Context applicationContext = context.getApplicationContext();
        this.cancelDownload.set(false);
        this.exec.execute(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SpeechTranscriber.this.lambda$downloadModel$1(applicationContext, downloadCb);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$downloadModel$1(Context context, DownloadCb downloadCb) {
        try {
            downloadAndInstall(context, downloadCb);
        } catch (Exception e) {
            postError(downloadCb, cleanReason(e));
        }
    }

    public void cancelDownload() {
        this.cancelDownload.set(true);
    }

    private void downloadAndInstall(Context context, final DownloadCb downloadCb) throws Exception {
        // M2: jadx rendered the try-with-resources/finally layers as nested
        // catch-Throwable close+rethrow blocks; the outermost catch swallowed
        // Cancelled (unreachable catch below) and every other failure silently.
        // Restored: streams close via try-with-resources, connection disconnects
        // in finally, Cancelled posts "Download cancelled.", other exceptions
        // propagate to lambda$downloadModel$1, tmp zip/dir always cleaned up.
        File file = new File(context.getFilesDir(), ZIP_TMP);
        File file2 = new File(context.getFilesDir(), DIR_TMP);
        deleteRecursively(file2);
        if (file.exists()) {
            file.delete();
        }
        try {
            HttpURLConnection httpURLConnection = (HttpURLConnection) new URL(MODEL_URL).openConnection();
            try {
                httpURLConnection.setConnectTimeout(30000);
                httpURLConnection.setReadTimeout(30000);
                httpURLConnection.setInstanceFollowRedirects(true);
                httpURLConnection.connect();
                int responseCode = httpURLConnection.getResponseCode();
                if (responseCode < 200 || responseCode >= 300) {
                    throw new Exception("The model server answered HTTP " + responseCode + ".");
                }
                long contentLengthLong = httpURLConnection.getContentLengthLong();
                if (contentLengthLong <= 0) {
                    contentLengthLong = MODEL_ZIP_BYTES;
                }
                final long j2 = contentLengthLong;
                long j = 0;
                try (BufferedInputStream bufferedInputStream = new BufferedInputStream(httpURLConnection.getInputStream());
                     FileOutputStream fileOutputStream = new FileOutputStream(file)) {
                    byte[] bArr = new byte[8192];
                    int i;
                    while ((i = bufferedInputStream.read(bArr)) >= 0) {
                        if (this.cancelDownload.get()) {
                            throw new Cancelled();
                        }
                        if (i > 0) {
                            fileOutputStream.write(bArr, 0, i);
                            j += i;
                            final long j3 = j;
                            this.ui.post(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda6
                                @Override // java.lang.Runnable
                                public final void run() {
                                    downloadCb.onProgress(j3, j2);
                                }
                            });
                        }
                    }
                }
            } finally {
                httpURLConnection.disconnect();
            }
            if (this.cancelDownload.get()) {
                throw new Cancelled();
            }
            if (!MODEL_ZIP_SHA256.equalsIgnoreCase(sha256Hex(file))) {
                throw new Exception("The download didn't match the expected checksum, so it was deleted. Try again.");
            }
            file2.mkdirs();
            String str = file2.getCanonicalPath() + File.separator;
            try (ZipInputStream zipInputStream = new ZipInputStream(new BufferedInputStream(new FileInputStream(file)))) {
                byte[] bArr3 = new byte[8192];
                ZipEntry nextEntry;
                while ((nextEntry = zipInputStream.getNextEntry()) != null) {
                    String name = nextEntry.getName();
                    int iIndexOf = name.indexOf(47);
                    if (iIndexOf >= 0) {
                        String strSubstring = name.substring(iIndexOf + 1);
                        if (!strSubstring.isEmpty()) {
                            File file3 = new File(file2, strSubstring);
                            if (!file3.getCanonicalPath().startsWith(str)) {
                                throw new Exception("The model archive has an unsafe entry.");
                            }
                            if (nextEntry.isDirectory()) {
                                file3.mkdirs();
                            } else {
                                File parentFile = file3.getParentFile();
                                if (parentFile != null) {
                                    parentFile.mkdirs();
                                }
                                try (FileOutputStream fileOutputStream3 = new FileOutputStream(file3)) {
                                    int i2;
                                    while ((i2 = zipInputStream.read(bArr3)) >= 0) {
                                        fileOutputStream3.write(bArr3, 0, i2);
                                    }
                                }
                            }
                            zipInputStream.closeEntry();
                        }
                    }
                }
            }
            for (String str2 : MODEL_MARKERS) {
                if (!new File(file2, str2).isFile()) {
                    throw new Exception("The downloaded model is incomplete (missing " + str2 + ").");
                }
            }
            File fileModelDir = modelDir(context);
            deleteRecursively(fileModelDir);
            if (!file2.renameTo(fileModelDir)) {
                throw new Exception("Couldn't install the model on this phone.");
            }
            Handler handler = this.ui;
            Objects.requireNonNull(downloadCb);
            handler.post(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    downloadCb.onDone();
                }
            });
        } catch (Cancelled e) {
            this.ui.post(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    downloadCb.onError("Download cancelled.");
                }
            });
        } finally {
            if (file.exists()) {
                file.delete();
            }
            deleteRecursively(file2);
        }
    }


    private static final class Cancelled extends Exception {
        private Cancelled() {
        }
    }

    public void transcribe(Context context, final byte[] bArr, final TranscribeCb transcribeCb) {
        final Context applicationContext = context.getApplicationContext();
        this.exec.execute(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                SpeechTranscriber.this.lambda$transcribe$5(applicationContext, transcribeCb, bArr);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$transcribe$5(Context context, final TranscribeCb transcribeCb, byte[] bArr) {
        try {
            if (!isModelReady(context)) {
                postTxError(transcribeCb, "The speech model isn't downloaded yet.");
                return;
            }
            Model modelEnsureModel = ensureModel(context);
            if (modelEnsureModel == null) {
                postTxError(transcribeCb, this.engineFailure != null ? this.engineFailure : "The speech engine couldn't start on this phone.");
                return;
            }
            Recognizer recognizer = new Recognizer(modelEnsureModel, 16000.0f);
            try {
                recognizer.setWords(true);
                int i = 0;
                while (i < bArr.length) {
                    int iMin = Math.min(LiveRelay.CHUNK_SAMPLES, bArr.length - i);
                    byte[] bArr2 = new byte[iMin];
                    System.arraycopy(bArr, i, bArr2, 0, iMin);
                    recognizer.acceptWaveForm(bArr2, iMin);
                    i += iMin;
                }
                final VoskResult voskResultSummarize = VoskResult.summarize(recognizer.getFinalResult());
                this.ui.post(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda9
                    @Override // java.lang.Runnable
                    public final void run() {
                        transcribeCb.onResult(voskResultSummarize);
                    }
                });
            } finally {
                try {
                    recognizer.close();
                } catch (Exception e) {
                }
            }
        } catch (Throwable th) {
            postTxError(transcribeCb, cleanReason(th));
        }
    }

    private synchronized Model ensureModel(Context context) {
        String str;
        if (this.model != null) {
            return this.model;
        }
        if (this.engineFailure != null) {
            return null;
        }
        try {
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            this.model = new Model(modelDir(context).getAbsolutePath());
            return this.model;
        } catch (Throwable th) {
            String simpleName = th.getClass().getSimpleName();
            if (th.getMessage() != null) {
                str = ": " + th.getMessage();
            } else {
                str = "";
            }
            this.engineFailure = "The speech engine couldn't start on this phone (" + simpleName + str + ").";
            return null;
        }
    }

    public void shutdown() {
        this.cancelDownload.set(true);
        this.exec.execute(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SpeechTranscriber.this.lambda$shutdown$6();
            }
        });
        this.exec.shutdown();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$shutdown$6() {
        if (this.model != null) {
            try {
                this.model.close();
            } catch (Exception e) {
            }
            this.model = null;
        }
    }

    private void postError(final DownloadCb downloadCb, final String str) {
        this.ui.post(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                downloadCb.onError(str);
            }
        });
    }

    private void postTxError(final TranscribeCb transcribeCb, final String str) {
        this.ui.post(new Runnable() { // from class: app.control.launcher.SpeechTranscriber$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                transcribeCb.onError(str);
            }
        });
    }

    private static String cleanReason(Throwable th) {
        String message = th.getMessage();
        if (message == null || message.isEmpty()) {
            message = th.getClass().getSimpleName();
        }
        return message.length() > 200 ? message.substring(0, 200) : message;
    }

    private static String sha256Hex(File file) throws Exception {
        int i;
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(file));
        try {
            byte[] bArr = new byte[8192];
            while (true) {
                int i2 = bufferedInputStream.read(bArr);
                if (i2 < 0) {
                    break;
                }
                messageDigest.update(bArr, 0, i2);
            }
            bufferedInputStream.close();
            StringBuilder sb = new StringBuilder();
            for (byte b : messageDigest.digest()) {
                sb.append(String.format("%02x", Byte.valueOf(b)));
            }
            return sb.toString();
        } catch (Throwable th) {
            try {
                bufferedInputStream.close();
            } catch (Throwable th2) {
                th.addSuppressed(th2);
            }
            throw th;
        }
    }

    private static void deleteRecursively(File file) {
        File[] fileArrListFiles;
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory() && (fileArrListFiles = file.listFiles()) != null) {
            for (File file2 : fileArrListFiles) {
                deleteRecursively(file2);
            }
        }
        file.delete();
    }
}
