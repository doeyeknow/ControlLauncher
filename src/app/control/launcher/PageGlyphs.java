/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

final class PageGlyphs {
    static final int ACTIVITY = 5;
    static final int ADD_CONTACT = 35;
    static final int APPS = 3;
    static final int BANK = 42;
    static final int BATTERY = 16;
    static final int BELL = 9;
    static final int BOOK = 39;
    static final int BROWSER = 1;
    static final int CALL = 20;
    static final int CAMERA = 15;
    static final int CHAT = 4;
    static final int CLOCK = 12;
    static final int CLOSE = 26;
    static final int COMMAND = 33;
    static final int CONNECTIONS = 7;
    static final int CONTACTS = 19;
    static final int DELETE = 34;
    static final int DOWNLOAD = 29;
    static final int EDIT = 21;
    static final int EMAIL = 22;
    static final int FOLDER = 17;
    static final int GAME = 38;
    static final int HEALTH = 41;
    static final int HOME = 0;
    static final int IMAGE = 8;
    static final int INFO = 13;
    static final int KEY = 27;
    static final int LAYERS = 31;
    static final int LOCK = 11;
    static final int MAP = 24;
    static final int MESSAGE = 18;
    static final int MUSIC = 37;
    static final int NEWS = 44;
    static final int NOTE = 45;
    static final int PUZZLE = 30;
    static final int RADIO = 32;
    private static final Path SCRATCH_PATH = new Path();
    private static final RectF SCRATCH_RECT = new RectF();
    static final int SEARCH = 25;
    static final int SETTINGS = 6;
    static final int SHIELD = 10;
    static final int SHOP = 40;
    static final int SOCIAL = 23;
    static final int TERMINAL = 28;
    static final int VIDEO = 36;
    static final int WALKIE = 2;
    static final int WALLET = 14;
    static final int WEATHER = 43;

    private static RectF rect(float f, float f2, float f3, float f4) {
        SCRATCH_RECT.set(f, f2, f3, f4);
        return SCRATCH_RECT;
    }

    private PageGlyphs() {
    }

    static void draw(Canvas canvas, int i, float f, float f2, float f3, Paint paint) {
        IconPacks.drawGlyph(canvas, i, f, f2, f3, paint);
    }

    static void draw(Canvas canvas, int i, float f, float f2, float f3, Paint paint, int i2, int i3) {
        IconPacks.drawGlyph(canvas, i, f, f2, f3, paint, i2, i3);
    }

