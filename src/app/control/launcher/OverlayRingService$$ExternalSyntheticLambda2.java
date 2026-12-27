/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class OverlayRingService$$ExternalSyntheticLambda2 implements Runnable {
    public final /* synthetic */ OverlayRingService f$0;

    public /* synthetic */ OverlayRingService$$ExternalSyntheticLambda2(OverlayRingService overlayRingService) {
        this.f$0 = overlayRingService;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.f$0.applyStripVisibility();
    }
}
