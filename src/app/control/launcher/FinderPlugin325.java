package app.control.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 3.325 Finder visual rebuild.
 *
 * Tim's reference photos are landscape desktop
 * windows.  This class carries the same visual
 * grammar into portrait without squeezing the
 * old dark Finder into a light palette:
 * pale sidebar with traffic lights, white
 * content, compact pill toolbar groups, blue
 * list selection, alternating rows, breadcrumb,
 * gallery scrubber and a preview pane (bottom
 * sheet on a phone, side pane only when wide).
 *
 * All artwork is original line/squircle drawing;
 * no downloaded macOSicons or Apple assets.
 */
public final class FinderPlugin325 {
    public static final int WINDOW_EDGE = 0xFF000000;
    public static final int CONTENT = 0xFFFFFFFF;
    public static final int SIDEBAR = 0xFFF2F2F5;
    public static final int PREVIEW = 0xFFF7F7F9;
    public static final int TOOLBAR = 0xFFFFFFFF;
    public static final int TEXT = 0xFF1D1D1F;
    public static final int DIM = 0xFF6E6E73;
    public static final int FAINT = 0xFF6E6E73; // = DIM: lighter FAINT triggered system high-contrast black pills
    public static final int SEPARATOR = 0xFFD9D9DE;
    public static final int SELECTION = 0xFF0066E0;
    public static final int ALT_ROW = 0xFFF5F5F7;
    public static final int SIDEBAR_SEL = 0xFFE3E3E8;
    public static final int SEGMENT_BG = 0xFFF0F0F3;
    public static final int SEGMENT_SEL = 0xFFFFFFFF;
    public static final int ICON = 0xFF4A4A4F;
    public static final int ICON_BLUE = 0xFF0A64D8;
    public static final int SEARCH_BG = 0xFFF0F0F3;

    private FinderPlugin325() {
    }

    public static boolean on(Context ctx) {
        return FinderPlugin324.on(ctx);
    }

    /** Marker: finder-photo-3.325 */
    public static String marker325() {
        return "finder-photo-3.325";
    }

    // ---- portrait layout arithmetic ----
    // Window inset is 4dp each side.  At 360dp:
    // sidebar 112 + divider 1 + content 239.
    // List inside content padding 6+6:
    // name 79 + size 42 + kind 54 + date 64
    // = 239 including the two 6dp row insets
    // handled by the caller (see columns325).
    public static int sidebarWidthDp325(
            float widthDp) {
        if (widthDp >= 700f) return 188;
        if (widthDp >= 600f) return 168;
        if (widthDp >= 400f) return 120;
        if (widthDp >= 340f) return 112;
        return 100;
    }

    public static int contentWidthDp325(
            float widthDp) {
        return Math.max(180,
                Math.round(widthDp) - 8
                        - sidebarWidthDp325(widthDp)
                        - 1);
    }

    /**
     * List columns {name,size,kind,date} for a
     * content width.  Name keeps priority; the
     * fixed columns shrink before Name does.
     * 239dp content -> 83/42/52/62.
     * 292dp content -> 122/48/58/64.
     * 211dp content -> 69/38/46/58.
     */
    public static int[] columns325(
            int contentDp) {
        int size = contentDp >= 280 ? 48
                : contentDp >= 230 ? 42 : 38;
        int kind = contentDp >= 280 ? 58
                : contentDp >= 230 ? 52 : 46;
        int date = contentDp >= 280 ? 64
                : contentDp >= 230 ? 62 : 58;
        int name = Math.max(64,
                contentDp - size - kind - date);
        return new int[]{name, size, kind, date};
    }

    public static boolean previewSide325(
            float widthDp) {
        return widthDp >= 700f;
    }

    public static int previewHeightDp325(
            float heightDp) {
        if (heightDp >= 820f) return 252;
        if (heightDp >= 700f) return 228;
        return 204;
    }

    public static float searchWidthDp325(
            float fraction, float widthDp) {
        float f = Math.max(0f,
                Math.min(1f, fraction));
        float max = Math.min(190f,
                Math.max(132f,
                        contentWidthDp325(widthDp)
                                - 76f));
        return max * f;
    }

