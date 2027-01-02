package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Long-press ring menu (3.191, Tim): any long-press menu is a circle of
 * icons around where the long press originates. Dragging a finger over an
 * icon displays its text label; releasing the finger selects it. Release
 * in the centre dead-zone or far outside the circle cancels.
 *
 * Reusable: show(activity, title, items) uses the last touch point tracked
 * via onActivityTouch (wired from the host activity's dispatchTouchEvent).
 * If the finger is still down (true long press) the menu is drag-release;
 * if it was opened by a tap (e.g. an Actions button) it is tap-to-select.
 * Black background, consistent with the ring menus.
 *
 * First surface: Finder file browser (FileManagerActivity.showActions).
 */
public final class LongPressRingMenu {

    public static final class Item {
        public final String label;
        public final String glyph;
        public final Runnable action;
        /** 3.292 custom icon key + base
         *  glyph; glyphId -1 = text glyph
         *  only (module OFF rendering). */
        public final String iconKey;
        public final int glyphId;

        public Item(String label, String glyph, Runnable action) {
            this(label, glyph, action, null, -1);
        }

        public Item(String label, String glyph, Runnable action,
                    String iconKey, int glyphId) {
            this.label = label;
            this.glyph = glyph;
            this.action = action;
            this.iconKey = iconKey;
            this.glyphId = glyphId;
        }
    }

    private LongPressRingMenu() {
    }

    // ---- pure geometry (harness-tested) ----

    /** Angle (radians) of item i of n, first item at top, clockwise. */
    public static double angleFor(int i, int n) {
        return -Math.PI / 2.0 + (2.0 * Math.PI * i) / Math.max(1, n);
    }

    public static float itemCenterX(float cx, float radius, int i, int n) {
        return cx + (float) (radius * Math.cos(angleFor(i, n)));
    }

    public static float itemCenterY(float cy, float radius, int i, int n) {
        return cy + (float) (radius * Math.sin(angleFor(i, n)));
    }

    /**
     * Index of the item under (x,y), or -1 for centre dead-zone / outside.
     * Selection is by nearest item centre within puckRadius*1.35, so drag
     * between neighbouring pucks still highlights the closest one.
     */
    public static int indexAt(float x, float y, float cx, float cy,
                              float radius, float puckRadius, int n) {
        if (n <= 0) return -1;
        float dx = x - cx;
        float dy = y - cy;
        float dist = (float) Math.hypot(dx, dy);
        if (dist < radius * 0.38f) return -1;          // centre = cancel
        if (dist > radius + puckRadius * 1.9f) return -1; // far outside = cancel
        int best = -1;
        float bestD = Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            float ix = itemCenterX(cx, radius, i, n);
            float iy = itemCenterY(cy, radius, i, n);
            float d = (float) Math.hypot(x - ix, y - iy);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return bestD <= puckRadius * 1.6f ? best : -1;
    }

    /** Hover pulse 0..1 (thicker outline), period ~900ms. */
    public static float pulseAt(long elapsedMs) {
        double phase = (elapsedMs % 900L) / 900.0;
        return (float) (0.5 - 0.5 * Math.cos(phase * 2.0 * Math.PI));
    }

    /** Release zoom scale: selected icon zooms past the camera. */
    public static float releaseZoomScale(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        float eased = c * c * (3f - 2f * c);
        return 1f + eased * 14f;
    }

    /** Ripple radius multiplier / alpha for ring k at progress t. */
    public static float rippleRadius(float t, int k, float puckRadius) {
        float local = Math.max(0f, Math.min(1f, t - k * 0.18f));
        return puckRadius * (1f + local * 7f);
    }

    public static int rippleAlpha(float t, int k) {
        float local = Math.max(0f, Math.min(1f, t - k * 0.18f));
        return (int) (200f * (1f - local));
    }

    // ---- touch tracking / drag forwarding ----

    private static float lastX = -1f;
    private static float lastY = -1f;
    private static boolean fingerDown = false;
    private static RingView active;

    /**
     * Called from the host activity's dispatchTouchEvent. Returns true when
     * the event was consumed by an open drag-release ring.
     */
    public static boolean onActivityTouch(Activity activity, MotionEvent event) {
        try {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                lastX = event.getRawX();
                lastY = event.getRawY();
                fingerDown = true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                lastX = event.getRawX();
                lastY = event.getRawY();
            } else if (action == MotionEvent.ACTION_UP
                    || action == MotionEvent.ACTION_CANCEL) {
                fingerDown = false;
            }
            RingView ring = active;
            if (ring != null && ring.dragMode) {
                if (action == MotionEvent.ACTION_MOVE) {
                    ring.updateHover(event.getRawX(), event.getRawY());
                    return true;
                }
                if (action == MotionEvent.ACTION_UP) {
                    ring.finish(event.getRawX(), event.getRawY(),
                            action == MotionEvent.ACTION_UP);
                    return true;
                }
                if (action == MotionEvent.ACTION_CANCEL) {
                    ring.finish(event.getRawX(), event.getRawY(), false);
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // never break host touch dispatch
        }
        return false;
    }

    // ---- showing ----

    /** Centre screenshot in icon shape (3.213). */
    public static boolean showWithCenterBitmap(
            final Activity activity,
            final String title,
            final List<Item> items,
            final Bitmap center) {
        boolean ok = show(activity, title, items);
        if (ok && active != null) {
            active.centerBitmap = center;
            active.invalidate();
        }
        return ok;
    }

    public static boolean show(final Activity activity, final String title,
                               final List<Item> items) {
        try {
            if (activity == null || items == null || items.isEmpty()) return false;
            dismiss();
            final RingView ring = new RingView(activity, title, items, fingerDown);
            FrameLayout decor = (FrameLayout) activity.getWindow().getDecorView();
            decor.addView(ring, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            active = ring;
            StartupGuard.breadcrumb(activity,
                    "longpress-ring-open-3.191 items=" + items.size()
                            + " drag=" + ring.dragMode);
            return true;
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(activity,
                        "longpress-ring-failed-3.191 " + t);
            } catch (Throwable ignored) {
            }
            return false;
        }
    }

    public static void dismiss() {
        RingView ring = active;
        active = null;
        if (ring != null && ring.getParent() instanceof ViewGroup) {
            ((ViewGroup) ring.getParent()).removeView(ring);
        }
    }

    static final class RingView extends View {
        final String title;
        final List<Item> items;
        final boolean dragMode;
        int hover = -1;
        float cx;
        float cy;
        float radius;
        float puck;
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Handler handler = new Handler(Looper.getMainLooper());
        long hoverSince = 0L;
        int releasing = -1;
        Bitmap centerBitmap;
        long releaseStart = 0L;
        static final long RELEASE_MS = 480L;

        RingView(Context context, String title, List<Item> items, boolean dragMode) {
            super(context);
            this.title = title == null ? "" : title;
            this.items = items;
            this.dragMode = dragMode;
            setBackgroundColor(Color.argb(242, 0, 0, 0)); // black
            setFocusable(true);
        }

        float dp(float v) {
            return v * getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            puck = dp(30f);
            radius = Math.min(dp(118f), Math.min(w, h) * 0.36f);
            // Origin = long-press point, clamped so the whole circle fits.
            float margin = radius + puck + dp(8f);
            cx = lastX >= 0 ? clamp(lastX, margin, w - margin) : w / 2f;
            cy = lastY >= 0 ? clamp(lastY, margin, h - margin) : h / 2f;
            if (dragMode && lastX >= 0) updateHover(lastX, lastY);
        }

        static float clamp(float v, float lo, float hi) {
            if (hi < lo) return (lo + hi) / 2f;
            return Math.max(lo, Math.min(hi, v));
        }

        void updateHover(float rawX, float rawY) {
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            int idx = indexAt(rawX - loc[0], rawY - loc[1], cx, cy,
                    radius, puck, items.size());
            if (idx != hover) {
                hover = idx;
                hoverSince = System.currentTimeMillis();
                invalidate();
            }
        }

        void finish(float rawX, float rawY, boolean select) {
            if (releasing >= 0) return;
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            int idx = select ? indexAt(rawX - loc[0], rawY - loc[1], cx, cy,
                    radius, puck, items.size()) : -1;
            final Item chosen = idx >= 0 ? items.get(idx) : null;
            if (chosen == null) {
                dismiss();
                return;
            }
            // Selected icon zooms past the camera, leaving a ripple.
            // No haptics (Tim: haptic feedback disabled).
            releasing = idx;
            hover = idx;
            releaseStart = System.currentTimeMillis();
            invalidate();
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    dismiss();
                    if (chosen.action != null) {
                        try {
                            chosen.action.run();
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }, RELEASE_MS);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked()
                            == MotionEvent.ACTION_DOWN
                    || event.getActionMasked()
                            == MotionEvent.ACTION_UP) {
                RingZoom.resetPressureTouch373(
                        this, "long-press-ring");
            }
            // Tap mode (opened by a button): tap an icon to select,
            // tap centre/outside to cancel. Drag mode is fed by
            // onActivityTouch, but handle here too as a fallback.
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN
                    || action == MotionEvent.ACTION_MOVE) {
                updateHover(event.getX() + screenOffsetX(),
                        event.getY() + screenOffsetY());
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                finish(event.getX() + screenOffsetX(),
                        event.getY() + screenOffsetY(), true);
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                finish(event.getX() + screenOffsetX(),
                        event.getY() + screenOffsetY(), false);
                return true;
            }
            return true;
        }

        float screenOffsetX() {
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            return loc[0];
        }

        float screenOffsetY() {
            int[] loc = new int[2];
            getLocationOnScreen(loc);
            return loc[1];
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int n = items.size();
            // Guide circle.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.5f));
            paint.setColor(Color.argb(90, 255, 255, 255));
            canvas.drawCircle(cx, cy, radius, paint);
            // Centre screenshot clipped to icon
            // circle shape (3.213, Tim).
            if (centerBitmap != null
                    && !centerBitmap.isRecycled()) {
                float cr = radius * 0.52f;
                Path clip = new Path();
                clip.addCircle(cx, cy, cr,
                        Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                int bw = centerBitmap.getWidth();
                int bh = centerBitmap.getHeight();
                float scale = Math.max(
                        cr * 2f / bw,
                        cr * 2f / bh);
                float dw = bw * scale;
                float dh = bh * scale;
                canvas.drawBitmap(centerBitmap,
                        null,
                        new Rect(Math.round(
                                        cx - dw / 2f),
                                Math.round(
                                        cy - dh / 2f),
                                Math.round(
                                        cx + dw / 2f),
                                Math.round(
                                        cy + dh / 2f)),
                        paint);
                canvas.restore();
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2.5f));
                paint.setColor(Color.WHITE);
                canvas.drawCircle(cx, cy, cr,
                        paint);
            }
            // Centre: title, or hovered label (drag-over text).
            paint.setStyle(Paint.Style.FILL);
            paint.setTextAlign(Paint.Align.CENTER);
            String centre = hover >= 0 ? items.get(hover).label : title;
            paint.setColor(Color.WHITE);
            paint.setTextSize(dp(hover >= 0 ? 19f : 15f));
            paint.setFakeBoldText(hover >= 0);
            canvas.drawText(centre, cx, cy + (centerBitmap != null ? radius * 0.52f + dp(22f) : dp(6f)), paint);
            paint.setFakeBoldText(false);
            if (hover < 0) {
                paint.setColor(Color.argb(160, 255, 255, 255));
                paint.setTextSize(dp(11f));
                canvas.drawText(dragMode ? "drag · release to select"
                        : "tap an icon", cx, cy + dp(26f), paint);
            }
            // Icon pucks around the origin.
            for (int i = 0; i < n; i++) {
                float ix = itemCenterX(cx, radius, i, n);
                float iy = itemCenterY(cy, radius, i, n);
                boolean hot = i == hover;
                float pulse = hot ? pulseAt(
                        System.currentTimeMillis() - hoverSince) : 0f;
                float r = puck * (hot ? 1.22f + pulse * 0.10f : 1.0f);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(hot ? Color.WHITE : Color.argb(255, 28, 28, 28));
                canvas.drawCircle(ix, iy, r, paint);
                paint.setStyle(Paint.Style.STROKE);
                // Hovering icon: thicker pulsing outline.
                paint.setStrokeWidth(dp(hot ? 3.5f + pulse * 4.5f : 1.5f));
                paint.setColor(hot ? Color.WHITE : Color.argb(200, 255, 255, 255));
                canvas.drawCircle(ix, iy, r, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(hot ? Color.BLACK : Color.WHITE);
                // 3.292: custom unique icon when
                // the module is ON; text glyph
                // exactly as before when OFF.
                Item item = items.get(i);
                if (item.glyphId >= 0
                        && CustomIcons291.enabled(
                                getContext())) {
                    CustomIcons291.ensureDynamic(
                            getContext(),
                            item.iconKey);
                    paint.setStyle(
                            Paint.Style.STROKE);
                    paint.setStrokeWidth(
                            dp(2.2f));
                    paint.setStrokeCap(
                            Paint.Cap.ROUND);
                    paint.setStrokeJoin(
                            Paint.Join.ROUND);
                    CustomIcons291.drawIcon(
                            canvas, item.iconKey,
                            item.glyphId, ix, iy,
                            r * 1.55f, paint,
                            Color.WHITE);
                    paint.setStyle(
                            Paint.Style.FILL);
                } else {
                    paint.setTextSize(dp(22f));
                    canvas.drawText(item.glyph,
                            ix, iy + dp(8f), paint);
                }
                if (hot) {
                    // Label above the hovered puck as well as in the centre.
                    paint.setColor(Color.WHITE);
                    paint.setTextSize(dp(13f));
                    paint.setFakeBoldText(true);
                    float ly = iy - r - dp(8f);
                    if (ly < dp(18f)) ly = iy + r + dp(20f);
                    canvas.drawText(items.get(i).label, ix, ly, paint);
                    paint.setFakeBoldText(false);
                }
            }
            if (releasing >= 0) {
                float t = Math.min(1f, (System.currentTimeMillis()
                        - releaseStart) / (float) RELEASE_MS);
                float ix = itemCenterX(cx, radius, releasing, n);
                float iy = itemCenterY(cy, radius, releasing, n);
                // Ripple rings left behind.
                paint.setStyle(Paint.Style.STROKE);
                for (int k = 0; k < 3; k++) {
                    int alpha = rippleAlpha(t, k);
                    if (alpha <= 0) continue;
                    paint.setStrokeWidth(dp(3f - k * 0.7f));
                    paint.setColor(Color.argb(alpha, 255, 255, 255));
                    canvas.drawCircle(ix, iy, rippleRadius(t, k, puck), paint);
                }
                // Selected icon zooms past the camera: grows huge,
                // moves toward screen centre, fades as it passes.
                float scale = releaseZoomScale(t);
                float zx = ix + (getWidth() / 2f - ix) * t;
                float zy = iy + (getHeight() / 2f - iy) * t;
                float zr = puck * 1.22f * scale;
                int fade = (int) (255f * (1f - t * t));
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.argb(Math.max(0, fade), 255, 255, 255));
                canvas.drawCircle(zx, zy, zr, paint);
                paint.setColor(Color.argb(Math.max(0, fade), 0, 0, 0));
                Item rel = items.get(releasing);
                if (rel.glyphId >= 0
                        && CustomIcons291.enabled(
                                getContext())) {
                    paint.setStyle(
                            Paint.Style.STROKE);
                    paint.setStrokeWidth(
                            dp(2.2f) * scale);
                    paint.setStrokeCap(
                            Paint.Cap.ROUND);
                    paint.setStrokeJoin(
                            Paint.Join.ROUND);
                    CustomIcons291.drawIcon(
                            canvas, rel.iconKey,
                            rel.glyphId, zx, zy,
                            zr * 1.55f, paint,
                            Color.argb(
                                    Math.max(0,
                                            fade),
                                    255, 255,
                                    255));
                    paint.setStyle(
                            Paint.Style.FILL);
                } else {
                    paint.setTextSize(
                            dp(22f) * scale);
                    canvas.drawText(rel.glyph, zx,
                            zy + dp(8f) * scale,
                            paint);
                }
                if (t < 1f) postInvalidateOnAnimation();
            } else if (hover >= 0) {
                // Keep the hover pulse animating.
                postInvalidateOnAnimation();
            }
        }
    }

    // ---- Finder file browser surface ----

    private static String glyphFor(String label) {
        if ("Open".equals(label)) return "↗";
        if ("Edit".equals(label)) return "✎";
        if ("View database".equals(label)) return "▦";
        if ("Run".equals(label)) return "▶";
        if ("Extract here".equals(label)) return "⇩";
        if ("Copy".equals(label)) return "⧉";
        if ("Cut".equals(label)) return "✂";
        if ("Rename".equals(label)) return "\u270E";
        if ("Copy path".equals(label)) return "\u29C9";
        if ("Share".equals(label)) return "⇪";
        if ("Share over hotspot".equals(label)) return "◎";
        if ("Details".equals(label)) return "ⓘ";
        if ("Delete".equals(label)) return "🗑";
        if ("Select".equals(label)) return "☑";
        if ("Move".equals(label)) return "➜";
        if ("Zip".equals(label)) return "▣";
        return "•";
    }

    private static boolean callBool(String cls, String method, File file) {
        try {
            Method m = Class.forName(cls).getDeclaredMethod(method, File.class);
            m.setAccessible(true);
            Object r = m.invoke(null, file);
            return r instanceof Boolean && (Boolean) r;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Finder long-press menu. Builds the exact action list
     * FileManagerActivity.showActions builds, and selecting an icon runs
     * the original lambda$showActions$41 handler, so every existing action
     * (open/edit/run/extract/copy/cut/rename/share/hotspot/details/delete)
     * keeps its original behaviour. Returns false to fall back to the
     * original dialog if anything is unavailable.
     */
    public static boolean showFinderActions(final Activity activity,
                                            final File file) {
        try {
            if (activity == null || file == null) return false;
            final List<String> labels = new ArrayList<>();
            if (!file.isDirectory()) labels.add("Open");
            if (!file.isDirectory()
                    && callBool("app.control.launcher.FileKinds", "isTextLike", file)) {
                labels.add("Edit");
            }
            if (!file.isDirectory()
                    && callBool("app.control.launcher.FileKinds", "isDatabase", file)) {
                labels.add("View database");
            }
            if (!file.isDirectory()
                    && callBool("app.control.launcher.FileKinds", "isRunnable", file)) {
                labels.add("Run");
            }
            if (!file.isDirectory()
                    && callBool("app.control.launcher.ArchiveExtractor", "isArchive", file)) {
                labels.add("Extract here");
            }
            // 3.354 editor-all-types-archive-jar-3.354
            if (!file.isDirectory()) labels.add("Edit / preview");
            if (!file.isDirectory() && Editor354.isArchive(file)) labels.add("Browse archive");
            if (!file.isDirectory() && Editor354.isJar(file)) labels.add("Run JAR");
            labels.add("Copy");
            labels.add("Cut");
            labels.add("Rename");
            labels.add("Share");
            labels.add("Share over hotspot");
            labels.add("Details");
            labels.add("Delete");
            // Add Copy path (Tim's list) — handled here, not by the lambda.
            labels.add(labels.size() - 1, "Copy path");
            // 3.319 Tim: long-press Select
            // enters multi-select (checkbox
            // next to all files, this item
            // checked); in selection the
            // actions work on all selected.
            labels.add(0, "Select");
            final boolean selecting319 =
                    FinderFix319.isSelecting(
                            activity);
            final int selCount319 =
                    FinderFix319
                            .selectedFiles(
                                    activity)
                            .size();
            if (selecting319
                    && selCount319 > 1) {
                labels.add(labels.indexOf(
                        "Copy") + 1, "Move");
                labels.add(labels.indexOf(
                        "Share") + 1, "Zip");
            }

            final Method handler = activity.getClass().getDeclaredMethod(
                    "lambda$showActions$41", List.class, File.class,
                    android.content.DialogInterface.class, int.class);
            handler.setAccessible(true);
            // The lambda indexes into the list it is given, so pass it the
            // original list without "Copy path" and map indices across.
            final List<String> original = new ArrayList<>(labels);
            original.remove("Copy path");
            original.remove("Select");
            original.remove("Move");
            original.remove("Zip");

            List<Item> items = new ArrayList<>();
            for (final String label : labels) {
                items.add(new Item(label, glyphFor(label), new Runnable() {
                    @Override
                    public void run() {
                        try {
                            if ("Select".equals(label)) {
                                FinderFix319
                                        .enterSelectionFile(
                                                activity,
                                                file);
                                return;
                            }
                            if ("Move".equals(label)) {
                                FinderFix319
                                        .actionMove(
                                                activity);
                                return;
                            }
                            if ("Zip".equals(label)) {
                                FinderFix319
                                        .actionZip(
                                                activity);
                                return;
                            }
                            // 3.319 bulk: Copy/
                            // Share/Delete/Details
                            // act on all selected.
                            if (selecting319
                                    && selCount319
                                            > 1) {
                                if ("Copy".equals(
                                        label)) {
                                    FinderFix319
                                            .actionCopy(
                                                    activity);
                                    return;
                                }
                                if ("Share".equals(
                                        label)) {
                                    FinderFix319
                                            .actionShare(
                                                    activity);
                                    return;
                                }
                                if ("Delete".equals(
                                        label)) {
                                    FinderFix319
                                            .actionDelete(
                                                    activity);
                                    return;
                                }
                                if ("Details".equals(
                                        label)) {
                                    FinderFix319
                                            .actionDetails(
                                                    activity);
                                    return;
                                }
                                // Rename/Open/Edit
                                // single-only:
                                // first selected,
                                // labelled in title.
                            }
                            if ("Copy path".equals(label)) {
                                android.content.ClipboardManager cm =
                                        (android.content.ClipboardManager)
                                                activity.getSystemService(
                                                        Context.CLIPBOARD_SERVICE);
                                if (cm != null) {
                                    cm.setPrimaryClip(
                                            android.content.ClipData.newPlainText(
                                                    "path", file.getAbsolutePath()));
                                }
                                android.widget.Toast.makeText(activity,
                                        "Path copied",
                                        android.widget.Toast.LENGTH_SHORT).show();
                                return;
                            }
                            int idx = original.indexOf(label);
                            if (idx >= 0) {
                                handler.invoke(activity, original, file, null, idx);
                            }
                        } catch (Throwable t) {
                            StartupGuard.breadcrumb(activity,
                                    "longpress-ring-action-failed-3.191 "
                                            + label + " " + t);
                        }
                    }
                }, "lp-file/" + CustomIcons291.slug(label),
                        CustomIcons291.glyphOf(
                                "lp-file/"
                                        + CustomIcons291
                                                .slug(label),
                                17)));
            }
            String title319 = selecting319
                    && selCount319 > 1
                    ? selCount319
                            + " selected"
                            + " (Rename/Open/"
                            + "Edit: first)"
                    : file.getName();
            return show(activity, title319, items);
        } catch (Throwable t) {
            try {
                StartupGuard.breadcrumb(activity,
                        "longpress-ring-finder-failed-3.191 " + t);
            } catch (Throwable ignored) {
            }
            return false;
        }
    }
}
