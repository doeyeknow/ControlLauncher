/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Calendar;
import java.util.Locale;
import org.apache.commons.lang3.StringUtils;

public class SkyGuideActivity extends ThemedActivity {
    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Ui.BG);
        LinearLayout linearLayoutColumn = Ui.column(this);
        int iDp = Ui.dp(this, 20.0f);
        linearLayoutColumn.setPadding(iDp, Ui.dp(this, 20.0f), iDp, Ui.dp(this, 24.0f));
        scrollView.addView(linearLayoutColumn);
        setContentView(scrollView);
        linearLayoutColumn.addView(Ui.settingsBackButton(this), Ui.wrap(0, 0, 0, 12, this));
        linearLayoutColumn.addView(Ui.screenTitle(this, "How the sky works"));
        linearLayoutColumn.addView(Ui.body(this, "The background is a clock and a window. The sun and moon travel low across the bottom of the screen, over a mountain range and a lake that reflects their light, change size, and the sky changes color — all by the time of day, so a glance at the background tells you roughly what time it is. When weather is available, the real weather outside shows in the scene too."));
        final long[] jArr = {0};
        final View view = new View(this) { // from class: app.control.launcher.SkyGuideActivity.1
            @Override // android.view.View
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                try {
                    SignalGrass.ensureFresh(SkyGuideActivity.this);
                    SkyCycle.draw(canvas, getWidth(), getHeight(), System.currentTimeMillis(), SkyWeather.current(SkyGuideActivity.this), jArr[0], Backgrounds.hourArcEnabled(SkyGuideActivity.this), true, SignalGrass.currentScale(), null, Backgrounds.tempMountainsEnabled(SkyGuideActivity.this), SkyLandmark.currentId(SkyGuideActivity.this));
                } catch (Throwable th) {
                    canvas.drawColor(Ui.BG);
                }
            }
        };
        linearLayoutColumn.addView(view, new LinearLayout.LayoutParams(-1, Ui.dp(this, 180.0f)));
        linearLayoutColumn.addView(Ui.body(this, SkyCycle.describeNow(System.currentTimeMillis())));
        final TextView textViewBody = Ui.body(this, SkyWeather.describe(this));
        linearLayoutColumn.addView(textViewBody);
        final TextView textViewBody2 = Ui.body(this, SkyCycle.describeTempScene(this, SkyWeather.current(this), Backgrounds.tempMountainsEnabled(this)) + StringUtils.LF + SkyCycle.describeSeason(System.currentTimeMillis()));
        linearLayoutColumn.addView(textViewBody2);
        final TextView textViewBody3 = Ui.body(this, SkyLandmark.describe(this));
        linearLayoutColumn.addView(textViewBody3);
        SkyLandmark.pollOnUnlock(this, new Runnable() { // from class: app.control.launcher.SkyGuideActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SkyGuideActivity.this.lambda$onCreate$1(textViewBody3, view);
            }
        });
        SkyWeather.ensureFresh(this, new Runnable() { // from class: app.control.launcher.SkyGuideActivity$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                SkyGuideActivity.this.lambda$onCreate$3(textViewBody, textViewBody2, view);
            }
        });
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Position tells the hour"));
        linearLayoutColumn.addView(Ui.body(this, "The sun and moon stay low, towards the bottom of the screen, travelling a shallow arc over the mountains and the lake. The sun rises on the left at 6am, reaches the middle of its arc at midday, and sets on the right at 6pm. Then the moon takes the same low path: up at 6pm, middle at midnight, down at 6am. Halfway across means midday or midnight; on the left means morning or evening has just started; on the right means it is nearly over. At the very start and end the body dips behind the mountain peaks, the way the real sun and moon do."));
        linearLayoutColumn.addView(Ui.body(this, "If you want the path marked out, turn on \"Hour arc\" in Settings → Themes, under the Sun & moon cycle switch: the arc is drawn over the mountains with a tick and label for each hour, the current hour stands out, and where the sun or moon sits between two ticks is the minutes. You can also hide the home clock and date there and let the sky tell the time."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Mountains, lake, reflection"));
        linearLayoutColumn.addView(Ui.body(this, "Below the sky is a mountain range — a hazy far range with snow on its highest peaks, and a darker range in front — and below that, a lake fills the bottom of the screen. The sun's or moon's light reflects on the water in a shimmering column under wherever the body is, broken up by ripples that expand across the surface, so the reflection moves like real light on real water. The mountains take their tint from the hour's sky color, and the lake water is tinted by your theme's accent color, blended with the hour color — change the theme and the water changes with it, while dawn stays warm and night water stays dark. The scene is alive, too: songbirds flutter past in a flock, geese cross in a V, a heron glides low over the water, a hawk soars in slow circles; dragonflies dart over the lake, butterflies and bees work the shore grass; trout, bass and catfish leap, dolphins arc, seals pop up and porpoise, an alligator glides through with just its eyes and back showing — and very rarely, a whale breaches. Pine trees dress the slopes and shore, reeds and grass fringe the water, and lily pads with frogs drift slowly across the lake, wandering with the wind. A log floating across means a new message just arrived, with the person's name written in the wood of the log itself. One log per thread: more messages in the same thread update that log and raise its red count badge instead of floating another. Touch and hold the log to read the message in the wood; tap it or let go and a card pops up in the middle of the screen with the message and a reply box. Slide your finger off to cancel and let it float on. When it's windy where you are, the grass and trees move more, because the sway follows the real wind; and the grass grows taller with stronger signal and shorter with weaker, while the lily flowers grow bigger and more pads bloom as the signal strengthens — right now it reads " + SignalGrass.label() + ". The animation only runs while the home screen is actually showing, and it pauses for power saver or reduced-motion settings, leaving a still scene."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Temperature: mountains and ice"));
        linearLayoutColumn.addView(Ui.body(this, "The mountains are generated from the temperature outside: the colder it is, the smaller they stand — 55% of full height at " + Backgrounds.formatTemp(this, -10.0f) + " or colder, growing smoothly to full height at " + Backgrounds.formatTemp(this, 30.0f) + " or warmer, with more snow on the peaks when it is cold. Turn it off with \"Mountains follow temperature\" in Settings → Themes. And when it is near freezing the lake turns to ice: edges first starting around " + Backgrounds.formatTemp(this, 3.0f) + ", solid at " + Backgrounds.formatTemp(this, SkyCycle.ICE_SOLID_C) + " or below — pale frosted ice with cracks, no reflection, no ripples, no fish leaps, and the lily pads and frogs dormant until it melts. Changes glide over a few seconds instead of jumping. With no temperature reading, mountains are full height and the lake is open. Temperatures show in " + (Backgrounds.fahrenheitEnabled(this) ? "Fahrenheit" : "Celsius") + " — switch units with \"Weather in Fahrenheit\" in Settings → Themes."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Scene stats: assign the levels"));
        SceneStats.pollOnce(this);
        linearLayoutColumn.addView(Ui.body(this, "Every level in the scene can be assigned to a phone stat in Settings → Themes → Scene stats: grass height, lake level and ice, mountain height and snowline, tree fullness, flower density, sun and moon size, stars density, wildlife activity, cloud cover, and ripple strength. Each can follow battery %, signal strength, temperature, memory used or free, storage used or free, time of day, or cloud cover — or sit at a fixed low, medium, or high — or stay on Auto, its built-in behavior. The defaults keep the scene as it was, except grass: height is battery %, yellowing toward 30% and reddening toward 10%, and it pulses gently while the phone is charging. Mountains and lake ice follow temperature, trees follow the season, flowers follow the grass, the sun and moon follow their arc, stars follow darkness, wildlife follows its ambient schedule, clouds follow the real weather, and ripples follow wind and rain. A high stat means a high level: full battery, tall grass; a full lake means open water, a low one ices over. Stats read once per unlock with the rest of the scene data — never on a timer — and levels glide to their new value instead of snapping. If an assigned stat has no reading yet, that element falls back to Auto. Right now: " + SceneStats.describe(this) + " Tap any element in the scene for a centered toast showing its icon and percentage (degrees for temperature). A radio tower on the far shore — LTE sector panels, a 5G panel, microwave drums, a yagi and whip antennas over an equipment shelter — pulses waves to a satellite in the sky; the pulses run faster and brighter as signal strengthens, freeze to a still arc when the animation budget is spent. Tapping the tower opens the Android Wi-Fi dialog; tapping the satellite shows the signal. When an open Wi-Fi network is nearby, the tower posts an OPEN sign; tapping it offers the strongest open network, with Android's consent dialog confirming — never a silent connect. Scan results need location permission (Android rule) and scans are throttled by Android; the prompt states the scan state. Captive portals may still need a browser sign-in after connecting."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Trees tell the season"));
        linearLayoutColumn.addView(Ui.body(this, "Deciduous trees stand around the shoreline and follow the seasons (northern hemisphere, by date): buds and light-green new leaves growing in through spring, a full green canopy in summer, gold, orange and red through fall as the leaves thin and fall, and bare branches all winter. The change is gradual, day by day, never a jump — and the pine trees stay evergreen the whole year."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "A landmark for where you are"));
        linearLayoutColumn.addView(Ui.body(this, "The background changes based on location: a drawn landmark stands on the far shore for wherever you are — Taos Pueblo adobe and the Rio Grande Gorge Bridge near Taos, Santa Fe adobe, Monument Valley mesas, saguaros in the Sonoran desert, the Golden Gate, the Space Needle, the Gateway Arch, the Washington Monument, the Statue of Liberty, lighthouses on the coasts, palms in Florida and Hawai'i, a geyser in Yellowstone, Half Dome in Yosemite — and where no known landmark is near, a biome scene for the geography: desert, coast, city skyline, forest, plains, or peaks. It sits in the same scene, so season, temperature mountains, and lake ice still apply around it, and it rises in with the mountains in the unlock animation. Detection is coarse location only, only if you already granted location for something else — the sky never asks, never starts GPS, checks once per unlock, and keeps no history: one cached place, overwritten when you move. The place name comes from Android's reverse geocoder on coordinates rounded to about a kilometre. Turn it off or pick a landmark by hand in Settings → Themes → Location landmark."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Size tells the hour too"));
        linearLayoutColumn.addView(Ui.body(this, "The sun and moon also change size through their arc. Each one is smallest when it rises and sets (" + fmt(1.0f) + "x), then grows smoothly to " + fmt(6.0f) + "x that size by 12 — midday for the sun, midnight for the moon — before shrinking back as it sets. At 9 and 3 it is about " + fmt(SkyCycle.bodyScale(0.25f)) + "x. So the sun is small at 6am, much larger by 9am, six times its sunrise size at noon, back to the 9am size by 3pm, and small again at 6pm — and the moon does the same overnight: small at 6pm, six times that size at midnight, small again at 6am. The glow, the moon's craters and phase shadow, and the reflection on the lake all grow with the disc, and the change is smooth, never a jump."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Twelve colors"));
        linearLayoutColumn.addView(Ui.body(this, "The sky has twelve colors, and each color represents an hour of the 12-hour clock — the color itself tells you the hour. The hues travel around the clock in order, from azure at 12 through teal and green to gold at 6, then amber, coral, rose, magenta and violet back to azure:"));
        int iColorIndexForHour = SkyCycle.colorIndexForHour(Calendar.getInstance().get(11));
        int i = 0;
        while (i < SkyCycle.COLOR_NAMES.length) {
            linearLayoutColumn.addView(colorSwatchRow(i, i == iColorIndexForHour));
            i++;
        }
        linearLayoutColumn.addView(Ui.body(this, "Each strip fades left to right the way its hour does: lightest at the top of the hour, darkest at the end."));
        linearLayoutColumn.addView(Ui.body(this, "Within every hour, the color fades from light to dark: at the top of the hour it is at its lightest, and by the end of the hour it has faded to about " + Math.round(72.0f) + "% as bright. Then the next hour starts light again, in the next hour's color. So the color tells you the hour, and how light or dark it looks tells you how far through the hour you are — bright means the hour just started, dark means it is nearly over. One consequence to know plainly: noon and midnight share the 12 o'clock color, and every hour's color comes round twice a day. The sun and moon tell day from night — if the sun is up it is the daytime hour, if the moon and stars are up it is the night-time one."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Weather in the background"));
        linearLayoutColumn.addView(Ui.body(this, "The scene shows the real weather where you are. Clear skies leave the sun or moon uncovered; partly cloudy drifts clouds across it; overcast greys the sky and dims the body behind a cloud deck; rain falls in streaks and rings the lake where the drops land; snow falls and sways; fog lays bands over the mountains and thickens over the water; a thunderstorm brings dark clouds, heavy rain, and occasional lightning. The reflection on the lake fades with the body — thick cloud means little light reaches the water."));
        linearLayoutColumn.addView(Ui.body(this, "The weather comes from Open-Meteo, a free weather service that needs no account. Control asks it for the current conditions at your location, at most once every 30 minutes, and keeps the last reading on the phone for up to 3 hours. It only ever uses location if you have already granted Control location permission for something else — the sky never asks for it, never starts GPS, and rounds the coordinates to about a kilometre before sending. With no permission, no recent location fix, or no network, there is simply no weather layer and the scene is drawn as if the sky were clear."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "The moon's phase"));
        linearLayoutColumn.addView(Ui.body(this, "The moon is drawn with the phase it really has tonight — computed from the actual positions of the sun and moon, so the lit fraction and the curve of the terminator match the sky: a thin waxing crescent lit on the right, a waning moon lit on the left, earthshine faintly showing the dark side. " + SkyCycle.describeMoon(System.currentTimeMillis()) + " Stars come out as the sky darkens at night — denser and brighter overhead, fading toward the horizon, twinkling while the scene animates; clouds dim them but a sparse field still shows through breaks. Assigning Stars density in Scene stats scales the field up or down."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Honest limits"));
        linearLayoutColumn.addView(Ui.body(this, "The 6am–6pm and 6pm–6am split is fixed, so these are not your real sunrise and sunset times — in winter the real sun sets well before the sky's sun does. The weather is the current conditions for your general area, refreshed every half hour or so, not a live radar. Think of it as a clock drawn as a landscape, not an astronomy app."));
        linearLayoutColumn.addView(Ui.sectionLabel(this, "Turning it off"));
        linearLayoutColumn.addView(Ui.body(this, "The sky is on by default. To turn it off, go to Settings → Themes and switch off \"Sun & moon cycle\" — that brings back the backdrop you had before. Picking a solid color, gradient, or photo in Themes also replaces it. If the sky is ever too bright behind your text, the Dim slider in Themes darkens it."));
        final Handler handler = new Handler();
        final long[] jArr2 = {SystemClock.uptimeMillis()};
        final Runnable runnable = new Runnable() { // from class: app.control.launcher.SkyGuideActivity.2
            @Override // java.lang.Runnable
            public void run() {
                long jUptimeMillis = SystemClock.uptimeMillis();
                long[] jArr3 = jArr;
                jArr3[0] = jArr3[0] + Math.max(0L, Math.min(jUptimeMillis - jArr2[0], 250L));
                jArr2[0] = jUptimeMillis;
                view.invalidate();
                handler.postDelayed(this, 80L);
            }
        };
        handler.postDelayed(runnable, 80L);
        scrollView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { // from class: app.control.launcher.SkyGuideActivity.3
            @Override // android.view.View.OnAttachStateChangeListener
            public void onViewAttachedToWindow(View view2) {
            }

            @Override // android.view.View.OnAttachStateChangeListener
            public void onViewDetachedFromWindow(View view2) {
                handler.removeCallbacks(runnable);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$1(final TextView textView, final View view) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SkyGuideActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                SkyGuideActivity.this.lambda$onCreate$0(textView, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$0(TextView textView, View view) {
        textView.setText(SkyLandmark.describe(this));
        view.invalidate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$3(final TextView textView, final TextView textView2, final View view) {
        runOnUiThread(new Runnable() { // from class: app.control.launcher.SkyGuideActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                SkyGuideActivity.this.lambda$onCreate$2(textView, textView2, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onCreate$2(TextView textView, TextView textView2, View view) {
        textView.setText(SkyWeather.describe(this));
        textView2.setText(SkyCycle.describeTempScene(this, SkyWeather.current(this), Backgrounds.tempMountainsEnabled(this)) + StringUtils.LF + SkyCycle.describeSeason(System.currentTimeMillis()));
        view.invalidate();
    }

    private static String fmt(float f) {
        String str = String.format(Locale.US, "%.2f", Float.valueOf(f));
        return str.endsWith(".00") ? str.substring(0, str.length() - 3) : str;
    }

    private View colorSwatchRow(final int i, final boolean z) {
        LinearLayout linearLayoutRow = Ui.row(this);
        linearLayoutRow.setPadding(Ui.dp(this, 8.0f), Ui.dp(this, 5.0f), Ui.dp(this, 8.0f), Ui.dp(this, 5.0f));
        if (z) {
            linearLayoutRow.setBackgroundColor(Ui.SURFACE2);
        }
        TextView textViewText = Ui.text(this, SkyCycle.clockHourForColor(i) + "  " + SkyCycle.COLOR_NAMES[i] + (z ? "  · now" : ""), 14.0f, z ? Ui.ACCENT : Ui.TEXT);
        if (z) {
            textViewText.setTypeface(textViewText.getTypeface(), 1);
        }
        linearLayoutRow.addView(textViewText, new LinearLayout.LayoutParams(Ui.dp(this, 128.0f), -2));
        View view = new View(this) { // from class: app.control.launcher.SkyGuideActivity.4
            @Override // android.view.View
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                int width = getWidth();
                int height = getHeight();
                if (width <= 0 || height <= 0) {
                    return;
                }
                Paint paint = new Paint(1);
                int i2 = 0;
                while (i2 < 48) {
                    int[] iArrHourColorAt = SkyCycle.hourColorAt(i, i2 / 47);
                    float f = 48;
                    int i3 = i2 + 1;
                    float f2 = height;
                    paint.setShader(new LinearGradient(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, f2, iArrHourColorAt[0], iArrHourColorAt[1], Shader.TileMode.CLAMP));
                    canvas.drawRect((width * i2) / f, SkyCycle.ICE_SOLID_C, ((width * i3) / f) + 1.0f, f2, paint);
                    i2 = i3;
                }
                paint.setShader(null);
                if (z) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Ui.dp(SkyGuideActivity.this, 2.0f));
                    paint.setColor(Ui.ACCENT);
                    canvas.drawRect(1.0f, 1.0f, width - 1, height - 1, paint);
                }
            }
        };
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, Ui.dp(this, 26.0f), 1.0f);
        layoutParams.gravity = 16;
        linearLayoutRow.addView(view, layoutParams);
        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, -2);
        layoutParams2.topMargin = Ui.dp(this, 3.0f);
        linearLayoutRow.setLayoutParams(layoutParams2);
        return linearLayoutRow;
    }
}
