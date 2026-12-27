/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class MeshInternetService$7$$ExternalSyntheticLambda0 implements Runnable {
    public final /* synthetic */ MeshInternetService.AnonymousClass7 f$0;
    public final /* synthetic */ String f$1;

    public /* synthetic */ MeshInternetService$7$$ExternalSyntheticLambda0(MeshInternetService.AnonymousClass7 anonymousClass7, String str) {
        this.f$0 = anonymousClass7;
        this.f$1 = str;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.f$0.lambda$onFailure$0(this.f$1);
    }
}
