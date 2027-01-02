package app.control.launcher;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * 3.348 (Tim): the ring combines sensors to move in/out of
 * menus — each sensor used for depth enter/back gets its
 * own enable/disable toggle, including a barometric-
 * pressure-only option. Toggles gate only the depth
 * decision inputs in HeightFusion; tilt rotation,
 * perspective and Location zoom keep their sensors.
 * Proximity never blends into main-ring depth (3.208 pin
 * fault) and has no depth toggle. Calibration, the
 * entry+1.5s baseline and the 2s pressure-back hold are
 * preserved. Marker: depth-sensors-3.348
 */
public final class DepthSensors348 {

    public static final String MARKER = "depth-sensors-3.348";
    public static final String PREF_BARO =
            "depth_sensor_barometer_348";
    public static final String PREF_GRAVITY =
            "depth_sensor_gravity_348";
    public static final String PREF_GYRO =
            "depth_sensor_gyroscope_348";
    public static final String PREF_ACCEL =
            "depth_sensor_accelerometer_348";
    public static final String PREF_PITCH =
            "depth_sensor_pitch_348";
    public static final String PREF_PRESET =
            "depth_sensor_preset_348";

    private DepthSensors348() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("control_prefs", 0);
    }

    private static boolean on(Context c, String key) {
        try {
            return c == null || prefs(c).getBoolean(key, true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static boolean barometer(Context c) {
        return on(c, PREF_BARO);
    }

    public static boolean gravity(Context c) {
        return on(c, PREF_GRAVITY);
    }

    public static boolean gyroscope(Context c) {
        return on(c, PREF_GYRO);
    }

    public static boolean accelerometer(Context c) {
        return on(c, PREF_ACCEL);
    }

    public static boolean pitchProxy(Context c) {
        return on(c, PREF_PITCH);
    }

    /** Barometer-only preset: pressure decides depth alone. */
    public static void applyBarometerOnly(Context c) {
        try {
            prefs(c).edit()
                    .putBoolean(PREF_BARO, true)
                    .putBoolean(PREF_GRAVITY, false)
                    .putBoolean(PREF_GYRO, false)
                    .putBoolean(PREF_ACCEL, false)
                    .putBoolean(PREF_PITCH, false)
                    .putString(PREF_PRESET, "barometer-only")
                    .apply();
            StartupGuard.breadcrumb(c, MARKER
                    + " preset=barometer-only");
        } catch (Throwable ignored) {
        }
    }

    /** All depth sensors back on (combined fusion). */
    public static void applyCombined(Context c) {
        try {
            prefs(c).edit()
                    .putBoolean(PREF_BARO, true)
                    .putBoolean(PREF_GRAVITY, true)
                    .putBoolean(PREF_GYRO, true)
                    .putBoolean(PREF_ACCEL, true)
                    .putBoolean(PREF_PITCH, true)
                    .putString(PREF_PRESET, "combined")
                    .apply();
            StartupGuard.breadcrumb(c, MARKER
                    + " preset=combined");
        } catch (Throwable ignored) {
        }
    }

    public static boolean barometerOnly(Context c) {
        return barometer(c) && !gravity(c) && !gyroscope(c)
                && !accelerometer(c) && !pitchProxy(c);
    }

    /** Configure a HeightFusion from the toggles. */
    public static void applyTo(Context c, HeightFusion h) {
        if (h == null) return;
        h.useBarometer = barometer(c);
        h.useGravity = gravity(c);
        h.useGyroscope = gyroscope(c);
        h.useAccelerometer = accelerometer(c);
        h.usePitchProxy = pitchProxy(c);
    }

    /** Diagnostics: active depth sensors + fusion weights. */
    public static String diagnostics(Context c) {
        StringBuilder sb = new StringBuilder(MARKER);
        sb.append(" active=");
        boolean any = false;
        if (barometer(c)) { sb.append("barometer "); any = true; }
        if (gravity(c)) { sb.append("gravity "); any = true; }
        if (gyroscope(c)) { sb.append("gyroscope "); any = true; }
        if (accelerometer(c)) {
            sb.append("accelerometer ");
            any = true;
        }
        if (pitchProxy(c)) {
            sb.append("pitch-proxy ");
            any = true;
        }
        if (!any) sb.append("none (depth enter/back off) ");
        sb.append("proximity=never-depth");
        try {
            RingZoom.MotionFusion f = RingZoom.motionFusion(c);
            sb.append(" weights pressure=")
                    .append(f.wPressure)
                    .append(" tilt=").append(f.wTilt)
                    .append(" prox=").append(f.wProx)
                    .append(" (prox weight unused in main ring)");
        } catch (Throwable ignored) {
        }
        if (barometerOnly(c)) {
            sb.append(" preset=barometer-only");
        }
        return sb.toString();
    }
}
