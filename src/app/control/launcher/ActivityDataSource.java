/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.util.List;

public interface ActivityDataSource {
    List<AppUsage> appUsageToday() throws Exception;

    boolean hasUsageAccess();

    List<NetworkUsage> networkUsage(long j, long j2) throws Exception;

    List<NotificationFeedStore.Entry> notifications();

    List<OwnLog.Entry> ownLogs();

    List<String> ownStatus();

    List<Transition> transitionsToday() throws Exception;

    public static final class AppUsage {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        public final String f0app;
        public final long foregroundMs;
        public final long lastUsed;
        public final String pkg;

        AppUsage(String str, String str2, long j, long j2) {
            this.pkg = str;
            this.f0app = str2;
            this.foregroundMs = j;
            this.lastUsed = j2;
        }
    }

    public static final class Transition {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        public final String f2app;
        public final boolean foreground;
        public final String pkg;
        public final long time;

        Transition(long j, String str, String str2, boolean z) {
            this.time = j;
            this.pkg = str;
            this.f2app = str2;
            this.foreground = z;
        }
    }

    public static final class NetworkUsage {

        /* JADX INFO: renamed from: app, reason: collision with root package name */
        public final String f1app;
        public final String id;
        public final long rxBytes;
        public final long txBytes;

        NetworkUsage(String str, String str2, long j, long j2) {
            this.id = str;
            this.f1app = str2;
            this.rxBytes = j;
            this.txBytes = j2;
        }

        public long totalBytes() {
            return this.rxBytes + this.txBytes;
        }
    }
}
