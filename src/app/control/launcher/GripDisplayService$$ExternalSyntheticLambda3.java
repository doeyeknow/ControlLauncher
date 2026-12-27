/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

import java.util.function.Consumer;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class GripDisplayService$$ExternalSyntheticLambda3 implements Consumer {
    public final /* synthetic */ GripDisplayService f$0;

    public /* synthetic */ GripDisplayService$$ExternalSyntheticLambda3(GripDisplayService gripDisplayService) {
        this.f$0 = gripDisplayService;
    }

    @Override // java.util.function.Consumer
    public final void accept(Object obj) {
        this.f$0.onInitialOrTransitionState(((Boolean) obj).booleanValue());
    }
}
