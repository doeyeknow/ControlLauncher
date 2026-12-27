/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class ConnectionsPanel$$ExternalSyntheticLambda54 implements Runnable {
    public final /* synthetic */ ConnectionsPanel f$0;

    public /* synthetic */ ConnectionsPanel$$ExternalSyntheticLambda54(ConnectionsPanel connectionsPanel) {
        this.f$0 = connectionsPanel;
    }

    @Override // java.lang.Runnable
    public final void run() {
        this.f$0.refreshVoicemailList();
    }
}
