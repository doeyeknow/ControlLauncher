package app.control.launcher;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.view.View;
import android.widget.Toast;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * 3.313 Camera menu adapter. Tim chose
 * "Camera module from scratch": all
 * camera behaviour lives in the one
 * clean CameraModule313; this class
 * only keeps the ring/smali hook API
 * (parent 15 items, open/choose/volume/
 * pill) and the system-intent roads
 * (Gallery/QR/settings) for the
 * viewfinder-off road.
 */
public final class CameraMenu294 {

    private CameraMenu294() {
    }

    public static final String MARKER =
            "camera-menu-3.313";
    public static final String MARKER299 =
            "camera-module-3.313";
    public static final int PARENT = 15;

    public static final String[] LABELS = {
            "Photo", "Video", "Selfie",
            "Front video", "QR scan",
            "Gallery", "Flash", "Timer",
            "Camera settings"};
    public static final int[] GLYPHS = {
            15, 36, 19, 36, 25, 8, 5, 12, 6};

    public static final int KIND_PHOTO = 0;
    public static final int KIND_VIDEO = 1;
    public static final int KIND_QR = 2;
    public static final int KIND_GALLERY = 3;
    public static final int KIND_FLASH = 4;
    public static final int KIND_TIMER = 5;
    public static final int KIND_SETTINGS = 6;

    public static int modeKind294(int index) {
        switch (index) {
            case 0:
            case 2:
                return KIND_PHOTO;
            case 1:
            case 3:
                return KIND_VIDEO;
            case 4:
                return KIND_QR;
            case 5:
                return KIND_GALLERY;
            case 6:
                return KIND_FLASH;
            case 7:
                return KIND_TIMER;
            default:
                return KIND_SETTINGS;
        }
    }

    /** Pure capture state: 0 idle,
     *  1 countdown, 2 capturing,
     *  3 recording. */
    public static int nextCaptureState294(
            int state, int index) {
        int kind = modeKind294(index);
        if (state == 3 || state == 1) {
            return 0;
        }
        if (state == 2) return 2;
        if (kind == KIND_PHOTO) return 2;
        if (kind == KIND_VIDEO) return 3;
        return 0;
    }

    public static int lensFacing294(
            int index) {
        return index == 2 || index == 3
                ? 1 : 0;
    }

    public static final int FLASH_AUTO = 0;
    public static final int FLASH_ON = 1;
    public static final int FLASH_OFF = 2;
    public static final String[] FLASH_NAMES =
            {"Auto", "On", "Off"};
    public static final int[] TIMER_SECONDS =
            {0, 3, 10};
    public static final String[] TIMER_NAMES =
            {"Off", "3s", "10s"};

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx
                .getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    public static int flashState(Context ctx) {
        try {
            int v = prefs(ctx).getInt(
                    "camera_flash_294",
                    FLASH_AUTO);
            return v < 0 || v > 2
                    ? FLASH_AUTO : v;
        } catch (Throwable ignored) {
            return FLASH_AUTO;
        }
    }

