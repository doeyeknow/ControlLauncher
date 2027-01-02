package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/** 3.359 in-call Record / Transcribe.
 *  Consent first, red indicator in the fixed
 *  center disc while recording, files under
 *  app external CallRecordings. Honest ceilings:
 *  Android may block VOICE_CALL capture (falls
 *  back to mic, named); live transcribe uses the
 *  device SpeechRecognizer (mic, may be refused
 *  during a call / need network); post-call file
 *  transcription is not exposed by Android's
 *  recognizer, so the transcript saved is the
 *  live one. */
public final class CallRecord359 {

    private CallRecord359() {
    }

    public static final String MARKER =
            "incall-record-transcribe-3.359";

    private static MediaRecorder recorder;
    private static File recordFile;
    private static long recordStart;
    private static String recordSource = "";
    private static SpeechRecognizer recognizer;
    private static final StringBuilder transcript =
            new StringBuilder();
    private static boolean transcribing;

    public static String transcriptText() {
        return transcript.toString();
    }

    public static boolean recording() {
        return recorder != null;
    }

    public static boolean transcribing() {
        return transcribing;
    }

    public static long recordElapsedMs() {
        return recorder == null ? 0
                : System.currentTimeMillis()
                        - recordStart;
    }

    public static String statusLine() {
        if (recording()) {
            long s = recordElapsedMs() / 1000;
            return "● REC " + (s / 60) + ":"
                    + String.format(Locale.US,
                            "%02d", s % 60)
                    + " (" + recordSource + ")"
                    + (transcribing
                            ? " · transcribing" : "");
        }
        return transcribing
                ? "Transcribing live…"
                : "Not recording";
    }

