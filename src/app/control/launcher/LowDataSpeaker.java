/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class LowDataSpeaker {
    private boolean initDone;
    private boolean initOk;
    private Pending pendingUtterance;
    private TextToSpeech tts;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<VoicesCb> pendingVoices = new ArrayList();
    private final UtteranceCallbacks callbacks = new UtteranceCallbacks();

    public enum Outcome {
        SPOKEN,
        QUIET,
        MUTED,
        EMPTY,
        NO_ENGINE
    }

    public interface VoicesCb {
        void onVoices(boolean z, List<String> list);
    }

    private static final class Pending {
        final Runnable onDone;
        final VoiceProfile profile;
        final String text;

        Pending(String str, VoiceProfile voiceProfile, Runnable runnable) {
            this.text = str;
            this.profile = voiceProfile;
            this.onDone = runnable;
        }
    }

    public LowDataSpeaker(Context context) {
        try {
            this.tts = new TextToSpeech(context.getApplicationContext(), new TextToSpeech.OnInitListener() { // from class: app.control.launcher.LowDataSpeaker$$ExternalSyntheticLambda0
                @Override // android.speech.tts.TextToSpeech.OnInitListener
                public final void onInit(int i) {
                    LowDataSpeaker.this.lambda$new$0(i);
                }
            });
        } catch (Exception e) {
            this.initDone = true;
            this.initOk = false;
            this.tts = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(int i) {
        this.initDone = true;
        this.initOk = i == 0;
        if (this.initOk) {
            try {
                this.tts.setOnUtteranceProgressListener(new UtteranceProgressListener() { // from class: app.control.launcher.LowDataSpeaker.1
                    @Override // android.speech.tts.UtteranceProgressListener
                    public void onStart(String str) {
                    }

                    @Override // android.speech.tts.UtteranceProgressListener
                    public void onDone(String str) {
                        Runnable runnableTake = LowDataSpeaker.this.callbacks.take(str);
                        if (runnableTake != null) {
                            LowDataSpeaker.this.ui.post(runnableTake);
                        }
                    }

                    @Override // android.speech.tts.UtteranceProgressListener
                    public void onError(String str) {
                        LowDataSpeaker.this.callbacks.drop(str);
                    }
                });
            } catch (Exception e) {
            }
        }
        flushVoices();
        flushPending();
    }

    public Outcome speak(Context context, String str, VoiceProfile voiceProfile, boolean z) {
        return speak(context, str, voiceProfile, z, null);
    }

    public Outcome speak(Context context, String str, VoiceProfile voiceProfile, boolean z, Runnable runnable) {
        if (str == null || str.trim().isEmpty()) {
            return Outcome.EMPTY;
        }
        switch (SpeakGate.decide(Prefs.get(context).getBoolean(Prefs.KEY_LOWDATA_AUTOREAD, true), Prefs.get(context).getBoolean(Prefs.KEY_QUIET_ALL, false), z)) {
            case SKIP_QUIET:
                return Outcome.QUIET;
            case SKIP_MUTED:
                return Outcome.MUTED;
            default:
                if (!this.initDone) {
                    this.pendingUtterance = new Pending(str, voiceProfile, runnable);
                    return Outcome.SPOKEN;
                }
                if (!this.initOk || this.tts == null) {
                    return Outcome.NO_ENGINE;
                }
                speakNow(str, voiceProfile, runnable);
                return Outcome.SPOKEN;
        }
    }

    public Outcome preview(Context context, String str, VoiceProfile voiceProfile) {
        return speak(context, str, voiceProfile, true);
    }

    public void voices(VoicesCb voicesCb) {
        if (this.initDone) {
            voicesCb.onVoices(this.initOk && this.tts != null, voiceNames());
        } else {
            this.pendingVoices.add(voicesCb);
        }
    }

    public List<String> voiceNames() {
        if (!this.initOk || this.tts == null) {
            return Collections.emptyList();
        }
        try {
            Set<Voice> voices = this.tts.getVoices();
            if (voices == null) {
                return Collections.emptyList();
            }
            ArrayList arrayList = new ArrayList();
            for (Voice voice : voices) {
                if (voice != null && voice.getName() != null && isOfflineUsable(voice)) {
                    arrayList.add(voice.getName());
                }
            }
            Collections.sort(arrayList);
            return arrayList;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public void stop() {
        this.pendingUtterance = null;
        this.callbacks.clear();
        if (this.tts != null) {
            try {
                this.tts.stop();
            } catch (Exception e) {
            }
        }
    }

    public void shutdown() {
        this.pendingUtterance = null;
        this.callbacks.clear();
        this.pendingVoices.clear();
        if (this.tts != null) {
            try {
                this.tts.stop();
                this.tts.shutdown();
            } catch (Exception e) {
            }
            this.tts = null;
        }
    }

    private void flushVoices() {
        if (this.pendingVoices.isEmpty()) {
            return;
        }
        ArrayList arrayList = new ArrayList(this.pendingVoices);
        this.pendingVoices.clear();
        List<String> listVoiceNames = voiceNames();
        boolean z = this.initOk && this.tts != null;
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            try {
                ((VoicesCb) it.next()).onVoices(z, listVoiceNames);
            } catch (Exception e) {
            }
        }
    }

    private void flushPending() {
        Pending pending = this.pendingUtterance;
        this.pendingUtterance = null;
        if (pending == null || !this.initOk || this.tts == null) {
            return;
        }
        speakNow(pending.text, pending.profile, pending.onDone);
    }

    private void speakNow(String str, VoiceProfile voiceProfile, Runnable runnable) {
        Voice voiceFindVoice;
        if (voiceProfile == null) {
            voiceProfile = VoiceProfile.defaults();
        }
        String str2 = "lowdata-" + String.valueOf(UUID.randomUUID());
        try {
            String strResolve = voiceProfile.resolve(voiceNames());
            if (!strResolve.isEmpty() && (voiceFindVoice = findVoice(strResolve)) != null) {
                this.tts.setVoice(voiceFindVoice);
            }
            this.tts.setPitch(voiceProfile.pitch);
            this.tts.setSpeechRate(voiceProfile.rate);
            if (this.tts.speak(str, 1, null, str2) == 0) {
                this.callbacks.add(str2, runnable);
            }
        } catch (Exception e) {
            this.callbacks.drop(str2);
        }
    }

    private Voice findVoice(String str) {
        try {
            Set<Voice> voices = this.tts.getVoices();
            if (voices == null) {
                return null;
            }
            for (Voice voice : voices) {
                if (voice != null && str.equals(voice.getName()) && isOfflineUsable(voice)) {
                    return voice;
                }
            }
        } catch (Exception e) {
        }
        return null;
    }

    private static boolean isOfflineUsable(Voice voice) {
        try {
            Set<String> features = voice.getFeatures();
            if (features == null) {
                return true;
            }
            return !features.contains("networkTts");
        } catch (Exception e) {
            return true;
        }
    }
}
