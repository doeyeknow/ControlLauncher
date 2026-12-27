/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.lang.reflect.Array;
import java.util.Calendar;
import java.util.Iterator;
import java.util.Locale;
import org.apache.commons.compress.archivers.tar.TarConstants;
import org.apache.commons.compress.archivers.zip.UnixStat;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.crypto.params.Ed448PrivateKeyParameters;

public final class SkyCycle {
    public static final float ARC_HEIGHT_FRAC = 0.16f;
    private static final int BIRD_GOOSE = 1;
    private static final int BIRD_HAWK = 3;
    private static final int BIRD_HERON = 2;
    private static final int BIRD_SONG = 0;
    public static final float BODY_HORIZON_FRAC = 0.72f;
    private static final int BUG_BEE = 2;
    private static final int BUG_BUTTERFLY = 1;
    private static final int BUG_DRAGONFLY = 0;
    private static final int DAY_END_MIN = 1080;
    private static final int DAY_START_MIN = 360;
    public static final float FADE_END_SCALE = 0.72f;
    public static final float ICE_START_C = 3.0f;
    public static final float LAKE_TOP_FRAC = 0.78f;
    private static final int MOON_COLOR = -1512203;
    private static final int MOON_CRATER = -3551267;
    public static final float MOON_HORIZON_DIAMETER_FRAC = 0.044f;
    public static final float MOUNTAIN_COLD_C = -10.0f;
    public static final float MOUNTAIN_MIN_SCALE = 0.55f;
    public static final float MOUNTAIN_WARM_C = 30.0f;
    public static final float SIZE_AT_HORIZON = 1.0f;
    public static final float SIZE_AT_PEAK = 6.0f;
    private static final int STAR_COUNT = 190;
    private static final int SUN_COLOR = -10389;
    private static final int SUN_GLOW = -13986;
    public static final float SUN_HORIZON_DIAMETER_FRAC = 0.05f;
    private static final int WATER_BASS = 1;
    private static final int WATER_CATFISH = 2;
    private static final int WATER_DOLPHIN = 3;
    private static final int WATER_GATOR = 5;
    private static final int WATER_SEAL = 4;
    private static final int WATER_TROUT = 0;
    private static final int WATER_WHALE = 6;
    private static Bitmap backCache;
    private static long drawFrames;
    private static long easeLastMs;
    private static Bitmap midCache;
    public static final String[] COLOR_NAMES = {"Azure", "Lagoon", "Teal", "Emerald", "Leaf", "Chartreuse", "Gold", "Amber", "Coral", "Rose", "Magenta", "Violet"};
    private static final int[][] PALETTE = {new int[]{-14856567, -9459492}, new int[]{-15376779, -11557960}, new int[]{-15763858, -12207962}, new int[]{-15368131, -10700673}, new int[]{-12617186, -8079281}, new int[]{-9728494, -4863668}, new int[]{-7710208, -1854655}, new int[]{-6665713, -1537733}, new int[]{-5883358, -1013141}, new int[]{-7461817, -2531970}, new int[]{-8770965, -4694109}, new int[]{-11850109, -7639097}};
    private static float easedMountain = -1.0f;
    private static float easedIce = -1.0f;
    public static final float ICE_SOLID_C = 0.0f;
    private static final float[][] SEASON_KEYS = {new float[]{1.0f, ICE_SOLID_C}, new float[]{74.0f, ICE_SOLID_C}, new float[]{105.0f, 0.45f}, new float[]{135.0f, 0.85f}, new float[]{166.0f, 1.0f}, new float[]{243.0f, 1.0f}, new float[]{273.0f, 0.95f}, new float[]{304.0f, 0.55f}, new float[]{334.0f, 0.08f}, new float[]{365.0f, ICE_SOLID_C}};
    private static final int[] SEASON_COLORS = {-7705782, -7705782, -6501525, -9456553, -12681926, -13275078, -2061778, -3714772, -6661584, -7705782};
    private static float drawMsEma = -1.0f;
    private static String layerKey = "";
    private static final double WILDLIFE_PHASE_S = Math.random() * 3600.0d;

    public static final class Intro {
        public float mountainT = 1.0f;
        public float simMins = -1.0f;
        public float grassT = 1.0f;
    }

    private SkyCycle() {
    }

    public static void draw(Canvas canvas, int i, int i2, long j) {
        draw(canvas, i, i2, j, null, 0L, false);
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2) {
        draw(canvas, i, i2, j, snapshot, j2, false);
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z) {
        draw(canvas, i, i2, j, snapshot, j2, z, false);
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2) {
        draw(canvas, i, i2, j, snapshot, j2, z, z2, 0.45f);
    }

    public static float mountainScaleForTemp(float f) {
        if (Float.isNaN(f)) {
            return 1.0f;
        }
        float fClamp01 = clamp01((f - (-10.0f)) / 40.0f);
        return (fClamp01 * fClamp01 * (3.0f - (fClamp01 * 2.0f)) * 0.45f) + 0.55f;
    }

    public static float iceForTemp(float f) {
        if (Float.isNaN(f)) {
            return ICE_SOLID_C;
        }
        float fClamp01 = clamp01((3.0f - f) / 3.0f);
        return fClamp01 * fClamp01 * (3.0f - (fClamp01 * 2.0f));
    }

    private static float[] easedTempState(float f, float f2) {
        long jCurrentTimeMillis = System.currentTimeMillis();
        if (easedMountain < ICE_SOLID_C) {
            easedMountain = f;
            easedIce = f2;
            easeLastMs = jCurrentTimeMillis;
        } else {
            float fMin = Math.min(1.0f, Math.max(0L, jCurrentTimeMillis - easeLastMs) / 4000.0f);
            easeLastMs = jCurrentTimeMillis;
            float f3 = fMin * 3.0f;
            easedMountain += (f - easedMountain) * Math.min(1.0f, f3);
            easedIce += (f2 - easedIce) * Math.min(1.0f, f3);
            if (Math.abs(f - easedMountain) < 0.005f) {
                easedMountain = f;
            }
            if (Math.abs(f2 - easedIce) < 0.005f) {
                easedIce = f2;
            }
        }
        return new float[]{Math.round(easedMountain * 100.0f) / 100.0f, Math.round(easedIce * 100.0f) / 100.0f};
    }

    public static String describeTempScene(Context context, SkyWeather.Snapshot snapshot, boolean z) {
        String str;
        String str2;
        if (snapshot == null || Float.isNaN(snapshot.tempC)) {
            return "No temperature reading yet, so the mountains stand at full height and the lake is open water. Temperature arrives with the weather (location permission already granted, last known fix).";
        }
        float f = snapshot.tempC;
        int iRound = Math.round(mountainScaleForTemp(f) * 100.0f);
        float fIceForTemp = iceForTemp(f);
        if (fIceForTemp <= ICE_SOLID_C) {
            str = "the lake is open water";
        } else if (fIceForTemp >= 1.0f) {
            str = "the lake is frozen solid";
        } else {
            str = "the lake is icing over from the edges (" + Math.round(fIceForTemp * 100.0f) + "% frozen)";
        }
        String temp = Backgrounds.formatTemp(context, f);
        if (z) {
            str2 = "Mountains stand at " + iRound + "% height (55% at " + Backgrounds.formatTemp(context, -10.0f) + " or colder, full height at " + Backgrounds.formatTemp(context, 30.0f) + " or warmer), and ";
        } else {
            str2 = "Mountain temperature-following is off, and ";
        }
        return "Outside: " + temp + ". " + str2 + str + " (ice starts near " + Backgrounds.formatTemp(context, 3.0f) + ", solid at " + Backgrounds.formatTemp(context, ICE_SOLID_C) + " or below).";
    }

    public static float leafDensity(int i) {
        return seasonLerp(i, true);
    }

    public static int canopyColor(int i) {
        int length = SEASON_KEYS.length;
        int iMax = Math.max(1, Math.min(365, i));
        int i2 = 0;
        while (true) {
            int i3 = length - 1;
            if (i2 < i3) {
                float f = SEASON_KEYS[i2][0];
                int i4 = i2 + 1;
                float f2 = SEASON_KEYS[i4][0];
                float f3 = iMax;
                if (f3 < f || f3 > f2) {
                    i2 = i4;
                } else {
                    float f4 = f2 <= f ? ICE_SOLID_C : (f3 - f) / (f2 - f);
                    return mix(SEASON_COLORS[i2], SEASON_COLORS[i4], f4 * f4 * (3.0f - (f4 * 2.0f)));
                }
            } else {
                return SEASON_COLORS[i3];
            }
        }
    }

    private static float seasonLerp(int i, boolean z) {
        int length = SEASON_KEYS.length;
        int iMax = Math.max(1, Math.min(365, i));
        int i2 = 0;
        while (true) {
            int i3 = length - 1;
            if (i2 < i3) {
                float f = SEASON_KEYS[i2][0];
                int i4 = i2 + 1;
                float f2 = SEASON_KEYS[i4][0];
                float f3 = iMax;
                if (f3 < f || f3 > f2) {
                    i2 = i4;
                } else {
                    float f4 = f2 <= f ? ICE_SOLID_C : (f3 - f) / (f2 - f);
                    return SEASON_KEYS[i2][1] + ((SEASON_KEYS[i4][1] - SEASON_KEYS[i2][1]) * f4 * f4 * (3.0f - (f4 * 2.0f)));
                }
            } else {
                return SEASON_KEYS[i3][1];
            }
        }
    }

    public static String seasonName(int i) {
        int iMax = Math.max(1, Math.min(365, i));
        if (iMax < 80) {
            return "winter";
        }
        if (iMax < 172) {
            return "spring";
        }
        if (iMax < 266) {
            return "summer";
        }
        return iMax < 355 ? "fall" : "winter";
    }

    public static String describeSeason(long j) {
        String str;
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        int i = calendar.get(6);
        float fLeafDensity = leafDensity(i);
        if (fLeafDensity <= 0.02f) {
            str = "the deciduous trees are bare";
        } else if (fLeafDensity < 0.6f && i < 172) {
            str = "buds and new leaves are growing in";
        } else if (fLeafDensity < 0.6f) {
            str = "leaves are thinning and falling";
        } else if (i >= 266 && i < 355) {
            str = "leaves are turning gold, orange and red";
        } else {
            str = "the canopy is full and green";
        }
        return "Season: " + seasonName(i) + " (northern hemisphere, by date) — " + str + " (" + Math.round(fLeafDensity * 100.0f) + "% leaf cover). Pines stay evergreen.";
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2, float f) {
        draw(canvas, i, i2, j, snapshot, j2, z, z2, f, null);
    }

    public static float avgDrawMs() {
        return drawMsEma;
    }

    public static long drawFrames() {
        return drawFrames;
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2, float f, Intro intro) {
        draw(canvas, i, i2, j, snapshot, j2, z, z2, f, intro, true);
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2, float f, Intro intro, boolean z3) {
        draw(canvas, i, i2, j, snapshot, j2, z, z2, f, intro, z3, null);
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2, float f, Intro intro, boolean z3, String str) {
        draw(canvas, i, i2, j, snapshot, j2, z, z2, f, intro, z3, str, null);
    }

    public static void draw(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2, float f, Intro intro, boolean z3, String str, SceneStats.Levels levels) {
        long jNanoTime = System.nanoTime();
        drawScene(canvas, i, i2, j, snapshot, j2, z, z2, f, intro, z3, str, levels);
        float fNanoTime = (System.nanoTime() - jNanoTime) / 1000000.0f;
        if (drawMsEma >= ICE_SOLID_C) {
            fNanoTime = (fNanoTime * 0.1f) + (drawMsEma * 0.9f);
        }
        drawMsEma = fNanoTime;
        drawFrames++;
    }

