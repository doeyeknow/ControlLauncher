/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import org.apache.commons.compress.harmony.unpack200.bytecode.ConstantPoolEntry;

public final class SceneToast {
    private static Toast current;

    private SceneToast() {
    }

    public static void show(Context context, String str, String str2, String str3) {
        try {
            if (current != null) {
                current.cancel();
            }
            int iDp = Ui.dp(context, 18.0f);
            LinearLayout linearLayout = new LinearLayout(context);
            linearLayout.setOrientation(0);
            linearLayout.setGravity(16);
            linearLayout.setPadding(iDp, Ui.dp(context, 14.0f), iDp, Ui.dp(context, 14.0f));
            GradientDrawable gradientDrawable = new GradientDrawable();
            gradientDrawable.setColor(-434494932);
            gradientDrawable.setCornerRadius(Ui.dp(context, 20.0f));
            linearLayout.setBackground(gradientDrawable);
            ImageView imageView = new ImageView(context);
            int iDp2 = Ui.dp(context, 44.0f);
            imageView.setImageBitmap(drawIcon(str, iDp2));
            linearLayout.addView(imageView, new LinearLayout.LayoutParams(iDp2, iDp2));
            LinearLayout linearLayout2 = new LinearLayout(context);
            linearLayout2.setOrientation(1);
            linearLayout2.setPadding(Ui.dp(context, 14.0f), 0, 0, 0);
            TextView textView = new TextView(context);
            textView.setText(str2);
            textView.setTextColor(-1);
            textView.setTextSize(30.0f);
            textView.setTypeface(Typeface.DEFAULT_BOLD);
            linearLayout2.addView(textView);
            TextView textView2 = new TextView(context);
            textView2.setText(str3);
            textView2.setTextColor(-3681570);
            textView2.setTextSize(13.0f);
            linearLayout2.addView(textView2);
            linearLayout.addView(linearLayout2);
            Toast toast = new Toast(context);
            toast.setView(linearLayout);
            toast.setGravity(17, 0, 0);
            toast.setDuration(0);
            current = toast;
            toast.show();
        } catch (Throwable th) {
        }
    }

