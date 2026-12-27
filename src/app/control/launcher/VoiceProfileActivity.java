/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.SpinnerAdapter;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public class VoiceProfileActivity extends ThemedActivity {
    private static final String DEFAULT_LABEL = "System default voice";
    private int index;
    private SeekBar pitchBar;
    private TextView pitchLabel;
    private SeekBar rateBar;
    private TextView rateLabel;
    private LowDataSpeaker speaker;
    private Spinner voiceSpinner;
    private TextView voiceState;
    private String contactName = "Contact";
    private List<String> voiceNames = new ArrayList();

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    /* JADX WARN: Code duplicated, block: B:7:0x0028  */
    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        JSONObject jSONObjectOptJSONObject;
        super.onCreate(bundle);
        this.index = getIntent().getIntExtra("index", -1);
        if (this.index >= 0) {
            JSONArray jSONArrayContacts = Profile.contacts(this);
            if (this.index < jSONArrayContacts.length()) {
                jSONObjectOptJSONObject = jSONArrayContacts.optJSONObject(this.index);
            } else {
                jSONObjectOptJSONObject = null;
            }
        } else {
            jSONObjectOptJSONObject = null;
        }
        if (jSONObjectOptJSONObject == null) {
            Toast.makeText(this, "That contact is gone.", 1).show();
            finish();
            return;
        }
        this.contactName = jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME, "Contact");
        VoiceProfile voiceProfileContactVoice = Profile.contactVoice(jSONObjectOptJSONObject);
        this.speaker = new LowDataSpeaker(this);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.screenTitle(this, "Walkie voice — " + this.contactName));
        linearLayoutColumn.addView(Ui.body(this, "When " + this.contactName + " sends a low-data walkie message, this phone reads the text aloud in the voice below. It is a synthetic profile you choose here — recognizable, but not " + this.contactName + "'s real voice. The profile is stored on the contact and travels with the profile export; if a phone doesn't have the chosen voice installed, it reads in the system default voice instead."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Voice"));
        this.voiceState = Ui.text(this, "Loading voices…", 13.0f, Ui.DIM);
        linearLayoutColumn.addView(this.voiceState);
        this.voiceSpinner = new Spinner(this);
        this.voiceSpinner.setEnabled(false);
        linearLayoutColumn.addView(this.voiceSpinner, Ui.wrap(0, 6, 0, 0, this));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Pitch"));
        this.pitchLabel = Ui.body(this, "");
        linearLayoutColumn.addView(this.pitchLabel);
        this.pitchBar = new SeekBar(this);
        this.pitchBar.setMax(150);
        this.pitchBar.setProgress(toProgress(voiceProfileContactVoice.pitch));
        this.pitchBar.setOnSeekBarChangeListener(simpleListener());
        linearLayoutColumn.addView(this.pitchBar);
        updatePitchLabel();
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Speed"));
        this.rateLabel = Ui.body(this, "");
        linearLayoutColumn.addView(this.rateLabel);
        this.rateBar = new SeekBar(this);
        this.rateBar.setMax(150);
        this.rateBar.setProgress(toProgress(voiceProfileContactVoice.rate));
        this.rateBar.setOnSeekBarChangeListener(simpleListener());
        linearLayoutColumn.addView(this.rateBar);
        updateRateLabel();
        Button button = Ui.button(this, "Preview", false);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.VoiceProfileActivity$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                VoiceProfileActivity.this.lambda$onCreate$0(view);
            }
        });
        linearLayoutColumn.addView(button, Ui.wrap(0, 18, 0, 0, this));
        Button button2 = Ui.button(this, "Save voice profile", true);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.VoiceProfileActivity$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                VoiceProfileActivity.this.lambda$onCreate$1(view);
            }
        });
        linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, this));
        Button button3 = Ui.button(this, "Reset to default voice", false);
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.VoiceProfileActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                VoiceProfileActivity.this.lambda$onCreate$2(view);
            }
        });
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, this));
        loadVoices(voiceProfileContactVoice);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(View view) {
        LowDataSpeaker.Outcome outcomePreview = this.speaker.preview(this, "This is how " + this.contactName + "'s low-data messages will sound on this phone.", currentSelection());
        if (outcomePreview == LowDataSpeaker.Outcome.QUIET) {
            Toast.makeText(this, "Quiet is on, so nothing is read aloud.", 1).show();
        } else if (outcomePreview == LowDataSpeaker.Outcome.NO_ENGINE) {
            Toast.makeText(this, "This phone has no speech engine, so there is nothing to preview with.", 1).show();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(View view) {
        Profile.setContactVoice(this, this.index, currentSelection());
        Toast.makeText(this, "Voice profile saved for " + this.contactName + ".", 0).show();
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(View view) {
        Profile.setContactVoice(this, this.index, VoiceProfile.defaults());
        Toast.makeText(this, "Voice profile reset for " + this.contactName + ".", 0).show();
        finish();
    }

    private SeekBar.OnSeekBarChangeListener simpleListener() {
        return new SeekBar.OnSeekBarChangeListener() { // from class: app.control.launcher.VoiceProfileActivity.1
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
                VoiceProfileActivity.this.updatePitchLabel();
                VoiceProfileActivity.this.updateRateLabel();
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        };
    }

    private void loadVoices(final VoiceProfile voiceProfile) {
        this.speaker.voices(new LowDataSpeaker.VoicesCb() { // from class: app.control.launcher.VoiceProfileActivity$$ExternalSyntheticLambda0
            @Override // app.control.launcher.LowDataSpeaker.VoicesCb
            public final void onVoices(boolean z, List list) {
                VoiceProfileActivity.this.lambda$loadVoices$3(voiceProfile, z, list);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$loadVoices$3(VoiceProfile voiceProfile, boolean z, List list) {
        int i = 0;
        if (!z) {
            this.voiceState.setText("This phone has no speech engine, so walkie messages can't be read aloud here. The text still shows in the channel thread.");
            this.voiceSpinner.setEnabled(false);
            return;
        }
        this.voiceNames = new ArrayList(list);
        ArrayList arrayList = new ArrayList();
        arrayList.add(DEFAULT_LABEL);
        arrayList.addAll(this.voiceNames);
        this.voiceSpinner.setAdapter((SpinnerAdapter) new ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, arrayList));
        this.voiceSpinner.setEnabled(true);
        this.voiceState.setText(this.voiceNames.isEmpty() ? "No extra voices installed — the system default is used." : this.voiceNames.size() + " installed voice(s) on this phone. Only voices that work offline are listed.");
        String str = voiceProfile.voiceName;
        for (int i2 = 0; i2 < this.voiceNames.size(); i2++) {
            if (this.voiceNames.get(i2).equals(str)) {
                i = i2 + 1;
                break;
            }
        }
        this.voiceSpinner.setSelection(i);
    }

    private VoiceProfile currentSelection() {
        String str;
        int i;
        int selectedItemPosition = this.voiceSpinner.getSelectedItemPosition();
        if (selectedItemPosition > 0 && (i = selectedItemPosition - 1) < this.voiceNames.size()) {
            str = this.voiceNames.get(i);
        } else {
            str = "";
        }
        return new VoiceProfile(str, fromProgress(this.pitchBar.getProgress()), fromProgress(this.rateBar.getProgress()));
    }

    private static int toProgress(float f) {
        return Math.round(((f - 0.5f) / 1.5f) * 150.0f);
    }

    private static float fromProgress(int i) {
        return ((i / 150.0f) * 1.5f) + 0.5f;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updatePitchLabel() {
        if (this.pitchLabel != null && this.pitchBar != null) {
            this.pitchLabel.setText(String.format("Pitch: %.2f", Float.valueOf(fromProgress(this.pitchBar.getProgress()))));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateRateLabel() {
        if (this.rateLabel != null && this.rateBar != null) {
            this.rateLabel.setText(String.format("Speed: %.2f", Float.valueOf(fromProgress(this.rateBar.getProgress()))));
        }
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        if (this.speaker != null) {
            this.speaker.shutdown();
        }
        super.onDestroy();
    }
}
