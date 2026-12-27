/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import org.apache.commons.compress.harmony.pack200.PackingOptions;

public final class GripSensorRing {
    private static final long INITIAL_EVENT_BASELINE_MS = 350;
    public static final String SAMSUNG_GRIP_STRING_TYPE = "com.samsung.sensor.grip";
    public static final int SAMSUNG_GRIP_TYPE = 65560;
    private static final long TRIGGER_DEBOUNCE_MS = 300;
    private static volatile Sensor cachedSensor;
    private static final AtomicInteger liveListeners = new AtomicInteger();

    private GripSensorRing() {
    }

    public static int liveListenerCount() {
        return liveListeners.get();
    }

    public static Sensor findSensor(Context context) {
        Sensor sensor = cachedSensor;
        if (sensor != null) {
            return sensor;
        }
        if (context == null) {
            return null;
        }
        try {
            SensorManager sensorManager = (SensorManager) context.getApplicationContext().getSystemService("sensor");
            if (sensorManager == null) {
                return null;
            }
            int i = 0;
            Sensor sensor2 = null;
            for (Sensor sensor3 : sensorManager.getSensorList(-1)) {
                int iScore = score(sensor3);
                if (iScore > i) {
                    sensor2 = sensor3;
                    i = iScore;
                }
            }
            if (i <= 0) {
                return null;
            }
            cachedSensor = sensor2;
            return sensor2;
        } catch (Throwable th) {
            return null;
        }
    }

    public static Sensor findDisplaySensor(Context context) {
        if (context == null) {
            return null;
        }
        try {
            SensorManager sensorManager = (SensorManager) context.getApplicationContext().getSystemService("sensor");
            if (sensorManager == null) {
                return null;
            }
            int i = 0;
            Sensor sensor = null;
            for (Sensor sensor2 : sensorManager.getSensorList(-1)) {
                int iScore = score(sensor2);
                if (iScore > 0) {
                    try {
                        if (sensor2.isWakeUpSensor()) {
                            iScore += 25;
                        }
                    } catch (Throwable th) {
                    }
                    if (iScore > i) {
                        sensor = sensor2;
                        i = iScore;
                    }
                }
            }
            if (i > 0) {
                return sensor;
            }
            return null;
        } catch (Throwable th2) {
            return null;
        }
    }

    public static boolean isWakeUpSensor(Sensor sensor) {
        if (sensor != null) {
            try {
                return sensor.isWakeUpSensor();
            } catch (Throwable th) {
                return false;
            }
        }
        return false;
    }

    private static int score(Sensor sensor) {
        String strLower;
        int i = 0;
        if (sensor == null) {
            return 0;
        }
        String strLower2 = lower(sensor.getName());
        String strLower3 = lower(sensor.getVendor());
        try {
            strLower = lower(sensor.getStringType());
        } catch (Throwable th) {
            strLower = "";
        }
        if (strLower.contains("reset") || strLower.contains("notifier") || strLower.contains("notifer") || strLower.endsWith(" sub") || strLower.endsWith(" wifi") || strLower2.contains("notifier") || strLower2.contains("notifer") || strLower2.contains(" for sub") || strLower2.contains(" for wifi") || strLower2.endsWith("_sub") || strLower2.endsWith("_wifi")) {
            return 0;
        }
        if (SAMSUNG_GRIP_STRING_TYPE.equals(strLower)) {
            i = 100;
        } else if (sensor.getType() == 65560 && strLower2.contains("grip")) {
            i = 90;
        } else if (strLower2.contains("grip sensor")) {
            i = (strLower3.contains("semtech") || strLower3.contains("samsung") || strLower3.contains("abov") || strLower3.contains("imagis") || strLower3.contains("coreriver")) ? 80 : 70;
        } else if (strLower2.equals("grip")) {
            i = 60;
        }
        if (i > 0) {
            try {
                return sensor.isWakeUpSensor() ? i - 5 : i;
            } catch (Throwable th2) {
                return i;
            }
        }
        return i;
    }

    private static String lower(String str) {
        return str == null ? "" : str.toLowerCase(Locale.US).trim();
    }

    public static boolean enabled(Context context) {
        if (context == null) {
            return false;
        }
        try {
            return Prefs.get(context).getBoolean(Prefs.KEY_GRIP_RING_ON, false);
        } catch (Throwable th) {
            return false;
        }
    }

