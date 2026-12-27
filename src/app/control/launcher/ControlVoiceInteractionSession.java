/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Bundle;
import android.service.voice.VoiceInteractionSession;
import android.view.KeyEvent;
import android.widget.FrameLayout;

public class ControlVoiceInteractionSession extends VoiceInteractionSession {
    private final Runnable hostCloser;
    private CircleMenuView menu;
    private RingSearchBox searchBox;

    public ControlVoiceInteractionSession(Context context) {
        super(context);
        this.hostCloser = () -> finish();
        setUiEnabled(true);
    }

    @Override // android.service.voice.VoiceInteractionSession
    public void onShow(Bundle bundle, int i) {
        super.onShow(bundle, i);
        PowerHold.snapshotForShow();
        OwnLog.log(getContext(), "Assistant", "Session shown flags=" + i + " roleHeld=" + AssistantRole.roleHeld(getContext()));
        final Context context = getContext();
        final FrameLayout frameLayout = new FrameLayout(context);
        this.menu = CircleMenuView.shared(context);
        this.menu.attachTo(frameLayout, this.hostCloser);
        this.menu.setOutsideTouchDismisses(false);
        OverlayRingSource overlayRingSource = new OverlayRingSource(context);
        overlayRingSource.setLeafChosenListener(new Runnable() { // from class: app.control.launcher.ControlVoiceInteractionSession$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                ControlVoiceInteractionSession.this.lambda$onShow$0();
            }
        });
        this.menu.setSource(overlayRingSource);
        this.menu.setListener(new CircleMenuView.Listener() { // from class: app.control.launcher.ControlVoiceInteractionSession.1
            @Override // app.control.launcher.CircleMenuView.Listener
            public void onChoose(int i2) {
                OverlayRingSource.openMainDestination(context, i2);
                ControlVoiceInteractionSession.this.finish();
            }

            @Override // app.control.launcher.CircleMenuView.Listener
            public void onDismiss() {
                ControlVoiceInteractionSession.this.finish();
            }
        });
        this.searchBox = new RingSearchBox(context, this.menu, () -> finish());
        this.searchBox.attachTo(frameLayout);
        setContentView(frameLayout);
        try {
            frameLayout.setMinimumWidth(context.getResources().getDisplayMetrics().widthPixels);
            frameLayout.setMinimumHeight(context.getResources().getDisplayMetrics().heightPixels);
        } catch (Exception e) {
        }
        frameLayout.post(new Runnable() { // from class: app.control.launcher.ControlVoiceInteractionSession$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                ControlVoiceInteractionSession.this.lambda$onShow$1(frameLayout, context);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onShow$0() {
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onShow$1(FrameLayout frameLayout, Context context) {
        if (this.menu != null) {
            PowerHold.showForSession(this.menu, (frameLayout.getWidth() > 0 ? frameLayout.getWidth() : context.getResources().getDisplayMetrics().widthPixels) / 2.0f, (frameLayout.getHeight() > 0 ? frameLayout.getHeight() : context.getResources().getDisplayMetrics().heightPixels) * 0.62f);
        }
    }

    @Override // android.service.voice.VoiceInteractionSession
    public void onHide() {
        if (this.searchBox != null) {
            this.searchBox.destroy();
            this.searchBox = null;
        }
        if (this.menu != null) {
            this.menu.close();
            this.menu.releaseHost(this.hostCloser);
            this.menu = null;
        }
        super.onHide();
    }

    @Override // android.service.voice.VoiceInteractionSession, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i, KeyEvent keyEvent) {
        if (RingVolumeKeys.dispatch(keyEvent, "assistant")) {
            return true;
        }
        if (i == 4 && this.menu != null && this.menu.isInSubRing()) {
            this.menu.goBack();
            return true;
        }
        return super.onKeyDown(i, keyEvent);
    }

    @Override // android.service.voice.VoiceInteractionSession, android.view.KeyEvent.Callback
    public boolean onKeyUp(int i, KeyEvent keyEvent) {
        if (RingVolumeKeys.dispatch(keyEvent, "assistant")) {
            return true;
        }
        return super.onKeyUp(i, keyEvent);
    }
}