    static void drawRaw(Canvas canvas, int i, float f, float f2, float f3, Paint paint) {
        float f4 = f3 / 2.0f;
        float f5 = f - f4;
        float f6 = f2 - f4;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        Path path = SCRATCH_PATH;
        path.reset();
        float f7 = 0.86f;
        switch (i) {
            case 0:
                path.moveTo(x(f5, f3, 0.5f), y(f6, f3, 0.08f));
                path.lineTo(x(f5, f3, 0.92f), y(f6, f3, 0.44f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.44f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.9f));
                path.lineTo(x(f5, f3, 0.2f), y(f6, f3, 0.9f));
                path.lineTo(x(f5, f3, 0.2f), y(f6, f3, 0.44f));
                path.lineTo(x(f5, f3, 0.08f), y(f6, f3, 0.44f));
                path.close();
                canvas.drawPath(path, paint);
                float f8 = 0.03f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.42f), y(f6, f3, 0.62f), x(f5, f3, 0.58f), y(f6, f3, 0.9f)), f8, f8, paint);
                break;
            case 1:
                float f9 = f3 * 0.4f;
                canvas.drawCircle(f, f2, f9, paint);
                float f10 = 0.42f * f9;
                canvas.drawOval(rect(f - f10, f2 - f9, f10 + f, f2 + f9), paint);
                canvas.drawLine(f - f9, f2, f + f9, f2, paint);
                float f11 = f9 * 0.86f;
                float f12 = f - f11;
                float f13 = f9 * 0.62f;
                float f14 = f2 - f13;
                float f15 = f + f11;
                float f16 = f13 + f2;
                canvas.drawArc(rect(f12, f14, f15, f16), 200.0f, 140.0f, false, paint);
                canvas.drawArc(rect(f12, f14, f15, f16), 20.0f, 140.0f, false, paint);
                break;
            case 2:
                canvas.drawLine(x(f5, f3, 0.34f), y(f6, f3, 0.3f), x(f5, f3, 0.2f), y(f6, f3, 0.1f), paint);
                dot(canvas, paint, x(f5, f3, 0.19f), y(f6, f3, 0.09f), 0.045f * f3);
                float f17 = 0.07f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.26f), y(f6, f3, 0.3f), x(f5, f3, 0.76f), y(f6, f3, 0.92f)), f17, f17, paint);
                canvas.drawCircle(x(f5, f3, 0.62f), y(f6, f3, 0.42f), f17, paint);
                canvas.drawLine(x(f5, f3, 0.36f), y(f6, f3, 0.62f), x(f5, f3, 0.66f), y(f6, f3, 0.62f), paint);
                canvas.drawLine(x(f5, f3, 0.36f), y(f6, f3, 0.72f), x(f5, f3, 0.66f), y(f6, f3, 0.72f), paint);
                canvas.drawLine(x(f5, f3, 0.36f), y(f6, f3, 0.82f), x(f5, f3, 0.66f), y(f6, f3, 0.82f), paint);
                break;
            case 3:
                float f18 = f3 * 0.36f;
                float f19 = 0.1f * f3;
                float f20 = f19 / 2.0f;
                float f21 = (f - f18) - f20;
                float f22 = (f2 - f18) - f20;
                float f23 = 0.06f * f3;
                float f24 = f21 + f18;
                float f25 = f22 + f18;
                canvas.drawRoundRect(rect(f21, f22, f24, f25), f23, f23, paint);
                float f26 = f24 + f19;
                float f27 = f18 * 2.0f;
                float f28 = f21 + f27 + f19;
                canvas.drawRoundRect(rect(f26, f22, f28, f25), f23, f23, paint);
                float f29 = f25 + f19;
                float f30 = f22 + f27 + f19;
                canvas.drawRoundRect(rect(f21, f29, f24, f30), f23, f23, paint);
                canvas.drawRoundRect(rect(f26, f29, f28, f30), f23, f23, paint);
                break;
            case 4:
                float f31 = 0.1f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.1f), y(f6, f3, 0.12f), x(f5, f3, 0.9f), y(f6, f3, 0.62f)), f31, f31, paint);
                path.moveTo(x(f5, f3, 0.28f), y(f6, f3, 0.62f));
                path.lineTo(x(f5, f3, 0.28f), y(f6, f3, 0.9f));
                path.lineTo(x(f5, f3, 0.54f), y(f6, f3, 0.62f));
                canvas.drawPath(path, paint);
                canvas.drawLine(x(f5, f3, 0.26f), y(f6, f3, 0.3f), x(f5, f3, 0.74f), y(f6, f3, 0.3f), paint);
                canvas.drawLine(x(f5, f3, 0.26f), y(f6, f3, 0.46f), x(f5, f3, 0.58f), y(f6, f3, 0.46f), paint);
                break;
            case 5:
                path.moveTo(x(f5, f3, 0.06f), y(f6, f3, 0.58f));
                path.lineTo(x(f5, f3, 0.3f), y(f6, f3, 0.58f));
                path.lineTo(x(f5, f3, 0.43f), y(f6, f3, 0.24f));
                path.lineTo(x(f5, f3, 0.58f), y(f6, f3, 0.84f));
                path.lineTo(x(f5, f3, 0.68f), y(f6, f3, 0.58f));
                path.lineTo(x(f5, f3, 0.94f), y(f6, f3, 0.58f));
                canvas.drawPath(path, paint);
                break;
            case 6:
                for (int i2 = 0; i2 < 8; i2++) {
                    double d = (((double) i2) * 3.141592653589793d) / 4.0d;
                    float fCos = ((float) Math.cos(d)) * f3;
                    float fSin = ((float) Math.sin(d)) * f3;
                    canvas.drawLine((0.26f * fCos) + f, (0.26f * fSin) + f2, f + (fCos * 0.42f), f2 + (fSin * 0.42f), paint);
                }
                canvas.drawCircle(f, f2, 0.27f * f3, paint);
                canvas.drawCircle(f, f2, 0.11f * f3, paint);
                break;
            case 7:
                float fY = y(f6, f3, 0.82f);
                dot(canvas, paint, f, fY, 0.055f * f3);
                for (int i3 = 1; i3 <= 3; i3++) {
                    float f32 = f3 * ((i3 * 0.13f) + 0.17f);
                    canvas.drawArc(rect(f - f32, fY - f32, f + f32, f32 + fY), 205.0f, 130.0f, false, paint);
                }
                break;
            case 8:
                float f33 = 0.06f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.12f), x(f5, f3, 0.92f), y(f6, f3, 0.88f)), f33, f33, paint);
                canvas.drawCircle(x(f5, f3, 0.32f), y(f6, f3, 0.34f), 0.07f * f3, paint);
                path.moveTo(x(f5, f3, 0.1f), y(f6, f3, 0.84f));
                path.lineTo(x(f5, f3, 0.42f), y(f6, f3, 0.5f));
                path.lineTo(x(f5, f3, 0.6f), y(f6, f3, 0.66f));
                path.lineTo(x(f5, f3, 0.72f), y(f6, f3, 0.54f));
                path.lineTo(x(f5, f3, 0.9f), y(f6, f3, 0.84f));
                canvas.drawPath(path, paint);
                break;
            case 9:
                canvas.drawLine(f, y(f6, f3, 0.08f), f, y(f6, f3, 0.16f), paint);
                path.moveTo(x(f5, f3, 0.28f), y(f6, f3, 0.68f));
                path.cubicTo(x(f5, f3, 0.28f), y(f6, f3, 0.4f), x(f5, f3, 0.32f), y(f6, f3, 0.18f), x(f5, f3, 0.5f), y(f6, f3, 0.18f));
                path.cubicTo(x(f5, f3, 0.68f), y(f6, f3, 0.18f), x(f5, f3, 0.72f), y(f6, f3, 0.4f), x(f5, f3, 0.72f), y(f6, f3, 0.68f));
                path.lineTo(x(f5, f3, 0.22f), y(f6, f3, 0.68f));
                path.lineTo(x(f5, f3, 0.78f), y(f6, f3, 0.68f));
                canvas.drawPath(path, paint);
                dot(canvas, paint, f, y(f6, f3, 0.82f), 0.055f * f3);
                break;
            case 10:
                path.moveTo(x(f5, f3, 0.5f), y(f6, f3, 0.06f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.18f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.48f));
                path.cubicTo(x(f5, f3, 0.86f), y(f6, f3, 0.74f), x(f5, f3, 0.68f), y(f6, f3, 0.86f), x(f5, f3, 0.5f), y(f6, f3, 0.94f));
                path.cubicTo(x(f5, f3, 0.32f), y(f6, f3, 0.86f), x(f5, f3, 0.14f), y(f6, f3, 0.74f), x(f5, f3, 0.14f), y(f6, f3, 0.48f));
                path.lineTo(x(f5, f3, 0.14f), y(f6, f3, 0.18f));
                path.close();
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(x(f5, f3, 0.34f), y(f6, f3, 0.5f));
                path.lineTo(x(f5, f3, 0.46f), y(f6, f3, 0.62f));
                path.lineTo(x(f5, f3, 0.68f), y(f6, f3, 0.36f));
                canvas.drawPath(path, paint);
                break;
            case 11:
                canvas.drawArc(rect(x(f5, f3, 0.31f), y(f6, f3, 0.1f), x(f5, f3, 0.69f), y(f6, f3, 0.56f)), 180.0f, 180.0f, false, paint);
                float f34 = 0.06f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.2f), y(f6, f3, 0.44f), x(f5, f3, 0.8f), y(f6, f3, 0.9f)), f34, f34, paint);
                dot(canvas, paint, f, y(f6, f3, 0.62f), 0.05f * f3);
                canvas.drawLine(f, y(f6, f3, 0.66f), f, y(f6, f3, 0.76f), paint);
                break;
            case 12:
                float f35 = f3 * 0.4f;
                canvas.drawCircle(f, f2, f35, paint);
                float f36 = f35 * 0.78f;
                canvas.drawLine(f, f2 - f35, f, f2 - f36, paint);
                canvas.drawLine(f + f35, f2, f + f36, f2, paint);
                canvas.drawLine(f, f2 + f35, f, f2 + f36, paint);
                canvas.drawLine(f - f35, f2, f - f36, f2, paint);
                canvas.drawLine(f, f2, f, y(f6, f3, 0.3f), paint);
                canvas.drawLine(f, f2, x(f5, f3, 0.64f), y(f6, f3, 0.58f), paint);
                dot(canvas, paint, f, f2, 0.04f * f3);
                break;
            case 13:
                canvas.drawCircle(f, f2, 0.4f * f3, paint);
                dot(canvas, paint, f, y(f6, f3, 0.3f), 0.05f * f3);
                canvas.drawLine(f, y(f6, f3, 0.44f), f, y(f6, f3, 0.72f), paint);
                break;
            case 14:
                float f37 = f3 * 0.08f;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.2f), x(f5, f3, 0.92f), y(f6, f3, 0.84f)), f37, f37, paint);
                canvas.drawLine(x(f5, f3, 0.08f), y(f6, f3, 0.38f), x(f5, f3, 0.92f), y(f6, f3, 0.38f), paint);
                float f38 = 0.05f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.62f), y(f6, f3, 0.52f), x(f5, f3, 0.92f), y(f6, f3, 0.72f)), f38, f38, paint);
                dot(canvas, paint, x(f5, f3, 0.72f), y(f6, f3, 0.62f), 0.04f * f3);
                break;
            case 15:
                path.moveTo(x(f5, f3, 0.32f), y(f6, f3, 0.3f));
                path.lineTo(x(f5, f3, 0.38f), y(f6, f3, 0.14f));
                path.lineTo(x(f5, f3, 0.62f), y(f6, f3, 0.14f));
                path.lineTo(x(f5, f3, 0.68f), y(f6, f3, 0.3f));
                canvas.drawPath(path, paint);
                float f39 = 0.08f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.3f), x(f5, f3, 0.92f), y(f6, f3, 0.88f)), f39, f39, paint);
                canvas.drawCircle(f, y(f6, f3, 0.59f), 0.17f * f3, paint);
                canvas.drawCircle(f, y(f6, f3, 0.59f), f39, paint);
                dot(canvas, paint, x(f5, f3, 0.8f), y(f6, f3, 0.42f), 0.04f * f3);
                break;
            case 16:
                float f40 = 0.06f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.06f), y(f6, f3, 0.3f), x(f5, f3, 0.8f), y(f6, f3, 0.7f)), f40, f40, paint);
                canvas.drawLine(x(f5, f3, 0.9f), y(f6, f3, 0.42f), x(f5, f3, 0.9f), y(f6, f3, 0.58f), paint);
                canvas.drawLine(x(f5, f3, 0.24f), y(f6, f3, 0.42f), x(f5, f3, 0.24f), y(f6, f3, 0.58f), paint);
                canvas.drawLine(x(f5, f3, 0.4f), y(f6, f3, 0.42f), x(f5, f3, 0.4f), y(f6, f3, 0.58f), paint);
                break;
            case 17:
                path.moveTo(x(f5, f3, 0.08f), y(f6, f3, 0.82f));
                path.lineTo(x(f5, f3, 0.08f), y(f6, f3, 0.24f));
                path.lineTo(x(f5, f3, 0.38f), y(f6, f3, 0.24f));
                path.lineTo(x(f5, f3, 0.48f), y(f6, f3, 0.36f));
                path.lineTo(x(f5, f3, 0.92f), y(f6, f3, 0.36f));
                path.lineTo(x(f5, f3, 0.92f), y(f6, f3, 0.82f));
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawLine(x(f5, f3, 0.08f), y(f6, f3, 0.48f), x(f5, f3, 0.92f), y(f6, f3, 0.48f), paint);
                break;
            case 18:
                float f41 = 0.07f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.22f), x(f5, f3, 0.92f), y(f6, f3, 0.8f)), f41, f41, paint);
                path.moveTo(x(f5, f3, 0.1f), y(f6, f3, 0.26f));
                path.lineTo(x(f5, f3, 0.5f), y(f6, f3, 0.58f));
                path.lineTo(x(f5, f3, 0.9f), y(f6, f3, 0.26f));
                canvas.drawPath(path, paint);
                break;
            case 19:
                canvas.drawCircle(x(f5, f3, 0.5f), y(f6, f3, 0.32f), 0.17f * f3, paint);
                canvas.drawArc(rect(x(f5, f3, 0.14f), y(f6, f3, 0.52f), x(f5, f3, 0.86f), y(f6, f3, 1.06f)), 180.0f, 180.0f, false, paint);
                break;
            case 20:
                path.moveTo(x(f5, f3, 0.24f), y(f6, f3, 0.18f));
                path.lineTo(x(f5, f3, 0.38f), y(f6, f3, 0.14f));
                path.lineTo(x(f5, f3, 0.46f), y(f6, f3, 0.3f));
                path.lineTo(x(f5, f3, 0.34f), y(f6, f3, 0.38f));
                path.lineTo(x(f5, f3, 0.6f), y(f6, f3, 0.64f));
                path.lineTo(x(f5, f3, 0.72f), y(f6, f3, 0.56f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.66f));
                path.lineTo(x(f5, f3, 0.82f), y(f6, f3, 0.8f));
                path.lineTo(x(f5, f3, 0.66f), y(f6, f3, 0.88f));
                path.lineTo(x(f5, f3, 0.56f), y(f6, f3, 0.78f));
                path.lineTo(x(f5, f3, 0.28f), y(f6, f3, 0.5f));
                path.lineTo(x(f5, f3, 0.18f), y(f6, f3, 0.34f));
                path.close();
                canvas.drawPath(path, paint);
                break;
            case 21:
                path.moveTo(x(f5, f3, 0.3f), y(f6, f3, 0.72f));
                path.lineTo(x(f5, f3, 0.62f), y(f6, f3, 0.22f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.18f));
                path.lineTo(x(f5, f3, 0.84f), y(f6, f3, 0.36f));
                path.lineTo(x(f5, f3, 0.44f), y(f6, f3, 0.82f));
                path.lineTo(x(f5, f3, 0.18f), y(f6, f3, 0.84f));
                path.close();
                canvas.drawPath(path, paint);
                break;
            case 22:
                float f42 = 0.07f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.22f), x(f5, f3, 0.92f), y(f6, f3, 0.8f)), f42, f42, paint);
                canvas.drawLine(x(f5, f3, 0.24f), y(f6, f3, 0.42f), x(f5, f3, 0.76f), y(f6, f3, 0.42f), paint);
                canvas.drawLine(x(f5, f3, 0.24f), y(f6, f3, 0.6f), x(f5, f3, 0.62f), y(f6, f3, 0.6f), paint);
                break;
            case 23:
                canvas.drawCircle(x(f5, f3, 0.36f), y(f6, f3, 0.32f), 0.14f * f3, paint);
                canvas.drawArc(rect(x(f5, f3, 0.08f), y(f6, f3, 0.52f), x(f5, f3, 0.64f), y(f6, f3, 1.02f)), 180.0f, 180.0f, false, paint);
                canvas.drawCircle(x(f5, f3, 0.68f), y(f6, f3, 0.38f), 0.11f * f3, paint);
                canvas.drawArc(rect(x(f5, f3, 0.46f), y(f6, f3, 0.58f), x(f5, f3, 0.92f), y(f6, f3, 1.04f)), 180.0f, 180.0f, false, paint);
                break;
            case 24:
                canvas.drawCircle(f, y(f6, f3, 0.34f), 0.22f * f3, paint);
                path.moveTo(x(f5, f3, 0.3f), y(f6, f3, 0.42f));
                path.lineTo(x(f5, f3, 0.5f), y(f6, f3, 0.92f));
                path.lineTo(x(f5, f3, 0.7f), y(f6, f3, 0.42f));
                canvas.drawPath(path, paint);
                dot(canvas, paint, f, y(f6, f3, 0.34f), 0.07f * f3);
                break;
            case 25:
                canvas.drawCircle(x(f5, f3, 0.42f), y(f6, f3, 0.42f), f3 * 0.3f, paint);
                canvas.drawLine(x(f5, f3, 0.64f), y(f6, f3, 0.64f), x(f5, f3, 0.9f), y(f6, f3, 0.9f), paint);
                break;
            case 26:
                canvas.drawCircle(f, f2, 0.4f * f3, paint);
                canvas.drawLine(x(f5, f3, 0.34f), y(f6, f3, 0.34f), x(f5, f3, 0.66f), y(f6, f3, 0.66f), paint);
                canvas.drawLine(x(f5, f3, 0.66f), y(f6, f3, 0.34f), x(f5, f3, 0.34f), y(f6, f3, 0.66f), paint);
                break;
            case 27:
                canvas.drawCircle(x(f5, f3, 0.32f), y(f6, f3, 0.38f), f3 * 0.2f, paint);
                canvas.drawLine(x(f5, f3, 0.46f), y(f6, f3, 0.52f), x(f5, f3, 0.86f), y(f6, f3, 0.86f), paint);
                canvas.drawLine(x(f5, f3, 0.68f), y(f6, f3, 0.68f), x(f5, f3, 0.68f), y(f6, f3, 0.86f), paint);
                canvas.drawLine(x(f5, f3, 0.84f), y(f6, f3, 0.84f), x(f5, f3, 0.84f), y(f6, f3, 0.96f), paint);
                break;
            case 28:
                float f43 = 0.08f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.1f), y(f6, f3, 0.16f), x(f5, f3, 0.9f), y(f6, f3, 0.84f)), f43, f43, paint);
                path.moveTo(x(f5, f3, 0.24f), y(f6, f3, 0.36f));
                path.lineTo(x(f5, f3, 0.42f), y(f6, f3, 0.5f));
                path.lineTo(x(f5, f3, 0.24f), y(f6, f3, 0.64f));
                canvas.drawPath(path, paint);
                canvas.drawLine(x(f5, f3, 0.5f), y(f6, f3, 0.66f), x(f5, f3, 0.72f), y(f6, f3, 0.66f), paint);
                break;
            case 29:
                canvas.drawLine(f, y(f6, f3, 0.12f), f, y(f6, f3, 0.62f), paint);
                path.moveTo(x(f5, f3, 0.3f), y(f6, f3, 0.44f));
                path.lineTo(f, y(f6, f3, 0.66f));
                path.lineTo(x(f5, f3, 0.7f), y(f6, f3, 0.44f));
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(x(f5, f3, 0.14f), y(f6, f3, 0.74f));
                path.lineTo(x(f5, f3, 0.14f), y(f6, f3, 0.88f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.88f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.74f));
                canvas.drawPath(path, paint);
                break;
            case 30:
                float f44 = 0.06f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.18f), y(f6, f3, 0.3f), x(f5, f3, 0.82f), y(f6, f3, 0.88f)), f44, f44, paint);
                canvas.drawArc(rect(x(f5, f3, 0.38f), y(f6, f3, 0.12f), x(f5, f3, 0.62f), y(f6, f3, 0.36f)), 180.0f, 180.0f, false, paint);
                canvas.drawCircle(f, y(f6, f3, 0.59f), 0.09f * f3, paint);
                break;
            case 31:
                path.moveTo(f, y(f6, f3, 0.12f));
                path.lineTo(x(f5, f3, 0.9f), y(f6, f3, 0.34f));
                path.lineTo(f, y(f6, f3, 0.56f));
                path.lineTo(x(f5, f3, 0.1f), y(f6, f3, 0.34f));
                path.close();
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(x(f5, f3, 0.14f), y(f6, f3, 0.56f));
                path.lineTo(f, y(f6, f3, 0.76f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.56f));
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(x(f5, f3, 0.14f), y(f6, f3, 0.72f));
                path.lineTo(f, y(f6, f3, 0.92f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.72f));
                canvas.drawPath(path, paint);
                break;
            case 32:
                canvas.drawLine(f, y(f6, f3, 0.34f), x(f5, f3, 0.28f), y(f6, f3, 0.9f), paint);
                canvas.drawLine(f, y(f6, f3, 0.34f), x(f5, f3, 0.72f), y(f6, f3, 0.9f), paint);
                canvas.drawLine(x(f5, f3, 0.38f), y(f6, f3, 0.64f), x(f5, f3, 0.62f), y(f6, f3, 0.64f), paint);
                dot(canvas, paint, f, y(f6, f3, 0.3f), 0.05f * f3);
                canvas.drawArc(rect(x(f5, f3, 0.28f), y(f6, f3, 0.08f), x(f5, f3, 0.72f), y(f6, f3, 0.52f)), 200.0f, 140.0f, false, paint);
                canvas.drawArc(rect(x(f5, f3, 0.14f), y(f6, f3, 0.02f), x(f5, f3, 0.86f), y(f6, f3, 0.58f)), 205.0f, 130.0f, false, paint);
                break;
            case 33:
                float f45 = 0.06f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.3f), y(f6, f3, 0.3f), x(f5, f3, 0.7f), y(f6, f3, 0.7f)), f45, f45, paint);
                float f46 = 0.13f * f3;
                canvas.drawCircle(x(f5, f3, 0.24f), y(f6, f3, 0.24f), f46, paint);
                canvas.drawCircle(x(f5, f3, 0.76f), y(f6, f3, 0.24f), f46, paint);
                canvas.drawCircle(x(f5, f3, 0.24f), y(f6, f3, 0.76f), f46, paint);
                canvas.drawCircle(x(f5, f3, 0.76f), y(f6, f3, 0.76f), f46, paint);
                break;
            case 34:
                path.moveTo(x(f5, f3, 0.34f), y(f6, f3, 0.24f));
                path.lineTo(x(f5, f3, 0.9f), y(f6, f3, 0.24f));
                path.lineTo(x(f5, f3, 0.9f), y(f6, f3, 0.76f));
                path.lineTo(x(f5, f3, 0.34f), y(f6, f3, 0.76f));
                path.lineTo(x(f5, f3, 0.1f), y(f6, f3, 0.5f));
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawLine(x(f5, f3, 0.52f), y(f6, f3, 0.38f), x(f5, f3, 0.74f), y(f6, f3, 0.62f), paint);
                canvas.drawLine(x(f5, f3, 0.74f), y(f6, f3, 0.38f), x(f5, f3, 0.52f), y(f6, f3, 0.62f), paint);
                break;
            case 35:
                canvas.drawCircle(x(f5, f3, 0.42f), y(f6, f3, 0.34f), f3 * 0.2f, paint);
                canvas.drawArc(rect(x(f5, f3, 0.08f), y(f6, f3, 0.56f), x(f5, f3, 0.76f), y(f6, f3, 1.08f)), 180.0f, 180.0f, false, paint);
                canvas.drawLine(x(f5, f3, 0.78f), y(f6, f3, 0.62f), x(f5, f3, 0.78f), y(f6, f3, 0.92f), paint);
                canvas.drawLine(x(f5, f3, 0.63f), y(f6, f3, 0.77f), x(f5, f3, 0.93f), y(f6, f3, 0.77f), paint);
                break;
            case 36:
                float f47 = 0.1f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.2f), x(f5, f3, 0.92f), y(f6, f3, 0.8f)), f47, f47, paint);
                path.moveTo(x(f5, f3, 0.42f), y(f6, f3, 0.36f));
                path.lineTo(x(f5, f3, 0.66f), y(f6, f3, 0.5f));
                path.lineTo(x(f5, f3, 0.42f), y(f6, f3, 0.64f));
                path.close();
                canvas.drawPath(path, paint);
                break;
            case 37:
                canvas.drawLine(x(f5, f3, 0.38f), y(f6, f3, 0.72f), x(f5, f3, 0.38f), y(f6, f3, 0.24f), paint);
                canvas.drawLine(x(f5, f3, 0.74f), y(f6, f3, 0.64f), x(f5, f3, 0.74f), y(f6, f3, 0.16f), paint);
                canvas.drawLine(x(f5, f3, 0.38f), y(f6, f3, 0.24f), x(f5, f3, 0.74f), y(f6, f3, 0.16f), paint);
                float f48 = 0.11f * f3;
                canvas.drawCircle(x(f5, f3, 0.3f), y(f6, f3, 0.76f), f48, paint);
                canvas.drawCircle(x(f5, f3, 0.66f), y(f6, f3, 0.68f), f48, paint);
                break;
            case 38:
                float f49 = 0.22f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.08f), y(f6, f3, 0.3f), x(f5, f3, 0.92f), y(f6, f3, 0.74f)), f49, f49, paint);
                canvas.drawLine(x(f5, f3, 0.3f), y(f6, f3, 0.42f), x(f5, f3, 0.3f), y(f6, f3, 0.62f), paint);
                canvas.drawLine(x(f5, f3, 0.2f), y(f6, f3, 0.52f), x(f5, f3, 0.4f), y(f6, f3, 0.52f), paint);
                float f50 = 0.045f * f3;
                dot(canvas, paint, x(f5, f3, 0.68f), y(f6, f3, 0.44f), f50);
                dot(canvas, paint, x(f5, f3, 0.8f), y(f6, f3, 0.58f), f50);
                break;
            case 39:
                path.moveTo(f, y(f6, f3, 0.26f));
                path.lineTo(f, y(f6, f3, 0.82f));
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(f, y(f6, f3, 0.26f));
                path.quadTo(x(f5, f3, 0.3f), y(f6, f3, 0.14f), x(f5, f3, 0.12f), y(f6, f3, 0.22f));
                path.lineTo(x(f5, f3, 0.12f), y(f6, f3, 0.78f));
                path.quadTo(x(f5, f3, 0.3f), y(f6, f3, 0.7f), f, y(f6, f3, 0.82f));
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(f, y(f6, f3, 0.26f));
                path.quadTo(x(f5, f3, 0.7f), y(f6, f3, 0.14f), x(f5, f3, 0.88f), y(f6, f3, 0.22f));
                path.lineTo(x(f5, f3, 0.88f), y(f6, f3, 0.78f));
                path.quadTo(x(f5, f3, 0.7f), y(f6, f3, 0.7f), f, y(f6, f3, 0.82f));
                canvas.drawPath(path, paint);
                break;
            case 40:
                path.moveTo(x(f5, f3, 0.2f), y(f6, f3, 0.34f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.34f));
                path.lineTo(x(f5, f3, 0.86f), y(f6, f3, 0.88f));
                path.lineTo(x(f5, f3, 0.14f), y(f6, f3, 0.88f));
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawArc(rect(x(f5, f3, 0.34f), y(f6, f3, 0.12f), x(f5, f3, 0.66f), y(f6, f3, 0.48f)), 180.0f, 180.0f, false, paint);
                break;
            case 41:
                path.moveTo(f, y(f6, f3, 0.86f));
                path.cubicTo(x(f5, f3, 0.1f), y(f6, f3, 0.58f), x(f5, f3, 0.14f), y(f6, f3, 0.2f), x(f5, f3, 0.34f), y(f6, f3, 0.2f));
                path.cubicTo(x(f5, f3, 0.44f), y(f6, f3, 0.2f), f, y(f6, f3, 0.3f), f, y(f6, f3, 0.38f));
                path.cubicTo(f, y(f6, f3, 0.3f), x(f5, f3, 0.56f), y(f6, f3, 0.2f), x(f5, f3, 0.66f), y(f6, f3, 0.2f));
                path.cubicTo(x(f5, f3, 0.86f), y(f6, f3, 0.2f), x(f5, f3, 0.9f), y(f6, f3, 0.58f), f, y(f6, f3, 0.86f));
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(x(f5, f3, 0.28f), y(f6, f3, 0.52f));
                path.lineTo(x(f5, f3, 0.44f), y(f6, f3, 0.52f));
                path.lineTo(x(f5, f3, 0.52f), y(f6, f3, 0.38f));
                path.lineTo(x(f5, f3, 0.6f), y(f6, f3, 0.62f));
                path.lineTo(x(f5, f3, 0.66f), y(f6, f3, 0.52f));
                path.lineTo(x(f5, f3, 0.74f), y(f6, f3, 0.52f));
                canvas.drawPath(path, paint);
                break;
            case 42:
                path.moveTo(x(f5, f3, 0.08f), y(f6, f3, 0.36f));
                path.lineTo(f, y(f6, f3, 0.12f));
                path.lineTo(x(f5, f3, 0.92f), y(f6, f3, 0.36f));
                path.close();
                canvas.drawPath(path, paint);
                float[] fArr = {0.24f, 0.42f, 0.58f, 0.76f};
                int i4 = 0;
                while (i4 < 4) {
                    float f51 = fArr[i4];
                    canvas.drawLine(x(f5, f3, f51), y(f6, f3, 0.48f), x(f5, f3, f51), y(f6, f3, 0.74f), paint);
                    i4++;
                    f7 = f7;
                }
                float f52 = f7;
                canvas.drawLine(x(f5, f3, 0.12f), y(f6, f3, f52), x(f5, f3, 0.88f), y(f6, f3, f52), paint);
                break;
            case 43:
                canvas.drawCircle(x(f5, f3, 0.34f), y(f6, f3, 0.34f), 0.16f * f3, paint);
                canvas.drawArc(rect(x(f5, f3, 0.3f), y(f6, f3, 0.44f), x(f5, f3, 0.66f), y(f6, f3, 0.8f)), 90.0f, 180.0f, false, paint);
                canvas.drawArc(rect(x(f5, f3, 0.48f), y(f6, f3, 0.38f), x(f5, f3, 0.88f), y(f6, f3, 0.8f)), 270.0f, 180.0f, false, paint);
                canvas.drawLine(x(f5, f3, 0.48f), y(f6, f3, 0.8f), x(f5, f3, 0.68f), y(f6, f3, 0.8f), paint);
                break;
            case 44:
                float f53 = 0.05f * f3;
                canvas.drawRoundRect(rect(x(f5, f3, 0.14f), y(f6, f3, 0.12f), x(f5, f3, 0.78f), y(f6, f3, 0.88f)), f53, f53, paint);
                canvas.drawLine(x(f5, f3, 0.78f), y(f6, f3, 0.3f), x(f5, f3, 0.9f), y(f6, f3, 0.3f), paint);
                canvas.drawLine(x(f5, f3, 0.9f), y(f6, f3, 0.3f), x(f5, f3, 0.9f), y(f6, f3, 0.8f), paint);
                canvas.drawArc(rect(x(f5, f3, 0.78f), y(f6, f3, 0.68f), x(f5, f3, 0.9f), y(f6, f3, 0.88f)), SkyCycle.ICE_SOLID_C, 180.0f, false, paint);
                canvas.drawLine(x(f5, f3, 0.26f), y(f6, f3, 0.3f), x(f5, f3, 0.66f), y(f6, f3, 0.3f), paint);
                canvas.drawLine(x(f5, f3, 0.26f), y(f6, f3, 0.48f), x(f5, f3, 0.66f), y(f6, f3, 0.48f), paint);
                canvas.drawLine(x(f5, f3, 0.26f), y(f6, f3, 0.64f), x(f5, f3, 0.52f), y(f6, f3, 0.64f), paint);
                break;
            case 45:
                path.moveTo(x(f5, f3, 0.24f), y(f6, f3, 0.1f));
                path.lineTo(x(f5, f3, 0.62f), y(f6, f3, 0.1f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.28f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.9f));
                path.lineTo(x(f5, f3, 0.24f), y(f6, f3, 0.9f));
                path.close();
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(x(f5, f3, 0.62f), y(f6, f3, 0.1f));
                path.lineTo(x(f5, f3, 0.62f), y(f6, f3, 0.28f));
                path.lineTo(x(f5, f3, 0.8f), y(f6, f3, 0.28f));
                canvas.drawPath(path, paint);
                canvas.drawLine(x(f5, f3, 0.36f), y(f6, f3, 0.46f), x(f5, f3, 0.68f), y(f6, f3, 0.46f), paint);
                canvas.drawLine(x(f5, f3, 0.36f), y(f6, f3, 0.62f), x(f5, f3, 0.68f), y(f6, f3, 0.62f), paint);
                canvas.drawLine(x(f5, f3, 0.36f), y(f6, f3, 0.78f), x(f5, f3, 0.56f), y(f6, f3, 0.78f), paint);
                break;
        }
    }

    private static void dot(Canvas canvas, Paint paint, float f, float f2, float f3) {
        Paint.Style style = paint.getStyle();
        paint.setStyle(Paint.Style.FILL);
        canvas.drawCircle(f, f2, f3, paint);
        paint.setStyle(style);
    }

    private static float x(float f, float f2, float f3) {
        return f + (f2 * f3);
    }

    private static float y(float f, float f2, float f3) {
        return f + (f2 * f3);
    }
}
