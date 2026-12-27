/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.content.Context;

public class PowerEfficiencyJobService extends JobService {
    @Override // android.app.job.JobService
    public boolean onStartJob(final JobParameters jobParameters) {
        final Context applicationContext = getApplicationContext();
        new Thread(new Runnable() { // from class: app.control.launcher.PowerEfficiencyJobService$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                PowerEfficiencyJobService.this.lambda$onStartJob$0(applicationContext, jobParameters);
            }
        }, "power-efficiency-job").start();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onStartJob$0(Context context, JobParameters jobParameters) {
        try {
            PowerEfficiency.jobPass(context);
        } catch (Throwable th) {
        }
        jobFinished(jobParameters, false);
    }

    @Override // android.app.job.JobService
    public boolean onStopJob(JobParameters jobParameters) {
        return false;
    }
}