    /* JADX WARN: Code duplicated, block: B:128:0x0276  */
    /* JADX WARN: Code duplicated, block: B:129:0x0283  */
    /* JADX WARN: Code duplicated, block: B:131:0x0289  */
    /* JADX WARN: Code duplicated, block: B:132:0x02be  */
    /* JADX WARN: Code duplicated, block: B:139:0x02e9  */
    /* JADX WARN: Code duplicated, block: B:141:0x031b  */
    /* JADX WARN: Code duplicated, block: B:142:0x0322  */
    /* JADX WARN: Code duplicated, block: B:148:0x033c  */
    /* JADX WARN: Code duplicated, block: B:149:0x034c  */
    /* JADX WARN: Code duplicated, block: B:155:0x0387  */
    /* JADX WARN: Code duplicated, block: B:157:0x038b  */
    /* JADX WARN: Code duplicated, block: B:158:0x038e  */
    /* JADX WARN: Code duplicated, block: B:161:0x039a  */
    /* JADX WARN: Code duplicated, block: B:162:0x03b7  */
    /* JADX WARN: Code duplicated, block: B:164:0x0406  */
    /* JADX WARN: Code duplicated, block: B:168:0x0448  */
    /* JADX WARN: Code duplicated, block: B:171:0x048f  */
    /* JADX WARN: Code duplicated, block: B:172:0x0492  */
    /* JADX WARN: Code duplicated, block: B:175:0x04c2  */
    /* JADX WARN: Code duplicated, block: B:178:0x04de  */
    /* JADX WARN: Code duplicated, block: B:181:0x04e2  */
    /* JADX WARN: Code duplicated, block: B:183:0x04e5  */
    /* JADX WARN: Code duplicated, block: B:184:0x04f3  */
    /* JADX WARN: Code duplicated, block: B:188:0x0504  */
    /* JADX WARN: Code duplicated, block: B:190:0x0513  */
    /* JADX WARN: Code duplicated, block: B:193:? A[RETURN, SYNTHETIC] */
    private static void drawScene(Canvas canvas, int i, int i2, long j, SkyWeather.Snapshot snapshot, long j2, boolean z, boolean z2, float f, Intro intro, boolean z3, String str, SceneStats.Levels levels) {
        float fClamp01;
        float fMountainScaleForTemp;
        float fIceForTemp;
        float f2;
        float fClamp02;
        float fClamp03;
        int i3;
        boolean z4 = false; // M2: large-canvas/no-intro road sets true below; intro road keeps false
        int i4;
        int iQuantize;
        boolean z5;
        int i5;
        float f3;
        Canvas canvas2;
        float f4;
        float f5;
        float fWindFactor;
        float fClamp04;
        SceneStats.Levels levels2;
        float fClamp05;
        int i6;
        int i7;
        SceneStats.Levels levels3 = levels == null ? new SceneStats.Levels() : levels;
        if (Float.isNaN(levels3.grass)) {
            fClamp01 = f;
        } else {
            fClamp01 = (clamp01(levels3.grass) * 0.88f) + 0.12f;
        }
        if (canvas == null || i <= 0 || i2 <= 0) {
            return;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        float f6 = (calendar.get(11) * 60.0f) + calendar.get(12) + (calendar.get(13) / 60.0f) + (calendar.get(14) / 60000.0f);
        if (intro != null && intro.simMins >= ICE_SOLID_C) {
            f6 = ((intro.simMins % 1440.0f) + 1440.0f) % 1440.0f;
        }
        float f7 = f6 / 60.0f;
        float f8 = (f6 % 60.0f) / 60.0f;
        int[] iArrSkyColors = skyColors(f7, f8);
        float fSkyDarkness = skyDarkness(f7, f8);
        int i8 = snapshot == null ? 0 : snapshot.condition;
        float f9 = snapshot == null ? Float.NaN : snapshot.tempC;
        float f10 = 0.45f;
        if (!Float.isNaN(levels3.mountains)) {
            fMountainScaleForTemp = (clamp01(levels3.mountains) * 0.45f) + 0.55f;
        } else {
            fMountainScaleForTemp = z3 ? mountainScaleForTemp(f9) : 1.0f;
        }
        if (!Float.isNaN(levels3.lake)) {
            fIceForTemp = 1.0f - clamp01(levels3.lake);
        } else {
            fIceForTemp = iceForTemp(f9);
        }
        float[] fArrEasedTempState = easedTempState(fMountainScaleForTemp, fIceForTemp);
        float f11 = fArrEasedTempState[0];
        float f12 = fArrEasedTempState[1];
        int i9 = calendar.get(6);
        if (i8 == 3) {
            f2 = 0.38f;
        } else if (i8 == 7) {
            f2 = 0.42f;
        } else if (i8 == 4) {
            f2 = 0.34f;
        } else if (i8 == 5) {
            f2 = 0.26f;
        } else if (i8 == 6) {
            f2 = 0.2f;
        } else {
            f2 = i8 == 2 ? 0.1f : ICE_SOLID_C;
        }
        int iMix = mix(iArrSkyColors[0], -10852747, f2);
        int iMix2 = mix(iArrSkyColors[1], -7695198, f2 * 0.8f);
        float f13 = 0.28f;
        if (fSkyDarkness > ICE_SOLID_C) {
            iMix = scaleColor(iMix, 1.0f - (0.58f * fSkyDarkness));
            iMix2 = scaleColor(iMix2, 1.0f - (fSkyDarkness * 0.28f));
        }
        Paint paint = new Paint(1);
        float f14 = i2;
        float f15 = f14 * 0.78f;
        float f16 = f14 * 0.72f;
        float f17 = f14 * 0.16f;
        if (i8 == 1 || i8 == 0) {
            f13 = 1.0f;
        } else if (i8 == 2) {
            f13 = 0.65f;
        } else if (i8 != 3) {
            if (i8 == 6) {
                f13 = 0.16f;
            } else if (i8 == 5) {
                f13 = 0.14f;
            } else {
                f13 = i8 == 4 ? 0.1f : 0.08f;
            }
        }
        float f18 = f13 * fSkyDarkness;
        if (Float.isNaN(levels3.stars)) {
            fClamp02 = f18;
        } else {
            fClamp02 = clamp01(f18 * ((clamp01(levels3.stars) * 1.9f) + 0.1f));
        }
        boolean z6 = f6 >= 360.0f && f6 < 1080.0f;
        float f19 = z6 ? (f6 - 360.0f) / 720.0f : ((((f6 - 1080.0f) % 1440.0f) + 1440.0f) % 1440.0f) / 720.0f;
        float[] fArrArcPos = arcPos(i, f16, f17, f19);
        float fBodyRadius = bodyRadius(i, i2, z6) * bodyScale(f19);
        float f20 = f19;
        if (Float.isNaN(levels3.body)) {
            fClamp03 = fBodyRadius;
        } else {
            fClamp03 = fBodyRadius * ((clamp01(levels3.body) * 1.05f) + 0.55f);
        }
        if (i8 == 1 || i8 == 0) {
            f10 = 1.0f;
        } else if (i8 == 2) {
            f10 = 0.85f;
            f16 = f16;
        } else if (i8 == 6) {
            f16 = f16;
            f10 = 0.55f;
        } else {
            f16 = f16;
            if (i8 != 5) {
                if (i8 == 3) {
                    f10 = 0.35f;
                } else {
                    f10 = i8 == 7 ? 0.3f : 0.22f;
                }
            }
        }
        float fMoonIllumination = f10 * (((z6 ? 1.0f : (float) moonIllumination(j)) * 0.65f) + 0.35f);
        if (intro == null) {
            i3 = iMix2;
            if (((long) i) * ((long) i2) >= 500000) {
                z4 = true;
            }
            if (z4) {
                i4 = iMix;
                iQuantize = i3;
            } else {
                int iQuantize2 = quantize(iMix);
                iQuantize = quantize(i3);
                i4 = iQuantize2;
            }
            if (z4) {
                i5 = i8;
                z5 = z6;
                f3 = ICE_SOLID_C;
                ensureLayerCache(i, i2, f15, i4, iQuantize, fClamp02, fSkyDarkness, i5, z5, f11, f12, str, i9);
            } else {
                z5 = z6;
                i5 = i8;
                f3 = ICE_SOLID_C;
            }
            if (z4 || backCache == null || midCache == null) {
                canvas2 = canvas;
                f4 = f17;
                paint.setShader(new LinearGradient(ICE_SOLID_C, ICE_SOLID_C, ICE_SOLID_C, (float) i2, i4, iQuantize, Shader.TileMode.CLAMP));
                canvas.drawRect(ICE_SOLID_C, ICE_SOLID_C, i, (float) i2, paint);
                paint.setShader(null);
                f5 = fClamp02;
                if (f5 > 0.05f) {
                    drawStars(canvas2, i, i2, f5);
                }
            } else {
                canvas2 = canvas;
                f4 = f17;
                canvas2.drawBitmap(backCache, f3, f3, paint);
                f5 = fClamp02;
            }
            if (z2 && f5 > 0.05f) {
                drawStarTwinkle(canvas, i, i2, f5, j2);
            }
            if (z5) {
                drawSun(canvas, i, f16, fArrArcPos, fClamp03, f10);
            } else {
                drawMoon(canvas, i, f16, fArrArcPos, fClamp03, f10, j, f20);
            }
            SceneStats.Levels levels4 = levels3;
            drawClouds(canvas, i, i2, snapshot, j2, fSkyDarkness, levels4.clouds);
            fWindFactor = windFactor(snapshot);
            if (!z4 && midCache != null) {
                canvas2.drawBitmap(midCache, f3, f3, paint);
                levels4 = levels4;
                f4 = f4;
            } else {
                if (intro == null) {
                    fClamp04 = 1.0f;
                } else {
                    fClamp04 = clamp01(intro.mountainT);
                }
                if (fClamp04 >= 1.0f) {
                    drawMountains(canvas, i, i2, f15, iQuantize, fSkyDarkness, j2, fWindFactor, z2, f11);
                } else {
                    float f21 = i;
                    float f22 = (1.0f - fClamp04) * f21 * 0.55f;
                    canvas.save();
                    float f23 = f21 / 2.0f;
                    canvas2.clipRect(f3, f3, f23, f14);
                    canvas2.translate(-f22, f3);
                    int i10 = iQuantize;
                    drawMountains(canvas, i, i2, f15, i10, fSkyDarkness, j2, fWindFactor, z2, f11);
                    canvas.restore();
                    canvas.save();
                    canvas2.clipRect(f23, f3, f21, f14);
                    canvas2.translate(f22, f3);
                    drawMountains(canvas, i, i2, f15, i10, fSkyDarkness, j2, fWindFactor, z2, f11);
                    canvas.restore();
                }
                if (str != null) {
                    SkyLandmark.draw(canvas, i, i2, f15, fSkyDarkness, i9, f12, str, fClamp04);
                }
                drawLakeBase(canvas, i, i2, f15, iQuantize, fSkyDarkness, z5, f12);
            }
            levels2 = levels4;
            drawSignalTower(canvas, i, i2, f15, fSkyDarkness, j2, z2, levels2.signalTower, levels2.openWifi);
            if (z) {
                drawHourArc(canvas, i, i2, f16, f4, z5, calendar.get(11), fSkyDarkness);
            }
            drawLakeDynamic(canvas, i, i2, f15, iQuantize, fSkyDarkness, fArrArcPos[0], fClamp03, z5, fMoonIllumination * (1.0f - f12), i5, j2, fWindFactor, f12, levels2.ripples);
            if (intro == null) {
                fClamp05 = 1.0f;
            } else {
                fClamp05 = clamp01(intro.grassT);
            }
            drawShoreDressing(canvas, i, i2, f15, fSkyDarkness, j2, fWindFactor, z2, fClamp01, fClamp05, f12, i9, levels2.trees, levels2.flowers, levels2.battery, levels2.charging);
            if (z2) {
                drawWildlife(canvas, i, i2, f15, fSkyDarkness, z5, j2, f12, levels2.wildlife);
            }
            i6 = i5;
            if (i6 != 5) {
                i7 = 7;
            } else {
                i7 = 7;
                if (i6 == 7) {
                    if (i6 == 6) {
                        drawSnow(canvas, i, i2, snapshot, j2);
                    }
                }
                if (i6 == 4) {
                    drawFog(canvas, i, i2, f15, j2);
                }
                if (i6 == i7) {
                    drawLightning(canvas, i, i2, f15, j2);
                }
            }
            drawRain(canvas, i, i2, snapshot, j2);
            if (i6 == 4) {
                drawFog(canvas, i, i2, f15, j2);
            }
            if (i6 == i7) {
                drawLightning(canvas, i, i2, f15, j2);
            }
        }
        i3 = iMix2;
        z4 = false;
        if (z4) {
            i4 = iMix;
            iQuantize = i3;
        } else {
            int iQuantize3 = quantize(iMix);
            iQuantize = quantize(i3);
            i4 = iQuantize3;
        }
        if (z4) {
            i5 = i8;
            z5 = z6;
            f3 = ICE_SOLID_C;
            ensureLayerCache(i, i2, f15, i4, iQuantize, fClamp02, fSkyDarkness, i5, z5, f11, f12, str, i9);
        } else {
            z5 = z6;
            i5 = i8;
            f3 = ICE_SOLID_C;
        }
        if (z4) {
            canvas2 = canvas;
            f4 = f17;
            paint.setShader(new LinearGradient(ICE_SOLID_C, ICE_SOLID_C, ICE_SOLID_C, (float) i2, i4, iQuantize, Shader.TileMode.CLAMP));
            canvas.drawRect(ICE_SOLID_C, ICE_SOLID_C, i, (float) i2, paint);
            paint.setShader(null);
            f5 = fClamp02;
            if (f5 > 0.05f) {
                drawStars(canvas2, i, i2, f5);
            }
        } else {
            canvas2 = canvas;
            f4 = f17;
            paint.setShader(new LinearGradient(ICE_SOLID_C, ICE_SOLID_C, ICE_SOLID_C, (float) i2, i4, iQuantize, Shader.TileMode.CLAMP));
            canvas.drawRect(ICE_SOLID_C, ICE_SOLID_C, i, (float) i2, paint);
            paint.setShader(null);
            f5 = fClamp02;
            if (f5 > 0.05f) {
                drawStars(canvas2, i, i2, f5);
            }
        }
        if (z2) {
            drawStarTwinkle(canvas, i, i2, f5, j2);
        }
        if (z5) {
            drawSun(canvas, i, f16, fArrArcPos, fClamp03, f10);
        } else {
            drawMoon(canvas, i, f16, fArrArcPos, fClamp03, f10, j, f20);
        }
        SceneStats.Levels levels5 = levels3;
        drawClouds(canvas, i, i2, snapshot, j2, fSkyDarkness, levels5.clouds);
        fWindFactor = windFactor(snapshot);
        if (!z4) {
            if (intro == null) {
                fClamp04 = 1.0f;
            } else {
                fClamp04 = clamp01(intro.mountainT);
            }
            if (fClamp04 >= 1.0f) {
                drawMountains(canvas, i, i2, f15, iQuantize, fSkyDarkness, j2, fWindFactor, z2, f11);
            } else {
                float f24 = i;
                float f25 = (1.0f - fClamp04) * f24 * 0.55f;
                canvas.save();
                float f26 = f24 / 2.0f;
                canvas2.clipRect(f3, f3, f26, f14);
                canvas2.translate(-f25, f3);
                int i11 = iQuantize;
                drawMountains(canvas, i, i2, f15, i11, fSkyDarkness, j2, fWindFactor, z2, f11);
                canvas.restore();
                canvas.save();
                canvas2.clipRect(f26, f3, f24, f14);
                canvas2.translate(f25, f3);
                drawMountains(canvas, i, i2, f15, i11, fSkyDarkness, j2, fWindFactor, z2, f11);
                canvas.restore();
            }
            if (str != null) {
                SkyLandmark.draw(canvas, i, i2, f15, fSkyDarkness, i9, f12, str, fClamp04);
            }
            drawLakeBase(canvas, i, i2, f15, iQuantize, fSkyDarkness, z5, f12);
        } else {
            if (intro == null) {
                fClamp04 = 1.0f;
            } else {
                fClamp04 = clamp01(intro.mountainT);
            }
            if (fClamp04 >= 1.0f) {
                drawMountains(canvas, i, i2, f15, iQuantize, fSkyDarkness, j2, fWindFactor, z2, f11);
            } else {
                float f27 = i;
                float f28 = (1.0f - fClamp04) * f27 * 0.55f;
                canvas.save();
                float f29 = f27 / 2.0f;
                canvas2.clipRect(f3, f3, f29, f14);
                canvas2.translate(-f28, f3);
                int i12 = iQuantize;
                drawMountains(canvas, i, i2, f15, i12, fSkyDarkness, j2, fWindFactor, z2, f11);
                canvas.restore();
                canvas.save();
                canvas2.clipRect(f29, f3, f27, f14);
                canvas2.translate(f28, f3);
                drawMountains(canvas, i, i2, f15, i12, fSkyDarkness, j2, fWindFactor, z2, f11);
                canvas.restore();
            }
            if (str != null) {
                SkyLandmark.draw(canvas, i, i2, f15, fSkyDarkness, i9, f12, str, fClamp04);
            }
            drawLakeBase(canvas, i, i2, f15, iQuantize, fSkyDarkness, z5, f12);
        }
        levels2 = levels5;
        drawSignalTower(canvas, i, i2, f15, fSkyDarkness, j2, z2, levels2.signalTower, levels2.openWifi);
        if (z) {
            drawHourArc(canvas, i, i2, f16, f4, z5, calendar.get(11), fSkyDarkness);
        }
        drawLakeDynamic(canvas, i, i2, f15, iQuantize, fSkyDarkness, fArrArcPos[0], fClamp03, z5, fMoonIllumination * (1.0f - f12), i5, j2, fWindFactor, f12, levels2.ripples);
        if (intro == null) {
            fClamp05 = 1.0f;
        } else {
            fClamp05 = clamp01(intro.grassT);
        }
        drawShoreDressing(canvas, i, i2, f15, fSkyDarkness, j2, fWindFactor, z2, fClamp01, fClamp05, f12, i9, levels2.trees, levels2.flowers, levels2.battery, levels2.charging);
        if (z2) {
            drawWildlife(canvas, i, i2, f15, fSkyDarkness, z5, j2, f12, levels2.wildlife);
        }
        i6 = i5;
        if (i6 != 5) {
            i7 = 7;
        } else {
            i7 = 7;
            if (i6 == 7) {
                if (i6 == 6) {
                    drawSnow(canvas, i, i2, snapshot, j2);
                }
            }
            if (i6 == 4) {
                drawFog(canvas, i, i2, f15, j2);
            }
            if (i6 == i7) {
                drawLightning(canvas, i, i2, f15, j2);
            }
        }
        drawRain(canvas, i, i2, snapshot, j2);
        if (i6 == 4) {
            drawFog(canvas, i, i2, f15, j2);
        }
        if (i6 == i7) {
            drawLightning(canvas, i, i2, f15, j2);
        }
    }

    private static void ensureLayerCache(int i, int i2, float f, int i3, int i4, float f2, float f3, int i5, boolean z, float f4, float f5, String str, int i6) {
        String str2 = i + "x" + i2 + "|" + i3 + "|" + i4 + "|" + Math.round(20.0f * f2) + "|" + Math.round(50.0f * f3) + "|" + i5 + "|" + Ui.ACCENT + "|" + z + "|" + Math.round(f4 * 100.0f) + "|" + Math.round(100.0f * f5) + "|" + str + "|" + (i6 / 7);
        if (!str2.equals(layerKey) || backCache == null || midCache == null) {
            try {
                Bitmap bitmapCreateBitmap = Bitmap.createBitmap(i, i2, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmapCreateBitmap);
                Paint paint = new Paint(1);
                float f6 = i2;
                paint.setShader(new LinearGradient(ICE_SOLID_C, ICE_SOLID_C, ICE_SOLID_C, f6, i3, i4, Shader.TileMode.CLAMP));
                canvas.drawRect(ICE_SOLID_C, ICE_SOLID_C, i, f6, paint);
                paint.setShader(null);
                if (f2 > 0.05f) {
                    drawStars(canvas, i, i2, f2);
                }
                Bitmap bitmapCreateBitmap2 = Bitmap.createBitmap(i, i2, Bitmap.Config.ARGB_8888);
                Canvas canvas2 = new Canvas(bitmapCreateBitmap2);
                try {
                    drawMountains(canvas2, i, i2, f, i4, f3, 0L, ICE_SOLID_C, false, f4);
                    if (str != null) {
                        SkyLandmark.draw(canvas2, i, i2, f, f3, i6, f5, str, 1.0f);
                    }
                    drawLakeBase(canvas2, i, i2, f, i4, f3, z, f5);
                    if (backCache != null) {
                        backCache.recycle();
                    }
                    if (midCache != null) {
                        midCache.recycle();
                    }
                    backCache = bitmapCreateBitmap;
                    midCache = bitmapCreateBitmap2;
                    layerKey = str2;
                } catch (Throwable th) {
                    backCache = null;
                    midCache = null;
                    layerKey = "";
                }
            } catch (Throwable th2) {
            }
        }
    }

    /* JADX WARN: Code duplicated, block: B:22:0x006c  */
    /* JADX WARN: Code duplicated, block: B:24:0x007d  */
    /* JADX WARN: Code duplicated, block: B:25:0x0080 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:26:0x0082  */
    /* JADX WARN: Code duplicated, block: B:27:0x0085  */
    /* JADX WARN: Code duplicated, block: B:29:0x0088  */
    /* JADX WARN: Code duplicated, block: B:30:0x008b  */
    public static boolean wildlifeActive(long j) {
        double d;
        int iPickKind;
        double d2;
        double dHash01;
        Calendar calendar = Calendar.getInstance();
        float f = (calendar.get(11) * 60.0f) + calendar.get(12);
        boolean z = f >= 360.0f && f < 1080.0f;
        double d3 = (j / 1000.0d) + WILDLIFE_PHASE_S;
        long j2 = (long) (d3 / 75.0d);
        long j3 = 1;
        for (long j4 = j2 - 1; j4 <= j2; j4++) {
            if (j4 >= 0) {
                int i = (int) (j4 % 100000);
                float fHash01 = hash01(i, 111);
                if (z) {
                    if (fHash01 < 0.08f) {
                        continue;
                    } else {
                        iPickKind = pickKind(hash01(i, 113), new float[]{0.4f, 0.3f, 0.18f, 0.12f});
                        if (iPickKind == 0) {
                            d2 = 8.5d;
                        } else if (iPickKind == 1) {
                            d2 = 10.5d;
                        } else if (iPickKind == 2) {
                            d2 = 11.5d;
                        } else {
                            d2 = 13.5d;
                        }
                        dHash01 = d3 - (((j4 * 75.0d) + 4.0d) + ((double) (hash01(i, 112) * 42.0f)));
                        if (dHash01 >= 0.0d && dHash01 <= d2) {
                            return true;
                        }
                    }
                } else if (fHash01 >= 0.1f) {
                    continue;
                } else {
                    iPickKind = pickKind(hash01(i, 113), new float[]{0.4f, 0.3f, 0.18f, 0.12f});
                    if (iPickKind == 0) {
                        d2 = 8.5d;
                    } else if (iPickKind == 1) {
                        d2 = 10.5d;
                    } else if (iPickKind == 2) {
                        d2 = 11.5d;
                    } else {
                        d2 = 13.5d;
                    }
                    dHash01 = d3 - (((j4 * 75.0d) + 4.0d) + ((double) (hash01(i, 112) * 42.0f)));
                    if (dHash01 >= 0.0d) {
                        continue;
                    }
                }
            }
            j3 = 1;
        }
        if (z) {
            long j5 = (long) (d3 / 55.0d);
            for (long j6 = j5 - j3; j6 <= j5; j6++) {
                if (j6 >= 0) {
                    int i2 = (int) (j6 % 100000);
                    if (hash01(i2, 401) >= 0.22f) {
                        double dHash02 = d3 - (((j6 * 55.0d) + 4.0d) + ((double) (hash01(i2, 403) * 34.0f)));
                        if (dHash02 >= 0.0d && dHash02 <= 8.5d) {
                            return true;
                        }
                    }
                }
            }
            j3 = 1;
        }
        double d4 = 45.0d;
        long j7 = (long) (d3 / 45.0d);
        long j8 = j7 - j3;
        while (j8 <= j7) {
            if (j8 >= 0) {
                int i3 = (int) (j8 % 100000);
                if (hash01(i3, 91) >= 0.12f) {
                    int iPickKind2 = pickKind(hash01(i3, 93), new float[]{0.26f, 0.2f, 0.14f, 0.14f, 0.14f, 0.08f, 0.04f});
                    if (iPickKind2 == 5) {
                        d = 15.0d;
                    } else if (iPickKind2 == 4) {
                        d = 4.8d;
                    } else if (iPickKind2 == 6) {
                        d = 3.8d;
                    } else {
                        d = iPickKind2 == 3 ? 1.9d : 1.7d;
                    }
                    double dHash03 = d3 - (((j8 * d4) + 4.0d) + ((double) (hash01(i3, 92) * 26.0f)));
                    if (dHash03 >= 0.0d && dHash03 <= d) {
                        return true;
                    }
                } else {
                    continue;
                }
            }
            j8++;
            d4 = 45.0d;
        }
        return false;
    }

    private static float bodyRadius(int i, int i2, boolean z) {
        float f;
        if (z) {
            f = 0.05f;
        } else {
            f = 0.044f;
        }
        return Math.max(6.0f, (Math.min(i, i2) * f) / 2.0f);
    }

    public static boolean bodyHit(int i, int i2, float f, float f2, long j, float f3, float f4) {
        if (i <= 0 || i2 <= 0) {
            return false;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        float f5 = (calendar.get(11) * 60.0f) + calendar.get(12) + (calendar.get(13) / 60.0f) + (calendar.get(14) / 60000.0f);
        boolean z = f5 >= 360.0f && f5 < 1080.0f;
        float f6 = z ? (f5 - 360.0f) / 720.0f : ((((f5 - 1080.0f) % 1440.0f) + 1440.0f) % 1440.0f) / 720.0f;
        float f7 = i2;
        float[] fArrArcPos = arcPos(i, 0.72f * f7, f7 * 0.16f, f6);
        float fMax = Math.max(f4, (bodyRadius(i, i2, z) * bodyScale(f6)) + Math.max(ICE_SOLID_C, f3));
        float f8 = f - fArrArcPos[0];
        float f9 = f2 - fArrArcPos[1];
        return (f8 * f8) + (f9 * f9) <= fMax * fMax;
    }

    private static float[] towerPos(int i, int i2) {
        return new float[]{i * 0.13f, i2 * 0.78f};
    }

    private static float[] satellitePos(int i, int i2) {
        return new float[]{i * 0.83f, i2 * 0.15f};
    }

    public static String elementAt(int i, int i2, float f, float f2, long j) {
        if (i <= 0 || i2 <= 0) {
            return null;
        }
        float[] fArr = towerPos(i, i2);
        float[] fArrSatellitePos = satellitePos(i, i2);
        float f3 = i2;
        float f4 = f3 * 0.16f;
        float[] fArrSignRect = signRect(i, i2);
        float f5 = i;
        float f6 = 0.035f * f5;
        if (f >= fArrSignRect[0] - f6 && f <= fArrSignRect[2] + f6) {
            float f7 = 0.025f * f3;
            if (f2 >= fArrSignRect[1] - f7 && f2 <= fArrSignRect[3] + f7) {
                return SceneStats.EL_OPEN_SIGN;
            }
        }
        if (Math.abs(f - fArr[0]) < 0.07f * f5 && f2 > (fArr[1] - f4) - (0.03f * f3) && f2 < fArr[1] + (0.02f * f3)) {
            return SceneStats.EL_TOWER;
        }
        float f8 = f - fArrSatellitePos[0];
        float f9 = f2 - fArrSatellitePos[1];
        float f10 = f5 * 0.09f;
        if ((f8 * f8) + (f9 * f9) < f10 * f10) {
            return SceneStats.EL_SIGNAL;
        }
        float f11 = 0.78f * f3;
        if (f2 > 0.9f * f3) {
            return SceneStats.EL_GRASS;
        }
        float f12 = 0.92f * f3;
        float[][] fArr2 = {new float[]{0.16f, f11}, new float[]{0.84f, f11}, new float[]{0.62f, f11}, new float[]{0.045f, f12}, new float[]{0.96f, f12}};
        for (int i3 = 0; i3 < 5; i3++) {
            float[] fArr3 = fArr2[i3];
            if (Math.abs(f - (fArr3[0] * f5)) < 0.055f * f5 && Math.abs(f2 - fArr3[1]) < f3 * 0.09f) {
                return SceneStats.EL_TREES;
            }
        }
        if (f2 >= f11) {
            for (int i4 = 0; i4 < 7; i4++) {
                float f13 = 0.075f * f5;
                float fHash01 = (f - (((hash01(i4, 302) * 0.84f) + 0.08f) * f5)) / f13;
                float fHash02 = (f2 - (((f3 - f11) * ((hash01(i4, 301) * 0.72f) + 0.14f)) + f11)) / (f13 * 0.45f);
                if ((fHash01 * fHash01) + (fHash02 * fHash02) <= 1.0f) {
                    return SceneStats.EL_FLOWERS;
                }
            }
            return SceneStats.EL_LAKE;
        }
        if (f2 > 0.52f * f3) {
            return SceneStats.EL_MOUNTAINS;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        int i5 = (calendar.get(11) * 60) + calendar.get(12);
        if (((i5 < DAY_START_MIN || i5 >= 1080) ? 1 : 0) != 0 && f2 < f3 * 0.3f) {
            return SceneStats.EL_STARS;
        }
        return SceneStats.EL_CLOUDS;
    }

    private static float[] signRect(int i, int i2) {
        float[] fArr = towerPos(i, i2);
        float f = i * 0.078f;
        float f2 = fArr[0] - (f / 2.0f);
        float f3 = i2;
        float f4 = fArr[1] - (0.088f * f3);
        return new float[]{f2, f4, f + f2, (f3 * 0.027f) + f4};
    }

    private static void drawSignalTower(Canvas canvas, int i, int i2, float f, float f2, long j, boolean z, float f3, boolean z2) {
        float f4;
        float fAbs;
        float fAbs2;
        float fClamp01 = Float.isNaN(f3) ? 0.35f : clamp01(f3);
        Paint paint = new Paint(1);
        float[] fArr = towerPos(i, i2);
        float[] fArrSatellitePos = satellitePos(i, i2);
        float f5 = i2;
        float f6 = f5 * 0.16f;
        float f7 = fArr[1] - f6;
        float f8 = f2 * 0.55f;
        int iMix = mix(-7363659, -15722978, f8);
        double d = j / 1000.0d;
        float f9 = fClamp01 * 0.55f;
        float f10 = f9 + 0.12f;
        int iRound = Math.round(5.0f * fClamp01) + 2;
        paint.setStyle(Paint.Style.FILL);
        int i3 = 0;
        while (i3 < iRound) {
            float f11 = z ? (float) (((((double) f10) * d) + (((double) i3) / ((double) iRound))) % 1.0d) : i3 / iRound;
            float f12 = (fArr[0] + fArrSatellitePos[0]) / 2.0f;
            float fMin = Math.min(f7, fArrSatellitePos[1]) - (0.1f * f5);
            float f13 = 1.0f - f11;
            float f14 = f13 * f13;
            float f15 = f13 * 2.0f * f11;
            float f16 = (fArr[0] * f14) + (f12 * f15);
            float f17 = f11 * f11;
            float f18 = f16 + (fArrSatellitePos[0] * f17);
            float f19 = (f14 * f7) + (f15 * fMin) + (f17 * fArrSatellitePos[1]);
            float fSin = (float) Math.sin(((double) f11) * 3.141592653589793d);
            paint.setColor(withAlpha(-6301441, ((fClamp01 * 0.75f) + 0.15f) * fSin));
            canvas.drawCircle(f18, f19, i * ((fClamp01 * 0.007f) + 0.004f) * ((fSin * 0.4f) + 0.6f), paint);
            i3++;
            fClamp01 = fClamp01;
            iMix = iMix;
            fArr = fArr;
        }
        int i4 = iMix;
        float f20 = fClamp01;
        float[] fArr2 = fArr;
        char c = 0;
        paint.setStyle(Paint.Style.STROKE);
        int i5 = 0;
        while (true) {
            float f21 = 1.2f;
            float f22 = 0.02f;
            float f23 = 0.9f;
            int i6 = 3;
            char c2 = 2;
            if (i5 >= 2) {
                break;
            }
            float f24 = i5 == 0 ? fArr2[0] : fArrSatellitePos[0];
            float f25 = i5 == 0 ? f7 : fArrSatellitePos[1];
            int i7 = 0;
            while (i7 < i6) {
                float f26 = z ? (float) (((((double) ((f20 * f23) + 0.35f)) * d) + (((double) i7) / 3.0d)) % 1.0d) : (i7 + 1) / 4.0f;
                float f27 = i;
                paint.setStrokeWidth(Math.max(f21, 0.0035f * f27));
                paint.setColor(withAlpha(-6301441, (f9 + 0.1f) * (1.0f - f26)));
                float f28 = f27 * ((f26 * 0.055f) + f22);
                canvas.drawArc(f24 - f28, f25 - f28, f24 + f28, f25 + f28, i5 == 0 ? -70.0f : 110.0f, 140.0f, false, paint);
                i7++;
                f8 = f8;
                i4 = i4;
                f7 = f7;
                f5 = f5;
                c2 = 2;
                i6 = 3;
                f21 = 1.2f;
                f22 = 0.02f;
                f23 = 0.9f;
                c = 0;
            }
            i5++;
            c = 0;
        }
        float f29 = f8;
        float f30 = f7;
        float f31 = f5;
        int i8 = i4;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float f32 = i;
        float f33 = f32 * 0.028f;
        float f34 = f32 * 0.006f;
        paint.setColor(withAlpha(i8, 0.95f));
        float f35 = f32 * 0.004f;
        paint.setStrokeWidth(Math.max(1.6f, f35));
        float f36 = f35;
        canvas.drawLine(fArr2[0] - f33, fArr2[1], fArr2[0] - f34, f30, paint);
        canvas.drawLine(fArr2[0] + f33, fArr2[1], fArr2[0] + f34, f30, paint);
        paint.setStrokeWidth(Math.max(1.0f, 0.0025f * f32));
        int i9 = 0;
        while (i9 < 5) {
            float f37 = 5;
            float f38 = i9 / f37;
            int i10 = i9 + 1;
            float f39 = i10 / f37;
            float f40 = fArr2[1] - (f6 * f38);
            float f41 = fArr2[1] - (f6 * f39);
            float f42 = f34 - f33;
            float f43 = f33 + (f38 * f42);
            float f44 = f33 + (f42 * f39);
            canvas.drawLine(fArr2[0] - f43, f40, fArr2[0] + f43, f40, paint);
            canvas.drawLine(fArr2[0] - f43, f40, fArr2[0] + f44, f41, paint);
            canvas.drawLine(fArr2[0] + f43, f40, fArr2[0] - f44, f41, paint);
            i9 = i10;
        }
        int iMix2 = mix(-2564380, -15064532, f29);
        int iMix3 = mix(-10588030, -16117994, f29);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(0.8f, 0.0018f * f32));
        paint.setColor(withAlpha(i8, 0.55f));
        float f45 = fArr2[1] - (f6 * 0.72f);
        float f46 = f32 * 0.085f;
        canvas.drawLine(fArr2[0], f45, fArr2[0] - f46, fArr2[1], paint);
        canvas.drawLine(fArr2[0], f45, fArr2[0] + f46, fArr2[1], paint);
        float f47 = fArr2[1] - (0.45f * f6);
        float f48 = f32 * 0.065f;
        canvas.drawLine(fArr2[0], f47, fArr2[0] - f48, fArr2[1], paint);
        canvas.drawLine(fArr2[0], f47, fArr2[0] + f48, fArr2[1], paint);
        paint.setColor(withAlpha(iMix3, 0.8f));
        float f49 = f6 * 0.86f;
        canvas.drawLine(fArr2[0] + f36, fArr2[1] - f49, fArr2[0] + (0.01f * f32), fArr2[1], paint);
        paint.setStyle(Paint.Style.FILL);
        float f50 = f32 * 0.052f;
        float f51 = f31 * 0.03f;
        float f52 = ((fArr2[0] - f33) - f50) - f34;
        float f53 = fArr2[1] - f51;
        paint.setColor(withAlpha(mix(-4603191, -15459290, f29), 0.97f));
        float f54 = f52 + f50;
        canvas.drawRect(f52, f53, f54, fArr2[1], paint);
        paint.setStyle(Paint.Style.STROKE);
        float f55 = f32 * 0.0022f;
        paint.setStrokeWidth(Math.max(1.0f, f55));
        paint.setColor(withAlpha(iMix3, 0.9f));
        canvas.drawRect(f52, f53, f54, fArr2[1], paint);
        canvas.drawRect(f52 + (0.12f * f50), f53 + (f51 * 0.22f), f52 + (0.44f * f50), fArr2[1], paint);
        for (int i11 = 0; i11 < 3; i11++) {
            float f56 = f53 + (((i11 * 0.18f) + 0.3f) * f51);
            canvas.drawLine(f52 + (0.58f * f50), f56, f52 + (f50 * 0.9f), f56, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        if (z) {
            f4 = f20;
            fAbs = (((float) Math.abs(Math.sin(((((double) f4) * 4.0d) + 2.0d) * d))) * 0.65f) + 0.35f;
        } else {
            f4 = f20;
            fAbs = 0.8f;
        }
        float f57 = (0.75f * f4) + 0.25f;
        paint.setColor(withAlpha(-11017335, fAbs * f57));
        canvas.drawCircle(f52 + (f50 * 0.5f), f53 + (f51 * 0.16f), 0.0032f * f32, paint);
        float[][] fArr3 = {new float[]{0.58f, 0.02f}, new float[]{0.4f, 0.015f}};
        int i12 = 0;
        for (int i13 = 2; i12 < i13; i13 = 2) {
            float[] fArr4 = fArr3[i12];
            float f58 = fArr2[1] - (fArr4[0] * f6);
            float f59 = f32 * fArr4[1];
            float f60 = (fArr2[0] - (f32 * 0.03f)) - f59;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.2f, f32 * 0.003f));
            paint.setColor(withAlpha(i8, 0.95f));
            canvas.drawLine(fArr2[0], f58, f60 + f59, f58, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(iMix2, 0.97f));
            canvas.drawCircle(f60, f58, f59, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(withAlpha(iMix3, 0.95f));
            canvas.drawCircle(f60, f58, f59, paint);
            canvas.drawCircle(f60, f58, f59 * 0.62f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(iMix3, 0.95f));
            canvas.drawCircle(f60, f58, f59 * 0.16f, paint);
            i12++;
            f4 = f4;
        }
        float f61 = f4;
        float f62 = fArr2[1] - (0.3f * f6);
        paint.setStyle(Paint.Style.STROKE);
        float f63 = f32 * 0.0024f;
        paint.setStrokeWidth(Math.max(1.0f, f63));
        paint.setColor(withAlpha(i8, 0.95f));
        int i14 = i8;
        canvas.drawLine(fArr2[0], f62, fArr2[0] + (0.045f * f32), f62, paint);
        for (int i15 = 0; i15 < 5; i15++) {
            float f64 = i15;
            float f65 = fArr2[0] + (((0.008f * f64) + 0.01f) * f32);
            float f66 = (0.016f - (f64 * 0.0022f)) * f31;
            canvas.drawLine(f65, f62 - f66, f65, f62 + f66, paint);
        }
        float f67 = fArr2[1] - (0.7f * f6);
        float f68 = f32 * 0.04f;
        float f69 = f31 * 0.026f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(iMix2, 0.97f));
        float f70 = f68 / 2.0f;
        float f71 = f69 / 2.0f;
        float f72 = f67 - f71;
        float f73 = f67 + f71;
        float f74 = f63;
        canvas.drawRoundRect(fArr2[0] - f70, f72, fArr2[0] + f70, f73, f36, f36, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(withAlpha(iMix3, 0.95f));
        canvas.drawRoundRect(fArr2[0] - f70, f72, fArr2[0] + f70, f73, f36, f36, paint);
        paint.setStyle(Paint.Style.FILL);
        float f75 = f2 * 0.5f;
        paint.setColor(withAlpha(mix(-8410935, -15721944, f75), 0.9f));
        for (int i16 = 0; i16 < 6; i16++) {
            for (int i17 = 0; i17 < 3; i17++) {
                canvas.drawCircle((fArr2[0] - f70) + (((i16 + 0.5f) * f68) / 6.0f), f72 + (((i17 + 0.5f) * f69) / 3.0f), f55, paint);
            }
        }
        int i18 = 3;
        float f76 = fArr2[1] - f49;
        float[] fArr5 = {-0.026f, ICE_SOLID_C, 0.026f};
        int i19 = 0;
        while (i19 < i18) {
            float f77 = fArr2[0] + (fArr5[i19] * f32);
            float f78 = f32 * 0.013f;
            float f79 = f31 * (i19 == 1 ? 0.046f : 0.04f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.0f, f74));
            int i20 = i14;
            paint.setColor(withAlpha(i20, 0.95f));
            int i21 = i19;
            canvas.drawLine(fArr2[0], f76, f77, f76, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(iMix2, 0.97f));
            float f80 = f78 / 2.0f;
            float f81 = f77 - f80;
            float f82 = f79 / 2.0f;
            float f83 = f76 - f82;
            float f84 = f77 + f80;
            float f85 = f76 + f82;
            float f86 = f32 * 0.003f;
            canvas.drawRoundRect(f81, f83, f84, f85, f86, f86, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(withAlpha(iMix3, 0.95f));
            canvas.drawRoundRect(f81, f83, f84, f85, f86, f86, paint);
            float f87 = f79 * 0.17f;
            float f88 = f76 - f87;
            canvas.drawLine(f81, f88, f84, f88, paint);
            float f89 = f76 + f87;
            canvas.drawLine(f81, f89, f84, f89, paint);
            i19 = i21 + 1;
            f75 = f75;
            fArr5 = fArr5;
            i18 = i18;
            f36 = f36;
            i14 = i20;
            f74 = f74;
        }
        int i22 = i18;
        float f90 = f36;
        int i23 = i14;
        float f91 = f75;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(0.9f, 0.002f * f32));
        paint.setColor(withAlpha(i23, 0.95f));
        float f92 = f32 * 0.012f;
        float f93 = f6 * 0.94f;
        float f94 = f32 * 0.014f;
        canvas.drawLine(fArr2[0] - f92, fArr2[1] - f93, fArr2[0] - f94, f30 - (0.012f * f31), paint);
        canvas.drawLine(fArr2[0] + f92, fArr2[1] - f93, fArr2[0] + f94, f30 - (f31 * 0.009f), paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(iMix2, 0.97f));
        canvas.drawCircle(fArr2[0] + (f32 * 0.02f), fArr2[1] - (f6 * 0.62f), 0.005f * f32, paint);
        canvas.drawLine(fArr2[0], f30, fArr2[0], f30 - (f31 * 0.018f), paint);
        paint.setStyle(Paint.Style.FILL);
        if (z) {
            fAbs2 = (((float) Math.abs(Math.sin(d * ((((double) f61) * 3.0d) + 1.2d)))) * 0.55f) + 0.45f;
        } else {
            fAbs2 = 0.8f;
        }
        paint.setColor(withAlpha(-42418, f57 * fAbs2));
        float f95 = f31 * 0.02f;
        canvas.drawCircle(fArr2[0], f30 - f95, 0.007f * f32, paint);
        canvas.save();
        canvas.translate(fArrSatellitePos[0], fArrSatellitePos[1]);
        canvas.rotate(24.0f);
        paint.setColor(withAlpha(i23, 0.95f));
        float f96 = f32 * 0.03f;
        float f97 = -f96;
        float f98 = f97 / 2.0f;
        float f99 = f96 / 2.0f;
        float f100 = f96 * 0.18f;
        canvas.drawRoundRect(f98, (-f95) / 2.0f, f99, f95 / 2.0f, f100, f100, paint);
        paint.setColor(withAlpha(mix(-13738082, -15985114, f91), 0.95f));
        float f101 = f31 * 0.013f;
        float f102 = (-f101) / 2.0f;
        float f103 = f101 / 2.0f;
        canvas.drawRect(f98 - f50, f102, f98 - f90, f103, paint);
        canvas.drawRect(f99 + f90, f102, f99 + f50, f103, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.2f, f32 * 0.003f));
        paint.setColor(withAlpha(i23, 0.9f));
        canvas.drawArc(f97 * 0.55f, 0.2f * f95, f96 * 0.55f, f95 * 1.5f, 15.0f, 150.0f, false, paint);
        canvas.restore();
        paint.setStyle(Paint.Style.FILL);
        if (z2) {
            float[] fArrSignRect = signRect(i, i2);
            float f104 = (fArrSignRect[0] + fArrSignRect[2]) / 2.0f;
            paint.setColor(withAlpha(i23, 0.95f));
            float fMax = Math.max(2.0f, f31 * 0.004f);
            float f105 = 0.008f * f32;
            canvas.drawRect(fArrSignRect[0] - f105, fArrSignRect[1] + ((fArrSignRect[i22] - fArrSignRect[1]) * 0.22f), fArrSignRect[2] + f105, fArrSignRect[1] + ((fArrSignRect[i22] - fArrSignRect[1]) * 0.22f) + fMax, paint);
            canvas.drawRect(fArrSignRect[0] - f105, fArrSignRect[1] + ((fArrSignRect[i22] - fArrSignRect[1]) * 0.72f), fArrSignRect[2] + f105, fMax + fArrSignRect[1] + ((fArrSignRect[i22] - fArrSignRect[1]) * 0.72f), paint);
            paint.setColor(withAlpha(-726840, 0.97f));
            float f106 = 0.008f * f31;
            canvas.drawRoundRect(fArrSignRect[0], fArrSignRect[1], fArrSignRect[2], fArrSignRect[i22], f106, f106, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.5f, f90));
            paint.setColor(withAlpha(-8762850, 0.95f));
            canvas.drawRoundRect(fArrSignRect[0], fArrSignRect[1], fArrSignRect[2], fArrSignRect[i22], f106, f106, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(-8762850, 0.95f));
            float fMax2 = Math.max(1.6f, f32 * 0.0035f);
            canvas.drawCircle(fArrSignRect[0] + f105, fArrSignRect[1] + f105, fMax2, paint);
            canvas.drawCircle(fArrSignRect[2] - f105, fArrSignRect[1] + f105, fMax2, paint);
            canvas.drawCircle(fArrSignRect[0] + f105, fArrSignRect[i22] - f105, fMax2, paint);
            canvas.drawCircle(fArrSignRect[2] - f105, fArrSignRect[i22] - f105, fMax2, paint);
            paint.setColor(-10865648);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize((fArrSignRect[i22] - fArrSignRect[1]) * 0.62f);
            Paint.FontMetrics fontMetrics = paint.getFontMetrics();
            canvas.drawText("OPEN", f104, ((fArrSignRect[1] + fArrSignRect[i22]) / 2.0f) - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), paint);
            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTypeface(Typeface.DEFAULT);
        }
    }

    private static int mix(int i, int i2, float f) {
        float fMax = Math.max(ICE_SOLID_C, Math.min(1.0f, f));
        return Color.rgb(Math.round(Color.red(i) + ((Color.red(i2) - Color.red(i)) * fMax)), Math.round(Color.green(i) + ((Color.green(i2) - Color.green(i)) * fMax)), Math.round(Color.blue(i) + ((Color.blue(i2) - Color.blue(i)) * fMax)));
    }

    private static int withAlpha(int i, float f) {
        return Color.argb(Math.max(0, Math.min(255, Math.round(f * 255.0f))), Color.red(i), Color.green(i), Color.blue(i));
    }

    private static float hash01(int i, int i2) {
        long j = ((((long) i2) * 40503) ^ (((long) i) * 2654435761L)) ^ 2654435769L;
        long j2 = (j ^ (j >> 13)) * 25214903917L;
        return (((j2 ^ (j2 >> 17)) >> 16) & 65535) / 65535.0f;
    }

    public static int colorIndexForHour(int i) {
        return (((i % 24) + 24) % 24) % 12;
    }

    public static int clockHourForColor(int i) {
        int i2 = ((i % 12) + 12) % 12;
        if (i2 == 0) {
            return 12;
        }
        return i2;
    }

    public static float fadeScale(float f) {
        return (Math.max(ICE_SOLID_C, Math.min(1.0f, f)) * (-0.27999997f)) + 1.0f;
    }

    private static int[] skyColors(float f, float f2) {
        int iFloor = (int) Math.floor(f);
        float fMax = Math.max(ICE_SOLID_C, Math.min(1.0f, f2));
        int[] iArr = PALETTE[colorIndexForHour(iFloor)];
        if (fMax < 0.08f) {
            int[] iArr2 = PALETTE[colorIndexForHour(iFloor - 1)];
            float fSmoothstep = smoothstep((fMax + 0.08f) / 0.16f);
            return new int[]{mixLinear(scaleColor(iArr2[0], 0.72f), iArr[0], fSmoothstep), mixLinear(scaleColor(iArr2[1], 0.72f), iArr[1], fSmoothstep)};
        }
        if (fMax > 0.92f) {
            int[] iArr3 = PALETTE[colorIndexForHour(iFloor + 1)];
            float fSmoothstep2 = smoothstep((fMax - 0.92f) / 0.16f);
            return new int[]{mixLinear(scaleColor(iArr[0], 0.72f), iArr3[0], fSmoothstep2), mixLinear(scaleColor(iArr[1], 0.72f), iArr3[1], fSmoothstep2)};
        }
        if (fMax < 0.42f) {
            float fSmoothstep3 = 1.0f - (smoothstep((fMax - 0.08f) / 0.34f) * 0.03f);
            return new int[]{scaleColor(iArr[0], fSmoothstep3), scaleColor(iArr[1], fSmoothstep3)};
        }
        if (fMax < 0.58f) {
            float fSmoothstep4 = smoothstep((fMax - 0.42f) / 0.16f);
            return new int[]{mixLinear(scaleColor(iArr[0], 0.97f), scaleColor(iArr[0], 0.72f), fSmoothstep4), mixLinear(scaleColor(iArr[1], 0.97f), scaleColor(iArr[1], 0.72f), fSmoothstep4)};
        }
        return new int[]{scaleColor(iArr[0], 0.72f), scaleColor(iArr[1], 0.72f)};
    }

    private static float smoothstep(float f) {
        float fMax = Math.max(ICE_SOLID_C, Math.min(1.0f, f));
        return fMax * fMax * (3.0f - (fMax * 2.0f));
    }

    private static int mixLinear(int i, int i2, float f) {
        float fMax = Math.max(ICE_SOLID_C, Math.min(1.0f, f));
        return Color.rgb(delinearize(linearize(Color.red(i)) + ((linearize(Color.red(i2)) - linearize(Color.red(i))) * fMax)), delinearize(linearize(Color.green(i)) + ((linearize(Color.green(i2)) - linearize(Color.green(i))) * fMax)), delinearize(linearize(Color.blue(i)) + ((linearize(Color.blue(i2)) - linearize(Color.blue(i))) * fMax)));
    }

    private static float linearize(int i) {
        float f = i / 255.0f;
        return f <= 0.04045f ? f / 12.92f : (float) Math.pow((f + 0.055f) / 1.055f, 2.4d);
    }

    private static int delinearize(float f) {
        return Math.max(0, Math.min(255, Math.round((f <= 0.0031308f ? f * 12.92f : (((float) Math.pow(f, 0.4166666666666667d)) * 1.055f) - 0.055f) * 255.0f)));
    }

    private static int quantize(int i) {
        return Color.rgb(Math.min(255, Math.round(Color.red(i) / 4.0f) * 4), Math.min(255, Math.round(Color.green(i) / 4.0f) * 4), Math.min(255, Math.round(Color.blue(i) / 4.0f) * 4));
    }

    private static float skyDarkness(float f, float f2) {
        float f3;
        float f4 = ((f % 24.0f) + 24.0f) % 24.0f;
        if (f4 >= 7.0f && f4 < 17.0f) {
            f3 = 0.0f;
        } else if (f4 >= 17.0f && f4 < 18.0f) {
            f3 = (f4 - 17.0f) * 0.15f;
        } else if (f4 >= 18.0f && f4 < 19.0f) {
            f3 = ((f4 - 18.0f) * 0.45f) + 0.15f;
        } else if (f4 >= 19.0f && f4 < 20.0f) {
            f3 = ((f4 - 19.0f) * 0.35f) + 0.6f;
        } else if (f4 >= 5.0f && f4 < 6.0f) {
            f3 = 1.0f - ((f4 - 5.0f) * 0.4f);
        } else {
            f3 = (f4 < 6.0f || f4 >= 7.0f) ? 1.0f : 0.6f - ((f4 - 6.0f) * 0.45f);
        }
        return Math.min(1.0f, f3 + ((1.0f - f3) * ((float) Math.sin(((double) Math.max(ICE_SOLID_C, Math.min(1.0f, f2))) * 3.141592653589793d)) * 0.1f));
    }

    private static int scaleColor(int i, float f) {
        return Color.argb(Color.alpha(i), Math.min(255, Math.round(Color.red(i) * f)), Math.min(255, Math.round(Color.green(i) * f)), Math.min(255, Math.round(Color.blue(i) * f)));
    }

    public static float bodyScale(float f) {
        double dSin = Math.sin(((double) Math.max(ICE_SOLID_C, Math.min(1.0f, f))) * 3.141592653589793d);
        return (float) ((5.0d * dSin * dSin) + 1.0d);
    }

    public static String colorHoursLabel(int i) {
        return clockHourForColor(i) + " o'clock";
    }

    public static String describeNow(long j) {
        String str;
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        int i = calendar.get(11);
        int i2 = calendar.get(12);
        float f = i2;
        float f2 = (i * 60.0f) + f + (calendar.get(13) / 60.0f);
        int iColorIndexForHour = colorIndexForHour(i);
        int iRound = Math.round(fadeScale(f / 60.0f) * 100.0f);
        boolean z = f2 >= 360.0f && f2 < 1080.0f;
        String str2 = String.format(Locale.US, "%.2f", Float.valueOf(bodyScale(z ? (f2 - 360.0f) / 720.0f : ((((f2 - 1080.0f) % 1440.0f) + 1440.0f) % 1440.0f) / 720.0f)));
        String str3 = COLOR_NAMES[iColorIndexForHour];
        String strColorHoursLabel = colorHoursLabel(iColorIndexForHour);
        String str4 = i2 == 1 ? " minute" : " minutes";
        String str5 = z ? "sun" : "moon";
        if (z) {
            str = "";
        } else {
            str = StringUtils.SPACE + describeMoon(j);
        }
        return "Right now the sky is " + str3 + ", the " + strColorHoursLabel + " color, " + i2 + str4 + " into the hour, so it is about " + iRound + "% as bright as it was at the top of the hour. The " + str5 + " is " + str2 + "x its rise/set size, low over the mountains, with its light reflecting on the lake." + str;
    }

    public static int[] hourColorLight(int i) {
        int[] iArr = PALETTE[((i % 12) + 12) % 12];
        return new int[]{iArr[0], iArr[1]};
    }

    public static int[] hourColorDark(int i) {
        int[] iArrHourColorLight = hourColorLight(i);
        return new int[]{scaleColor(iArrHourColorLight[0], 0.72f), scaleColor(iArrHourColorLight[1], 0.72f)};
    }

    public static int[] hourColorAt(int i, float f) {
        int[] iArrHourColorLight = hourColorLight(i);
        float fFadeScale = fadeScale(f);
        return new int[]{scaleColor(iArrHourColorLight[0], fFadeScale), scaleColor(iArrHourColorLight[1], fFadeScale)};
    }

    public static int skyTopColorAt(long j) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(j);
        float f = (calendar.get(11) * 60.0f) + calendar.get(12) + (calendar.get(13) / 60.0f);
        float f2 = f / 60.0f;
        float f3 = (f % 60.0f) / 60.0f;
        int i = skyColors(f2, f3)[0];
        float fSkyDarkness = skyDarkness(f2, f3);
        if (fSkyDarkness > ICE_SOLID_C) {
            return scaleColor(i, 1.0f - (fSkyDarkness * 0.58f));
        }
        return i;
    }

    private static void drawHourArc(Canvas canvas, int i, int i2, float f, float f2, boolean z, int i3, float f3) {
        char c;
        float fMax;
        byte b;
        int iWithAlpha;
        int i4;
        float f4;
        char c2;
        char c3;
        char c4;
        char c5;
        byte b2;
        int iWithAlpha2;
        char c6 = 1;
        Paint paint = new Paint(1);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float f5 = i;
        float f6 = f5 * 0.0022f;
        paint.setStrokeWidth(Math.max(1.2f, f6));
        paint.setColor(withAlpha(-1, (0.25f * f3) + 0.3f));
        Path path = new Path();
        char c7 = 0;
        for (int i5 = 0; i5 <= 64; i5++) {
            float[] fArrArcPos = arcPos(i, f, f2, i5 / 64);
            if (i5 == 0) {
                path.moveTo(fArrArcPos[0], fArrArcPos[1]);
            } else {
                path.lineTo(fArrArcPos[0], fArrArcPos[1]);
            }
        }
        canvas.drawPath(path, paint);
        int i6 = z ? 6 : 18;
        int i7 = (((i3 - i6) % 24) + 24) % 24;
        float fMax2 = Math.max(7.0f, i2 * 0.013f);
        float fMax3 = Math.max(20.0f, Math.min(34.0f, 0.03f * f5));
        paint.setStyle(Paint.Style.FILL);
        paint.setTextSize(fMax3);
        paint.setTextAlign(Paint.Align.CENTER);
        int i8 = 0;
        while (i8 <= 12) {
            float f7 = i8 / 12.0f;
            float[] fArrArcPos2 = arcPos(i, f, f2, f7);
            float[] fArrArcPos3 = arcPos(i, f, f2, Math.max(ICE_SOLID_C, f7 - 0.01f));
            float[] fArrArcPos4 = arcPos(i, f, f2, Math.min(1.0f, f7 + 0.01f));
            float f8 = fArrArcPos4[c7] - fArrArcPos3[c7];
            float f9 = fArrArcPos4[c6] - fArrArcPos3[c6];
            float f10 = f5;
            float fHypot = (float) Math.hypot(f8, f9);
            if (fHypot < 0.001f) {
                i4 = i8;
                f4 = fMax3;
                c4 = 1;
                b2 = -1;
                c5 = 39322;
                c2 = 0;
                c3 = 39322;
            } else {
                float f11 = (-f9) / fHypot;
                float f12 = f8 / fHypot;
                if (f12 > ICE_SOLID_C) {
                    f11 = -f11;
                    f12 = -f12;
                }
                float f13 = f11;
                boolean z2 = i8 == i7;
                float f14 = z2 ? 1.9f * fMax2 : fMax2;
                paint.setStyle(Paint.Style.STROKE);
                if (z2) {
                    fMax = Math.max(2.2f, 0.004f * f10);
                    c = 39322;
                } else {
                    c = 39322;
                    fMax = Math.max(1.2f, f6);
                }
                paint.setStrokeWidth(fMax);
                if (z2) {
                    iWithAlpha = withAlpha(z ? SUN_COLOR : MOON_COLOR, 0.95f);
                    b = -1;
                } else {
                    b = -1;
                    iWithAlpha = withAlpha(-1, (f3 * 0.3f) + 0.45f);
                }
                paint.setColor(iWithAlpha);
                float f15 = f13 * f14;
                float f16 = f12 * f14;
                i4 = i8;
                f4 = fMax3;
                c2 = 0;
                c3 = c;
                canvas.drawLine(fArrArcPos2[0] - (f15 * 0.35f), fArrArcPos2[1] - (f16 * 0.35f), fArrArcPos2[0] + (f15 * 0.65f), fArrArcPos2[1] + (f16 * 0.65f), paint);
                int i9 = ((i6 + i4) % 24) % 12;
                if (i9 == 0) {
                    i9 = 12;
                }
                float f17 = f4 * 0.8f;
                float f18 = f14 + (f4 * 0.55f);
                float fMax4 = Math.max(f17, Math.min(f10 - f17, fArrArcPos2[0] + (f13 * f18)));
                c4 = 1;
                float f19 = fArrArcPos2[1] + (f12 * f18) + (f4 * 0.35f);
                paint.setStyle(Paint.Style.FILL);
                paint.setFakeBoldText(z2);
                paint.setShadowLayer(0.18f * f4, ICE_SOLID_C, ICE_SOLID_C, withAlpha(-16777216, 0.55f));
                if (z2) {
                    iWithAlpha2 = withAlpha(z ? SUN_COLOR : MOON_COLOR, 1.0f);
                    b2 = -1;
                    c5 = 39322;
                } else {
                    c5 = 39322;
                    b2 = -1;
                    iWithAlpha2 = withAlpha(-1, (f3 * 0.3f) + 0.62f);
                }
                paint.setColor(iWithAlpha2);
                canvas.drawText(String.valueOf(i9), fMax4, f19, paint);
                paint.clearShadowLayer();
                paint.setFakeBoldText(false);
            }
            i8 = i4 + 1;
            c6 = c4;
            f5 = f10;
            fMax3 = f4;
            i7 = i7;
            c7 = c2;
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private static float[] arcPos(int i, float f, float f2, float f3) {
        double dMax = ((double) Math.max(ICE_SOLID_C, Math.min(1.0f, f3))) * 3.141592653589793d;
        return new float[]{i * ((f3 * 0.84f) + 0.08f), (float) (((double) f) - (Math.sin(dMax) * ((double) f2))), (float) Math.sin(dMax)};
    }

    private static void drawSun(Canvas canvas, int i, float f, float[] fArr, float f2, float f3) {
        float f4 = fArr[0];
        float f5 = fArr[1];
        float f6 = fArr[2];
        Paint paint = new Paint(1);
        float f7 = f2 * 3.4f;
        paint.setShader(new RadialGradient(f4, f5, f7, Color.argb(Math.round(110.0f * f3), Color.red(SUN_GLOW), Color.green(SUN_GLOW), Color.blue(SUN_GLOW)), 0, Shader.TileMode.CLAMP));
        canvas.drawCircle(f4, f5, f7, paint);
        paint.setShader(null);
        if (f6 < 0.6f) {
            float f8 = i * 0.45f;
            paint.setShader(new RadialGradient(f4, f, f8, Color.argb(Math.round((1.0f - (f6 / 0.6f)) * 90.0f * f3), 255, 150, 80), 0, Shader.TileMode.CLAMP));
            canvas.drawCircle(f4, f, f8, paint);
            paint.setShader(null);
        }
        paint.setColor(withAlpha(SUN_COLOR, (0.75f * f3) + 0.25f));
        canvas.drawCircle(f4, f5, f2, paint);
    }

    private static void drawMoon(Canvas canvas, int i, float f, float[] fArr, float f2, float f3, long j, float f4) {
        float f5 = fArr[0];
        float f6 = fArr[1];
        float f7 = fArr[2];
        Paint paint = new Paint(1);
        double dMoonPhase = moonPhase(j);
        double dMoonIllumination = moonIllumination(j);
        float f8 = f3 * ((((float) dMoonIllumination) * 0.82f) + 0.18f);
        float f9 = f2 * 2.6f;
        paint.setShader(new RadialGradient(f5, f6, f9, Color.argb(Math.round(f8 * 70.0f), 200, NfcShare.INS_COMMIT, 240), 0, Shader.TileMode.CLAMP));
        canvas.drawCircle(f5, f6, f9, paint);
        paint.setShader(null);
        if (f7 < 0.6f) {
            float f10 = i * 0.4f;
            paint.setShader(new RadialGradient(f5, f, f10, Color.argb(Math.round((1.0f - (f7 / 0.6f)) * 55.0f * f8), 240, 200, 150), 0, Shader.TileMode.CLAMP));
            canvas.drawCircle(f5, f, f10, paint);
            paint.setShader(null);
        }
        float f11 = (f3 * 0.75f) + 0.25f;
        paint.setColor(Color.argb(Math.round(46.0f * f11), Color.red(MOON_COLOR), Color.green(MOON_COLOR), Color.blue(MOON_COLOR)));
        canvas.drawCircle(f5, f6, f2, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.0f, 0.02f * f2));
        paint.setColor(Color.argb(Math.round(70.0f * f11), Color.red(MOON_COLOR), Color.green(MOON_COLOR), Color.blue(MOON_COLOR)));
        canvas.drawCircle(f5, f6, f2, paint);
        paint.setStyle(Paint.Style.FILL);
        if (dMoonIllumination < 0.004d) {
            return;
        }
        boolean z = dMoonPhase < 0.5d;
        float fAbs = ((float) Math.abs(Math.cos(dMoonPhase * 6.283185307179586d))) * f2;
        Path path = new Path();
        float f12 = f6 - f2;
        float f13 = f6 + f2;
        path.arcTo(f5 - f2, f12, f5 + f2, f13, -90.0f, z ? 180.0f : -180.0f, true);
        float f14 = z == ((dMoonIllumination > 0.5d ? 1 : (dMoonIllumination == 0.5d ? 0 : -1)) < 0) ? -180.0f : 180.0f;
        if (fAbs < 0.75f) {
            path.lineTo(f5, f12);
        } else {
            path.arcTo(f5 - fAbs, f12, f5 + fAbs, f13, 90.0f, f14, false);
        }
        path.close();
        canvas.save();
        canvas.rotate((0.5f - f4) * 36.0f, f5, f6);
        paint.setColor(withAlpha(MOON_COLOR, f11));
        canvas.drawPath(path, paint);
        canvas.save();
        canvas.clipPath(path);
        paint.setColor(withAlpha(MOON_CRATER, f11));
        float f15 = 0.3f * f2;
        canvas.drawCircle(f5 - f15, f6 - (0.2f * f2), 0.16f * f2, paint);
        canvas.drawCircle((f2 * 0.25f) + f5, f15 + f6, 0.12f * f2, paint);
        float f16 = 0.35f * f2;
        canvas.drawCircle(f5 + f16, f6 - f16, 0.09f * f2, paint);
        canvas.drawCircle(f5 - (0.1f * f2), (0.45f * f2) + f6, 0.08f * f2, paint);
        float f17 = 0.07f * f2;
        canvas.drawCircle((0.05f * f2) + f5, f6 - (0.55f * f2), f17, paint);
        canvas.drawCircle(f5 - (0.48f * f2), f6 + (f2 * 0.28f), f17, paint);
        canvas.restore();
        canvas.restore();
    }

    private static float ridge(float f, int i) {
        double d = f;
        double d2 = i;
        return (float) Math.max(0.05d, Math.min(1.0d, (Math.sin((9.1d * d) + (1.7d * d2)) * 0.26d) + 0.52d + (Math.sin((21.7d * d) + (4.3d * d2)) * 0.15d) + (Math.sin((d * 43.9d) + (d2 * 8.1d)) * 0.07d)));
    }

    private static float windFactor(SkyWeather.Snapshot snapshot) {
        if (snapshot == null || snapshot.condition == 0) {
            return 0.35f;
        }
        return Math.max(0.12f, Math.min(1.35f, (snapshot.windKmh / 38.0f) + 0.12f));
    }

    private static float gust(double d) {
        return (float) ((Math.sin(0.45d * d) * 0.25d) + 0.75d + (Math.sin((d * 1.63d) + 1.7d) * 0.15d));
    }

    private static void drawPine(Canvas canvas, float f, float f2, float f3, float f4, int i, Paint paint) {
        canvas.save();
        canvas.translate(f, f2);
        canvas.rotate((float) Math.toDegrees(f4));
        paint.setColor(i);
        float f5 = f3 * 0.16f;
        float f6 = -f3;
        canvas.drawRect((-f5) * 0.14f, f6 * 0.16f, f5 * 0.14f, ICE_SOLID_C, paint);
        for (int i2 = 0; i2 < 3; i2++) {
            float f7 = i2;
            float f8 = ((0.27f * f7) + 0.1f) * f6;
            float f9 = (1.5f - (f7 * 0.38f)) * f5;
            Path path = new Path();
            path.moveTo(-f9, f8);
            path.lineTo(ICE_SOLID_C, f8 - (0.42f * f3));
            path.lineTo(f9, f8);
            path.close();
            canvas.drawPath(path, paint);
        }
        canvas.restore();
    }

    private static void drawMountains(Canvas canvas, int i, int i2, float f, int i3, float f2, long j, float f3, boolean z, float f4) {
        int i4;
        int i5;
        boolean z2 = true;
        Paint paint = new Paint(1);
        int i6 = 0;
        while (i6 < 2) {
            boolean z3 = i6 == 0 ? z2 : false;
            float f5 = i2;
            float f6 = (z3 ? 0.2f : 0.13f) * f5 * f4;
            int iMix = z3 ? mix(i3, -14536370, 0.62f) : mix(i3, -16116958, 0.82f);
            if (f2 > ICE_SOLID_C) {
                iMix = mix(iMix, -16381162, f2 * 0.55f);
            }
            Path path = new Path();
            path.moveTo(ICE_SOLID_C, f);
            int i7 = 0;
            while (true) {
                i4 = 3;
                i5 = 48;
                if (i7 > 48) {
                    break;
                }
                float f7 = i7 / 48;
                if (!z3) {
                    i4 = 7;
                }
                path.lineTo(f7 * i, f - (ridge(f7, i4) * f6));
                i7++;
            }
            float f8 = i;
            path.lineTo(f8, f);
            path.close();
            paint.setColor(iMix);
            canvas.drawPath(path, paint);
            if (z3) {
                paint.setColor(withAlpha(-1511690, 0.55f - (0.3f * f2)));
                int i8 = 1;
                while (i8 < i5) {
                    float f9 = i5;
                    float f10 = i8 / f9;
                    float fRidge = ridge(f10, i4);
                    if (fRidge >= 0.86f - ((1.0f - f4) * 0.28f) && fRidge >= ridge((i8 - 1) / f9, i4) && fRidge >= ridge((i8 + 1) / f9, i4)) {
                        float f11 = f10 * f8;
                        float f12 = f - (fRidge * f6);
                        float f13 = 0.022f * f8;
                        float f14 = 0.1f * f6;
                        Path path2 = new Path();
                        float f15 = f12 + f14;
                        path2.moveTo(f11 - f13, f15);
                        path2.lineTo(f11, f12);
                        path2.lineTo(f11 + f13, f15);
                        float f16 = f13 * 0.35f;
                        float f17 = f12 + (0.72f * f14);
                        path2.lineTo(f11 + f16, f17);
                        path2.lineTo(f11, f12 + (f14 * 0.95f));
                        path2.lineTo(f11 - f16, f17);
                        path2.close();
                        canvas.drawPath(path2, paint);
                    }
                    i8++;
                    i5 = 48;
                    i4 = 3;
                }
            }
            double d = j / 1000.0d;
            int iMix2 = mix(mix(iMix, -16047081, z3 ? 0.35f : 0.55f), Ui.ACCENT, 0.08f);
            int i9 = z3 ? 30 : 22;
            int i10 = 0;
            while (i10 < i9) {
                int i11 = (i10 * 3) + (z3 ? 0 : 500);
                float fHash01 = hash01(i11, 201);
                float fHash02 = (hash01(i11, 202) * 0.75f) + 0.25f;
                float fRidge2 = f - (ridge(fHash01, z3 ? 3 : 7) * f6);
                drawPine(canvas, fHash01 * f8, fRidge2 + ((f - fRidge2) * fHash02), (z3 ? 0.02f : 0.032f) * f5 * ((hash01(i11, 203) * 0.7f) + 0.7f), z ? ((float) Math.sin((((((double) f3) * 1.1d) + 0.7d) * d) + (((double) hash01(i11, 204)) * 6.28d))) * 0.028f * f3 * gust(d) : ICE_SOLID_C, withAlpha(iMix2, z3 ? 0.75f : 0.95f), paint);
                i10++;
                f5 = f5;
            }
            float f18 = f5;
            if (!z3) {
                int i12 = 0;
                while (i12 < 9) {
                    int i13 = (i12 * 7) + 900;
                    int i14 = iMix2;
                    drawPine(canvas, ((hash01(i13, 205) * 0.94f) + 0.03f) * f8, f + (f18 * 0.004f), f18 * 0.055f * ((hash01(i13, 206) * 0.6f) + 0.75f), z ? ((float) Math.sin((((((double) f3) * 1.1d) + 0.7d) * d) + (((double) hash01(i13, 207)) * 6.28d))) * 0.034f * f3 * gust(d) : ICE_SOLID_C, withAlpha(i14, 0.97f), paint);
                    i12++;
                    iMix2 = i14;
                }
            }
            i6++;
            z2 = true;
        }
    }

    static int[] waterPalette(int i, float f, boolean z) {
        int i2 = Ui.ACCENT;
        float f2 = 1.0f - (f * 0.55f);
        int iMix = mix(i, -15454134, 0.55f);
        int iMix2 = mix(i, -16446184, 0.88f);
        if (f > ICE_SOLID_C) {
            float f3 = f * 0.5f;
            iMix = mix(iMix, -16116186, f3);
            iMix2 = mix(iMix2, -16644594, f3);
        }
        return new int[]{mix(iMix, i2, 0.3f * f2), mix(iMix2, i2, f2 * 0.16f), mix(-3153166, i2, 0.5f), mix(z ? SUN_COLOR : MOON_COLOR, i2, 0.22f), mix(-2299146, i2, 0.45f)};
    }

    private static void drawLakeBase(Canvas canvas, int i, int i2, float f, int i3, float f2, boolean z, float f3) {
        Paint paint = new Paint(1);
        int[] iArrWaterPalette = waterPalette(i3, f2, z);
        float f4 = i2;
        paint.setShader(new LinearGradient(ICE_SOLID_C, f, ICE_SOLID_C, f4, iArrWaterPalette[0], iArrWaterPalette[1], Shader.TileMode.CLAMP));
        canvas.drawRect(ICE_SOLID_C, f, i, f4, paint);
        paint.setShader(null);
        if (f3 > 0.01f) {
            drawIceSheet(canvas, i, i2, f, i3, f2, f3, paint);
        }
    }

    private static void drawIceSheet(Canvas canvas, int i, int i2, float f, int i3, float f2, float f3, Paint paint) {
        int iMix;
        int i4;
        float f4 = i2;
        float f5 = f4 - f;
        int iMix2 = mix(i3, -2299406, 0.72f);
        int iMix3 = mix(i3, -5256740, 0.78f);
        if (f2 <= ICE_SOLID_C) {
            iMix = iMix3;
            i4 = iMix2;
        } else {
            float f6 = 0.62f * f2;
            int iMix4 = mix(iMix2, -15326674, f6);
            iMix = mix(iMix3, -15853534, f6);
            i4 = iMix4;
        }
        Path path = new Path();
        float f7 = i;
        path.addRect(ICE_SOLID_C, f, f7, f4, Path.Direction.CW);
        float f8 = 1.0f - f3;
        if (f8 > 0.02f) {
            float f9 = 0.56f * f7 * f8;
            float f10 = 0.58f * f5 * f8;
            float f11 = f7 * 0.5f;
            float f12 = f + (0.52f * f5);
            path.addOval(f11 - f9, f12 - f10, f11 + f9, f12 + f10, Path.Direction.CCW);
            path.setFillType(Path.FillType.EVEN_ODD);
        }
        float f13 = 1.0f;
        paint.setShader(new LinearGradient(ICE_SOLID_C, f, ICE_SOLID_C, f4, i4, iMix, Shader.TileMode.CLAMP));
        canvas.drawPath(path, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        int i5 = 0;
        while (i5 < 26) {
            float fHash01 = hash01(i5, 501) * f7;
            float fHash02 = f + (hash01(i5, 502) * f5);
            float fHash03 = f7 * ((hash01(i5, 503) * 0.1f) + 0.03f);
            double dHash01 = 3.141592653589793d * ((double) hash01(i5, TarConstants.SPARSELEN_GNU_SPARSE));
            paint.setStrokeWidth(Math.max(f13, f4 * 0.0011f));
            paint.setColor(withAlpha(-1, ((0.22f * f3) + 0.1f) * (f13 - (f2 * 0.5f))));
            canvas.drawLine(fHash01, fHash02, fHash01 + (((float) Math.cos(dHash01)) * fHash03), fHash02 + (((float) Math.sin(dHash01)) * fHash03 * 0.35f), paint);
            float fCos = fHash01 + (((float) Math.cos(dHash01)) * fHash03 * 0.5f);
            float fSin = fHash02 + (((float) Math.sin(dHash01)) * fHash03 * 0.18f);
            double d = dHash01 + 0.7d;
            canvas.drawLine(fCos, fSin, fHash01 + (((float) Math.cos(d)) * fHash03 * 0.8f), fHash02 + (((float) Math.sin(d)) * fHash03 * 0.3f), paint);
            i5++;
            f13 = f13;
        }
        float f14 = f13;
        paint.setStyle(Paint.Style.FILL);
        for (int i6 = 0; i6 < 90; i6++) {
            float fHash04 = hash01(i6, UnixStat.DEFAULT_LINK_PERM) * f7;
            float fHash05 = f + (hash01(i6, 512) * f5);
            paint.setColor(withAlpha(-1, 0.08f * f3 * (f14 - (f2 * 0.5f))));
            canvas.drawCircle(fHash04, fHash05, Math.max(f14, 0.0016f * f4) * (hash01(i6, 513) + 0.5f), paint);
        }
    }

    private static void drawLakeDynamic(Canvas canvas, int i, int i2, float f, int i3, float f2, float f3, float f4, boolean z, float f5, int i4, long j, float f6, float f7, float f8) {
        float f9;
        int i5;
        float fHash01;
        int i6 = i;
        Paint paint = new Paint(1);
        float f10 = i2;
        float f11 = f10 - f;
        int[] iArrWaterPalette = waterPalette(i3, f2, z);
        double d = j / 1000.0d;
        float f12 = 1.0f;
        paint.setStrokeWidth(Math.max(1.0f, 0.0012f * f10));
        for (int i7 = 0; i7 < 26; i7++) {
            float fHash02 = f + (((hash01(i7, 11) + ((float) ((0.008d * d) * ((double) (f6 + 0.4f))))) % 1.0f) * f11);
            float f13 = (fHash02 - f) / f11;
            float f14 = i6;
            float fHash03 = hash01(i7, 12) * f14;
            float fHash04 = ((hash01(i7, 13) * 0.16f) + 0.05f) * f14 * (f13 + 0.5f);
            paint.setColor(withAlpha(iArrWaterPalette[2], (((1.0f - f13) * 0.05f) + 0.05f) * (1.0f - f7)));
            canvas.drawLine(fHash03, fHash02, Math.min(f14, fHash04 + fHash03), fHash02, paint);
        }
        float f15 = 0.03f;
        if (f5 <= 0.03f) {
            f9 = f10;
            i5 = 5;
        } else {
            int i8 = iArrWaterPalette[3];
            paint.setStrokeCap(Paint.Cap.ROUND);
            int i9 = 0;
            while (i9 < 42) {
                float f16 = i9 / 41;
                float f17 = f + (((0.94f * f16) + f15) * f11);
                float f18 = f4 * ((1.5f * f16) + 0.55f);
                float f19 = f10;
                double d2 = f16;
                float fSin = f3 + (((float) Math.sin((1.7d * d) + (14.0d * d2))) * f4 * 0.16f * (f16 + 0.3f));
                float f20 = (f12 - (0.82f * f16)) * f5 * 0.75f;
                paint.setStrokeWidth(Math.max(1.2f, 0.006f * f11 * (f16 + 0.6f)));
                int i10 = 0;
                while (i10 < 5) {
                    int i11 = (i9 * 7) + i10;
                    float fHash05 = hash01(i11, 21);
                    int i12 = i10;
                    double d3 = fHash05;
                    double d4 = d2;
                    float fAbs = (((float) Math.abs(Math.sin(((d3 + 0.9d) * d) + (19.0d * d3) + (9.0d * d2)))) * 0.65f) + 0.35f;
                    float fHash06 = (((hash01(i11, 22) * 2.0f) - f12) * f18) + (((float) Math.sin((2.3d * d) + (d3 * 31.0d))) * f4 * 0.08f);
                    float fAbs2 = ((fHash05 * 0.4f) + 0.18f) * f4 * (f12 - (Math.abs(fHash06) / (f18 * 1.6f)));
                    if (fAbs2 > f12) {
                        paint.setColor(withAlpha(i8, fAbs * f20 * Math.max(ICE_SOLID_C, f12 - (Math.abs(fHash06) / (1.25f * f18)))));
                        float f21 = fSin + fHash06;
                        float f22 = fAbs2 / 2.0f;
                        canvas.drawLine(f21 - f22, f17, f21 + f22, f17, paint);
                    }
                    i10 = i12 + 1;
                    i9 = i9;
                    i8 = i8;
                    d2 = d4;
                    f12 = 1.0f;
                }
                i9++;
                f15 = 0.03f;
                f12 = 1.0f;
                f10 = f19;
            }
            f9 = f10;
            i5 = 5;
            paint.setStrokeCap(Paint.Cap.BUTT);
        }
        boolean z2 = i4 == i5 || i4 == 7;
        float fClamp01 = Float.isNaN(f8) ? 1.0f : 0.1f + (clamp01(f8) * 2.4f);
        int iRound = Math.round((z2 ? 46 : 16) * (1.0f - f7) * fClamp01);
        paint.setStyle(Paint.Style.STROKE);
        int i13 = 0;
        while (i13 < iRound) {
            if (z2) {
                fHash01 = (hash01(i13, 31) * 0.9f) + 0.9f;
            } else {
                fHash01 = (hash01(i13, 31) * 2.6f) + 2.6f;
            }
            double d5 = d;
            float fHash07 = (float) (((d / ((double) fHash01)) + ((double) hash01(i13, 32))) % 1.0d);
            float f23 = i6;
            float fHash08 = hash01(i13, 33) * f23;
            float fHash09 = hash01(i13, 34);
            float f24 = f + (((0.9f * fHash09) + 0.06f) * f11);
            float f25 = (z2 ? f23 * 0.016f : f23 * 0.03f) * (fHash09 + 0.4f) * fHash07;
            if (f25 >= 1.0f) {
                paint.setStrokeWidth(Math.max(1.0f, f9 * 0.0011f));
                paint.setColor(withAlpha(iArrWaterPalette[4], (z2 ? 0.3f : 0.2f) * Math.min(1.6f, fClamp01) * (1.0f - fHash07) * ((fHash09 * 0.6f) + 0.4f) * ((f6 * 0.55f) + 0.65f)));
                float f26 = f25 * 0.3f;
                canvas.drawOval(fHash08 - f25, f24 - f26, fHash08 + f25, f24 + f26, paint);
            }
            i13++;
            i6 = i;
            d = d5;
        }
        paint.setStyle(Paint.Style.FILL);
    }

    /* JADX WARN: Code duplicated, block: B:90:0x0463  */
    private static void drawShoreDressing(Canvas canvas, int i, int i2, float f, float f2, long j, float f3, boolean z, float f4, float f5, float f6, int i3, float f7, float f8, float f9, boolean z2) {
        int iMix;
        int iMix2;
        float f10;
        float f11;
        int iSaveLayerAlpha;
        int i4;
        float f12;
        float f13;
        float f14;
        int i5;
        float f15;
        float fSin;
        float fClamp01;
        float fClamp02;
        Canvas canvas2;
        float fMax;
        int i6 = i;
        float f16 = f;
        float f17 = f3;
        Paint paint = new Paint(1);
        double d = j;
        double d2 = (d / 1000.0d) + WILDLIFE_PHASE_S;
        float f18 = i2;
        float f19 = f18 - f16;
        float fGust = z ? gust(d2) * f17 : 0.0f;
        int iMix3 = mix(-15583969, Ui.ACCENT, 0.12f);
        if (f2 <= ICE_SOLID_C) {
            iMix = iMix3;
        } else {
            iMix = mix(iMix3, -16446200, f2 * 0.6f);
        }
        if (Float.isNaN(f9)) {
            iMix2 = iMix;
        } else {
            float fClamp03 = clamp01(f9);
            if (fClamp03 >= 0.45f) {
                iMix2 = iMix;
                fMax = ICE_SOLID_C;
            } else {
                float fClamp04 = clamp01((0.45f - fClamp03) / 0.15f);
                fMax = fClamp04 * fClamp04 * (3.0f - (fClamp04 * 2.0f));
                iMix2 = mix(iMix, -15360, fMax);
            }
            if (fClamp03 < 0.2f) {
                float fClamp05 = clamp01((0.2f - fClamp03) / 0.1f);
                float f20 = (3.0f - (fClamp05 * 2.0f)) * fClamp05 * fClamp05;
                iMix2 = mix(iMix2, -1754849, f20);
                fMax = Math.max(fMax, f20);
            }
            if (f2 > ICE_SOLID_C) {
                iMix2 = mix(iMix2, -16446200, f2 * (0.45f - (fMax * 0.3f)));
            }
        }
        if (z2 && z) {
            float fCos = 0.5f - (((float) Math.cos((d * 6.283185307179586d) / 1600.0d)) * 0.5f);
            iMix2 = mix(iMix2, mix(iMix2, -1, 0.55f), fCos * 0.42f);
            f10 = fCos;
        } else {
            f10 = ICE_SOLID_C;
        }
        float f21 = 1.0f - f6;
        if (f6 > 0.01f) {
            f11 = ICE_SOLID_C;
            iSaveLayerAlpha = canvas.saveLayerAlpha(new RectF(ICE_SOLID_C, f16, i6, f18), Math.round(255.0f * f21), 31);
        } else {
            f11 = ICE_SOLID_C;
            iSaveLayerAlpha = -1;
        }
        float[] fArr = new float[7];
        int i7 = iMix2;
        float[] fArr2 = new float[7];
        float[] fArr3 = new float[7];
        int i8 = 0;
        while (i8 < 7) {
            float fHash01 = (hash01(i8, 301) * 0.72f) + 0.14f;
            float fHash02 = (hash01(i8, 302) * 0.84f) + 0.08f;
            int i9 = iMix;
            double d3 = f17;
            float[] fArr4 = fArr3;
            double d4 = 6.283d * d2;
            float f22 = f21;
            int i10 = iSaveLayerAlpha;
            Paint paint2 = paint;
            double d5 = i8;
            double dSin = ((Math.sin((d4 / ((double) ((i8 * 37) + 115))) + (2.39d * d5)) * 0.62d) + (Math.sin((d4 / ((double) ((i8 * 29) + 57))) + (5.11d * d5)) * 0.38d)) * ((0.13d * d3) + 0.1d) * ((double) f21);
            float[] fArr5 = fArr2;
            float fReflect = reflect(fHash01 + ((float) (((0.045d * d3) + 0.028d) * Math.sin((d4 / ((double) ((i8 * 41) + 145))) + (3.71d * d5)))), 0.1f, 0.9f);
            float f23 = i;
            fArr[i8] = reflect(fHash02 + ((float) dSin), 0.07f, 0.93f) * f23;
            if (z) {
                fSin = ((float) Math.sin((((d3 * 0.9d) + 0.8d) * d2) + (d5 * 1.9d))) * f19 * 0.006f * (f3 + 0.4f) * f22;
            } else {
                fSin = ICE_SOLID_C;
            }
            fArr5[i8] = (f19 * fReflect) + f16 + fSin;
            fArr4[i8] = f23 * ((fReflect * 0.052f) + 0.034f);
            float f24 = fArr4[i8] * 0.32f;
            int iMix4 = mix(i9, -13735116, 0.45f);
            paint2.setStyle(Paint.Style.FILL);
            paint2.setColor(withAlpha(iMix4, 0.92f));
            float fHash03 = (hash01(i8, 303) * 360.0f) + (((float) ((((d3 * 2.2d) + 1.0d) * d2) * ((double) (i8 % 2 == 0 ? 1 : -1)))) % 360.0f);
            float[] fArr6 = fArr;
            int i11 = i7;
            canvas.drawArc(fArr[i8] - fArr4[i8], fArr5[i8] - f24, fArr[i8] + fArr4[i8], fArr5[i8] + f24, fHash03, 325.0f, true, paint2);
            paint2.setColor(withAlpha(mix(iMix4, -1, 0.18f), 0.5f));
            float f25 = f24 * 0.7f;
            canvas.drawArc(fArr6[i8] - (fArr4[i8] * 0.7f), fArr5[i8] - f25, (fArr4[i8] * 0.7f) + fArr6[i8], fArr5[i8] + f25, fHash03, 325.0f, true, paint2);
            if (Float.isNaN(f8)) {
                fClamp01 = f4;
            } else {
                fClamp01 = (clamp01(f8) * 0.88f) + 0.12f;
            }
            if (i8 == 1 || i8 == 5) {
                fClamp02 = 1.0f;
            } else if (i8 == 3) {
                fClamp02 = clamp01((fClamp01 - 0.45f) / 0.2f);
            } else if (i8 == 6) {
                fClamp02 = clamp01((fClamp01 - 0.65f) / 0.2f);
            } else {
                fClamp02 = Float.isNaN(f8) ? 0.0f : clamp01((fClamp01 - 0.75f) / 0.2f);
            }
            if (fClamp02 <= ICE_SOLID_C) {
                canvas2 = canvas;
            } else {
                float f26 = fArr6[i8] + (fArr4[i8] * 0.35f);
                float f27 = fArr5[i8] - (f24 * 0.5f);
                float f28 = fArr4[i8] * ((0.26f * fClamp01) + 0.09f) * fClamp02;
                float f29 = ((fClamp01 * 0.45f) + 0.55f) * f28;
                paint2.setColor(withAlpha(mix(-870192, Ui.ACCENT, 0.2f), 0.95f));
                for (int i12 = 0; i12 < 5; i12++) {
                    double d6 = (((((double) i12) * 3.141592653589793d) * 2.0d) / 5.0d) - 1.5707963267948966d;
                    canvas.drawCircle((((float) Math.cos(d6)) * f29) + f26, (((float) Math.sin(d6)) * f29 * 0.55f) + f27, 0.72f * f28, paint2);
                }
                canvas2 = canvas;
                paint2.setColor(withAlpha(-8054, 0.95f));
                canvas2.drawCircle(f26, f27, f28 * 0.5f, paint2);
            }
            i8++;
            f16 = f;
            f17 = f3;
            f21 = f22;
            f11 = 0.0f;
            fArr = fArr6;
            fArr3 = fArr4;
            fArr2 = fArr5;
            iSaveLayerAlpha = i10;
            i7 = i11;
            iMix = i9;
            paint = paint2;
            i6 = i;
        }
        int i13 = i7;
        float[] fArr7 = fArr;
        int i14 = iSaveLayerAlpha;
        float f30 = f11;
        float[] fArr8 = fArr3;
        float[] fArr9 = fArr2;
        int i15 = i6;
        Paint paint3 = paint;
        int i16 = iMix;
        int[] iArr = {0, 2, 4};
        if (z && f6 < 0.5f) {
            long j2 = (long) (d2 / 70.0d);
            int i17 = (int) (j2 % 100000);
            if (hash01(i17, 311) < 0.6f) {
                double dHash01 = d2 - (((j2 * 70.0d) + 6.0d) + ((double) (hash01(i17, 312) * 45.0f)));
                if (dHash01 >= 0.0d && dHash01 <= 2.9d) {
                    int iHash01 = ((int) (hash01(i17, 313) * 3.0f)) % 3;
                    i4 = iHash01;
                    f12 = dHash01 < 0.55d ? (float) (dHash01 / 0.55d) : dHash01 < 2.2d ? 1.0f : ((float) ((dHash01 - 2.2d) / 0.55d)) + 1.0f;
                } else {
                    i4 = -1;
                    f12 = f30;
                }
            } else {
                i4 = -1;
                f12 = f30;
            }
        } else {
            i4 = -1;
            f12 = f30;
        }
        int i18 = 0;
        while (i18 < 3) {
            int i19 = iArr[i18];
            int iMin = Math.min(6, i19 + 1);
            float f31 = fArr7[i19];
            float f32 = fArr9[i19];
            if (i18 != i4) {
                i18 = i18;
                i4 = i4;
                f15 = f30;
            } else {
                float f33 = f12 <= 1.0f ? f12 : 2.0f - f12;
                float f34 = fArr7[i19] + ((fArr7[iMin] - fArr7[i19]) * f33);
                float f35 = 4.0f * f33 * (1.0f - f33);
                float f36 = (fArr9[i19] + ((fArr9[iMin] - fArr9[i19]) * f33)) - ((f35 * f19) * 0.1f);
                if (f12 >= 0.92f && f12 <= 1.6f) {
                    drawSplash(canvas, fArr7[iMin], fArr9[iMin], f19, ((double) (f12 - 0.92f)) * 0.55d, paint3);
                }
                if (f12 >= 1.92f) {
                    drawSplash(canvas, fArr7[i19], fArr9[i19], f19, ((double) (f12 - 1.92f)) * 0.55d, paint3);
                }
                f31 = f34;
                f15 = f35;
                f32 = f36;
            }
            drawFrog(canvas, f31, f32, 0.62f * fArr8[i19], f15, i16, paint3);
            i18++;
            i4 = i4;
        }
        if (i14 >= 0) {
            canvas.restoreToCount(i14);
        }
        int i20 = i16;
        drawDeciduousTrees(canvas, i, i2, f, f2, j, f3, z, f5, i3, paint3, f7);
        drawMessageLogs(canvas, i, i2, f, f2, j, f3, z, i20, paint3);
        paint3.setStyle(Paint.Style.STROKE);
        paint3.setStrokeCap(Paint.Cap.ROUND);
        int i21 = 0;
        while (true) {
            f13 = 0.05f;
            if (i21 >= 26) {
                break;
            }
            float f37 = i15;
            float fHash04 = hash01(i21, 321) * f37;
            float fHash05 = ((hash01(i21, 322) * 0.03f) + 0.026f) * f18 * ((0.75f * f4) + 0.6f) * f5 * ((0.05f * f10) + 1.0f);
            float fHash06 = fGust * fHash05 * 0.45f * ((hash01(i21, 323) * 0.7f) + 0.6f);
            paint3.setStrokeWidth(Math.max(1.2f, 0.0022f * f37));
            int i22 = i13;
            paint3.setColor(withAlpha(i22, 0.85f));
            Path path = new Path();
            float f38 = 0.004f * f18;
            path.moveTo(fHash04, f + f38);
            float f39 = fHash04 + fHash06;
            float f40 = f - fHash05;
            path.quadTo((fHash06 * 0.3f) + fHash04, f - (fHash05 * 0.6f), f39, f40);
            canvas.drawPath(path, paint3);
            if (hash01(i21, 324) >= 0.35f) {
                i5 = i20;
            } else {
                paint3.setStyle(Paint.Style.FILL);
                i5 = i20;
                paint3.setColor(withAlpha(mix(-10864098, i5, 0.3f), 0.9f));
                float f41 = f37 * 0.0035f;
                canvas.drawOval(f39 - f41, f40 - ((0.012f * f18) * f5), f39 + f41, (f38 * f5) + f40, paint3);
                paint3.setStyle(Paint.Style.STROKE);
            }
            i21++;
            i13 = i22;
            i20 = i5;
        }
        int i23 = i13;
        int i24 = 0;
        float f42 = 0.3f;
        int i25 = 0;
        while (i25 < 48) {
            float f43 = i15;
            float fHash07 = hash01(i25, 331) * f43;
            float fHash08 = ((hash01(i25, 332) * 0.065f) + f13) * f18 * ((1.25f * f4) + 0.38f) * f5 * ((f10 * f13) + 1.0f);
            int i26 = i24;
            while (i26 < 6) {
                float f44 = (i26 - (5 / 2.0f)) * f43 * 0.006f;
                int i27 = (i25 * 6) + i26;
                float fHash09 = ((hash01(i27, 333) * 0.5f) + 0.7f) * fHash08;
                float fHash010 = (fGust * fHash09 * 0.55f * ((hash01(i27, 334) * 0.8f) + 0.6f)) + (f44 * 0.6f);
                paint3.setStrokeWidth(Math.max(1.4f, 0.003f * f43));
                if (Float.isNaN(f9) || f9 >= 0.45f) {
                    f14 = 0.35f;
                } else {
                    f14 = f9 > f42 ? 0.08f : f30;
                }
                paint3.setColor(withAlpha(mix(i23, -12682694, f14), 0.92f));
                Path path2 = new Path();
                float f45 = f44 + fHash07;
                path2.moveTo(f45, f18 + 2.0f);
                path2.quadTo((0.25f * fHash010) + f45, f18 - (fHash09 * 0.6f), f45 + fHash010, f18 - fHash09);
                canvas.drawPath(path2, paint3);
                i26++;
                f42 = 0.3f;
            }
            i25++;
            f13 = 0.05f;
            i24 = 0;
            f42 = 0.3f;
        }
        paint3.setStyle(Paint.Style.FILL);
        paint3.setStrokeCap(Paint.Cap.BUTT);
    }

    private static float reflect(float f, float f2, float f3) {
        float f4 = f3 - f2;
        float f5 = 2.0f * f4;
        float f6 = (f - f2) % f5;
        if (f6 < ICE_SOLID_C) {
            f6 += f5;
        }
        if (f6 > f4) {
            f6 = f5 - f6;
        }
        return f2 + f6;
    }

    private static String ellipsize(Paint paint, String str, float f) {
        if (paint.measureText(str) <= f) {
            return str;
        }
        return str.substring(0, Math.max(0, paint.breakText(str, true, f, null) - 1)) + "…";
    }

    private static void drawCarved(Canvas canvas, Paint paint, String str, float f, float f2, float f3, float f4) {
        Paint.FontMetrics fontMetrics = paint.getFontMetrics();
        float f5 = f2 - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f);
        paint.setColor(withAlpha(-15463676, 0.85f * f4));
        canvas.drawText(str, f, Math.max(1.0f, f3 * 0.045f) + f5, paint);
        paint.setColor(withAlpha(-4156, f4 * 0.97f));
        canvas.drawText(str, f, f5, paint);
    }

    private static void drawMessageLogs(Canvas canvas, int i, int i2, float f, float f2, long j, float f3, boolean z, int i3, Paint paint) {
        float f4;
        int iMix;
        String strValueOf;
        j = j;
        f3 = f3;
        int i4 = i3;
        float f5 = i2 - f;
        Iterator<MessageLogs.Active> it = MessageLogs.frame(j, z, f3).iterator();
        while (it.hasNext()) {
            MessageLogs.Active next = it.next();
            float fProgress = next.progress(j);
            if (fProgress < ICE_SOLID_C || fProgress >= 1.0f) {
                next.bounds.setEmpty();
                f5 = f5;
                it = it;
            } else {
                String strNameText = next.entry.nameText(MessageLogs.previewHidden);
                String strMessageText = next.entry.messageText(MessageLogs.previewHidden);
                float f6 = strMessageText.isEmpty() ? 0.0f : next.expand;
                paint.setStyle(Paint.Style.FILL);
                paint.setFakeBoldText(true);
                float f7 = i;
                float fMax = Math.max(12.0f, ((next.depth * 0.16f) + 0.92f) * 0.037f * f7);
                float f8 = fMax * 0.92f;
                float f9 = f7 * 0.76f;
                paint.setTextSize(fMax);
                String strEllipsize = ellipsize(paint, strNameText, f9);
                float fMeasureText = paint.measureText(strEllipsize);
                paint.setTextSize(f8);
                String strEllipsize2 = ellipsize(paint, strMessageText, f9);
                float fMeasureText2 = paint.measureText(strEllipsize2);
                float fMax2 = Math.max(((next.depth * 0.055f) + 0.045f) * f5, fMax * 1.85f);
                float f10 = fMax2 * 0.62f;
                float f11 = f7 * 0.94f;
                float f12 = fMax * 0.7f * 2.0f;
                Iterator<MessageLogs.Active> it2 = it;
                float fMin = Math.min(f11, Math.max(f7 * 0.34f, fMeasureText + f12 + f10));
                float fMin2 = fMin + ((Math.min(f11, Math.max(fMin, (fMeasureText2 + f12) + f10)) - fMin) * f6);
                float f13 = fMax2 + (1.45f * f8 * f6);
                float f14 = (fMin2 * 2.0f) + f7;
                if (next.dir > 0) {
                    f4 = (-fMin2) + (f14 * fProgress);
                } else {
                    f4 = (f7 + fMin2) - (f14 * fProgress);
                }
                double d = j / 1000.0d;
                float f15 = f8;
                float f16 = f4;
                float f17 = f13;
                float fSin = f + (next.depth * f5) + (((float) Math.sin((((((double) f3) * 0.8d) + 0.7d) * d) + ((double) next.seed))) * f5 * 0.008f * (0.4f + f3));
                float fSin2 = ((float) Math.sin((d * 0.5d) + ((double) next.seed))) * ((1.6f * f3) + 1.2f);
                int iMix2 = mix(-11914720, i4, 0.25f);
                if (f2 <= ICE_SOLID_C) {
                    iMix = iMix2;
                } else {
                    iMix = mix(iMix2, -16119803, f2 * 0.55f);
                }
                paint.setStyle(Paint.Style.STROKE);
                float f18 = 1.0f;
                paint.setStrokeWidth(Math.max(1.0f, 0.0016f * f7));
                int i5 = 0;
                while (i5 < 3) {
                    float f19 = i5;
                    float f20 = f16 - (next.dir * (((f19 * 0.3f) + 0.55f) * fMin2));
                    float fMin3 = Math.min(f7 * 0.2f, fMin2 * ((0.13f * f19) + 0.16f));
                    paint.setColor(withAlpha(mix(-4202258, Ui.ACCENT, 0.25f), 0.3f - (f19 * 0.08f)));
                    float f21 = (f17 * 0.18f) + fSin;
                    float f22 = fMin3 * 0.16f;
                    canvas.drawOval(f20 - fMin3, f21 - f22, fMin3 + f20, f21 + f22, paint);
                    i5++;
                    iMix = iMix;
                    f15 = f15;
                    f18 = 1.0f;
                    f7 = f7;
                    f5 = f5;
                    f17 = f17;
                }
                int i6 = iMix;
                float f23 = f5;
                float f24 = f15;
                float f25 = f17;
                canvas.save();
                canvas.translate(f16, fSin);
                canvas.rotate(fSin2);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(withAlpha(i6, 0.96f));
                float f26 = -fMin2;
                float f27 = -f25;
                float f28 = f27 / 2.0f;
                float f29 = fMin2 / 2.0f;
                float f30 = f25 / 2.0f;
                canvas.drawRoundRect(f26 / 2.0f, f28, f29, f30, f30, f30, paint);
                paint.setStyle(Paint.Style.STROKE);
                float f31 = f25 * 0.06f;
                paint.setStrokeWidth(Math.max(f18, f31));
                float f32 = 0.45f;
                paint.setColor(withAlpha(mix(i6, -16777216, 0.35f), 0.45f));
                int i7 = -1;
                while (i7 <= 1) {
                    float f33 = i7 * f25 * 0.34f;
                    canvas.drawLine(f26 * 0.44f, f33, 0.42f * fMin2, f33, paint);
                    i7 += 2;
                    f32 = f32;
                }
                paint.setColor(withAlpha(mix(i6, -5952, f32), 0.5f));
                float f34 = f27 * 0.42f;
                canvas.drawLine(f26 * 0.44f, f34, fMin2 * 0.42f, f34, paint);
                paint.setStyle(Paint.Style.FILL);
                i4 = i3;
                paint.setColor(withAlpha(mix(i4, Ui.ACCENT, 0.3f), 0.7f));
                canvas.drawOval(f26 * 0.32f, f27 * 0.54f, f26 * 0.1f, f27 * 0.3f, paint);
                float f35 = next.dir * fMin2 * 0.47f;
                paint.setColor(withAlpha(mix(-3626888, i6, 0.35f), 0.95f));
                float f36 = f25 * 0.3f;
                float f37 = 0.42f * f25;
                canvas.drawOval(f35 - f36, f34, f35 + f36, f37, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Math.max(1.0f, f31));
                paint.setColor(withAlpha(i6, 0.8f));
                float f38 = f25 * 0.19f;
                canvas.drawOval(f35 - f38, f27 * 0.27f, f35 + f38, f25 * 0.27f, paint);
                float f39 = f25 * 0.09f;
                canvas.drawOval(f35 - f39, f27 * 0.13f, f35 + f39, f25 * 0.13f, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setTextAlign(Paint.Align.CENTER);
                float f40 = ((-next.dir) * f10) / 2.0f;
                float f41 = fMax * 1.25f;
                float f42 = f24 * 1.25f;
                float f43 = (-(f41 + (f6 * f42))) / 2.0f;
                paint.setTextSize(fMax);
                drawCarved(canvas, paint, strEllipsize, f40, f43 + (f41 / 2.0f), fMax, 1.0f);
                if (f6 > 0.03f) {
                    paint.setTextSize(f24);
                    drawCarved(canvas, paint, strEllipsize2, f40, f43 + f41 + (f42 / 2.0f), f24, f6);
                }
                if (next.entry.count > 1) {
                    if (next.entry.count <= 99) {
                        strValueOf = String.valueOf(next.entry.count);
                    } else {
                        strValueOf = "99+";
                    }
                    float fMax3 = Math.max(fMax * 0.62f, f25 * 0.34f);
                    float f44 = (-next.dir) * (f29 - (0.55f * fMax3));
                    float f45 = f28 + (fMax3 * 0.25f);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(withAlpha(-3790808, 0.97f));
                    canvas.drawCircle(f44, f45, fMax3, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Math.max(1.5f, 0.14f * fMax3));
                    paint.setColor(withAlpha(-4156, 0.95f));
                    canvas.drawCircle(f44, f45, fMax3, paint);
                    paint.setStyle(Paint.Style.FILL);
                    paint.setTextAlign(Paint.Align.CENTER);
                    paint.setTextSize(fMax3 * (strValueOf.length() > 2 ? 0.78f : 1.05f));
                    paint.setColor(-1);
                    Paint.FontMetrics fontMetrics = paint.getFontMetrics();
                    canvas.drawText(strValueOf, f44, f45 - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), paint);
                }
                paint.setTextAlign(Paint.Align.LEFT);
                paint.setFakeBoldText(false);
                canvas.restore();
                if (next.seed % 3 == 0) {
                    drawFrog(canvas, f16 - (fMin2 * 0.18f), fSin - f37, Math.min(f25 * 1.15f, 1.9f * fMax), ICE_SOLID_C, i3, paint);
                }
                float f46 = f25 * 0.75f;
                next.bounds.set(f16 - f29, fSin - f46, f16 + f29, fSin + f46);
                f5 = f23;
                it = it2;
            }
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private static void drawDeciduousTrees(Canvas canvas, int i, int i2, float f, float f2, long j, float f3, boolean z, float f4, int i3, Paint paint, float f5) {
        float fClamp01;
        int iMix;
        float f6;
        if (f4 <= 0.01f) {
            return;
        }
        if (Float.isNaN(f5)) {
            fClamp01 = leafDensity(i3);
        } else {
            fClamp01 = clamp01(f5);
        }
        int iCanopyColor = canopyColor(i3);
        float f7 = ICE_SOLID_C;
        if (f2 <= ICE_SOLID_C) {
            iMix = iCanopyColor;
        } else {
            iMix = mix(iCanopyColor, -16381178, f2 * 0.6f);
        }
        double d = j / 1000.0d;
        float[][] fArr = {new float[]{0.16f, -1.0f, 0.075f, 11.0f}, new float[]{0.84f, -1.0f, 0.085f, 23.0f}, new float[]{0.62f, -1.0f, 0.06f, 37.0f}, new float[]{0.045f, 1.0f, 0.17f, 41.0f}, new float[]{0.96f, 1.0f, 0.19f, 53.0f}};
        int i4 = 0;
        while (i4 < 5) {
            float[] fArr2 = fArr[i4];
            float f8 = fArr2[0] * i;
            float f9 = fArr2[1] < f7 ? f + (i2 * 0.006f) : i2 * 0.995f;
            float f10 = i2 * fArr2[2] * f4;
            int i5 = (int) fArr2[3];
            float fSin = z ? ((float) Math.sin(((((double) f3) + 0.6d) * d) + ((double) i5))) * 0.02f * f3 * gust(d) : ICE_SOLID_C;
            canvas.save();
            canvas.translate(f8, f9);
            canvas.rotate((float) Math.toDegrees(fSin));
            int iMix2 = mix(-12965348, -16120059, f2 * 0.6f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(iMix2);
            paint.setStrokeWidth(Math.max(1.5f, 0.045f * f10));
            float f11 = -f10;
            canvas.drawLine(ICE_SOLID_C, ICE_SOLID_C, ICE_SOLID_C, f11 * 0.52f, paint);
            int i6 = 7;
            float[][] fArr3 = (float[][]) Array.newInstance((Class<?>) Float.TYPE, 7, 2);
            int i7 = 0;
            while (true) {
                f6 = 2.0f;
                if (i7 >= i6) {
                    break;
                }
                int i8 = i5 + i7;
                float fHash01 = ((hash01(i8, 601) * 2.0f) - 1.0f) * f10 * 0.42f;
                float fHash02 = f11 * ((hash01(i8, 602) * 0.36f) + 0.62f);
                fArr3[i7][0] = fHash01;
                fArr3[i7][1] = fHash02;
                paint.setStrokeWidth(Math.max(1.0f, f10 * 0.022f));
                float f12 = f11 * 0.48f;
                canvas.drawLine(ICE_SOLID_C, f12, fHash01, fHash02, paint);
                paint.setStrokeWidth(Math.max(0.8f, f10 * 0.012f));
                canvas.drawLine(fHash01 * 0.6f, f12 + ((fHash02 + (f10 * 0.48f)) * 0.6f), fHash01 * 1.15f, fHash02 - (f10 * 0.1f), paint);
                i7++;
                i6 = i6;
            }
            paint.setStyle(Paint.Style.FILL);
            if (fClamp01 > 0.02f) {
                int iRound = Math.round(26.0f * fClamp01);
                int i9 = 0;
                while (i9 < iRound) {
                    float[] fArr4 = fArr3[i9 % 7];
                    int i10 = i5 + i9;
                    float fHash03 = fArr4[0] + (((hash01(i10, 611) * f6) - 1.0f) * f10 * 0.2f);
                    float fHash04 = fArr4[1] + (((hash01(i10, 612) * f6) - 1.0f) * f10 * 0.13f);
                    float fHash05 = ((hash01(i10, 613) * 0.09f) + 0.07f) * f10 * ((0.55f * fClamp01) + 0.45f);
                    paint.setColor(withAlpha(mix(iMix, hash01(i10, 614) > 0.5f ? -1 : -16777216, 0.1f), 0.88f));
                    canvas.drawCircle(fHash03, fHash04, fHash05, paint);
                    i9++;
                    f6 = 2.0f;
                }
            }
            canvas.restore();
            i4++;
            f7 = ICE_SOLID_C;
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private static void drawFrog(Canvas canvas, float f, float f2, float f3, float f4, int i, Paint paint) {
        float f5 = f3 * ((0.3f * f4) + 0.52f);
        int iMix = mix(i, -13731276, 0.55f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(iMix, 0.95f));
        float f6 = f3 * 0.52f;
        float f7 = f2 - (0.42f * f5);
        float f8 = f3 * 0.08f;
        float f9 = f2 + (0.1f * f5);
        canvas.drawOval(f - f6, f7, f - f8, f9, paint);
        canvas.drawOval(f + f8, f7, f + f6, f9, paint);
        float f10 = 0.34f * f3;
        canvas.drawOval(f - f10, f2 - f5, f + f10, f2 + (0.08f * f5), paint);
        float f11 = 0.17f * f3;
        float f12 = f - f11;
        float f13 = f2 - (0.98f * f5);
        float f14 = 0.11f * f3;
        canvas.drawCircle(f12, f13, f14, paint);
        float f15 = f11 + f;
        canvas.drawCircle(f15, f13, f14, paint);
        paint.setColor(withAlpha(-16116728, 0.9f));
        float f16 = f2 - (f5 * 1.0f);
        float f17 = 0.045f * f3;
        canvas.drawCircle(f12, f16, f17, paint);
        canvas.drawCircle(f15, f16, f17, paint);
    }

    private static float clamp01(float f) {
        return Math.max(ICE_SOLID_C, Math.min(1.0f, f));
    }

    private static float smoothstep(float f, float f2, float f3) {
        float fClamp01 = clamp01((f3 - f) / (f2 - f));
        return fClamp01 * fClamp01 * (3.0f - (fClamp01 * 2.0f));
    }

    private static int pickKind(float f, float[] fArr) {
        float f2 = ICE_SOLID_C;
        for (int i = 0; i < fArr.length; i++) {
            f2 += fArr[i];
            if (f < f2) {
                return i;
            }
        }
        return fArr.length - 1;
    }

    private static int wildColor(float f, float f2) {
        return mix(-16116186, Ui.ACCENT, f2);
    }

    private static float wildAlpha(float f) {
        return 0.95f - (f * 0.3f);
    }

    /* JADX WARN: Code duplicated, block: B:16:0x0052  */
    /* JADX WARN: Code duplicated, block: B:26:0x0080  */
    /* JADX WARN: Code duplicated, block: B:27:0x0085  */
    /* JADX WARN: Code duplicated, block: B:29:0x0088  */
    /* JADX WARN: Code duplicated, block: B:30:0x008d  */
    /* JADX WARN: Code duplicated, block: B:32:0x0090  */
    /* JADX WARN: Code duplicated, block: B:33:0x0093  */
    /* JADX WARN: Code duplicated, block: B:63:0x012b  */
    private static void drawWildlife(Canvas canvas, int i, int i2, float f, float f2, boolean z, long j, float f3, float f4) {
        int i3;
        int i4;
        double d;
        int iPickKind;
        double dHash01;
        int iPickKind2;
        double d2;
        double d3;
        double dHash02;
        float fClamp01 = Float.isNaN(f4) ? -1.0f : clamp01(f4);
        double d4 = (j / 1000.0d) + WILDLIFE_PHASE_S;
        long j2 = (long) (d4 / 75.0d);
        long j3 = j2 - 1;
        while (true) {
            i3 = 4;
            if (j3 > j2) {
                break;
            }
            if (j3 >= 0) {
                int i5 = (int) (j3 % 100000);
                float fHash01 = hash01(i5, 111);
                if (fClamp01 < ICE_SOLID_C) {
                    if (z) {
                        if (fHash01 < 0.08f) {
                        }
                    } else if (fHash01 >= 0.1f) {
                    }
                    iPickKind2 = pickKind(hash01(i5, 113), new float[]{0.4f, 0.3f, 0.18f, 0.12f});
                    if (iPickKind2 == 0) {
                        d3 = 8.5d;
                    } else if (iPickKind2 == 1) {
                        d3 = 10.5d;
                    } else {
                        if (iPickKind2 == 2) {
                            d2 = 11.5d;
                        } else {
                            d2 = 13.5d;
                        }
                        d3 = d2;
                    }
                    dHash02 = d4 - (((j3 * 75.0d) + 4.0d) + ((double) (hash01(i5, 112) * 42.0f)));
                    if (dHash02 >= 0.0d) {
                        drawBirdEvent(canvas, i, i2, f, f2, i5, iPickKind2, dHash02, d3, d4);
                    }
                } else if (fHash01 < fClamp01) {
                    iPickKind2 = pickKind(hash01(i5, 113), new float[]{0.4f, 0.3f, 0.18f, 0.12f});
                    if (iPickKind2 == 0) {
                        d3 = 8.5d;
                    } else if (iPickKind2 == 1) {
                        d3 = 10.5d;
                    } else {
                        if (iPickKind2 == 2) {
                            d2 = 11.5d;
                        } else {
                            d2 = 13.5d;
                        }
                        d3 = d2;
                    }
                    dHash02 = d4 - (((j3 * 75.0d) + 4.0d) + ((double) (hash01(i5, 112) * 42.0f)));
                    if (dHash02 >= 0.0d && dHash02 <= d3) {
                        drawBirdEvent(canvas, i, i2, f, f2, i5, iPickKind2, dHash02, d3, d4);
                    }
                }
            }
            j3++;
            j2 = j2;
        }
        int i6 = 3;
        if (!z || f2 >= 0.55f || f3 >= 0.5f) {
            i4 = 4;
        } else {
            long j4 = (long) (d4 / 55.0d);
            long j5 = j4 - 1;
            while (j5 <= j4) {
                if (j5 >= 0) {
                    int i7 = (int) (j5 % 100000);
                    if (fClamp01 >= ICE_SOLID_C) {
                        if (hash01(i7, 401) < fClamp01) {
                            float[] fArr = new float[i6];
                            // fill-array-data instruction
                            fArr[0] = 0.4f;
                            fArr[1] = 0.35f;
                            fArr[2] = 0.25f;
                            iPickKind = pickKind(hash01(i7, 402), fArr);
                            dHash01 = d4 - (((j5 * 55.0d) + 4.0d) + ((double) (hash01(i7, 403) * 34.0f)));
                            if (dHash01 >= 0.0d && dHash01 <= 8.5d) {
                                drawInsectEvent(canvas, i, i2, f, f2, i7, iPickKind, dHash01, 8.5d, d4);
                            }
                        }
                    } else if (hash01(i7, 401) >= 0.22f) {
                        float[] fArr2 = new float[i6];
                        // fill-array-data instruction
                        fArr2[0] = 0.4f;
                        fArr2[1] = 0.35f;
                        fArr2[2] = 0.25f;
                        iPickKind = pickKind(hash01(i7, 402), fArr2);
                        dHash01 = d4 - (((j5 * 55.0d) + 4.0d) + ((double) (hash01(i7, 403) * 34.0f)));
                        if (dHash01 >= 0.0d) {
                            drawInsectEvent(canvas, i, i2, f, f2, i7, iPickKind, dHash01, 8.5d, d4);
                        }
                    }
                }
                j5++;
                i3 = i3;
                j4 = j4;
                i6 = 3;
            }
            i4 = i3;
        }
        long j6 = (long) (d4 / 45.0d);
        long j7 = j6 - 1;
        while (j7 <= j6) {
            if (j7 >= 0) {
                int i8 = (int) (j7 % 100000);
                if (hash01(i8, 91) >= Math.max((0.88f * f3) + 0.12f, fClamp01 >= ICE_SOLID_C ? 1.0f - fClamp01 : 0.0f)) {
                    int iPickKind3 = pickKind(hash01(i8, 93), new float[]{0.26f, 0.2f, 0.14f, 0.14f, 0.14f, 0.08f, 0.04f});
                    if (iPickKind3 == 5) {
                        d = 15.0d;
                    } else if (iPickKind3 == i4) {
                        d = 4.8d;
                    } else if (iPickKind3 == 6) {
                        d = 3.8d;
                    } else {
                        d = iPickKind3 == 3 ? 1.9d : 1.7d;
                    }
                    double dHash03 = d4 - (((j7 * 45.0d) + 4.0d) + ((double) (hash01(i8, 92) * 26.0f)));
                    if (dHash03 >= 0.0d && dHash03 <= d) {
                        drawWaterEvent(canvas, i, i2, f, f2, i8, iPickKind3, dHash03, d, d4);
                    }
                }
            }
            j7++;
            j6 = j6;
        }
    }

    private static void drawBirdEvent(Canvas canvas, int i, int i2, float f, float f2, int i3, int i4, double d, double d2, double d3) {
        int iRound;
        float f3;
        boolean z;
        float f4;
        float fSin;
        int i5;
        float fCos;
        float f5;
        float f6;
        float f7;
        float f8;
        float f9;
        float f10 = hash01(i3, 103) < 0.5f ? 1.0f : -1.0f;
        float f11 = (float) (d / d2);
        Paint paint = new Paint(1);
        int iWildColor = wildColor(f2, 0.15f);
        float fWildAlpha = wildAlpha(f2);
        if (i4 == 3) {
            if (f10 > ICE_SOLID_C) {
                f9 = i * ((f11 * 1.1f) - 0.05f);
            } else {
                f9 = i * (1.05f - (f11 * 1.1f));
            }
            float f12 = i2;
            float fHash01 = ((hash01(i3, 105) * 0.1f) + 0.24f) * f12;
            double dHash01 = (0.55d * d3) + (((double) hash01(i3, Ed448PrivateKeyParameters.SIGNATURE_SIZE)) * 6.28d);
            float f13 = i;
            float fCos2 = f9 + (((float) Math.cos(dHash01)) * 0.1f * f13 * f10);
            float fSin2 = fHash01 + (((float) Math.sin(dHash01)) * f12 * 0.045f);
            float f14 = ((float) (-Math.sin(dHash01))) * f10;
            drawBird(canvas, fCos2, fSin2, f14 >= ICE_SOLID_C ? 1.0f : -1.0f, f13 * 0.105f, i4, (float) Math.sin(d3 * 2.0d * 3.141592653589793d * 1.6d), (smoothstep(0.72f, 0.92f, (((float) Math.sin((1.05d * d3) + (((double) hash01(i3, 115)) * 6.28d))) * 0.5f) + 0.5f) * 0.94f) + 0.06f, 0.55f * ((float) Math.toDegrees(Math.atan2(((float) Math.cos(dHash01)) * 0.45f, Math.abs(f14) + 0.25f))), iWildColor, fWildAlpha, paint);
            return;
        }
        int i6 = 2;
        if (i4 == 2) {
            float f15 = i;
            float f16 = 1.3f * f15;
            if (f10 > ICE_SOLID_C) {
                f8 = ((-i) * 0.15f) + (f16 * f11);
            } else {
                f8 = (1.15f * f15) - (f16 * f11);
            }
            float f17 = i2;
            float fHash02 = (f - (((hash01(i3, 105) * 0.05f) + 0.1f) * f17)) + (((float) Math.sin(0.9d * d3)) * f17 * 0.006f);
            float fSmoothstep = smoothstep(0.55f, 0.85f, (((float) Math.sin((0.85d * d3) + (((double) hash01(i3, 115)) * 6.28d))) * 0.5f) + 0.5f);
            double d4 = d3 * 2.0d * 3.141592653589793d * 1.05d;
            drawBird(canvas, f8, (((float) Math.cos(d4)) * f17 * 0.004f * (1.0f - fSmoothstep)) + fHash02, f10, f15 * 0.115f, i4, (float) Math.sin(d4), 1.0f - (fSmoothstep * 0.85f), ICE_SOLID_C, iWildColor, fWildAlpha, paint);
            return;
        }
        boolean z2 = i4 == 1;
        if (z2) {
            iRound = Math.round(hash01(i3, 104) * 2.0f) + 5;
        } else {
            iRound = Math.round(hash01(i3, 104) * 4.0f) + 7;
        }
        float f18 = i2;
        float fHash03 = f18 * ((z2 ? 0.18f : 0.22f) + (hash01(i3, 105) * (z2 ? 0.12f : 0.16f)));
        float f19 = i;
        float f20 = 1.3f * f19;
        if (f10 > ICE_SOLID_C) {
            f3 = ((-i) * 0.15f) + (f20 * f11);
        } else {
            f3 = (1.15f * f19) - (f20 * f11);
        }
        float f21 = f19 * (z2 ? 0.085f : 0.052f);
        int i7 = 0;
        while (i7 < iRound) {
            if (z2) {
                int i8 = (i7 + 1) / i6;
                if (i7 == 0) {
                    f7 = 0.0f;
                    z = true;
                } else {
                    z = true;
                    f7 = i7 % 2 == 1 ? -1.0f : 1.0f;
                }
                float f22 = i8;
                float f23 = f3 - (((f10 * f22) * f21) * 1.55f);
                fSin = fHash03 + (f22 * f21 * 0.72f * f7) + (((float) Math.sin((1.4d * d3) + (((double) i7) * 1.9d))) * f18 * 0.003f);
                f4 = f23;
            } else {
                z = true;
                int i9 = i3 + i7;
                double d5 = i7;
                float fHash04 = (f3 - (((i7 * f10) * f21) * 0.85f)) + ((hash01(i9, 106) - 0.5f) * f19 * 0.07f) + (((float) Math.sin((1.7d * d3) + (2.3d * d5))) * f19 * 0.008f);
                float fHash05 = fHash03 + ((hash01(i9, 116) - 0.5f) * f18 * 0.075f) + (((float) Math.sin((2.1d * d3) + (d5 * 1.7d))) * f18 * 0.005f);
                f4 = fHash04;
                fSin = fHash05;
            }
            if (f4 < (-f21) * 2.4f) {
                f3 = f3;
                i7 = i7;
                i5 = 2;
            } else if (f4 > (2.4f * f21) + f19) {
                f3 = f3;
                i7 = i7;
                i5 = 2;
            } else {
                if (z2) {
                    double d6 = (d3 * 2.0d * 3.141592653589793d * 2.3d) + (((double) i7) * 0.55d);
                    float fSin3 = (float) Math.sin(d6);
                    fCos = ((float) Math.cos(d6)) * f18 * 0.0035f;
                    f5 = fSin3;
                    f6 = 1.0f;
                } else {
                    double d7 = i7;
                    double dHash02 = (d3 * 2.0d * 3.141592653589793d * 5.6d) + (1.35d * d7) + (((double) hash01(i3 + i7, 107)) * 3.0d);
                    float fSin4 = (float) Math.sin(dHash02);
                    float fSmoothstep2 = (smoothstep(0.25f, 0.65f, (((float) Math.sin((1.9d * d3) + (d7 * 1.31d))) * 0.5f) + 0.5f) * 0.88f) + 0.12f;
                    fCos = (((float) Math.cos(dHash02)) * f18 * 0.0028f * fSmoothstep2) + ((1.0f - fSmoothstep2) * f18 * 0.004f);
                    f5 = fSin4;
                    f6 = fSmoothstep2;
                }
                i5 = 2;
                drawBird(canvas, f4, fCos + fSin, f10, f21, i4, f5, f6, ICE_SOLID_C, iWildColor, fWildAlpha, paint);
            }
            i7++;
            iRound = iRound;
            f19 = f19;
            i6 = i5;
            f21 = f21;
            paint = paint;
            f3 = f3;
        }
    }

    private static void drawBird(Canvas canvas, float f, float f2, float f3, float f4, int i, float f5, float f6, float f7, int i2, float f8, Paint paint) {
        float f9;
        float f10;
        float f11;
        if (i == 3) {
            f9 = 1.3f;
        } else if (i == 2) {
            f9 = 1.18f;
        } else {
            f9 = i == 1 ? 0.98f : 0.92f;
        }
        float f12 = f4 * f9;
        float fSin = ((((((((((float) Math.sin(Math.asin(Math.max(-1.0f, Math.min(1.0f, f5))) * 2.0d)) * 0.32f) + f5) * 0.5f) + 0.5f) * 92.0f) - 16.0f) + 11.0f) * f6) - 11.0f;
        canvas.save();
        canvas.translate(f, f2);
        canvas.rotate(f7);
        canvas.scale(f3, 1.0f);
        canvas.rotate((-f5) * 5.0f * f6);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(mix(i2, -16777216, 0.35f), f8 * 0.72f));
        canvas.save();
        float f13 = -f4;
        float f14 = f13 * 0.02f;
        float f15 = 0.03f * f13;
        canvas.translate(f14, f15);
        canvas.rotate((0.86f * fSin) - 7.0f);
        canvas.scale(0.8f, 0.8f);
        canvas.drawPath(wingPath(f4, f12, i), paint);
        canvas.restore();
        paint.setColor(withAlpha(i2, f8));
        Path path = new Path();
        if (i == 2) {
            f10 = 0.34f;
        } else {
            f10 = i == 3 ? 0.42f : 0.36f;
        }
        float f16 = f10 * f4;
        float f17 = f4 * (i == 3 ? 0.2f : 0.13f);
        float f18 = f13 * 0.3f;
        path.moveTo(f18, f15);
        float f19 = f18 - f16;
        path.lineTo(f19, -f17);
        path.quadTo(f18 - (f16 * 1.08f), ICE_SOLID_C, f19, f17);
        float f20 = f4 * 0.05f;
        path.lineTo(f18, f20);
        path.close();
        canvas.drawPath(path, paint);
        float f21 = 0.17f;
        if (i == 2) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(Math.max(1.4f, 0.035f * f4));
            paint.setColor(withAlpha(i2, f8));
            float f22 = f13 * 0.28f;
            f11 = f13;
            canvas.drawLine(f22, f20, f13 * 0.95f, f4 * 0.1f, paint);
            canvas.drawLine(f22, f4 * 0.09f, f11 * 0.9f, f4 * 0.17f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setStrokeCap(Paint.Cap.BUTT);
        } else {
            f11 = f13;
        }
        if (i != 1) {
            f21 = i == 3 ? 0.15f : 0.14f;
        }
        float f23 = f4 * f21;
        Path path2 = new Path();
        float f24 = f4 * 0.34f;
        path2.moveTo(f24, ICE_SOLID_C);
        float f25 = -f23;
        float f26 = 0.12f * f11;
        path2.quadTo(0.18f * f4, f25, f26, f25 * 0.82f);
        float f27 = f11 * 0.34f;
        path2.quadTo(f27, f25 * 0.45f, f11 * 0.38f, ICE_SOLID_C);
        float f28 = f4 * 0.02f;
        path2.quadTo(f18, f23 * 0.72f, f28, 0.88f * f23);
        float f29 = 0.26f * f4;
        path2.quadTo(f29, f23 * 0.62f, f24, ICE_SOLID_C);
        path2.close();
        paint.setColor(withAlpha(i2, f8));
        canvas.drawPath(path2, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        if (i == 1) {
            paint.setStrokeWidth(0.11f * f4);
            paint.setColor(withAlpha(i2, f8));
            Path path3 = new Path();
            path3.moveTo(f29, f25 * 0.25f);
            float f30 = f11 * 0.1f;
            float f31 = 0.07f * f11;
            path3.quadTo(0.48f * f4, f30, 0.66f * f4, f31);
            canvas.drawPath(path3, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(0.7f * f4, f31, 0.085f * f4, paint);
            Path path4 = new Path();
            path4.moveTo(0.76f * f4, f30);
            path4.lineTo(f4 * 0.95f, f11 * 0.045f);
            path4.lineTo(0.75f * f4, f14);
            path4.close();
            canvas.drawPath(path4, paint);
        } else if (i == 2) {
            paint.setStrokeWidth(f4 * 0.1f);
            paint.setColor(withAlpha(i2, f8));
            Path path5 = new Path();
            path5.moveTo(0.24f * f4, f25 * 0.2f);
            path5.cubicTo(f4 * 0.44f, f4 * 0.16f, f4 * 0.3f, f18, f4 * 0.52f, f18);
            canvas.drawPath(path5, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(0.56f * f4, f18, 0.08f * f4, paint);
            Path path6 = new Path();
            path6.moveTo(0.62f * f4, f27);
            path6.lineTo(1.02f * f4, f11 * 0.27f);
            path6.lineTo(0.61f * f4, f11 * 0.25f);
            path6.close();
            canvas.drawPath(path6, paint);
        } else {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(i2, f8));
            canvas.drawCircle(f4 * 0.38f, f11 * 0.07f, (i == 3 ? 0.1f : 0.11f) * f4, paint);
            Path path7 = new Path();
            if (i == 3) {
                path7.moveTo(0.46f * f4, f26);
                path7.quadTo(0.6f * f4, f11 * 0.1f, 0.57f * f4, f28);
                path7.quadTo(0.5f * f4, f14, 0.45f * f4, f14);
            } else {
                path7.moveTo(0.47f * f4, f11 * 0.11f);
                path7.lineTo(0.62f * f4, f11 * 0.05f);
                path7.lineTo(0.46f * f4, f11 * 0.01f);
            }
            path7.close();
            canvas.drawPath(path7, paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(i2, f8));
        canvas.save();
        canvas.translate(0.04f * f4, f14);
        canvas.rotate(fSin);
        canvas.drawPath(wingPath(f4, f12, i), paint);
        canvas.restore();
        canvas.restore();
    }

    private static Path wingPath(float f, float f2, int i) {
        float f3;
        if (i == 3) {
            f3 = 0.34f;
        } else if (i == 2) {
            f3 = 0.24f;
        } else {
            f3 = i == 1 ? 0.27f : 0.22f;
        }
        Path path = new Path();
        path.moveTo(0.14f * f, 0.02f * f);
        float f4 = -f2;
        float f5 = -f;
        path.quadTo(f * 0.06f, 0.55f * f4, f5 * 0.26f, f4);
        if (i == 3) {
            path.lineTo(f5 * 0.2f, 0.88f * f4);
            path.lineTo(0.36f * f5, 0.92f * f4);
            path.lineTo(0.27f * f5, 0.78f * f4);
            path.lineTo(0.42f * f5, 0.8f * f4);
            path.lineTo(0.31f * f5, 0.66f * f4);
        }
        float f6 = 0.6f * f3;
        path.quadTo((0.26f + f3) * f5, 0.62f * f4, (0.34f + f6) * f5, 0.46f * f4);
        path.quadTo((f3 + 0.18f) * f5, 0.32f * f4, (f6 + 0.3f) * f5, 0.18f * f4);
        path.quadTo(((f3 * 0.7f) + 0.12f) * f5, f4 * 0.06f, f5 * 0.2f, f * 0.07f);
        path.close();
        return path;
    }

    private static void drawInsectEvent(Canvas canvas, int i, int i2, float f, float f2, int i3, int i4, double d, double d2, double d3) {
        Paint paint = new Paint(1);
        float fWildAlpha = wildAlpha(f2);
        if (i4 == 0) {
            drawDragonfly(canvas, i, i2, f, i3, d, d2, d3, fWildAlpha, paint);
            return;
        }
        if (i4 == 1) {
            drawButterfly(canvas, i, i2, f, i3, d, d2, d3, fWildAlpha, paint, ICE_SOLID_C);
            if (hash01(i3, 410) < 0.45f) {
                drawButterfly(canvas, i, i2, f, i3 + 7000, d - 0.8d, d2, d3, fWildAlpha, paint, 0.1f);
                return;
            }
            return;
        }
        drawBee(canvas, i, i2, i3, d, d2, d3, fWildAlpha, paint);
    }

    private static void drawDragonfly(Canvas canvas, int i, int i2, float f, int i3, double d, double d2, double d3, float f2, Paint paint) {
        Paint paint2 = paint;
        double d4 = d2 / ((double) 5);
        int iMin = Math.min(4, (int) (d / d4));
        float f3 = (float) ((d - (((double) iMin) * d4)) / d4);
        float[] fArrDragonflyPoint = dragonflyPoint(i, i2, f, i3, iMin);
        int i4 = 1;
        float[] fArrDragonflyPoint2 = dragonflyPoint(i, i2, f, i3, iMin + 1);
        float fSmoothstep = smoothstep(ICE_SOLID_C, 0.38f, f3);
        int i5 = 0;
        float f4 = fArrDragonflyPoint[0] + ((fArrDragonflyPoint2[0] - fArrDragonflyPoint[0]) * fSmoothstep);
        float fSin = fArrDragonflyPoint[1] + ((fArrDragonflyPoint2[1] - fArrDragonflyPoint[1]) * fSmoothstep) + (((float) Math.sin(7.0d * d3)) * i2 * 0.0022f);
        float f5 = i;
        float fSin2 = f4 + (((float) Math.sin((5.3d * d3) + 1.0d)) * f5 * 0.002f);
        float f6 = fArrDragonflyPoint2[0] - fArrDragonflyPoint[0];
        float f7 = fArrDragonflyPoint2[1] - fArrDragonflyPoint[1];
        float fSin3 = f3 < 0.38f ? (float) Math.sin(((double) (f3 / 0.38f)) * 3.141592653589793d) : ICE_SOLID_C;
        float f8 = f6 >= ICE_SOLID_C ? 1.0f : -1.0f;
        float degrees = ((float) Math.toDegrees(Math.atan2(f7 * fSin3, Math.abs(f6) + (f5 * 0.02f)))) * 0.7f;
        float f9 = f5 * 0.075f;
        int iMix = mix(-15848909, Ui.ACCENT, 0.45f);
        canvas.save();
        canvas.translate(fSin2, fSin);
        canvas.scale(f8, 1.0f);
        canvas.rotate(degrees);
        float fSin4 = (((float) Math.sin(55.0d * d3)) * 0.45f) + 0.55f;
        paint2.setStyle(Paint.Style.FILL);
        int i6 = -1;
        while (i6 <= i4) {
            int i7 = i5;
            while (i7 < 2) {
                float f10 = i7 == 0 ? 0.02f : -0.1f;
                float f11 = (i7 == 0 ? 0.3f : 0.48f) * i6;
                paint2.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.3f), f2 * ((0.22f * fSin4) + 0.3f)));
                canvas.save();
                float f12 = -f9;
                canvas.translate(f10 * f9, 0.04f * f12);
                canvas.rotate(((float) Math.toDegrees(Math.atan2(f11, 0.550000011920929d))) + (i7 == 0 ? -8.0f : 10.0f));
                canvas.drawOval(f12 * 0.08f, f12 * 0.62f, 0.08f * f9, 0.05f * f9, paint);
                canvas.restore();
                i7++;
                paint2 = paint;
            }
            i6 += 2;
            paint2 = paint;
            i4 = 1;
            i5 = 0;
        }
        paint.setColor(withAlpha(iMix, f2));
        Path path = new Path();
        float f13 = 0.1f * f9;
        float f14 = -f9;
        float f15 = f14 * 0.055f;
        path.moveTo(f13, f15);
        float f16 = f14 * 0.3f;
        float f17 = f14 * 0.045f;
        path.quadTo(f16, f17, 0.62f * f14, ICE_SOLID_C);
        float f18 = 0.045f * f9;
        float f19 = 0.055f * f9;
        path.quadTo(f16, f18, f13, f19);
        path.close();
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.0f, 0.016f * f9));
        paint.setColor(withAlpha(-2299146, 0.35f * f2));
        for (int i8 = 1; i8 <= 4; i8++) {
            float f20 = (0.02f - (i8 * 0.13f)) * f9;
            canvas.drawLine(f20, f17, f20, f18, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(iMix, f2));
        canvas.drawOval(0.02f * f9, f14 * 0.11f, 0.3f * f9, 0.11f * f9, paint);
        float f21 = 0.33f * f9;
        float f22 = f9 * 0.085f;
        canvas.drawCircle(f21, f15, f22, paint);
        canvas.drawCircle(f21, f19, f22, paint);
        canvas.restore();
    }

    private static float[] dragonflyPoint(int i, int i2, float f, int i3, int i4) {
        int i5 = i3 + (i4 * 13);
        return new float[]{i * ((hash01(i5, 411) * 0.8f) + 0.1f), f - (i2 * ((hash01(i5, 412) * 0.13f) + 0.02f))};
    }

    private static void drawButterfly(Canvas canvas, int i, int i2, float f, int i3, double d, double d2, double d3, float f2, Paint paint, float f3) {
        if (d < 0.0d) {
            return;
        }
        float f4 = (float) (d / d2);
        float f5 = hash01(i3, UnixStat.DEFAULT_FILE_PERM) < 0.5f ? 1.0f : -1.0f;
        float f6 = i;
        double d4 = 1.35d * d3;
        float fSin = ((f3 + 0.5f) * f6) + ((f4 - 0.5f) * f5 * f6 * 0.55f) + (((float) Math.sin((((double) hash01(i3, 421)) * 6.28d) + d4)) * f6 * 0.075f);
        float f7 = i2;
        float fSin2 = f + (0.055f * f7) + (((float) Math.sin((1.9d * d3) + (((double) hash01(i3, 422)) * 6.28d))) * f7 * 0.045f) + (((float) Math.sin(4.7d * d3)) * f7 * 0.006f);
        float f8 = 0.92f;
        float fSmoothstep = smoothstep(ICE_SOLID_C, 0.08f, f4) * (1.0f - smoothstep(0.92f, 1.0f, f4));
        if (fSmoothstep <= 0.02f) {
            return;
        }
        float f9 = f6 * 0.04f;
        float fAbs = (Math.abs((float) Math.sin((2.0d * d3 * 3.141592653589793d * 3.4d) + (((double) hash01(i3, 423)) * 6.28d))) * 0.82f) + 0.18f;
        int iMix = mix(Ui.ACCENT, hash01(i3, 424) < 0.5f ? -870192 : -19620, 0.45f);
        canvas.save();
        canvas.translate(fSin, fSin2);
        canvas.rotate(((float) Math.sin((((double) hash01(i3, 421)) * 6.28d) + d4)) * 16.0f * f5);
        int i4 = -1;
        while (i4 <= 1) {
            canvas.save();
            canvas.scale(i4 * fAbs, 1.0f);
            paint.setStyle(Paint.Style.FILL);
            float f10 = f2 * fSmoothstep;
            paint.setColor(withAlpha(iMix, f10 * f8));
            float f11 = -f9;
            canvas.drawOval(f9 * 0.05f, 0.95f * f11, 1.05f * f9, 0.05f * f11, paint);
            canvas.drawOval(f9 * 0.02f, f11 * 0.1f, f9 * 0.82f, 0.72f * f9, paint);
            paint.setColor(withAlpha(-1, f10 * 0.55f));
            canvas.drawCircle(0.78f * f9, f11 * 0.62f, 0.13f * f9, paint);
            canvas.drawCircle(f9 * 0.55f, 0.38f * f9, f9 * 0.1f, paint);
            canvas.restore();
            i4 += 2;
            f8 = 0.92f;
        }
        paint.setColor(withAlpha(-15462388, f2 * fSmoothstep));
        float f12 = -f9;
        canvas.drawOval(f12 * 0.09f, f12 * 0.55f, 0.09f * f9, 0.55f * f9, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.0f, f9 * 0.045f));
        float f13 = f12 * 0.5f;
        float f14 = f12 * 0.3f;
        float f15 = f12 * 0.95f;
        canvas.drawLine(ICE_SOLID_C, f13, f14, f15, paint);
        canvas.drawLine(ICE_SOLID_C, f13, 0.3f * f9, f15, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        canvas.restore();
    }

    private static void drawBee(Canvas canvas, int i, int i2, int i3, double d, double d2, double d3, float f, Paint paint) {
        float f2 = (float) (d / d2);
        float fSmoothstep = smoothstep(ICE_SOLID_C, 0.08f, f2) * (1.0f - smoothstep(0.92f, 1.0f, f2));
        if (fSmoothstep <= 0.02f) {
            return;
        }
        float f3 = i;
        float fHash01 = ((hash01(i3, 430) * 0.6f) + 0.2f) * f3;
        float f4 = i2;
        float fHash02 = ((hash01(i3, 431) * 0.05f) + 0.88f) * f4;
        double dHash01 = (2.6d * d3) + (((double) hash01(i3, 432)) * 6.28d);
        float fSin = fHash01 + (((float) Math.sin(dHash01)) * f3 * 0.085f);
        float fSin2 = fHash02 + (((float) Math.sin(2.0d * dHash01)) * f4 * 0.022f) + (((float) Math.sin(23.0d * d3)) * f4 * 0.0016f);
        float fCos = (float) Math.cos(dHash01);
        float f5 = fCos >= ICE_SOLID_C ? 1.0f : -1.0f;
        float f6 = f3 * 0.03f;
        canvas.save();
        canvas.translate(fSin, fSin2);
        canvas.scale(f5, 1.0f);
        canvas.rotate(fCos * (-14.0f));
        float fSin3 = (((float) Math.sin(70.0d * d3)) * 0.5f) + 0.5f;
        paint.setStyle(Paint.Style.FILL);
        float f7 = fSmoothstep * f;
        paint.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.25f), ((fSin3 * 0.2f) + 0.28f) * f7));
        canvas.save();
        canvas.rotate(-24.0f);
        float f8 = -f6;
        float f9 = f8 * 0.95f;
        float f10 = f8 * 0.3f;
        canvas.drawOval(0.75f * f8, f9, 0.45f * f6, f10, paint);
        canvas.restore();
        paint.setColor(withAlpha(mix(-1529828, Ui.ACCENT, 0.18f), f7));
        float f11 = f8 * 0.52f;
        float f12 = 0.95f * f6;
        float f13 = 0.52f * f6;
        canvas.drawOval(f9, f11, f12, f13, paint);
        paint.setColor(withAlpha(-15068666, f7));
        canvas.save();
        Path path = new Path();
        path.addOval(f9, f11, f12, f13, Path.Direction.CW);
        canvas.clipPath(path);
        float f14 = f8 * 0.55f;
        float f15 = 0.55f * f6;
        canvas.drawRect(0.62f * f8, f14, f10, f15, paint);
        canvas.drawRect(f8 * 0.02f, f14, f6 * 0.3f, f15, paint);
        canvas.restore();
        paint.setColor(withAlpha(-15068666, f7));
        canvas.drawCircle(0.98f * f6, ICE_SOLID_C, 0.34f * f6, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.0f, 0.07f * f6));
        for (int i4 = 0; i4 < 3; i4++) {
            float f16 = ((i4 * 0.35f) - 0.25f) * f6;
            canvas.drawLine(f16, 0.42f * f6, f16 - (0.16f * f6), 0.85f * f6, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        canvas.restore();
    }

    private static void drawWaterEvent(Canvas canvas, int i, int i2, float f, float f2, int i3, int i4, double d, double d2, double d3) {
        Paint paint = new Paint(1);
        if (i4 == 5) {
            drawAlligator(canvas, i, i2, f, f2, i3, d, d2, d3, paint);
            return;
        }
        if (i4 == 6) {
            drawWhale(canvas, i, i2, f, f2, i3, d, paint);
            return;
        }
        if (i4 == 4) {
            drawSeal(canvas, i, i2, f, f2, i3, d, paint);
            return;
        }
        drawFishLeap(canvas, i, i2, f, f2, i3, i4, d, ICE_SOLID_C, 1.0f, paint);
        if (hash01(i3, 95) < 0.3f) {
            drawFishLeap(canvas, i, i2, f, f2, i3 + 500000, i4, d - 0.22d, 0.07f, 0.75f, paint);
        }
    }

    private static void drawFishLeap(Canvas canvas, int i, int i2, float f, float f2, int i3, int i4, double d, float f3, float f4, Paint paint) {
        double d2;
        float f5;
        float f6;
        float f7;
        float fSin;
        float f8;
        float f9;
        float f10;
        int i5;
        float f11;
        float f12;
        float f13;
        float f14;
        if (d < 0.0d) {
            return;
        }
        if (i4 == 2) {
            d2 = 0.95d;
        } else if (i4 == 1) {
            d2 = 1.0d;
        } else {
            d2 = i4 == 3 ? 1.25d : 1.1d;
        }
        float f15 = hash01(i3, 96) < 0.5f ? 1.0f : -1.0f;
        float f16 = i;
        float fHash01 = f16 * ((hash01(i3, 97) * 0.56f) + 0.16f + (f3 * f15));
        if (i4 == 3) {
            f5 = 0.15f;
        } else if (i4 == 0) {
            f5 = 0.12f;
        } else {
            f5 = i4 == 1 ? 0.085f : 0.07f;
        }
        float fHash02 = (f5 + (hash01(i3, 98) * 0.04f)) * f16 * f15;
        float f17 = fHash01 + fHash02;
        float f18 = i2;
        float f19 = f18 - f;
        float fHash03 = f + (((hash01(i3, 440) * 0.3f) + 0.1f) * f19);
        if (i4 == 2) {
            f6 = 0.038f;
        } else if (i4 == 1) {
            f6 = 0.062f;
        } else {
            f6 = i4 == 3 ? 0.085f : 0.075f;
        }
        float fHash04 = f18 * (f6 + (hash01(i3, 99) * 0.028f));
        if (i4 == 3) {
            f7 = 0.098f;
        } else if (i4 == 2) {
            f7 = 0.082f;
        } else {
            f7 = i4 == 1 ? 0.072f : 0.076f;
        }
        float f20 = f16 * f7 * f4;
        int iWildColor = wildColor(f2, 0.35f);
        float fWildAlpha = wildAlpha(f2);
        float f21 = f15;
        drawSplash(canvas, fHash01, fHash03, f19, d, paint, f4);
        drawSplash(canvas, f17, fHash03, f19, d - d2, paint, f4);
        if (d > d2) {
            return;
        }
        float f22 = (float) (d / d2);
        float f23 = fHash01 + (fHash02 * f22);
        float f24 = fHash03 - (((4.0f * fHash04) * f22) * (1.0f - f22));
        float degrees = (float) Math.toDegrees(Math.atan2(fHash04 * (-4.0f) * (1.0f - (2.0f * f22)), fHash02));
        if (f21 < ICE_SOLID_C) {
            degrees += 180.0f;
        }
        if (i4 != 2) {
            fSin = 0.0f;
        } else {
            fSin = ((float) Math.sin(((double) f22) * 3.141592653589793d)) * 24.0f;
        }
        float fSin2 = ((float) Math.sin(21.0d * d)) * 13.0f;
        canvas.save();
        canvas.translate(f23, f24);
        canvas.rotate(degrees + fSin);
        canvas.scale(f21, 1.0f);
        if (i4 == 1) {
            f8 = 0.3f;
        } else if (i4 == 2) {
            f8 = 0.24f;
        } else {
            f8 = i4 == 3 ? 0.2f : 0.23f;
        }
        float f25 = f20 * f8;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(iWildColor, fWildAlpha));
        canvas.save();
        float f26 = -f20;
        float f27 = 0.4f * f26;
        canvas.translate(f27, ICE_SOLID_C);
        canvas.rotate(fSin2);
        Path path = new Path();
        if (i4 == 3) {
            path.moveTo(ICE_SOLID_C, ICE_SOLID_C);
            float f28 = f26 * 0.16f;
            float f29 = -f25;
            float f30 = f26 * 0.24f;
            path.quadTo(f28, f29 * 0.95f, f30, f29 * 1.05f);
            float f31 = 0.13f * f26;
            f9 = f27;
            path.quadTo(f31, f29 * 0.25f, f26 * 0.15f, ICE_SOLID_C);
            path.quadTo(f31, f25 * 0.25f, f30, 1.05f * f25);
            path.quadTo(f28, f25 * 0.95f, ICE_SOLID_C, ICE_SOLID_C);
        } else {
            f9 = f27;
            if (i4 != 2) {
                float f32 = -f25;
                path.moveTo(ICE_SOLID_C, f32 * 0.25f);
                float f33 = f26 * 0.2f;
                path.lineTo(f33, f32 * 1.0f);
                path.lineTo(0.13f * f26, ICE_SOLID_C);
                path.lineTo(f33, f25 * 1.0f);
                path.lineTo(ICE_SOLID_C, f25 * 0.25f);
            } else {
                float f34 = -f25;
                path.moveTo(ICE_SOLID_C, f34 * 0.3f);
                float f35 = f26 * 0.2f;
                path.quadTo(f35, f34 * 0.85f, f26 * 0.22f, ICE_SOLID_C);
                path.quadTo(f35, f25 * 0.85f, ICE_SOLID_C, f25 * 0.3f);
            }
        }
        path.close();
        canvas.drawPath(path, paint);
        canvas.restore();
        Path path2 = new Path();
        if (i4 == 3) {
            float f36 = 0.46f * f20;
            float f37 = f25 * 0.1f;
            path2.moveTo(f36, f37);
            float f38 = -f25;
            path2.quadTo(f20 * 0.34f, f38 * 0.55f, f20 * 0.1f, f38);
            float f39 = 0.44f * f26;
            path2.quadTo(f26 * 0.22f, f38 * 0.95f, f39, f38 * 0.22f);
            path2.lineTo(f39, f25 * 0.22f);
            path2.quadTo(f26 * 0.1f, f25 * 0.85f, f20 * 0.2f, 0.72f * f25);
            path2.quadTo(f20 * 0.38f, 0.45f * f25, f36, f37);
            f10 = 0.55f;
        } else if (i4 == 2) {
            float f40 = f20 * 0.5f;
            float f41 = -f25;
            float f42 = f41 * 0.55f;
            path2.moveTo(f40, f42);
            path2.quadTo(f20 * 0.3f, f41 * 1.0f, f26 * 0.05f, f41);
            float f43 = 0.46f * f26;
            path2.quadTo(f26 * 0.34f, 0.8f * f41, f43, f41 * 0.2f);
            path2.lineTo(f43, f25 * 0.2f);
            path2.quadTo(f26 * 0.2f, f25 * 0.85f, f20 * 0.18f, f25 * 0.95f);
            path2.quadTo(0.44f * f20, 0.8f * f25, f40, f25 * 0.55f);
            path2.quadTo(0.56f * f20, ICE_SOLID_C, f40, f42);
            f10 = 0.55f;
        } else {
            float f44 = 0.52f * f20;
            path2.moveTo(f44, ICE_SOLID_C);
            float f45 = -f25;
            path2.quadTo(f20 * 0.3f, f45 * 0.95f, f26 * 0.05f, f45);
            float f46 = 0.46f * f26;
            path2.quadTo(0.32f * f26, f45 * 0.85f, f46, f45 * 0.18f);
            path2.lineTo(f46, f25 * 0.18f);
            path2.quadTo(f26 * 0.2f, f25 * 0.85f, f20 * 0.12f, 0.82f * f25);
            f10 = 0.55f;
            path2.quadTo(f20 * 0.38f, f25 * 0.55f, f44, ICE_SOLID_C);
        }
        path2.close();
        canvas.drawPath(path2, paint);
        float f47 = fWildAlpha * f10;
        paint.setColor(withAlpha(mix(iWildColor, -1, 0.45f), f47));
        Path path3 = new Path();
        path3.moveTo(0.44f * f20, 0.18f * f25);
        float f48 = f20 * 0.05f;
        float f49 = f25 * 0.95f;
        float f50 = f26 * 0.38f;
        float f51 = 0.28f * f25;
        path3.quadTo(f48, f49, f50, f51);
        float f52 = f26 * 0.05f;
        float f53 = 0.45f * f25;
        float f54 = f20 * 0.3f;
        path3.quadTo(f52, f53, f54, f25 * 0.3f);
        path3.close();
        canvas.drawPath(path3, paint);
        paint.setColor(withAlpha(iWildColor, fWildAlpha));
        Path path4 = new Path();
        if (i4 == 3) {
            float f55 = -f25;
            f11 = f54;
            path4.moveTo(0.02f * f26, f55 * 0.92f);
            f12 = f52;
            i5 = iWildColor;
            path4.quadTo(f26 * 0.1f, 1.8f * f55, f26 * 0.26f, f55 * 1.6f);
            path4.quadTo(f26 * 0.2f, 1.05f * f55, 0.17f * f26, f55 * 0.88f);
        } else {
            i5 = iWildColor;
            f11 = f54;
            f12 = f52;
            if (i4 == 1) {
                float f56 = -f25;
                path4.moveTo(f20 * 0.16f, 0.92f * f56);
                for (int i6 = 0; i6 < 4; i6++) {
                    float f57 = i6;
                    float f58 = (0.12f - (0.09f * f57)) * f20;
                    path4.lineTo(f58, (1.45f - (f57 * 0.1f)) * f56);
                    path4.lineTo(f58 - (0.045f * f20), 1.02f * f56);
                }
                path4.lineTo(0.24f * f26, f56 * 0.88f);
            } else if (i4 == 0) {
                float f59 = -f25;
                path4.moveTo(f48, f59 * 0.95f);
                path4.quadTo(0.06f * f26, 1.45f * f59, f26 * 0.2f, 1.15f * f59);
                path4.quadTo(0.14f * f26, 0.92f * f59, f26 * 0.1f, f59 * 0.88f);
            }
        }
        path4.close();
        if (i4 != 2) {
            canvas.drawPath(path4, paint);
        }
        Path path5 = new Path();
        float f60 = f20 * 0.22f;
        path5.moveTo(f60, f53);
        float f61 = 1.15f * f25;
        path5.quadTo(0.08f * f20, 1.25f * f25, f26 * 0.04f, f61);
        float f62 = f20 * 0.02f;
        float f63 = f25 * 0.55f;
        path5.quadTo(f62, f63, f20 * 0.1f, 0.4f * f25);
        path5.close();
        canvas.drawPath(path5, paint);
        if (i4 == 0) {
            float f64 = fWildAlpha * 0.5f;
            paint.setColor(withAlpha(mix(-1536864, Ui.ACCENT, 0.3f), f64));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.2f, f25 * 0.22f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            f13 = 0.38f;
            float f65 = f25 * 0.05f;
            canvas.drawLine(f20 * 0.38f, f65, f50, f65, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(-1, f64));
            for (int i7 = 0; i7 < 9; i7++) {
                canvas.drawCircle(f20 * (0.34f - (i7 * 0.085f)), (hash01(i3 + i7, 450) - 0.5f) * f25 * 1.1f, Math.max(1.0f, 0.016f * f20), paint);
            }
            f14 = 0.34f;
        } else {
            f13 = 0.38f;
            if (i4 == 1) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(Math.max(1.2f, 0.2f * f25));
                paint.setColor(withAlpha(-16447217, f47));
                canvas.drawLine(f20 * 0.4f, ICE_SOLID_C, f9, ICE_SOLID_C, paint);
                paint.setStrokeWidth(Math.max(1.0f, f25 * 0.1f));
                canvas.drawLine(f20 * 0.5f, f51, f60, f63, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setStrokeCap(Paint.Cap.BUTT);
                f14 = 0.34f;
            } else if (i4 != 2) {
                f14 = 0.34f;
            } else {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(Math.max(1.1f, 0.014f * f20));
                paint.setColor(withAlpha(i5, fWildAlpha));
                Path path6 = new Path();
                float f66 = 0.48f * f20;
                path6.moveTo(f66, 0.25f * f25);
                path6.quadTo(f11, f61, f12, 1.3f * f25);
                canvas.drawPath(path6, paint);
                Path path7 = new Path();
                path7.moveTo(f66, (-f25) * 0.05f);
                f14 = 0.34f;
                path7.quadTo(f20 * 0.34f, 0.75f * f25, f62, f49);
                canvas.drawPath(path7, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setStrokeCap(Paint.Cap.BUTT);
            }
        }
        paint.setColor(withAlpha(-16447217, fWildAlpha));
        canvas.drawCircle(f20 * (i4 == 3 ? f14 : f13), (-f25) * 0.28f, Math.max(1.1f, 0.022f * f20), paint);
        canvas.restore();
    }

    private static void drawSeal(Canvas canvas, int i, int i2, float f, float f2, int i3, double d, Paint paint) {
        float f3;
        int i4;
        float f4;
        float f5;
        float f6;
        float f7 = 0.5f;
        float f8 = 1.0f;
        float f9 = hash01(i3, 460) < 0.5f ? 1.0f : -1.0f;
        float f10 = i2;
        float f11 = f10 - f;
        float fHash01 = f + (((hash01(i3, 461) * 0.28f) + 0.16f) * f11);
        float f12 = i;
        float fHash02 = f12 * ((hash01(i3, 462) * 0.36f) + 0.22f);
        float f13 = f12 * 0.085f;
        float f14 = f13 * f9;
        int iWildColor = wildColor(f2, 0.3f);
        float f15 = f9;
        float fWildAlpha = wildAlpha(f2);
        int i5 = iWildColor;
        float f16 = f13;
        drawSealHead(canvas, fHash02, fHash01, f13, f15, d, iWildColor, fWildAlpha, paint, f11);
        drawSealHead(canvas, fHash02 + (3.4f * f14), fHash01, f16, f15, d - 3.7d, iWildColor, fWildAlpha, paint, f11);
        int i6 = 0;
        while (i6 < 3) {
            double d2 = d - ((((double) i6) * 0.78d) + 1.25d);
            float f17 = fHash02 + (((i6 * 1.05f) + 0.4f) * f14);
            float f18 = f17 + (f14 * 0.95f);
            drawSplash(canvas, f17, fHash01, f11, d2, paint, 0.9f);
            drawSplash(canvas, f18, fHash01, f11, d2 - 0.62d, paint, 0.9f);
            if (d2 < 0.0d) {
                f3 = fWildAlpha;
                i4 = i5;
                f4 = f16;
                f5 = f7;
                f6 = f8;
            } else if (d2 > 0.62d) {
                f3 = fWildAlpha;
                i4 = i5;
                f4 = f16;
                f5 = f7;
                f6 = f8;
            } else {
                float f19 = (float) (d2 / 0.62d);
                float f20 = f18 - f17;
                float f21 = f17 + (f20 * f19);
                float f22 = f10 * 0.042f;
                float f23 = fHash01 - (((4.0f * f22) * f19) * (f8 - f19));
                float degrees = (float) Math.toDegrees(Math.atan2(f22 * (-4.0f) * (f8 - (f19 * 2.0f)), f20));
                if (f9 < ICE_SOLID_C) {
                    degrees += 180.0f;
                }
                canvas.save();
                canvas.translate(f21, f23);
                canvas.rotate(degrees);
                canvas.scale(f9, f8);
                f4 = f16;
                float f24 = f4 * 0.21f;
                paint.setStyle(Paint.Style.FILL);
                f3 = fWildAlpha;
                i4 = i5;
                paint.setColor(withAlpha(i4, f3));
                Path path = new Path();
                float f25 = f4 * f7;
                path.moveTo(f25, ICE_SOLID_C);
                float f26 = -f24;
                path.quadTo(f4 * 0.36f, f26 * 0.95f, ICE_SOLID_C, f26);
                float f27 = -f4;
                float f28 = f27 * 0.46f;
                path.quadTo(0.34f * f27, f26 * 0.8f, f28, f26 * 0.25f);
                float f29 = 0.62f * f27;
                path.lineTo(f29, f26 * 0.75f);
                path.lineTo(0.56f * f27, ICE_SOLID_C);
                path.lineTo(f29, 0.75f * f24);
                path.lineTo(f28, f24 * 0.25f);
                path.quadTo(f27 * 0.1f, 0.9f * f24, 0.26f * f4, f24 * 0.78f);
                float f30 = f24 * 0.5f;
                path.quadTo(0.44f * f4, f30, f25, ICE_SOLID_C);
                path.close();
                canvas.drawPath(path, paint);
                Path path2 = new Path();
                path2.moveTo(f4 * 0.2f, f30);
                path2.quadTo(0.05f * f4, 1.5f * f24, 0.08f * f27, f24 * 1.35f);
                path2.quadTo(0.02f * f4, 0.6f * f24, 0.1f * f4, f24 * 0.42f);
                path2.close();
                canvas.drawPath(path2, paint);
                f5 = 0.5f;
                paint.setColor(withAlpha(mix(i4, -1, 0.4f), f3 * 0.5f));
                Path path3 = new Path();
                path3.moveTo(f4 * 0.42f, 0.2f * f24);
                f6 = 1.0f;
                path3.quadTo(ICE_SOLID_C, f24 * 1.0f, f27 * 0.36f, f24 * 0.3f);
                path3.quadTo(ICE_SOLID_C, f30, f4 * 0.3f, f24 * 0.32f);
                path3.close();
                canvas.drawPath(path3, paint);
                paint.setColor(withAlpha(-16447217, f3));
                canvas.drawCircle(f4 * 0.38f, f26 * 0.3f, Math.max(1.1f, 0.024f * f4), paint);
                canvas.restore();
            }
            i6++;
            i5 = i4;
            f16 = f4;
            fWildAlpha = f3;
            f7 = f5;
            f8 = f6;
            f9 = f9;
        }
    }

    private static void drawSealHead(Canvas canvas, float f, float f2, float f3, float f4, double d, int i, float f5, Paint paint, float f6) {
        if (d < 0.0d || d > 1.15d) {
            return;
        }
        float f7 = (float) d;
        float fSmoothstep = smoothstep(ICE_SOLID_C, 0.25f, f7) * (1.0f - smoothstep(0.88f, 1.12f, f7));
        if (fSmoothstep <= 0.02f) {
            drawSplash(canvas, f, f2, f6, d - 1.05d, paint, 0.7f);
            return;
        }
        drawSplash(canvas, f, f2, f6, d, paint, 0.7f);
        float f8 = f3 * 0.2f;
        float f9 = f2 - ((f8 * 1.15f) * fSmoothstep);
        float fSin = ((float) Math.sin(5.2d * d)) * f8 * 0.35f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(i, f5));
        float f10 = 0.85f * f8;
        canvas.drawOval(f - f10, f9, f + f10, f2 + (f8 * 0.4f), paint);
        canvas.drawCircle(f + (0.4f * fSin), f9, f8, paint);
        float f11 = f + fSin;
        float f12 = 0.45f * f8;
        canvas.drawOval(f11 - f12, (0.15f * f8) + f9, f11 + f12, (0.75f * f8) + f9, paint);
        paint.setColor(withAlpha(-16447217, f5));
        float f13 = 0.38f * f8;
        float f14 = f9 - (0.22f * f8);
        float f15 = 0.13f * f8;
        canvas.drawCircle(f11 - f13, f14, f15, paint);
        canvas.drawCircle(f13 + f11, f14, f15, paint);
        canvas.drawCircle(f11, (0.32f * f8) + f9, 0.14f * f8, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.0f, 0.06f * f8));
        paint.setColor(withAlpha(-1, 0.5f * f5));
        for (int i2 = -1; i2 <= 1; i2 += 2) {
            float f16 = i2 * f8;
            float f17 = (f16 * 0.2f) + f11;
            canvas.drawLine(f17, f9 + f12, (f16 * 1.15f) + f11, (0.3f * f8) + f9, paint);
            canvas.drawLine(f17, (0.55f * f8) + f9, (f16 * 1.05f) + f11, (0.68f * f8) + f9, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private static void drawAlligator(Canvas canvas, int i, int i2, float f, float f2, int i3, double d, double d2, double d3, Paint paint) {
        float f3 = hash01(i3, 470) < 0.5f ? 1.0f : -1.0f;
        float f4 = i2 - f;
        float f5 = (float) (d / d2);
        float f6 = i;
        float f7 = 1.45f * f6;
        float f8 = f3 > ICE_SOLID_C ? ((-i) * 0.22f) + (f7 * f5) : (1.22f * f6) - (f7 * f5);
        float fHash01 = f + (((hash01(i3, 471) * 0.34f) + 0.2f) * f4);
        float f9 = f6 * 0.3f;
        float fSmoothstep = smoothstep(0.42f, 0.55f, f5) * (1.0f - smoothstep(0.68f, 0.82f, f5));
        float fWildAlpha = wildAlpha(f2) * (1.0f - (0.82f * fSmoothstep));
        int iMix = mix(-15719409, Ui.ACCENT, 0.22f);
        float fSin = (fSmoothstep * f4 * 0.045f) + fHash01 + (((float) Math.sin(1.1d * d3)) * f4 * 0.004f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Math.max(1.0f, 0.007f * f4));
        paint.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.35f), (1.0f - (0.6f * fSmoothstep)) * 0.3f));
        float f10 = f3 * f9;
        float f11 = f8 - (0.25f * f10);
        float f12 = (f8 - f10) - (f10 * 0.55f);
        float f13 = f4 * 0.1f;
        canvas.drawLine(f11, fSin, f12, fSin - f13, paint);
        canvas.drawLine(f11, fSin, f12, fSin + f13, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        if (fSmoothstep > 0.55f) {
            drawSplash(canvas, f8 - (f10 * 0.3f), fHash01, f4, d3 % 0.9d, paint, 1.1f);
            return;
        }
        canvas.save();
        canvas.translate(f8, fSin);
        canvas.scale(f3, 1.0f);
        paint.setColor(withAlpha(iMix, fWildAlpha));
        float f14 = -f9;
        float f15 = 0.52f;
        float f16 = f14 * 0.52f;
        int i4 = 1;
        float f17 = ICE_SOLID_C;
        float f18 = f16;
        while (true) {
            float f19 = i4;
            if (f19 > 7.0f) {
                break;
            }
            float f20 = f19 / 7.0f;
            float f21 = ((0.48f * f20) + f15) * f14;
            float fSin2 = ((float) Math.sin((2.2d * d3) - (((double) f20) * 4.2d))) * f4 * 0.028f * f20;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(Math.max(1.5f, 2.0f * f9 * 0.045f * (1.0f - (f20 * 0.75f))));
            paint.setColor(withAlpha(iMix, fWildAlpha));
            canvas.drawLine(f18, f17, f21, fSin2, paint);
            i4++;
            f17 = fSin2;
            f18 = f21;
            f15 = 0.52f;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
        Path path = new Path();
        float f22 = f4 * 0.012f;
        path.moveTo(0.06f * f9, f22);
        float f23 = f14 * 0.1f;
        float f24 = 0.062f * f14;
        path.quadTo(f23, 0.075f * f14, 0.34f * f14, f24);
        path.quadTo(f16, 0.04f * f14, 0.56f * f14, f22);
        path.close();
        paint.setColor(withAlpha(iMix, fWildAlpha));
        canvas.drawPath(path, paint);
        for (int i5 = 0; i5 < 6; i5++) {
            float f25 = i5;
            canvas.drawCircle(((0.085f * f25) + 0.08f) * f14, (0.068f - (Math.abs(f25 - 2.5f) * 0.006f)) * f14, 0.02f * f9, paint);
        }
        Path path2 = new Path();
        float f26 = 0.16f * f9;
        path2.moveTo(f26, 0.018f * f14);
        path2.quadTo(f9 * 0.1f, f24, 0.02f * f14, 0.066f * f14);
        path2.quadTo(f23, 0.05f * f14, f23, f22);
        path2.lineTo(f26, f22);
        path2.close();
        canvas.drawPath(path2, paint);
        float f27 = 0.015f * f14;
        float f28 = 0.072f * f14;
        canvas.drawCircle(f27, f28, 0.026f * f9, paint);
        float f29 = f9 * 0.045f;
        canvas.drawCircle(f29, 0.068f * f14, 0.024f * f9, paint);
        paint.setColor(withAlpha(-1521574, fWildAlpha));
        canvas.drawCircle(f27, 0.076f * f14, 0.011f * f9, paint);
        canvas.drawCircle(f29, f28, 0.01f * f9, paint);
        paint.setColor(withAlpha(iMix, fWildAlpha));
        canvas.drawCircle(0.135f * f9, f14 * 0.03f, f9 * 0.012f, paint);
        canvas.restore();
    }

    // M2 reconstruction from jadx --comments-level debug pseudo-smali
    // of dex294/classes.dex (829 insns; M1 tree had only "Method dump
    // skipped"). Register-faithful transcription; see m2-notes-A.md
    // for the register map. Params match drawSeal/drawWaterEvent:
    // i=width, i2=height, f=lake top, f2=darkness, i3=seed, d=event t.
    private static void drawWhale(Canvas canvas, int i, int i2, float f, float f2, int i3, double d, Paint paint) {
        float dir = hash01(i3, 480) < 0.5f ? 1.0f : -1.0f;
        float height = i2;
        float lakeH = height - f;
        float baseY = f + (((hash01(i3, 481) * 0.22f) + 0.14f) * lakeH);
        float width = i;
        float baseX = width * ((hash01(i3, 482) * 0.28f) + 0.3f);
        float travel = (0.17f * width) * dir;
        float endX = baseX + travel;
        int color = wildColor(f2, 0.28f);
        float alpha = wildAlpha(f2);
        float len = width * 0.38f;
        if (d < 0.85d) {
            float spoutT = (float) (d / 0.85d);
            paint.setStyle(Paint.Style.FILL);
            for (int drop = 0; drop < 26; drop++) {
                float spread = (hash01(drop, 483) - 0.5f) * 0.85f;
                float rise = ((hash01(drop, 484) * 0.65f) + 0.55f) * spoutT;
                float x = baseX + (((spread * lakeH) * 0.55f) * rise) + ((dir * len) * 0.1f);
                float y = (baseY - ((lakeH * 0.62f) * rise))
                        + (((lakeH * 0.55f) * rise) * rise);
                if (y <= baseY) {
                    paint.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.3f),
                            (alpha * 0.65f) * (1.0f - spoutT)));
                    float radius = Math.max(1.2f,
                            (0.014f * lakeH) * (hash01(drop, 485) + 0.6f));
                    canvas.drawCircle(x, y, radius, paint);
                }
            }
            drawSplash(canvas, baseX, baseY, lakeH, d, paint, 1.6f);
        }
        double breachT = d - 0.65d;
        drawSplash(canvas, baseX, baseY, lakeH, breachT, paint, 3.0f);
        drawSplash(canvas, endX, baseY, lakeH, breachT - 2.1d, paint, 3.4f);
        if (breachT < 0.0d || breachT > 2.1d) {
            return;
        }
        float t = (float) (breachT / 2.1d);
        float x = baseX + (travel * t);
        float arcH = height * 0.155f;
        float y = (baseY - (((4.0f * arcH) * t) * (1.0f - t))) + (len * 0.1f);
        float degrees = (float) Math.toDegrees(
                Math.atan2((double) ((arcH * (-4.0f)) * (1.0f - (2.0f * t))), (double) travel));
        if (dir < 0.0f) {
            degrees += 180.0f;
        }
        float wobble = (float) Math.sin(((double) t) * Math.PI) * 14.0f;
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(degrees + wobble);
        canvas.scale(dir, 1.0f);
        float bodyH = len * 0.185f;
        float negLen = -len;
        float negBodyH = -bodyH;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(color, alpha));
        Path body = new Path();
        body.moveTo(negLen * 0.42f, 0.0f);
        body.quadTo(0.54f * negLen, negBodyH * 1.15f, negLen * 0.62f, negBodyH * 1.3f);
        body.quadTo(negLen * 0.5f, negBodyH * 0.3f, negLen * 0.52f, 0.0f);
        body.quadTo(negLen * 0.5f, bodyH * 0.3f, negLen * 0.62f, bodyH * 1.3f);
        body.quadTo(0.54f * negLen, 1.15f * bodyH, negLen * 0.42f, 0.0f);
        body.close();
        canvas.drawPath(body, paint);
        Path tail = new Path();
        tail.moveTo(len * 0.5f, bodyH * 0.22f);
        tail.quadTo(len * 0.5f, 0.75f * negBodyH, len * 0.28f, negBodyH);
        tail.quadTo(negLen * 0.05f, negBodyH * 1.05f, negLen * 0.3f, negBodyH * 0.55f);
        tail.quadTo(negLen * 0.44f, negBodyH * 0.28f, 0.46f * negLen, 0.0f);
        tail.quadTo(negLen * 0.44f, bodyH * 0.3f, negLen * 0.28f, bodyH * 0.62f);
        tail.quadTo(len * 0.05f, bodyH * 1.05f, 0.34f * len, bodyH * 0.85f);
        tail.quadTo(len * 0.48f, bodyH * 0.65f, len * 0.5f, bodyH * 0.22f);
        tail.close();
        canvas.drawPath(tail, paint);
        paint.setColor(withAlpha(mix(color, -1, 0.5f), 0.6f * alpha));
        Path belly = new Path();
        belly.moveTo(len * 0.48f, bodyH * 0.3f);
        belly.quadTo(0.2f * len, bodyH * 1.05f, 0.12f * negLen, 0.72f * bodyH);
        belly.quadTo(0.18f * len, bodyH * 0.62f, len * 0.42f, 0.42f * bodyH);
        belly.close();
        canvas.drawPath(belly, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.0f, 0.006f * len));
        paint.setColor(withAlpha(color, alpha * 0.5f));
        for (int line = 0; line < 4; line++) {
            float lineY = (((float) line) * 0.14f + 0.48f) * bodyH;
            canvas.drawLine(len * 0.44f, lineY, negLen * 0.28f, (0.18f * bodyH) + lineY, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(color, alpha));
        Path fin = new Path();
        fin.moveTo(0.26f * len, bodyH * 0.55f);
        fin.quadTo(0.02f * len, 2.1f * bodyH, negLen * 0.1f, 2.35f * bodyH);
        fin.quadTo(0.02f * len, 1.1f * bodyH, 0.12f * len, 0.5f * bodyH);
        fin.close();
        canvas.drawPath(fin, paint);
        paint.setColor(withAlpha(-16447217, alpha));
        canvas.drawCircle(len * 0.38f, bodyH * 0.05f, Math.max(1.4f, 0.014f * len), paint);
        canvas.restore();
    }

    private static void drawSplash(Canvas canvas, float f, float f2, float f3, double d, Paint paint) {
        drawSplash(canvas, f, f2, f3, d, paint, 1.0f);
    }

    private static void drawSplash(Canvas canvas, float f, float f2, float f3, double d, Paint paint, float f4) {
        if (d < 0.0d || d > 0.7d) {
            return;
        }
        float f5 = (float) (d / 0.7d);
        float f6 = ((0.16f * f3 * f5) + 2.0f) * f4;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.0f, 0.008f * f3 * f4));
        float f7 = 1.0f - f5;
        paint.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.35f), 0.55f * f7));
        float f8 = f6 * 0.22f;
        canvas.drawOval(f - f6, f2 - f8, f + f6, f2 + f8, paint);
        if (f4 > 1.4f) {
            float f9 = f6 * 0.62f;
            paint.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.35f), f7 * 0.4f));
            float f10 = f9 * 0.22f;
            canvas.drawOval(f - f9, f2 - f10, f + f9, f2 + f10, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        int iRound = Math.round(7.0f * f4);
        for (int i = 0; i < iRound; i++) {
            float fHash01 = (hash01(i, 101) - 0.5f) * 1.6f * f3 * 0.22f * f4;
            float f11 = (float) d;
            float f12 = f + (fHash01 * f11);
            float f13 = f2 + ((-((hash01(i, 102) * 0.7f) + 0.5f)) * f3 * 0.3f * f4 * f11) + (0.85f * f3 * f4 * f11 * f11);
            if (f13 <= f2 + 2.0f) {
                paint.setColor(withAlpha(mix(-2299146, Ui.ACCENT, 0.35f), f7 * 0.7f));
                canvas.drawCircle(f12, f13, Math.max(1.0f, 0.012f * f3 * ((f4 * 0.4f) + 0.7f)), paint);
            }
        }
    }

    private static void drawClouds(Canvas canvas, int i, int i2, SkyWeather.Snapshot snapshot, long j, float f, float f2) {
        int i3;
        float fClamp01;
        float f3;
        if (snapshot == null && Float.isNaN(f2)) {
            return;
        }
        int i4 = 2;
        if (snapshot != null) {
            i3 = snapshot.condition;
        } else {
            i3 = 2;
        }
        if (!Float.isNaN(f2)) {
            fClamp01 = clamp01(f2);
        } else if (snapshot.cloudCover >= 0) {
            fClamp01 = snapshot.cloudCover / 100.0f;
        } else if (i3 == 3 || i3 == 7) {
            fClamp01 = 0.95f;
        } else if (i3 == 5) {
            fClamp01 = 0.85f;
        } else if (i3 == 6) {
            fClamp01 = 0.8f;
        } else if (i3 == 2) {
            fClamp01 = 0.45f;
        } else {
            fClamp01 = i3 == 4 ? 0.6f : 0.08f;
        }
        if (fClamp01 < 0.05f) {
            return;
        }
        int iRound = Math.round((13.0f * fClamp01) + 3.0f);
        double d = j / 1000.0d;
        float fMax = Math.max(2.0f, snapshot == null ? 8.0f : snapshot.windKmh);
        int i5 = 1;
        Paint paint = new Paint(1);
        float f4 = f * 0.85f;
        if (i3 == 7) {
            f3 = 0.45f;
        } else if (i3 == 5) {
            f3 = 0.3f;
        } else {
            f3 = i3 == 3 ? 0.22f : 0.0f;
        }
        int iMix = mix(-854535, -13024689, Math.min(1.0f, f4 + f3));
        int i6 = 0;
        while (i6 < iRound) {
            Paint paint2 = paint;
            float f5 = i;
            float fHash01 = (((float) ((((double) hash01(i6, 42)) + (((double) (((hash01(i6, 41) * 0.006f) + 0.004f) * ((fMax / 30.0f) + 0.5f))) * d)) % 1.3d)) - 0.15f) * f5;
            float fHash02 = i2 * ((hash01(i6, 43) * ((i3 == i5 || i3 == i4) ? 0.42f : 0.62f)) + 0.05f);
            float fHash03 = f5 * ((hash01(i6, 44) * 0.22f) + 0.16f) * ((fClamp01 * 0.6f) + 0.7f);
            float f6 = fHash03 * 0.3f;
            paint2.setColor(withAlpha(iMix, ((hash01(i6, 45) * 0.3f) + 0.7f) * ((0.5f * fClamp01) + 0.16f)));
            float f7 = fHash03 / 2.0f;
            float f8 = f6 / 2.0f;
            canvas.drawOval(fHash01 - f7, fHash02 - f8, fHash01 + f7, fHash02 + f8, paint2);
            canvas.drawOval(fHash01 - (fHash03 * 0.34f), fHash02 - (f6 * 0.85f), fHash01 + (0.18f * fHash03), fHash02 + (f6 * 0.3f), paint2);
            canvas.drawOval(fHash01 - (fHash03 * 0.05f), fHash02 - (0.72f * f6), fHash01 + (fHash03 * 0.42f), fHash02 + (f6 * 0.34f), paint2);
            i6++;
            paint = paint2;
            i4 = 2;
            i5 = 1;
        }
    }

    private static void drawRain(Canvas canvas, int i, int i2, SkyWeather.Snapshot snapshot, long j) {
        int iRound = Math.round((Math.min(1.0f, (snapshot.precipMm * 0.25f) + 0.35f + (snapshot.condition == 7 ? 0.3f : ICE_SOLID_C)) * 130.0f) + 50.0f);
        double d = j / 1000.0d;
        float fMin = Math.min(0.35f, snapshot.windKmh / 90.0f);
        Paint paint = new Paint(1);
        float f = i;
        paint.setStrokeWidth(Math.max(1.0f, 0.0016f * f));
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (int i3 = 0; i3 < iRound; i3++) {
            float fHash01 = (float) ((((double) hash01(i3, 52)) + (((double) ((hash01(i3, 51) * 0.5f) + 0.55f)) * d)) % 1.0d);
            float f2 = i2;
            float f3 = fHash01 * f2;
            float fHash02 = ((hash01(i3, 53) + (fHash01 * fMin)) % 1.0f) * f;
            float fHash03 = f2 * ((hash01(i3, 54) * 0.02f) + 0.016f);
            paint.setColor(withAlpha(-4205336, (hash01(i3, 55) * 0.3f) + 0.18f));
            canvas.drawLine(fHash02, f3, fHash02 - (fHash03 * fMin), f3 + fHash03, paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private static void drawSnow(Canvas canvas, int i, int i2, SkyWeather.Snapshot snapshot, long j) {
        int iRound = Math.round((Math.min(1.0f, (snapshot.precipMm * 0.3f) + 0.4f) * 110.0f) + 40.0f);
        double d = j / 1000.0d;
        Paint paint = new Paint(1);
        for (int i3 = 0; i3 < iRound; i3++) {
            float fHash01 = (float) ((((double) hash01(i3, 62)) + (((double) ((hash01(i3, 61) * 0.07f) + 0.045f)) * d)) % 1.0d);
            float f = i;
            float fMax = Math.max(1.2f, f * 0.0022f) * ((hash01(i3, 66) * 1.1f) + 0.6f);
            paint.setColor(withAlpha(-1, (hash01(i3, 67) * 0.5f) + 0.35f));
            canvas.drawCircle((hash01(i3, 65) * f) + (((float) Math.sin(((((double) hash01(i3, 63)) + 0.6d) * d) + (((double) hash01(i3, 64)) * 20.0d))) * f * 0.012f) + (Math.min(0.1f, snapshot.windKmh / 300.0f) * fHash01 * f), fHash01 * i2, fMax, paint);
        }
    }

    private static void drawFog(Canvas canvas, int i, int i2, float f, long j) {
        double d = j / 1000.0d;
        Paint paint = new Paint(1);
        paint.setColor(withAlpha(-3682344, 0.2f));
        float f2 = i;
        float f3 = i2;
        canvas.drawRect(ICE_SOLID_C, ICE_SOLID_C, f2, f3, paint);
        for (int i3 = 0; i3 < 6; i3++) {
            float fHash01 = ((hash01(i3, 71) * 0.05f) + 0.05f) * f3;
            float fSin = ((float) Math.sin((0.05d * d) + (((double) i3) * 1.9d))) * f2 * 0.06f;
            float f4 = ((i3 * 0.1f) + 0.42f) * f3;
            float f5 = f4 - fHash01;
            float f6 = f4 + fHash01;
            paint.setShader(new LinearGradient(ICE_SOLID_C, f5, ICE_SOLID_C, f6, 0, withAlpha(-2761500, 0.34f), Shader.TileMode.CLAMP));
            canvas.drawRect(((-i) * 0.1f) + fSin, f5, fSin + (1.1f * f2), f6, paint);
            paint.setShader(null);
        }
        float f7 = f - (0.06f * f3);
        paint.setShader(new LinearGradient(ICE_SOLID_C, f7, ICE_SOLID_C, f3, 0, withAlpha(-2761500, 0.38f), Shader.TileMode.CLAMP));
        canvas.drawRect(ICE_SOLID_C, f7, f2, f3, paint);
        paint.setShader(null);
    }

    private static void drawLightning(Canvas canvas, int i, int i2, float f, long j) {
        float f2;
        if (j <= 0) {
            return;
        }
        double d = j / 1000.0d;
        double d2 = d % 7.0d;
        long j2 = (long) (d / 7.0d);
        int i3 = (int) (j2 % 997);
        double dHash01 = (d2 + (((double) hash01(i3, 81)) * 3.0d)) % 7.0d;
        if (dHash01 < 0.09d) {
            f2 = (float) (1.0d - (dHash01 / 0.09d));
        } else if (dHash01 >= 0.16d && dHash01 < 0.24d) {
            f2 = (float) ((1.0d - ((dHash01 - 0.16d) / 0.08d)) * 0.8d);
        } else {
            f2 = ICE_SOLID_C;
        }
        if (f2 <= 0.02f) {
            return;
        }
        Paint paint = new Paint(1);
        paint.setColor(withAlpha(-1380097, 0.28f * f2));
        float f3 = i;
        float f4 = i2;
        canvas.drawRect(ICE_SOLID_C, ICE_SOLID_C, f3, f4, paint);
        float fHash01 = ((hash01(i3, 82) * 0.7f) + 0.15f) * f3;
        float f5 = 0.16f * f4;
        float f6 = f - (f4 * 0.05f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1.5f, 0.004f * f3));
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(withAlpha(-722689, f2 * 0.9f));
        Path path = new Path();
        path.moveTo(fHash01, f5);
        for (int i4 = 1; i4 <= 7; i4++) {
            float f7 = i4 / 7;
            path.lineTo((((hash01((((int) (j2 % 89)) * 13) + i4, 83) * 2.0f) - 1.0f) * f3 * 0.035f * (1.0f - (0.5f * f7))) + fHash01, ((f6 - f5) * f7) + f5);
        }
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private static double norm360(double d) {
        double d2 = d % 360.0d;
        return d2 < 0.0d ? d2 + 360.0d : d2;
    }

    private static double[] moonPhaseIllum(long j) {
        double d = (((j / 8.64E7d) + 2440587.5d) - 2451545.0d) / 36525.0d;
        double dNorm360 = norm360((481267.88123421d * d) + 218.3164477d);
        double dNorm361 = norm360((445267.1114034d * d) + 297.8501921d);
        double dNorm362 = norm360((35900.0502909d * d) + 357.5291092d);
        double dNorm363 = norm360((477198.8675055d * d) + 134.9633964d);
        double dNorm364 = norm360((483202.0175233d * d) + 93.272095d);
        double d2 = dNorm361 * 2.0d;
        double d3 = dNorm362 * 0.017453292519943295d;
        double dSin = (((((dNorm360 + (Math.sin(dNorm363 * 0.017453292519943295d) * 6.289d)) + (Math.sin((d2 - dNorm363) * 0.017453292519943295d) * 1.274d)) + (Math.sin(d2 * 0.017453292519943295d) * 0.658d)) + (Math.sin((dNorm363 * 2.0d) * 0.017453292519943295d) * 0.214d)) - (Math.sin(d3) * 0.186d)) - (Math.sin((dNorm364 * 2.0d) * 0.017453292519943295d) * 0.114d);
        double dSin2 = (Math.sin(dNorm364 * 0.017453292519943295d) * 5.128d) + (Math.sin((dNorm363 + dNorm364) * 0.017453292519943295d) * 0.281d) + (Math.sin((dNorm363 - dNorm364) * 0.017453292519943295d) * 0.278d) + (Math.sin((d2 - dNorm364) * 0.017453292519943295d) * 0.173d);
        double dNorm365 = norm360(dSin - norm360((((d * 36000.76983d) + 280.46646d) + (Math.sin(d3) * 1.915d)) + (Math.sin((dNorm362 * 2.0d) * 0.017453292519943295d) * 0.02d)));
        return new double[]{dNorm365 / 360.0d, Math.max(0.0d, Math.min(1.0d, (1.0d - (Math.cos(dSin2 * 0.017453292519943295d) * Math.cos(0.017453292519943295d * dNorm365))) / 2.0d))};
    }

    public static double moonPhase(long j) {
        return moonPhaseIllum(j)[0];
    }

    public static double moonIllumination(long j) {
        return moonPhaseIllum(j)[1];
    }

    public static String moonPhaseName(long j) {
        double dMoonPhase = moonPhase(j);
        double dMoonIllumination = moonIllumination(j);
        if (dMoonIllumination < 0.02d) {
            return "new moon";
        }
        if (dMoonIllumination > 0.98d) {
            return "full moon";
        }
        if (Math.abs(dMoonPhase - 0.25d) < 0.02d) {
            return "first quarter";
        }
        if (Math.abs(dMoonPhase - 0.75d) < 0.02d) {
            return "last quarter";
        }
        return ((dMoonPhase > 0.5d ? 1 : (dMoonPhase == 0.5d ? 0 : -1)) < 0 ? "waxing " : "waning ") + (dMoonIllumination < 0.5d ? "crescent" : "gibbous");
    }

    public static String describeMoon(long j) {
        return "Tonight's moon is a " + moonPhaseName(j) + ", " + Math.round(moonIllumination(j) * 100.0d) + "% lit, drawn with its actual terminator.";
    }

    private static float[] starGeom(int i, int i2, int i3) {
        float f = i2;
        float fHash01 = hash01(i, 101) * f;
        float fHash02 = hash01(i, 202);
        float fHash03 = hash01(i, 303);
        float fMax = Math.max(0.7f, Math.min(1.6f, f / 1080.0f));
        float f2 = 5.0f * fMax;
        float f3 = i3;
        float fPow = (((float) Math.pow(fHash02, 1.35d)) * f3 * 0.68f) + f2;
        return new float[]{fHash01, fPow, ((fHash03 * fHash03 * 2.1f) + 0.8f) * fMax, fHash03, 1.0f - (((fPow - f2) / (f3 * 0.68f)) * 0.55f), hash01(i, 404)};
    }

    private static void drawStars(Canvas canvas, int i, int i2, float f) {
        Paint paint = new Paint(1);
        for (int i3 = 0; i3 < STAR_COUNT; i3++) {
            float[] fArrStarGeom = starGeom(i3, i, i2);
            float f2 = ((fArrStarGeom[3] * 0.7f) + 0.3f) * f * fArrStarGeom[4];
            if (f2 >= 0.02f) {
                paint.setColor(Color.argb(Math.round(Math.min(1.0f, f2) * 255.0f), Math.round((fArrStarGeom[5] * 40.0f) + 215.0f), Math.round((fArrStarGeom[5] * 25.0f) + 225.0f), 255));
                canvas.drawCircle(fArrStarGeom[0], fArrStarGeom[1], fArrStarGeom[2], paint);
                if (fArrStarGeom[3] > 0.88f) {
                    paint.setStrokeWidth(Math.max(1.0f, fArrStarGeom[2] * 0.45f));
                    float f3 = fArrStarGeom[2] * 3.2f;
                    canvas.drawLine(fArrStarGeom[0] - f3, fArrStarGeom[1], fArrStarGeom[0] + f3, fArrStarGeom[1], paint);
                    canvas.drawLine(fArrStarGeom[0], fArrStarGeom[1] - f3, fArrStarGeom[0], fArrStarGeom[1] + f3, paint);
                }
            }
        }
    }

    private static void drawStarTwinkle(Canvas canvas, int i, int i2, float f, long j) {
        Paint paint = new Paint(1);
        double d = j / 1000.0d;
        for (int i3 = 0; i3 < STAR_COUNT; i3 += 2) {
            float[] fArrStarGeom = starGeom(i3, i, i2);
            if (fArrStarGeom[3] >= 0.35f) {
                float fSin = (float) ((Math.sin(((d / ((((double) fArrStarGeom[5]) * 2.8d) + 1.6d)) * 6.283185307179586d) + (((double) i3) * 2.399d)) * 0.5d) + 0.5d);
                float f2 = fArrStarGeom[4] * f * ((0.55f * fSin) + 0.1f) * fArrStarGeom[3];
                if (f2 >= 0.03f) {
                    paint.setColor(Color.argb(Math.round(Math.min(1.0f, f2) * 255.0f), 235, 242, 255));
                    canvas.drawCircle(fArrStarGeom[0], fArrStarGeom[1], fArrStarGeom[2] * ((fSin * 0.5f) + 0.8f), paint);
                }
            }
        }
    }
}
