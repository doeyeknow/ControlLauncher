/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class FinderMessagesActivity$$ExternalSyntheticLambda35 implements DialogInterface.OnClickListener {
    public final /* synthetic */ FinderMessagesActivity f$0;
    public final /* synthetic */ FinderMessagesActivity.Thread f$1;

    public /* synthetic */ FinderMessagesActivity$$ExternalSyntheticLambda35(FinderMessagesActivity finderMessagesActivity, FinderMessagesActivity.Thread thread) {
        this.f$0 = finderMessagesActivity;
        this.f$1 = thread;
    }

    @Override // android.content.DialogInterface.OnClickListener
    public final void onClick(DialogInterface dialogInterface, int i) {
        this.f$0.lambda$confirmDelete$49(this.f$1, dialogInterface, i);
    }
}
