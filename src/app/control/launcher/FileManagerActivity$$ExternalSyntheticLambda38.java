/* M1 provenance: jadx-synthetic-file. D8 synthetic class emitted by jadx as separate file; referenced by decompiled code. Baseline 3.294/499. */
package app.control.launcher;

import android.content.DialogInterface;
import java.io.File;

/* JADX INFO: compiled from: D8$$SyntheticClass */
public final /* synthetic */ class FileManagerActivity$$ExternalSyntheticLambda38 implements DialogInterface.OnClickListener {
    public final /* synthetic */ FileManagerActivity f$0;
    public final /* synthetic */ File f$1;

    public /* synthetic */ FileManagerActivity$$ExternalSyntheticLambda38(FileManagerActivity fileManagerActivity, File file) {
        this.f$0 = fileManagerActivity;
        this.f$1 = file;
    }

    @Override // android.content.DialogInterface.OnClickListener
    public final void onClick(DialogInterface dialogInterface, int i) {
        this.f$0.lambda$confirmDelete$48(this.f$1, dialogInterface, i);
    }
}
