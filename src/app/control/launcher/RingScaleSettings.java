/* M1 provenance: exact-patch-java. Verbatim from patches/src/RingScaleSettings.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.widget.LinearLayout;

/**
 * Settings hook (smali, after the original "Tilt to
 * rotate ring" switch): adds the single reworked
 * Ring section (3.205, Tim: no duplicate ring
 * rotation / zoom settings). Ring size/zoom,
 * rotation sensitivity, pressure sensitivity and
 * calibration all live in RingZoom.addSettingsRows
 * now; this class only forwards so the existing
 * smali hook keeps working.
 */
public final class RingScaleSettings {

    private RingScaleSettings() {}

    public static void addRow(final Activity activity,
                              LinearLayout card) {
        if (activity == null || card == null) return;
        try {
            RingZoom.addSettingsRows(activity, card);
        } catch (Throwable ignored) {
            // Settings must open even if the Ring
            // section fails to build (3.153 hardening).
        }
    }
}
