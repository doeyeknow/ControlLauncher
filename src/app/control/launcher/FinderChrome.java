/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class FinderChrome {
    public static final int ICON_APP = 6;
    public static final int ICON_ARCHIVE = 5;
    public static final int ICON_AUDIO = 3;
    public static final int ICON_DOC = 1;
    public static final int ICON_FOLDER = 0;
    public static final int ICON_IMAGE = 2;
    public static final int ICON_TEXT = 7;
    public static final int ICON_VIDEO = 4;
    public static final String SORT_DATE = "date";
    public static final String SORT_NAME = "name";
    public static final String SORT_SIZE = "size";
    public static final String SORT_TYPE = "type";
    public static final String VIEW_COLUMN = "column";
    public static final String VIEW_COVER = "cover";
    public static final String VIEW_GALLERY = "gallery";
    public static final String VIEW_ICON = "icon";
    public static final String VIEW_LIST = "list";

    public interface ModeListener {
        void onMode(String str);
    }

    public interface SortListener {
        void onSortChanged();
    }

    private FinderChrome() {
    }

    public static String viewMode(Context context, String str, String str2) {
        String string = Prefs.get(context).getString("finder_view_" + str, str2);
        return string == null ? str2 : string;
    }

    public static void setViewMode(Context context, String str, String str2) {
        Prefs.get(context).edit().putString("finder_view_" + str, str2).apply();
    }

    public static String sortKey(Context context, String str) {
        String string = Prefs.get(context).getString("finder_sort_" + str, SORT_NAME);
        return string == null ? SORT_NAME : string;
    }

    public static boolean sortAscending(Context context, String str) {
        return Prefs.get(context).getBoolean("finder_sort_asc_" + str, true);
    }

    public static boolean grouping(Context context, String str) {
        return Prefs.get(context).getBoolean("finder_group_" + str, false);
    }

    public static void showSortMenu(final Activity activity, final String str, final SortListener sortListener) {
        String strSortKey = sortKey(activity, str);
        final boolean zSortAscending = sortAscending(activity, str);
        final boolean zGrouping = grouping(activity, str);
        final String[] strArr = {SORT_NAME, SORT_DATE, SORT_SIZE, SORT_TYPE};
        String str2 = "Sort by Name" + (SORT_NAME.equals(strSortKey) ? "  ✓" : "");
        String str3 = "Sort by Date Modified" + (SORT_DATE.equals(strSortKey) ? "  ✓" : "");
        String str4 = "Sort by Size" + (SORT_SIZE.equals(strSortKey) ? "  ✓" : "");
        String str5 = "Sort by Kind" + (SORT_TYPE.equals(strSortKey) ? "  ✓" : "");
        String str6 = zSortAscending ? "Ascending  ✓" : "Ascending";
        String str7 = zGrouping ? "Group Items  ✓" : "Group Items";
        Ui.dialogBuilder(activity).setTitle("Sort");
        CustomIcons291.showSortMenu292(activity, new String[]{str2, str3, str4, str5, str6, str7}, new DialogInterface.OnClickListener() { // from class: app.control.launcher.FinderChrome$$ExternalSyntheticLambda1
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                FinderChrome.lambda$showSortMenu$0(strArr, activity, str, zSortAscending, zGrouping, sortListener, dialogInterface, i);
            }
        });
    }

    static /* synthetic */ void lambda$showSortMenu$0(String[] strArr, Activity activity, String str, boolean z, boolean z2, SortListener sortListener, DialogInterface dialogInterface, int i) {
        if (i < strArr.length) {
            Prefs.get(activity).edit().putString("finder_sort_" + str, strArr[i]).apply();
        } else if (i == 4) {
            Prefs.get(activity).edit().putBoolean("finder_sort_asc_" + str, !z).apply();
        } else {
            Prefs.get(activity).edit().putBoolean("finder_group_" + str, !z2).apply();
        }
        if (sortListener != null) {
            sortListener.onSortChanged();
        }
    }

    public static LinearLayout trafficLights(Activity activity, Runnable runnable, Runnable runnable2, Runnable runnable3) {
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        int[] iArr = {-41129, -82898, -14104512};
        String[] strArr = {"Close window", "Minimize window", "Zoom window"};
        final Runnable[] runnableArr = {runnable, runnable2, runnable3};
        for (int i = 0; i < 3; i++) {
            final int fi = i;
            View view = new View(activity);
            int iDp = Ui.dp(activity, 13.0f);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(iDp, iDp);
            layoutParams.setMargins(0, 0, Ui.dp(activity, 8.0f), 0);
            view.setLayoutParams(layoutParams);
            view.setBackground(Ui.rounded(activity, iArr[i], 999.0f));
            view.setContentDescription(strArr[i]);
            view.setPadding(Ui.dp(activity, 6.0f), Ui.dp(activity, 6.0f), Ui.dp(activity, 6.0f), Ui.dp(activity, 6.0f));
            view.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderChrome$$ExternalSyntheticLambda2
                @Override // android.view.View.OnClickListener
                public final void onClick(View view2) {
                    FinderChrome.lambda$trafficLights$1(runnableArr, fi, view2);
                }
            });
            linearLayout.addView(view);
        }
        return linearLayout;
    }

    static /* synthetic */ void lambda$trafficLights$1(Runnable[] runnableArr, int i, View view) {
        if (runnableArr[i] != null) {
            runnableArr[i].run();
        }
    }

    public static LinearLayout titleBar(Activity activity, String str, Runnable runnable, Runnable runnable2, Runnable runnable3) {
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackgroundColor(withAlpha(Ui.PANEL, 242));
        linearLayout.setPadding(Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f), Ui.dp(activity, 12.0f), Ui.dp(activity, 8.0f));
        linearLayout.addView(trafficLights(activity, runnable, runnable2, runnable3));
        if (str == null) {
            str = "";
        }
        TextView textViewText = Ui.text(activity, str, 14.0f, Ui.TEXT);
        textViewText.setTypeface(Ui.typeface(activity, 1));
        textViewText.setGravity(17);
        textViewText.setSingleLine(true);
        textViewText.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(textViewText, new LinearLayout.LayoutParams(0, -2, 1.0f));
        linearLayout.addView(new View(activity), new LinearLayout.LayoutParams(Ui.dp(activity, 55.0f), 1));
        return linearLayout;
    }

    public static int withAlpha(int i, int i2) {
        return (i & 16777215) | (i2 << 24);
    }

    public static int sidebarColor() {
        return withAlpha(Ui.PANEL, 230);
    }

    public static int sidebarColor(
            Context context) {
        return FinderPlugin324.on(context)
                ? FinderPlugin324.SIDEBAR
                : sidebarColor();
    }

    public static TextView sidebarHeader(Context context, String str) {
        TextView textViewText = Ui.text(context, str, 11.0f, Ui.DIM);
        textViewText.setTypeface(Ui.typeface(context, 1));
        textViewText.setPadding(Ui.dp(context, 10.0f), Ui.dp(context, 14.0f), Ui.dp(context, 10.0f), Ui.dp(context, 4.0f));
        return textViewText;
    }

    public static LinearLayout sidebarRow(Context context, String str, String str2, int i, boolean z, final Runnable runnable) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(Ui.dp(context, 10.0f), Ui.dp(context, 7.0f), Ui.dp(context, 10.0f), Ui.dp(context, 7.0f));
        boolean plugin = FinderPlugin324.on(context);
        if (z) {
            linearLayout.setBackground(Ui.rounded(context, plugin ? FinderPlugin324.SIDEBAR_SEL : Ui.ACCENT, 6.0f));
        }
        TextView textViewText = Ui.text(context, str, 14.0f, z && !plugin ? Ui.ACCENT_INK : plugin ? FinderPlugin324.SELECTION : Ui.ACCENT);
        textViewText.setGravity(17);
        linearLayout.addView(CustomIcons291.sidebarPlaceView292(textViewText, context, str2, z), new LinearLayout.LayoutParams(Ui.dp(context, 22.0f), -2));
        TextView textViewText2 = Ui.text(context, str2, 14.0f, z && !plugin ? Ui.ACCENT_INK : Ui.TEXT);
        textViewText2.setSingleLine(true);
        textViewText2.setEllipsize(TextUtils.TruncateAt.END);
        linearLayout.addView(textViewText2, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (i > 0) {
            TextView textViewText3 = Ui.text(context, String.valueOf(i), 11.0f, z ? Ui.ACCENT_INK : Ui.DIM);
            textViewText3.setGravity(17);
            textViewText3.setPadding(Ui.dp(context, 6.0f), Ui.dp(context, 1.0f), Ui.dp(context, 6.0f), Ui.dp(context, 1.0f));
            textViewText3.setBackground(Ui.rounded(context, z ? withAlpha(Ui.ACCENT_INK, 51) : Ui.SURFACE2, 999.0f));
            linearLayout.addView(textViewText3);
        }
        linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderChrome$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FinderChrome.lambda$sidebarRow$2(runnable, view);
            }
        });
        return linearLayout;
    }

    static /* synthetic */ void lambda$sidebarRow$2(Runnable runnable, View view) {
        if (runnable != null) {
            runnable.run();
        }
    }

    public static LinearLayout segmented(Context context, String[][] strArr, String str, final ModeListener modeListener) {
        GradientDrawable gradientDrawableRounded;
        int i;
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setBackground(Ui.roundedStroke(context, Ui.SURFACE2, 7.0f, Ui.LINE));
        linearLayout.setPadding(Ui.dp(context, 2.0f), Ui.dp(context, 2.0f), Ui.dp(context, 2.0f), Ui.dp(context, 2.0f));
        for (String[] strArr2 : strArr) {
            boolean zEquals = strArr2[0].equals(str);
            Button button = new Button(context);
            button.setText(strArr2[1]);
            button.setAllCaps(false);
            button.setTextSize(12.0f);
            button.setMinHeight(Ui.dp(context, 30.0f));
            button.setMinWidth(0);
            button.setPadding(Ui.dp(context, 8.0f), 0, Ui.dp(context, 8.0f), 0);
            if (zEquals) {
                gradientDrawableRounded = Ui.rounded(context, Ui.SURFACE, 5.0f);
            } else {
                gradientDrawableRounded = Ui.rounded(context, 0, 5.0f);
            }
            button.setBackground(gradientDrawableRounded);
            button.setTextColor(zEquals ? Ui.TEXT : Ui.DIM);
            if (zEquals) {
                i = 1;
            } else {
                i = 0;
            }
            button.setTypeface(Ui.typeface(context, i));
            button.setContentDescription(strArr2[1] + " view");
            CustomIcons291.decorateViewModeButton292(button, context, strArr2[0]);
            final String str2 = strArr2[0];
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.FinderChrome$$ExternalSyntheticLambda3
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    FinderChrome.lambda$segmented$3(modeListener, str2, view);
                }
            });
            linearLayout.addView(button, new LinearLayout.LayoutParams(-2, -2));
        }
        return linearLayout;
    }

    static /* synthetic */ void lambda$segmented$3(ModeListener modeListener, String str, View view) {
        if (modeListener != null) {
            modeListener.onMode(str);
        }
    }

    public static Button toolbarButton(Context context, String str, String str2) {
        Button button = new Button(context);
        button.setText(str);
        button.setAllCaps(false);
        button.setTextSize(15.0f);
        button.setMinHeight(Ui.dp(context, 32.0f));
        button.setMinWidth(Ui.dp(context, 36.0f));
        button.setPadding(Ui.dp(context, 6.0f), 0, Ui.dp(context, 6.0f), 0);
        button.setBackground(Ui.roundedStroke(context, Ui.SURFACE2, 6.0f, Ui.LINE));
        button.setTextColor(Ui.TEXT);
        button.setContentDescription(str2);
        CustomIcons291.decorateToolbarButton292(button, context, str2);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.setMargins(0, 0, Ui.dp(context, 6.0f), 0);
        button.setLayoutParams(layoutParams);
        return button;
    }

    public static TextView badge(Context context, int i) {
        TextView textViewText = Ui.text(context, String.valueOf(i), 11.0f, -1);
        textViewText.setTypeface(Ui.typeface(context, 1));
        textViewText.setGravity(17);
        textViewText.setPadding(Ui.dp(context, 6.0f), Ui.dp(context, 1.0f), Ui.dp(context, 6.0f), Ui.dp(context, 1.0f));
        textViewText.setBackground(Ui.rounded(context, -50384, 999.0f));
        return textViewText;
    }

    public static class IconView extends View {
        private int badgeCount;
        private final String ext;
        private final int kind;
        private final Paint paint;
        private Bitmap thumb;

        public IconView(Context context, int i, String str) {
            super(context);
            this.paint = new Paint(1);
            this.kind = i;
            this.ext = str == null ? "" : str;
        }

        public void setThumb(Bitmap bitmap) {
            this.thumb = bitmap;
            invalidate();
        }

        public void setBadgeCount(int i) {
            this.badgeCount = i;
            invalidate();
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            if (width <= SkyCycle.ICE_SOLID_C || height <= SkyCycle.ICE_SOLID_C) {
                return;
            }
            float fMin = Math.min(width, height);
            float f = (width - fMin) / 2.0f;
            float f2 = (height - fMin) / 2.0f;
            if (this.thumb != null && this.kind != 0) {
                float f3 = 0.08f * fMin;
                float f4 = 0.92f * fMin;
                RectF rectF = new RectF(f + f3, f3 + f2, f + f4, f4 + f2);
                this.paint.setColor(-1);
                float f5 = 0.06f * fMin;
                canvas.drawRoundRect(new RectF(rectF.left - 2.0f, rectF.top - 2.0f, rectF.right + 2.0f, rectF.bottom + 2.0f), f5, f5, this.paint);
                canvas.save();
                Path path = new Path();
                float f6 = 0.05f * fMin;
                path.addRoundRect(rectF, f6, f6, Path.Direction.CW);
                canvas.clipPath(path);
                canvas.drawBitmap(this.thumb, (Rect) null, rectF, this.paint);
                canvas.restore();
            } else {
                // 3.324 dimensional style: soft
                // shadow + top highlight behind
                // folder/document artwork.
                this.paint.setStyle(Paint.Style.FILL);
                this.paint.setColor(0x33000000);
                canvas.drawRoundRect(new RectF(f + 0.08f * fMin, f2 + 0.10f * fMin, f + 0.92f * fMin, f2 + 0.94f * fMin), 0.18f * fMin, 0.18f * fMin, this.paint);
                if (this.kind == 0) {
                    drawFolder(canvas, f, f2, fMin);
                } else {
                    drawDoc(canvas, f, f2, fMin);
                }
                this.paint.setColor(0x26FFFFFF);
                canvas.drawRoundRect(new RectF(f + 0.14f * fMin, f2 + 0.08f * fMin, f + 0.86f * fMin, f2 + 0.34f * fMin), 0.12f * fMin, 0.12f * fMin, this.paint);
            }
            if (this.badgeCount > 0) {
                String strValueOf = this.badgeCount > 99 ? "99+" : String.valueOf(this.badgeCount);
                this.paint.setTextSize(0.26f * fMin);
                this.paint.setTypeface(Typeface.create(Typeface.DEFAULT, 1));
                float f7 = 0.34f * fMin;
                float f8 = f + fMin;
                RectF rectF2 = new RectF(f8 - Math.max(f7, this.paint.measureText(strValueOf) + (0.16f * fMin)), f2, f8, f2 + f7);
                this.paint.setColor(-50384);
                float f9 = f7 / 2.0f;
                BadgeDepth.drawPill(canvas, rectF2, -50384);
                this.paint.setColor(-1);
                this.paint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fontMetrics = this.paint.getFontMetrics();
                canvas.drawText(strValueOf, rectF2.centerX(), rectF2.centerY() - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), this.paint);
                this.paint.setTextAlign(Paint.Align.LEFT);
            }
        }

        private void drawFolder(Canvas canvas, float f, float f2, float f3) {
            this.paint.setColor(-10827526);
            Path path = new Path();
            float f4 = f + (0.04f * f3);
            float f5 = (0.3f * f3) + f2;
            path.moveTo(f4, f5);
            path.lineTo(f4, (0.18f * f3) + f2);
            float f6 = (0.12f * f3) + f2;
            float f7 = (0.1f * f3) + f;
            path.quadTo(f4, f6, f7, f6);
            float f8 = 0.38f * f3;
            path.lineTo(f + f8, f6);
            float f9 = (0.24f * f3) + f2;
            path.lineTo((0.48f * f3) + f, f9);
            float f10 = (0.9f * f3) + f;
            path.lineTo(f10, f9);
            float f11 = f + (0.96f * f3);
            path.quadTo(f11, f9, f11, f5);
            float f12 = (0.82f * f3) + f2;
            path.lineTo(f11, f12);
            float f13 = (0.88f * f3) + f2;
            path.quadTo(f11, f13, f10, f13);
            path.lineTo(f7, f13);
            path.quadTo(f4, f13, f4, f12);
            path.close();
            canvas.drawPath(path, this.paint);
            this.paint.setColor(-10169601);
            float f14 = f2 + (0.34f * f3);
            float f15 = f3 * 0.05f;
            canvas.drawRoundRect(new RectF(f4, f14, f11, f13), f15, f15, this.paint);
            this.paint.setColor(855638016);
            canvas.drawRect(f4, f14, f11, f2 + f8, this.paint);
        }

        private void drawDoc(Canvas canvas, float f, float f2, float f3) {
            String strSubstring;
            float f4 = 0.22f * f3;
            float f5 = f + f4;
            float f6 = f3 * 0.06f;
            float f7 = f2 + f6;
            float f8 = f + (0.78f * f3);
            float f9 = f2 + (0.94f * f3);
            float f10 = 0.16f * f3;
            Path path = new Path();
            path.moveTo(f5, f7);
            float f11 = f8 - f10;
            path.lineTo(f11, f7);
            float f12 = f10 + f7;
            path.lineTo(f8, f12);
            path.lineTo(f8, f9);
            path.lineTo(f5, f9);
            path.close();
            this.paint.setColor(-1);
            canvas.drawPath(path, this.paint);
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setStrokeWidth(Math.max(1.0f, 0.015f * f3));
            this.paint.setColor(-3684404);
            canvas.drawPath(path, this.paint);
            this.paint.setStyle(Paint.Style.FILL);
            Path path2 = new Path();
            path2.moveTo(f11, f7);
            path2.lineTo(f11, f12);
            path2.lineTo(f8, f12);
            path2.close();
            this.paint.setColor(-1710614);
            canvas.drawPath(path2, this.paint);
            float f13 = (f5 + f8) / 2.0f;
            float f14 = 0.32f;
            switch (this.kind) {
                case 2:
                    this.paint.setColor(-13312);
                    canvas.drawCircle((f3 * 0.14f) + f5, f4 + f7, f6, this.paint);
                    this.paint.setColor(-13318311);
                    Path path3 = new Path();
                    float f15 = f9 - (f3 * 0.3f);
                    path3.moveTo(f5 + f6, f15);
                    path3.lineTo(f13 - (f3 * 0.04f), (f3 * 0.34f) + f7);
                    path3.lineTo((f3 * 0.08f) + f13, f9 - (0.42f * f3));
                    path3.lineTo(f8 - (f3 * 0.1f), f7 + (0.44f * f3));
                    path3.lineTo(f8 - f6, f15);
                    path3.close();
                    canvas.drawPath(path3, this.paint);
                    break;
                case 3:
                    this.paint.setColor(-53931);
                    float f16 = f3 * 0.34f;
                    float f17 = f9 - f16;
                    canvas.drawCircle(f13 - (f3 * 0.08f), f17, 0.075f * f3, this.paint);
                    this.paint.setStrokeWidth(f3 * 0.035f);
                    this.paint.setStyle(Paint.Style.STROKE);
                    float f18 = f13 - (0.01f * f3);
                    float f19 = f7 + (f3 * 0.3f);
                    canvas.drawLine(f18, f17, f18, f19, this.paint);
                    this.paint.setStyle(Paint.Style.FILL);
                    Path path4 = new Path();
                    path4.moveTo(f18, f19);
                    path4.quadTo((f3 * 0.14f) + f13, f16 + f7, (0.12f * f3) + f13, (f3 * 0.46f) + f7);
                    path4.quadTo(f6 + f13, (0.38f * f3) + f7, f18, f7 + (0.4f * f3));
                    path4.close();
                    canvas.drawPath(path4, this.paint);
                    break;
                case 4:
                    this.paint.setColor(-10987818);
                    Path path5 = new Path();
                    float f20 = f13 - (f3 * 0.1f);
                    path5.moveTo(f20, (f3 * 0.32f) + f7);
                    path5.lineTo((f3 * 0.14f) + f13, (f3 * 0.46f) + f7);
                    path5.lineTo(f20, f7 + (0.6f * f3));
                    path5.close();
                    canvas.drawPath(path5, this.paint);
                    break;
                case 5:
                    this.paint.setColor(-27392);
                    for (int i = 0; i < 4; i++) {
                        float f21 = f7 + (((i * 0.11f) + 0.24f) * f3);
                        float f22 = f3 * 0.035f;
                        canvas.drawRect(f13 - f22, f21, f13 + f22, f21 + (0.07f * f3), this.paint);
                    }
                    break;
                case 6:
                    this.paint.setColor(-16087809);
                    float f23 = f3 * 0.13f;
                    RectF rectF = new RectF(f13 - f23, (f3 * 0.3f) + f7, f23 + f13, (0.56f * f3) + f7);
                    float f24 = f3 * 0.05f;
                    canvas.drawRoundRect(rectF, f24, f24, this.paint);
                    this.paint.setColor(-1);
                    this.paint.setTextSize(f3 * 0.2f);
                    this.paint.setTextAlign(Paint.Align.CENTER);
                    canvas.drawText("A", f13, f7 + (0.5f * f3), this.paint);
                    this.paint.setTextAlign(Paint.Align.LEFT);
                    break;
                default:
                    this.paint.setColor(-5329230);
                    int i2 = 0;
                    while (i2 < 4) {
                        float f25 = (((i2 * 0.1f) + f14) * f3) + f7;
                        float f26 = (0.09f * f3) + f5;
                        RectF rectF2 = new RectF(f26, f25, ((f8 - f5) * (i2 == 3 ? 0.45f : 0.68f)) + f26, f25 + (f3 * 0.035f));
                        float f27 = 0.02f * f3;
                        canvas.drawRoundRect(rectF2, f27, f27, this.paint);
                        i2++;
                        f14 = 0.32f;
                    }
                    break;
            }
            if (!this.ext.isEmpty()) {
                if (this.ext.length() <= 5) {
                    strSubstring = this.ext;
                } else {
                    strSubstring = this.ext.substring(0, 5);
                }
                this.paint.setTextSize(f3 * 0.13f);
                this.paint.setTypeface(Typeface.create(Typeface.DEFAULT, 1));
                float fMeasureText = this.paint.measureText(strSubstring) / 2.0f;
                float f28 = f3 * 0.05f;
                RectF rectF3 = new RectF((f13 - fMeasureText) - f28, f9 - (f3 * 0.2f), fMeasureText + f13 + f28, f9 - (f3 * 0.04f));
                this.paint.setColor(-7434605);
                float f29 = 0.03f * f3;
                canvas.drawRoundRect(rectF3, f29, f29, this.paint);
                this.paint.setColor(-1);
                this.paint.setTextAlign(Paint.Align.CENTER);
                Paint.FontMetrics fontMetrics = this.paint.getFontMetrics();
                canvas.drawText(strSubstring, f13, rectF3.centerY() - ((fontMetrics.ascent + fontMetrics.descent) / 2.0f), this.paint);
                this.paint.setTextAlign(Paint.Align.LEFT);
            }
        }
    }

    public static TextView groupHeader(Context context, String str) {
        TextView textViewText = Ui.text(context, str, 12.0f, Ui.DIM);
        textViewText.setTypeface(Ui.typeface(context, 1));
        textViewText.setPadding(Ui.dp(context, 4.0f), Ui.dp(context, 14.0f), Ui.dp(context, 4.0f), Ui.dp(context, 4.0f));
        return textViewText;
    }
}