    public static void setEnabled(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_GRIP_RING_ON, z).apply();
        } catch (Throwable th) {
        }
    }

    public static String statusLine(Context context) {
        String str;
        Sensor sensorFindSensor = findSensor(context);
        if (sensorFindSensor == null) {
            return "No grip sensor found on this device";
        }
        StringBuilder sb = new StringBuilder("Grip sensor found: ");
        sb.append(sensorFindSensor.getName());
        String vendor = sensorFindSensor.getVendor();
        if (vendor != null && !vendor.trim().isEmpty()) {
            sb.append(" · ").append(vendor.trim());
        }
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_GRIP_LAST_VALUES, null);
            int i = Prefs.get(context).getInt(Prefs.KEY_GRIP_LAST_STATE, -1);
            if (string != null && !string.isEmpty()) {
                sb.append(" · values").append(string);
                if (i == 1) {
                    sb.append(" (gripped)");
                } else if (i == 0) {
                    sb.append(" (released)");
                }
            } else if (Prefs.get(context).contains(Prefs.KEY_GRIP_LAST_VALUE)) {
                float f = Prefs.get(context).getFloat(Prefs.KEY_GRIP_LAST_VALUE, Float.NaN);
                if (!Float.isNaN(f)) {
                    sb.append(" · last value ").append(formatValue(f));
                    if (i == 1) {
                        sb.append(" (gripped)");
                    } else if (i == 0) {
                        sb.append(" (released)");
                    }
                }
            }
            if (Prefs.get(context).contains(Prefs.KEY_GRIP_LAST_EVENT_AGE_MS)) {
                sb.append(" · event age ").append(Prefs.get(context).getLong(Prefs.KEY_GRIP_LAST_EVENT_AGE_MS, 0L)).append(" ms");
            }
            sb.append(" · max range ").append(formatValue(sensorFindSensor.getMaximumRange())).append(" · resolution ").append(formatValue(sensorFindSensor.getResolution())).append(" · min delay ").append(sensorFindSensor.getMinDelay()).append(" µs").append(" · ").append(reportingModeName(sensorFindSensor));
            if (isWakeUpSensor(sensorFindSensor)) {
                str = " · wake-up sensor";
            } else {
                str = " · non-wake-up sensor";
            }
            sb.append(str);
            long j = Prefs.get(context).getLong(Prefs.KEY_GRIP_LAST_EVENT_AT, 0L);
            if (j > 0) {
                sb.append(" · last event ").append(new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(j))).append(" (").append(Math.max(0L, (System.currentTimeMillis() - j) / 1000)).append("s ago)");
            } else {
                sb.append(" · no grip event received yet");
            }
            sb.append(" · listeners live: ").append(liveListeners.get());
            if (Prefs.get(context).contains(Prefs.KEY_GRIP_LISTENER_OK) && !Prefs.get(context).getBoolean(Prefs.KEY_GRIP_LISTENER_OK, true)) {
                sb.append(" · Android refused the listener");
            }
        } catch (Throwable th) {
        }
        return sb.toString();
    }

    private static String reportingModeName(Sensor sensor) {
        try {
            switch (sensor.getReportingMode()) {
                case 0:
                    return "continuous";
                case 1:
                    return "on-change";
                case 2:
                    return "one-shot";
                case 3:
                    return "special-trigger";
                default:
                    return "mode " + sensor.getReportingMode();
            }
        } catch (Throwable th) {
            return "mode unknown";
        }
        // M2: jadx left a stray unreachable return here; every switch arm returns.
    }

    static String formatValues(float[] fArr) {
        if (fArr == null) {
            return "[0] = []";
        }
        StringBuilder sb = new StringBuilder();
        sb.append('[').append(fArr.length).append("] = [");
        for (int i = 0; i < fArr.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(formatValue(fArr[i]));
        }
        return sb.append(']').toString();
    }

    private static String formatValue(float f) {
        double d = f;
        if (d == Math.rint(d)) {
            return String.valueOf((long) f);
        }
        return String.format(Locale.US, "%.2f", Float.valueOf(f));
    }

    static Boolean classify(Sensor sensor, float f) {
        float maximumRange;
        if (Float.isNaN(f) || Float.isInfinite(f)) {
            return null;
        }
        if (sensor != null) {
            try {
                maximumRange = sensor.getMaximumRange();
            } catch (Throwable th) {
                maximumRange = 0.0f;
            }
        } else {
            maximumRange = 0.0f;
        }
        if (maximumRange <= SkyCycle.ICE_SOLID_C) {
            if (f >= 0.5f) {
                return Boolean.TRUE;
            }
            if (f <= 0.1f) {
                return Boolean.FALSE;
            }
            return null;
        }
        float f2 = f / maximumRange;
        if (f2 >= 0.5f) {
            return Boolean.TRUE;
        }
        if (f2 <= 0.2f) {
            return Boolean.FALSE;
        }
        return null;
    }

    public static final class Controller implements SensorEventListener {
        private final Context appContext;
        private Boolean gripped;
        private long lastTriggerMs;
        private final Handler mainHandler;
        private SensorManager manager;
        private final Runnable onGrip;
        private final Runnable onRelease;
        private final Consumer<Boolean> onState;
        private final Consumer<String> onStatus;
        private final boolean preferWakeUpSensor;
        private volatile boolean registered;
        private long registeredAtMs;
        private Sensor sensor;
        private HandlerThread sensorThread;

        public Controller(Context context, Runnable runnable, Consumer<String> consumer) {
            this(context, runnable, null, consumer);
        }

        public Controller(Context context, Runnable runnable, Runnable runnable2, Consumer<String> consumer) {
            this(context, runnable, runnable2, consumer, null, false);
        }

        public Controller(Context context, Runnable runnable, Runnable runnable2, Consumer<Boolean> consumer, boolean z) {
            this(context, runnable, runnable2, null, consumer, z);
        }

        private Controller(Context context, Runnable runnable, Runnable runnable2, Consumer<String> consumer, Consumer<Boolean> consumer2, boolean z) {
            this.mainHandler = new Handler(Looper.getMainLooper());
            this.appContext = context == null ? null : context.getApplicationContext();
            this.onGrip = runnable;
            this.onRelease = runnable2;
            this.onStatus = consumer;
            this.onState = consumer2;
            this.preferWakeUpSensor = z;
        }

        public boolean start(boolean z) {
            Sensor sensorFindSensor;
            if (this.registered) {
                return true;
            }
            if (this.appContext == null) {
                return false;
            }
            if (z && !GripSensorRing.enabled(this.appContext)) {
                return false;
            }
            if (this.preferWakeUpSensor) {
                sensorFindSensor = GripSensorRing.findDisplaySensor(this.appContext);
            } else {
                sensorFindSensor = GripSensorRing.findSensor(this.appContext);
            }
            this.sensor = sensorFindSensor;
            if (this.sensor == null) {
                return false;
            }
            try {
                this.manager = (SensorManager) this.appContext.getSystemService("sensor");
                if (this.manager == null) {
                    return false;
                }
                this.gripped = null;
                this.registeredAtMs = SystemClock.elapsedRealtime();
                this.sensorThread = new HandlerThread("grip-sensor");
                this.sensorThread.start();
                this.registered = this.manager.registerListener(this, this.sensor, 0, 0, new Handler(this.sensorThread.getLooper()));
                recordListenerOk(this.registered);
                if (this.registered) {
                    GripSensorRing.liveListeners.incrementAndGet();
                }
                if (!this.registered) {
                    stopThread();
                    this.manager = null;
                    this.sensor = null;
                }
                return this.registered;
            } catch (Throwable th) {
                this.registered = false;
                stopThread();
                this.manager = null;
                this.sensor = null;
                recordListenerOk(false);
                return false;
            }
        }

        public void stop() {
            if (this.registered) {
                GripSensorRing.liveListeners.updateAndGet(new IntUnaryOperator() { // from class: app.control.launcher.GripSensorRing$Controller$$ExternalSyntheticLambda3
                    @Override // java.util.function.IntUnaryOperator
                    public final int applyAsInt(int i) {
                        return Math.max(0, i - 1);
                    }
                });
            }
            this.registered = false;
            if (this.manager != null) {
                try {
                    this.manager.unregisterListener(this);
                } catch (Throwable th) {
                }
            }
            stopThread();
            this.manager = null;
            this.sensor = null;
            this.gripped = null;
        }

        private void stopThread() {
            if (this.sensorThread != null) {
                try {
                    this.sensorThread.quitSafely();
                } catch (Throwable th) {
                }
                this.sensorThread = null;
            }
        }

        public boolean isRegistered() {
            return this.registered;
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (!this.registered || sensorEvent == null || sensorEvent.values == null || sensorEvent.values.length == 0) {
                return;
            }
            long jElapsedRealtime = SystemClock.elapsedRealtime();
            Boolean boolClassify = GripSensorRing.classify(sensorEvent.sensor, sensorEvent.values[0]);
            if (boolClassify != null) {
                if (this.gripped == null) {
                    this.gripped = boolClassify;
                    notifyState(boolClassify.booleanValue());
                    if (boolClassify.booleanValue() && jElapsedRealtime - this.registeredAtMs > GripSensorRing.INITIAL_EVENT_BASELINE_MS) {
                        trigger(jElapsedRealtime);
                    }
                } else if (!boolClassify.equals(this.gripped)) {
                    this.gripped = boolClassify;
                    notifyState(boolClassify.booleanValue());
                    if (boolClassify.booleanValue()) {
                        trigger(jElapsedRealtime);
                    } else {
                        release();
                    }
                }
            }
            recordValue(sensorEvent, boolClassify);
            notifyStatus();
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }

        private void notifyState(final boolean z) {
            if (this.onState == null) {
                return;
            }
            this.mainHandler.post(new Runnable() { // from class: app.control.launcher.GripSensorRing$Controller$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    Controller.this.lambda$notifyState$1(z);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$notifyState$1(boolean z) {
            try {
                this.onState.accept(Boolean.valueOf(z));
            } catch (Throwable th) {
            }
        }

        private void trigger(long j) {
            if (this.onGrip != null && j - this.lastTriggerMs >= GripSensorRing.TRIGGER_DEBOUNCE_MS) {
                this.lastTriggerMs = j;
                this.mainHandler.post(new Runnable() { // from class: app.control.launcher.GripSensorRing$Controller$$ExternalSyntheticLambda4
                    @Override // java.lang.Runnable
                    public final void run() {
                        Controller.this.lambda$trigger$2();
                    }
                });
            }
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$trigger$2() {
            try {
                this.onGrip.run();
            } catch (Throwable th) {
            }
        }

        private void release() {
            if (this.onRelease == null) {
                return;
            }
            this.mainHandler.post(new Runnable() { // from class: app.control.launcher.GripSensorRing$Controller$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    Controller.this.lambda$release$3();
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$release$3() {
            try {
                this.onRelease.run();
            } catch (Throwable th) {
            }
        }

        private void recordValue(SensorEvent sensorEvent, Boolean bool) {
            try {
                SharedPreferences.Editor editorPutLong = Prefs.get(this.appContext).edit().putFloat(Prefs.KEY_GRIP_LAST_VALUE, sensorEvent.values[0]).putString(Prefs.KEY_GRIP_LAST_VALUES, GripSensorRing.formatValues(sensorEvent.values)).putLong(Prefs.KEY_GRIP_LAST_EVENT_AGE_MS, Math.max(0L, (SystemClock.elapsedRealtimeNanos() - sensorEvent.timestamp) / PackingOptions.SEGMENT_LIMIT)).putLong(Prefs.KEY_GRIP_LAST_EVENT_AT, System.currentTimeMillis());
                if (bool != null) {
                    editorPutLong.putInt(Prefs.KEY_GRIP_LAST_STATE, bool.booleanValue() ? 1 : 0);
                }
                editorPutLong.apply();
            } catch (Throwable th) {
            }
        }

        private void recordListenerOk(boolean z) {
            try {
                Prefs.get(this.appContext).edit().putBoolean(Prefs.KEY_GRIP_LISTENER_OK, z).apply();
            } catch (Throwable th) {
            }
        }

        private void notifyStatus() {
            if (this.onStatus == null) {
                return;
            }
            final String strStatusLine = GripSensorRing.statusLine(this.appContext);
            this.mainHandler.post(new Runnable() { // from class: app.control.launcher.GripSensorRing$Controller$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    Controller.this.lambda$notifyStatus$4(strStatusLine);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$notifyStatus$4(String str) {
            try {
                this.onStatus.accept(str);
            } catch (Throwable th) {
            }
        }
    }
}
