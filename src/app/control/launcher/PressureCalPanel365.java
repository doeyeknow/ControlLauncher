package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 3.365: pressure calibration readout contained
 * in the Finder Settings pane (panel mechanism
 * wraps this in a bounded ScrollView inside the
 * category card), replacing the huge transparent
 * AlertDialog overlay over Finder. Current direct
 * wording: crossing 25/50/75/100 moves instantly,
 * no 1s wait on any road.
 * Marker: pressure-cal-contained-3.365
 */
public class PressureCalPanel365 extends LinearLayout {
    public PressureCalPanel365(final Context activity) {
        super(activity);
        setOrientation(VERTICAL);
        int pad = Math.round(12f * activity.getResources()
                .getDisplayMetrics().density);
        setPadding(pad, pad, pad, pad);
        TextView title = new TextView(activity);
        title.setText("Pressure calibration 3.366");
        title.setTextColor(Color.WHITE);
        title.setTextSize(16f);
        addView(title);
        TextView body = new TextView(activity);
        body.setText(RingZoom.calibrationReadout305(
                activity, Float.NaN)
                + "\n\nNew measurement entering each"
                + " submenu; +0.02 hPa enters next"
                + " (raising lowers hPa), reverse"
                + " -0.02 exits.");
        body.setTextColor(Color.WHITE);
        body.setTextSize(13f);
        addView(body);
        Button calibrate = new Button(activity);
        calibrate.setText("Calibrate");
        calibrate.setOnClickListener(v -> {
            try {
                activity.startActivity(new Intent(activity,
                        CalibrationActivity.class));
            } catch (Throwable ignored) {
            }
        });
        addView(calibrate);
        StartupGuard.breadcrumb(activity,
                "pressure-cal-contained-3.366");
    }
}