    public static GradientDrawable rounded325(
            Context ctx, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(Ui.dp(ctx, radiusDp));
        return g;
    }

    public static GradientDrawable roundedStroke325(
            Context ctx, int color, float radiusDp,
            int strokeColor) {
        GradientDrawable g = rounded325(
                ctx, color, radiusDp);
        g.setStroke(Math.max(1, Ui.dp(ctx, 0.7f)),
                strokeColor);
        return g;
    }

    public static GradientDrawable topRounded325(
            Context ctx, int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        float r = Ui.dp(ctx, radiusDp);
        g.setColor(color);
        g.setCornerRadii(new float[]{
                r, r, r, r, 0, 0, 0, 0});
        return g;
    }

    public static TextView text325(
            Context ctx, String s, float sp,
            int color, boolean bold) {
        TextView t = new TextView(ctx);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(android.graphics.Typeface
                .create("sans-serif",
                        bold ? android.graphics
                                .Typeface.BOLD
                                : android.graphics
                                        .Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        // Plain Finder labels: no black
        // highlight pill/shadow behind text.
        t.setBackgroundColor(0);
        t.setHighlightColor(0);
        t.setShadowLayer(0f, 0f, 0f, 0);
        return t;
    }

    /** Detailed original line icon. */
    public static final class Icon325 extends View {
        private final String kind;
        private final int color;
        private final Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG);

        public Icon325(Context ctx, String kind,
                int color) {
            super(ctx);
            this.kind = kind == null ? "" : kind;
            this.color = color;
            setContentDescription(this.kind);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            // 3.332 (Tim): Finder top icons
            // stable gray line style/layout
            // across icon packs -- back/
            // forward/search/view segmented/
            // group/Sharing/Tags/Actions
            // never follow Mac/Holographic/
            // Classic. Sidebar/content may.
            String k332 = kind.toLowerCase(
                    java.util.Locale.US);
            boolean top332 = k332.equals("back")
                    || k332.equals("forward")
                    || k332.equals("search")
                    || k332.equals("group")
                    || k332.equals("share")
                    || k332.equals("sharing")
                    || k332.equals("tag")
                    || k332.equals("tags")
                    || k332.equals("actions")
                    || k332.equals("more")
                    || k332.equals("icon")
                    || k332.equals("grid")
                    || k332.equals("list")
                    || k332.equals("column")
                    || k332.equals("gallery");
            if (!top332
                    && HolographicIcons328.selected(getContext())) {
                HolographicIcons328.draw(c, kind, -1, getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()), 255, true, true);
                return;
            }
            if (!top332 && PersonalIcons325.drawOriginal(getContext(), c, kind, getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()), 255)) {
                return;
            }
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float s = Math.min(w, h);
            float x = (w - s) / 2f;
            float y = (h - s) / 2f;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1.4f,
                    s * 0.075f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            String k = kind.toLowerCase(
                    java.util.Locale.US);
            if (k.contains("back")) {
                line(c, x, y, s, .62f, .22f,
                        .34f, .50f);
                line(c, x, y, s, .34f, .50f,
                        .62f, .78f);
            } else if (k.contains("forward")) {
                line(c, x, y, s, .38f, .22f,
                        .66f, .50f);
                line(c, x, y, s, .66f, .50f,
                        .38f, .78f);
            } else if (k.contains("search")) {
                c.drawCircle(x + .43f * s,
                        y + .43f * s, .25f * s,
                        paint);
                line(c, x, y, s, .62f, .62f,
                        .82f, .82f);
            } else if (k.contains("rotate")) {
                c.drawArc(new RectF(x + .22f * s, y + .22f * s, x + .80f * s, y + .80f * s), 35f, 285f, false, paint);
                line(c, x, y, s, .78f, .18f, .82f, .38f);
                line(c, x, y, s, .82f, .38f, .62f, .34f);
            } else if (k.contains("edit") || k.contains("markup")) {
                c.drawCircle(x + .50f * s, y + .50f * s, .34f * s, paint);
                Path p = new Path();
                p.moveTo(x + .38f * s, y + .66f * s);
                p.lineTo(x + .44f * s, y + .48f * s);
                p.lineTo(x + .64f * s, y + .28f * s);
                p.lineTo(x + .72f * s, y + .36f * s);
                p.lineTo(x + .52f * s, y + .56f * s);
                p.close();
                c.drawPath(p, paint);
            } else if (k.contains("share")
                    || k.contains("sharing")) {
                line(c, x, y, s, .50f, .16f,
                        .50f, .58f);
                line(c, x, y, s, .34f, .32f,
                        .50f, .16f);
                line(c, x, y, s, .66f, .32f,
                        .50f, .16f);
                Path p = new Path();
                p.moveTo(x + .24f * s,
                        y + .42f * s);
                p.lineTo(x + .24f * s,
                        y + .82f * s);
                p.lineTo(x + .76f * s,
                        y + .82f * s);
                p.lineTo(x + .76f * s,
                        y + .42f * s);
                c.drawPath(p, paint);
            } else if (k.contains("tag")) {
                Path p = new Path();
                p.moveTo(x + .18f * s,
                        y + .34f * s);
                p.lineTo(x + .52f * s,
                        y + .16f * s);
                p.lineTo(x + .84f * s,
                        y + .48f * s);
                p.lineTo(x + .50f * s,
                        y + .84f * s);
                p.lineTo(x + .18f * s,
                        y + .54f * s);
                p.close();
                c.drawPath(p, paint);
                dot(c, x + .36f * s,
                        y + .38f * s, s);
            } else if (k.contains("action")
                    || k.contains("more")) {
                c.drawCircle(x + .50f * s,
                        y + .50f * s, .34f * s,
                        paint);
                dot(c, x + .34f * s,
                        y + .50f * s, s);
                dot(c, x + .50f * s,
                        y + .50f * s, s);
                dot(c, x + .66f * s,
                        y + .50f * s, s);
            } else if (k.contains("group")
                    || k.contains("sort")) {
                for (int r = 0; r < 3; r++) {
                    for (int col = 0; col < 3;
                            col++) {
                        rect(c, x + (.18f
                                        + col * .24f) * s,
                                y + (.18f
                                        + r * .24f) * s,
                                .15f * s, .15f * s,
                                .03f * s);
                    }
                }
                line(c, x, y, s, .78f, .86f,
                        .88f, .76f);
            } else if (k.equals("icon")
                    || k.contains("grid")) {
                rect(c, x + .16f * s,
                        y + .16f * s, .28f * s,
                        .28f * s, .05f * s);
                rect(c, x + .56f * s,
                        y + .16f * s, .28f * s,
                        .28f * s, .05f * s);
                rect(c, x + .16f * s,
                        y + .56f * s, .28f * s,
                        .28f * s, .05f * s);
                rect(c, x + .56f * s,
                        y + .56f * s, .28f * s,
                        .28f * s, .05f * s);
            } else if (k.equals("list")) {
                for (int i = 0; i < 3; i++) {
                    float yy = .26f + i * .24f;
                    dot(c, x + .22f * s,
                            y + yy * s, s);
                    line(c, x, y, s, .38f, yy,
                            .84f, yy);
                }
            } else if (k.equals("column")) {
                rect(c, x + .14f * s,
                        y + .18f * s, .30f * s,
                        .64f * s, .04f * s);
                rect(c, x + .52f * s,
                        y + .18f * s, .34f * s,
                        .64f * s, .04f * s);
                line(c, x, y, s, .60f, .36f,
                        .78f, .36f);
                line(c, x, y, s, .60f, .54f,
                        .78f, .54f);
            } else if (k.equals("gallery")
                    || k.contains("cover")) {
                rect(c, x + .14f * s,
                        y + .20f * s, .72f * s,
                        .52f * s, .06f * s);
                dot(c, x + .34f * s,
                        y + .38f * s, s);
                Path p = new Path();
                p.moveTo(x + .18f * s,
                        y + .68f * s);
                p.lineTo(x + .42f * s,
                        y + .46f * s);
                p.lineTo(x + .56f * s,
                        y + .60f * s);
                p.lineTo(x + .66f * s,
                        y + .50f * s);
                p.lineTo(x + .84f * s,
                        y + .68f * s);
                c.drawPath(p, paint);
                line(c, x, y, s, .24f, .84f,
                        .76f, .84f);
            } else if (k.contains("recent")) {
                c.drawCircle(x + .50f * s,
                        y + .50f * s, .34f * s,
                        paint);
                line(c, x, y, s, .50f, .50f,
                        .50f, .30f);
                line(c, x, y, s, .50f, .50f,
                        .66f, .58f);
            } else if (k.contains("download")) {
                c.drawCircle(x + .50f * s,
                        y + .50f * s, .36f * s,
                        paint);
                line(c, x, y, s, .50f, .28f,
                        .50f, .62f);
                line(c, x, y, s, .36f, .50f,
                        .50f, .64f);
                line(c, x, y, s, .64f, .50f,
                        .50f, .64f);
            } else if (k.contains("document")
                    || k.contains("file")) {
                Path p = new Path();
                p.moveTo(x + .28f * s,
                        y + .14f * s);
                p.lineTo(x + .58f * s,
                        y + .14f * s);
                p.lineTo(x + .74f * s,
                        y + .32f * s);
                p.lineTo(x + .74f * s,
                        y + .86f * s);
                p.lineTo(x + .28f * s,
                        y + .86f * s);
                p.close();
                c.drawPath(p, paint);
                line(c, x, y, s, .58f, .14f,
                        .58f, .32f);
                line(c, x, y, s, .58f, .32f,
                        .74f, .32f);
                line(c, x, y, s, .38f, .50f,
                        .64f, .50f);
                line(c, x, y, s, .38f, .66f,
                        .64f, .66f);
            } else if (k.contains("picture")
                    || k.contains("dcim")
                    || k.contains("image")) {
                rect(c, x + .16f * s,
                        y + .20f * s, .68f * s,
                        .60f * s, .06f * s);
                dot(c, x + .36f * s,
                        y + .40f * s, s);
                Path p = new Path();
                p.moveTo(x + .20f * s,
                        y + .76f * s);
                p.lineTo(x + .44f * s,
                        y + .52f * s);
                p.lineTo(x + .58f * s,
                        y + .66f * s);
                p.lineTo(x + .68f * s,
                        y + .56f * s);
                p.lineTo(x + .82f * s,
                        y + .76f * s);
                c.drawPath(p, paint);
            } else if (k.contains("music")) {
                line(c, x, y, s, .58f, .20f,
                        .58f, .66f);
                line(c, x, y, s, .58f, .20f,
                        .80f, .28f);
                line(c, x, y, s, .80f, .28f,
                        .80f, .70f);
                c.drawCircle(x + .46f * s,
                        y + .70f * s, .13f * s,
                        paint);
                c.drawCircle(x + .68f * s,
                        y + .74f * s, .13f * s,
                        paint);
            } else if (k.contains("movie")
                    || k.contains("video")) {
                rect(c, x + .14f * s,
                        y + .24f * s, .72f * s,
                        .52f * s, .07f * s);
                Path p = new Path();
                p.moveTo(x + .42f * s,
                        y + .38f * s);
                p.lineTo(x + .66f * s,
                        y + .50f * s);
                p.lineTo(x + .42f * s,
                        y + .62f * s);
                p.close();
                c.drawPath(p, paint);
            } else if (k.contains("message")) {
                rect(c, x + .16f * s,
                        y + .20f * s, .68f * s,
                        .48f * s, .16f * s);
                Path p = new Path();
                p.moveTo(x + .34f * s,
                        y + .68f * s);
                p.lineTo(x + .30f * s,
                        y + .86f * s);
                p.lineTo(x + .52f * s,
                        y + .68f * s);
                c.drawPath(p, paint);
                dot(c, x + .36f * s,
                        y + .44f * s, s);
                dot(c, x + .50f * s,
                        y + .44f * s, s);
                dot(c, x + .64f * s,
                        y + .44f * s, s);
            } else if (k.contains("setting")) {
                c.drawCircle(x + .50f * s,
                        y + .50f * s, .16f * s,
                        paint);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4d;
                    line(c, x, y, s,
                            .50f + .24f
                                    * (float) Math
                                            .cos(a),
                            .50f + .24f
                                    * (float) Math
                                            .sin(a),
                            .50f + .36f
                                    * (float) Math
                                            .cos(a),
                            .50f + .36f
                                    * (float) Math
                                            .sin(a));
                }
            } else if (k.contains("application")) {
                Path p = new Path();
                p.moveTo(x + .50f * s,
                        y + .16f * s);
                p.lineTo(x + .80f * s,
                        y + .82f * s);
                p.lineTo(x + .64f * s,
                        y + .82f * s);
                p.lineTo(x + .50f * s,
                        y + .48f * s);
                p.lineTo(x + .36f * s,
                        y + .82f * s);
                p.lineTo(x + .20f * s,
                        y + .82f * s);
                p.close();
                c.drawPath(p, paint);
                line(c, x, y, s, .34f, .66f,
                        .66f, .66f);
            } else if (k.contains("decompiler")
                    || k.contains("code")) {
                line(c, x, y, s, .38f, .28f,
                        .18f, .50f);
                line(c, x, y, s, .18f, .50f,
                        .38f, .72f);
                line(c, x, y, s, .62f, .28f,
                        .82f, .50f);
                line(c, x, y, s, .82f, .50f,
                        .62f, .72f);
                line(c, x, y, s, .56f, .22f,
                        .44f, .78f);
            } else if (k.contains("home")
                    || k.contains("internal")
                    || k.contains("storage")) {
                Path p = new Path();
                p.moveTo(x + .18f * s,
                        y + .48f * s);
                p.lineTo(x + .50f * s,
                        y + .18f * s);
                p.lineTo(x + .82f * s,
                        y + .48f * s);
                p.moveTo(x + .28f * s,
                        y + .40f * s);
                p.lineTo(x + .28f * s,
                        y + .82f * s);
                p.lineTo(x + .72f * s,
                        y + .82f * s);
                p.lineTo(x + .72f * s,
                        y + .40f * s);
                c.drawPath(p, paint);
                rect(c, x + .43f * s,
                        y + .58f * s, .14f * s,
                        .24f * s, .02f * s);
            } else if (k.contains("cloud")
                    || k.contains("shared")) {
                Path p = new Path();
                p.moveTo(x + .28f * s,
                        y + .72f * s);
                p.cubicTo(x + .10f * s,
                        y + .68f * s,
                        x + .14f * s,
                        y + .42f * s,
                        x + .34f * s,
                        y + .42f * s);
                p.cubicTo(x + .42f * s,
                        y + .24f * s,
                        x + .68f * s,
                        y + .26f * s,
                        x + .72f * s,
                        y + .44f * s);
                p.cubicTo(x + .90f * s,
                        y + .48f * s,
                        x + .88f * s,
                        y + .72f * s,
                        x + .72f * s,
                        y + .72f * s);
                p.close();
                c.drawPath(p, paint);
            } else if (k.contains("desktop")) {
                rect(c, x + .14f * s,
                        y + .22f * s, .72f * s,
                        .48f * s, .05f * s);
                line(c, x, y, s, .50f, .70f,
                        .50f, .82f);
                line(c, x, y, s, .34f, .84f,
                        .66f, .84f);
            } else if (k.contains("sidebar")) {
                rect(c, x + .16f * s,
                        y + .20f * s, .68f * s,
                        .60f * s, .06f * s);
                line(c, x, y, s, .38f, .20f,
                        .38f, .80f);
            } else if (k.contains("preview")) {
                rect(c, x + .16f * s,
                        y + .20f * s, .68f * s,
                        .60f * s, .06f * s);
                line(c, x, y, s, .62f, .20f,
                        .62f, .80f);
            } else {
                // Folder: back tab + front face.
                Path p = new Path();
                p.moveTo(x + .14f * s,
                        y + .78f * s);
                p.lineTo(x + .14f * s,
                        y + .28f * s);
                p.lineTo(x + .42f * s,
                        y + .28f * s);
                p.lineTo(x + .52f * s,
                        y + .40f * s);
                p.lineTo(x + .86f * s,
                        y + .40f * s);
                p.lineTo(x + .86f * s,
                        y + .78f * s);
                p.close();
                c.drawPath(p, paint);
                line(c, x, y, s, .14f, .48f,
                        .86f, .48f);
            }
        }

        private void line(Canvas c, float x,
                float y, float s, float x1,
                float y1, float x2, float y2) {
            c.drawLine(x + x1 * s, y + y1 * s,
                    x + x2 * s, y + y2 * s,
                    paint);
        }

        private void rect(Canvas c, float x,
                float y, float w, float h,
                float r) {
            c.drawRoundRect(new RectF(x, y,
                    x + w, y + h), r, r, paint);
        }

        private void dot(Canvas c, float x,
                float y, float s) {
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(x, y,
                    Math.max(1.5f, s * 0.045f),
                    paint);
            paint.setStyle(Paint.Style.STROKE);
        }
    }

    /** 34x32 toolbar icon button, pill group
     *  supplied by caller background. */
    public static View iconButton325(
            Context ctx, String kind,
            String desc, boolean selected,
            View.OnClickListener click) {
        android.widget.FrameLayout b =
                new android.widget.FrameLayout(ctx);
        b.setContentDescription(desc);
        b.setClickable(true);
        b.setFocusable(true);
        if (selected) {
            b.setBackground(roundedStroke325(
                    ctx, SEGMENT_SEL, 7f,
                    SEPARATOR));
        }
        Icon325 icon = new Icon325(ctx, kind,
                selected ? TEXT : ICON);
        int pad = Ui.dp(ctx, 7f);
        android.widget.FrameLayout.LayoutParams lp =
                new android.widget.FrameLayout
                        .LayoutParams(-1, -1);
        lp.setMargins(pad, pad, pad, pad);
        b.addView(icon, lp);
        b.setOnClickListener(click);
        return b;
    }

    public static LinearLayout pillGroup325(
            Context ctx) {
        LinearLayout g = new LinearLayout(ctx);
        g.setOrientation(LinearLayout.HORIZONTAL);
        g.setGravity(Gravity.CENTER_VERTICAL);
        g.setBackground(rounded325(
                ctx, SEGMENT_BG, 9f));
        int p = Ui.dp(ctx, 2f);
        g.setPadding(p, p, p, p);
        return g;
    }

    public static LinearLayout sidebarHeader325(
            Context ctx, String label) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView t = text325(ctx, label, 11.5f,
                FAINT, true);
        t.setPadding(Ui.dp(ctx, 10f),
                Ui.dp(ctx, 14f), Ui.dp(ctx, 8f),
                Ui.dp(ctx, 4f));
        row.addView(t);
        return row;
    }

    public static LinearLayout sidebarRow325(
            Context ctx, String iconKind,
            String label, boolean selected,
            View.OnClickListener click,
            View.OnLongClickListener longClick) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(ctx, 8f),
                Ui.dp(ctx, 5f), Ui.dp(ctx, 6f),
                Ui.dp(ctx, 5f));
        if (selected) {
            row.setBackground(rounded325(
                    ctx, SIDEBAR_SEL, 7f));
        }
        Icon325 icon = new Icon325(ctx, iconKind,
                ICON_BLUE);
        row.addView(icon, new LinearLayout
                .LayoutParams(Ui.dp(ctx, 20f),
                        Ui.dp(ctx, 20f)));
        TextView t = text325(ctx, label, 13.5f,
                TEXT, false);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils
                .TruncateAt.END);
        t.setPadding(Ui.dp(ctx, 7f), 0, 0, 0);
        row.addView(t, new LinearLayout
                .LayoutParams(0, -2, 1f));
        row.setClickable(true);
        row.setOnClickListener(click);
        if (longClick != null) {
            row.setLongClickable(true);
            row.setOnLongClickListener(longClick);
        }
        return row;
    }
}