    public static int timerState(Context ctx) {
        try {
            int v = prefs(ctx).getInt(
                    "camera_timer_294", 0);
            return v < 0 || v > 2 ? 0 : v;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static int nextFlash294(int cur) {
        return (Math.max(0,
                Math.min(2, cur)) + 1) % 3;
    }

    public static int nextTimer294(int cur) {
        return (Math.max(0,
                Math.min(2, cur)) + 1) % 3;
    }

    // ---- hierarchy API (clean module) ----
    public static int level299() {
        return CameraModule313.level313();
    }

    public static void backToMain299(
            View view) {
        CameraModule313.backToMain(view);
    }

    public static void resetLevel299() {
        CameraModule313.resetLevel();
    }

    public static List<Object> items(
            Context ctx) {
        List<Object> out = new ArrayList<>();
        for (CameraModule313.Entry e
                : CameraModule313
                        .entries(ctx)) {
            Object it = e.action
                            == CameraModule313
                                    .ACT_CAPTURE_ITEM
                    ? captureItem319(ctx, e)
                    : glyphItem(e.label,
                            e.glyph,
                            e.detail);
            if (it != null) out.add(it);
        }
        return out;
    }

    public static int itemCount298(
            Context ctx) {
        return Math.max(1,
                CameraModule313
                        .entries(ctx).size());
    }

    public static int frontIndex298(
            View view) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "frontIndex");
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof Number) {
                return ((Number) r).intValue();
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    public static void stepNext298(
            View view) {
        try {
            int count = itemCount298(
                    view.getContext());
            int next = CameraModule313
                    .nextIndex313(
                            frontIndex298(view),
                            count);
            try {
                Method spinTo = view.getClass()
                        .getDeclaredMethod(
                                "spinTo", int.class,
                                long.class);
                spinTo.setAccessible(true);
                spinTo.invoke(view, next,
                        android.os.SystemClock
                                .uptimeMillis());
            } catch (Throwable ignored) {
                setSpin313(view, next);
            }
            view.invalidate();
        } catch (Throwable ignored) {
        }
    }

    public static void shutter298(View view) {
        CameraModule313.shutter(view);
    }

    public static String pillLabel294(
            Context ctx, int index) {
        return CameraModule313.pillLabel(
                ctx, index);
    }

    public static String[] intentSpec294(
            int index, int flash, int timer) {
        String flashExtra = "flash="
                + FLASH_NAMES[Math.max(0,
                        Math.min(2, flash))];
        String timerExtra = "timerSeconds="
                + TIMER_SECONDS[Math.max(0,
                        Math.min(2, timer))];
        switch (index) {
            case 0:
                return new String[]{
                        "android.media.action"
                                + ".IMAGE_CAPTURE",
                        "", flashExtra + ","
                                + timerExtra};
            case 1:
                return new String[]{
                        "android.media.action"
                                + ".VIDEO_CAPTURE",
                        "", flashExtra + ","
                                + timerExtra};
            case 2:
                return new String[]{
                        "android.media.action"
                                + ".IMAGE_CAPTURE",
                        "", "front=true,"
                                + flashExtra + ","
                                + timerExtra};
            case 3:
                return new String[]{
                        "android.media.action"
                                + ".VIDEO_CAPTURE",
                        "", "front=true,"
                                + flashExtra + ","
                                + timerExtra};
            case 5:
                return new String[]{
                        "android.intent.action"
                                + ".MAIN",
                        "android.intent"
                                + ".category"
                                + ".APP_GALLERY",
                        ""};
            case 4:
                return new String[]{
                        "com.google.zxing"
                                + ".client.android"
                                + ".SCAN",
                        "", "SCAN_MODE="
                                + "QR_CODE_MODE"};
            case 8:
                return new String[]{
                        "android.settings"
                                + ".APPLICATION"
                                + "_DETAILS_SETTINGS",
                        "package:<camera-app>",
                        ""};
            default:
                return new String[]{"", "", ""};
        }
    }

    private static Object glyphItem(
            String label, int glyph,
            String detail) {
        try {
            Class<?> item = Class.forName(
                    "app.control.launcher"
                            + ".RingItems$Item");
            Object it = item.getMethod("glyph",
                    String.class, int.class,
                    Class.forName(
                            "app.control.launcher"
                                    + ".RingItems"
                                    + "$Action"))
                    .invoke(null, label, glyph,
                            null);
            if (detail != null) {
                item.getField("detail").set(it,
                        detail);
            }
            return it;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 3.319 capture ring item:
     *  thumbnail drawable (photo/video
     *  badge drawn in) with glyph kept
     *  so the slider strip includes it;
     *  RAW/no-thumb falls back glyph. */
    private static Object captureItem319(
            Context ctx,
            CameraModule313.Entry e) {
        try {
            if (e.thumb319 == null) {
                return glyphItem(e.label,
                        e.glyph, e.detail);
            }
            // 3.321 (Tim): images in the
            // circle -- thumbnail
            // centre-cropped and
            // circle-clipped inside the
            // ring icon circle.
            int side = Math.max(48,
                    Math.min(192, Math.min(
                            e.thumb319
                                    .getWidth(),
                            e.thumb319
                                    .getHeight())));
            Bitmap bmp = Bitmap
                    .createBitmap(side, side,
                            Bitmap.Config
                                    .ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            Path clip = new Path();
            clip.addCircle(side / 2f,
                    side / 2f, side / 2f,
                    Path.Direction.CW);
            canvas.clipPath(clip);
            float scale = Math.max(
                    (float) side
                            / e.thumb319
                                    .getWidth(),
                    (float) side
                            / e.thumb319
                                    .getHeight());
            float dw = e.thumb319
                    .getWidth() * scale;
            float dh = e.thumb319
                    .getHeight() * scale;
            canvas.drawBitmap(e.thumb319,
                    null,
                    new android.graphics
                            .RectF(
                            (side - dw) / 2f,
                            (side - dh) / 2f,
                            (side + dw) / 2f,
                            (side + dh) / 2f),
                    new Paint(
                            Paint.FILTER_BITMAP_FLAG));
            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            float w = bmp.getWidth();
            float h = bmp.getHeight();
            float r = Math.min(w, h)
                    * 0.16f;
            float cx = w - r - 4f;
            float cy = h - r - 4f;
            boolean video = e.glyph == 36;
            paint.setStyle(
                    Paint.Style.FILL);
            paint.setColor(video
                    ? 0xE6FF3040
                    : 0xE62FE6FF);
            canvas.drawCircle(cx, cy, r,
                    paint);
            paint.setColor(Color.WHITE);
            if (video) {
                Path tri = new Path();
                tri.moveTo(cx - r * 0.35f,
                        cy - r * 0.5f);
                tri.lineTo(cx - r * 0.35f,
                        cy + r * 0.5f);
                tri.lineTo(cx + r * 0.55f,
                        cy);
                tri.close();
                canvas.drawPath(tri, paint);
            } else {
                canvas.drawCircle(cx, cy,
                        r * 0.38f, paint);
            }
            Drawable drawable =
                    new BitmapDrawable(
                            ctx.getResources(),
                            bmp);
            Class<?> item = Class.forName(
                    "app.control.launcher"
                            + ".RingItems$Item");
            java.lang.reflect.Constructor<?>
                    ctor = item
                            .getDeclaredConstructor(
                                    String.class,
                                    int.class,
                                    Drawable.class,
                                    Class.forName(
                                            "app.control.launcher"
                                                    + ".RingItems"
                                                    + "$Item"
                                                    + "$IconSource"),
                                    String.class,
                                    int.class,
                                    Class.forName(
                                            "app.control.launcher"
                                                    + ".RingItems"
                                                    + "$Action"));
            ctor.setAccessible(true);
            Object it = ctor.newInstance(
                    e.label, e.glyph,
                    drawable, null, null, 0,
                    null);
            if (e.detail != null) {
                item.getField("detail").set(
                        it, e.detail);
            }
            return it;
        } catch (Throwable ignored) {
            return glyphItem(e.label,
                    e.glyph, e.detail);
        }
    }

    // ---- open roads ----
    public static void openSubmenu(
            View view) {
        openSubmenuAt(view, 2);
    }

    public static void openSubmenuAt(
            View view, int atMode) {
        try {
            if (view == null) return;
            Context ctx = view.getContext();
            if (!Modules.isEnabled(ctx,
                    Modules.CAMERA_MENU)) {
                Toast.makeText(ctx,
                        "Camera menu module is "
                                + "off (Finder "
                                + "Settings \u2192 "
                                + "Modules)",
                        Toast.LENGTH_LONG)
                        .show();
                return;
            }
            Modules.refresh(ctx);
            // 3.317 search must not remain
            // visible over Camera (shot
            // 832 search bar at bottom).
            RingZoom.forceHideSearch292(ctx,
                    "camera-open317");
            RingZoom.setParentPivot294(view,
                    PARENT);
            RingZoom.onOpenSubmenu(view);
            setField(view, "parent",
                    Integer.valueOf(PARENT));
            setField(view, "optionsParent",
                    Integer.valueOf(-1));
            setField(view, "inspectorMode",
                    Boolean.FALSE);
            setField(view, "customTitle",
                    "Camera");
            setField(view, "itemsLoading",
                    Boolean.FALSE);
            // Clean module entry defaults:
            // back logical, Modes only;
            // swipe flips facing/type.
            CameraModule313.enter(view);
            setField(view, "items",
                    items(ctx));
            setSpin313(view, 0);
            rebuildIndex(view);
            view.invalidate();
            // 3.321: sync(true) re-showed
            // bar after camera-open hide;
            // hide again with parent set.
            RingZoom.forceHideSearchFieldOnly292(
                    view, "camera-321");
            StartupGuard.breadcrumb(ctx,
                    MARKER + " open");
        } catch (Throwable ignored) {
        }
    }

    public static boolean openFromHome294(
            Activity activity) {
        try {
            if (activity == null) return false;
            if (!Modules.isEnabled(activity,
                    Modules.CAMERA_MENU)) {
                Toast.makeText(activity,
                        "Camera menu module is "
                                + "off (Finder "
                                + "Settings \u2192 "
                                + "Modules)",
                        Toast.LENGTH_LONG)
                        .show();
                return true;
            }
            AppMask.openMainRing(activity);
            Field f = activity.getClass()
                    .getDeclaredField(
                            "circleMenu");
            f.setAccessible(true);
            Object menu = f.get(activity);
            if (menu instanceof View) {
                openSubmenu((View) menu);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** Hook: CircleMenuView.choose. */
    public static boolean ringChoose(
            View view, int index) {
        try {
            if (view == null) return false;
            int parent = intField(view,
                    "parent", -1);
            if (parent == PARENT) {
                if (index >= 0
                        && index < itemCount298(
                                view.getContext())) {
                    boolean finger = false;
                    try {
                        Field ff = view
                                .getClass()
                                .getDeclaredField(
                                        "fingerDown");
                        ff.setAccessible(true);
                        finger = ff
                                .getBoolean(view);
                    } catch (Throwable ignored) {
                    }
                    if (!Modules.isEnabled(
                            view.getContext(),
                            Modules
                                    .CAMERA_VIEWFINDER)) {
                        actExternal(view, index,
                                finger);
                    } else {
                        CameraModule313.act(
                                view, index,
                                finger);
                    }
                }
                return true;
            }
            if (parent < 0 && Modules
                    .displayToInternal(index,
                            Modules
                                    .locationOnCached(),
                            Modules
                                    .cameraOnCached())
                    == -3) {
                openSubmenu(view);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** Viewfinder module OFF: icon-only
     *  submenu, system camera intents. */
    private static void actExternal(
            View view, int index,
            boolean fingerTap) {
        Context ctx = view.getContext();
        List<CameraModule313.Entry> es =
                CameraModule313.entries(ctx);
        if (index < 0 || index >= es.size()) {
            return;
        }
        CameraModule313.Entry e =
                es.get(index);
        switch (e.action) {
            case CameraModule313.ACT_ENTER:
                RingZoom.onOpenSubmenu(view);
                CameraModule313.setLevel(
                        view, e.level);
                setSpin313(view, 0);
                break;
            case CameraModule313.ACT_CAPTURE:
                RingZoom.closeRingHost290(
                        view);
                launchExternal(ctx,
                        CameraModule313
                                        .front314()
                                ? 2 : 0);
                break;
            case CameraModule313.ACT_RECORD:
                RingZoom.closeRingHost290(
                        view);
                launchExternal(ctx,
                        CameraModule313
                                        .front314()
                                ? 3 : 1);
                break;
            case CameraModule313
                    .ACT_CYCLE_FLASH:
                cycleFlash(view);
                break;
            case CameraModule313
                    .ACT_CYCLE_TIMER:
                cycleTimer(view);
                break;
            case CameraModule313.ACT_GALLERY:
                RingZoom.closeRingHost290(
                        view);
                launchExternal(ctx, 5);
                break;
            case CameraModule313
                    .ACT_CAPTURE_ITEM:
                // Viewfinder off: open the
                // capture in system viewer.
                try {
                    Intent i = new Intent(
                            Intent.ACTION_VIEW);
                    i.setDataAndType(
                            Uri.parse(
                                    e.cameraId),
                            e.glyph == 36
                                    ? "video/*"
                                    : "image/*");
                    i.addFlags(Intent
                            .FLAG_GRANT_READ_URI_PERMISSION);
                    ctx.startActivity(i);
                } catch (Throwable ignored) {
                    Toast.makeText(ctx,
                            "No viewer for "
                                    + "capture",
                            Toast.LENGTH_SHORT)
                            .show();
                }
                break;
            case CameraModule313.ACT_QR:
                RingZoom.closeRingHost290(
                        view);
                launchExternal(ctx, 4);
                break;
            case CameraModule313.ACT_INFO:
                CameraModule313.showInfo(ctx);
                break;
            case CameraModule313.ACT_SYSTEM:
                RingZoom.closeRingHost290(
                        view);
                CameraModule313
                        .launchSystemCamera(ctx);
                break;
            case CameraModule313
                    .ACT_SYSTEM_SETTINGS:
                RingZoom.closeRingHost290(
                        view);
                launchExternal(ctx, 8);
                break;
            case CameraModule313.ACT_RESET:
                CameraModule313.resetCamera(
                        ctx, view);
                break;
            default:
                Toast.makeText(ctx,
                        e.label + " needs the "
                                + "viewfinder "
                                + "module on",
                        Toast.LENGTH_SHORT)
                        .show();
                break;
        }
    }

    public static void refreshItems(
            View view) {
        setField(view, "items",
                items(view.getContext()));
        rebuildIndex(view);
        view.invalidate();
    }

    public static void cycleFlash(View view) {
        Context ctx = view.getContext();
        int next = nextFlash294(
                flashState(ctx));
        prefs(ctx).edit().putInt(
                "camera_flash_294", next)
                .apply();
        refreshItems(view);
        Toast.makeText(ctx,
                "Flash " + FLASH_NAMES[next],
                Toast.LENGTH_SHORT).show();
    }

    public static void cycleTimer(View view) {
        Context ctx = view.getContext();
        int next = nextTimer294(
                timerState(ctx));
        prefs(ctx).edit().putInt(
                "camera_timer_294", next)
                .apply();
        refreshItems(view);
        Toast.makeText(ctx,
                "Timer " + TIMER_NAMES[next],
                Toast.LENGTH_SHORT).show();
    }

    // ---- reflection helpers ----
    private static void setField(Object o,
            String name, Object value) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            if (value instanceof Integer) {
                f.setInt(o, ((Integer) value)
                        .intValue());
            } else if (value instanceof Boolean) {
                f.setBoolean(o,
                        ((Boolean) value)
                                .booleanValue());
            } else {
                f.set(o, value);
            }
        } catch (Throwable ignored) {
        }
    }

    private static int intField(Object o,
            String name, int def) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            return f.getInt(o);
        } catch (Throwable ignored) {
            return def;
        }
    }

    public static void setSpin313(
            View view, int at) {
        try {
            Field f = view.getClass()
                    .getDeclaredField("spin");
            f.setAccessible(true);
            Object spin = f.get(view);
            Method m = spin.getClass()
                    .getDeclaredMethod(
                            "setOffset",
                            double.class);
            m.setAccessible(true);
            int maxIdx = Math.max(0,
                    itemCount298(
                            view.getContext())
                            - 1);
            m.invoke(spin,
                    (double) Math.max(0,
                            Math.min(maxIdx,
                                    at)));
        } catch (Throwable ignored) {
        }
    }

    private static void rebuildIndex(
            View view) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "rebuildLetterIndex");
            m.setAccessible(true);
            m.invoke(view);
        } catch (Throwable ignored) {
        }
    }

    // ---- system intent roads ----
    private static Intent captureIntent(
            Context ctx, boolean video,
            boolean front) {
        Intent i = new Intent(video
                ? "android.media.action"
                        + ".VIDEO_CAPTURE"
                : "android.media.action"
                        + ".IMAGE_CAPTURE");
        if (front) {
            i.putExtra(
                    "android.intent.extras"
                            + ".CAMERA_FACING", 1);
            i.putExtra(
                    "android.intent.extra"
                            + ".USE_FRONT_CAMERA",
                    true);
            i.putExtra(
                    "android.intent.extras"
                            + ".LENS_FACING_FRONT",
                    1);
        }
        i.putExtra("com.control.camera.FLASH",
                FLASH_NAMES[flashState(ctx)]);
        i.putExtra(
                "com.control.camera"
                        + ".TIMER_SECONDS",
                TIMER_SECONDS[timerState(ctx)]);
        return i;
    }

    private static String resolvePkg(
            Context ctx, Intent i) {
        try {
            ResolveInfo ri = ctx
                    .getPackageManager()
                    .resolveActivity(i,
                            PackageManager
                                    .MATCH_DEFAULT_ONLY);
            if (ri != null
                    && ri.activityInfo != null) {
                return ri.activityInfo
                        .packageName;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean start(
            Context ctx, Intent i) {
        try {
            String pkg = resolvePkg(ctx, i);
            if (pkg != null) {
                SuspendRecovery281
                        .ensureLaunchable289(
                                ctx, pkg);
            }
            String act = i.getAction();
            boolean capture = act != null
                    && (act.endsWith(
                                    "IMAGE_CAPTURE")
                            || act.endsWith(
                                    "VIDEO_CAPTURE"));
            if (capture) {
                // Plain new-task, NO launch
                // bounds/options (bounds
                // triggered freeform chrome).
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void launchExternal(
            Context ctx, int index) {
        boolean ok = false;
        switch (index) {
            case 0:
                ok = start(ctx, captureIntent(
                        ctx, false, false));
                break;
            case 1:
                ok = start(ctx, captureIntent(
                        ctx, true, false));
                break;
            case 2:
                ok = start(ctx, captureIntent(
                        ctx, false, true));
                break;
            case 3:
                ok = start(ctx, captureIntent(
                        ctx, true, true));
                break;
            case 5: {
                Intent gallery = new Intent(
                        Intent.ACTION_MAIN);
                gallery.addCategory(
                        "android.intent"
                                + ".category"
                                + ".APP_GALLERY");
                ok = resolvePkg(ctx, gallery)
                        != null
                        && start(ctx, gallery);
                if (!ok) {
                    Intent view = new Intent(
                            Intent.ACTION_VIEW);
                    view.setType("image/*");
                    ok = start(ctx, view);
                }
                if (!ok) {
                    Intent pick = new Intent(
                            Intent.ACTION_PICK);
                    pick.setType("image/*");
                    ok = start(ctx, pick);
                }
                break;
            }
            case 4: {
                Intent scan = new Intent(
                        "com.google.zxing"
                                + ".client.android"
                                + ".SCAN");
                scan.putExtra("SCAN_MODE",
                        "QR_CODE_MODE");
                ok = resolvePkg(ctx, scan)
                        != null
                        && start(ctx, scan);
                if (!ok) {
                    Intent lens = new Intent(
                            Intent.ACTION_MAIN);
                    lens.setPackage(
                            "com.google.ar.lens");
                    ok = resolvePkg(ctx, lens)
                            != null
                            && start(ctx, lens);
                }
                if (!ok) {
                    Toast.makeText(ctx,
                            "No QR scanner app "
                                    + "found \u2014 "
                                    + "opening "
                                    + "camera",
                            Toast.LENGTH_LONG)
                            .show();
                    ok = start(ctx,
                            captureIntent(ctx,
                                    false, false));
                }
                break;
            }
            case 8: {
                String pkg = resolvePkg(ctx,
                        captureIntent(ctx, false,
                                false));
                if (pkg != null) {
                    Intent details = new Intent(
                            "android.settings"
                                    + ".APPLICATION"
                                    + "_DETAILS"
                                    + "_SETTINGS",
                            Uri.parse("package:"
                                    + pkg));
                    ok = start(ctx, details);
                }
                if (!ok) {
                    ok = start(ctx, new Intent(
                            "android.settings"
                                    + ".SETTINGS"));
                }
                break;
            }
            default:
                break;
        }
        StartupGuard.breadcrumb(ctx, MARKER
                + " launch index=" + index
                + " ok=" + ok);
        if (!ok && index >= 0
                && index < LABELS.length) {
            Toast.makeText(ctx,
                    LABELS[index]
                            + ": no app found to "
                            + "handle this",
                    Toast.LENGTH_LONG).show();
        }
    }
}
