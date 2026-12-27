/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

public final class TiltRing {
    private static final long CALIBRATE_MS = 100;
    private static volatile boolean cachedIsGravity;
    private static volatile Sensor cachedSensor;

    public interface Listener {
        void onTilt(double d, double d2);
    }

    private TiltRing() {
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
            Sensor defaultSensor = sensorManager.getDefaultSensor(9);
            boolean z = defaultSensor != null;
            if (defaultSensor == null) {
                defaultSensor = sensorManager.getDefaultSensor(1);
            }
            if (defaultSensor != null) {
                cachedIsGravity = z;
                cachedSensor = defaultSensor;
            }
            return defaultSensor;
        } catch (Throwable th) {
            return null;
        }
    }

    public static boolean usesGravitySensor(Context context) {
        return findSensor(context) != null && cachedIsGravity;
    }

    public static boolean enabled(Context context) {
        boolean z = false;
        if (context == null) {
            return false;
        }
        try {
            z = true;
            return Prefs.get(context).getBoolean(Prefs.KEY_TILT_RING_ON, true);
        } catch (Throwable th) {
            return z;
        }
    }

    public static void setEnabled(Context context, boolean z) {
        try {
            Prefs.get(context).edit().putBoolean(Prefs.KEY_TILT_RING_ON, z).apply();
        } catch (Throwable th) {
        }
    }

    public static String statusLine(Context context) {
        String str;
        Sensor sensorFindSensor = findSensor(context);
        if (sensorFindSensor == null) {
            return "No accelerometer or gravity sensor found on this device";
        }
        String str2 = cachedIsGravity ? "gravity sensor" : "accelerometer";
        String name = sensorFindSensor.getName();
        if (name == null || name.trim().isEmpty()) {
            str = "";
        } else {
            str = " · " + name.trim();
        }
        return "Tilt sensor: " + str2 + str;
    }

    public static final class Controller implements SensorEventListener {
        private final Context appContext;
        private int calibrateCount;
        private double calibratePitchSum;
        private long calibrateStartMs;
        private boolean calibrating;
        private double fx;
        private double fy;
        private double fz;
        private boolean gravity;
        private boolean haveVector;
        private final Listener listener;
        private SensorManager manager;
        private double neutralPitchDeg;
        private double lastPitchDeg;
        private boolean havePitch;
        private boolean paused;
        private boolean running;
        private Sensor sensor;
        private double smoothedSpeed;
        private final Handler mainHandler = new Handler(Looper.getMainLooper());
        private long lastEventMs = -1;

        public Controller(Context context, Listener listener) {
            this.appContext = context.getApplicationContext();
            this.listener = listener;
        }

        public void start() {
            if (this.running) {
                // 3.336: start on an already
                // running controller must
                // unpause (stuck-paused tilt).
                this.paused = false;
                return;
            }
            if (TiltRing.enabled(this.appContext)) {
                this.sensor = TiltRing.findSensor(this.appContext);
                if (this.sensor == null) {
                    return;
                }
                this.gravity = TiltRing.cachedIsGravity;
                try {
                    this.manager = (SensorManager) this.appContext.getSystemService("sensor");
                    if (this.manager == null) {
                        return;
                    } else {
                        this.running = this.manager.registerListener(this, this.sensor, 1, this.mainHandler);
                    }
                } catch (Throwable th) {
                    this.running = false;
                }
                if (this.running) {
                    this.paused = false;
                    recalibrate();
                }
            }
        }

        public void stop() {
            if (this.running && this.manager != null) {
                try {
                    this.manager.unregisterListener(this);
                } catch (Throwable th) {
                }
            }
            this.running = false;
            this.paused = false;
            this.smoothedSpeed = 0.0d;
            this.haveVector = false;
            this.lastEventMs = -1L;
        }

        public boolean isRunning() {
            return this.running;
        }

        public void pause() {
            this.paused = true;
            this.smoothedSpeed = 0.0d;
        }

        public void resume() {
            if (!this.running) {
                start();
            } else {
                this.paused = false;
            }
        }

        /** 3.335 (Tim): volume override
         *  release re-baseline. Neutral
         *  pitch is recaptured from the
         *  current hold so tilt resumes
         *  from zero speed at the current
         *  angle -- no jump/fight after
         *  volume rotation. */
        public void rebaseline335() {
            this.smoothedSpeed = 0.0d;
            if (!this.running) {
                start();
                return;
            }
            // 3.336: instant re-baseline from
            // last pitch; the old 600ms
            // stillness recalibration left
            // tilt dead after volume use.
            if (this.havePitch) {
                this.neutralPitchDeg = this.lastPitchDeg;
                this.calibrating = false;
            } else {
                recalibrate();
            }
            this.paused = false;
        }

        private void recalibrate() {
            this.calibrating = true;
            this.calibrateStartMs = SystemClock.uptimeMillis();
            this.calibratePitchSum = 0.0d;
            this.calibrateCount = 0;
            this.smoothedSpeed = 0.0d;
            this.haveVector = false;
            this.lastEventMs = -1L;
        }

        @Override // android.hardware.SensorEventListener
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (!this.running || sensorEvent == null || sensorEvent.values == null || sensorEvent.values.length < 3) {
                return;
            }
            long jUptimeMillis = SystemClock.uptimeMillis();
            double dMax = this.lastEventMs < 0 ? 0.02d : Math.max(0.001d, Math.min(0.05d, (jUptimeMillis - this.lastEventMs) / 1000.0d));
            this.lastEventMs = jUptimeMillis;
            double d = dMax / ((this.gravity ? 0.09d : 0.16d) + dMax);
            if (!this.haveVector) {
                this.fx = sensorEvent.values[0];
                this.fy = sensorEvent.values[1];
                this.fz = sensorEvent.values[2];
                this.haveVector = true;
            } else {
                this.fx += (((double) sensorEvent.values[0]) - this.fx) * d;
                this.fy += (((double) sensorEvent.values[1]) - this.fy) * d;
                this.fz += d * (((double) sensorEvent.values[2]) - this.fz);
            }
            double dPitchDegrees = RingMath.pitchDegrees(this.fx, this.fy, this.fz);
            this.lastPitchDeg = dPitchDegrees;
            this.havePitch = true;
            if (!this.calibrating) {
                if (this.paused) {
                    return;
                }
                double dTiltAbsoluteSpeed = RingZoom.tiltAbsoluteSpeed(dPitchDegrees - this.neutralPitchDeg, dMax, this.appContext);
                this.smoothedSpeed += (dMax / (0.1d + dMax)) * (dTiltAbsoluteSpeed - this.smoothedSpeed);
                if (dTiltAbsoluteSpeed == 0.0d && Math.abs(this.smoothedSpeed) < 0.05d) {
                    this.smoothedSpeed = 0.0d;
                }
                if (this.listener != null) {
                    this.listener.onTilt(this.smoothedSpeed, dMax);
                    return;
                }
                return;
            }
            // 3.336: stillness preferred but
            // hard 900ms deadline -- tilting
            // during calibration must not
            // leave tilt dead forever.
            if (jUptimeMillis - this.calibrateStartMs < 900
                    && RingZoom.tiltBaselineMoving261(dPitchDegrees, jUptimeMillis)) {
                this.calibratePitchSum = 0.0d;
                this.calibrateCount = 0;
                this.calibrateStartMs = jUptimeMillis - 300;
                return;
            }
            this.calibratePitchSum += dPitchDegrees;
            this.calibrateCount++;
            if ((jUptimeMillis - this.calibrateStartMs >= 600 || jUptimeMillis - this.calibrateStartMs >= 900) && this.calibrateCount > 0) {
                this.neutralPitchDeg = this.calibratePitchSum / ((double) this.calibrateCount);
                this.calibrating = false;
            }
        }

        @Override // android.hardware.SensorEventListener
        public void onAccuracyChanged(Sensor sensor, int i) {
        }
    }
}
