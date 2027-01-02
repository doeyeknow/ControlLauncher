/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;
import org.apache.commons.lang3.StringUtils;

public class ThemesPanel extends LinearLayout {
    public static final int REQ_PICK_PHOTO = 7401;
    private final Activity act;
    private Switch clockSwitch;
    private LinearLayout colorGrid;
    private TextView densityLabel;
    private LinearLayout gradientGrid;
    private Switch hourArcSwitch;
    private TextView introOutcome;
    private final Runnable onBackdropChanged;
    private TextView photoState;
    private Button photoThemeButton;
    private TextView photoThemeState;
    private BackgroundView preview;
    private TextView previewClock;
    private SeekBar scrimBar;
    private TextView scrimLabel;
    private Switch skySwitch;
    private LinearLayout themeGrid;

    /* JADX INFO: Access modifiers changed from: private */
    interface ChoiceSetter {
        void set(String str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    interface SliderSetter {
        void set(int i);
    }

    public ThemesPanel(final Activity activity, Runnable runnable) {
        super(activity);
        float f;
        int i;
        this.act = activity;
        this.onBackdropChanged = runnable;
        setOrientation(1);
        int iDp = Ui.dp(activity, 12.0f);
        setPadding(iDp, Ui.dp(activity, 8.0f), iDp, Ui.dp(activity, 10.0f));
        addView(Ui.body(activity, "Themes recolor the text and surfaces and set the backdrop together. Pick one, build a theme from your photo, or adjust the backdrop by hand below."));
        FrameLayout frameLayout = new FrameLayout(activity);
        this.preview = new BackgroundView(activity);
        frameLayout.addView(this.preview, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout linearLayoutColumn = Ui.column(activity);
        linearLayoutColumn.setPadding(iDp, Ui.dp(activity, 18.0f), iDp, Ui.dp(activity, 14.0f));
        this.previewClock = Ui.text(activity, "", 40.0f, Ui.TEXT);
        linearLayoutColumn.addView(this.previewClock);
        linearLayoutColumn.addView(Ui.text(activity, new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(new Date()), 14.0f, Ui.DIM));
        LinearLayout linearLayoutRow = Ui.row(activity);
        int[] iArr = {0, 1, 2, 3};
        String[] strArr = {"Home", "Browser", "Walkie", "Apps"};
        int i2 = 0;
        while (true) {
            f = 1.0f;
            if (i2 >= 4) {
                break;
            }
            LinearLayout linearLayoutColumn2 = Ui.column(activity);
            linearLayoutColumn2.setGravity(17);
            linearLayoutColumn2.setBackgroundColor((Ui.SURFACE & 16777215) | 855638016);
            ImageView imageView = new ImageView(activity);
            imageView.setImageBitmap(glyphBitmap(iArr[i2]));
            int iDp2 = Ui.dp(activity, 26.0f);
            linearLayoutColumn2.addView(imageView, new LinearLayout.LayoutParams(iDp2, iDp2));
            TextView textViewText = Ui.text(activity, strArr[i2], 10.0f, Ui.TEXT);
            textViewText.setGravity(17);
            linearLayoutColumn2.addView(textViewText);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            layoutParams.setMargins(Ui.dp(activity, 3.0f), Ui.dp(activity, 10.0f), Ui.dp(activity, 3.0f), 0);
            linearLayoutRow.addView(linearLayoutColumn2, layoutParams);
            i2++;
        }
        linearLayoutColumn.addView(linearLayoutRow);
        frameLayout.addView(linearLayoutColumn, new FrameLayout.LayoutParams(-1, -2));
        addView(frameLayout, new LinearLayout.LayoutParams(-1, Ui.dp(activity, 190.0f)));
        addView(Ui.sectionLabel(activity, "Window style"));
        addView(Ui.body(activity, "Finder gives every Control screen Mac-style windows: traffic lights, toolbar, sidebar, translucent materials. The scene home, ring and gestures stay exactly as they are. Classic is the previous Control look."));
        LinearLayout linearLayoutRow2 = Ui.row(activity);
        boolean zFinderStyle = Ui.finderStyle(activity);
        Button button = Ui.button(activity, "Finder", zFinderStyle);
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$0(activity, view);
            }
        });
        Button button2 = Ui.button(activity, "Classic", !zFinderStyle);
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda26
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$1(activity, view);
            }
        });
        linearLayoutRow2.addView(button, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow2.addView(button2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        addView(linearLayoutRow2, Ui.wrap(0, 8, 0, 0, activity));
        if (zFinderStyle) {
            LinearLayout linearLayoutRow3 = Ui.row(activity);
            boolean zIsLightTheme = Ui.isLightTheme(activity);
            Button button3 = Ui.button(activity, "Finder Dark", !zIsLightTheme);
            button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda37
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ThemesPanel.lambda$new$2(activity, view);
                }
            });
            Button button4 = Ui.button(activity, "Finder Light", zIsLightTheme);
            button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda48
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ThemesPanel.lambda$new$3(activity, view);
                }
            });
            linearLayoutRow3.addView(button3, new LinearLayout.LayoutParams(0, -2, 1.0f));
            linearLayoutRow3.addView(button4, new LinearLayout.LayoutParams(0, -2, 1.0f));
            addView(linearLayoutRow3, Ui.wrap(0, 8, 0, 0, activity));
        }
        IconPacks.init(activity);
        addView(Ui.sectionLabel(activity, "Spectrum icon colors"));
        addView(Ui.body(activity, "Every icon a different color from the spectrum, starting at red: ring, submenu strip, search dividers and Settings icons progress red, orange, yellow, green, blue to violet by position, and app icons wear a spectrum outline border in their own stable hue. Pack shapes and styles still apply; turning this off restores pack palettes and plain app-icon frames."));
        LinearLayout linearLayoutRow4 = Ui.row(activity);
        boolean zSpectrumEnabled = IconPacks.spectrumEnabled(activity);
        Button button5 = Ui.button(activity, "Spectrum on", zSpectrumEnabled);
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda50
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$4(activity, view);
            }
        });
        Button button6 = Ui.button(activity, "Off", !zSpectrumEnabled);
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda51
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$5(activity, view);
            }
        });
        linearLayoutRow4.addView(button5, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRow4.addView(button6, new LinearLayout.LayoutParams(0, -2, 1.0f));
        addView(linearLayoutRow4, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.sectionLabel(activity, "Wireframe globe"));
        addView(Ui.body(activity, "The Location wireframe globe on top of every main menu icon, in the same color as the icon it is on, with the map behind the Location globe. Works on all icon styles \u2014 Mac, Holographic 3D, Classic and every other pack \u2014 and does not need the Custom icons module. Off leaves clean artwork."));
        LinearLayout linearLayoutRowWire = Ui.row(activity);
        boolean zWireframe = IconPacks.wireframeGlobeEnabled(activity);
        Button buttonWireOn = Ui.button(activity, "Wireframe on", zWireframe);
        buttonWireOn.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ThemesPanel.lambda$wireframe331(activity, true);
            }
        });
        Button buttonWireOff = Ui.button(activity, "Off", !zWireframe);
        buttonWireOff.setOnClickListener(new View.OnClickListener() {
            @Override
            public final void onClick(View view) {
                ThemesPanel.lambda$wireframe331(activity, false);
            }
        });
        linearLayoutRowWire.addView(buttonWireOn, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayoutRowWire.addView(buttonWireOff, new LinearLayout.LayoutParams(0, -2, 1.0f));
        addView(linearLayoutRowWire, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.sectionLabel(activity, "Wiggle Stereoscopy"));
        addView(Ui.body(activity, "Only the selected icon rapidly alternates three views at slightly different horizontal angles, like two eyes, in a locked loop \u2014 your brain reads the shift as depth and it pops holographic, with the wireframe interference lines. Every other icon, the mini ring, dock and slider bar stay still. Default on, 12 fps. At 10\u201315 fps each angle shows about 0.07\u20130.1 seconds: slower reads as a slideshow, faster blurs. Works on all icon styles; touch and selection do not move. Off leaves a clean still ring."));
        addView(Ui.text(activity, "Wiggle mode", 15.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, activity));
        addView(Ui.body(activity, "Wireframe Stereowiggle: only the selected icon's wireframe globe layers wiggle, the icon stays still. Wireframe + Icon: the selected icon's globe and icon layers wiggle together inside its puck. Wireframe Icon + Depth Icon: wireframe in front, depth icon behind, moving opposite for stronger parallax. Off / Classic: clean still ring."));
        addView(choiceRow(new String[][]{new String[]{IconPacks.WIGGLE_WIREFRAME, "Wireframe Stereowiggle"}, new String[]{IconPacks.WIGGLE_BOTH, "Wireframe + Icon"}, new String[]{IconPacks.WIGGLE_DEPTH, "Wireframe Icon + Depth Icon"}, new String[]{IconPacks.WIGGLE_OFF, "Off / Classic"}}, IconPacks.wiggleMode335(activity), new ChoiceSetter() {
            @Override
            public final void set(String str) {
                IconPacks.setWiggleMode335(activity, str);
                activity.recreate();
            }
        }));
        // 3.337 (Tim): rate slider
        // 10-100 fps continuous (tenths),
        // value shown, persisted live.
        // Visible steps are capped by the
        // display refresh rate: above it
        // the steps alias to a beat drift.
        final TextView wiggleRateLabel337 =
                Ui.text(activity,
                        "Wiggle rate: "
                                + String.format(
                                        Locale.US,
                                        "%.1f fps",
                                        IconPacks
                                                .wiggleRateFpsFloat337(
                                                        activity)),
                        15.0f, Ui.TEXT);
        addView(wiggleRateLabel337,
                Ui.wrap(0, 10, 0, 0, activity));
        SeekBar wiggleRateBar337 =
                new SeekBar(activity);
        wiggleRateBar337.setMax(900);
        wiggleRateBar337.setProgress(
                IconPacks
                        .wiggleRateTenths337(
                                activity) - 100);
        wiggleRateBar337
                .setOnSeekBarChangeListener(
                        new SeekBar
                                .OnSeekBarChangeListener() {
                            @Override
                            public void
                                    onProgressChanged(
                                            SeekBar bar,
                                            int progress,
                                            boolean fromUser) {
                                if (fromUser) {
                                    int tenths =
                                            progress
                                                    + 100;
                                    IconPacks
                                            .setWiggleRateTenths337(
                                                    activity,
                                                    tenths);
                                    wiggleRateLabel337
                                            .setText(
                                                    "Wiggle rate: "
                                                            + String
                                                                    .format(
                                                                            Locale.US,
                                                                            "%.1f fps",
                                                                            tenths
                                                                                    / 10f));
                                }
                            }

                            @Override
                            public void
                                    onStartTrackingTouch(
                                            SeekBar bar) {
                            }

                            @Override
                            public void
                                    onStopTrackingTouch(
                                            SeekBar bar) {
                            }
                        });
        addView(wiggleRateBar337);
        addView(Ui.body(activity, "Slider from 10 to 100 fps, default 12. The display refresh rate caps the steps you can actually see \u2014 on a 60 Hz screen anything above 60 fps aliases into a slower beat drift instead of showing every step, and the ring redraw follows the rate while it is open, so high rates cost more battery."));
        addView(sliderRow("Wiggle amplitude", IconPacks.wiggleAmplitudeDp(activity), 10, "dp", new SliderSetter() {
            @Override
            public final void set(int i3) {
                IconPacks.setWiggleAmplitudeDp(activity, i3);
            }
        }));
        addView(Ui.sectionLabel(activity, "Menu icon pack"));
        addView(Ui.body(activity, PersonalIcons325.present(activity)
                ? "Mac is your personal icon pack (round in the ring, original artwork in Finder, rainbow spectrum rim by position; credits in About \u2192 Credits \u2192 Icons). Holographic 3D makes every icon dimensional and holographic. Every other pack is Control's original recreated icons. Pick one \u2014 it applies live everywhere, no restart. The Custom icons module must be ON for Mac and Holographic 3D to apply."
                : "Original styles for the ring, submenu and Settings icons, including Holographic 3D for every icon. Pick one \u2014 it applies everywhere. The Custom icons module must be ON for Holographic 3D."));
        addView(menuPackGrid());
        addView(Ui.sectionLabel(activity, "App icon pack"));
        addView(Ui.body(activity, "Ten mask and frame styles keep the app's own artwork and change only the shape. Ten glyph packs change the image itself: apps are redrawn as original category glyphs (camera, mail, video, music, bank...) mapped from the app; unmapped apps keep their artwork, masked."));
        addView(appPackGrid());
        addView(Ui.sectionLabel(activity, "Dialogs & notifications"));
        addView(Ui.body(activity, "Control dialogs wear the spectrum sliders icon on a 90%-transparent rounded panel. Control notifications use Control's own status icons (sliders, call, chat, sync, download, alarm) with the theme accent in the shade. Android limits, exact: the status bar renders every app's small icon as a monochrome silhouette in the system tint, so shape is themed but color there is Android's; other apps' dialogs and notification icons are system-owned and cannot be rethemed without root or a system overlay, and the notification shade's own background and corners are SystemUI's, not Control's. Background services share one silent minimized channel, update-success notices are gone, and stale dismissible tray entries (over 6 hours) are pruned so the tray holds only new things; ongoing foreground-service notices cannot be dismissed by any app, only minimized."));
        float f2 = 15.0f;
        addView(Ui.text(activity, "Dialog windows", 15.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, activity));
        addView(choiceRow(new String[][]{new String[]{"glass", "Glass"}, new String[]{"frosted", "Frosted"}, new String[]{Ui.STATUSBAR_SOLID, "Solid"}, new String[]{"classic", "Classic"}}, Ui.dialogStyle(activity), new ChoiceSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda52
            @Override // app.control.launcher.ThemesPanel.ChoiceSetter
            public final void set(String str) {
                ThemesPanel.lambda$new$6(activity, str);
            }
        }));
        addView(sliderRow("Dialog transparency", Ui.dialogTransparency(activity), 100, "%", new SliderSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda53
            @Override // app.control.launcher.ThemesPanel.SliderSetter
            public final void set(int i3) {
                Prefs.get(activity).edit().putInt(Prefs.KEY_DIALOG_TRANSPARENCY, i3).apply();
            }
        }));
        addView(sliderRow("Dialog corner radius", Ui.dialogCornerDp(activity), 40, "dp", new SliderSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda54
            @Override // app.control.launcher.ThemesPanel.SliderSetter
            public final void set(int i3) {
                Prefs.get(activity).edit().putInt(Prefs.KEY_DIALOG_CORNER, i3).apply();
            }
        }));
        addView(Ui.text(activity, "Dialog panel color", 15.0f, Ui.TEXT), Ui.wrap(0, 8, 0, 0, activity));
        addView(choiceRow(Ui.CHROME_COLORS, Prefs.get(activity).getString(Prefs.KEY_DIALOG_COLOR, "theme"), new ChoiceSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda55
            @Override // app.control.launcher.ThemesPanel.ChoiceSetter
            public final void set(String str) {
                ThemesPanel.lambda$new$9(activity, str);
            }
        }));
        addView(Ui.text(activity, "Alert color", 15.0f, Ui.TEXT), Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Alert color tints dialog outlines and the shade color on Control notifications (calls, messages, updates)."));
        addView(choiceRow(Ui.CHROME_COLORS, Prefs.get(activity).getString(Prefs.KEY_ALERT_COLOR, "accent"), new ChoiceSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda16
            @Override // app.control.launcher.ThemesPanel.ChoiceSetter
            public final void set(String str) {
                ThemesPanel.lambda$new$10(activity, str);
            }
        }));
        Button button7 = Ui.button(activity, "Preview dialog / alert", false);
        button7.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Ui.dialogBuilder(activity).setTitle("Dialog preview").setMessage("This is how Control dialogs and alerts look with the current style, transparency, corners and colors.").setPositiveButton("Looks good", (DialogInterface.OnClickListener) null).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
            }
        });
        addView(button7, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.sectionLabel(activity, "Themes"));
        this.themeGrid = Ui.column(activity);
        addView(this.themeGrid);
        addView(Ui.sectionLabel(activity, "Photo theme"));
        this.photoThemeState = Ui.body(activity, "");
        addView(this.photoThemeState);
        this.photoThemeButton = Ui.button(activity, "Create theme from photo", true);
        this.photoThemeButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda18
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$12(activity, view);
            }
        });
        addView(this.photoThemeButton, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.sectionLabel(activity, "Display"));
        addView(Ui.text(activity, "Status bar", 15.0f, Ui.TEXT), Ui.wrap(0, 4, 0, 0, activity));
        LinearLayout linearLayoutRow5 = Ui.row(activity);
        String[][] strArr2 = {new String[]{Ui.STATUSBAR_HIDDEN, "Hidden"}, new String[]{Ui.STATUSBAR_TRANSPARENT, "Transparent"}, new String[]{Ui.STATUSBAR_SOLID, "Solid"}};
        for (int i3 = 0; i3 < 3; i3++) {
            final String[] strArr3 = strArr2[i3];
            Button button8 = Ui.button(activity, strArr3[1], strArr3[0].equals(Ui.statusBarMode(activity)));
            button8.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda19
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ThemesPanel.lambda$new$13(activity, strArr3, view);
                }
            });
            linearLayoutRow5.addView(button8, new LinearLayout.LayoutParams(0, -2, 1.0f));
        }
        addView(linearLayoutRow5, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "Hidden removes the clock, battery and signal icons on Home — swipe down from the top to peek at them. Transparent lets the scene show through with icons visible; Solid is the plain strip. Android cannot remove individual system icons while keeping the bar. To kill the status bar everywhere, Device owner policies has Disable status bar — that also hides notification icons and the clock in every app. Calls and messages still surface as Control notifications and message logs."));
        LinearLayout linearLayoutRow6 = Ui.row(activity);
        linearLayoutRow6.addView(Ui.text(activity, "Transparent navigation bar", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r1 = new Switch(activity);
        r1.setChecked(Ui.transparentNavbar(activity));
        r1.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda20
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.lambda$new$14(activity, compoundButton, z);
            }
        });
        linearLayoutRow6.addView(r1);
        addView(linearLayoutRow6, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "Lets the background show through the system navigation bar instead of a solid strip."));
        addView(Ui.text(activity, "Status bar color", 15.0f, Ui.TEXT), Ui.wrap(0, 10, 0, 0, activity));
        addView(choiceRow(Ui.CHROME_COLORS, Prefs.get(activity).getString(Prefs.KEY_STATUSBAR_COLOR, "theme"), new ChoiceSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda21
            @Override // app.control.launcher.ThemesPanel.ChoiceSetter
            public final void set(String str) {
                ThemesPanel.lambda$new$15(activity, str);
            }
        }));
        addView(sliderRow("Status bar transparency", Ui.statusBarTransparency(activity), 100, "%", new SliderSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda22
            @Override // app.control.launcher.ThemesPanel.SliderSetter
            public final void set(int i4) {
                ThemesPanel.lambda$new$16(activity, i4);
            }
        }));
        addView(Ui.text(activity, "Nav bar color", 15.0f, Ui.TEXT), Ui.wrap(0, 8, 0, 0, activity));
        addView(choiceRow(Ui.CHROME_COLORS, Prefs.get(activity).getString(Prefs.KEY_NAVBAR_COLOR, "theme"), new ChoiceSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda23
            @Override // app.control.launcher.ThemesPanel.ChoiceSetter
            public final void set(String str) {
                ThemesPanel.lambda$new$17(activity, str);
            }
        }));
        addView(sliderRow("Nav bar transparency", Ui.navBarTransparency(activity), 100, "%", new SliderSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda24
            @Override // app.control.launcher.ThemesPanel.SliderSetter
            public final void set(int i4) {
                ThemesPanel.lambda$new$18(activity, i4);
            }
        }));
        addView(Ui.text(activity, "Bar icons", 15.0f, Ui.TEXT), Ui.wrap(0, 8, 0, 0, activity));
        addView(choiceRow(new String[][]{new String[]{"auto", "Auto"}, new String[]{"dark", "Dark icons"}, new String[]{"light", "Light icons"}}, Ui.barIcons(activity), new ChoiceSetter() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda25
            @Override // app.control.launcher.ThemesPanel.ChoiceSetter
            public final void set(String str) {
                ThemesPanel.lambda$new$19(activity, str);
            }
        }));
        addView(Ui.body(activity, "Bar colors and transparency apply to Control windows; other apps keep their own bars, and Android renders status icons as system silhouettes — Auto picks dark or light icons from what shows through, Dark/Light forces them. Hidden status mode still hides the bar on Home whatever the color."));
        final TextView textViewBody = Ui.body(activity, "Ring: " + CircleMenuView.perfSnapshot());
        addView(textViewBody);
        final Runnable[] runnableArr = new Runnable[1];
        runnableArr[0] = new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda27
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.lambda$new$20(textViewBody, runnableArr);
            }
        };
        textViewBody.post(runnableArr[0]);
        LinearLayout linearLayoutRow7 = Ui.row(activity);
        linearLayoutRow7.addView(Ui.text(activity, "Show ring slider", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r2 = new Switch(activity);
        r2.setChecked(Ui.showRingSlider(activity));
        r2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda28
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                Prefs.get(activity).edit().putBoolean(Prefs.KEY_SHOW_RING_SLIDER, z).apply();
            }
        });
        linearLayoutRow7.addView(r2);
        addView(linearLayoutRow7, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "Shows the track and thumb of the ring's bottom sliding area. When off, the track and thumb are hidden, but sliding there still spins the ring the same way."));
        LinearLayout linearLayoutRow8 = Ui.row(activity);
        linearLayoutRow8.addView(Ui.text(activity, "Volume keys move ring", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r3 = new Switch(activity);
        r3.setChecked(Prefs.get(activity).getBoolean(Prefs.KEY_VOLUME_RING_ON, true));
        r3.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda29
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                Prefs.get(activity).edit().putBoolean(Prefs.KEY_VOLUME_RING_ON, z).apply();
            }
        });
        linearLayoutRow8.addView(r3);
        addView(linearLayoutRow8, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "While the ring is open, volume up/down moves one item; holding spins gradually faster. Ring closed, volume works normally."));
        final TextView textViewBody2 = Ui.body(activity, RingVolumeKeys.diagnostic(activity));
        addView(textViewBody2);
        final Runnable[] runnableArr2 = new Runnable[1];
        runnableArr2[0] = new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda30
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.lambda$new$23(textViewBody2, activity, runnableArr2);
            }
        };
        textViewBody2.post(runnableArr2[0]);
        addView(Ui.sectionLabel(activity, "Font family"));
        LinearLayout linearLayoutColumn3 = Ui.column(activity);
        int i4 = 0;
        while (i4 < Ui.FONT_FAMILIES.length) {
            LinearLayout linearLayoutRow9 = Ui.row(activity);
            int i5 = i4;
            i = i4 + 2;
            while (i5 < Math.min(i, Ui.FONT_FAMILIES.length)) { // M2: jadx flattened for-loop, exit restored
                {
                    final String[] strArr4 = Ui.FONT_FAMILIES[i5];
                    Button button9 = Ui.button(activity, strArr4[1], strArr4[0].equals(Ui.fontFamily(activity)));
                    button9.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda31
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ThemesPanel.lambda$new$24(activity, strArr4, view);
                        }
                    });
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams2.setMargins(Ui.dp(activity, 3.0f), Ui.dp(activity, 3.0f), Ui.dp(activity, 3.0f), Ui.dp(activity, 3.0f));
                    linearLayoutRow9.addView(button9, layoutParams2);
                    i5++;
                }
            }
            linearLayoutColumn3.addView(linearLayoutRow9);
            i4 = i;
        }
        addView(linearLayoutColumn3);
        addView(Ui.sectionLabel(activity, "Display density"));
        this.densityLabel = Ui.body(activity, "");
        addView(this.densityLabel);
        SeekBar seekBar = new SeekBar(activity);
        seekBar.setMax(200);
        seekBar.setProgress(Ui.displayDensity(activity) - 200);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: app.control.launcher.ThemesPanel.1
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i6, boolean z) {
                if (z) {
                    ThemesPanel.this.densityLabel.setText("Display density: " + (i6 + 200));
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
                Ui.setDisplayDensity(activity, seekBar2.getProgress() + 200);
                activity.recreate();
            }
        });
        addView(seekBar);
        updateDensityLabel();
        addView(Ui.body(activity, "Scales Control's interface from 200 to 400. Lower shows more on screen; higher makes text and controls larger."));
        addView(Ui.sectionLabel(activity, "Backdrop"));
        LinearLayout linearLayoutRow10 = Ui.row(activity);
        linearLayoutRow10.addView(Ui.text(activity, "Sun & moon cycle", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.skySwitch = new Switch(activity);
        this.skySwitch.setChecked(Backgrounds.skyEnabled(activity));
        this.skySwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda32
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.this.lambda$new$25(activity, compoundButton, z);
            }
        });
        linearLayoutRow10.addView(this.skySwitch);
        addView(linearLayoutRow10, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "The backdrop becomes a living scene: the sun and moon travel low across the bottom of the screen over mountains and a lake that reflects their light with ripples, positioned by the time of day — about 6am to 6pm for the sun, 6pm to 6am for the moon — and the real weather shows in it when available. It is on by default; turning it off restores the backdrop you had before."));
        LinearLayout linearLayoutRow11 = Ui.row(activity);
        linearLayoutRow11.addView(Ui.text(activity, "Hour arc", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.hourArcSwitch = new Switch(activity);
        this.hourArcSwitch.setChecked(Backgrounds.hourArcEnabled(activity));
        this.hourArcSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda33
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.this.lambda$new$26(activity, compoundButton, z);
            }
        });
        linearLayoutRow11.addView(this.hourArcSwitch);
        addView(linearLayoutRow11, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Draws the sun and moon's path as an arc over the mountains, with a tick and label for each hour — the current hour stands out, and where the sun or moon sits between two ticks is the minutes. Shows only while the Sun & moon cycle is the backdrop. Off by default."));
        LinearLayout linearLayoutRow12 = Ui.row(activity);
        linearLayoutRow12.addView(Ui.text(activity, "Mountains follow temperature", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r4 = new Switch(activity);
        r4.setChecked(Backgrounds.tempMountainsEnabled(activity));
        r4.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda34
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.this.lambda$new$27(activity, compoundButton, z);
            }
        });
        linearLayoutRow12.addView(r4);
        addView(linearLayoutRow12, Ui.wrap(0, 8, 0, 0, activity));
        final TextView textViewBody3 = Ui.body(activity, "The colder it is outside, the smaller the mountains stand (55% height at " + Backgrounds.formatTemp(activity, -10.0f) + ", full height at " + Backgrounds.formatTemp(activity, 30.0f) + "). Near freezing the lake turns to ice either way. " + SkyCycle.describeTempScene(activity, SkyWeather.current(activity), Backgrounds.tempMountainsEnabled(activity)) + StringUtils.SPACE + SkyCycle.describeSeason(System.currentTimeMillis()));
        addView(textViewBody3);
        LinearLayout linearLayoutRow13 = Ui.row(activity);
        linearLayoutRow13.addView(Ui.text(activity, "Weather in Fahrenheit", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r5 = new Switch(activity);
        r5.setChecked(Backgrounds.fahrenheitEnabled(activity));
        r5.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda35
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.this.lambda$new$28(activity, textViewBody3, compoundButton, z);
            }
        });
        linearLayoutRow13.addView(r5);
        addView(linearLayoutRow13, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Temperatures show in Fahrenheit (on) or Celsius (off) everywhere weather is read out: here, Scene stats values, element tap toasts, and the sky guide. The scene itself is unchanged."));
        LinearLayout linearLayoutRow14 = Ui.row(activity);
        linearLayoutRow14.addView(Ui.text(activity, "Homescreen theme", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Switch r6 = new Switch(activity);
        r6.setChecked(Backgrounds.landmarkEnabled(activity));
        linearLayoutRow14.addView(r6);
        addView(linearLayoutRow14, Ui.wrap(0, 8, 0, 0, activity));
        final TextView textViewBody4 = Ui.body(activity, SkyLandmark.describe(activity));
        final Button button10 = Ui.button(activity, landmarkPickLabel(), false);
        r6.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda36
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.this.lambda$new$31(activity, textViewBody4, compoundButton, z);
            }
        });
        button10.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda38
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.this.lambda$new$35(activity, textViewBody4, button10, view);
            }
        });
        addView(button10, Ui.wrap(0, 4, 0, 0, activity));
        addView(Ui.body(activity, "Homescreen themes: every theme is its own detailed scene on the far shore — Palm coast with beach and ocean waves, Rio Grande Gorge Bridge over a flowing river, Arches desert, city skylines with a road, traffic and street lights in front, Taos Pueblo adobe, lighthouses, mesas and more. Auto picks wherever you are. Coarse location only, and only if you already granted location for something else; checked once per unlock, never tracked, no history kept. The place name comes from Android's reverse geocoder on coordinates rounded to about a kilometre — that lookup is the one place coarse coordinates may leave the phone. Pick one by hand above to override detection."));
        addView(textViewBody4);
        SkyLandmark.pollOnUnlock(activity, new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda39
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.this.lambda$new$37(activity, textViewBody4);
            }
        });
        addView(Ui.sectionLabel(activity, "Scene stats"));
        addView(Ui.body(activity, "Every level in the background can follow a phone stat. Tap an element and pick what drives it: battery, signal, temperature, memory, storage, time of day, cloud cover, a fixed level, or Auto for its built-in behavior. Defaults keep the scene as it was, except grass: its height is your battery % and it yellows toward 30% and reddens toward 10%. Mountains and lake ice follow temperature. Stats read once per unlock, never on a timer, and levels glide instead of snapping. If an assigned stat has no reading yet, that element falls back to Auto. Tap any element in the scene — grass, lake, mountains, trees, flowers, clouds, stars, the sun or moon, or the satellite — for a centered toast with its icon and percentage (degrees for temperature). Tapping the radio tower opens the Android Wi-Fi dialog. When an open Wi-Fi network is nearby the tower posts an OPEN sign; tapping it offers the strongest open network — Android consent dialog always confirms, never a silent connect, and captive portals may need a browser sign-in."));
        SceneStats.pollOnce(activity);
        SignalGrass.ensureFresh(activity);
        final TextView textViewBody5 = Ui.body(activity, SceneStats.describe(activity));
        String[][] strArr5 = SceneStats.ELEMENTS;
        int length = strArr5.length;
        int i6 = 0;
        while (i6 < length) {
            final String[] strArr6 = strArr5[i6];
            final String str = strArr6[0];
            LinearLayout linearLayoutRow15 = Ui.row(activity);
            linearLayoutRow15.addView(Ui.text(activity, strArr6[1], f2, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, f));
            final Button button11 = Ui.button(activity, SceneStats.statLabel(SceneStats.assignment(activity, str)), false);
            button11.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda40
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ThemesPanel.this.lambda$new$39(activity, str, strArr6, button11, textViewBody5, view);
                }
            });
            linearLayoutRow15.addView(button11);
            addView(linearLayoutRow15, Ui.wrap(0, 6, 0, 0, activity));
            addView(Ui.body(activity, "Auto = " + strArr6[3] + "."));
            i6++;
            f2 = 15.0f;
            f = 1.0f;
        }
        addView(textViewBody5);
        LinearLayout linearLayoutRow16 = Ui.row(activity);
        linearLayoutRow16.addView(Ui.text(activity, "Boot & unlock animation", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Button button12 = Ui.button(activity, introModeLabel(), false);
        button12.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda41
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.this.lambda$new$40(activity, button12, view);
            }
        });
        linearLayoutRow16.addView(button12);
        Button button13 = Ui.button(activity, "Preview", false);
        button13.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda42
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$41(activity, view);
            }
        });
        linearLayoutRow16.addView(button13);
        addView(linearLayoutRow16, Ui.wrap(0, 8, 0, 0, activity));
        this.introOutcome = Ui.body(activity, introOutcomeText());
        addView(this.introOutcome);
        final TextView textViewBody6 = Ui.body(activity, SkyIntroView.animationScaleState(activity));
        addView(textViewBody6);
        Button button14 = Ui.button(activity, "Restore animations", false);
        button14.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda43
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.this.lambda$new$43(textViewBody6, activity, view);
            }
        });
        addView(button14, Ui.wrap(0, 4, 0, 0, activity));
        LinearLayout linearLayoutRow17 = Ui.row(activity);
        linearLayoutRow17.addView(Ui.text(activity, "Homescreen animation budget", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Button button15 = Ui.button(activity, budgetLabel(), false);
        button15.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda44
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.this.lambda$new$44(activity, button15, view);
            }
        });
        linearLayoutRow17.addView(button15);
        addView(linearLayoutRow17, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "The sky animates this long after the screen turns on or you unlock, then freezes to a still frame until the next unlock, ring close, tap, or new message log. Scene data (weather, temperature, signal) polls once per unlock only. No budget = animate the whole time Home is showing."));
        addView(Ui.body(activity, "When the phone starts or unlocks, the mountains slide in from both sides, the sun or moon starts at the very left and travels through each hour's color — 2 seconds per hour, 1 second light, 1 second dark — until it reaches the current time, then the grass grows. Tap anywhere to skip. Near the end of the sun/moon cycle it can run about 27 seconds. It plays only with the Sun & moon cycle backdrop, and never in power saver."));
        LinearLayout linearLayoutRow18 = Ui.row(activity);
        linearLayoutRow18.addView(Ui.text(activity, "Show clock and date", 15.0f, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.clockSwitch = new Switch(activity);
        this.clockSwitch.setChecked(Prefs.showClock(activity));
        this.clockSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda45
            @Override // android.widget.CompoundButton.OnCheckedChangeListener
            public final void onCheckedChanged(CompoundButton compoundButton, boolean z) {
                ThemesPanel.this.lambda$new$45(activity, compoundButton, z);
            }
        });
        linearLayoutRow18.addView(this.clockSwitch);
        addView(linearLayoutRow18, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "The large clock and date on the home screen. Turn it off to let the sky tell the time. Same setting as Settings → Home screen."));
        Button button16 = Ui.button(activity, "How the sky works", false);
        button16.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda46
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Activity activity2 = activity;
                activity2.startActivity(new Intent(activity2, (Class<?>) SkyGuideActivity.class));
            }
        });
        addView(button16, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.sectionLabel(activity, "Dim (keeps text readable)"));
        this.scrimLabel = Ui.body(activity, "");
        addView(this.scrimLabel);
        this.scrimBar = new SeekBar(activity);
        this.scrimBar.setMax(70);
        this.scrimBar.setProgress(Backgrounds.scrim(activity));
        this.scrimBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: app.control.launcher.ThemesPanel.2
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i7, boolean z) {
                if (z) {
                    Backgrounds.saveScrim(activity, i7);
                    ThemesPanel.this.updateScrimLabel();
                    ThemesPanel.this.preview.refresh();
                    ThemesPanel.this.notifyBackdropChanged();
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        addView(this.scrimBar);
        updateScrimLabel();
        addView(Ui.sectionLabel(activity, "Solid color"));
        this.colorGrid = Ui.column(activity);
        addView(this.colorGrid);
        addView(Ui.sectionLabel(activity, "Gradients"));
        this.gradientGrid = Ui.column(activity);
        addView(this.gradientGrid);
        addView(Ui.sectionLabel(activity, "Photo"));
        this.photoState = Ui.body(activity, "");
        addView(this.photoState);
        Button button17 = Ui.button(activity, "Pick a photo", false);
        button17.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda47
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.lambda$new$47(activity, view);
            }
        });
        addView(button17, Ui.wrap(0, 8, 0, 0, activity));
        Button button18 = Ui.button(activity, "Remove photo", false);
        button18.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda49
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ThemesPanel.this.lambda$new$48(activity, view);
            }
        });
        addView(button18, Ui.wrap(0, 8, 0, 0, activity));
        addView(Ui.body(activity, "Colors and gradients travel with your profile. A photo stays on this device — the profile remembers the choice and the dim, not the image. On a new phone, a photo choice falls back to the default color until you pick one there."), Ui.wrap(0, 10, 0, 0, activity));
        refreshAll();
    }

    static /* synthetic */ void lambda$new$0(Activity activity, View view) {
        Ui.setFinderStyle(activity, true);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$1(Activity activity, View view) {
        Ui.setFinderStyle(activity, false);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$2(Activity activity, View view) {
        Prefs.get(activity).edit().putBoolean(Prefs.KEY_THEME_LIGHT, false).apply();
        Ui.refreshTheme(activity);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$3(Activity activity, View view) {
        Prefs.get(activity).edit().putBoolean(Prefs.KEY_THEME_LIGHT, true).apply();
        Ui.refreshTheme(activity);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$4(Activity activity, View view) {
        IconPacks.setSpectrum(activity, true);
        Toast.makeText(activity, "Spectrum icon colors on", 0).show();
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$5(Activity activity, View view) {
        IconPacks.setSpectrum(activity, false);
        Toast.makeText(activity, "Spectrum icon colors off", 0).show();
        activity.recreate();
    }

    static void lambda$wiggle335(
            Activity activity, boolean on) {
        IconPacks.setWiggle(activity, on);
        Toast.makeText(activity,
                on ? "Wiggle Stereoscopy on"
                        : "Wiggle Stereoscopy off",
                0).show();
        activity.recreate();
    }

    static void lambda$wireframe331(
            Activity activity, boolean on) {
        IconPacks.setWireframeGlobe(activity, on);
        Toast.makeText(activity,
                on ? "Wireframe globe on"
                        : "Wireframe globe off",
                0).show();
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$6(Activity activity, String str) {
        int i;
        if ("glass".equals(str)) {
            i = 90;
        } else {
            i = "frosted".equals(str) ? 50 : 0;
        }
        Prefs.get(activity).edit().putString(Prefs.KEY_DIALOG_STYLE, str).putInt(Prefs.KEY_DIALOG_TRANSPARENCY, i).putInt(Prefs.KEY_DIALOG_CORNER, "classic".equals(str) ? 4 : 28).apply();
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$9(Activity activity, String str) {
        Prefs.get(activity).edit().putString(Prefs.KEY_DIALOG_COLOR, str).apply();
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$10(Activity activity, String str) {
        Prefs.get(activity).edit().putString(Prefs.KEY_ALERT_COLOR, str).apply();
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$12(Activity activity, View view) {
        if (PhotoTheme.create(activity)) {
            Ui.refreshTheme(activity);
            Toast.makeText(activity, "Photo theme created.", 0).show();
            activity.recreate();
            return;
        }
        Toast.makeText(activity, "Pick a photo below first — the theme is built from it.", 1).show();
    }

    static /* synthetic */ void lambda$new$13(Activity activity, String[] strArr, View view) {
        Prefs.get(activity).edit().putString(Prefs.KEY_STATUSBAR_MODE, strArr[0]).apply();
        Ui.applyWindowChrome(activity);
        activity.getWindow().getDecorView().requestApplyInsets();
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$14(Activity activity, CompoundButton compoundButton, boolean z) {
        Prefs.get(activity).edit().putBoolean(Prefs.KEY_TRANSPARENT_NAVBAR, z).apply();
        Ui.applyWindowChrome(activity);
        activity.getWindow().getDecorView().requestApplyInsets();
    }

    static /* synthetic */ void lambda$new$15(Activity activity, String str) {
        Prefs.get(activity).edit().putString(Prefs.KEY_STATUSBAR_COLOR, str).apply();
        Ui.applyWindowChrome(activity);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$16(Activity activity, int i) {
        Prefs.get(activity).edit().putInt(Prefs.KEY_STATUSBAR_TRANSPARENCY, i).apply();
        Ui.applyWindowChrome(activity);
    }

    static /* synthetic */ void lambda$new$17(Activity activity, String str) {
        Prefs.get(activity).edit().putString(Prefs.KEY_NAVBAR_COLOR, str).apply();
        Ui.applyWindowChrome(activity);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$18(Activity activity, int i) {
        Prefs.get(activity).edit().putInt(Prefs.KEY_NAVBAR_TRANSPARENCY, i).putBoolean(Prefs.KEY_TRANSPARENT_NAVBAR, i >= 100).apply();
        Ui.applyWindowChrome(activity);
    }

    static /* synthetic */ void lambda$new$19(Activity activity, String str) {
        Prefs.get(activity).edit().putString(Prefs.KEY_BAR_ICONS, str).apply();
        Ui.applyWindowChrome(activity);
        activity.recreate();
    }

    static /* synthetic */ void lambda$new$20(TextView textView, Runnable[] runnableArr) {
        if (textView.isAttachedToWindow()) {
            textView.setText("Ring: " + CircleMenuView.perfSnapshot());
            textView.postDelayed(runnableArr[0], 1000L);
        }
    }

    static /* synthetic */ void lambda$new$23(TextView textView, Activity activity, Runnable[] runnableArr) {
        if (textView.isAttachedToWindow()) {
            textView.setText(RingVolumeKeys.diagnostic(activity));
            textView.postDelayed(runnableArr[0], 1000L);
        }
    }

    static /* synthetic */ void lambda$new$24(Activity activity, String[] strArr, View view) {
        Prefs.get(activity).edit().putString(Prefs.KEY_FONT_FAMILY, strArr[0]).apply();
        activity.recreate();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$25(Activity activity, CompoundButton compoundButton, boolean z) {
        Backgrounds.setSkyEnabled(activity, z);
        this.preview.refresh();
        notifyBackdropChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$26(Activity activity, CompoundButton compoundButton, boolean z) {
        Backgrounds.setHourArcEnabled(activity, z);
        this.preview.refresh();
        notifyBackdropChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$27(Activity activity, CompoundButton compoundButton, boolean z) {
        Backgrounds.setTempMountainsEnabled(activity, z);
        this.preview.refresh();
        notifyBackdropChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$28(Activity activity, TextView textView, CompoundButton compoundButton, boolean z) {
        Backgrounds.setFahrenheitEnabled(activity, z);
        textView.setText("The colder it is outside, the smaller the mountains stand (55% height at " + Backgrounds.formatTemp(activity, -10.0f) + ", full height at " + Backgrounds.formatTemp(activity, 30.0f) + "). Near freezing the lake turns to ice either way. " + SkyCycle.describeTempScene(activity, SkyWeather.current(activity), Backgrounds.tempMountainsEnabled(activity)) + StringUtils.SPACE + SkyCycle.describeSeason(System.currentTimeMillis()));
        this.preview.refresh();
        notifyBackdropChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$31(final Activity activity, final TextView textView, CompoundButton compoundButton, boolean z) {
        Backgrounds.setLandmarkEnabled(activity, z);
        if (z) {
            SkyLandmark.pollOnUnlock(activity, new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda56
                @Override // java.lang.Runnable
                public final void run() {
                    ThemesPanel.this.lambda$new$30(activity, textView);
                }
            });
        }
        textView.setText(SkyLandmark.describe(activity));
        this.preview.refresh();
        notifyBackdropChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$30(final Activity activity, final TextView textView) {
        activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda13
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.this.lambda$new$29(textView, activity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$29(TextView textView, Activity activity) {
        textView.setText(SkyLandmark.describe(activity));
        this.preview.refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$35(final Activity activity, final TextView textView, final Button button, View view) {
        final String[][] strArrOptions = SkyLandmark.options(activity);
        String[] strArr = new String[strArrOptions.length];
        String strLandmarkOverride = Backgrounds.landmarkOverride(activity);
        int i = 0;
        for (int i2 = 0; i2 < strArrOptions.length; i2++) {
            strArr[i2] = strArrOptions[i2][1];
            if (strArrOptions[i2][0].equals(strLandmarkOverride)) {
                i = i2;
            }
        }
        Ui.dialogBuilder(activity).setTitle("Homescreen themes").setSingleChoiceItems(strArr, i, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                ThemesPanel.this.lambda$new$34(activity, strArrOptions, textView, button, dialogInterface, i3);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$34(final Activity activity, String[][] strArr, final TextView textView, Button button, DialogInterface dialogInterface, int i) {
        Backgrounds.setLandmarkOverride(activity, strArr[i][0]);
        if ("auto".equals(strArr[i][0])) {
            SkyLandmark.pollOnUnlock(activity, new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    ThemesPanel.this.lambda$new$33(activity, textView);
                }
            });
        }
        button.setText(landmarkPickLabel());
        textView.setText(SkyLandmark.describe(activity));
        this.preview.refresh();
        notifyBackdropChanged();
        dialogInterface.dismiss();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$33(final Activity activity, final TextView textView) {
        activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.this.lambda$new$32(textView, activity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$32(TextView textView, Activity activity) {
        textView.setText(SkyLandmark.describe(activity));
        this.preview.refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$37(final Activity activity, final TextView textView) {
        activity.runOnUiThread(new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.this.lambda$new$36(textView, activity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$36(TextView textView, Activity activity) {
        textView.setText(SkyLandmark.describe(activity));
        this.preview.refresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$39(final Activity activity, final String str, String[] strArr, final Button button, final TextView textView, View view) {
        String[] strArr2 = new String[SceneStats.STAT_OPTIONS.length];
        String strAssignment = SceneStats.assignment(activity, str);
        int i = 0;
        for (int i2 = 0; i2 < SceneStats.STAT_OPTIONS.length; i2++) {
            strArr2[i2] = SceneStats.STAT_OPTIONS[i2][1];
            if (SceneStats.STAT_OPTIONS[i2][0].equals(strAssignment)) {
                i = i2;
            }
        }
        Ui.dialogBuilder(activity).setTitle(strArr[1] + " follows…").setSingleChoiceItems(strArr2, i, new DialogInterface.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda57
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                ThemesPanel.this.lambda$new$38(activity, str, button, textView, dialogInterface, i3);
            }
        }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$38(Activity activity, String str, Button button, TextView textView, DialogInterface dialogInterface, int i) {
        SceneStats.setAssignment(activity, str, SceneStats.STAT_OPTIONS[i][0]);
        button.setText(SceneStats.statLabel(SceneStats.assignment(activity, str)));
        textView.setText(SceneStats.describe(activity));
        this.preview.refresh();
        notifyBackdropChanged();
        dialogInterface.dismiss();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$40(Activity activity, Button button, View view) {
        String strMode = SkyIntroView.mode(activity);
        String str = "unlock";
        if ("unlock".equals(strMode)) {
            str = "boot";
        } else if ("boot".equals(strMode)) {
            str = "off";
        }
        Prefs.get(activity).edit().putString(Prefs.KEY_INTRO_ANIM_MODE, str).putBoolean(Prefs.KEY_INTRO_MODE_EXPLICIT, true).apply();
        button.setText(introModeLabel());
        if (this.introOutcome != null) {
            this.introOutcome.setText(introOutcomeText());
        }
    }

    static /* synthetic */ void lambda$new$41(Activity activity, View view) {
        Intent intent = new Intent(activity, (Class<?>) MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_PREVIEW_INTRO, true);
        intent.addFlags(603979776);
        activity.startActivity(intent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$43(final TextView textView, final Activity activity, View view) {
        textView.setText("Restoring animations…");
        SkyIntroView.restoreAnimations(activity, new Consumer() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda3
            @Override // java.util.function.Consumer
            public final void accept(Object obj) {
                ThemesPanel.this.lambda$new$42(textView, activity, (String) obj);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$42(TextView textView, Activity activity, String str) {
        textView.setText(str + StringUtils.LF + SkyIntroView.animationScaleState(activity));
        if (this.introOutcome != null) {
            this.introOutcome.setText(introOutcomeText());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$44(Activity activity, Button button, View view) {
        int i = 10;
        int i2 = Prefs.get(activity).getInt(Prefs.KEY_SKY_ANIM_BUDGET_SEC, 10);
        if (i2 != 5) {
            if (i2 == 10) {
                i = 20;
            } else {
                i = 30;
                if (i2 != 20) {
                    i = i2 == 30 ? 0 : 5;
                }
            }
        }
        Prefs.get(activity).edit().putInt(Prefs.KEY_SKY_ANIM_BUDGET_SEC, i).apply();
        button.setText(budgetLabel());
        notifyBackdropChanged();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$45(Activity activity, CompoundButton compoundButton, boolean z) {
        Profile.setShowClock(activity, z);
        this.previewClock.setVisibility(z ? 0 : 4);
        notifyBackdropChanged();
    }

    static /* synthetic */ void lambda$new$47(Activity activity, View view) {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT");
        intent.addCategory("android.intent.category.OPENABLE");
        intent.setType("image/*");
        activity.startActivityForResult(intent, REQ_PICK_PHOTO);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$48(Activity activity, View view) {
        boolean zEquals = "photo".equals(Ui.themeId(activity));
        try {
            Backgrounds.photoFile(activity).delete();
        } catch (Exception e) {
        }
        if ("photo".equals(Backgrounds.type(activity))) {
            Backgrounds.save(activity, Backgrounds.TYPE_COLOR, Backgrounds.DEFAULT_COLOR);
        }
        if (zEquals) {
            Ui.applyPreset(activity, UiTheme.byId("dark"));
            activity.recreate();
        } else {
            refreshAll();
        }
    }

    private LinearLayout choiceRow(String[][] strArr, String str, final ChoiceSetter choiceSetter) {
        int i;
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        int i2 = 0;
        while (i2 < strArr.length) {
            LinearLayout linearLayoutRow = Ui.row(this.act);
            int i3 = i2;
            i = i2 + 3;
            while (i3 < Math.min(i, strArr.length)) { // M2 loop exit restored
                {
                    final String[] strArr2 = strArr[i3];
                    Button button = Ui.button(this.act, strArr2[1], strArr2[0].equals(str));
                    button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda6
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            choiceSetter.set(strArr2[0]);
                        }
                    });
                    LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams.setMargins(Ui.dp(this.act, 2.0f), Ui.dp(this.act, 2.0f), Ui.dp(this.act, 2.0f), Ui.dp(this.act, 2.0f));
                    linearLayoutRow.addView(button, layoutParams);
                    i3++;
                }
            }
            linearLayoutColumn.addView(linearLayoutRow);
            i2 = i;
        }
        return linearLayoutColumn;
    }

    private LinearLayout sliderRow(final String str, int i, int i2, final String str2, final SliderSetter sliderSetter) {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        final TextView textViewText = Ui.text(this.act, str + ": " + i + str2, 15.0f, Ui.TEXT);
        linearLayoutColumn.addView(textViewText, Ui.wrap(0, 8, 0, 0, this.act));
        SeekBar seekBar = new SeekBar(this.act);
        seekBar.setMax(i2);
        seekBar.setProgress(i);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { // from class: app.control.launcher.ThemesPanel.3
            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onProgressChanged(SeekBar seekBar2, int i3, boolean z) {
                if (z) {
                    textViewText.setText(str + ": " + i3 + str2);
                    sliderSetter.set(i3);
                }
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStartTrackingTouch(SeekBar seekBar2) {
            }

            @Override // android.widget.SeekBar.OnSeekBarChangeListener
            public void onStopTrackingTouch(SeekBar seekBar2) {
            }
        });
        linearLayoutColumn.addView(seekBar);
        return linearLayoutColumn;
    }

    public void onResumePanel() {
        try {
            if (this.introOutcome != null) {
                this.introOutcome.setText(introOutcomeText());
            }
            refreshAll();
        } catch (Throwable th) {
        }
    }

    private String introOutcomeText() {
        String str;
        String strLastOutcome = SkyIntroView.lastOutcome(this.act);
        String strEligibleReason = SkyIntroView.eligibleReason(this.act);
        String strMode = SkyIntroView.mode(this.act);
        if ("boot".equals(strMode)) {
            str = "Mode: Boot only — won't play on unlock. Tap the mode button to change it. ";
        } else if ("off".equals(strMode)) {
            str = "Mode: Off — won't play at all. Tap the mode button to change it. ";
        } else {
            str = "Mode: Every unlock. ";
        }
        if (strLastOutcome.isEmpty()) {
            strLastOutcome = "none yet";
        }
        return str + "Last trigger: " + strLastOutcome + (strEligibleReason == null ? "" : " · would skip now: " + strEligibleReason);
    }

    private String budgetLabel() {
        int i = Prefs.get(this.act).getInt(Prefs.KEY_SKY_ANIM_BUDGET_SEC, 10);
        return i <= 0 ? "No budget" : i + " seconds";
    }

    private String landmarkPickLabel() {
        String strLandmarkOverride = Backgrounds.landmarkOverride(this.act);
        if ("auto".equals(strLandmarkOverride)) {
            return "Landmark: Auto — wherever I am";
        }
        return "Landmark: " + SkyLandmark.labelFor(strLandmarkOverride);
    }

    private String introModeLabel() {
        String strMode = SkyIntroView.mode(this.act);
        if ("boot".equals(strMode)) {
            return "Boot only";
        }
        return "off".equals(strMode) ? "Off" : "Every unlock";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void notifyBackdropChanged() {
        try {
            if (this.onBackdropChanged != null) {
                this.onBackdropChanged.run();
            }
        } catch (Throwable th) {
        }
    }

    private LinearLayout menuPackGrid() {
        int i;
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        String strMenuPackId = IconPacks.menuPackId(this.act);
        // 3.327: Mac card only where the personal
        // pack is actually in the APK.
        java.util.List<IconPacks.MenuPack> packs327 =
                new java.util.ArrayList<>();
        for (IconPacks.MenuPack p : IconPacks.MENU_PACKS) {
            if (PersonalIcons325.PACK_ID.equals(p.id)
                    && !PersonalIcons325.present(this.act)) {
                continue;
            }
            packs327.add(p);
        }
        IconPacks.MenuPack[] menuPacks327 =
                packs327.toArray(new IconPacks.MenuPack[0]);
        int i2 = 0;
        int i3 = 4;
        int[] iArr = {0, 1, 4, 6};
        int i4 = 0;
        while (i4 < menuPacks327.length) {
            LinearLayout linearLayoutRow = Ui.row(this.act);
            int i5 = i4;
            i = i4 + 2;
            while (i5 < Math.min(i, menuPacks327.length)) { // M2 loop exit restored
                {
                    final IconPacks.MenuPack menuPack = menuPacks327[i5];
                    LinearLayout linearLayoutPackCard = packCard(menuPack.name, menuPack.blurb, menuPack.id.equals(strMenuPackId));
                    LinearLayout linearLayoutRow2 = Ui.row(this.act);
                    linearLayoutRow2.setGravity(17);
                    int i6 = i2;
                    while (i6 < i3) {
                        int i7 = iArr[i6];
                        ImageView imageView = new ImageView(this.act);
                        imageView.setImageBitmap(menuPackBitmap(menuPack, i7));
                        int iDp = Ui.dp(this.act, 30.0f);
                        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
                        layoutParams.setMargins(Ui.dp(this.act, 2.0f), Ui.dp(this.act, 6.0f), Ui.dp(this.act, 2.0f), 0);
                        linearLayoutRow2.addView(imageView, layoutParams);
                        i6++;
                        strMenuPackId = strMenuPackId;
                        i3 = 4;
                    }
                    String str = strMenuPackId;
                    linearLayoutPackCard.addView(linearLayoutRow2);
                    linearLayoutPackCard.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda10
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ThemesPanel.this.lambda$menuPackGrid$50(menuPack, view);
                        }
                    });
                    LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams2.setMargins(Ui.dp(this.act, 3.0f), Ui.dp(this.act, 6.0f), Ui.dp(this.act, 3.0f), 0);
                    linearLayoutRow.addView(linearLayoutPackCard, layoutParams2);
                    i5++;
                    i2 = 0;
                    strMenuPackId = str;
                    i3 = 4;
                }
            }
            linearLayoutColumn.addView(linearLayoutRow);
            i4 = i;
            i3 = 4;
        }
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$menuPackGrid$50(IconPacks.MenuPack menuPack, View view) {
        IconPacks.setMenuPack(this.act, menuPack.id);
        boolean macBlocked327 = (PersonalIcons325.PACK_ID.equals(menuPack.id)
                || HolographicIcons328.PACK_ID.equals(menuPack.id))
                && !CustomIcons291.enabled(this.act);
        Toast.makeText(this.act, macBlocked327
                ? menuPack.name + " selected \u2014 turn Custom icons module ON to apply"
                : "Menu icons: " + menuPack.name, 0).show();
        this.act.recreate();
    }

    private LinearLayout appPackGrid() {
        int i;
        String str;
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        String strAppPackId = IconPacks.appPackId(this.act);
        int i2 = 0;
        while (i2 < IconPacks.APP_PACKS.length) {
            LinearLayout linearLayoutRow = Ui.row(this.act);
            int i3 = i2;
            i = i2 + 2;
            while (i3 < Math.min(i, IconPacks.APP_PACKS.length)) { // M2 loop exit restored
                {
                    final IconPacks.AppPack appPack = IconPacks.APP_PACKS[i3];
                    LinearLayout linearLayoutPackCard = packCard(appPack.name, appPack.blurb, appPack.id.equals(strAppPackId));
                    float f = 6.0f;
                    if (appPack.imageStyle != 0) {
                        LinearLayout linearLayoutRow2 = Ui.row(this.act);
                        linearLayoutRow2.setGravity(17);
                        int[] iArr = {15, 22, 36, 37};
                        int i4 = 0;
                        while (i4 < 4) {
                            int i5 = iArr[i4];
                            ImageView imageView = new ImageView(this.act);
                            imageView.setImageBitmap(glyphPackBitmap(appPack, i5));
                            int iDp = Ui.dp(this.act, 30.0f);
                            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
                            layoutParams.setMargins(Ui.dp(this.act, 2.0f), Ui.dp(this.act, f), Ui.dp(this.act, 2.0f), 0);
                            linearLayoutRow2.addView(imageView, layoutParams);
                            i4++;
                            strAppPackId = strAppPackId;
                            f = 6.0f;
                        }
                        str = strAppPackId;
                        linearLayoutPackCard.addView(linearLayoutRow2);
                    } else {
                        str = strAppPackId;
                        ImageView imageView2 = new ImageView(this.act);
                        imageView2.setImageBitmap(appPackBitmap(appPack));
                        int iDp2 = Ui.dp(this.act, 44.0f);
                        LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(iDp2, iDp2);
                        layoutParams2.gravity = 1;
                        layoutParams2.setMargins(0, Ui.dp(this.act, 6.0f), 0, 0);
                        linearLayoutPackCard.addView(imageView2, layoutParams2);
                    }
                    linearLayoutPackCard.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda14
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ThemesPanel.this.lambda$appPackGrid$51(appPack, view);
                        }
                    });
                    LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(0, -2, 1.0f);
                    layoutParams3.setMargins(Ui.dp(this.act, 3.0f), Ui.dp(this.act, 6.0f), Ui.dp(this.act, 3.0f), 0);
                    linearLayoutRow.addView(linearLayoutPackCard, layoutParams3);
                    i3++;
                    strAppPackId = str;
                }
            }
            linearLayoutColumn.addView(linearLayoutRow);
            i2 = i;
        }
        return linearLayoutColumn;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$appPackGrid$51(IconPacks.AppPack appPack, View view) {
        IconPacks.setAppPack(this.act, appPack.id);
        Toast.makeText(this.act, "App icons: " + appPack.name, 0).show();
        this.act.recreate();
    }

    private LinearLayout packCard(String str, String str2, boolean z) {
        LinearLayout linearLayout = new LinearLayout(this.act);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(Ui.roundedStroke(this.act, Ui.SURFACE, 14.0f, z ? Ui.ACCENT : Ui.LINE));
        int iDp = Ui.dp(this.act, 10.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewText = Ui.text(this.act, str, 15.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(this.act, 1));
        linearLayout.addView(textViewText);
        linearLayout.addView(Ui.text(this.act, str2, 12.0f, Ui.DIM));
        if (z) {
            linearLayout.addView(Ui.text(this.act, "Selected", 12.0f, Ui.ACCENT), Ui.wrap(0, 6, 0, 0, this.act));
        }
        return linearLayout;
    }

    private Bitmap menuPackBitmap(IconPacks.MenuPack menuPack, int i) {
        int iDp = Ui.dp(this.act, 30.0f);
        if (HolographicIcons328.PACK_ID.equals(menuPack.id)) {
            String[] labels328 = {"Home", "Browser", "Apps", "Camera"};
            int[] glyphs328 = {0, 1, 3, 15};
            int idx328 = i == 0 ? 0 : i == 1 ? 1 : i == 4 ? 2 : 3;
            return HolographicIcons328.bitmap(labels328[idx328], glyphs328[idx328], iDp, true, false);
        }
        if (PersonalIcons325.PACK_ID.equals(menuPack.id)) {
            String[] labels327 = {"Home", "Browser", "Apps", "Camera"};
            int idx327 = i == 0 ? 0 : i == 1 ? 1 : i == 4 ? 2 : 3;
            Bitmap mac327 = PersonalIcons325.previewBitmap(
                    this.act, labels327[idx327], iDp);
            if (mac327 != null) return mac327;
        }
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Paint paint = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Ui.TEXT);
        float f = iDp;
        paint.setStrokeWidth(0.085f * f);
        float f2 = f / 2.0f;
        IconPacks.drawGlyph(canvas, menuPack, i, f2, f2, f * 0.72f, paint);
        return bitmapCreateBitmap;
    }

    private Bitmap glyphPackBitmap(IconPacks.AppPack appPack, int i) {
        int iDp = Ui.dp(this.act, 36.0f);
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        IconPacks.GlyphIcon glyphIcon = new IconPacks.GlyphIcon(i, appPack.imageStyle, IconPacks.spectrumColorForGlyph(i));
        glyphIcon.setBounds(0, 0, iDp, iDp);
        glyphIcon.draw(canvas);
        return bitmapCreateBitmap;
    }

    private Bitmap appPackBitmap(IconPacks.AppPack appPack) {
        int iDp = Ui.dp(this.act, 52.0f);
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Bitmap bitmapCreateBitmap2 = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas2 = new Canvas(bitmapCreateBitmap2);
        Paint paint = new Paint(1);
        float f = iDp;
        paint.setShader(new LinearGradient(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, f, f, new int[]{-16727384, -13730570, -5222928}, (float[]) null, Shader.TileMode.CLAMP));
        canvas2.drawRect(SkyCycle.ICE_SOLID_C, SkyCycle.ICE_SOLID_C, f, f, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(-1);
        paint.setStrokeWidth(f * 0.075f);
        float[] fArr = {0.3f, 0.5f, 0.7f};
        float[] fArr2 = {0.62f, 0.38f, 0.55f};
        int i = 0;
        while (i < 3) {
            float f2 = f * fArr[i];
            int i2 = i;
            float[] fArr3 = fArr2;
            canvas2.drawLine(f * 0.2f, f2, f * 0.8f, f2, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas2.drawCircle(f * fArr3[i2], f2, 0.085f * f, paint);
            paint.setStyle(Paint.Style.STROKE);
            i = i2 + 1;
            fArr2 = fArr3;
            fArr = fArr;
        }
        Drawable bitmapDrawable = new BitmapDrawable(this.act.getResources(), bitmapCreateBitmap2);
        int iMax = Math.max(2, iDp / 16);
        if (appPack.shape != 0) {
            bitmapDrawable = new IconPacks.MaskedIcon(bitmapDrawable, appPack.shape);
        }
        int i3 = iDp - iMax;
        bitmapDrawable.setBounds(iMax, iMax, i3, i3);
        bitmapDrawable.draw(canvas);
        float f3 = iMax;
        float f4 = i3;
        RectF rectF = new RectF(f3, f3, f4, f4);
        if (appPack.shape == 9) {
            float f5 = f * 0.055f;
            rectF.inset(f5, f5);
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Ui.isLightTheme(this.act) ? -871361512 : -419430401);
        paint.setStrokeWidth(Math.max(2.0f, f * 0.045f));
        float strokeWidth = paint.getStrokeWidth() / 2.0f;
        RectF rectF2 = new RectF(rectF);
        rectF2.inset(strokeWidth, strokeWidth);
        canvas.drawPath(IconPacks.appShapePath(appPack.shape, rectF2), paint);
        return bitmapCreateBitmap;
    }

    private Bitmap glyphBitmap(int i) {
        int iDp = Ui.dp(this.act, 26.0f);
        if (PersonalIcons325.selected(this.act)) {
            String[] labels327 = {"Home", "Browser", "Walkie", "Apps"};
            if (i >= 0 && i < labels327.length) {
                Bitmap mac327 = PersonalIcons325.previewBitmap(
                        this.act, labels327[i], iDp);
                if (mac327 != null) return mac327;
            }
        }
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(iDp, iDp, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        Paint paint = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Ui.TEXT);
        float f = iDp;
        paint.setStrokeWidth(0.09f * f);
        float f2 = f / 2.0f;
        PageGlyphs.draw(canvas, i, f2, f2, f * 0.92f, paint);
        return bitmapCreateBitmap;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateScrimLabel() {
        this.scrimLabel.setText("Dim: " + Backgrounds.scrim(this.act) + "%");
    }

    private void updateDensityLabel() {
        this.densityLabel.setText("Display density: " + Ui.displayDensity(this.act));
    }

    private String selectedThemeId() {
        String strThemeId = Ui.themeId(this.act);
        if (strThemeId.isEmpty()) {
            return Ui.isLightTheme(this.act) ? "light" : "dark";
        }
        return strThemeId;
    }

    private void buildThemeGrid() {
        this.themeGrid.removeAllViews();
        String strSelectedThemeId = selectedThemeId();
        for (UiTheme.Preset preset : UiTheme.PRESETS) {
            this.themeGrid.addView(themeCard(preset, preset.id.equals(strSelectedThemeId)), Ui.wrap(0, 6, 0, 0, this.act));
        }
    }

    private View themeCard(final UiTheme.Preset preset, boolean z) {
        UiTheme uiTheme = preset.theme;
        LinearLayout linearLayout = new LinearLayout(this.act);
        linearLayout.setOrientation(1);
        linearLayout.setBackground(Ui.roundedStroke(this.act, uiTheme.bg, 14.0f, z ? uiTheme.accent : uiTheme.line));
        int iDp = Ui.dp(this.act, 12.0f);
        linearLayout.setPadding(iDp, iDp, iDp, iDp);
        LinearLayout linearLayout2 = new LinearLayout(this.act);
        linearLayout2.setOrientation(1);
        linearLayout2.setBackground(Ui.roundedStroke(this.act, uiTheme.surface, 9.0f, uiTheme.line));
        linearLayout2.setPadding(iDp, Ui.dp(this.act, 10.0f), iDp, Ui.dp(this.act, 10.0f));
        TextView textViewText = Ui.text(this.act, preset.name, 17.0f, uiTheme.text);
        textViewText.setTypeface(Ui.typeface(this.act, 1));
        linearLayout2.addView(textViewText);
        linearLayout2.addView(Ui.text(this.act, preset.blurb, 13.0f, uiTheme.dim));
        LinearLayout linearLayoutRow = Ui.row(this.act);
        int[] iArr = {uiTheme.bg, uiTheme.surface, uiTheme.text, uiTheme.accent};
        for (int i = 0; i < 4; i++) {
            int i2 = iArr[i];
            View view = new View(this.act);
            view.setBackground(circleDrawable(i2, false));
            int iDp2 = Ui.dp(this.act, 22.0f);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp2, iDp2);
            layoutParams.setMargins(0, Ui.dp(this.act, 8.0f), Ui.dp(this.act, 6.0f), 0);
            linearLayoutRow.addView(view, layoutParams);
        }
        linearLayout2.addView(linearLayoutRow);
        linearLayout.addView(linearLayout2);
        if (z) {
            linearLayout.addView(Ui.text(this.act, "Selected", 13.0f, uiTheme.accent), Ui.wrap(0, 8, 0, 0, this.act));
        }
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                ThemesPanel.this.lambda$themeCard$52(preset, view2);
            }
        });
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$themeCard$52(UiTheme.Preset preset, View view) {
        Ui.applyPreset(this.act, preset);
        this.act.recreate();
    }

    private void refreshAll() {
        String str;
        String str2;
        this.previewClock.setText(new SimpleDateFormat("h:mm", Locale.getDefault()).format(new Date()));
        if (this.skySwitch != null) {
            this.skySwitch.setChecked(Backgrounds.skyEnabled(this.act));
        }
        if (this.hourArcSwitch != null) {
            this.hourArcSwitch.setChecked(Backgrounds.hourArcEnabled(this.act));
        }
        if (this.clockSwitch != null) {
            this.clockSwitch.setChecked(Prefs.showClock(this.act));
            this.previewClock.setVisibility(Prefs.showClock(this.act) ? 0 : 4);
        }
        buildThemeGrid();
        boolean zPhotoPresent = Backgrounds.photoPresent(this.act);
        TextView textView = this.photoThemeState;
        if (!zPhotoPresent) {
            str = "Pick a photo below, then build a theme from its colors.";
        } else if ("photo".equals(selectedThemeId())) {
            str = "The photo theme is active. Create it again after changing the photo to rebuild its colors.";
        } else {
            str = "Build text and surface colors from your photo's average and most vibrant colors.";
        }
        textView.setText(str);
        this.photoThemeButton.setEnabled(zPhotoPresent);
        buildColorGrid();
        buildGradientGrid();
        TextView textView2 = this.photoState;
        if (zPhotoPresent) {
            str2 = "A photo is set on this device.";
        } else {
            str2 = "No photo on this device.";
        }
        textView2.setText(str2);
        this.preview.refresh();
        notifyBackdropChanged();
    }

    private void buildColorGrid() {
        this.colorGrid.removeAllViews();
        GridLayout gridLayout = new GridLayout(this.act);
        gridLayout.setColumnCount(4);
        String strValue = Backgrounds.TYPE_COLOR.equals(Backgrounds.type(this.act)) ? Backgrounds.value(this.act) : "";
        for (final String[] strArr : Backgrounds.COLORS) {
            gridLayout.addView(swatchCell(circleDrawable(Backgrounds.colorOf(strArr[1], Ui.BG), strArr[1].equalsIgnoreCase(strValue)), strArr[0], new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda8
                @Override // java.lang.Runnable
                public final void run() {
                    ThemesPanel.this.lambda$buildColorGrid$53(strArr);
                }
            }));
        }
        this.colorGrid.addView(gridLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildColorGrid$53(String[] strArr) {
        Backgrounds.save(this.act, Backgrounds.TYPE_COLOR, strArr[1]);
        refreshAll();
    }

    private void buildGradientGrid() {
        this.gradientGrid.removeAllViews();
        GridLayout gridLayout = new GridLayout(this.act);
        gridLayout.setColumnCount(3);
        Object objValue = Backgrounds.TYPE_GRADIENT.equals(Backgrounds.type(this.act)) ? Backgrounds.value(this.act) : "";
        for (final String[] strArr : Backgrounds.GRADIENTS) {
            GradientDrawable gradientDrawable = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Backgrounds.colorOf(strArr[1], Ui.BG), Backgrounds.colorOf(strArr[2], Ui.BG)});
            gradientDrawable.setCornerRadius(Ui.dp(this.act, 8.0f));
            if (strArr[0].equals(objValue)) {
                gradientDrawable.setStroke(Ui.dp(this.act, 2.0f), Ui.ACCENT);
            }
            gridLayout.addView(swatchCell(gradientDrawable, strArr[0], new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    ThemesPanel.this.lambda$buildGradientGrid$54(strArr);
                }
            }));
        }
        this.gradientGrid.addView(gridLayout);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildGradientGrid$54(String[] strArr) {
        Backgrounds.save(this.act, Backgrounds.TYPE_GRADIENT, strArr[0]);
        refreshAll();
    }

    private GradientDrawable circleDrawable(int i, boolean z) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setShape(1);
        gradientDrawable.setColor(i);
        gradientDrawable.setStroke(Ui.dp(this.act, z ? 3.0f : 1.0f), z ? Ui.ACCENT : Ui.LINE);
        return gradientDrawable;
    }

    private View swatchCell(Drawable drawable, String str, final Runnable runnable) {
        LinearLayout linearLayoutColumn = Ui.column(this.act);
        linearLayoutColumn.setGravity(17);
        linearLayoutColumn.setPadding(Ui.dp(this.act, 4.0f), Ui.dp(this.act, 6.0f), Ui.dp(this.act, 4.0f), Ui.dp(this.act, 6.0f));
        View view = new View(this.act);
        view.setBackground(drawable);
        int iDp = Ui.dp(this.act, 44.0f);
        linearLayoutColumn.addView(view, new LinearLayout.LayoutParams(iDp, iDp));
        TextView textViewText = Ui.text(this.act, str, 10.0f, Ui.DIM);
        textViewText.setGravity(17);
        linearLayoutColumn.addView(textViewText);
        linearLayoutColumn.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                runnable.run();
            }
        });
        return linearLayoutColumn;
    }

    public boolean onActivityResultPanel(int i, int i2, Intent intent) {
        if (i != 7401 || i2 != -1 || intent == null || intent.getData() == null) {
            return false;
        }
        final Uri data = intent.getData();
        try {
            this.act.getContentResolver().takePersistableUriPermission(data, 1);
        } catch (Exception e) {
        }
        Toast.makeText(this.act, "Copying photo…", 0).show();
        new Thread(new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.this.lambda$onActivityResultPanel$57(data);
            }
        }, "bg-photo").start();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResultPanel$57(Uri uri) {
        final boolean zCopyPhoto = copyPhoto(uri);
        this.act.runOnUiThread(new Runnable() { // from class: app.control.launcher.ThemesPanel$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ThemesPanel.this.lambda$onActivityResultPanel$56(zCopyPhoto);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onActivityResultPanel$56(boolean z) {
        if (z) {
            Backgrounds.save(this.act, "photo", "");
            if ("photo".equals(Ui.themeId(this.act)) && PhotoTheme.create(this.act)) {
                Ui.refreshTheme(this.act);
                Toast.makeText(this.act, "Photo set — theme rebuilt.", 0).show();
                this.act.recreate();
                return;
            }
            Toast.makeText(this.act, "Photo set.", 0).show();
        } else {
            Toast.makeText(this.act, "That image couldn't be read.", 1).show();
        }
        refreshAll();
    }

    private boolean copyPhoto(Uri uri) {
        try {
            InputStream inputStreamOpenInputStream = this.act.getContentResolver().openInputStream(uri);
            if (inputStreamOpenInputStream == null) {
                if (inputStreamOpenInputStream != null) {
                    inputStreamOpenInputStream.close();
                }
                return false;
            }
            try {
                Bitmap bitmapDecodeStream = BitmapFactory.decodeStream(inputStreamOpenInputStream);
                if (bitmapDecodeStream == null) {
                    if (inputStreamOpenInputStream != null) {
                        inputStreamOpenInputStream.close();
                    }
                    return false;
                }
                int iMax = Math.max(bitmapDecodeStream.getWidth(), bitmapDecodeStream.getHeight());
                if (iMax > 1600) {
                    float f = 1600.0f / iMax;
                    bitmapDecodeStream = Bitmap.createScaledBitmap(bitmapDecodeStream, Math.round(bitmapDecodeStream.getWidth() * f), Math.round(bitmapDecodeStream.getHeight() * f), true);
                }
                FileOutputStream fileOutputStream = new FileOutputStream(Backgrounds.photoFile(this.act));
                try {
                    bitmapDecodeStream.compress(Bitmap.CompressFormat.JPEG, 88, fileOutputStream);
                    fileOutputStream.close();
                    if (inputStreamOpenInputStream != null) {
                        inputStreamOpenInputStream.close();
                    }
                    return true;
                } catch (Throwable th) {
                    try {
                        fileOutputStream.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            } catch (Throwable th3) {
                if (inputStreamOpenInputStream != null) {
                    try {
                        inputStreamOpenInputStream.close();
                    } catch (Throwable th4) {
                        th3.addSuppressed(th4);
                    }
                }
                throw th3;
            }
            // M2: unreachable return false removed (inner try returns/throws)
        } catch (Exception e) {
            return false;
        }
    }
}