    private static File dir(Context ctx) {
        File base = ctx.getExternalFilesDir(null);
        if (base == null) base = ctx.getFilesDir();
        File d = new File(base, "CallRecordings");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    /** Consent gate, then start. */
    public static void toggleRecord(
            final Activity a) {
        if (recording()) {
            stopRecord(a, true);
            return;
        }
        if (a.checkSelfPermission(
                "android.permission.RECORD_AUDIO")
                != 0) {
            a.requestPermissions(new String[]{
                    "android.permission.RECORD_AUDIO"},
                    3591);
            toast(a, "Grant microphone, then tap "
                    + "Record again.");
            return;
        }
        new AlertDialog.Builder(a)
                .setTitle("Record this call?")
                .setMessage("Recording laws vary: "
                        + "some places require every "
                        + "party's consent. Tell the "
                        + "other party and get consent "
                        + "where required. A red ● REC "
                        + "indicator stays in the call "
                        + "center while recording. "
                        + "Saved in Control's "
                        + "CallRecordings folder.")
                .setPositiveButton(
                        "Consent given — record",
                        (d, w) -> startRecord(a))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void startRecord(Activity a) {
        String stamp = new SimpleDateFormat(
                "yyyyMMdd-HHmmss", Locale.US)
                .format(new Date());
        String num = Dialer353.callNumber()
                .replaceAll("[^0-9+]", "");
        recordFile = new File(dir(a),
                "call-" + stamp
                + (num.isEmpty() ? "" : "-" + num)
                + ".m4a");
        int[] sources = {
                MediaRecorder.AudioSource.VOICE_CALL,
                MediaRecorder.AudioSource
                        .VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.MIC};
        String[] names = {"voice-call",
                "voice-comm (mic side)", "mic"};
        Throwable last = null;
        for (int i = 0; i < sources.length; i++) {
            try {
                MediaRecorder r = new MediaRecorder();
                r.setAudioSource(sources[i]);
                r.setOutputFormat(MediaRecorder
                        .OutputFormat.MPEG_4);
                r.setAudioEncoder(MediaRecorder
                        .AudioEncoder.AAC);
                r.setOutputFile(recordFile
                        .getAbsolutePath());
                r.prepare();
                r.start();
                recorder = r;
                recordSource = names[i];
                recordStart =
                        System.currentTimeMillis();
                StartupGuard.breadcrumb(a, MARKER
                        + " record-start "
                        + recordSource);
                toast(a, "● Recording ("
                        + recordSource + ") — "
                        + recordFile.getName());
                return;
            } catch (Throwable t) {
                last = t;
                recorder = null;
            }
        }
        toast(a, "Record failed — Android blocked "
                + "call audio capture: " + last);
    }

    public static void stopRecord(Context ctx,
                                  boolean announce) {
        if (recorder == null) return;
        try {
            recorder.stop();
        } catch (Throwable ignored) {
        }
        try {
            recorder.release();
        } catch (Throwable ignored) {
        }
        recorder = null;
        File f = recordFile;
        recordFile = null;
        saveTranscript(ctx, f);
        StartupGuard.breadcrumb(ctx, MARKER
                + " record-stop");
        if (announce) {
            toast(ctx, "Recording saved: "
                    + (f == null ? "?"
                            : f.getAbsolutePath()));
        }
    }

    // ---- transcribe (live SpeechRecognizer) ----

    public static void toggleTranscribe(
            final Activity a) {
        if (transcribing) {
            stopTranscribe(a, true);
            return;
        }
        if (!SpeechRecognizer
                .isRecognitionAvailable(a)) {
            new AlertDialog.Builder(a)
                    .setTitle("Transcribe")
                    .setMessage("No speech "
                            + "recognizer on this "
                            + "phone, so live "
                            + "transcription is not "
                            + "available. Post-call "
                            + "file transcription is "
                            + "not exposed by Android "
                            + "either — record the "
                            + "call and transcribe the "
                            + "file in Finder/editor "
                            + "tools.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }
        if (a.checkSelfPermission(
                "android.permission.RECORD_AUDIO")
                != 0) {
            a.requestPermissions(new String[]{
                    "android.permission.RECORD_AUDIO"},
                    3592);
            toast(a, "Grant microphone, then tap "
                    + "Transcribe again.");
            return;
        }
        transcript.setLength(0);
        try {
            recognizer = SpeechRecognizer
                    .createSpeechRecognizer(a);
            recognizer.setRecognitionListener(
                    new RecognitionListener() {
                public void onReadyForSpeech(
                        Bundle b) { }
                public void onBeginningOfSpeech() { }
                public void onRmsChanged(float v) { }
                public void onBufferReceived(
                        byte[] b) { }
                public void onEndOfSpeech() { }
                public void onError(int e) {
                    if (transcribing) {
                        // Restart loop; call audio
                        // may starve the mic.
                        restart(a);
                    }
                }
                public void onResults(Bundle b) {
                    append(b);
                    if (transcribing) restart(a);
                }
                public void onPartialResults(
                        Bundle b) { }
                public void onEvent(int t,
                                    Bundle b) { }
            });
            transcribing = true;
            restart(a);
            StartupGuard.breadcrumb(a, MARKER
                    + " transcribe-start");
            toast(a, "Transcribing live (mic side; "
                    + "recognizer may need network "
                    + "and can be refused during a "
                    + "call). Tap Transcribe again "
                    + "to stop + save.");
        } catch (Throwable t) {
            transcribing = false;
            toast(a, "Transcribe failed: " + t);
        }
    }

    private static void restart(Activity a) {
        if (recognizer == null) return;
        try {
            Intent i = new Intent(RecognizerIntent
                    .ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent
                    .EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent
                            .LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent
                    .EXTRA_PARTIAL_RESULTS, false);
            recognizer.startListening(i);
        } catch (Throwable ignored) {
        }
    }

    private static void append(Bundle b) {
        try {
            ArrayList<String> r = b
                    .getStringArrayList(
                            SpeechRecognizer
                                    .RESULTS_RECOGNITION);
            if (r != null && !r.isEmpty()) {
                long s = recordElapsedMs() / 1000;
                transcript.append("[")
                        .append(s / 60).append(":")
                        .append(String.format(
                                Locale.US, "%02d",
                                s % 60))
                        .append("] ").append(r.get(0))
                        .append("\n");
            }
        } catch (Throwable ignored) {
        }
    }

    public static void stopTranscribe(Context ctx,
                                      boolean announce) {
        transcribing = false;
        if (recognizer != null) {
            try {
                recognizer.stopListening();
                recognizer.destroy();
            } catch (Throwable ignored) {
            }
            recognizer = null;
        }
        File saved = saveTranscript(ctx, recordFile);
        if (announce) {
            toast(ctx, transcript.length() == 0
                    ? "Transcribe stopped — no "
                      + "speech captured (mic may "
                      + "be held by the call)."
                    : "Transcript saved: " + saved);
        }
    }

    private static File saveTranscript(Context ctx,
                                       File audio) {
        if (transcript.length() == 0) return null;
        try {
            String name = audio != null
                    ? audio.getName().replace(
                            ".m4a", ".txt")
                    : "transcript-"
                      + new SimpleDateFormat(
                              "yyyyMMdd-HHmmss",
                              Locale.US)
                              .format(new Date())
                      + ".txt";
            File out = new File(dir(ctx), name);
            try (FileWriter w = new FileWriter(out)) {
                w.write(transcript.toString());
            }
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Call ended: stop both, keep files. */
    public static void onCallEnded(Context ctx) {
        stopRecord(ctx, false);
        if (transcribing) {
            stopTranscribe(ctx, false);
        }
    }

    private static void toast(Context ctx,
                              String msg) {
        Toast.makeText(ctx, msg,
                Toast.LENGTH_LONG).show();
    }
}