    public static void showRefreshed(Context context) {
        String str;
        try {
            float fBatteryLevel = SceneStats.batteryLevel();
            if (Float.isNaN(fBatteryLevel)) {
                str = "";
            } else {
                str = " · Battery " + Math.round(fBatteryLevel * 100.0f) + "%";
            }
            Toast toastMakeText = Toast.makeText(context, "Scene stats refreshed" + str, 0);
            toastMakeText.setGravity(81, 0, Ui.dp(context, 72.0f));
            toastMakeText.show();
        } catch (Throwable th) {
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code duplicated, block: B:66:0x010f  */
    private static Bitmap drawIcon(String str, int i) {
        Bitmap bitmapCreateBitmap = Bitmap.createBitmap(i, i, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmapCreateBitmap);
        byte b = 1;
        Paint paint = new Paint(1);
        paint.setColor(-1);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float f = i / 44.0f;
        String str2 = str == null ? "" : str;
        int i2 = 0;
        switch (str2.hashCode()) {
            case -1357518626:
                if (!str2.equals(SceneStats.EL_CLOUDS)) {
                    b = -1;
                } else {
                    b = 10;
                }
                break;
            case -1196074707:
                if (!str2.equals(SceneStats.CLOUD_COVER)) {
                    b = -1;
                } else {
                    b = 9;
                }
                break;
            case -1172739642:
                if (!str2.equals(SceneStats.EL_WILDLIFE)) {
                    b = -1;
                } else {
                    b = 18;
                }
                break;
            case -902467928:
                if (!str2.equals(SceneStats.SIGNAL)) {
                    b = -1;
                }
                break;
            case -765800072:
                if (!str2.equals(SceneStats.EL_FLOWERS)) {
                    b = -1;
                } else {
                    b = 16;
                }
                break;
            case -331239923:
                if (!str2.equals(SceneStats.BATTERY)) {
                    b = -1;
                } else {
                    b = 0;
                }
                break;
            case 3029410:
                if (!str2.equals(SceneStats.EL_BODY)) {
                    b = -1;
                } else {
                    b = 8;
                }
                break;
            case 3314063:
                if (!str2.equals(SceneStats.EL_LAKE)) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_NameAndType;
                }
                break;
            case 98615734:
                if (!str2.equals(SceneStats.EL_GRASS)) {
                    b = -1;
                } else {
                    b = ConstantPoolEntry.CP_InterfaceMethodref;
                }
                break;
            case 109757537:
                if (!str2.equals(SceneStats.EL_STARS)) {
                    b = -1;
                } else {
                    b = 17;
                }
                break;
            case 110624917:
                if (!str2.equals(SceneStats.EL_TREES)) {
                    b = -1;
                } else {
                    b = 15;
                }
                break;
            case 321701236:
                if (!str2.equals(SceneStats.TEMPERATURE)) {
                    b = -1;
                } else {
                    b = 2;
                }
                break;
            case 457455494:
                if (!str2.equals(SceneStats.EL_MOUNTAINS)) {
                    b = -1;
                } else {
                    b = 14;
                }
                break;
            case 727602918:
                if (!str2.equals(SceneStats.TIME_OF_DAY)) {
                    b = -1;
                } else {
                    b = 7;
                }
                break;
            case 897049008:
                if (!str2.equals(SceneStats.STORAGE_FREE)) {
                    b = -1;
                } else {
                    b = 6;
                }
                break;
            case 897496833:
                if (!str2.equals(SceneStats.STORAGE_USED)) {
                    b = -1;
                } else {
                    b = 5;
                }
                break;
            case 1209143363:
                if (!str2.equals(SceneStats.EL_RIPPLES)) {
                    b = -1;
                } else {
                    b = 13;
                }
                break;
            case 1418398442:
                if (!str2.equals(SceneStats.MEMORY_FREE)) {
                    b = -1;
                } else {
                    b = 4;
                }
                break;
            case 1418846267:
                if (!str2.equals(SceneStats.MEMORY_USED)) {
                    b = -1;
                } else {
                    b = 3;
                }
                break;
            default:
                b = -1;
                break;
        }
        switch (b) {
            case 0:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3.0f * f);
                float f2 = f * 4.0f;
                canvas.drawRoundRect(f * 6.0f, f * 14.0f, f * 34.0f, f * 30.0f, f2, f2, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRect(f * 36.0f, f * 19.0f, f * 40.0f, f * 25.0f, paint);
                canvas.drawRect(f * 9.0f, f * 17.0f, f * 24.0f, f * 27.0f, paint);
                return bitmapCreateBitmap;
            case 1:
                while (i2 < 4) {
                    int i3 = i2 * 9;
                    float f3 = f * 38.0f;
                    float f4 = f * 2.0f;
                    canvas.drawRoundRect((i3 + 7) * f, f3 - (((i2 * 7) + 8) * f), (i3 + 13) * f, f3, f4, f4, paint);
                    i2++;
                }
                return bitmapCreateBitmap;
            case 2:
                paint.setStyle(Paint.Style.STROKE);
                float f5 = f * 3.5f;
                paint.setStrokeWidth(f5);
                float f6 = f * 22.0f;
                canvas.drawLine(f6, f * 6.0f, f6, f * 30.0f, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(f6, 34.0f * f, f * 7.0f, paint);
                canvas.drawCircle(f6, f6, f5, paint);
                return bitmapCreateBitmap;
            case 3:
            case 4:
                paint.setStyle(Paint.Style.STROKE);
                float f7 = f * 3.0f;
                paint.setStrokeWidth(f7);
                float f8 = 12.0f * f;
                float f9 = f * 32.0f;
                canvas.drawRoundRect(f8, f8, f9, f9, f7, f7, paint);
                paint.setStyle(Paint.Style.FILL);
                while (i2 < 3) {
                    int i4 = i2 * 7;
                    float f10 = (i4 + 15) * f;
                    float f11 = f * 5.0f;
                    float f12 = (i4 + 18) * f;
                    canvas.drawRect(f10, f11, f12, f8, paint);
                    float f13 = f * 39.0f;
                    canvas.drawRect(f10, f9, f12, f13, paint);
                    canvas.drawRect(f11, f10, f8, f12, paint);
                    canvas.drawRect(f9, f10, f13, f12, paint);
                    i2++;
                }
                float f14 = f * 22.0f;
                canvas.drawCircle(f14, f14, f * 4.0f, paint);
                return bitmapCreateBitmap;
            case 5:
            case 6:
                paint.setStyle(Paint.Style.STROKE);
                float f15 = f * 3.0f;
                paint.setStrokeWidth(f15);
                float f16 = f * 4.0f;
                canvas.drawRoundRect(f * 6.0f, f * 12.0f, f * 38.0f, f * 32.0f, f16, f16, paint);
                paint.setStyle(Paint.Style.FILL);
                float f17 = f * 22.0f;
                canvas.drawCircle(31.0f * f, f17, f15, paint);
                float f18 = f * 11.0f;
                canvas.drawRect(f18, f * 19.0f, f17, f17, paint);
                canvas.drawRect(f18, f * 25.0f, f * 18.0f, f * 28.0f, paint);
                return bitmapCreateBitmap;
            case 7:
            case 8:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(f * 3.5f);
                float f19 = f * 22.0f;
                canvas.drawCircle(f19, f19, 15.0f * f, paint);
                canvas.drawLine(f19, f19, f19, f * 12.0f, paint);
                canvas.drawLine(f19, f19, f * 29.0f, f * 26.0f, paint);
                return bitmapCreateBitmap;
            case 9:
            case 10:
                float f20 = f * 34.0f;
                canvas.drawOval(f * 6.0f, f * 20.0f, f * 30.0f, f20, paint);
                canvas.drawOval(f * 16.0f, f * 12.0f, f * 38.0f, f20, paint);
                return bitmapCreateBitmap;
            case 11:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(f * 3.5f);
                while (i2 < 5) {
                    float f21 = ((i2 * 7) + 9) * f;
                    Path path = new Path();
                    path.moveTo(f21, f * 40.0f);
                    path.quadTo(f21 - (2.0f * f), f * 22.0f, f21 + ((i2 - 2) * 3 * f), 8.0f * f);
                    canvas.drawPath(path, paint);
                    i2++;
                }
                return bitmapCreateBitmap;
            case 12:
            case 13:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(f * 3.5f);
                while (i2 < 3) {
                    Path path2 = new Path();
                    float f22 = ((i2 * 9) + 16) * f;
                    path2.moveTo(f * 5.0f, f22);
                    float f23 = f * 6.0f;
                    path2.quadTo(13.0f * f, f22 - f23, f * 22.0f, f22);
                    path2.quadTo(f * 31.0f, f23 + f22, 39.0f * f, f22);
                    canvas.drawPath(path2, paint);
                    i2++;
                }
                return bitmapCreateBitmap;
            case 14:
                Path path3 = new Path();
                float f24 = f * 38.0f;
                path3.moveTo(f * 4.0f, f24);
                float f25 = f * 17.0f;
                path3.lineTo(f25, f * 12.0f);
                path3.lineTo(f * 25.0f, 26.0f * f);
                path3.lineTo(31.0f * f, f25);
                path3.lineTo(f * 41.0f, f24);
                path3.close();
                canvas.drawPath(path3, paint);
                return bitmapCreateBitmap;
            case 15:
                Path path4 = new Path();
                path4.moveTo(f * 22.0f, f * 4.0f);
                float f26 = f * 34.0f;
                float f27 = f * 24.0f;
                path4.lineTo(f26, f27);
                path4.lineTo(27.0f * f, f27);
                path4.lineTo(36.0f * f, f26);
                path4.lineTo(8.0f * f, f26);
                path4.lineTo(f * 17.0f, f27);
                path4.lineTo(10.0f * f, f27);
                path4.close();
                canvas.drawPath(path4, paint);
                canvas.drawRect(f * 20.0f, f26, f27, f * 41.0f, paint);
                return bitmapCreateBitmap;
            case 16:
                while (i2 < 5) {
                    double d = (((((double) i2) * 3.141592653589793d) * 2.0d) / 5.0d) - 1.5707963267948966d;
                    canvas.drawCircle((f * 22.0f) + (((float) Math.cos(d)) * 10.0f * f), (f * 20.0f) + (((float) Math.sin(d)) * 10.0f * f), 7.0f * f, paint);
                    i2++;
                }
                paint.setColor(-8054);
                canvas.drawCircle(f * 22.0f, 20.0f * f, f * 5.0f, paint);
                return bitmapCreateBitmap;
            case 17:
                Path path5 = new Path();
                while (i2 < 10) {
                    double d2 = ((((double) i2) * 3.141592653589793d) / 5.0d) - 1.5707963267948966d;
                    float f28 = (i2 % 2 == 0 ? 17 : 7) * f;
                    float f29 = f * 22.0f;
                    float fCos = (((float) Math.cos(d2)) * f28) + f29;
                    float fSin = f29 + (((float) Math.sin(d2)) * f28);
                    if (i2 == 0) {
                        path5.moveTo(fCos, fSin);
                    } else {
                        path5.lineTo(fCos, fSin);
                    }
                    i2++;
                }
                path5.close();
                canvas.drawPath(path5, paint);
                return bitmapCreateBitmap;
            case 18:
                Path path6 = new Path();
                float f30 = f * 5.0f;
                float f31 = 26.0f * f;
                path6.moveTo(f30, f31);
                float f32 = 14.0f * f;
                float f33 = 24.0f * f;
                path6.quadTo(16.0f * f, f32, 23.0f * f, f33);
                float f34 = 30.0f * f;
                path6.quadTo(f34, f32, f * 40.0f, f * 22.0f);
                path6.quadTo(f34, f33, f33, f34);
                path6.quadTo(f * 15.0f, f34, f30, f31);
                path6.close();
                canvas.drawPath(path6, paint);
                return bitmapCreateBitmap;
            default:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(f * 3.5f);
                float f35 = f * 22.0f;
                canvas.drawCircle(f35, f35, 14.0f * f, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(f35, f35, f * 4.0f, paint);
                return bitmapCreateBitmap;
        }
    }
}
