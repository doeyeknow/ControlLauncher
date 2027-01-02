/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class RelayClient {
    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Cb<T> {
        void err(String str, String str2);

        void ok(T t);
    }

    private RelayClient() {
    }

    public static RelayCore core(Context context) {
        return new RelayCore(Profile.relaySeedBytes(context));
    }

    public static String myPub(Context context) {
        return Profile.relayPub(context);
    }

    public static long cursor(Context context, String str) {
        return Prefs.get(context).getLong("relay_seq:" + str, 0L);
    }

    public static void setCursor(Context context, String str, long j) {
        // 3.379: monotonic -- overlapping walkie pulls
        // must never rewind the cursor.
        long cur = cursor(context, str);
        if (j > cur) {
            Prefs.get(context).edit().putLong("relay_seq:" + str, j).apply();
        }
    }

    public static void ensureRegistered(Context context) {
        long j = Prefs.get(context).getLong(Prefs.KEY_RELAY_REG_ATTEMPT, 0L);
        if (Prefs.get(context).getBoolean(Prefs.KEY_RELAY_REGISTERED, false) || System.currentTimeMillis() - j < 60000) {
            return;
        }
        register(context, new Cb<Boolean>() { // from class: app.control.launcher.RelayClient.1
            @Override // app.control.launcher.RelayClient.Cb
            public void ok(Boolean bool) {
            }

            @Override // app.control.launcher.RelayClient.Cb
            public void err(String str, String str2) {
            }
        });
    }

    public static void register(final Context context, final Cb<Boolean> cb) {
        Prefs.get(context).edit().putLong(Prefs.KEY_RELAY_REG_ATTEMPT, System.currentTimeMillis()).apply();
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                RelayClient.lambda$register$1(context, cb);
            }
        });
    }

    static /* synthetic */ void lambda$register$1(Context context, final Cb cb) {
        try {
            final boolean zRegister = core(context).register();
            Prefs.get(context).edit().putBoolean(Prefs.KEY_RELAY_REGISTERED, true).apply();
            deliver(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda7
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(Boolean.valueOf(zRegister));
                }
            });
        } catch (Exception e) {
            deliverErr(cb, e);
        }
    }

    public static void probe(final Context context, final Cb<Long> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                RelayClient.lambda$probe$3(context, cb);
            }
        });
    }

    static /* synthetic */ void lambda$probe$3(Context context, final Cb cb) {
        try {
            final long jProbeRoundTrip = core(context).probeRoundTrip();
            deliver(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda14
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(Long.valueOf(jProbeRoundTrip));
                }
            });
        } catch (Exception e) {
            deliverErr(cb, e);
        }
    }

    public static void listChannels(final Context context, final Cb<List<RelayCore.ChannelInfo>> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                RelayClient.lambda$listChannels$5(context, cb);
            }
        });
    }

    static /* synthetic */ void lambda$listChannels$5(Context context, final Cb cb) {
        try {
            final List<RelayCore.ChannelInfo> listListChannels = core(context).listChannels();
            deliver(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda13
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(listListChannels);
                }
            });
        } catch (Exception e) {
            deliverErr(cb, e);
        }
    }

    public static void addMember(final Context context, final String str, final String str2, final Cb<Boolean> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                RelayClient.lambda$addMember$7(context, str, str2, cb);
            }
        });
    }

    static /* synthetic */ void lambda$addMember$7(Context context, String str, String str2, final Cb cb) {
        try {
            final boolean zAddMember = core(context).addMember(str, str2);
            deliver(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda5
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(Boolean.valueOf(zAddMember));
                }
            });
        } catch (Exception e) {
            deliverErr(cb, e);
        }
    }

    public static void post(final Context context, final String str, final String str2, final String str3, final Cb<RelayCore.PostResult> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                RelayClient.lambda$post$9(context, str, str2, str3, cb);
            }
        });
    }

    static /* synthetic */ void lambda$post$9(Context context, String str, String str2, String str3, final Cb cb) {
        try {
            final RelayCore.PostResult postResultPostMessage = core(context).postMessage(str, str2, str3);
            deliver(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(postResultPostMessage);
                }
            });
        } catch (Exception e) {
            MeshHotspotGuard.queueRelayPost(context, str, str2, str3, e);
            deliverErr(cb, e);
        }
    }

    public static void pull(final Context context, final String str, final long j, final int i, final Cb<RelayCore.PullResult> cb) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                RelayClient.lambda$pull$11(context, str, j, i, cb);
            }
        });
    }

    static /* synthetic */ void lambda$pull$11(Context context, String str, long j, int i, final Cb cb) {
        try {
            final RelayCore.PullResult pullResultPullMessages = core(context).pullMessages(str, j, i);
            deliver(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda9
                @Override // java.lang.Runnable
                public final void run() {
                    cb.ok(pullResultPullMessages);
                }
            });
        } catch (Exception e) {
            deliverErr(cb, e);
        }
    }

    public static void addMemberQuiet(final Context context, final String str, final String str2) {
        POOL.execute(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                try {
                    RelayClient.core(context).addMember(str, str2);
                } catch (Exception ignored) {
                }
            }
        });
    }

    private static void deliver(Runnable runnable) {
        MAIN.post(runnable);
    }

    private static void deliverErr(final Cb<?> cb, Exception exc) {
        if (exc instanceof RelayCore.RelayException) {
            final RelayCore.RelayException relayException = (RelayCore.RelayException) exc;
            MAIN.post(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda11
                @Override // java.lang.Runnable
                public final void run() {
                    RelayClient.Cb cb2 = cb;
                    RelayCore.RelayException relayException2 = relayException;
                    cb2.err(relayException2.code, relayException2.getMessage());
                }
            });
        } else {
            final String simpleName = exc.getMessage() == null ? exc.getClass().getSimpleName() : exc.getMessage();
            MAIN.post(new Runnable() { // from class: app.control.launcher.RelayClient$$ExternalSyntheticLambda12
                @Override // java.lang.Runnable
                public final void run() {
                    cb.err("network", simpleName);
                }
            });
        }
    }
}
