/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaCodec;
import android.media.MediaCrypto;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import android.view.Surface;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Voicemail {
    private static final String CHANNEL_ID = "control-voicemail";
    public static final int MAX_SECONDS = 120;
    private static final int NOTIF_ID = 8817;
    private static MediaPlayer player;
    private static TextToSpeech tts;
    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Cb {
        void done(String str);
    }

    public static final class Greeting {
        public File audioFile;
        public String text = "";
    }

    private Voicemail() {
    }

    public static boolean enabled(Context context) {
        return Prefs.get(context).getBoolean(Prefs.KEY_VOICEMAIL_ON, true);
    }

    public static void setEnabled(Context context, boolean z) {
        Prefs.get(context).edit().putBoolean(Prefs.KEY_VOICEMAIL_ON, z).apply();
    }

    public static String greetingText(Context context) {
        return Prefs.get(context).getString(Prefs.KEY_VM_GREETING_TEXT, "");
    }

    public static void setGreetingText(Context context, String str) {
        Prefs.get(context).edit().putString(Prefs.KEY_VM_GREETING_TEXT, str == null ? "" : str.trim()).apply();
    }

    public static String defaultGreeting(String str) {
        return "You have reached " + str + ". They can't take your call right now. Please leave a message after the tone.";
    }

    private static File dir(Context context) {
        File file = new File(context.getFilesDir(), "voicemail");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    public static File greetingFile(Context context) {
        File file = new File(dir(context), "greeting.m4a");
        if (file.isFile() && file.length() > 0) {
            return file;
        }
        File file2 = new File(dir(context), "greeting.wav");
        return (!file2.isFile() || file2.length() <= 0) ? file : file2;
    }

    public static final class Recording {
        private final File file;
        private MediaRecorder recorder;
        private final long startedAt;
        private boolean stopped;

        private Recording(File file) {
            this.startedAt = System.currentTimeMillis();
            this.file = file;
        }

        public int seconds() {
            return (int) ((System.currentTimeMillis() - this.startedAt) / 1000);
        }

        public File stop() {
            if (this.stopped) {
                if (!this.file.isFile() || this.file.length() <= 0) {
                    return null;
                }
                return this.file;
            }
            this.stopped = true;
            try {
                if (this.recorder != null) {
                    this.recorder.stop();
                    this.recorder.release();
                }
                this.recorder = null;
                if (!this.file.isFile() || this.file.length() <= FileUtils.ONE_KB) {
                    return null;
                }
                return this.file;
            } catch (Throwable th) {
                try {
                    if (this.recorder != null) {
                        this.recorder.release();
                    }
                } catch (Throwable th2) {
                }
                return null;
            }
        }

        public void cancel() {
            stop();
            try {
                this.file.delete();
            } catch (Throwable th) {
            }
        }
    }

    public static Recording startRecording(Context context, File file, int i) {
        try {
            MediaRecorder mediaRecorder = new MediaRecorder();
            mediaRecorder.setAudioSource(1);
            mediaRecorder.setOutputFormat(2);
            mediaRecorder.setAudioEncoder(3);
            mediaRecorder.setAudioSamplingRate(VoicePlayer.SAMPLE_RATE);
            mediaRecorder.setAudioChannels(1);
            mediaRecorder.setAudioEncodingBitRate(24000);
            mediaRecorder.setMaxDuration(i * 1000);
            mediaRecorder.setOutputFile(file.getAbsolutePath());
            mediaRecorder.prepare();
            mediaRecorder.start();
            Recording recording = new Recording(file);
            recording.recorder = mediaRecorder;
            return recording;
        } catch (Throwable th) {
            OwnLog.log(context, "Voicemail", "record start failed: " + String.valueOf(th));
            return null;
        }
    }

    public static void publishGreeting(final Context context, final Cb cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$publishGreeting$3(context, cb);
            }
        });
    }

    static /* synthetic */ void lambda$publishGreeting$3(Context context, final Cb cb) {
        try {
            String strEncodeToString = "";
            File fileGreetingFile = greetingFile(context);
            String str = "audio/mp4";
            if (fileGreetingFile.isFile() && fileGreetingFile.length() > 0) {
                strEncodeToString = Base64.encodeToString(readAll(fileGreetingFile), 2);
                if (strEncodeToString.length() > 450000) {
                    MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda20
                        @Override // java.lang.Runnable
                        public final void run() {
                            cb.done("Greeting clip is too large for the relay — re-record it shorter.");
                        }
                    });
                    return;
                } else if (fileGreetingFile.getName().endsWith(".wav")) {
                    str = "audio/wav";
                }
            }
            RelayClient.core(context).voicemailPutGreeting(greetingText(context), str, strEncodeToString);
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Greeting published to the relay.");
                }
            });
        } catch (Throwable th) {
            OwnLog.log(context, "Voicemail", "greeting publish failed: " + describe(th));
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda22
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Couldn't publish the greeting — " + Voicemail.describe(th));
                }
            });
        }
    }

    public static void fetchGreeting(final Context context, final String str, final Consumer<Greeting> consumer) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$fetchGreeting$5(context, str, consumer);
            }
        });
    }

    static /* synthetic */ void lambda$fetchGreeting$5(Context context, String str, final Consumer consumer) {
        final Greeting greeting = new Greeting();
        try {
            Map<String, Object> mapVoicemailGreeting = RelayClient.core(context).voicemailGreeting(str);
            greeting.text = RelayJson.str(mapVoicemailGreeting, "text");
            String str2 = RelayJson.str(mapVoicemailGreeting, "audio");
            if (!str2.isEmpty()) {
                File file = new File(dir(context), "peer-greeting.m4a");
                writeAll(file, Base64.decode(str2, 0));
                greeting.audioFile = file;
            }
        } catch (Throwable th) {
        }
        MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                consumer.accept(greeting);
            }
        });
    }

    public static void playGreeting(Context context, Greeting greeting, String str, Runnable runnable) {
        if (greeting != null && greeting.audioFile != null && greeting.audioFile.isFile()) {
            playFile(context, greeting.audioFile, runnable);
        } else {
            speak(context, (greeting == null || greeting.text.isEmpty()) ? defaultGreeting(str) : greeting.text, runnable);
        }
    }

    public static void speak(Context context, final String str, final Runnable runnable) {
        try {
            if (tts == null) {
                tts = new TextToSpeech(context.getApplicationContext(), new TextToSpeech.OnInitListener() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda4
                    @Override // android.speech.tts.TextToSpeech.OnInitListener
                    public final void onInit(int i) {
                        Voicemail.lambda$speak$6(str, runnable, i);
                    }
                });
            } else {
                speakNow(str, runnable);
            }
        } catch (Throwable th) {
            if (runnable != null) {
                MAIN.post(runnable);
            }
        }
    }

    static /* synthetic */ void lambda$speak$6(String str, Runnable runnable, int i) {
        if (i == 0) {
            speakNow(str, runnable);
        } else if (runnable != null) {
            MAIN.post(runnable);
        }
    }

    private static void speakNow(String str, final Runnable runnable) {
        try {
            tts.setLanguage(Locale.US);
            String str2 = "vm-" + System.currentTimeMillis();
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() { // from class: app.control.launcher.Voicemail.1
                @Override // android.speech.tts.UtteranceProgressListener
                public void onStart(String str3) {
                }

                @Override // android.speech.tts.UtteranceProgressListener
                public void onDone(String str3) {
                    if (runnable != null) {
                        Voicemail.MAIN.post(runnable);
                    }
                }

                @Override // android.speech.tts.UtteranceProgressListener
                public void onError(String str3) {
                    if (runnable != null) {
                        Voicemail.MAIN.post(runnable);
                    }
                }
            });
            tts.speak(str, 0, null, str2);
            if (runnable != null) {
                MAIN.postDelayed(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda14
                    @Override // java.lang.Runnable
                    public final void run() {
                        Voicemail.lambda$speakNow$7();
                    }
                }, 30000L);
            }
        } catch (Throwable th) {
            if (runnable != null) {
                MAIN.post(runnable);
            }
        }
    }

    static /* synthetic */ void lambda$speakNow$7() {
    }

    public static void beep(Context context) {
        beepThen(context, null);
    }

    public static void beepThen(final Context context, final Runnable runnable) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$beepThen$8(context, runnable);
            }
        });
    }

    static /* synthetic */ void lambda$beepThen$8(Context context, Runnable runnable) {
        try {
            short[] sArr = new short[11200];
            for (int i = 0; i < 11200; i++) {
                double d = VoicePlayer.SAMPLE_RATE;
                sArr[i] = (short) (Math.sin((((double) i) / d) * 6283.185307179586d) * 28000.0d * Math.min(1.0d, ((double) Math.min(i, 11200 - i)) / (d * 0.02d)));
            }
            AudioTrack audioTrackBuild = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(2).setContentType(4).build()).setAudioFormat(new AudioFormat.Builder().setSampleRate(VoicePlayer.SAMPLE_RATE).setEncoding(2).setChannelMask(4).build()).setBufferSizeInBytes(22400).setTransferMode(0).build();
            audioTrackBuild.write(sArr, 0, 11200);
            audioTrackBuild.play();
            Thread.sleep(800L);
            audioTrackBuild.stop();
            audioTrackBuild.release();
        } catch (Throwable th) {
            OwnLog.log(context, "Voicemail", "beep failed: " + String.valueOf(th));
        }
        if (runnable != null) {
            MAIN.post(runnable);
        }
    }

    static String describe(Throwable th) {
        if (th instanceof RelayCore.RelayException) {
            RelayCore.RelayException relayException = (RelayCore.RelayException) th;
            return "relay HTTP " + relayException.http + StringUtils.SPACE + relayException.code + ": " + relayException.getMessage();
        }
        String message = th.getMessage();
        return th.getClass().getSimpleName() + ((message == null || message.isEmpty()) ? "" : ": " + message);
    }

    public static void deposit(final Context context, final String str, final String str2, final String str3, final File file, final int i, final Cb cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$deposit$12(context, str, str2, str3, file, i, cb);
            }
        });
    }

    static /* synthetic */ void lambda$deposit$12(Context context, String str, String str2, String str3, File file, int i, final Cb cb) {
        File fileEnqueue = enqueue(context, str, str2, str3, file, i);
        try {
            file.delete();
        } catch (Throwable th) {
        }
        if (fileEnqueue == null) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Voicemail couldn't be queued (storage).");
                }
            });
            return;
        }
        final String strTrySendQueued = trySendQueued(context, fileEnqueue);
        if (strTrySendQueued == null) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda10
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Voicemail sent.");
                }
            });
        } else {
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Voicemail queued — will retry automatically. Last error: " + strTrySendQueued);
                }
            });
        }
    }

    private static File outboxDir(Context context) {
        File file = new File(dir(context), "outbox");
        if (!file.exists()) {
            file.mkdirs();
        }
        return file;
    }

    private static File enqueue(Context context, String str, String str2, String str3, File file, int i) {
        try {
            String str4 = "vmq-" + System.currentTimeMillis() + "-" + Math.abs((str + str2).hashCode());
            File file2 = new File(outboxDir(context), str4 + ".json");
            writeAll(new File(outboxDir(context), str4 + ".m4a"), readAll(file));
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("to", str);
            if (str2 == null) {
                str2 = "";
            }
            jSONObject.put("callId", str2);
            if (str3 == null) {
                str3 = "no-answer";
            }
            jSONObject.put("reason", str3);
            jSONObject.put("durationSec", i);
            jSONObject.put("attempts", 0);
            jSONObject.put("nextTryMs", 0);
            writeAll(file2, jSONObject.toString().getBytes(StandardCharsets.UTF_8));
            return file2;
        } catch (Throwable th) {
            OwnLog.log(context, "Voicemail", "enqueue failed: " + describe(th));
            return null;
        }
    }

    private static String trySendQueued(Context context, File file) {
        try {
            JSONObject jSONObject = new JSONObject(new String(readAll(file), StandardCharsets.UTF_8));
            File file2 = new File(file.getParentFile(), file.getName().replace(".json", ".m4a"));
            String strEncodeToString = Base64.encodeToString(readAll(file2), 2);
            try {
                RelayClient.core(context).register();
            } catch (Throwable th) {
            }
            RelayClient.core(context).voicemailDeposit(jSONObject.optString("to"), jSONObject.optString("callId"), jSONObject.optString("reason"), jSONObject.optInt("durationSec"), CallManager.myNumber(context), "audio/mp4", strEncodeToString);
            OwnLog.log(context, "Voicemail", "deposited " + jSONObject.optInt("durationSec") + "s (" + jSONObject.optString("reason") + ")");
            file.delete();
            file2.delete();
            return null;
        } catch (Throwable th2) {
            String strDescribe = describe(th2);
            OwnLog.log(context, "Voicemail", "deposit failed: " + strDescribe);
            try {
                JSONObject jSONObject2 = new JSONObject(new String(readAll(file), StandardCharsets.UTF_8));
                int iOptInt = jSONObject2.optInt("attempts") + 1;
                jSONObject2.put("attempts", iOptInt);
                jSONObject2.put("nextTryMs", System.currentTimeMillis() + Math.min(EnergyPolicy.RECENT_USE_MS, 30000 << Math.min(6, iOptInt)));
                jSONObject2.put("lastError", strDescribe);
                writeAll(file, jSONObject2.toString().getBytes(StandardCharsets.UTF_8));
            } catch (Throwable th3) {
            }
            return strDescribe;
        }
    }

    public static void retryOutbox(final Context context) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda12
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$retryOutbox$14(context);
            }
        });
    }

    static /* synthetic */ void lambda$retryOutbox$14(Context context) {
        try {
            File[] fileArrListFiles = outboxDir(context).listFiles(new FilenameFilter() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda2
                @Override // java.io.FilenameFilter
                public final boolean accept(File file, String str) {
                    return str.endsWith(".json");
                }
            });
            if (fileArrListFiles == null) {
                return;
            }
            for (File file : fileArrListFiles) {
                try {
                    if (System.currentTimeMillis() >= new JSONObject(new String(readAll(file), StandardCharsets.UTF_8)).optLong("nextTryMs", 0L) && trySendQueued(context, file) == null) {
                        syncQuiet(context);
                    }
                } catch (Throwable th) {
                }
            }
        } catch (Throwable th2) {
        }
    }

    public static int queuedCount(Context context) {
        try {
            File[] fileArrListFiles = outboxDir(context).listFiles(new FilenameFilter() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda3
                @Override // java.io.FilenameFilter
                public final boolean accept(File file, String str) {
                    return str.endsWith(".json");
                }
            });
            if (fileArrListFiles == null) {
                return 0;
            }
            return fileArrListFiles.length;
        } catch (Throwable th) {
            return 0;
        }
    }

    public static final class Message {
        public int durationSec;
        public File file;
        public boolean heard;
        public String id = "";
        public String sender = "";
        public String senderNumber = "";
        public String reason = "";
        public String createdAt = "";
        public String transcript = "";

        public String title(Context context) {
            String strSenderName = ContactCard.senderName(context, this.sender);
            if (strSenderName == null || strSenderName.isEmpty() || strSenderName.equals(this.sender)) {
                return this.senderNumber.isEmpty() ? "Control user" : this.senderNumber;
            }
            return strSenderName;
        }
    }

    private static File indexFile(Context context) {
        return new File(dir(context), "index.json");
    }

    public static synchronized List<Message> localMessages(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            File fileIndexFile = indexFile(context);
            if (!fileIndexFile.isFile()) {
                return arrayList;
            }
            JSONArray jSONArray = new JSONArray(new String(readAll(fileIndexFile), StandardCharsets.UTF_8));
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONObject jSONObject = jSONArray.getJSONObject(i);
                Message message = new Message();
                message.id = jSONObject.optString("id");
                message.sender = jSONObject.optString("sender");
                message.senderNumber = jSONObject.optString("senderNumber");
                message.reason = jSONObject.optString("reason");
                message.durationSec = jSONObject.optInt("durationSec");
                message.heard = jSONObject.optBoolean("heard");
                message.createdAt = jSONObject.optString("createdAt");
                message.transcript = jSONObject.optString("transcript");
                message.file = new File(dir(context), message.id + ".m4a");
                if (message.file.isFile()) {
                    arrayList.add(message);
                }
            }
        } catch (Throwable th) {
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static synchronized void saveIndex(Context context, List<Message> list) {
        try {
            JSONArray jSONArray = new JSONArray();
            for (Message message : list) {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("id", message.id);
                jSONObject.put("sender", message.sender);
                jSONObject.put("senderNumber", message.senderNumber);
                jSONObject.put("reason", message.reason);
                jSONObject.put("durationSec", message.durationSec);
                jSONObject.put("heard", message.heard);
                jSONObject.put("createdAt", message.createdAt);
                jSONObject.put("transcript", message.transcript);
                jSONArray.put(jSONObject);
            }
            writeAll(indexFile(context), jSONArray.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Throwable th) {
        }
    }

    public static int unheardCount(Context context) {
        Iterator<Message> it = localMessages(context).iterator();
        int i = 0;
        while (it.hasNext()) {
            if (!it.next().heard) {
                i++;
            }
        }
        return i;
    }

    public static void syncQuiet(final Context context) {
        retryOutbox(context);
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$syncQuiet$16(context);
            }
        });
    }

    static /* synthetic */ void lambda$syncQuiet$16(Context context) {
        try {
            Map<String, Object> mapVoicemailList = RelayClient.core(context).voicemailList();
            List<Message> listLocalMessages = localMessages(context);
            HashSet hashSet = new HashSet();
            Iterator<Message> it = listLocalMessages.iterator();
            while (it.hasNext()) {
                hashSet.add(it.next().id);
            }
            String strTitle = "";
            Iterator<Object> it2 = RelayJson.arr(mapVoicemailList.get("voicemail")).iterator();
            int i = 0;
            while (it2.hasNext()) {
                Map<String, Object> mapObj = RelayJson.obj(it2.next());
                String str = RelayJson.str(mapObj, "id");
                if (!str.isEmpty() && !hashSet.contains(str)) {
                    Map<String, Object> mapVoicemailAudio = RelayClient.core(context).voicemailAudio(str);
                    File file = new File(dir(context), str + ".m4a");
                    writeAll(file, Base64.decode(RelayJson.str(mapVoicemailAudio, "audio"), 0));
                    Message message = new Message();
                    message.id = str;
                    message.sender = RelayJson.str(mapObj, "sender");
                    message.senderNumber = RelayJson.str(mapObj, "senderNumber");
                    message.reason = RelayJson.str(mapObj, "reason");
                    message.durationSec = (int) RelayJson.lng(mapObj, "durationSec", 0L);
                    message.heard = RelayJson.bool(mapObj, "heard");
                    message.createdAt = RelayJson.str(mapObj, "createdAt");
                    message.file = file;
                    listLocalMessages.add(0, message);
                    if (!message.heard) {
                        i++;
                        strTitle = message.title(context);
                    }
                    recordInThread(context, message);
                }
            }
            saveIndex(context, listLocalMessages);
            if (i > 0) {
                notifyNew(context, i, strTitle);
            }
        } catch (Throwable th) {
        }
    }

    private static void recordInThread(Context context, Message message) {
        String strDmChannelId;
        try {
            JSONObject jSONObjectByRelayKey = ContactCard.byRelayKey(context, message.sender);
            if (jSONObjectByRelayKey == null) {
                return;
            }
            String strOptString = jSONObjectByRelayKey.optString("dmKey", "");
            if (strOptString.isEmpty() || (strDmChannelId = RelayIds.dmChannelId(strOptString)) == null) {
                return;
            }
            JSONObject jSONObjectEntry = ChatStore.entry("vm-" + message.id, 0L, message.sender, false, System.currentTimeMillis(), "Voicemail (" + message.durationSec + "s) — listen in Settings → Connections → Calls", null, 0, false, null, null, false, false, null);
            if (jSONObjectEntry != null) {
                ChatStore.append(context, strDmChannelId, jSONObjectEntry);
            }
        } catch (Throwable th) {
        }
    }

    private static void notifyNew(Context context, int i, String str) {
        try {
            NotificationManager notificationManager = (NotificationManager) context.getSystemService(NotificationManager.class);
            if (notificationManager == null) {
                return;
            }
            if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
                notificationManager.createNotificationChannel(new NotificationChannel(CHANNEL_ID, "Voicemail", 4));
            }
            notificationManager.notify(NOTIF_ID, new Notification.Builder(context, CHANNEL_ID).setContentTitle(i == 1 ? "New voicemail" : i + " new voicemails").setContentText(str + " — listen in Connections → Calls").setSmallIcon(R.drawable.ic_notify_missed).setColor(Ui.alertColor()).setAutoCancel(true).build());
        } catch (Throwable th) {
        }
    }

    public static synchronized void playFile(Context context, File file, final Runnable runnable) {
        stopPlayback();
        try {
            player = new MediaPlayer();
            player.setDataSource(file.getAbsolutePath());
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda5
                @Override // android.media.MediaPlayer.OnCompletionListener
                public final void onCompletion(MediaPlayer mediaPlayer) {
                    Voicemail.lambda$playFile$17(runnable, mediaPlayer);
                }
            });
            player.prepare();
            player.start();
        } catch (Throwable th) {
            if (runnable != null) {
                MAIN.post(runnable);
            }
        }
    }

    static /* synthetic */ void lambda$playFile$17(Runnable runnable, MediaPlayer mediaPlayer) {
        stopPlayback();
        if (runnable != null) {
            MAIN.post(runnable);
        }
    }

    public static synchronized void stopPlayback() {
        try {
            if (player != null) {
                player.stop();
                player.release();
            }
        } catch (Throwable th) {
        }
        player = null;
    }

    public static void markHeard(final Context context, final Message message) {
        message.heard = true;
        List<Message> listLocalMessages = localMessages(context);
        for (Message message2 : listLocalMessages) {
            if (message2.id.equals(message.id)) {
                message2.heard = true;
            }
        }
        saveIndex(context, listLocalMessages);
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda15
            @Override // java.lang.Runnable
            public final void run() {
                try {
                    RelayClient.core(context).voicemailHeard(message.id);
                } catch (Exception ignored) {
                }
            }
        });
    }

    public static void delete(final Context context, final Message message, final Cb cb) {
        List<Message> listLocalMessages = localMessages(context);
        listLocalMessages.removeIf(new Predicate() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda23
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return ((Voicemail.Message) obj).id.equals(message.id);
            }
        });
        saveIndex(context, listLocalMessages);
        try {
            if (message.file != null) {
                message.file.delete();
            }
        } catch (Throwable th) {
        }
        POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda24
            @Override // java.lang.Runnable
            public final void run() {
                Voicemail.lambda$delete$22(context, message, cb);
            }
        });
    }

    static /* synthetic */ void lambda$delete$22(Context context, Message message, final Cb cb) {
        try {
            RelayClient.core(context).voicemailDelete(message.id);
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda17
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Voicemail deleted.");
                }
            });
        } catch (Throwable th) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda18
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Deleted here; relay copy expires within 30 days.");
                }
            });
        }
    }

    public static void transcribe(final Context context, final Message message, final Cb cb) {
        if (!SpeechTranscriber.isModelReady(context)) {
            cb.done("Transcription needs the on-device speech model (download it from the walkie screen first).");
        } else {
            POOL.execute(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda6
                @Override // java.lang.Runnable
                public final void run() {
                    Voicemail.lambda$transcribe$24(message, cb, context);
                }
            });
        }
    }

    static /* synthetic */ void lambda$transcribe$24(final Message message, final Cb cb, final Context context) {
        byte[] bArrDecodeToPcm16k = decodeToPcm16k(message.file);
        if (bArrDecodeToPcm16k == null || bArrDecodeToPcm16k.length == 0) {
            MAIN.post(new Runnable() { // from class: app.control.launcher.Voicemail$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    cb.done("Couldn't decode that voicemail for transcription.");
                }
            });
        } else {
            new SpeechTranscriber().transcribe(context, bArrDecodeToPcm16k, new SpeechTranscriber.TranscribeCb() { // from class: app.control.launcher.Voicemail.2
                @Override // app.control.launcher.SpeechTranscriber.TranscribeCb
                public void onResult(VoskResult voskResult) {
                    String str;
                    String str2;
                    if (voskResult == null) {
                        str = "";
                    } else {
                        str = voskResult.text;
                    }
                    message.transcript = str != null ? str : "";
                    List<Message> listLocalMessages = Voicemail.localMessages(context);
                    for (Message message2 : listLocalMessages) {
                        if (message2.id.equals(message.id)) {
                            message2.transcript = message.transcript;
                        }
                    }
                    Voicemail.saveIndex(context, listLocalMessages);
                    Cb cb2 = cb;
                    if (message.transcript.isEmpty()) {
                        str2 = "No speech recognized.";
                    } else {
                        str2 = message.transcript;
                    }
                    cb2.done(str2);
                }

                @Override // app.control.launcher.SpeechTranscriber.TranscribeCb
                public void onError(String str) {
                    cb.done(str);
                }
            });
        }
    }

    private static byte[] decodeToPcm16k(File file) {
        MediaCodec mediaCodecCreateDecoderByType;
        MediaFormat trackFormat;
        int iDequeueInputBuffer;
        MediaExtractor mediaExtractor = new MediaExtractor();
        try {
            mediaExtractor.setDataSource(file.getAbsolutePath());
            int i = 0;
            while (true) {
                if (i >= mediaExtractor.getTrackCount()) {
                    i = -1;
                    trackFormat = null;
                    break;
                }
                trackFormat = mediaExtractor.getTrackFormat(i);
                String string = trackFormat.getString("mime");
                if (string != null && string.startsWith("audio/")) {
                    break;
                }
                i++;
            }
            if (i >= 0) {
                mediaExtractor.selectTrack(i);
                mediaCodecCreateDecoderByType = MediaCodec.createDecoderByType(trackFormat.getString("mime"));
                try {
                    mediaCodecCreateDecoderByType.configure(trackFormat, (Surface) null, (MediaCrypto) null, 0);
                    mediaCodecCreateDecoderByType.start();
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                    MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
                    boolean z = false;
                    boolean z2 = false;
                    while (!z) {
                        if (!z2 && (iDequeueInputBuffer = mediaCodecCreateDecoderByType.dequeueInputBuffer(SoundExchange.ACK_WINDOW_MS)) >= 0) {
                            int sampleData = mediaExtractor.readSampleData(mediaCodecCreateDecoderByType.getInputBuffer(iDequeueInputBuffer), 0);
                            if (sampleData < 0) {
                                mediaCodecCreateDecoderByType.queueInputBuffer(iDequeueInputBuffer, 0, 0, 0L, 4);
                                z2 = true;
                            } else {
                                mediaCodecCreateDecoderByType.queueInputBuffer(iDequeueInputBuffer, 0, sampleData, mediaExtractor.getSampleTime(), 0);
                                mediaExtractor.advance();
                            }
                        }
                        int iDequeueOutputBuffer = mediaCodecCreateDecoderByType.dequeueOutputBuffer(bufferInfo, SoundExchange.ACK_WINDOW_MS);
                        if (iDequeueOutputBuffer >= 0) {
                            ByteBuffer outputBuffer = mediaCodecCreateDecoderByType.getOutputBuffer(iDequeueOutputBuffer);
                            if (outputBuffer != null && bufferInfo.size > 0) {
                                byte[] bArr = new byte[bufferInfo.size];
                                outputBuffer.get(bArr);
                                byteArrayOutputStream.write(bArr);
                            }
                            mediaCodecCreateDecoderByType.releaseOutputBuffer(iDequeueOutputBuffer, false);
                            if ((bufferInfo.flags & 4) != 0) {
                                z = true;
                            }
                        }
                    }
                    byte[] byteArray = byteArrayOutputStream.toByteArray();
                    if (mediaCodecCreateDecoderByType != null) {
                        try {
                            mediaCodecCreateDecoderByType.stop();
                            mediaCodecCreateDecoderByType.release();
                        } catch (Throwable th) {
                        }
                    }
                    mediaExtractor.release();
                    return byteArray;
                } catch (Throwable th2) {
                }
            } else {
                mediaExtractor.release();
                return null;
            }
        } catch (Throwable th3) {
            mediaCodecCreateDecoderByType = null;
        }
        if (mediaCodecCreateDecoderByType != null) {
            try {
                mediaCodecCreateDecoderByType.stop();
                mediaCodecCreateDecoderByType.release();
            } catch (Throwable th4) {
            }
        }
        mediaExtractor.release();
        return null;
    }

    // M2: try-with-resources corrupted by jadx (close+throw in loop).
    static byte[] readAll(File file) throws Exception {
        try (FileInputStream fileInputStream = new FileInputStream(file);
             ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
            byte[] bArr = new byte[8192];
            int i;
            while ((i = fileInputStream.read(bArr)) > 0) {
                byteArrayOutputStream.write(bArr, 0, i);
            }
            return byteArrayOutputStream.toByteArray();
        }
    }

    static void writeAll(File file, byte[] bArr) throws Exception {
        try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
            fileOutputStream.write(bArr);
        }
    }
}
