/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.view.KeyEvent;
import android.view.View;
import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

public final class RingVolumeKeys {
    private static int lastAction;
    private static long lastEventTime;
    private static int lastKeyCode;
    private static long lastSeenAtMs;
    private static final List<WeakReference<Handler>> HANDLERS = new ArrayList();
    private static String lastSeen = "none yet";

    public interface Handler {
        boolean handleVolumeKey(int i, int i2, int i3);
    }

    private RingVolumeKeys() {
    }

    public static synchronized void register(Handler handler) {
        if (handler == null) {
            return;
        }
        Iterator<WeakReference<Handler>> it = HANDLERS.iterator();
        while (it.hasNext()) {
            if (it.next().get() == handler) {
                return;
            }
        }
        HANDLERS.add(new WeakReference<>(handler));
    }

    static /* synthetic */ boolean lambda$unregister$0(Handler handler, WeakReference weakReference) {
        return weakReference.get() == null || weakReference.get() == handler;
    }

    public static synchronized void unregister(final Handler handler) {
        HANDLERS.removeIf(new Predicate() { // from class: app.control.launcher.RingVolumeKeys$$ExternalSyntheticLambda1
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return RingVolumeKeys.lambda$unregister$0(handler, (WeakReference) obj);
            }
        });
    }

    public static boolean dispatch(KeyEvent keyEvent, String str) {
        return dispatch(keyEvent.getKeyCode(), keyEvent.getAction(), keyEvent.getRepeatCount(), keyEvent.getEventTime(), str);
    }

    public static synchronized boolean dispatch(int i, int i2) {
        return dispatch(i, i2, 0, 0L, "window");
    }

    /* JADX WARN: Code duplicated, block: B:21:0x0028  */
    /* JADX WARN: Multi-variable type inference failed */
    public static synchronized boolean dispatch(int i, int i2, int i3, long j, String str) {
        boolean z;
        String str2;
        if (i != 24 && i != 25) {
            return false;
        }
        // 3.383: volume down while a walkie
        // transmission plays mutes that
        // transmission only (next one unmuted,
        // history still saves). No transmission
        // playing: tuning/volume exactly as
        // before. Covers ring, page, overlay and
        // accessibility volume roads, which all
        // funnel through this dispatch.
        if (i == 25 && i2 == 0
                && LiveAudio379.active()
                && LiveAudio379.muteCurrentSpurt(
                        null)) {
            return true;
        }
        if (j != 0) {
            try {
                if (i == lastKeyCode && i2 == lastAction && j == lastEventTime) {
                    z = true;
                } else {
                    z = false;
                }
            } catch (Throwable th) {
                throw th;
            }
        } else {
            z = false;
        }
        HANDLERS.removeIf(new Predicate() { // from class: app.control.launcher.RingVolumeKeys$$ExternalSyntheticLambda2
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return RingVolumeKeys.lambda$dispatch$1((WeakReference) obj);
            }
        });
        String str3 = i == 24 ? "VOLUME_UP" : "VOLUME_DOWN";
        if (i2 == 0) {
            str2 = "DOWN";
        } else {
            str2 = i2 == 1 ? "UP" : "action" + i2;
        }
        if (z) {
            record(str3 + StringUtils.SPACE + str2 + " via " + str + " -> duplicate copy eaten, handlers=" + HANDLERS.size());
            return true;
        }
        for (int size = HANDLERS.size() - 1; size >= 0; size--) {
            Handler handler = HANDLERS.get(size).get();
            if (handler != null && handler.handleVolumeKey(i, i2, i3)) {
                lastKeyCode = i;
                lastAction = i2;
                lastEventTime = j;
                record(str3 + StringUtils.SPACE + str2 + " repeat=" + i3 + " via " + str + " -> stepped " + handler.getClass().getSimpleName() + ", handlers=" + HANDLERS.size());
                if (i2 == 0 && i3 == 0 && (handler instanceof View)) {
                    OwnLog.log(((View) handler).getContext(), "Volume ring", lastSeen);
                }
                return true;
            }
        }
        record(str3 + StringUtils.SPACE + str2 + " repeat=" + i3 + " via " + str + " -> NOT handled, handlers=" + HANDLERS.size() + " (ring closed, toggle off, or menu not registered)");
        return false;
    }

    static /* synthetic */ boolean lambda$dispatch$1(WeakReference weakReference) {
        return weakReference.get() == null;
    }

    private static void record(String str) {
        lastSeen = str;
        lastSeenAtMs = System.currentTimeMillis();
    }

    public static synchronized int handlerCount() {
        HANDLERS.removeIf(new Predicate() { // from class: app.control.launcher.RingVolumeKeys$$ExternalSyntheticLambda0
            @Override // java.util.function.Predicate
            public final boolean test(Object obj) {
                return RingVolumeKeys.lambda$handlerCount$2((WeakReference) obj);
            }
        });
        return HANDLERS.size();
    }

    static /* synthetic */ boolean lambda$handlerCount$2(WeakReference weakReference) {
        return weakReference.get() == null;
    }

    public static String diagnostic(Context context) {
        boolean zAccessibilityEnabled;
        String str;
        String str2;
        try {
            zAccessibilityEnabled = SetupEnableAll.accessibilityEnabled(context);
        } catch (Exception e) {
            zAccessibilityEnabled = false;
        }
        RecentsKeyService recentsKeyServiceInstance = RecentsKeyService.instance();
        if (recentsKeyServiceInstance == null) {
            str = "service not connected";
        } else {
            try {
                AccessibilityServiceInfo serviceInfo = recentsKeyServiceInstance.getServiceInfo();
                if (serviceInfo == null) {
                    str = "no service info";
                } else if ((serviceInfo.flags & 32) != 0) {
                    str = "key filter ON";
                } else {
                    str = "key filter OFF (toggle accessibility off/on)";
                }
            } catch (Exception e2) {
                str = "service info error";
            }
        }
        boolean z = Prefs.get(context).getBoolean(Prefs.KEY_VOLUME_RING_ON, true);
        if (lastSeenAtMs == 0) {
            str2 = "";
        } else {
            str2 = " at " + new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(lastSeenAtMs));
        }
        String str3 = BooleanUtils.ON;
        String str4 = zAccessibilityEnabled ? BooleanUtils.ON : "OFF";
        if (!z) {
            str3 = "OFF";
        }
        return "Accessibility " + str4 + " · " + str + " · toggle " + str3 + " · menus registered " + handlerCount() + " · last volume key: " + lastSeen + str2;
    }
}
