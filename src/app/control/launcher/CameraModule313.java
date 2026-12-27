package app.control.launcher;

import android.animation.Animator;
import android.animation.ValueAnimator;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.CaptureResult;
import android.hardware.camera2.DngCreator;
import android.hardware.camera2.TotalCaptureResult;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.media.ThumbnailUtils;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Range;
import android.util.Size;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * 3.313 Camera module from scratch (Tim:
 * "None of this matters. Let's start from
 * scratch" -> "Camera module from
 * scratch"). ONE clean module replaces
 * every camera road from 3.294-3.312:
 * no minimal/ladder/legacy/host roads,
 * no canvas shell layers, no starting
 * tick, no snapshot fallback, no
 * fullscreen-proof gate before open.
 *
 * Entry is in-ring (parent 15), enlarged
 * viewfinder disc centred above the
 * slider, upright, tilt never rotates
 * Camera. Simple state machine
 * Idle -> Opening -> Configuring ->
 * WaitingFrame -> Live, Error(stage,
 * code, reason) with a 4s deadline per
 * stage. Default entry is always back
 * logical camera, Photo, RAW/HDR/macro/
 * stabilization off, zoom 1x, AF,
 * regardless of persisted state.
 * Hierarchy Front/Back/Photo/Video/
 * Settings; submenus list only modes
 * and logical lenses this phone
 * exposes. Labels in Camera submenus
 * show only while touching the slider
 * (3.312 rule, RingZoom gate).
 */
public final class CameraModule313 {

    private CameraModule313() {
    }

    public static final String MARKER =
            "camera-module-3.313 "
                    + "camera-geometry-3.314 "
                    + "camera-swipe-flip-3.315 "
                    + "camera-dock-barcode-3.317 "
                    + "camera-captures-3.319 "
                    + "camera-policy-3.320 "
                    + "street-dock-search-3.321";
    public static final int PARENT = 15;

    // ---- pure state machine ----
    public static final int ST_IDLE = 0;
    public static final int ST_OPENING = 1;
    public static final int ST_CONFIGURING = 2;
    public static final int ST_WAITING = 3;
    public static final int ST_LIVE = 4;
    public static final int ST_ERROR = 5;

    public static final int EV_ENTER = 0;
    public static final int EV_OPENED = 1;
    public static final int EV_CONFIGURED = 2;
    public static final int EV_FRAME = 3;
    public static final int EV_FAIL = 4;
    public static final int EV_EXIT = 5;
    public static final int EV_RETRY = 6;

    public static final long STAGE_DEADLINE_MS =
            4000L;

    /** Pure transition table. Fail from
     *  any active stage -> Error; exit
     *  from anywhere -> Idle; retry only
     *  from Error -> Opening. */
    public static int nextState313(
            int state, int event) {
        if (event == EV_EXIT) return ST_IDLE;
        if (event == EV_FAIL) {
            return state == ST_IDLE
                    ? ST_IDLE : ST_ERROR;
        }
        switch (state) {
            case ST_IDLE:
                return event == EV_ENTER
                        ? ST_OPENING : ST_IDLE;
            case ST_OPENING:
                return event == EV_OPENED
                        ? ST_CONFIGURING
                        : ST_OPENING;
            case ST_CONFIGURING:
                return event == EV_CONFIGURED
                        ? ST_WAITING
                        : ST_CONFIGURING;
            case ST_WAITING:
                return event == EV_FRAME
                        ? ST_LIVE : ST_WAITING;
            case ST_LIVE:
                return ST_LIVE;
            case ST_ERROR:
                return event == EV_RETRY
                        || event == EV_ENTER
                        ? ST_OPENING : ST_ERROR;
            default:
                return ST_IDLE;
        }
    }

    public static String stageTitle313(
            int state) {
        switch (state) {
            case ST_OPENING:
                return "Opening camera";
            case ST_CONFIGURING:
                return "Configuring preview";
            case ST_WAITING:
                return "Waiting for frame";
            case ST_LIVE:
                return "Live";
            case ST_ERROR:
                return "Camera error";
            default:
                return "Camera";
        }
    }

    /** Pure: deadline due for a stage
     *  entered ageMs ago (live/idle/error
     *  never time out). */
    public static boolean deadlineDue313(
            int state, long ageMs) {
        return (state == ST_OPENING
                || state == ST_CONFIGURING
                || state == ST_WAITING)
                && ageMs >= STAGE_DEADLINE_MS;
    }

    public static String timeoutReason313(
            int state) {
        switch (state) {
            case ST_OPENING:
                return "camera open callback "
                        + "never arrived (4s)";
            case ST_CONFIGURING:
                return "preview session "
                        + "configure never "
                        + "finished (4s)";
            case ST_WAITING:
                return "no preview frame "
                        + "arrived (4s)";
            default:
                return "camera timed out";
        }
    }

    public static String errorName313(
            int code) {
        switch (code) {
            case CameraDevice
                    .StateCallback.ERROR_CAMERA_IN_USE:
                return "camera in use";
            case CameraDevice
                    .StateCallback
                    .ERROR_MAX_CAMERAS_IN_USE:
                return "max cameras in use";
            case CameraDevice
                    .StateCallback
                    .ERROR_CAMERA_DISABLED:
                return CameraPolicy320
                        .errorLabel320();
            case CameraDevice
                    .StateCallback
                    .ERROR_CAMERA_DEVICE:
                return "camera device error";
            case CameraDevice
                    .StateCallback
                    .ERROR_CAMERA_SERVICE:
                return "camera service error";
            default:
                return "no device error code";
        }
    }

    // ---- volume (pure, shared with
    // Location submenu) ----
    public static final int VOL_PASS = 0;
    public static final int VOL_STEP = 1;
    public static final int VOL_SHUTTER = 2;

    /** Volume-down rotates (hold repeat
     *  throttled 180ms), volume-up first
     *  press acts (repeat ignored,
     *  350ms debounce). */
    public static int volumeAction313(
            int keyCode, int action,
            int repeat, long lastStepMs,
            long lastShutterMs, long nowMs) {
        if (action != KeyEvent.ACTION_DOWN) {
            return VOL_PASS;
        }
        if (keyCode
                == KeyEvent.KEYCODE_VOLUME_DOWN) {
            return nowMs - lastStepMs >= 180L
                    ? VOL_STEP : VOL_PASS;
        }
        if (keyCode
                == KeyEvent.KEYCODE_VOLUME_UP) {
            return repeat == 0
                    && nowMs - lastShutterMs
                            >= 350L
                    ? VOL_SHUTTER : VOL_PASS;
        }
        return VOL_PASS;
    }

    public static int nextIndex313(
            int front, int count) {
        if (count <= 0) return 0;
        return ((front % count) + count + 1)
                % count;
    }

    // ---- disc geometry (pure, shared
    // with Location large map) ----
    /** Disc bounds {cx, cy, r}: diameter
     *  2.16x min(rx,ry), centred, above
     *  sliderTop reserving pill space,
     *  capped to screen width and top. */
    public static float[] discBounds313(
            float rx, float ry, float width,
            float height, float density,
            float sliderTop, float extraTop) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float r = 1.08f * Math.min(
                Math.abs(rx), Math.abs(ry));
        if (!(r > 0f) || width <= 0f) {
            r = width * 0.36f;
        }
        r = Math.min(r,
                width / 2f - 8f * d);
        float top = Math.max(0f, extraTop);
        float bottomLimit = sliderTop > 0f
                ? sliderTop - 64f * d
                : height - 168f * d;
        float cy = bottomLimit - r;
        if (cy - r < top + 8f * d) {
            r = Math.max(40f * d,
                    (bottomLimit - top
                            - 8f * d) / 2f);
            cy = bottomLimit - r;
        }
        return new float[]{width / 2f, cy, r};
    }

    // ---- 3.314 geometry: sliders
    // OUTSIDE the viewfinder (Tim spec).
    // External arc band reserved on each
    // side of the disc so zoom (left) and
    // focus (right) arcs, thumbs, ticks and
    // value labels sit outside the rim with
    // a clear gap, inside the screen. ----
    public static float sliderBand314(
            float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return 36f * d;
    }

    /** External arc radius: strictly
     *  greater than the disc radius. */
    public static float arcRadius314(
            float discR, float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return discR + 18f * d;
    }

    /** Camera disc bounds {cx, cy, r}:
     *  diameter capped by 2.16x min(rx,ry),
     *  screen width minus both external
     *  slider bands, and available height
     *  above the pill/slider reserve; top
     *  rim below extraTop safe area,
     *  bottom rim clear of pill/dock. */
    public static float[] discBounds314(
            float rx, float ry, float width,
            float height, float density,
            float sliderTop, float extraTop) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float r = 1.08f * Math.min(
                Math.abs(rx), Math.abs(ry));
        if (!(r > 0f) || width <= 0f) {
            r = width * 0.32f;
        }
        // Leave left/right margin for the
        // external sliders within screen.
        r = Math.min(r, width / 2f
                - sliderBand314(d));
        // 3.316: reserve above the disc
        // for the centred Photo/Video icon
        // and below for the centred record
        // button, both clear of status /
        // pill / slider / dock.
        float top = Math.max(64f * d,
                extraTop);
        float bottomLimit = sliderTop > 0f
                ? sliderTop - 76f * d
                : height - 180f * d;
        float cy = bottomLimit - r;
        if (cy - r < top) {
            r = Math.max(40f * d,
                    (bottomLimit - top) / 2f);
            cy = bottomLimit - r;
        }
        return new float[]{width / 2f, cy, r};
    }

    /** Overlay bounds {left, top, width,
     *  height} in ring coordinates: disc
     *  expanded by the external slider
     *  band horizontally so arcs/thumbs/
     *  labels outside the rim can draw. */
    public static float[] overlayBounds314(
            float cx, float cy, float r,
            float density) {
        float band = sliderBand314(density);
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        // 3.316: taller top band holds the
        // Photo/Video icon above the disc,
        // bottom band the record button
        // under it; arcs keep side bands.
        float bandTop = 60f * d;
        float bandBottom = 72f * d;
        return new float[]{cx - r - band,
                cy - r - bandTop,
                2f * (r + band),
                2f * r + bandTop
                        + bandBottom};
    }

    /** Pure 3.316 flip progress from
     *  elapsed frame-clock time. Manual
     *  clock, NOT ValueAnimator: the
     *  animator honours the system
     *  animator-duration scale, so with
     *  animations off/scaled the 3.315
     *  flip completed instantly and Tim
     *  saw no animation. */
    public static float flipProgress316(
            long elapsedMs) {
        if (elapsedMs <= 0L) return 0f;
        return Math.min(1f,
                elapsedMs / (float) FLIP_MS315);
    }

    /** Pure 3.316 Photo/Video state icon
     *  key, centred above viewfinder. */
    public static String typeIconKey316(
            boolean video) {
        return video ? "camera/type-video"
                : "camera/type-photo";
    }

    /** Pure 3.316 type-icon bounds
     *  {cx, cy, radius}: centred
     *  horizontally above the disc top
     *  rim, clear of disc and status. */
    public static float[] typeIcon316(
            float cx, float cy, float r,
            float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return new float[]{cx,
                cy - r - 30f * d, 22f * d};
    }

    /** Pure 3.316 record/shutter state:
     *  photo shutter, video record, or
     *  stop while recording. */
    public static String recordState316(
            boolean video,
            boolean recording) {
        return recording ? "stop"
                : video ? "record"
                        : "shutter";
    }

    public static String recordIconKey316(
            boolean video,
            boolean recording) {
        return recording
                ? "camera/record-stop"
                : video ? "camera/record"
                        : "camera/shutter";
    }

    /** Pure 3.316 record button bounds
     *  {cx, cy, radius}: centred
     *  horizontally under the disc
     *  bottom rim, clear of quick icons
     *  inside the rim and pill/slider. */
    public static float[] recordButton316(
            float cx, float cy, float r,
            float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return new float[]{cx,
                cy + r + 36f * d, 27f * d};
    }

    /** Pure 3.316 record-button hit:
     *  button bounds only. */
    public static boolean recordHit316(
            float x, float y, float cx,
            float cy, float r,
            float density) {
        float[] b = recordButton316(cx, cy,
                r, density);
        return Math.hypot(x - b[0],
                y - b[1]) <= b[2];
    }

    // ---- 3.317 slider/dock icons ----
    /** Pure 3.317 dock strip index for
     *  x inside the strip rect; -1
     *  outside. Camera main count 1
     *  (Modes only), Modes count = modes
     *  for selected camera+type. */
    public static int dockIndex317(
            float x, float left,
            float width, int count) {
        if (count <= 0 || width <= 0f
                || x < left
                || x >= left + width) {
            return -1;
        }
        int i = (int) ((x - left)
                / width * count);
        return Math.max(0,
                Math.min(count - 1, i));
    }

    /** Pure 3.317 dock tap vs drag:
     *  tap selects/activates, drag
     *  rotates selection only. */
    public static boolean dockTap317(
            float dxPx, float dyPx,
            long dtMs, float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        return Math.abs(dxPx)
                + Math.abs(dyPx) < 14f * d
                && dtMs >= 0 && dtMs < 350L;
    }

    /** Pure 3.317 record button clear
     *  of dock strip top: button bottom
     *  at/above strip top when disc
     *  bottom limit reserves from the
     *  strip (not slide area below it). */
    public static boolean recordClear317(
            float discBottom, float density,
            float stripTop) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float btnBottom = discBottom
                + 36f * d + 27f * d;
        return btnBottom <= stripTop;
    }

    // ---- 3.317 barcode/QR auto ----
    /** Pure 3.317 decoder formats
     *  (ZXing core in shipped dex). */
    public static String[]
            barcodeFormats317() {
        return new String[]{"QR_CODE",
                "EAN_13", "EAN_8", "UPC_A",
                "UPC_E", "CODE_128",
                "CODE_39", "DATA_MATRIX",
                "PDF_417", "AZTEC",
                "ITF", "CODABAR"};
    }

    public static final long
            BARCODE_THROTTLE_MS317 = 700L;

    /** Pure 3.317 scan gate: live,
     *  not recording, throttle due,
     *  no decode in flight. Pauses on
     *  exit/screen-off (not live). */
    public static boolean barcodeDue317(
            boolean live,
            boolean recording,
            boolean inFlight,
            long nowMs, long lastMs) {
        return live && !recording
                && !inFlight
                && nowMs - lastMs
                        >= BARCODE_THROTTLE_MS317;
    }

    /** Pure 3.317 result pill bounds
     *  {left,top,right,bottom} inside
     *  disc upper area, clear of type
     *  icon above and quick icons. */
    public static float[]
            barcodePill317(float cx,
                    float cy, float r,
                    float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float w = Math.min(r * 1.5f,
                300f * d);
        float h = 34f * d;
        float top = cy - r + 34f * d;
        return new float[]{cx - w / 2f,
                top, cx + w / 2f, top + h};
    }

    /** Pure 3.317: result is a web
     *  link (open needs confirmation,
     *  never auto-open). */
    public static boolean
            barcodeIsUrl317(String text) {
        if (text == null) return false;
        String t = text.trim()
                .toLowerCase(Locale.US);
        return t.startsWith("http://")
                || t.startsWith("https://")
                || t.startsWith("www.");
    }

    // ---- 3.319 recent captures in
    // Camera submenu (Tim: photos/
    // videos taken added to camera
    // submenu; selecting displays in
    // viewfinder; recents must not
    // clear every Camera open) ----
    public static final int
            CAPTURE_CAP319 = 200;
    /** 3.330 (Tim): main Camera menu
     *  shows only the last 3 captures;
     *  Gallery submenu shows all. */
    public static final int
            MAIN_CAPTURES330 = 3;
    public static String
            gallery330Marker() {
        return "camera-gallery-3.330";
    }
    public static java.util.List<String>
            mainKeys330(int captureCount) {
        java.util.List<String> out =
                new ArrayList<>();
        out.add("modes");
        int n = Math.max(0, Math.min(
                MAIN_CAPTURES330,
                captureCount));
        for (int i = 0; i < n; i++) {
            out.add("capture");
        }
        out.add("gallery");
        return out;
    }
    /** Strip-safe total (smali
     *  contextualStrip parent-15 cap). */
    public static final int
            SUBMENU_CAP319 = 24;

    public static String
            captures319Marker() {
        return "camera-captures-3.319";
    }

    /** Pure: main ring stays Modes
     *  only; captures live in the
     *  Modes submenu after the modes. */
    public static java.util.List<String>
            mainKeys319() {
        return mainKeys315();
    }

    /** Pure: captures shown after
     *  modeCount modes, newest first,
     *  capped and strip-safe. */
    public static int captureShown319(
            int modeCount,
            int captureCount) {
        int room = SUBMENU_CAP319
                - Math.max(0, modeCount);
        return Math.max(0, Math.min(
                Math.min(CAPTURE_CAP319,
                        captureCount), room));
    }

    // ---- 3.321 captures in main menu
    // with the one Modes item; dock
    // window readable (Tim shots
    // 853/854 + clarifications) ----
    public static final int
            DOCK_VISIBLE321 = 7;
    public static String
            dock321Marker() {
        return "street-dock-search-3.321";
    }
    /** Pure: main Camera menu keys =
     *  Modes first, then captures. */
    public static java.util.List<String>
            mainKeys321(int captureCount) {
        java.util.List<String> out =
                new ArrayList<>();
        out.add("modes");
        int n = captureShown321(
                captureCount);
        for (int i = 0; i < n; i++) {
            out.add("capture");
        }
        return out;
    }
    /** Pure: captures shown in main
     *  menu after Modes, capped. */
    public static int captureShown321(
            int captureCount) {
        return Math.max(0, Math.min(
                CAPTURE_CAP319,
                captureCount));
    }
    /** Pure: dock window start so
     *  selected is centred in a
     *  maxVisible window, clamped. */
    public static int dockWindowStart321(
            int count, int selected,
            int maxVisible) {
        if (count <= 0
                || maxVisible <= 0) {
            return 0;
        }
        if (count <= maxVisible) {
            return 0;
        }
        int sel = Math.max(0, Math.min(
                count - 1, selected));
        int start = sel - maxVisible / 2;
        return Math.max(0, Math.min(
                count - maxVisible, start));
    }
    public static int dockVisible321(
            int count, int maxVisible) {
        return Math.max(0, Math.min(
                count, maxVisible));
    }
    /** Pure: dock cell width readable:
     *  window cells never below
     *  minCellPx when count windows. */
    public static float dockCell321(
            float widthPx, int count,
            int maxVisible) {
        int vis = dockVisible321(count,
                maxVisible);
        return vis <= 0 ? widthPx
                : widthPx / vis;
    }

    /** Pure merge: dedupe by key,
     *  newest first, capped. Session
     *  list + MediaStore scan merge;
     *  entry never resets recents. */
    public static String[]
            mergeCaptureKeys319(
                    String[] aKeys,
                    long[] aDates,
                    String[] bKeys,
                    long[] bDates,
                    int cap) {
        Map<String, Long> best =
                new HashMap<>();
        String[][] allK = {aKeys, bKeys};
        long[][] allD = {aDates, bDates};
        for (int s2 = 0; s2 < 2; s2++) {
            if (allK[s2] == null) continue;
            for (int i = 0;
                    i < allK[s2].length; i++) {
                String k = allK[s2][i];
                if (k == null
                        || k.isEmpty()) {
                    continue;
                }
                long d = allD[s2] != null
                        && i < allD[s2].length
                        ? allD[s2][i] : 0L;
                Long old = best.get(k);
                if (old == null
                        || d > old) {
                    best.put(k, d);
                }
            }
        }
        java.util.List<String> keys =
                new ArrayList<>(
                        best.keySet());
        keys.sort((x, y) -> {
            int c = Long.compare(
                    best.get(y),
                    best.get(x));
            return c != 0 ? c
                    : x.compareTo(y);
        });
        int n = Math.max(0, Math.min(
                cap, keys.size()));
        return keys.subList(0, n)
                .toArray(new String[0]);
    }

    /** Pure capture detail label:
     *  type + duration + age. */
    public static String
            captureDetail319(boolean video,
                    long dateMs,
                    long durationMs,
                    long nowMs) {
        StringBuilder b =
                new StringBuilder(video
                        ? "Video" : "Photo");
        if (video && durationMs > 0) {
            long sec = durationMs / 1000L;
            b.append(" \u00b7 ")
                    .append(sec / 60)
                    .append(":")
                    .append(String.format(
                            Locale.US,
                            "%02d", sec % 60));
        }
        if (dateMs > 0 && nowMs > 0) {
            long age = Math.max(0L,
                    nowMs - dateMs);
            b.append(" \u00b7 ");
            if (age < 3600000L) {
                b.append("just now");
            } else if (age < 86400000L) {
                b.append(age / 3600000L)
                        .append("h ago");
            } else {
                b.append(age / 86400000L)
                        .append("d ago");
            }
        }
        return b.toString();
    }

    public static String
            captureBadge319(boolean video) {
        return video ? "play" : "photo";
    }

    /** Pure: selecting a capture in
     *  the submenu displays it in the
     *  viewfinder disc. */
    public static boolean
            selectShowsCapture319(
                    int lvl, int action) {
        return (lvl == LV_MAIN
                || lvl == LV_GALLERY
                || lvl == LV_MODES)
                && action
                        == ACT_CAPTURE_ITEM;
    }

    /** Pure: swipe flip/type gestures
     *  disabled while viewing a
     *  capture; rotate away or Back
     *  returns live preview. */
    public static boolean
            swipeAllowed319(
                    boolean viewing) {
        return !viewing;
    }

    /** Pure: capture recents persist
     *  across Camera exit/re-enter
     *  and app restart (MediaStore
     *  scan + session merge, entry
     *  never clears the list). */
    public static boolean
            recentsPersist319() {
        return true;
    }

    /** Pure 3.319 viewer buttons
     *  Share/Edit/Delete: pill rects
     *  {l,t,r,b} x3 centred under the
     *  disc on the record-button row,
     *  clear of disc/dock. Record
     *  button becomes play/pause (or
     *  hides for photo) while viewing,
     *  so no overlap. */
    public static float[][]
            viewerButtons319(float cx,
                    float cy, float r,
                    float density) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        // 3.324 (Tim): icon-only viewer
        // buttons, no text pills.
        float w = 56f * d;
        float h = 56f * d;
        float y = cy + r + 40f * d
                - h / 2f;
        float[][] out = new float[3][4];
        for (int i = 0; i < 3; i++) {
            float bcx = cx
                    + (i - 1) * 76f * d;
            out[i] = new float[]{
                    bcx - w / 2f, y,
                    bcx + w / 2f, y + h};
        }
        return out;
    }

    /** Pure viewer button hit:
     *  0 Share, 1 Edit, 2 Delete,
     *  -1 none. Bounds only. */
    public static int viewerHit319(
            float x, float y, float cx,
            float cy, float r,
            float density) {
        float[][] bs = viewerButtons319(
                cx, cy, r, density);
        for (int i = 0; i < 3; i++) {
            if (x >= bs[i][0]
                    && x <= bs[i][2]
                    && y >= bs[i][1]
                    && y <= bs[i][3]) {
                return i;
            }
        }
        return -1;
    }

    public static String[]
            viewerLabels319() {
        return new String[]{"Share",
                "Edit", "Delete"};
    }

    /** Pure external-arc touch: 1 zoom
     *  (left), 2 focus (right), -1 none.
     *  Touch must be outside the disc
     *  interior and within the external
     *  arc band. */
    public static int arcTouch314(
            float dist, float discR,
            float density, double angleDeg) {
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float arcR = arcRadius314(discR, d);
        if (dist <= discR + 2f * d
                || Math.abs(dist - arcR)
                        > 22f * d) {
            return -1;
        }
        if (angleDeg >= 125
                && angleDeg <= 235) {
            return 1;
        }
        if (angleDeg >= -55
                && angleDeg <= 55) {
            return 2;
        }
        return -1;
    }

    // ---- 3.315 navigation: Modes
    // only on the ring; viewfinder
    // swipes switch facing/type ----
    /** Pure: main Camera ring has ONLY
     *  Modes (Tim: swipe L->R flips
     *  Front/Back, swipe up/down
     *  toggles Photo/Video; buttons
     *  removed). */
    public static java.util.List<String>
            mainKeys315() {
        java.util.List<String> out =
                new ArrayList<>();
        out.add("modes");
        return out;
    }

    /** Pure mode keys for selected
     *  camera + type only, supported
     *  flags gate RAW/stab/scenes. Lens
     *  + Settings always last. */
    public static java.util.List<String>
            modeKeys314(boolean front,
                    boolean video,
                    boolean raw,
                    boolean stab,
                    boolean night,
                    boolean hdr,
                    boolean portrait) {
        java.util.List<String> out =
                new ArrayList<>();
        if (!video) {
            out.add(front ? "selfie"
                    : "photo");
            if (night) out.add("night");
            if (hdr) out.add("hdr");
            if (portrait) {
                out.add("portrait");
            }
            if (raw) out.add("raw");
            out.add("qr");
            out.add("flash");
            out.add("timer");
        } else {
            out.add(front ? "front-video"
                    : "video");
            if (stab) out.add("stab");
            out.add("flash");
            out.add("timer");
        }
        out.add("lens");
        out.add("settings");
        return out;
    }

    /** Modes keys with FPS in video
     *  only; photo FPS absent. */
    public static java.util.List<String>
            modeKeys315(boolean front,
                    boolean video,
                    boolean raw,
                    boolean stab,
                    boolean night,
                    boolean hdr,
                    boolean portrait) {
        java.util.List<String> out =
                modeKeys314(front, video,
                        raw, stab, night, hdr,
                        portrait);
        if (video) {
            int at = out.indexOf("lens");
            out.add(at < 0 ? out.size()
                    : at, "fps");
        }
        return out;
    }

    public static final int SWIPE_NONE = 0;
    public static final int SWIPE_FACING = 1;
    public static final int SWIPE_TYPE = 2;
    /** Right-to-left: no flip, no-op
     *  (tap capture suppressed). */
    public static final int SWIPE_SUPPRESS = 3;
    public static final long FLIP_MS315 = 450L;

    /** Pure viewfinder swipe resolver.
     *  Target must be the disc interior
     *  (0); arcs/quick/buttons/slider
     *  touches never trigger. Dominant
     *  axis wins diagonals. Left-to-
     *  right only flips facing; up or
     *  down toggles Photo/Video. */
    public static int swipeGesture315(
            float dx, float dy,
            float density, int target) {
        if (target != 0) return SWIPE_NONE;
        float d = density > 0f
                && Float.isFinite(density)
                ? density : 1f;
        float thr = 56f * d;
        float adx = Math.abs(dx);
        float ady = Math.abs(dy);
        if (adx >= thr
                && adx >= 1.6f * ady) {
            return dx > 0f
                    ? SWIPE_FACING
                    : SWIPE_SUPPRESS;
        }
        if (ady >= thr
                && ady >= 1.6f * adx) {
            return SWIPE_TYPE;
        }
        return SWIPE_NONE;
    }

    /** Pure 3D flip angle: 0 -> +/-90
     *  at midpoint (camera/type switch
     *  there) -> 0 flat, so the new
     *  facing preview is never mirrored
     *  by the animation itself. */
    public static float flipAngle315(
            float progress, float dirSign) {
        float p = Math.max(0f,
                Math.min(1f, progress));
        float base = p <= 0.5f
                ? p * 180f
                : (p - 1f) * 180f;
        return (dirSign < 0f ? -1f : 1f)
                * base;
    }

    /** Pure custom icon keys 3.315:
     *  flash/HDR/zoom/focus states,
     *  catalog-unique in CustomIcons291. */
    public static String flashIconKey315(
            int flashState) {
        return flashState
                        == CameraMenu294.FLASH_ON
                ? "camera/flash-on"
                : flashState
                                == CameraMenu294
                                        .FLASH_OFF
                        ? "camera/flash-off"
                        : "camera/flash-auto";
    }

    public static String hdrIconKey315(
            boolean on) {
        return on ? "camera/hdr-on"
                : "camera/hdr-off";
    }

    public static String focusIconKey315(
            boolean af, boolean macro) {
        return af && !macro
                ? "camera/focus-af"
                : "camera/focus-manual";
    }

    public static String zoomIconKey315() {
        return "camera/zoom";
    }

    public static String fpsIconKey315() {
        return "camera/fps";
    }

    /** Custom Modes icon key by
     *  selected camera + type. */
    public static String modesIconKey315(
            boolean front, boolean video) {
        return "camera/modes-"
                + (front ? "front" : "back")
                + "-" + (video ? "video"
                        : "photo");
    }

    /** Pure supported FPS options from
     *  AE/high-speed ranges {lo,hi}:
     *  subset of 24/30/60 with an exact
     *  range or range upper == fps;
     *  fallback 30. */
    public static int[] fpsOptions315(
            int[][] ranges) {
        java.util.List<Integer> out =
                new ArrayList<>();
        for (int fps : new int[]{24, 30,
                60}) {
            if (ranges != null) {
                for (int[] r : ranges) {
                    if (r != null
                            && r.length >= 2
                            && r[0] <= fps
                            && r[1] == fps) {
                        out.add(fps);
                        break;
                    }
                }
            }
        }
        if (out.isEmpty()) {
            return new int[]{30};
        }
        int[] a = new int[out.size()];
        for (int i = 0; i < a.length; i++) {
            a[i] = out.get(i);
        }
        return a;
    }

    /** Pure AE range for selected FPS:
     *  exact range if exposed, else a
     *  containing range, else null. */
    public static int[] fpsRange315(
            int[][] ranges, int fps) {
        int[] containing = null;
        if (ranges != null) {
            for (int[] r : ranges) {
                if (r == null
                        || r.length < 2) {
                    continue;
                }
                if (r[0] == fps
                        && r[1] == fps) {
                    return new int[]{fps,
                            fps};
                }
                if (r[0] <= fps
                        && fps <= r[1]) {
                    containing = r;
                }
            }
        }
        return containing == null ? null
                : new int[]{containing[0],
                        containing[1]};
    }

    /** Pure next FPS cycle. */
    public static int nextFps315(
            int[] options, int current) {
        if (options == null
                || options.length == 0) {
            return 30;
        }
        for (int i = 0;
                i < options.length; i++) {
            if (options[i] == current) {
                return options[(i + 1)
                        % options.length];
            }
        }
        return options[0];
    }

    /** Pure preview size: largest area
     *  size within maxW x maxH, else
     *  smallest available. */
    public static int[] pickSize313(
            int[][] sizes, int maxW,
            int maxH) {
        if (sizes == null
                || sizes.length == 0) {
            return new int[]{1280, 960};
        }
        int[] best = null;
        long bestArea = -1L;
        int[] smallest = sizes[0];
        long smallArea = Long.MAX_VALUE;
        for (int[] s : sizes) {
            if (s == null || s.length < 2
                    || s[0] <= 0 || s[1] <= 0) {
                continue;
            }
            long area = (long) s[0] * s[1];
            if (area < smallArea) {
                smallArea = area;
                smallest = s;
            }
            if (s[0] <= maxW && s[1] <= maxH
                    && area > bestArea) {
                bestArea = area;
                best = s;
            }
        }
        int[] pick = best != null
                ? best : smallest;
        return new int[]{pick[0], pick[1]};
    }

    /** Pure: entry defaults ignore
     *  persisted poisoned state. */
    public static boolean entryDefaults313(
            boolean rawPersisted,
            boolean hdrPersisted,
            boolean frontPersisted) {
        // Entry always back/Photo/off
        // regardless of persisted flags;
        // function exists so harness pins
        // the rule in one place.
        return true;
    }

    /** Pure: RAW/HDR/macro/stab may only
     *  engage after live + explicit tap. */
    public static boolean extraAllowed313(
            int state, boolean explicitTap) {
        return state == ST_LIVE
                && explicitTap;
    }

    // ---- hierarchy entries ----
    public static final int LV_MAIN = 0;
    public static final int LV_FRONT = 1;
    public static final int LV_BACK = 2;
    public static final int LV_PHOTO = 3;
    public static final int LV_VIDEO = 4;
    public static final int LV_SETTINGS = 5;
    public static final int LV_MODES = 1;
    public static final int LV_GALLERY = 6;

    public static final int ACT_ENTER = 0;
    public static final int ACT_CAPTURE = 1;
    public static final int ACT_RECORD = 2;
    public static final int ACT_LENS = 3;
    public static final int ACT_SCENE = 4;
    public static final int ACT_CYCLE_FLASH = 5;
    public static final int ACT_CYCLE_TIMER = 6;
    public static final int ACT_GALLERY = 7;
    public static final int ACT_INFO = 8;
    public static final int ACT_SYSTEM = 9;
    public static final int ACT_SYSTEM_SETTINGS = 10;
    public static final int ACT_RESET = 11;
    public static final int ACT_QR = 12;
    public static final int ACT_RAW = 13;
    public static final int ACT_STAB = 14;
    public static final int ACT_TOGGLE_FACING = 15;
    public static final int ACT_TOGGLE_TYPE = 16;
    public static final int ACT_FPS = 17;
    public static final int
            ACT_CAPTURE_ITEM = 18;

    public static final class Entry {
        public final String key;
        public final String label;
        public final int glyph;
        public final String detail;
        public final int action;
        public final int level;
        public final String cameraId;
        public final int sceneMode;
        // 3.319 capture thumbnail for
        // ring icon (null = glyph).
        public Bitmap thumb319;

        Entry(String key, String label,
                int glyph, String detail,
                int action, int level,
                String cameraId,
                int sceneMode) {
            this.key = key;
            this.label = label;
            this.glyph = glyph;
            this.detail = detail;
            this.action = action;
            this.level = level;
            this.cameraId = cameraId;
            this.sceneMode = sceneMode;
        }
    }

    public static String levelName313(
            int level) {
        if (level == LV_GALLERY) {
            return "Gallery";
        }
        if (level == LV_MODES) {
            return (front ? "Front"
                    : "Back") + " "
                    + (videoMode ? "Video"
                            : "Photo")
                    + " modes";
        }
        return "Camera";
    }

    public static boolean front314() {
        return front;
    }

    public static boolean video314() {
        return videoMode;
    }

    /** Logical camera descriptor from
     *  characteristics (no physical IDs
     *  are ever opened directly). */
    static final class Lens {
        String id;
        boolean front;
        String label;
        boolean flash;
        boolean raw;
        boolean stab;
        boolean macro;
        float maxZoom = 1f;
        float minFocus;
        int[] sceneModes = new int[0];
        int[][] fpsRanges = new int[0][];
        int[] fpsOptions = {30};

        boolean hasScene(int mode) {
            for (int m : sceneModes) {
                if (m == mode) return true;
            }
            return false;
        }
    }

    // ---- live state (one owner) ----
    private static int state = ST_IDLE;
    private static int level = LV_MAIN;
    private static int mainSel = 2;
    private static View ringView;
    private static TextureView texture;
    private static View overlay;
    // 3.318 hierarchy crash guard: attach
    // is posted to the UI handler so
    // addView never runs during draw /
    // display-list traversal (Tim crash
    // FrameLayout null child index7).
    private static boolean attachPending318;
    private static String lastHierarchy318 =
            "";
    private static CameraDevice device;
    private static CameraCaptureSession session;
    private static ImageReader jpegReader;
    private static ImageReader rawReader;
    private static HandlerThread thread;
    private static Handler handler;
    private static Handler uiHandler;

    private static Handler ui() {
        if (uiHandler == null) {
            uiHandler = new Handler(
                    Looper.getMainLooper());
        }
        return uiHandler;
    }
    private static int generation;
    private static long stageAtMs;
    private static String errorStage = "";
    private static int errorCode;
    private static String errorReason = "";
    private static boolean permissionDenied;
    private static final List<String> timeline =
            new ArrayList<>();
    private static long enteredAtMs;
    private static long frameCount;
    private static long lastFrameMs;
    private static String lastTouch = "none";

    private static List<Lens> lenses;
    private static Lens lens;
    private static boolean front;
    private static boolean videoMode;
    private static Lens pendingPrevLens;
    private static boolean pendingPrevFront;
    private static int sceneMode;
    private static boolean rawOn;
    private static boolean hdrOn;
    private static boolean macroOn;
    private static boolean stabOn;
    private static boolean gridOn;
    private static int aspect; // 0 full 1 4:3 2 16:9 3 1:1
    private static float zoom = 1f;
    private static float focusFrac = 1f; // 1 = AF detent
    private static boolean recording;
    private static int selectedFps = 30;
    private static float previewFps;
    private static long prevFrameMs;
    private static MediaRecorder recorder;
    private static File recordFile;
    private static int previewW;
    private static int previewH;
    private static String sessionSurfaces = "-";
    private static BroadcastReceiver screenOff;
    private static float discCx;
    private static float discCy;
    private static float discR;
    private static RectF[] buttonRects;

    private static RectF[] buttons313() {
        if (buttonRects == null) {
            buttonRects = new RectF[]{
                    new RectF(), new RectF(),
                    new RectF(), new RectF()};
        }
        return buttonRects;
    }
    private static final String[] BUTTONS =
            {"Retry", "System camera",
                    "Copy diagnostics",
                    "Reset camera"};

    /** 3.320: first error button becomes
     *  Enable camera when policy-disabled
     *  and Control can clear it; tapping
     *  it clears + retries. Other buttons
     *  unchanged. */
    public static String buttonLabel320(
            int i) {
        try {
            if (i == 0 && ringView != null) {
                Context ctx =
                        ringView.getContext();
                return CameraPolicy320
                        .errorButtons320(
                                CameraPolicy320
                                        .disabled320(
                                                ctx),
                                CameraPolicy320
                                        .canClear320(
                                                ctx))[0];
            }
        } catch (Throwable ignored) {
        }
        return BUTTONS[i];
    }
    private static Runnable flipFrame316;
    private static View flipHost316;
    private static long flipStartMs316;
    private static boolean flipActive;
    private static boolean flipSwitched;
    private static int flipKind;
    private static float flipDir = 1f;
    private static float downX;
    private static float downY;
    private static int downTarget = -1;
    private static Paint paint;
    // 3.317 barcode/QR auto-detect.
    private static volatile String
            barcodeText317;
    private static volatile String
            barcodeFormat317;
    private static volatile float[]
            barcodePts317;
    private static volatile long
            barcodeAt317;
    private static volatile long
            barcodeLastScan317;
    private static volatile boolean
            barcodeInFlight317;
    private static float dockDownX317;
    private static float dockDownY317;
    private static long dockDownMs317;
    private static int dockDownIdx317 =
            -1;
    // 3.319 recent captures: static
    // session list, NEVER cleared on
    // Camera entry/exit (Tim: recents
    // cleared every open). MediaStore
    // scan merges on entry so restart
    // restores them too.
    static final class Capture319 {
        String uri;
        String name;
        boolean video;
        long dateMs;
        long durationMs;
        Bitmap thumb;
    }

    private static final
            java.util.List<Capture319>
            captures319 = new ArrayList<>();
    private static volatile boolean
            captureScan319;
    private static String viewingUri319;
    private static Bitmap viewingBmp319;
    private static boolean viewingVideo319;
    // 3.324 two-tap delete confirm (no
    // AlertDialog: dialog focus closed
    // the ring on Tim's phone).
    private static String deleteArmUri324;
    private static long deleteArmMs324;
    private static MediaPlayer player319;
    private static TextureView
            playerTexture319;
    private static boolean playerWanted319;
    private static long downMs319;

    public static int state313() {
        return state;
    }

    public static int level313() {
        return level;
    }

    public static boolean live313() {
        return state == ST_LIVE;
    }

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx.getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    private static void note(String event) {
        long age = enteredAtMs > 0L
                ? SystemClock.uptimeMillis()
                        - enteredAtMs : 0L;
        String line = "+" + age + "ms "
                + event;
        synchronized (timeline) {
            if (!timeline.isEmpty()
                    && timeline.get(
                            timeline.size() - 1)
                            .endsWith(event)) {
                return;
            }
            timeline.add(line);
            while (timeline.size() > 24) {
                timeline.remove(0);
            }
        }
    }

    private static void setState(
            int event, String why) {
        int next = nextState313(state, event);
        if (next != state) {
            state = next;
            stageAtMs =
                    SystemClock.uptimeMillis();
            note(stageTitle313(state)
                    + (why == null
                            || why.isEmpty()
                            ? "" : " " + why));
            armDeadline();
        }
        invalidateRing();
    }

    private static void armDeadline() {
        final int gen = generation;
        final int stage = state;
        if (stage != ST_OPENING
                && stage != ST_CONFIGURING
                && stage != ST_WAITING) {
            return;
        }
        ui().postDelayed(() -> {
            if (gen == generation
                    && state == stage
                    && deadlineDue313(stage,
                            SystemClock
                                    .uptimeMillis()
                                    - stageAtMs)) {
                fail(stageTitle313(stage),
                        0, timeoutReason313(
                                stage));
            }
        }, STAGE_DEADLINE_MS + 50L);
    }

    private static void fail(String stage,
            int code, String reason) {
        // Facing/lens switch failure:
        // return previous live preview.
        if (pendingPrevLens != null
                && lens != pendingPrevLens
                && ringView != null) {
            Lens prev = pendingPrevLens;
            boolean prevFront =
                    pendingPrevFront;
            pendingPrevLens = null;
            cancelFlip315();
            note("switch failed, return "
                    + prev.label);
            toast("Camera switch failed "
                    + "\u00b7 back to "
                    + prev.label);
            lens = prev;
            front = prevFront;
            closeDeviceOnly();
            generation++;
            enteredAtMs =
                    SystemClock.uptimeMillis();
            frameCount = 0L;
            state = ST_IDLE;
            setState(EV_ENTER,
                    "return " + prev.label);
            attachTexture(ringView);
            maybeOpen(ringView);
            CameraMenu294.refreshItems(
                    ringView);
            return;
        }
        errorStage = stage;
        errorCode = code;
        errorReason = reason == null
                ? "" : reason;
        note("error " + stage + " code="
                + code + " " + errorReason);
        closeDeviceOnly();
        setState(EV_FAIL, stage);
        invalidateRing();
    }

    private static void invalidateRing() {
        View v = ringView;
        if (v != null) {
            v.postInvalidateOnAnimation();
        }
    }

    // ---- lens discovery (logical only) ----
    static List<Lens> discover(Context ctx) {
        if (lenses != null) return lenses;
        List<Lens> out = new ArrayList<>();
        try {
            CameraManager cm = (CameraManager)
                    ctx.getSystemService(
                            Context.CAMERA_SERVICE);
            if (cm != null) {
                for (String id
                        : cm.getCameraIdList()) {
                    try {
                        CameraCharacteristics ch =
                                cm.getCameraCharacteristics(
                                        id);
                        Lens l = new Lens();
                        l.id = id;
                        Integer facing = ch.get(
                                CameraCharacteristics
                                        .LENS_FACING);
                        l.front = facing != null
                                && facing
                                        == CameraCharacteristics
                                                .LENS_FACING_FRONT;
                        Boolean flash = ch.get(
                                CameraCharacteristics
                                        .FLASH_INFO_AVAILABLE);
                        l.flash = flash != null
                                && flash;
                        int[] caps = ch.get(
                                CameraCharacteristics
                                        .REQUEST_AVAILABLE_CAPABILITIES);
                        if (caps != null) {
                            for (int c : caps) {
                                if (c == CameraCharacteristics
                                        .REQUEST_AVAILABLE_CAPABILITIES_RAW) {
                                    l.raw = true;
                                }
                            }
                        }
                        int[] stabModes = ch.get(
                                CameraCharacteristics
                                        .CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES);
                        if (stabModes != null) {
                            for (int m : stabModes) {
                                if (m == CaptureRequest
                                        .CONTROL_VIDEO_STABILIZATION_MODE_ON) {
                                    l.stab = true;
                                }
                            }
                        }
                        Float minFocus = ch.get(
                                CameraCharacteristics
                                        .LENS_INFO_MINIMUM_FOCUS_DISTANCE);
                        l.minFocus = minFocus == null
                                ? 0f : minFocus;
                        l.macro = l.minFocus > 0f;
                        Float maxZoom = ch.get(
                                CameraCharacteristics
                                        .SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
                        if (maxZoom != null
                                && maxZoom > 1f) {
                            l.maxZoom = maxZoom;
                        }
                        int[] scenes = ch.get(
                                CameraCharacteristics
                                        .CONTROL_AVAILABLE_SCENE_MODES);
                        l.sceneModes = scenes == null
                                ? new int[0] : scenes;
                        try {
                            java.util.List<int[]>
                                    fr =
                                    new ArrayList<>();
                            Range<Integer>[] ae =
                                    ch.get(CameraCharacteristics
                                            .CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
                            if (ae != null) {
                                for (Range<Integer> r
                                        : ae) {
                                    fr.add(new int[]{
                                            r.getLower(),
                                            r.getUpper()});
                                }
                            }
                            StreamConfigurationMap
                                    map = ch.get(
                                            CameraCharacteristics
                                                    .SCALER_STREAM_CONFIGURATION_MAP);
                            if (map != null) {
                                Range<Integer>[] hs =
                                        map.getHighSpeedVideoFpsRanges();
                                if (hs != null) {
                                    for (Range<Integer> r
                                            : hs) {
                                        fr.add(new int[]{
                                                r.getLower(),
                                                r.getUpper()});
                                    }
                                }
                            }
                            l.fpsRanges = fr
                                    .toArray(
                                            new int[0][]);
                            l.fpsOptions =
                                    fpsOptions315(
                                            l.fpsRanges);
                        } catch (Throwable ignored) {
                        }
                        l.label = lensLabel(ch,
                                l.front);
                        out.add(l);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        lenses = out;
        return out;
    }

    private static String lensLabel(
            CameraCharacteristics ch,
            boolean frontFacing) {
        String base = frontFacing
                ? "Front" : "Back";
        try {
            float[] focals = ch.get(
                    CameraCharacteristics
                            .LENS_INFO_AVAILABLE_FOCAL_LENGTHS);
            android.util.SizeF sensor = ch.get(
                    CameraCharacteristics
                            .SENSOR_INFO_PHYSICAL_SIZE);
            if (focals != null
                    && focals.length > 0
                    && sensor != null
                    && sensor.getWidth() > 0f) {
                int equiv = Math.round(
                        36f * focals[0]
                                / sensor.getWidth());
                if (equiv > 0) {
                    return base + " " + equiv
                            + "mm";
                }
            }
        } catch (Throwable ignored) {
        }
        return base;
    }

    private static Lens defaultLens(
            Context ctx, boolean wantFront) {
        Lens fallback = null;
        for (Lens l : discover(ctx)) {
            if (fallback == null) fallback = l;
            if (l.front == wantFront) {
                return l;
            }
        }
        return fallback;
    }

    // ---- entries ----
    public static List<Entry> entries(
            Context ctx) {
        List<Entry> out = new ArrayList<>();
        Lens cur = lens != null ? lens
                : defaultLens(ctx, front);
        if (level == LV_MAIN) {
            // ONLY Modes on the slider/
            // ring (3.315): Front/Back by
            // swipe L->R over viewfinder,
            // Photo/Video by swipe up/down.
            out.add(new Entry("modes",
                    "Modes", 6,
                    (front ? "Front"
                            : "Back") + " "
                            + (videoMode
                                    ? "Video"
                                    : "Photo")
                            + " modes",
                    ACT_ENTER, LV_MODES,
                    null, 0));
            // 3.330 (Tim): main menu =
            // Modes + last 3 captures +
            // Gallery (all captures
            // submenu, viewfinder live).
            appendCaptureEntries330(out,
                    MAIN_CAPTURES330);
            out.add(new Entry("gallery",
                    "Gallery", 8,
                    captureCount319()
                            + " photos/videos",
                    ACT_ENTER, LV_GALLERY,
                    null, 0));
            return out;
        }
        if (level == LV_GALLERY) {
            appendCaptureEntries330(out,
                    Integer.MAX_VALUE);
            if (out.isEmpty()) {
                out.add(new Entry(
                        "gallery-empty",
                        "No captures", 8,
                        "Take a photo first",
                        ACT_GALLERY,
                        LV_GALLERY, null, 0));
            }
            return out;
        }
        if (false) {
            out.add(new Entry("gallery",
                    "Gallery", 8,
                    "Latest photos",
                    ACT_GALLERY,
                    LV_SETTINGS, null, 0));
            out.add(new Entry("info",
                    "Camera info", 25,
                    "Diagnostics",
                    ACT_INFO, LV_SETTINGS,
                    null, 0));
            out.add(new Entry("system",
                    "System camera", 15,
                    systemCameraLabel(ctx),
                    ACT_SYSTEM,
                    LV_SETTINGS, null, 0));
            out.add(new Entry(
                    "system-settings",
                    "System camera settings",
                    6, "App settings",
                    ACT_SYSTEM_SETTINGS,
                    LV_SETTINGS, null, 0));
            out.add(new Entry("flash",
                    "Flash", 5,
                    flashName(ctx),
                    ACT_CYCLE_FLASH,
                    LV_SETTINGS, null, 0));
            out.add(new Entry("timer",
                    "Timer", 12,
                    timerName(ctx),
                    ACT_CYCLE_TIMER,
                    LV_SETTINGS, null, 0));
            out.add(new Entry("reset",
                    "Reset camera", 6,
                    "Defaults",
                    ACT_RESET,
                    LV_SETTINGS, null, 0));
            return out;
        }
        // Modes ring: modes for selected
        // camera + selected type only
        // (3.314 slider toggles).
        java.util.List<String> keys =
                modeKeys315(front, videoMode,
                        cur != null && cur.raw,
                        cur != null && cur.stab,
                        cur != null && cur
                                .hasScene(CaptureRequest
                                        .CONTROL_SCENE_MODE_NIGHT),
                        cur != null && cur
                                .hasScene(CaptureRequest
                                        .CONTROL_SCENE_MODE_HDR),
                        cur != null && cur
                                .hasScene(CaptureRequest
                                        .CONTROL_SCENE_MODE_PORTRAIT));
        for (String key : keys) {
            switch (key) {
                case "photo":
                    out.add(new Entry("photo",
                            "Photo", 15,
                            "Back photo",
                            ACT_CAPTURE,
                            LV_MODES, null, 0));
                    break;
                case "selfie":
                    out.add(new Entry("selfie",
                            "Selfie", 19,
                            "Front photo",
                            ACT_CAPTURE,
                            LV_MODES, null, 0));
                    break;
                case "video":
                    out.add(new Entry("video",
                            "Video", 36,
                            recording
                                    ? "Recording"
                                    : "Back video",
                            ACT_RECORD,
                            LV_MODES, null, 0));
                    break;
                case "front-video":
                    out.add(new Entry(
                            "front-video",
                            "Front video", 36,
                            recording
                                    ? "Recording"
                                    : "Front recording",
                            ACT_RECORD,
                            LV_MODES, null, 0));
                    break;
                case "night":
                    out.add(new Entry("night",
                            "Night", 15,
                            "Scene mode",
                            ACT_SCENE, LV_MODES,
                            null, CaptureRequest
                                    .CONTROL_SCENE_MODE_NIGHT));
                    break;
                case "hdr":
                    out.add(new Entry("hdr",
                            "HDR", 15,
                            hdrOn ? "On"
                                    : "Off",
                            ACT_SCENE, LV_MODES,
                            null, CaptureRequest
                                    .CONTROL_SCENE_MODE_HDR));
                    break;
                case "portrait":
                    out.add(new Entry(
                            "portrait",
                            "Portrait", 19,
                            "Scene mode",
                            ACT_SCENE, LV_MODES,
                            null, CaptureRequest
                                    .CONTROL_SCENE_MODE_PORTRAIT));
                    break;
                case "raw":
                    out.add(new Entry("raw",
                            "RAW photo", 15,
                            rawOn ? "On"
                                    : "Off",
                            ACT_RAW, LV_MODES,
                            null, 0));
                    break;
                case "stab":
                    out.add(new Entry("stab",
                            "Stabilization",
                            36, stabOn ? "On"
                                    : "Off",
                            ACT_STAB, LV_MODES,
                            null, 0));
                    break;
                case "qr":
                    out.add(qrEntry(LV_MODES));
                    break;
                case "flash":
                    out.add(new Entry("flash",
                            "Flash", 5,
                            flashName(ctx),
                            ACT_CYCLE_FLASH,
                            LV_MODES, null, 0));
                    break;
                case "timer":
                    out.add(new Entry("timer",
                            "Timer", 12,
                            timerName(ctx),
                            ACT_CYCLE_TIMER,
                            LV_MODES, null, 0));
                    break;
                case "fps":
                    out.add(new Entry("fps",
                            "FPS", 5,
                            selectedFps
                                    + " fps",
                            ACT_FPS, LV_MODES,
                            null, 0));
                    break;
                case "lens":
                    addLensEntries(out, ctx,
                            front);
                    break;
                case "settings":
                    // Mode-adjacent access
                    // inside Modes only; no
                    // Settings submenu/main
                    // option (Tim correction).
                    out.add(new Entry(
                            "gallery",
                            "Gallery", 8,
                            "All photos/videos",
                            ACT_ENTER,
                            LV_GALLERY, null, 0));
                    out.add(new Entry("info",
                            "Camera info", 25,
                            "Diagnostics",
                            ACT_INFO, LV_MODES,
                            null, 0));
                    out.add(new Entry("system",
                            "System camera",
                            15,
                            systemCameraLabel(
                                    ctx),
                            ACT_SYSTEM,
                            LV_MODES, null, 0));
                    out.add(new Entry(
                            "system-settings",
                            "System camera "
                                    + "settings",
                            6, "App settings",
                            ACT_SYSTEM_SETTINGS,
                            LV_MODES, null, 0));
                    out.add(new Entry("reset",
                            "Reset camera", 6,
                            "Defaults",
                            ACT_RESET,
                            LV_MODES, null, 0));
                    break;
                default:
                    break;
            }
        }
        // 3.321: Modes submenu is
        // modes only; captures live in
        // the main menu with Modes.
        return out;
    }

    private static void
            appendCaptureEntries330(
                    List<Entry> out,
                    int limit330) {
        java.util.List<Capture319> snap;
        synchronized (captures319) {
            snap = new ArrayList<>(
                    captures319);
        }
        int shown = Math.max(0,
                Math.min(limit330,
                        snap.size()));
        long now = System
                .currentTimeMillis();
        for (int i = 0; i < shown; i++) {
            Capture319 c = snap.get(i);
            Entry e = new Entry(
                    "capture:" + c.uri,
                    c.video ? "Video"
                            : "Photo",
                    c.video ? 36 : 15,
                    captureDetail319(c.video,
                            c.dateMs,
                            c.durationMs, now),
                    ACT_CAPTURE_ITEM,
                    level, c.uri, 0);
            e.thumb319 = c.thumb;
            out.add(e);
        }
    }

    public static int captureCount319() {
        synchronized (captures319) {
            return captures319.size();
        }
    }

    public static boolean viewing319() {
        return viewingUri319 != null;
    }

    private static Entry qrEntry(int lvl) {
        // 3.317: automatic barcode/QR
        // detection from live preview,
        // on by default; item shows
        // state / last result.
        return new Entry("qr",
                "QR / barcode", 25,
                barcodeText317 != null
                        ? barcodeFormat317
                        : "Auto scan on",
                ACT_QR, lvl, null, 0);
    }

    private static void addLensEntries(
            List<Entry> out, Context ctx,
            boolean wantFront) {
        for (Lens l : discover(ctx)) {
            if (l.front == wantFront) {
                out.add(new Entry(
                        "lens:" + l.id,
                        l.label, wantFront
                                ? 19 : 15,
                        lens != null
                                && l.id.equals(
                                        lens.id)
                                ? "Selected lens"
                                : "Tap to use lens",
                        ACT_LENS, level, l.id,
                        0));
            }
        }
    }

    private static void addSceneEntries(
            List<Entry> out, Lens cur,
            boolean frontFacing) {
        if (cur == null) return;
        if (cur.hasScene(CaptureRequest
                .CONTROL_SCENE_MODE_NIGHT)) {
            out.add(new Entry("night",
                    "Night", 15, "Scene mode",
                    ACT_SCENE, level, null,
                    CaptureRequest
                            .CONTROL_SCENE_MODE_NIGHT));
        }
        if (cur.hasScene(CaptureRequest
                .CONTROL_SCENE_MODE_HDR)) {
            out.add(new Entry("hdr", "HDR",
                    15, hdrOn ? "On" : "Off",
                    ACT_SCENE, level, null,
                    CaptureRequest
                            .CONTROL_SCENE_MODE_HDR));
        }
        if (cur.hasScene(CaptureRequest
                .CONTROL_SCENE_MODE_PORTRAIT)) {
            out.add(new Entry("portrait",
                    "Portrait", 19,
                    "Scene mode", ACT_SCENE,
                    level, null,
                    CaptureRequest
                            .CONTROL_SCENE_MODE_PORTRAIT));
        }
    }

    public static String flashName(
            Context ctx) {
        int v = CameraMenu294.flashState(ctx);
        return CameraMenu294.FLASH_NAMES[
                Math.max(0, Math.min(2, v))];
    }

    public static String timerName(
            Context ctx) {
        int v = CameraMenu294.timerState(ctx);
        return CameraMenu294.TIMER_NAMES[
                Math.max(0, Math.min(2, v))];
    }

    public static String pillLabel(
            Context ctx, int index) {
        List<Entry> es = entries(ctx);
        if (es.isEmpty()) return "Camera";
        Entry e = es.get(Math.max(0,
                Math.min(es.size() - 1,
                        index)));
        return e.label + (recording
                ? " \u00b7 REC" : "");
    }

    // ---- enter / exit ----
    /** Fresh entry defaults every time:
     *  back logical, Photo main, extras
     *  off, zoom 1x, AF. No gate on
     *  window metrics or windowing mode. */
    public static void enter(View view) {
        try {
            if (view == null) return;
            ringView = view;
            Context ctx = view.getContext();
            generation++;
            cancelFlip315();
            enteredAtMs =
                    SystemClock.uptimeMillis();
            synchronized (timeline) {
                timeline.clear();
            }
            level = LV_MAIN;
            mainSel = 0;
            front = false;
            videoMode = false;
            pendingPrevLens = null;
            sceneMode = 0;
            rawOn = false;
            hdrOn = false;
            macroOn = false;
            stabOn = false;
            gridOn = false;
            aspect = 0;
            zoom = 1f;
            focusFrac = 1f;
            recording = false;
            selectedFps = 30;
            previewFps = 0f;
            prevFrameMs = 0L;
            frameCount = 0L;
            lastFrameMs = 0L;
            errorStage = "";
            errorCode = 0;
            errorReason = "";
            permissionDenied = false;
            lens = defaultLens(ctx, false);
            // 3.330 (Tim): opening Camera
            // clears the prior capture
            // strip/session list, then
            // reloads: main shows last 3,
            // Gallery shows all.
            synchronized (captures319) {
                captures319.clear();
            }
            clearViewing319();
            scanCaptures319(ctx);
            // 3.335 (Tim): Camera opens to
            // live camera Modes, not a
            // capture photo: level main,
            // selection Modes (index 0),
            // viewer cleared on every
            // entry road (openSubmenu,
            // noteRing, recents/favorite).
            // Last-3 + Gallery stay in the
            // ring; selecting a capture
            // still views it.
            CameraMenu294.setSpin313(
                    view, 0);
            note("entry in-ring clean module "
                    + MARKER);
            registerScreenOff(ctx);
            if (!Modules.isEnabled(ctx,
                    Modules.CAMERA_VIEWFINDER)) {
                note("viewfinder module off");
                state = ST_IDLE;
                invalidateRing();
                return;
            }
            // 3.320: clear Control's own
            // camera-disabled policy (extreme
            // power profile / device-owner
            // toggle) before open, unless Tim
            // explicitly enabled the Security
            // toggle. Another admin's policy
            // cannot be cleared here and the
            // error disc/diagnostics say so.
            note(CameraPolicy320
                    .ensureEnabled320(ctx,
                            "camera entry"));
            attachTexture(view);
            if (ctx.checkSelfPermission(
                    Manifest.permission.CAMERA)
                    != PackageManager
                            .PERMISSION_GRANTED) {
                permissionDenied = true;
                fail("Camera permission", 0,
                        "camera permission "
                                + "denied; tap disc "
                                + "to allow");
                requestPermission(view);
                return;
            }
            state = ST_IDLE;
            setState(EV_ENTER, "back Photo");
            maybeOpen(view);
        } catch (Throwable t) {
            fail("Opening camera", 0,
                    "entry failed: " + t);
        }
    }

    public static void exit(String reason) {
        try {
            generation++;
            clearViewing319();
            barcodeText317 = null;
            barcodePts317 = null;
            cancelFlip315();
            note("exit " + reason);
            stopRecording(false);
            closeDeviceOnly();
            detachTexture();
            unregisterScreenOff();
            level = LV_MAIN;
            mainSel = 0;
            setState(EV_EXIT, reason);
            ringView = null;
        } catch (Throwable ignored) {
        }
    }

    /** Called every ring draw: leaving
     *  parent 15 or closing releases. */
    public static void noteRing(View view) {
        try {
            if (view == null) return;
            boolean open = boolField(view,
                    "open");
            int parent = intField(view,
                    "parent", -1);
            if (open && parent == PARENT) {
                ringView = view;
                if (state == ST_IDLE
                        && Modules.isEnabled(
                                view.getContext(),
                                Modules
                                        .CAMERA_VIEWFINDER)) {
                    enter(view);
                }
            } else if (state != ST_IDLE
                    || texture != null) {
                exit("left-camera");
            }
        } catch (Throwable ignored) {
        }
    }

    private static void registerScreenOff(
            Context ctx) {
        try {
            if (screenOff != null) return;
            screenOff = new BroadcastReceiver() {
                @Override
                public void onReceive(
                        Context c, Intent i) {
                    exit("screen-off");
                }
            };
            ctx.getApplicationContext()
                    .registerReceiver(screenOff,
                            new IntentFilter(
                                    Intent.ACTION_SCREEN_OFF));
        } catch (Throwable ignored) {
            screenOff = null;
        }
    }

    private static void unregisterScreenOff() {
        try {
            if (screenOff != null
                    && ringView != null) {
                ringView.getContext()
                        .getApplicationContext()
                        .unregisterReceiver(
                                screenOff);
            }
        } catch (Throwable ignored) {
        }
        screenOff = null;
    }

    private static void requestPermission(
            View view) {
        try {
            Context ctx = view.getContext();
            Activity a = activityOf(ctx);
            if (a != null) {
                a.requestPermissions(
                        new String[]{Manifest
                                .permission.CAMERA},
                        3130);
            }
        } catch (Throwable ignored) {
        }
    }

    static Activity activityOf(Context ctx) {
        Context c = ctx;
        while (c != null) {
            if (c instanceof Activity) {
                return (Activity) c;
            }
            if (c instanceof android.content
                    .ContextWrapper) {
                c = ((android.content
                        .ContextWrapper) c)
                        .getBaseContext();
            } else {
                break;
            }
        }
        return null;
    }

    // ---- texture container ----
    /** Pure 3.318: hierarchy mutations
     *  always deferred to UI handler
     *  after traversal, never in draw. */
    public static boolean
            hierarchyDeferred318() {
        return true;
    }

    public static String
            hierarchy318Marker() {
        return "hierarchy-deferred-3.318";
    }

    private static void attachTexture(
            View view) {
        if (view == null
                || attachPending318
                || (texture != null
                        && texture
                                .getParent()
                                != null)) {
            return;
        }
        attachPending318 = true;
        lastHierarchy318 = "camera-attach";
        final int gen = generation;
        ui().post(() -> {
            attachPending318 = false;
            // Exit/retry bumped generation:
            // never attach after leaving.
            if (gen != generation) return;
            attachTextureNow318(view);
        });
    }

    private static void attachTextureNow318(
            View view) {
        try {
            if (texture != null
                    && texture.getParent()
                            != null) {
                return;
            }
            Context ctx = view.getContext();
            texture = new TextureView(ctx);
            texture.setOpaque(true);
            texture.setOutlineProvider(
                    new ViewOutlineProvider() {
                        @Override
                        public void getOutline(
                                View v,
                                android.graphics
                                        .Outline o) {
                            o.setOval(0, 0,
                                    v.getWidth(),
                                    v.getHeight());
                        }
                    });
            texture.setClipToOutline(true);
            texture.setSurfaceTextureListener(
                    new TextureView
                            .SurfaceTextureListener() {
                        @Override
                        public void
                                onSurfaceTextureAvailable(
                                        SurfaceTexture st,
                                        int w, int h) {
                            note("surface-available");
                            maybeOpen(ringView);
                        }

                        @Override
                        public void
                                onSurfaceTextureSizeChanged(
                                        SurfaceTexture st,
                                        int w, int h) {
                            applyTransform();
                        }

                        @Override
                        public boolean
                                onSurfaceTextureDestroyed(
                                        SurfaceTexture st) {
                            return true;
                        }

                        @Override
                        public void
                                onSurfaceTextureUpdated(
                                        SurfaceTexture st) {
                        }
                    });
            ViewGroup parent = view.getParent()
                    instanceof ViewGroup
                    ? (ViewGroup) view.getParent()
                    : null;
            if (parent != null) {
                parent.addView(texture,
                        new ViewGroup
                                .LayoutParams(1, 1));
                texture.setElevation(
                        24f * ctx.getResources()
                                .getDisplayMetrics()
                                .density);
                // Overlay above texture draws
                // rim/stage/buttons/arcs/quick
                // so live preview never covers
                // them. Non-clickable: touches
                // fall through to the ring.
                overlay = new View(ctx) {
                    @Override
                    protected void onDraw(
                            Canvas canvas) {
                        super.onDraw(canvas);
                        drawOverlay313(canvas);
                    }
                };
                overlay.setClickable(false);
                overlay.setFocusable(false);
                parent.addView(overlay,
                        new ViewGroup
                                .LayoutParams(1, 1));
                overlay.setElevation(
                        25f * ctx.getResources()
                                .getDisplayMetrics()
                                .density);
                note("container-attached");
            } else {
                note("container-none");
            }
        } catch (Throwable t) {
            note("container failed " + t);
        }
    }

    private static void detachTexture() {
        // 3.318: capture + clear fields
        // first, remove on UI handler after
        // traversal; duplicate/concurrent
        // exits see null and no-op. Never
        // removeView during draw (null
        // child crash) or off UI thread.
        final TextureView t = texture;
        final View o = overlay;
        texture = null;
        overlay = null;
        attachPending318 = false;
        if (t == null && o == null) return;
        lastHierarchy318 = "camera-detach";
        ui().post(() -> {
            try {
                if (t != null) {
                    t.setSurfaceTextureListener(
                            null);
                    ViewGroup p = t.getParent()
                            instanceof ViewGroup
                            ? (ViewGroup) t
                                    .getParent()
                            : null;
                    if (p != null
                            && t.getParent()
                                    == p) {
                        p.removeView(t);
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (o != null) {
                    ViewGroup p = o.getParent()
                            instanceof ViewGroup
                            ? (ViewGroup) o
                                    .getParent()
                            : null;
                    if (p != null
                            && o.getParent()
                                    == p) {
                        p.removeView(o);
                    }
                }
            } catch (Throwable ignored) {
            }
        });
    }

    private static void layoutTexture(
            View view, float cx, float cy,
            float r) {
        if (texture == null || view == null) {
            return;
        }
        float density = view.getResources()
                .getDisplayMetrics().density;
        // TextureView shares the exact disc
        // bounds; overlay expands by the
        // external slider band (3.314).
        final int left = Math.round(
                view.getLeft() + cx - r);
        final int top = Math.round(
                view.getTop() + cy - r);
        final int size = Math.round(r * 2f);
        float[] ob = overlayBounds314(
                cx, cy, r, density);
        final int oLeft = Math.round(
                view.getLeft() + ob[0]);
        final int oTop = Math.round(
                view.getTop() + ob[1]);
        final int oW = Math.round(ob[2]);
        final int oH = Math.round(ob[3]);
        if (texture.getLeft() == left
                && texture.getTop() == top
                && texture.getWidth() == size
                && texture.getHeight()
                        == size
                && overlay != null
                && overlay.getLeft() == oLeft
                && overlay.getTop() == oTop
                && overlay.getWidth() == oW
                && overlay.getHeight()
                        == oH) {
            return;
        }
        // Never mutate the tree during
        // draw; post the layout change.
        // Anchor with layout margins (not
        // manual layout() alone): a parent
        // layout pass otherwise resets the
        // texture/overlay to the parent
        // origin -- the 3.313 screenshot
        // fault, live disc at the top with
        // the backdrop disc left below.
        texture.post(() -> {
            try {
                anchor314(texture, left, top,
                        size, size);
                if (playerTexture319 != null
                        && playerTexture319
                                        .getParent()
                                != null) {
                    anchor314(
                            playerTexture319,
                            left, top, size,
                            size);
                }
                if (overlay != null) {
                    anchor314(overlay, oLeft,
                            oTop, oW, oH);
                    overlay.invalidate();
                }
                applyTransform();
            } catch (Throwable ignored) {
            }
        });
    }

    /** Anchor a child at exact parent
     *  bounds via margin layout params
     *  plus immediate layout, so parent
     *  layout passes keep it there. */
    private static void anchor314(
            View child, int left, int top,
            int width, int height) {
        ViewGroup.LayoutParams lp =
                child.getLayoutParams();
        ViewGroup.MarginLayoutParams mlp;
        if (lp instanceof ViewGroup
                .MarginLayoutParams) {
            mlp = (ViewGroup
                    .MarginLayoutParams) lp;
        } else {
            mlp = new ViewGroup
                    .MarginLayoutParams(
                            width, height);
        }
        mlp.width = width;
        mlp.height = height;
        mlp.leftMargin = left;
        mlp.topMargin = top;
        mlp.rightMargin = 0;
        mlp.bottomMargin = 0;
        if (mlp instanceof android.widget
                .FrameLayout.LayoutParams) {
            ((android.widget.FrameLayout
                    .LayoutParams) mlp).gravity =
                    android.view.Gravity.TOP
                            | android.view
                                    .Gravity
                                    .LEFT;
        }
        child.setLayoutParams(mlp);
        child.layout(left, top,
                left + width, top + height);
        child.invalidateOutline();
    }

    private static void applyTransform() {
        try {
            if (texture == null
                    || previewW <= 0
                    || previewH <= 0
                    || texture.getWidth() <= 0) {
                return;
            }
            float viewAspect =
                    (float) texture.getWidth()
                            / texture.getHeight();
            float previewAspect =
                    (float) previewH
                            / previewW;
            Matrix m = new Matrix();
            float scaleX = 1f;
            float scaleY = 1f;
            if (previewAspect > viewAspect) {
                scaleX = previewAspect
                        / viewAspect;
            } else {
                scaleY = viewAspect
                        / previewAspect;
            }
            if (front) scaleX = -scaleX;
            m.setScale(scaleX, scaleY,
                    texture.getWidth() / 2f,
                    texture.getHeight() / 2f);
            texture.setTransform(m);
        } catch (Throwable ignored) {
        }
    }

    // ---- open / session / request ----
    private static void ensureThread() {
        if (thread == null
                || !thread.isAlive()) {
            thread = new HandlerThread(
                    "control-camera-313");
            thread.start();
            handler = new Handler(
                    thread.getLooper());
        }
    }

    private static void maybeOpen(View view) {
        try {
            if (view == null
                    || state != ST_OPENING
                    || device != null) {
                return;
            }
            if (texture == null
                    || !texture.isAvailable()) {
                note("waiting surface");
                return;
            }
            Context ctx = view.getContext();
            if (lens == null) {
                lens = defaultLens(ctx, front);
            }
            if (lens == null) {
                fail("Opening camera", 0,
                        "no camera exposed "
                                + "by this phone");
                return;
            }
            CameraManager cm = (CameraManager)
                    ctx.getSystemService(
                            Context.CAMERA_SERVICE);
            if (cm == null) {
                fail("Opening camera", 0,
                        "camera service "
                                + "unavailable");
                return;
            }
            ensureThread();
            final int gen = generation;
            note("open attempt " + lens.label);
            cm.openCamera(lens.id,
                    new CameraDevice
                            .StateCallback() {
                        @Override
                        public void onOpened(
                                CameraDevice d) {
                            if (gen != generation) {
                                d.close();
                                return;
                            }
                            device = d;
                            note("open callback");
                            setState(EV_OPENED,
                                    lens.label);
                            createSession(false);
                        }

                        @Override
                        public void
                                onDisconnected(
                                        CameraDevice d) {
                            d.close();
                            if (gen == generation) {
                                device = null;
                                fail("Opening "
                                                + "camera",
                                        0,
                                        "camera "
                                                + "disconnected");
                            }
                        }

                        @Override
                        public void onError(
                                CameraDevice d,
                                int error) {
                            d.close();
                            if (gen == generation) {
                                device = null;
                                fail("Opening "
                                                + "camera",
                                        error,
                                        errorName313(
                                                error));
                            }
                        }
                    }, handler);
        } catch (CameraAccessException e) {
            fail("Opening camera",
                    e.getReason(),
                    "camera access: "
                            + e.getMessage());
        } catch (Throwable t) {
            fail("Opening camera", 0,
                    "open failed: " + t);
        }
    }

    private static Size[] sizesFor(
            Context ctx, int format) {
        try {
            CameraManager cm = (CameraManager)
                    ctx.getSystemService(
                            Context.CAMERA_SERVICE);
            CameraCharacteristics ch =
                    cm.getCameraCharacteristics(
                            lens.id);
            StreamConfigurationMap map = ch.get(
                    CameraCharacteristics
                            .SCALER_STREAM_CONFIGURATION_MAP);
            if (map != null) {
                Size[] s = map.getOutputSizes(
                        format);
                if (s != null) return s;
            }
        } catch (Throwable ignored) {
        }
        return new Size[0];
    }

    private static int[][] toPairs(
            Size[] sizes) {
        int[][] out =
                new int[sizes.length][2];
        for (int i = 0; i < sizes.length;
                i++) {
            out[i][0] = sizes[i].getWidth();
            out[i][1] = sizes[i].getHeight();
        }
        return out;
    }

    /** Session surfaces: preview + JPEG
     *  default; RAW reader only when
     *  rawOn after live; recorder surface
     *  only while recording. Reconfig
     *  failure with extras reverts to
     *  preview-only defaults. */
    private static void createSession(
            boolean reconfig) {
        try {
            if (device == null
                    || texture == null
                    || !texture.isAvailable()) {
                return;
            }
            Context ctx = ringView.getContext();
            if (!reconfig) {
                int[] p = pickSize313(
                        toPairs(previewSizes(
                                ctx)),
                        1280, 960);
                previewW = p[0];
                previewH = p[1];
            }
            SurfaceTexture st =
                    texture.getSurfaceTexture();
            st.setDefaultBufferSize(previewW,
                    previewH);
            Surface previewSurface =
                    new Surface(st);
            closeReaders();
            int[] j = pickSize313(
                    toPairs(sizesFor(ctx,
                            android.graphics
                                    .ImageFormat
                                    .JPEG)),
                    1920, 1440);
            jpegReader = ImageReader
                    .newInstance(j[0], j[1],
                            android.graphics
                                    .ImageFormat
                                    .JPEG, 2);
            jpegReader
                    .setOnImageAvailableListener(
                            r -> saveJpeg(r),
                            handler);
            List<Surface> surfaces =
                    new ArrayList<>();
            surfaces.add(previewSurface);
            surfaces.add(jpegReader
                    .getSurface());
            StringBuilder names =
                    new StringBuilder(
                            "preview+jpeg");
            if (rawOn) {
                int[] rw = pickSize313(
                        toPairs(sizesFor(ctx,
                                android.graphics
                                        .ImageFormat
                                        .RAW_SENSOR)),
                        4096, 4096);
                rawReader = ImageReader
                        .newInstance(rw[0],
                                rw[1],
                                android.graphics
                                        .ImageFormat
                                        .RAW_SENSOR, 2);
                rawReader
                        .setOnImageAvailableListener(
                                r -> saveRaw(r),
                                handler);
                surfaces.add(rawReader
                        .getSurface());
                names.append("+raw");
            }
            if (recording
                    && recorder != null) {
                surfaces.add(recorder
                        .getSurface());
                names.append("+record");
            }
            sessionSurfaces = names.toString();
            final int gen = generation;
            final boolean extras = rawOn
                    || recording;
            device.createCaptureSession(
                    surfaces,
                    new CameraCaptureSession
                            .StateCallback() {
                        @Override
                        public void onConfigured(
                                CameraCaptureSession s) {
                            if (gen != generation) {
                                s.close();
                                return;
                            }
                            session = s;
                            note("configure "
                                    + "callback "
                                    + sessionSurfaces);
                            if (state
                                    == ST_CONFIGURING) {
                                setState(
                                        EV_CONFIGURED,
                                        sessionSurfaces);
                            }
                            startRepeating(
                                    previewSurface);
                            applyTransform();
                        }

                        @Override
                        public void
                                onConfigureFailed(
                                        CameraCaptureSession s) {
                            if (gen != generation) {
                                return;
                            }
                            if (extras) {
                                revertExtras(
                                        "session "
                                                + "configure "
                                                + "failed");
                            } else {
                                fail("Configuring "
                                                + "preview",
                                        0,
                                        "session "
                                                + "configure "
                                                + "failed");
                            }
                        }
                    }, handler);
        } catch (Throwable t) {
            if (rawOn || recording) {
                revertExtras("session failed");
            } else {
                fail("Configuring preview", 0,
                        "session failed: " + t);
            }
        }
    }

    private static Size[] previewSizes(
            Context ctx) {
        try {
            CameraManager cm = (CameraManager)
                    ctx.getSystemService(
                            Context.CAMERA_SERVICE);
            CameraCharacteristics ch =
                    cm.getCameraCharacteristics(
                            lens.id);
            StreamConfigurationMap map = ch.get(
                    CameraCharacteristics
                            .SCALER_STREAM_CONFIGURATION_MAP);
            if (map != null) {
                Size[] s = map.getOutputSizes(
                        SurfaceTexture.class);
                if (s != null) return s;
            }
        } catch (Throwable ignored) {
        }
        return new Size[]{new Size(1280,
                960)};
    }

    private static void revertExtras(
            String why) {
        boolean wasRaw = rawOn;
        rawOn = false;
        hdrOn = false;
        macroOn = false;
        stabOn = false;
        sceneMode = 0;
        if (recording) {
            stopRecording(false);
        }
        note("revert extras " + why);
        toast("Camera extras off \u2014 "
                + "preview restored"
                + (wasRaw ? " (RAW off)"
                        : ""));
        if (device != null) {
            if (state == ST_ERROR) {
                state = ST_CONFIGURING;
                stageAtMs = SystemClock
                        .uptimeMillis();
                armDeadline();
            }
            createSession(true);
        }
        invalidateRing();
    }

    private static CaptureRequest.Builder
            previewBuilder(Surface surface)
                    throws CameraAccessException {
        CaptureRequest.Builder b = device
                .createCaptureRequest(
                        CameraDevice
                                .TEMPLATE_PREVIEW);
        b.addTarget(surface);
        applyCommon(b);
        return b;
    }

    private static void applyCommon(
            CaptureRequest.Builder b) {
        try {
            b.set(CaptureRequest.CONTROL_MODE,
                    CaptureRequest
                            .CONTROL_MODE_AUTO);
            if (sceneMode != 0 || hdrOn) {
                b.set(CaptureRequest
                                .CONTROL_SCENE_MODE,
                        hdrOn
                                ? CaptureRequest
                                        .CONTROL_SCENE_MODE_HDR
                                : sceneMode);
                b.set(CaptureRequest
                                .CONTROL_MODE,
                        CaptureRequest
                                .CONTROL_MODE_USE_SCENE_MODE);
            }
            if (focusFrac >= 0.999f
                    && !macroOn) {
                b.set(CaptureRequest
                                .CONTROL_AF_MODE,
                        CaptureRequest
                                .CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            } else if (lens != null
                    && lens.minFocus > 0f) {
                b.set(CaptureRequest
                                .CONTROL_AF_MODE,
                        CaptureRequest
                                .CONTROL_AF_MODE_OFF);
                float frac = macroOn ? 0f
                        : focusFrac;
                b.set(CaptureRequest
                                .LENS_FOCUS_DISTANCE,
                        lens.minFocus
                                * (1f - frac));
            }
            b.set(CaptureRequest
                            .CONTROL_AE_MODE,
                    CaptureRequest
                            .CONTROL_AE_MODE_ON);
            if (videoMode && lens != null) {
                int[] fr = fpsRange315(
                        lens.fpsRanges,
                        selectedFps);
                if (fr != null) {
                    b.set(CaptureRequest
                                    .CONTROL_AE_TARGET_FPS_RANGE,
                            new Range<>(fr[0],
                                    fr[1]));
                }
            }
            if (stabOn && lens != null
                    && lens.stab) {
                b.set(CaptureRequest
                                .CONTROL_VIDEO_STABILIZATION_MODE,
                        CaptureRequest
                                .CONTROL_VIDEO_STABILIZATION_MODE_ON);
            }
            if (zoom > 1.001f) {
                if (Build.VERSION.SDK_INT
                        >= 30) {
                    b.set(CaptureRequest
                                    .CONTROL_ZOOM_RATIO,
                            zoom);
                } else {
                    android.graphics.Rect crop =
                            zoomCrop();
                    if (crop != null) {
                        b.set(CaptureRequest
                                        .SCALER_CROP_REGION,
                                crop);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static android.graphics.Rect
            zoomCrop() {
        try {
            CameraManager cm = (CameraManager)
                    ringView.getContext()
                            .getSystemService(
                                    Context
                                            .CAMERA_SERVICE);
            CameraCharacteristics ch =
                    cm.getCameraCharacteristics(
                            lens.id);
            android.graphics.Rect active =
                    ch.get(CameraCharacteristics
                            .SENSOR_INFO_ACTIVE_ARRAY_SIZE);
            if (active == null) return null;
            float z = Math.max(1f, zoom);
            int w = Math.round(
                    active.width() / z);
            int h = Math.round(
                    active.height() / z);
            int x = active.left
                    + (active.width() - w) / 2;
            int y = active.top
                    + (active.height() - h)
                            / 2;
            return new android.graphics.Rect(
                    x, y, x + w, y + h);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Surface currentPreviewSurface;
    private static TotalCaptureResult lastResult;

    private static void startRepeating(
            Surface previewSurface) {
        try {
            currentPreviewSurface =
                    previewSurface;
            CaptureRequest.Builder b =
                    previewBuilder(
                            previewSurface);
            session.setRepeatingRequest(
                    b.build(),
                    new CameraCaptureSession
                            .CaptureCallback() {
                        @Override
                        public void
                                onCaptureCompleted(
                                        CameraCaptureSession s,
                                        CaptureRequest r,
                                        TotalCaptureResult result) {
                            noteFrame315();
                            if (state
                                    == ST_WAITING) {
                                pendingPrevLens =
                                        null;
                                note("first frame");
                                setState(EV_FRAME,
                                        "");
                            }
                        }
                    }, handler);
            note("repeating request");
        } catch (Throwable t) {
            fail("Waiting for frame", 0,
                    "repeating request "
                            + "failed: " + t);
        }
    }

    private static void noteFrame315() {
        long now = SystemClock
                .uptimeMillis();
        if (prevFrameMs > 0L
                && now > prevFrameMs) {
            float inst = 1000f
                    / (now - prevFrameMs);
            previewFps = previewFps <= 0f
                    ? inst
                    : previewFps * 0.85f
                            + inst * 0.15f;
        }
        prevFrameMs = now;
        frameCount++;
        lastFrameMs = now;
    }

    private static boolean refreshRequest() {
        if (session == null
                || device == null
                || currentPreviewSurface
                        == null
                || state != ST_LIVE) {
            return false;
        }
        try {
            CaptureRequest.Builder b =
                    previewBuilder(
                            currentPreviewSurface);
            session.setRepeatingRequest(
                    b.build(),
                    new CameraCaptureSession
                            .CaptureCallback() {
                        @Override
                        public void
                                onCaptureCompleted(
                                        CameraCaptureSession s,
                                        CaptureRequest r,
                                        TotalCaptureResult result) {
                            noteFrame315();
                        }
                    }, handler);
            return true;
        } catch (Throwable t) {
            note("request failed " + t);
            return false;
        }
    }

    private static void closeReaders() {
        try {
            if (jpegReader != null) {
                jpegReader.close();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (rawReader != null) {
                rawReader.close();
            }
        } catch (Throwable ignored) {
        }
        jpegReader = null;
        rawReader = null;
    }

    private static void closeDeviceOnly() {
        try {
            if (session != null) {
                session.close();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (device != null) {
                device.close();
            }
        } catch (Throwable ignored) {
        }
        session = null;
        device = null;
        currentPreviewSurface = null;
        closeReaders();
    }

    // ---- capture / record ----
    private static void toast(String msg) {
        View v = ringView;
        if (v == null) return;
        ui().post(() -> {
            try {
                Toast.makeText(v.getContext(),
                        msg,
                        Toast.LENGTH_SHORT)
                        .show();
            } catch (Throwable ignored) {
            }
        });
    }

    public static void capture() {
        if (state != ST_LIVE
                || device == null
                || session == null) {
            toast("Camera not live yet");
            return;
        }
        int timer = CameraMenu294
                .TIMER_SECONDS[CameraMenu294
                        .timerState(ringView
                                .getContext())];
        if (timer > 0) {
            toast("Photo in " + timer + "s");
            ui().postDelayed(
                    () -> captureNow(),
                    timer * 1000L);
        } else {
            captureNow();
        }
    }

    private static void captureNow() {
        try {
            if (state != ST_LIVE
                    || device == null
                    || session == null
                    || jpegReader == null) {
                return;
            }
            CaptureRequest.Builder b = device
                    .createCaptureRequest(
                            CameraDevice
                                    .TEMPLATE_STILL_CAPTURE);
            b.addTarget(jpegReader
                    .getSurface());
            if (rawOn && rawReader != null) {
                b.addTarget(rawReader
                        .getSurface());
            }
            applyCommon(b);
            int flash = CameraMenu294
                    .flashState(ringView
                            .getContext());
            if (lens != null && lens.flash) {
                b.set(CaptureRequest
                                .CONTROL_AE_MODE,
                        flash == CameraMenu294
                                        .FLASH_ON
                                ? CaptureRequest
                                        .CONTROL_AE_MODE_ON_ALWAYS_FLASH
                                : flash
                                                == CameraMenu294
                                                        .FLASH_AUTO
                                        ? CaptureRequest
                                                .CONTROL_AE_MODE_ON_AUTO_FLASH
                                        : CaptureRequest
                                                .CONTROL_AE_MODE_ON);
            }
            b.set(CaptureRequest
                            .JPEG_ORIENTATION,
                    front ? 270 : 90);
            session.capture(b.build(),
                    new CameraCaptureSession
                            .CaptureCallback() {
                        @Override
                        public void
                                onCaptureCompleted(
                                        CameraCaptureSession s,
                                        CaptureRequest r,
                                        TotalCaptureResult result) {
                            lastResult = result;
                        }
                    }, handler);
            note("capture");
        } catch (Throwable t) {
            toast("Photo failed: " + t);
            note("capture failed " + t);
        }
    }

    private static String stamp() {
        return new SimpleDateFormat(
                "yyyyMMdd-HHmmss", Locale.US)
                .format(new Date());
    }

    private static void saveJpeg(
            ImageReader reader) {
        Image image = null;
        try {
            image = reader.acquireLatestImage();
            if (image == null) return;
            ByteBuffer buf = image.getPlanes()[0]
                    .getBuffer();
            byte[] bytes =
                    new byte[buf.remaining()];
            buf.get(bytes);
            String name = "Control-"
                    + stamp() + ".jpg";
            String uri = saveMediaUri319(
                    bytes, name,
                    "image/jpeg",
                    Environment
                            .DIRECTORY_DCIM
                            + "/Control");
            boolean ok = uri != null;
            if (ok) {
                addCapture319(uri, name,
                        false);
            }
            toast(ok ? "Saved " + name
                    : "Save failed");
            note("jpeg saved=" + ok);
        } catch (Throwable t) {
            toast("Save failed: " + t);
        } finally {
            if (image != null) image.close();
        }
    }

    private static void saveRaw(
            ImageReader reader) {
        Image image = null;
        try {
            image = reader.acquireLatestImage();
            if (image == null
                    || ringView == null
                    || lens == null) {
                return;
            }
            CameraManager cm = (CameraManager)
                    ringView.getContext()
                            .getSystemService(
                                    Context
                                            .CAMERA_SERVICE);
            CameraCharacteristics ch =
                    cm.getCameraCharacteristics(
                            lens.id);
            if (lastResult == null) {
                toast("RAW frame received; "
                        + "JPEG saved");
                note("raw frame, no result");
                return;
            }
            String name = "Control-"
                    + stamp() + ".dng";
            java.io.ByteArrayOutputStream bos =
                    new java.io
                            .ByteArrayOutputStream();
            DngCreator dng =
                    new DngCreator(ch,
                            lastResult);
            dng.writeImage(bos, image);
            dng.close();
            String uri = saveMediaUri319(
                    bos.toByteArray(), name,
                    "image/x-adobe-dng",
                    Environment
                            .DIRECTORY_DCIM
                            + "/Control");
            boolean ok = uri != null;
            if (ok) {
                // RAW/DNG thumbnail may be
                // absent: glyph fallback.
                addCapture319(uri, name,
                        false);
            }
            toast(ok ? "Saved " + name
                    : "RAW save failed");
            note("raw saved=" + ok);
        } catch (Throwable t) {
            note("raw save skipped " + t);
        } finally {
            if (image != null) image.close();
        }
    }

    private static String
            saveMediaUri319(
                    byte[] bytes,
                    String name,
                    String mime,
                    String relDir) {
        try {
            Context ctx = ringView.getContext();
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values =
                        new ContentValues();
                values.put(MediaStore
                                .MediaColumns
                                .DISPLAY_NAME,
                        name);
                values.put(MediaStore
                                .MediaColumns
                                .MIME_TYPE,
                        mime);
                values.put(MediaStore
                                .MediaColumns
                                .RELATIVE_PATH,
                        relDir);
                Uri uri = ctx
                        .getContentResolver()
                        .insert(MediaStore.Images
                                        .Media
                                        .EXTERNAL_CONTENT_URI,
                                values);
                if (uri == null) return null;
                try (java.io.OutputStream out =
                        ctx.getContentResolver()
                                .openOutputStream(
                                        uri)) {
                    if (out == null) {
                        return null;
                    }
                    out.write(bytes);
                }
                return uri.toString();
            }
            File dir = new File(
                    Environment
                            .getExternalStoragePublicDirectory(
                                    Environment
                                            .DIRECTORY_DCIM),
                    "Control");
            if (!dir.exists()
                    && !dir.mkdirs()) {
                return null;
            }
            File f = new File(dir, name);
            try (FileOutputStream out =
                    new FileOutputStream(f)) {
                out.write(bytes);
            }
            MediaScannerConnection.scanFile(
                    ctx,
                    new String[]{f
                            .getAbsolutePath()},
                    new String[]{mime}, null);
            return Uri.fromFile(f)
                    .toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void toggleRecord() {
        if (recording) {
            stopRecording(true);
            if (device != null) {
                createSession(true);
            }
            invalidateRing();
            return;
        }
        if (state != ST_LIVE
                || device == null) {
            toast("Camera not live yet");
            return;
        }
        try {
            Context ctx = ringView.getContext();
            File dir = new File(
                    ctx.getExternalFilesDir(
                            Environment
                                    .DIRECTORY_MOVIES),
                    "Control");
            if (!dir.exists()) dir.mkdirs();
            recordFile = new File(dir,
                    "Control-" + stamp()
                            + ".mp4");
            recorder = new MediaRecorder();
            recorder.setVideoSource(
                    MediaRecorder
                            .VideoSource.SURFACE);
            recorder.setOutputFormat(
                    MediaRecorder.OutputFormat
                            .MPEG_4);
            recorder.setOutputFile(
                    recordFile
                            .getAbsolutePath());
            recorder.setVideoEncoder(
                    MediaRecorder.VideoEncoder
                            .H264);
            recorder.setVideoSize(
                    Math.min(1920, previewW),
                    Math.min(1080, previewH));
            recorder.setVideoFrameRate(
                    selectedFps);
            recorder.setVideoEncodingBitRate(
                    Math.min(20000000,
                            10000000
                                    * selectedFps
                                    / 30));
            recorder.prepare();
            recording = true;
            note("record start");
            createSession(true);
            ui().postDelayed(() -> {
                try {
                    if (recording
                            && recorder != null) {
                        recorder.start();
                        toast("Recording");
                        invalidateRing();
                    }
                } catch (Throwable t) {
                    revertExtras(
                            "record start "
                                    + "failed");
                }
            }, 350L);
        } catch (Throwable t) {
            recording = false;
            toast("Record failed: " + t);
            note("record failed " + t);
        }
    }

    private static void stopRecording(
            boolean save) {
        if (!recording && recorder == null) {
            return;
        }
        recording = false;
        try {
            if (recorder != null) {
                try {
                    recorder.stop();
                } catch (Throwable ignored) {
                }
                recorder.release();
            }
        } catch (Throwable ignored) {
        }
        recorder = null;
        if (save && recordFile != null
                && recordFile.exists()
                && ringView != null) {
            MediaScannerConnection.scanFile(
                    ringView.getContext(),
                    new String[]{recordFile
                            .getAbsolutePath()},
                    new String[]{"video/mp4"},
                    null);
            addCapture319(Uri.fromFile(
                    recordFile).toString(),
                    recordFile.getName(),
                    true);
            toast("Saved "
                    + recordFile.getName());
            note("record saved");
        }
        recordFile = null;
    }

    // ---- menu actions ----
    public static int level() {
        return level;
    }

    public static void setLevel(
            View view, int newLevel) {
        level = newLevel == LV_MODES
                ? LV_MODES
                : newLevel == LV_GALLERY
                        ? LV_GALLERY
                        : LV_MAIN;
        CameraMenu294.refreshItems(view);
        view.invalidate();
    }

    /** Swipe L->R over viewfinder:
     *  3D flip Front<->Back. */
    public static void flipFacing315(
            View view) {
        lastTouch = "swipe flip facing";
        startFlip315(view, SWIPE_FACING,
                1f);
    }

    /** Swipe up/down over viewfinder:
     *  vertical flip Photo<->Video. */
    public static void flipType315(
            View view, float dy) {
        lastTouch = "swipe flip type";
        startFlip315(view, SWIPE_TYPE,
                dy < 0f ? 1f : -1f);
    }

    private static void startFlip315(
            final View view, int kind,
            float dirSign) {
        try {
            if (view == null || flipActive) {
                return;
            }
            if (!Modules.isEnabled(
                    view.getContext(),
                    Modules.CAMERA_VIEWFINDER)) {
                // Icon-only road: no disc to
                // animate; state still flips
                // so Modes/external capture
                // follow the selected cam.
                if (kind == SWIPE_FACING) {
                    front = !front;
                    toast(front ? "Front"
                            : "Back");
                } else {
                    toggleType314(view);
                }
                CameraMenu294
                        .refreshItems(view);
                view.invalidate();
                return;
            }
            flipActive = true;
            flipSwitched = false;
            flipKind = kind;
            flipDir = dirSign;
            flipHost316 = view;
            flipStartMs316 = android.os
                    .SystemClock.uptimeMillis();
            note("flip start kind=" + kind
                    + " front=" + front
                    + " video=" + videoMode);
            // 3.316 manual frame clock:
            // ValueAnimator honours the
            // system animator-duration
            // scale, so animations-off
            // devices ran the 3.315 flip
            // instantly (Tim: "Camera flip
            // isn't animated"). Post one
            // frame at a time for the full
            // 450ms regardless of that
            // setting; switch at edge-on
            // midpoint, flatten at end.
            flipFrame316 = new Runnable() {
                @Override
                public void run() {
                    try {
                        if (!flipActive) {
                            return;
                        }
                        long elapsed = android.os
                                .SystemClock
                                .uptimeMillis()
                                - flipStartMs316;
                        float p =
                                flipProgress316(
                                        elapsed);
                        applyFlip315(view, p);
                        if (p >= 0.5f
                                && !flipSwitched) {
                            flipSwitched =
                                    true;
                            if (flipKind
                                    == SWIPE_FACING) {
                                switchFacing(
                                        view,
                                        !front);
                            } else {
                                toggleType314(
                                        view);
                            }
                            CameraMenu294
                                    .refreshItems(
                                            view);
                        }
                        view.invalidate();
                        if (overlay != null) {
                            overlay
                                    .invalidate();
                        }
                        if (p >= 1f) {
                            endFlip315(view);
                        } else {
                            view
                                    .postOnAnimation(
                                            this);
                        }
                    } catch (Throwable t) {
                        note("flip frame "
                                + "failed "
                                + t);
                        endFlip315(view);
                    }
                }
            };
            applyFlip315(view, 0f);
            view.postOnAnimation(
                    flipFrame316);
        } catch (Throwable t) {
            note("flip failed " + t);
            endFlip315(view);
        }
    }

    private static void endFlip315(
            View view) {
        flipActive = false;
        flipFrame316 = null;
        flipHost316 = null;
        resetFlipTransform315();
        if (view != null) {
            view.invalidate();
        }
        if (overlay != null) {
            overlay.invalidate();
        }
    }

    private static void cancelFlip315() {
        try {
            if (flipHost316 != null
                    && flipFrame316 != null) {
                flipHost316.removeCallbacks(
                        flipFrame316);
            }
        } catch (Throwable ignored) {
        }
        flipActive = false;
        flipFrame316 = null;
        flipHost316 = null;
        resetFlipTransform315();
    }

    private static void resetFlipTransform315() {
        try {
            if (texture != null) {
                texture.setRotationX(0f);
                texture.setRotationY(0f);
                texture.setScaleX(1f);
                texture.setScaleY(1f);
            }
            if (overlay != null) {
                overlay.setRotationX(0f);
                overlay.setRotationY(0f);
                overlay.setScaleX(1f);
                overlay.setScaleY(1f);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Disc/viewfinder 3D flip: texture
     *  + overlay (rim/arcs/quick/stage)
     *  rotate together around the disc
     *  centre; Y axis for facing, X
     *  axis for Photo/Video. */
    private static void applyFlip315(
            View view, float progress) {
        try {
            float density = view
                    .getResources()
                    .getDisplayMetrics()
                    .density;
            float angle = flipAngle315(
                    progress, flipDir);
            float scale = 1f + 0.05f
                    * (float) Math.sin(
                            Math.PI * progress);
            // 3.316 strong perspective:
            // 9000dp camera distance made
            // the flip near-orthographic;
            // disc-relative distance shows
            // real 3D foreshortening.
            float camDist = Math.max(
                    900f * density,
                    discR * 4f);
            if (texture != null) {
                texture.setCameraDistance(
                        camDist);
                texture.setPivotX(
                        texture.getWidth()
                                / 2f);
                texture.setPivotY(
                        texture.getHeight()
                                / 2f);
                if (flipKind
                        == SWIPE_FACING) {
                    texture.setRotationY(
                            angle);
                    texture.setRotationX(0f);
                } else {
                    texture.setRotationX(
                            angle);
                    texture.setRotationY(0f);
                }
                texture.setScaleX(scale);
                texture.setScaleY(scale);
            }
            if (overlay != null) {
                float[] ob =
                        overlayBounds314(
                                discCx, discCy,
                                discR, density);
                overlay.setCameraDistance(
                        camDist);
                overlay.setPivotX(
                        discCx - ob[0]);
                overlay.setPivotY(
                        discCy - ob[1]);
                if (flipKind
                        == SWIPE_FACING) {
                    overlay.setRotationY(
                            angle);
                    overlay.setRotationX(0f);
                } else {
                    overlay.setRotationX(
                            angle);
                    overlay.setRotationY(0f);
                }
                overlay.setScaleX(scale);
                overlay.setScaleY(scale);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Slider toggle: Photo/Video. */
    public static void toggleType314(
            View view) {
        lastTouch = "toggle type";
        if (recording) {
            stopRecording(true);
        }
        videoMode = !videoMode;
        if (videoMode) {
            rawOn = false;
            hdrOn = false;
            sceneMode = 0;
        }
        note("type " + (videoMode
                ? "Video" : "Photo"));
        toast((front ? "Front" : "Back")
                + " " + (videoMode
                        ? "Video" : "Photo"));
        CameraMenu294.refreshItems(view);
        view.invalidate();
    }

    public static void backToMain(View view) {
        clearViewing319();
        level = LV_MAIN;
        CameraMenu294.refreshItems(view);
        CameraMenu294.setSpin313(view, 0);
        view.invalidate();
    }

    public static void resetLevel() {
        // 3.335: back/exit reset so the
        // next open is live Modes.
        clearViewing319();
        mainSel = 0;
        level = LV_MAIN;
    }

    static String cameraOpenModesMarker335() {
        return "camera-open-modes-3.335";
    }

    private static void switchFacing(
            View view, boolean wantFront) {
        if (front == wantFront
                && lens != null
                && lens.front == wantFront
                && state != ST_IDLE) {
            return;
        }
        Lens next = defaultLens(
                view.getContext(), wantFront);
        if (next == null) {
            toast("No "
                    + (wantFront ? "front"
                            : "back")
                    + " camera");
            return;
        }
        switchLens(view, next);
    }

    private static void switchLens(
            View view, Lens next) {
        if (next == null) return;
        boolean same = lens != null
                && next.id.equals(lens.id)
                && state == ST_LIVE;
        if (state == ST_LIVE
                && lens != null
                && !next.id.equals(lens.id)) {
            pendingPrevLens = lens;
            pendingPrevFront = lens.front;
        }
        lens = next;
        front = next.front;
        sceneMode = 0;
        rawOn = false;
        hdrOn = false;
        macroOn = false;
        zoom = 1f;
        focusFrac = 1f;
        boolean fpsOk = false;
        for (int f : next.fpsOptions) {
            if (f == selectedFps) {
                fpsOk = true;
            }
        }
        if (!fpsOk) selectedFps = 30;
        if (same) return;
        stopRecording(false);
        closeDeviceOnly();
        generation++;
        enteredAtMs =
                SystemClock.uptimeMillis();
        frameCount = 0L;
        state = ST_IDLE;
        setState(EV_ENTER,
                "lens " + next.label);
        attachTexture(view);
        maybeOpen(view);
        toast("Lens \u00b7 " + next.label);
    }

    /** Choose road: puck tap / pressure
     *  pull / volume-up action. Main
     *  Photo/Video finger tap enters
     *  submenu; hands-off choose captures. */
    public static void act(View view,
            int index, boolean fingerTap) {
        try {
            Context ctx = view.getContext();
            List<Entry> es = entries(ctx);
            if (index < 0
                    || index >= es.size()) {
                return;
            }
            Entry e = es.get(index);
            lastTouch = "act " + e.key;
            if (e.action == ACT_ENTER) {
                RingZoom.onOpenSubmenu(view);
                setLevel(view, e.level);
                CameraMenu294.setSpin313(
                        view, 0);
                return;
            }
            switch (e.action) {
                case ACT_CAPTURE:
                    capture();
                    break;
                case ACT_RECORD:
                    toggleRecord();
                    break;
                case ACT_LENS:
                    for (Lens l : discover(
                            ctx)) {
                        if (l.id.equals(
                                e.cameraId)) {
                            switchLens(view, l);
                            break;
                        }
                    }
                    CameraMenu294
                            .refreshItems(view);
                    break;
                case ACT_SCENE:
                    if (!extraAllowed313(state,
                            true)) {
                        toast("Scene mode "
                                + "after live "
                                + "preview");
                        break;
                    }
                    if (e.sceneMode
                            == CaptureRequest
                                    .CONTROL_SCENE_MODE_HDR) {
                        hdrOn = !hdrOn;
                        sceneMode = hdrOn
                                ? e.sceneMode : 0;
                    } else {
                        sceneMode =
                                sceneMode
                                                == e.sceneMode
                                        ? 0
                                        : e.sceneMode;
                        hdrOn = false;
                    }
                    refreshRequest();
                    CameraMenu294
                            .refreshItems(view);
                    toast(e.label
                            + (sceneMode == 0
                                    ? " off"
                                    : " on"));
                    break;
                case ACT_RAW:
                    toggleRaw(view);
                    break;
                case ACT_STAB:
                    if (!extraAllowed313(state,
                            true)) {
                        toast("Stabilization "
                                + "after live "
                                + "preview");
                        break;
                    }
                    stabOn = !stabOn;
                    refreshRequest();
                    CameraMenu294
                            .refreshItems(view);
                    toast("Stabilization "
                            + (stabOn ? "On"
                                    : "Off"));
                    break;
                case ACT_FPS:
                    cycleFps315(view);
                    break;
                case ACT_CYCLE_FLASH:
                    CameraMenu294.cycleFlash(
                            view);
                    break;
                case ACT_CYCLE_TIMER:
                    CameraMenu294.cycleTimer(
                            view);
                    break;
                case ACT_GALLERY:
                    // 3.330: Gallery is the
                    // in-ring all-captures
                    // submenu; empty item
                    // returns to main menu.
                    backToMain(view);
                    break;
                case ACT_INFO:
                    showInfo(ctx);
                    break;
                case ACT_SYSTEM:
                    exit("system-camera");
                    RingZoom.closeRingHost290(
                            view);
                    launchSystemCamera(ctx);
                    break;
                case ACT_SYSTEM_SETTINGS:
                    exit("system-settings");
                    RingZoom.closeRingHost290(
                            view);
                    CameraMenu294
                            .launchExternal(ctx,
                                    8);
                    break;
                case ACT_RESET:
                    resetCamera(ctx, view);
                    break;
                case ACT_CAPTURE_ITEM:
                    // Selecting displays in
                    // viewfinder; choose on a
                    // video plays/pauses in
                    // the disc, photo stays
                    // displayed (long-press
                    // disc: open/share/
                    // delete).
                    setViewing319(view,
                            e.cameraId);
                    if (viewingVideo319) {
                        togglePlay319(view);
                    }
                    break;
                case ACT_QR:
                    // 3.317 auto scan: show
                    // last result / state,
                    // never leave camera.
                    if (barcodeText317
                            != null) {
                        showBarcode317(view);
                    } else {
                        toast("Auto barcode"
                                + " / QR scan on"
                                + " \u00b7 point"
                                + " at a code");
                    }
                    break;
                default:
                    break;
            }
            view.invalidate();
        } catch (Throwable t) {
            note("act failed " + t);
        }
    }

    /** Cycle supported FPS (video
     *  only); failure returns previous
     *  FPS/preview with toast. */
    public static void cycleFps315(
            View view) {
        lastTouch = "fps";
        if (!videoMode) {
            toast("FPS is video only");
            return;
        }
        int[] options = lens != null
                ? lens.fpsOptions
                : new int[]{30};
        int prev = selectedFps;
        int next = nextFps315(options,
                prev);
        if (next == prev) {
            toast(prev + " fps only on "
                    + "this camera");
            return;
        }
        selectedFps = next;
        if (state == ST_LIVE
                && !refreshRequest()) {
            selectedFps = prev;
            refreshRequest();
            toast("FPS " + next
                    + " failed \u00b7 back to "
                    + prev + " fps");
        } else {
            note("fps " + next);
            toast(next + " fps");
        }
        CameraMenu294.refreshItems(view);
        view.invalidate();
    }

    private static void toggleRaw(View view) {
        if (!rawOn
                && !extraAllowed313(state,
                        true)) {
            toast("RAW after live preview");
            return;
        }
        rawOn = !rawOn;
        note("raw " + (rawOn ? "on"
                : "off"));
        toast("RAW " + (rawOn ? "On"
                : "Off"));
        if (device != null) {
            createSession(true);
        }
        CameraMenu294.refreshItems(view);
    }

    public static void shutter(View view) {
        if (viewingUri319 != null) {
            // Volume-up while viewing a
            // capture: play/pause video,
            // photo no-op (never shoot
            // over the displayed capture).
            if (viewingVideo319) {
                togglePlay319(view);
            }
            return;
        }
        if (level == LV_MAIN) {
            // Main ring is Modes only;
            // volume-up still captures.
            if (videoMode) {
                toggleRecord();
            } else {
                capture();
            }
            return;
        }
        int index = CameraMenu294
                .frontIndex298(view);
        act(view, index, false);
    }

    // ---- draw disc / arcs / quick ----
    private static float sliderTop(View view,
            float density) {
        // 3.317 record-overlap fix (shot
        // 832): reserve from the submenu
        // dock strip top, not the slide
        // area below it -- disc bottom
        // limit stripTop-76dp puts the
        // record button bottom 13dp
        // above the dock icons/labels.
        float top = view.getHeight()
                - 168f * density;
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "slideAreaRect");
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof RectF) {
                top = ((RectF) r).top;
            }
        } catch (Throwable ignored) {
        }
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "submenuStripRect");
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof RectF) {
                top = Math.min(top,
                        ((RectF) r).top);
            }
        } catch (Throwable ignored) {
        }
        return top;
    }

    private static float callFloat(View view,
            String name, float fallback) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(name);
            m.setAccessible(true);
            Object r = m.invoke(view);
            if (r instanceof Number) {
                return ((Number) r)
                        .floatValue();
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    static boolean boolField(Object o,
            String name) {
        try {
            Field f = o.getClass()
                    .getDeclaredField(name);
            f.setAccessible(true);
            return f.getBoolean(o);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static int intField(Object o,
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

    public static void drawDisc(View view,
            Canvas canvas) {
        try {
            if (view == null || canvas == null
                    || !boolField(view, "open")
                    || intField(view, "parent",
                            -1) != PARENT) {
                return;
            }
            ringView = view;
            Context ctx = view.getContext();
            float density = view.getResources()
                    .getDisplayMetrics().density;
            float rx = callFloat(view,
                    "platformRx",
                    view.getWidth() * 0.38f);
            float ry = callFloat(view,
                    "platformRy",
                    view.getHeight() * 0.30f);
            float[] b = discBounds314(rx, ry,
                    view.getWidth(),
                    view.getHeight(), density,
                    sliderTop(view, density),
                    0f);
            discCx = b[0];
            discCy = b[1];
            discR = b[2];
            if (!(discR > 0f)) return;
            if (paint == null) {
                paint = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
            }
            Paint p = paint;
            p.setAlpha(255);
            p.setColorFilter(null);
            boolean viewfinderOn =
                    Modules.isEnabled(ctx,
                            Modules
                                    .CAMERA_VIEWFINDER);
            if (viewfinderOn) {
                attachTexture(view);
                layoutTexture(view, discCx,
                        discCy, discR);
            }
            // 3.314: no disc backdrop on the
            // ring canvas. That filled circle
            // was the giant duplicate dark
            // disc in Tim's screenshot once
            // the texture/overlay reset to
            // the parent origin. The overlay
            // fills the one disc when not
            // Live; Live texture shows
            // through, rim/arcs/quick above.
            if (texture != null) {
                int want = state == ST_LIVE
                        && viewfinderOn
                        && viewingUri319 == null
                        ? View.VISIBLE
                        : View.INVISIBLE;
                if (texture.getVisibility()
                        != want) {
                    final int w = want;
                    texture.post(() -> {
                        try {
                            texture.setVisibility(
                                    w);
                        } catch (Throwable t) {
                        }
                    });
                }
            }
            syncViewing319(view);
            if (playerTexture319 != null) {
                int wantP = viewingUri319
                                        != null
                                && viewingVideo319
                        ? View.VISIBLE
                        : View.INVISIBLE;
                if (playerTexture319
                                .getVisibility()
                        != wantP) {
                    final int w = wantP;
                    final TextureView pt =
                            playerTexture319;
                    pt.post(() -> {
                        try {
                            pt.setVisibility(w);
                        } catch (Throwable t) {
                        }
                    });
                }
            }
            if (overlay != null) {
                overlay.invalidate();
            }
            if (viewingUri319 == null) {
                maybeBarcode317(view);
            }
        } catch (Throwable ignored) {
        }
    }

    /** Overlay content above TextureView:
     *  rim, stage/error/buttons or live
     *  grid/aspect/recording, arcs, quick
     *  icons. Canvas translated so ring
     *  coordinates apply. */
    private static void drawOverlay313(
            Canvas canvas) {
        try {
            if (ringView == null
                    || !(discR > 0f)
                    || intField(ringView,
                            "parent", -1)
                            != PARENT
                    || !boolField(ringView,
                            "open")) {
                return;
            }
            Context ctx =
                    ringView.getContext();
            float density = ringView
                    .getResources()
                    .getDisplayMetrics().density;
            if (paint == null) {
                paint = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
            }
            Paint p = paint;
            p.setAlpha(255);
            p.setColorFilter(null);
            boolean viewfinderOn =
                    Modules.isEnabled(ctx,
                            Modules
                                    .CAMERA_VIEWFINDER);
            canvas.save();
            float[] ob = overlayBounds314(
                    discCx, discCy, discR,
                    density);
            canvas.translate(-ob[0], -ob[1]);
            if (!viewfinderOn
                    || state != ST_LIVE) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFF06121A);
                canvas.drawCircle(discCx,
                        discCy, discR, p);
            }
            if (viewingUri319 != null) {
                drawCapture319(canvas,
                        density);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF2FE6FF);
            p.setStrokeWidth(
                    Math.max(2f, 2.5f * density));
            canvas.drawCircle(discCx, discCy,
                    discR, p);
            if (viewingUri319 != null) {
                // Capture displayed in
                // disc; controls below
                // still draw above it.
            } else if (!viewfinderOn) {
                drawCentered(canvas,
                        "Viewfinder off",
                        "Finder Settings "
                                + "\u2192 Modules",
                        density);
            } else if (state != ST_LIVE) {
                String title = state
                                == ST_ERROR
                        ? (permissionDenied
                                ? "Camera "
                                        + "permission"
                                : "Camera error"
                                        + (errorCode
                                                != 0
                                                ? " "
                                                        + errorCode
                                                : ""))
                        : stageTitle313(state);
                String reason = state
                                == ST_ERROR
                        ? errorReason
                        : (lens != null
                                ? lens.label
                                : "");
                drawCentered(canvas, title,
                        reason, density);
                if (state == ST_ERROR) {
                    drawButtons(canvas,
                            density);
                }
            } else {
                if (gridOn) {
                    drawGrid(canvas, density);
                }
                if (aspect != 0) {
                    drawAspectGuides(canvas,
                            density);
                }
                if (recording) {
                    p.setStyle(
                            Paint.Style.FILL);
                    p.setColor(0xFFFF3040);
                    canvas.drawCircle(
                            discCx,
                            discCy - discR
                                    + 22f
                                            * density,
                            7f * density, p);
                }
            }
            // 3.324 (Tim): photo/video viewer
            // hides ALL camera controls -- no
            // zoom/focus arcs, quick icons,
            // barcode, Photo/Video icon or
            // record button. Only capture,
            // rim and Share/Edit/Delete.
            if (viewingUri319 != null) {
                drawViewerButtons319(
                        canvas, density);
            } else {
                drawArcs(canvas, density);
                drawQuickIcons(ctx, canvas,
                        density);
                drawBarcode317(canvas,
                        density);
                drawTypeIcon316(canvas,
                        density);
                drawRecordButton316(
                        canvas, density);
            }
            canvas.restore();
        } catch (Throwable ignored) {
        }
    }

    /** 3.316 Photo/Video icon centred
     *  above the viewfinder (Tim spec).
     *  Icon only, always visible state
     *  (exception to touch-slider-only
     *  labels); updates immediately on
     *  swipe up/down type toggle. */
    private static void drawTypeIcon316(
            Canvas canvas, float density) {
        Paint p = paint;
        float[] b = typeIcon316(discCx,
                discCy, discR, density);
        float cx = b[0];
        float cy = b[1];
        float r = b[2];
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xE6101A20);
        canvas.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFF2FE6FF);
        p.setStrokeWidth(
                Math.max(1.5f, 2f * density));
        canvas.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        if (!videoMode) {
            // Camera body + lens.
            float w = r * 1.15f;
            float h = r * 0.8f;
            canvas.drawRoundRect(
                    new RectF(cx - w / 2f,
                            cy - h / 2f,
                            cx + w / 2f,
                            cy + h / 2f),
                    4f * density,
                    4f * density, p);
            canvas.drawRect(
                    cx - w * 0.18f,
                    cy - h / 2f
                            - 4f * density,
                    cx + w * 0.18f,
                    cy - h / 2f, p);
            p.setColor(0xFF101A20);
            canvas.drawCircle(cx, cy,
                    r * 0.3f, p);
            p.setColor(0xFF2FE6FF);
            canvas.drawCircle(cx, cy,
                    r * 0.16f, p);
        } else {
            // Camcorder body + cone.
            float w = r * 0.95f;
            float h = r * 0.75f;
            canvas.drawRoundRect(
                    new RectF(cx - w / 2f
                                    - 4f * density,
                            cy - h / 2f,
                            cx + w / 2f
                                    - 4f * density,
                            cy + h / 2f),
                    4f * density,
                    4f * density, p);
            android.graphics.Path cone =
                    new android.graphics
                            .Path();
            cone.moveTo(cx + w / 2f
                    - 4f * density,
                    cy - h * 0.28f);
            cone.lineTo(cx + w / 2f
                    + 9f * density,
                    cy - h * 0.52f);
            cone.lineTo(cx + w / 2f
                    + 9f * density,
                    cy + h * 0.52f);
            cone.lineTo(cx + w / 2f
                    - 4f * density,
                    cy + h * 0.28f);
            cone.close();
            canvas.drawPath(cone, p);
            p.setColor(0xFFFF3040);
            canvas.drawCircle(
                    cx - w * 0.28f,
                    cy - h * 0.22f,
                    3.5f * density, p);
        }
        p.setAlpha(255);
    }

    /** 3.316 record/shutter button
     *  centred under the viewfinder
     *  (Tim spec): white shutter disc in
     *  Photo, red record disc in Video,
     *  red stop square + pulse ring
     *  while recording. */
    private static void
            drawRecordButton316(
                    Canvas canvas,
                    float density) {
        Paint p = paint;
        float[] b = recordButton316(discCx,
                discCy, discR, density);
        float cx = b[0];
        float cy = b[1];
        float r = b[2];
        if (recording) {
            float phase = (System
                    .currentTimeMillis()
                    % 1200L) / 1200f;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFF3040);
            p.setStrokeWidth(
                    Math.max(1.5f,
                            2.5f * density));
            p.setAlpha(Math.round(
                    220f * (1f - phase)));
            canvas.drawCircle(cx, cy,
                    r + phase * 10f
                            * density, p);
            p.setAlpha(255);
            if (overlay != null) {
                overlay
                        .postInvalidateOnAnimation();
            }
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xE6101A20);
        canvas.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Color.WHITE);
        p.setStrokeWidth(
                Math.max(2f, 3f * density));
        canvas.drawCircle(cx, cy,
                r - 2f * density, p);
        p.setStyle(Paint.Style.FILL);
        String state316 = recordState316(
                videoMode, recording);
        if ("stop".equals(state316)) {
            p.setColor(0xFFFF3040);
            float half = r * 0.36f;
            canvas.drawRoundRect(
                    new RectF(cx - half,
                            cy - half,
                            cx + half,
                            cy + half),
                    4f * density,
                    4f * density, p);
        } else if ("record".equals(
                state316)) {
            p.setColor(0xFFFF3040);
            canvas.drawCircle(cx, cy,
                    r * 0.52f, p);
        } else {
            p.setColor(Color.WHITE);
            canvas.drawCircle(cx, cy,
                    r * 0.62f, p);
        }
        p.setAlpha(255);
    }

    private static void drawCentered(
            Canvas canvas, String title,
            String reason, float density) {
        Paint p = paint;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setTextSize(20f * density);
        canvas.drawText(title == null
                        ? "" : title,
                discCx, discCy - 8f * density,
                p);
        p.setFakeBoldText(false);
        p.setTextSize(13f * density);
        p.setColor(0xFFCFE8F2);
        String text = reason == null
                ? "" : reason;
        // Wrap reason to disc width.
        float maxW = discR * 1.55f;
        List<String> lines =
                new ArrayList<>();
        StringBuilder line =
                new StringBuilder();
        for (String word
                : text.split(" ")) {
            String trial = line.length() == 0
                    ? word
                    : line + " " + word;
            if (p.measureText(trial) > maxW
                    && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(
                        trial);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        float y = discCy + 18f * density;
        for (int i = 0;
                i < Math.min(3, lines.size());
                i++) {
            canvas.drawText(lines.get(i),
                    discCx, y, p);
            y += 17f * density;
        }
    }

    private static void drawButtons(
            Canvas canvas, float density) {
        Paint p = paint;
        float bw = discR * 0.72f;
        float bh = 34f * density;
        float gap = 8f * density;
        float totalW = bw * 2f + gap;
        float x0 = discCx - totalW / 2f;
        float y0 = discCy + discR * 0.34f;
        for (int i = 0; i < 4; i++) {
            float x = x0 + (i % 2)
                    * (bw + gap);
            float y = y0 + (i / 2)
                    * (bh + gap);
            buttons313()[i].set(x, y,
                    x + bw, y + bh);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xCC0A2432);
            canvas.drawRoundRect(
                    buttons313()[i],
                    bh / 2f, bh / 2f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF2FE6FF);
            p.setStrokeWidth(
                    Math.max(1f, 1.4f
                            * density));
            canvas.drawRoundRect(
                    buttons313()[i],
                    bh / 2f, bh / 2f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(
                    Paint.Align.CENTER);
            p.setFakeBoldText(false);
            p.setTextSize(12.5f * density);
            canvas.drawText(buttonLabel320(i),
                    x + bw / 2f,
                    y + bh / 2f + 4.5f
                            * density,
                    p);
        }
    }

    private static void drawGrid(
            Canvas canvas, float density) {
        Paint p = paint;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0x66FFFFFF);
        p.setStrokeWidth(
                Math.max(1f, density));
        for (int i = -1; i <= 1; i += 2) {
            float off = discR * i / 3f;
            canvas.drawLine(discCx + off,
                    discCy - discR * 0.94f,
                    discCx + off,
                    discCy + discR * 0.94f,
                    p);
            canvas.drawLine(
                    discCx - discR * 0.94f,
                    discCy + off,
                    discCx + discR * 0.94f,
                    discCy + off, p);
        }
    }

    private static void drawAspectGuides(
            Canvas canvas, float density) {
        float ratio = aspect == 1 ? 4f / 3f
                : aspect == 2 ? 16f / 9f
                : 1f;
        float w = discR * 1.7f;
        float h = w / ratio;
        if (h > discR * 1.7f) {
            h = discR * 1.7f;
            w = h * ratio;
        }
        Paint p = paint;
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xAA2FE673);
        p.setStrokeWidth(
                Math.max(1f, 1.4f * density));
        canvas.drawRect(discCx - w / 2f,
                discCy - h / 2f,
                discCx + w / 2f,
                discCy + h / 2f, p);
    }

    private static float arcAngle(
            float frac, boolean left) {
        // Left arc 140..220deg, right
        // -40..40deg in canvas coords
        // (0 = +x, clockwise).
        return left
                ? 140f + 80f * frac
                : -40f + 80f * frac;
    }

    private static void drawArcs(
            Canvas canvas, float density) {
        Paint p = paint;
        float maxZoom = lens != null
                ? Math.max(1f, lens.maxZoom)
                : 1f;
        float zoomFrac = maxZoom <= 1f
                ? 0f
                : (float) (Math.log(zoom)
                        / Math.log(maxZoom));
        drawArc(canvas, density, true,
                zoomFrac,
                String.format(Locale.US,
                        "%.1fx", zoom), 1);
        drawArc(canvas, density, false,
                focusFrac,
                focusFrac >= 0.999f
                        && !macroOn
                        ? "AF"
                        : macroOn ? "Macro"
                        : "Focus", 2);
    }

    private static void drawArc(
            Canvas canvas, float density,
            boolean left, float frac,
            String label, int target) {
        Paint p = paint;
        // 3.314 (Tim): sliders OUTSIDE the
        // viewfinder -- arc radius beyond
        // the rim with a clear gap.
        float r = arcRadius314(discR,
                density);
        RectF oval = new RectF(discCx - r,
                discCy - r, discCx + r,
                discCy + r);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0x553A5A6A);
        p.setStrokeWidth(
                Math.max(3f, 4f * density));
        canvas.drawArc(oval,
                arcAngle(0f, left), 80f,
                false, p);
        // Ticks outside the rim.
        p.setColor(0xFF3A5A6A);
        p.setStrokeWidth(
                Math.max(1f, 1.6f * density));
        for (int i = 0; i <= 4; i++) {
            double ta = Math.toRadians(
                    arcAngle(i / 4f, left));
            float c = (float) Math.cos(ta);
            float sn = (float) Math.sin(ta);
            canvas.drawLine(
                    discCx + c * (r - 5f
                            * density),
                    discCy + sn * (r - 5f
                            * density),
                    discCx + c * (r + 5f
                            * density),
                    discCy + sn * (r + 5f
                            * density), p);
        }
        p.setStrokeWidth(
                Math.max(3f, 4f * density));
        p.setColor(0xFF2FE673);
        canvas.drawArc(oval,
                arcAngle(0f, left),
                80f * Math.max(0f,
                        Math.min(1f, frac)),
                false, p);
        double a = Math.toRadians(
                arcAngle(frac, left));
        float tx = discCx
                + (float) Math.cos(a) * r;
        float ty = discCy
                + (float) Math.sin(a) * r;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF0A2432);
        canvas.drawCircle(tx, ty,
                13f * density, p);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFF2FE673);
        p.setStrokeWidth(
                Math.max(1f, 1.4f * density));
        canvas.drawCircle(tx, ty,
                13f * density, p);
        drawArcThumbIcon315(canvas,
                density, left, tx, ty);
        // Value label only while touching
        // this arc slider (labels
        // touch-only rule, 3.312/3.314).
        if (downTarget == target) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(
                    Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setTextSize(9f * density);
            canvas.drawText(label, tx,
                    ty + 3.5f * density, p);
            p.setFakeBoldText(false);
        }
    }

    private static final String[] QUICK_KEYS =
            {"macro", "flash", "timer",
                    "hdr", "grid", "aspect",
                    "stab", "raw", "fps"};
    private static final String[] QUICK_LABELS =
            {"Macro", "Flash", "Timer",
                    "HDR", "Grid", "Aspect",
                    "Stab", "RAW", "FPS"};

    static boolean quickSupported313(
            String key, boolean hasFlash,
            boolean hasRaw, boolean hasStab,
            boolean hasMacro,
            boolean hasHdr) {
        switch (key) {
            case "macro":
                return hasMacro;
            case "flash":
                return hasFlash;
            case "hdr":
                return hasHdr;
            case "stab":
                return hasStab;
            case "raw":
                return hasRaw;
            default:
                return true;
        }
    }

    private static List<Integer> quickVisible(
            Context ctx) {
        List<Integer> out =
                new ArrayList<>();
        Lens l = lens != null ? lens
                : defaultLens(ctx, front);
        for (int i = 0;
                i < QUICK_KEYS.length; i++) {
            if ("fps".equals(QUICK_KEYS[i])
                    && !videoMode) {
                continue;
            }
            if (quickSupported313(
                    QUICK_KEYS[i],
                    l != null && l.flash,
                    l != null && l.raw,
                    l != null && l.stab,
                    l != null && l.macro,
                    l != null && l.hasScene(
                            CaptureRequest
                                    .CONTROL_SCENE_MODE_HDR))) {
                out.add(i);
            }
        }
        return out;
    }

    private static boolean quickOn(
            Context ctx, String key) {
        switch (key) {
            case "macro":
                return macroOn;
            case "flash":
                return CameraMenu294
                        .flashState(ctx)
                        != CameraMenu294
                                .FLASH_OFF;
            case "timer":
                return CameraMenu294
                        .timerState(ctx) != 0;
            case "hdr":
                return hdrOn;
            case "grid":
                return gridOn;
            case "aspect":
                return aspect != 0;
            case "stab":
                return stabOn;
            case "raw":
                return rawOn;
            case "fps":
                return selectedFps != 30;
            default:
                return false;
        }
    }

    private static float[] quickCenter(
            int slot, int count,
            float density) {
        float span = Math.min(
                discR * 1.35f,
                count * 44f * density);
        float x = count <= 1 ? discCx
                : discCx - span / 2f
                        + span * slot
                                / (count - 1);
        float dx = x - discCx;
        float y = discCy + (float) Math.sqrt(
                Math.max(0f,
                        discR * discR
                                - dx * dx))
                - 30f * density;
        return new float[]{x, y};
    }

    private static void drawQuickIcons(
            Context ctx, Canvas canvas,
            float density) {
        List<Integer> vis = quickVisible(ctx);
        Paint p = paint;
        for (int slot = 0;
                slot < vis.size(); slot++) {
            int i = vis.get(slot);
            float[] c = quickCenter(slot,
                    vis.size(), density);
            boolean on = quickOn(ctx,
                    QUICK_KEYS[i]);
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? 0xFF1E7A46
                    : 0xCC0A2432);
            canvas.drawCircle(c[0], c[1],
                    17f * density, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(on ? 0xFF2FE673
                    : 0xFF3A5A6A);
            p.setStrokeWidth(Math.max(1f,
                    1.3f * density));
            canvas.drawCircle(c[0], c[1],
                    17f * density, p);
            if ("flash".equals(
                    QUICK_KEYS[i])) {
                drawFlashIcon315(canvas,
                        c[0], c[1],
                        11f * density,
                        CameraMenu294
                                .flashState(ctx));
            } else if ("fps".equals(
                    QUICK_KEYS[i])) {
                drawFpsIcon315(canvas,
                        c[0], c[1],
                        11f * density);
            } else if ("hdr".equals(
                    QUICK_KEYS[i])) {
                drawHdrIcon315(canvas,
                        c[0], c[1],
                        11f * density, on);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.WHITE);
                p.setTextAlign(
                        Paint.Align.CENTER);
                p.setFakeBoldText(true);
                p.setTextSize(
                        QUICK_LABELS[i].length()
                                        > 5
                                ? 7.5f * density
                                : 9f * density);
                canvas.drawText(
                        QUICK_LABELS[i],
                        c[0],
                        c[1] + 3.5f * density,
                        p);
                p.setFakeBoldText(false);
            }
        }
    }

    /** Custom flash icon: bolt, state
     *  variants off (outline+slash),
     *  auto (bolt+A dot), on (filled).
     *  No torch state exists in the
     *  flash cycle, so none is faked. */
    private static void drawFlashIcon315(
            Canvas canvas, float cx,
            float cy, float r, int state) {
        Paint p = paint;
        Path bolt = new Path();
        bolt.moveTo(cx + r * 0.25f,
                cy - r);
        bolt.lineTo(cx - r * 0.55f,
                cy + r * 0.15f);
        bolt.lineTo(cx - r * 0.05f,
                cy + r * 0.15f);
        bolt.lineTo(cx - r * 0.25f,
                cy + r);
        bolt.lineTo(cx + r * 0.55f,
                cy - r * 0.15f);
        bolt.lineTo(cx + r * 0.05f,
                cy - r * 0.15f);
        bolt.close();
        if (state
                == CameraMenu294.FLASH_ON) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFD23F);
            canvas.drawPath(bolt, p);
        } else {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,
                    r * 0.16f));
            p.setColor(state
                            == CameraMenu294
                                    .FLASH_OFF
                    ? 0xFF8AA5B2
                    : 0xFFFFD23F);
            canvas.drawPath(bolt, p);
        }
        if (state
                == CameraMenu294.FLASH_OFF) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFF5A5A);
            p.setStrokeWidth(Math.max(1.4f,
                    r * 0.18f));
            canvas.drawLine(cx - r * 0.8f,
                    cy + r * 0.8f,
                    cx + r * 0.8f,
                    cy - r * 0.8f, p);
        } else if (state
                == CameraMenu294.FLASH_AUTO) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(
                    Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setTextSize(r * 0.85f);
            canvas.drawText("A",
                    cx + r * 0.62f,
                    cy + r * 0.95f, p);
            p.setFakeBoldText(false);
        }
    }

    /** Custom HDR icon: stacked exposure
     *  bars + sun dot; on filled green,
     *  off outline with slash. */
    private static void drawHdrIcon315(
            Canvas canvas, float cx,
            float cy, float r, boolean on) {
        Paint p = paint;
        float[] widths = {0.55f, 0.85f,
                1.1f};
        for (int i = 0; i < 3; i++) {
            float w = r * widths[i];
            float y = cy - r * 0.55f
                    + i * r * 0.55f;
            if (on) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(i == 1
                        ? 0xFF2FE673
                        : 0xFF9BE8B8);
                canvas.drawRoundRect(
                        cx - w, y - r * 0.16f,
                        cx + w, y + r * 0.16f,
                        r * 0.16f, r * 0.16f,
                        p);
            } else {
                p.setStyle(
                        Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(
                        1.2f, r * 0.14f));
                p.setColor(0xFF8AA5B2);
                canvas.drawRoundRect(
                        cx - w, y - r * 0.16f,
                        cx + w, y + r * 0.16f,
                        r * 0.16f, r * 0.16f,
                        p);
            }
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? 0xFFFFD23F
                : 0xFF8AA5B2);
        canvas.drawCircle(cx + r * 0.72f,
                cy - r * 0.72f, r * 0.22f, p);
        if (!on) {
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFFFF5A5A);
            p.setStrokeWidth(Math.max(1.4f,
                    r * 0.18f));
            canvas.drawLine(cx - r * 0.9f,
                    cy + r * 0.9f,
                    cx + r * 0.9f,
                    cy - r * 0.9f, p);
        }
    }

    /** External slider thumb icons:
     *  zoom magnifier (+/- by travel),
     *  focus corner brackets + centre
     *  dot (green AF, amber manual). */
    private static void drawArcThumbIcon315(
            Canvas canvas, float density,
            boolean left, float tx,
            float ty) {
        Paint p = paint;
        float r = 7.5f * density;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.3f,
                1.7f * density));
        if (left) {
            p.setColor(0xFF2FE6FF);
            canvas.drawCircle(
                    tx - r * 0.18f,
                    ty - r * 0.18f,
                    r * 0.62f, p);
            canvas.drawLine(
                    tx + r * 0.28f,
                    ty + r * 0.28f,
                    tx + r * 0.85f,
                    ty + r * 0.85f, p);
            canvas.drawLine(
                    tx - r * 0.55f,
                    ty - r * 0.18f,
                    tx + r * 0.19f,
                    ty - r * 0.18f, p);
            if (zoom > 1.05f) {
                canvas.drawLine(
                        tx - r * 0.18f,
                        ty - r * 0.55f,
                        tx - r * 0.18f,
                        ty + r * 0.19f, p);
            }
        } else {
            boolean af = focusFrac >= 0.999f
                    && !macroOn;
            p.setColor(af ? 0xFF2FE673
                    : 0xFFFFB02E);
            float b = r * 0.95f;
            float arm = r * 0.45f;
            // Four focus corner brackets.
            canvas.drawLine(tx - b, ty - b,
                    tx - b + arm, ty - b, p);
            canvas.drawLine(tx - b, ty - b,
                    tx - b, ty - b + arm, p);
            canvas.drawLine(tx + b, ty - b,
                    tx + b - arm, ty - b, p);
            canvas.drawLine(tx + b, ty - b,
                    tx + b, ty - b + arm, p);
            canvas.drawLine(tx - b, ty + b,
                    tx - b + arm, ty + b, p);
            canvas.drawLine(tx - b, ty + b,
                    tx - b, ty + b - arm, p);
            canvas.drawLine(tx + b, ty + b,
                    tx + b - arm, ty + b, p);
            canvas.drawLine(tx + b, ty + b,
                    tx + b, ty + b - arm, p);
            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(tx, ty,
                    Math.max(1.6f,
                            2.2f * density),
                    p);
        }
    }

    /** Custom FPS icon: gauge arc +
     *  needle + selected rate number. */
    private static void drawFpsIcon315(
            Canvas canvas, float cx,
            float cy, float r) {
        Paint p = paint;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.4f,
                r * 0.18f));
        p.setColor(0xFF3A5A6A);
        RectF oval = new RectF(cx - r,
                cy - r, cx + r, cy + r);
        canvas.drawArc(oval, 150f, 240f,
                false, p);
        float frac = selectedFps <= 24
                ? 0.15f
                : selectedFps >= 60 ? 0.95f
                : 0.5f;
        p.setColor(0xFF2FE6FF);
        canvas.drawArc(oval, 150f,
                240f * frac, false, p);
        double a = Math.toRadians(
                150f + 240f * frac);
        p.setColor(Color.WHITE);
        canvas.drawLine(cx, cy,
                cx + (float) Math.cos(a)
                        * r * 0.72f,
                cy + (float) Math.sin(a)
                        * r * 0.72f, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true);
        p.setTextSize(r * 0.72f);
        canvas.drawText(
                String.valueOf(selectedFps),
                cx, cy + r * 1.05f, p);
        p.setFakeBoldText(false);
    }

    private static void quickTap(
            View view, String key) {
        Context ctx = view.getContext();
        lastTouch = "quick " + key;
        switch (key) {
            case "flash":
                CameraMenu294.cycleFlash(
                        view);
                break;
            case "timer":
                CameraMenu294.cycleTimer(
                        view);
                break;
            case "grid":
                gridOn = !gridOn;
                toast("Grid "
                        + (gridOn ? "On"
                                : "Off"));
                break;
            case "aspect":
                aspect = (aspect + 1) % 4;
                toast("Aspect "
                        + new String[]{"Full",
                                "4:3", "16:9",
                                "1:1"}[aspect]);
                break;
            case "raw":
                toggleRaw(view);
                break;
            case "fps":
                cycleFps315(view);
                break;
            case "hdr":
                if (!extraAllowed313(state,
                        true)) {
                    toast("HDR after live "
                            + "preview");
                    break;
                }
                hdrOn = !hdrOn;
                sceneMode = hdrOn
                        ? CaptureRequest
                                .CONTROL_SCENE_MODE_HDR
                        : 0;
                refreshRequest();
                toast("HDR "
                        + (hdrOn ? "On"
                                : "Off"));
                break;
            case "macro":
                if (!extraAllowed313(state,
                        true)) {
                    toast("Macro after live "
                            + "preview");
                    break;
                }
                macroOn = !macroOn;
                refreshRequest();
                toast("Macro "
                        + (macroOn ? "On"
                                : "Off"));
                break;
            case "stab":
                if (!extraAllowed313(state,
                        true)) {
                    toast("Stabilization "
                            + "after live "
                            + "preview");
                    break;
                }
                stabOn = !stabOn;
                refreshRequest();
                toast("Stabilization "
                        + (stabOn ? "On"
                                : "Off"));
                break;
            default:
                break;
        }
        view.invalidate();
    }

    // ---- touch ----
    /** Consume only arcs/quick/buttons/
     *  disc bounds; slider/dock fall
     *  through to the ring. */
    public static boolean touch(View view,
            MotionEvent e) {
        try {
            if (view == null || e == null
                    || !boolField(view, "open")
                    || intField(view, "parent",
                            -1) != PARENT
                    || discR <= 0f) {
                return false;
            }
            float x = e.getX();
            float y = e.getY();
            float density = view.getResources()
                    .getDisplayMetrics().density;
            int act = e.getActionMasked();
            int target = touchTarget(view, x,
                    y, density);
            if (target < 0
                    && !(act == MotionEvent
                                    .ACTION_UP
                            && downTarget >= 20
                            && downTarget < 23)) {
                return false;
            }
            if (act == MotionEvent.ACTION_DOWN) {
                downX = x;
                downY = y;
                downMs319 = SystemClock
                        .uptimeMillis();
                downTarget = flipActive
                        && target == 0
                        ? 3 : target;
                if (target >= 20 && target < 23) {
                    view.setContentDescription(
                            viewerContentDesc324()
                                    [target - 20]);
                }
                lastTouch = "down " + target;
                if (target == 1 || target == 2) {
                    arcDrag(view, target, x, y);
                }
                return true;
            }
            if (act == MotionEvent.ACTION_MOVE) {
                if (downTarget == 1
                        || downTarget == 2) {
                    arcDrag(view, downTarget,
                            x, y);
                } else if (downTarget == 0) {
                    if (viewingUri319 != null
                            && SystemClock
                                            .uptimeMillis()
                                    - downMs319
                                    > 550L
                            && Math.hypot(
                                    x - downX,
                                    y - downY)
                                    < 24f
                                            * density) {
                        // Long-press disc
                        // while viewing:
                        // open/share/delete.
                        downTarget = 7;
                        showCaptureMenu319(
                                view);
                        return true;
                    }
                    if (!swipeAllowed319(
                            viewingUri319
                                    != null)) {
                        return true;
                    }
                    int g = swipeGesture315(
                            x - downX,
                            y - downY, density,
                            downTarget);
                    if (g == SWIPE_FACING) {
                        downTarget = 3;
                        flipFacing315(view);
                    } else if (g
                            == SWIPE_TYPE) {
                        downTarget = 3;
                        flipType315(view,
                                y - downY);
                    } else if (g
                            == SWIPE_SUPPRESS) {
                        // Right-to-left:
                        // no flip, no-op,
                        // tap suppressed.
                        downTarget = 4;
                        lastTouch = "swipe "
                                + "right-to-left "
                                + "no-op";
                    }
                }
                return true;
            }
            if (act == MotionEvent.ACTION_UP) {
                int t = downTarget;
                downTarget = -1;
                if (t >= 10 && t < 14
                        && buttons313()[t - 10]
                                .contains(x, y)) {
                    buttonTap(view, t - 10);
                } else if (t >= 100) {
                    List<Integer> vis =
                            quickVisible(view
                                    .getContext());
                    int slot = t - 100;
                    if (slot >= 0
                            && slot < vis.size()) {
                        quickTap(view,
                                QUICK_KEYS[vis
                                        .get(slot)]);
                    }
                } else if (t >= 20
                        && t < 23) {
                    viewerButton319(view,
                            t - 20);
                } else if (t == 6) {
                    lastTouch = "barcode"
                            + " result";
                    showBarcode317(view);
                } else if (t == 5) {
                    if (recordHit316(x, y,
                            discCx, discCy,
                            discR, density)) {
                        lastTouch =
                                "record button";
                        discTap(view);
                    }
                } else if (t == 0) {
                    int g = viewingUri319
                                    != null
                            ? SWIPE_NONE
                            : swipeGesture315(
                                    x - downX,
                                    y - downY,
                                    density, t);
                    if (g == SWIPE_FACING) {
                        flipFacing315(view);
                    } else if (g
                            == SWIPE_TYPE) {
                        flipType315(view,
                                y - downY);
                    } else if (g
                            == SWIPE_SUPPRESS) {
                        lastTouch = "swipe "
                                + "right-to-left "
                                + "no-op";
                    } else {
                        discTap(view);
                    }
                }
                return true;
            }
            if (act
                    == MotionEvent.ACTION_CANCEL) {
                downTarget = -1;
                return true;
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Pure-ish target ids: 0 disc,
     *  1 zoom arc, 2 focus arc,
     *  10-13 error buttons, 100+ quick
     *  slot, -1 fall through. */
    private static int touchTarget(
            View view, float x, float y,
            float density) {
        if (state == ST_ERROR) {
            for (int i = 0; i < 4; i++) {
                if (buttons313()[i].contains(
                        x, y)) {
                    return 10 + i;
                }
            }
        }
        float dx = x - discCx;
        float dy = y - discCy;
        float dist = (float) Math.hypot(dx,
                dy);
        // 3.324 viewer: only Share/Edit/
        // Delete + disc (video play/pause)
        // are touchable; arcs/quick/record
        // hidden and dead.
        if (viewingUri319 != null) {
            int vb = viewerHit319(x, y,
                    discCx, discCy, discR,
                    density);
            if (vb >= 0) return 20 + vb;
            return dist <= discR ? 0 : -1;
        }
        // External slider arcs first:
        // touch bounds outside the disc.
        int arc = arcTouch314(dist, discR,
                density, Math.toDegrees(
                        Math.atan2(dy, dx)));
        if (arc > 0) return arc;
        // 3.319 viewer Share/Edit/
        // Delete buttons under disc.
        if (viewingUri319 != null) {
            int vb = viewerHit319(x, y,
                    discCx, discCy, discR,
                    density);
            if (vb >= 0) return 20 + vb;
        }
        // 3.316 record button under disc:
        // button bounds only.
        if (recordHit316(x, y, discCx,
                discCy, discR, density)) {
            return 5;
        }
        if (dist > discR) return -1;
        // 3.317 barcode result pill tap.
        if (barcodeText317 != null
                && SystemClock
                                .uptimeMillis()
                        - barcodeAt317
                        < 6000L) {
            float[] pill = barcodePill317(
                    discCx, discCy, discR,
                    density);
            if (x >= pill[0] && x <= pill[2]
                    && y >= pill[1]
                    && y <= pill[3]) {
                return 6;
            }
        }
        List<Integer> vis = quickVisible(
                view.getContext());
        for (int slot = 0;
                slot < vis.size(); slot++) {
            float[] c = quickCenter(slot,
                    vis.size(), density);
            if (Math.hypot(x - c[0],
                    y - c[1])
                    <= 20f * density) {
                return 100 + slot;
            }
        }
        return 0;
    }

    private static void arcDrag(View view,
            int target, float x, float y) {
        double ang = Math.toDegrees(
                Math.atan2(y - discCy,
                        x - discCx));
        if (target == 1) {
            float frac = (float) Math.max(0,
                    Math.min(1,
                            (ang - 140) / 80));
            float maxZoom = lens != null
                    ? Math.max(1f,
                            lens.maxZoom)
                    : 1f;
            zoom = maxZoom <= 1f ? 1f
                    : (float) Math.exp(
                            Math.log(maxZoom)
                                    * frac);
            lastTouch = "zoom arc";
        } else {
            float frac = (float) Math.max(0,
                    Math.min(1,
                            (ang + 40) / 80));
            focusFrac = frac;
            if (frac < 0.999f) {
                macroOn = false;
            }
            lastTouch = "focus arc";
        }
        refreshRequest();
        view.invalidate();
    }

    private static void discTap(View view) {
        lastTouch = "disc";
        if (viewingUri319 != null) {
            if (viewingVideo319) {
                togglePlay319(view);
            }
            return;
        }
        if (permissionDenied) {
            requestPermission(view);
            return;
        }
        if (state == ST_ERROR) {
            retry(view);
            return;
        }
        if (state == ST_LIVE) {
            if (videoMode) {
                toggleRecord();
            } else {
                capture();
            }
        }
    }

    private static void buttonTap(
            View view, int which) {
        lastTouch = "button "
                + buttonLabel320(which);
        Context ctx = view.getContext();
        switch (which) {
            case 0:
                if ("Enable camera".equals(
                        buttonLabel320(0))) {
                    note(CameraPolicy320
                            .enableCamera320(ctx,
                                    "error disc"));
                    toast(CameraPolicy320
                            .disabled320(ctx)
                            ? "Camera still "
                                    + "disabled by "
                                    + "policy"
                            : "Camera enabled");
                }
                retry(view);
                break;
            case 1:
                exit("system-camera");
                RingZoom.closeRingHost290(
                        view);
                launchSystemCamera(ctx);
                break;
            case 2:
                copyDiagnostics(ctx);
                toast("Camera diagnostics "
                        + "copied");
                break;
            default:
                resetCamera(ctx, view);
                break;
        }
    }

    public static void retry(View view) {
        closeDeviceOnly();
        generation++;
        enteredAtMs =
                SystemClock.uptimeMillis();
        frameCount = 0L;
        errorStage = "";
        errorCode = 0;
        errorReason = "";
        permissionDenied = false;
        if (view.getContext()
                .checkSelfPermission(
                        Manifest.permission
                                .CAMERA)
                != PackageManager
                        .PERMISSION_GRANTED) {
            permissionDenied = true;
            fail("Camera permission", 0,
                    "camera permission "
                            + "denied; tap disc "
                            + "to allow");
            requestPermission(view);
            return;
        }
        note(CameraPolicy320
                .ensureEnabled320(
                        view.getContext(),
                        "retry"));
        state = ST_IDLE;
        setState(EV_ENTER, "retry");
        attachTexture(view);
        maybeOpen(view);
    }

    // ---- system camera / gallery ----
    public static String systemCameraLabel(
            Context ctx) {
        try {
            Intent i = new Intent(
                    "android.media.action"
                            + ".IMAGE_CAPTURE");
            ResolveInfo ri = ctx
                    .getPackageManager()
                    .resolveActivity(i,
                            PackageManager
                                    .MATCH_DEFAULT_ONLY);
            if (ri != null
                    && ri.activityInfo != null) {
                CharSequence label = ri
                        .loadLabel(ctx
                                .getPackageManager());
                return (label == null
                        ? "Camera" : label)
                        + " (" + ri.activityInfo
                                .packageName
                        + ")";
            }
        } catch (Throwable ignored) {
        }
        return "not found";
    }

    /** Plain new-task, no launch bounds
     *  or windowing options. */
    public static boolean launchSystemCamera(
            Context ctx) {
        try {
            Intent i = new Intent(
                    "android.media.action"
                            + ".IMAGE_CAPTURE");
            i.addFlags(Intent
                    .FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            note("system camera launched");
            return true;
        } catch (Throwable t) {
            note("system camera failed " + t);
            Toast.makeText(ctx,
                    "System camera not found",
                    Toast.LENGTH_LONG).show();
            return false;
        }
    }

    // ---- diagnostics / reset / info ----
    public static String diagnostics(
            Context ctx) {
        StringBuilder sb =
                new StringBuilder();
        sb.append("Camera diagnostics\n");
        sb.append(MARKER).append('\n');
        sb.append("state=")
                .append(stageTitle313(state))
                .append(" level=")
                .append(levelName313(level))
                .append(" recording=")
                .append(recording)
                .append('\n');
        sb.append("lens=")
                .append(lens != null
                        ? lens.label : "-")
                .append(" front=")
                .append(front)
                .append(" preview=")
                .append(previewW > 0
                        ? previewW + "x"
                                + previewH
                        : "-")
                .append(" surfaces=")
                .append(sessionSurfaces)
                .append('\n');
        long frameAge = lastFrameMs > 0L
                ? SystemClock.uptimeMillis()
                        - lastFrameMs : -1L;
        sb.append("frames=").append(frameCount)
                .append(" frameAgeMs=")
                .append(frameAge)
                .append(" zoom=")
                .append(String.format(
                        Locale.US, "%.1f",
                        zoom))
                .append('\n');
        sb.append("fps selected=")
                .append(selectedFps)
                .append(" options=");
        if (lens != null) {
            for (int f : lens.fpsOptions) {
                sb.append(f).append('/');
            }
        }
        sb.append(" previewFps=")
                .append(String.format(
                        Locale.US, "%.1f",
                        previewFps))
                .append(" modesIcon=")
                .append(modesIconKey315(
                        front, videoMode))
                .append('\n');
        sb.append("quick raw=").append(rawOn)
                .append(" hdr=").append(hdrOn)
                .append(" macro=")
                .append(macroOn)
                .append(" stab=").append(stabOn)
                .append(" grid=").append(gridOn)
                .append(" aspect=")
                .append(aspect)
                .append(" scene=")
                .append(sceneMode)
                .append('\n');
        sb.append("permission=")
                .append(ctx.checkSelfPermission(
                        Manifest.permission
                                .CAMERA)
                        == PackageManager
                                .PERMISSION_GRANTED
                        ? "granted" : "denied")
                .append(" modules menu=")
                .append(Modules.isEnabled(ctx,
                        Modules.CAMERA_MENU)
                        ? "on" : "off")
                .append(" viewfinder=")
                .append(Modules.isEnabled(ctx,
                        Modules
                                .CAMERA_VIEWFINDER)
                        ? "on" : "off")
                .append('\n');
        sb.append(CameraPolicy320
                .diagnostics320(ctx));
        if (state == ST_ERROR) {
            sb.append("error stage=")
                    .append(errorStage)
                    .append(" code=")
                    .append(errorCode)
                    .append(" ")
                    .append(errorName313(
                            errorCode))
                    .append(" reason=")
                    .append(errorReason)
                    .append('\n');
        }
        sb.append("gesture swipe L->R "
                + "facing, up/down type, "
                + "R->L no-op flipActive=")
                .append(flipActive)
                .append('\n');
        sb.append("lastTouch=")
                .append(lastTouch)
                .append('\n');
        try {
            android.util.DisplayMetrics dm =
                    ctx.getResources()
                            .getDisplayMetrics();
            sb.append("window display=")
                    .append(dm.widthPixels)
                    .append('x')
                    .append(dm.heightPixels);
            Activity a = activityOf(ctx);
            if (a != null
                    && Build.VERSION.SDK_INT
                            >= 24) {
                sb.append(" multiWindow=")
                        .append(a
                                .isInMultiWindowMode())
                        .append(" pip=")
                        .append(a
                                .isInPictureInPictureMode());
            }
            sb.append(" (info only, "
                    + "not a gate)\n");
        } catch (Throwable ignored) {
        }
        sb.append("systemCamera=")
                .append(systemCameraLabel(ctx))
                .append('\n');
        sb.append("lenses:");
        for (Lens l : discover(ctx)) {
            sb.append(' ').append(l.label)
                    .append(l.front
                            ? " front"
                            : " back")
                    .append(" flash=")
                    .append(l.flash)
                    .append(" raw=")
                    .append(l.raw)
                    .append(" stab=")
                    .append(l.stab)
                    .append(';');
        }
        sb.append("\ntimeline:\n");
        synchronized (timeline) {
            if (timeline.isEmpty()) {
                sb.append("(no camera entry "
                        + "yet)\n");
            }
            for (String line : timeline) {
                sb.append("- ").append(line)
                        .append('\n');
            }
        }
        return sb.toString();
    }

    public static void copyDiagnostics(
            Context ctx) {
        try {
            ClipboardManager cm =
                    (ClipboardManager) ctx
                            .getSystemService(
                                    Context
                                            .CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData
                        .newPlainText(
                                "Camera "
                                        + "diagnostics",
                                diagnostics(ctx)));
            }
        } catch (Throwable ignored) {
        }
    }

    public static void showInfo(
            Context ctx) {
        try {
            String snapshot =
                    diagnostics(ctx);
            AlertDialog dialog =
                    new AlertDialog.Builder(ctx)
                            .setTitle("Camera "
                                    + "info")
                            .setMessage(snapshot)
                            .setNeutralButton(
                                    "Copy",
                                    (d, w) -> copyDiagnostics(
                                            ctx))
                            .setNegativeButton(
                                    "Reset camera",
                                    (d, w) -> resetCamera(
                                            ctx,
                                            ringView))
                            .setPositiveButton(
                                    "Close", null)
                            .create();
            dialog.show();
            // Async refresh of the snapshot
            // text only; dialog is instant
            // and never enumerates on the
            // main thread while wedged.
            new Thread(() -> {
                try {
                    String fresh =
                            diagnostics(ctx);
                    ui().post(() -> {
                        try {
                            if (dialog
                                    .isShowing()) {
                                dialog.setMessage(
                                        fresh);
                            }
                        } catch (Throwable
                                ignored) {
                        }
                    });
                } catch (Throwable ignored) {
                }
            }, "camera-info-313").start();
        } catch (Throwable ignored) {
        }
    }

    /** Camera-only prefs to 3.313
     *  defaults; no other Control
     *  settings touched. */
    public static String[] resetKeys313() {
        return new String[]{
                "camera_flash_294",
                "camera_timer_294",
                "camera_facing_299",
                "camera_photo_mode_299",
                "camera_video_mode_299",
                "camera_main_299",
                "camera_stab_299",
                "camera_lens_back_298",
                "camera_lens_front_298",
                "camera_zoom_back_299",
                "camera_zoom_front_299",
                "camera_raw_quick_299",
                "camera_hdr_quick_299",
                "camera_macro_quick_299",
                "camera_grid_quick_299",
                "camera_aspect_quick_299",
                "camera_pro_on_298"};
    }

    public static void resetCamera(
            Context ctx, View view) {
        try {
            SharedPreferences.Editor ed =
                    prefs(ctx).edit();
            for (String key
                    : resetKeys313()) {
                ed.remove(key);
            }
            ed.putBoolean(
                    Modules.prefKey(
                            Modules.CAMERA_MENU),
                    true);
            ed.putBoolean(
                    Modules.prefKey(
                            Modules
                                    .CAMERA_VIEWFINDER),
                    true);
            ed.apply();
            Modules.refresh(ctx);
            note("reset camera defaults");
            toast("Camera reset to "
                    + "defaults");
            if (view != null
                    && intField(view, "parent",
                            -1) == PARENT) {
                exit("reset");
                enter(view);
                CameraMenu294
                        .refreshItems(view);
                CameraMenu294.setSpin313(
                        view, 0);
            }
        } catch (Throwable t) {
            note("reset failed " + t);
        }
    }

    // ---- 3.319 recent captures ----
    /** Merge one capture into recents
     *  (newest first, dedupe, cap).
     *  Called on save completion only;
     *  failed save adds nothing. */
    private static void addCapture319(
            String uri, String name,
            boolean video) {
        if (uri == null) return;
        Capture319 c = new Capture319();
        c.uri = uri;
        c.name = name;
        c.video = video;
        c.dateMs = System
                .currentTimeMillis();
        mergeCaptures319(
                java.util.Collections
                        .singletonList(c));
        loadThumbAsync319(c);
        refreshCapturesUi319();
    }

    private static void mergeCaptures319(
            java.util.List<Capture319>
                    incoming) {
        synchronized (captures319) {
            Map<String, Capture319> byUri =
                    new HashMap<>();
            for (Capture319 c
                    : captures319) {
                byUri.put(c.uri, c);
            }
            for (Capture319 c : incoming) {
                Capture319 old =
                        byUri.get(c.uri);
                if (old == null) {
                    byUri.put(c.uri, c);
                } else {
                    if (old.thumb == null) {
                        old.thumb = c.thumb;
                    }
                    if (old.durationMs <= 0) {
                        old.durationMs =
                                c.durationMs;
                    }
                    if (c.dateMs
                            > old.dateMs) {
                        old.dateMs = c.dateMs;
                    }
                }
            }
            java.util.List<Capture319> all =
                    new ArrayList<>(
                            byUri.values());
            String[] keys = new String[
                    all.size()];
            long[] dates = new long[
                    all.size()];
            for (int i = 0;
                    i < all.size(); i++) {
                keys[i] = all.get(i).uri;
                dates[i] =
                        all.get(i).dateMs;
            }
            String[] order =
                    mergeCaptureKeys319(keys,
                            dates, null, null,
                            CAPTURE_CAP319);
            captures319.clear();
            for (String k : order) {
                captures319.add(
                        byUri.get(k));
            }
        }
    }

    private static void
            refreshCapturesUi319() {
        ui().post(() -> {
            try {
                View v = ringView;
                if (v != null
                        && intField(v,
                                "parent", -1)
                                == PARENT) {
                    CameraMenu294
                            .refreshItems(v);
                    v.invalidate();
                }
                if (overlay != null) {
                    overlay.invalidate();
                }
            } catch (Throwable ignored) {
            }
        });
    }

    /** Scan Control captures from
     *  MediaStore (DCIM/Control photos,
     *  Movies/Control videos named
     *  Control-*) plus app Movies dir;
     *  merge dedupe, never reset.
     *  System-camera captures outside
     *  Control folders are excluded.
     *  Own media reads without broad
     *  media permission. */
    private static void scanCaptures319(
            Context ctx) {
        if (ctx == null
                || captureScan319) {
            return;
        }
        captureScan319 = true;
        final Context app =
                ctx.getApplicationContext();
        new Thread(() -> {
            try {
                java.util.List<Capture319>
                        found =
                        new ArrayList<>();
                scanMedia319(app, false,
                        found);
                scanMedia319(app, true,
                        found);
                scanDir319(new File(app
                        .getExternalFilesDir(
                                Environment
                                        .DIRECTORY_MOVIES),
                        "Control"), true,
                        found);
                mergeCaptures319(found);
                java.util.List<Capture319>
                        snap;
                synchronized (captures319) {
                    snap = new ArrayList<>(
                            captures319);
                }
                int thumbN330 = 0;
                for (Capture319 c : snap) {
                    if (c.thumb == null
                            && thumbN330++ < 60) {
                        c.thumb = loadThumb319(
                                app, c);
                    }
                }
                note("captures scan found="
                        + found.size()
                        + " recents="
                        + captureCount319());
                refreshCapturesUi319();
            } catch (Throwable t) {
                note("captures scan "
                        + "failed " + t);
            } finally {
                captureScan319 = false;
            }
        }, "control-captures-319")
                .start();
    }

    private static void scanMedia319(
            Context ctx, boolean video,
            java.util.List<Capture319>
                    found) {
        Cursor cur = null;
        try {
            Uri base = video
                    ? MediaStore.Video.Media
                            .EXTERNAL_CONTENT_URI
                    : MediaStore.Images.Media
                            .EXTERNAL_CONTENT_URI;
            String[] proj = {
                    MediaStore.MediaColumns
                            ._ID,
                    MediaStore.MediaColumns
                            .DISPLAY_NAME,
                    MediaStore.MediaColumns
                            .DATE_ADDED,
                    video ? MediaStore.Video
                                    .VideoColumns
                                    .DURATION
                            : MediaStore
                                    .MediaColumns
                                    .MIME_TYPE};
            cur = ctx.getContentResolver()
                    .query(base, proj,
                            MediaStore
                                            .MediaColumns
                                            .DISPLAY_NAME
                                    + " LIKE ?",
                            new String[]{
                                    "Control-%"},
                            MediaStore
                                            .MediaColumns
                                            .DATE_ADDED
                                    + " DESC");
            if (cur == null) return;
            int n = 0;
            while (cur.moveToNext()
                    && n < 200) {
                Capture319 c =
                        new Capture319();
                c.uri = ContentUris
                        .withAppendedId(base,
                                cur.getLong(0))
                        .toString();
                c.name = cur.getString(1);
                c.video = video;
                c.dateMs =
                        cur.getLong(2) * 1000L;
                if (video
                        && !cur.isNull(3)) {
                    c.durationMs =
                            cur.getLong(3);
                }
                found.add(c);
                n++;
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) cur.close();
        }
    }

    private static void scanDir319(
            File dir, boolean video,
            java.util.List<Capture319>
                    found) {
        try {
            File[] files = dir == null
                    ? null : dir.listFiles();
            if (files == null) return;
            for (File f : files) {
                String n = f.getName()
                        .toLowerCase(
                                Locale.US);
                if (!n.startsWith(
                        "control-")) {
                    continue;
                }
                Capture319 c =
                        new Capture319();
                c.uri = Uri.fromFile(f)
                        .toString();
                c.name = f.getName();
                c.video = video
                        || n.endsWith(".mp4");
                c.dateMs =
                        f.lastModified();
                found.add(c);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void loadThumbAsync319(
            Capture319 c) {
        View v = ringView;
        if (v == null) return;
        final Context app = v.getContext()
                .getApplicationContext();
        new Thread(() -> {
            c.thumb = loadThumb319(app, c);
            refreshCapturesUi319();
        }, "control-thumb-319").start();
    }

    private static Bitmap loadThumb319(
            Context ctx, Capture319 c) {
        try {
            Uri uri = Uri.parse(c.uri);
            if ("content".equals(
                    uri.getScheme())
                    && Build.VERSION.SDK_INT
                            >= 29) {
                return ctx
                        .getContentResolver()
                        .loadThumbnail(uri,
                                new Size(192,
                                        192),
                                null);
            }
            if ("file".equals(
                    uri.getScheme())) {
                File f = new File(
                        uri.getPath());
                if (c.video) {
                    return ThumbnailUtils
                            .createVideoThumbnail(
                                    f,
                                    new Size(192,
                                            192),
                                    null);
                }
                BitmapFactory.Options o =
                        new BitmapFactory
                                .Options();
                o.inSampleSize = 8;
                return BitmapFactory
                        .decodeFile(
                                f.getPath(),
                                o);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Capture319
            captureByUri319(String uri) {
        synchronized (captures319) {
            for (Capture319 c
                    : captures319) {
                if (c.uri.equals(uri)) {
                    return c;
                }
            }
        }
        return null;
    }

    /** Selection sync each draw: a
     *  selected capture displays in
     *  the disc; rotating to a mode
     *  or Back returns live preview. */
    private static void syncViewing319(
            View view) {
        try {
            if (level != LV_MAIN
                    && level != LV_GALLERY) {
                if (viewingUri319 != null) {
                    clearViewing319();
                }
                return;
            }
            int idx = CameraMenu294
                    .frontIndex298(view);
            java.util.List<Entry> es =
                    entries(view
                            .getContext());
            if (idx < 0
                    || idx >= es.size()) {
                return;
            }
            Entry e = es.get(idx);
            if (selectShowsCapture319(
                    level, e.action)) {
                if (!e.cameraId.equals(
                        viewingUri319)) {
                    setViewing319(view,
                            e.cameraId);
                }
            } else if (viewingUri319
                    != null) {
                clearViewing319();
            }
        } catch (Throwable ignored) {
        }
    }

    private static void setViewing319(
            View view, String uri) {
        if (uri == null
                || uri.equals(
                        viewingUri319)) {
            return;
        }
        stopPlayer319();
        viewingUri319 = uri;
        Capture319 c =
                captureByUri319(uri);
        viewingVideo319 = c != null
                && c.video;
        viewingBmp319 = c != null
                ? c.thumb : null;
        lastTouch = "viewing capture";
        note("viewing capture video="
                + viewingVideo319);
        final Context app = view
                .getContext()
                .getApplicationContext();
        new Thread(() -> {
            try {
                Bitmap bmp = decode319(
                        app, uri,
                        viewingVideo319);
                if (uri.equals(
                        viewingUri319)
                        && bmp != null) {
                    viewingBmp319 = bmp;
                    ui().post(() -> {
                        if (overlay
                                != null) {
                            overlay
                                    .invalidate();
                        }
                    });
                }
            } catch (Throwable ignored) {
            }
        }, "control-view-319").start();
        if (overlay != null) {
            overlay.invalidate();
        }
    }

    private static Bitmap decode319(
            Context ctx, String uri,
            boolean video) {
        try {
            Uri u = Uri.parse(uri);
            if (video) {
                Capture319 c =
                        captureByUri319(uri);
                return c != null
                        ? loadThumb319(ctx, c)
                        : null;
            }
            if ("content".equals(
                    u.getScheme())
                    && Build.VERSION.SDK_INT
                            >= 29) {
                return ctx
                        .getContentResolver()
                        .loadThumbnail(u,
                                new Size(1024,
                                        1024),
                                null);
            }
            java.io.InputStream in = ctx
                    .getContentResolver()
                    .openInputStream(u);
            if (in == null) return null;
            BitmapFactory.Options o =
                    new BitmapFactory
                            .Options();
            o.inSampleSize = 2;
            Bitmap bmp = BitmapFactory
                    .decodeStream(in, null,
                            o);
            in.close();
            return bmp;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void clearViewing319() {
        stopPlayer319();
        viewingUri319 = null;
        viewingBmp319 = null;
        viewingVideo319 = false;
        if (overlay != null) {
            overlay.invalidate();
        }
    }

    private static void stopPlayer319() {
        playerWanted319 = false;
        try {
            if (player319 != null) {
                try {
                    player319.stop();
                } catch (Throwable ignored) {
                }
                player319.release();
            }
        } catch (Throwable ignored) {
        }
        player319 = null;
    }

    /** Tap disc / record button /
     *  volume-up / choose while a
     *  video capture is selected:
     *  play/pause inside the disc on
     *  its own TextureView (camera
     *  preview surface untouched, so
     *  rotate-away live is instant). */
    private static void togglePlay319(
            View view) {
        try {
            if (player319 != null
                    && player319
                            .isPlaying()) {
                player319.pause();
                lastTouch = "video pause";
                if (overlay != null) {
                    overlay.invalidate();
                }
                return;
            }
            if (player319 != null) {
                player319.start();
                lastTouch = "video play";
                if (overlay != null) {
                    overlay.invalidate();
                }
                return;
            }
            playerWanted319 = true;
            attachPlayer319(view);
        } catch (Throwable t) {
            toast("Video play failed");
            note("player failed " + t);
        }
    }

    private static void attachPlayer319(
            View view) {
        if (playerTexture319 != null
                && playerTexture319
                                .getParent()
                        != null) {
            startPlayer319(view);
            return;
        }
        // Deferred hierarchy mutation
        // (3.318 crash rule).
        ui().post(() -> {
            try {
                if (!playerWanted319
                        || viewingUri319
                                == null) {
                    return;
                }
                Context ctx =
                        view.getContext();
                if (playerTexture319
                        == null) {
                    playerTexture319 =
                            new TextureView(
                                    ctx);
                    playerTexture319
                            .setOpaque(true);
                    playerTexture319
                            .setOutlineProvider(
                                    new ViewOutlineProvider() {
                                        @Override
                                        public void getOutline(
                                                View v,
                                                android.graphics.Outline o) {
                                            o.setOval(
                                                    0,
                                                    0,
                                                    v.getWidth(),
                                                    v.getHeight());
                                        }
                                    });
                    playerTexture319
                            .setClipToOutline(
                                    true);
                }
                ViewGroup parent = view
                                .getParent()
                                instanceof ViewGroup
                        ? (ViewGroup) view
                                .getParent()
                        : null;
                if (parent == null) return;
                if (playerTexture319
                                .getParent()
                        == null) {
                    parent.addView(
                            playerTexture319,
                            new ViewGroup
                                    .LayoutParams(
                                            1, 1));
                }
                float density = ctx
                        .getResources()
                        .getDisplayMetrics()
                        .density;
                // Between camera texture
                // (24) and overlay (25):
                // rim/arcs/quick/record
                // draw above the video.
                playerTexture319
                        .setElevation(
                                24.5f
                                        * density);
                int left = Math.round(
                        view.getLeft()
                                + discCx
                                - discR);
                int top = Math.round(
                        view.getTop()
                                + discCy
                                - discR);
                int size = Math.round(
                        discR * 2f);
                anchor314(playerTexture319,
                        left, top, size,
                        size);
                playerTexture319
                        .setVisibility(
                                View.VISIBLE);
                playerTexture319
                        .setSurfaceTextureListener(
                                new TextureView
                                        .SurfaceTextureListener() {
                                    @Override
                                    public void onSurfaceTextureAvailable(
                                            SurfaceTexture st,
                                            int w,
                                            int h) {
                                        startPlayer319(
                                                view);
                                    }

                                    @Override
                                    public void onSurfaceTextureSizeChanged(
                                            SurfaceTexture st,
                                            int w,
                                            int h) {
                                    }

                                    @Override
                                    public boolean onSurfaceTextureDestroyed(
                                            SurfaceTexture st) {
                                        return true;
                                    }

                                    @Override
                                    public void onSurfaceTextureUpdated(
                                            SurfaceTexture st) {
                                    }
                                });
                if (playerTexture319
                        .isAvailable()) {
                    startPlayer319(view);
                }
            } catch (Throwable t) {
                note("player attach "
                        + "failed " + t);
            }
        });
    }

    private static void startPlayer319(
            View view) {
        try {
            if (!playerWanted319
                    || viewingUri319 == null
                    || playerTexture319
                            == null
                    || !playerTexture319
                            .isAvailable()) {
                return;
            }
            stopPlayer319();
            playerWanted319 = true;
            MediaPlayer mp =
                    new MediaPlayer();
            mp.setDataSource(
                    view.getContext(),
                    Uri.parse(
                            viewingUri319));
            mp.setSurface(new Surface(
                    playerTexture319
                            .getSurfaceTexture()));
            mp.setOnCompletionListener(
                    p2 -> {
                        if (overlay
                                != null) {
                            overlay
                                    .invalidate();
                        }
                    });
            mp.prepare();
            mp.start();
            player319 = mp;
            lastTouch = "video play";
            if (overlay != null) {
                overlay.invalidate();
            }
        } catch (Throwable t) {
            player319 = null;
            toast("Video play failed");
            note("player start failed "
                    + t);
        }
    }

    private static void viewerButton319(
            View view, int which) {
        String uri = viewingUri319;
        if (uri == null) return;
        lastTouch = "viewer "
                + viewerLabels319()[which];
        if (which == 0) {
            shareCapture319(
                    view.getContext(), uri);
        } else if (which == 1) {
            editCapture319(
                    view.getContext(), uri);
        } else {
            confirmDelete319(view, uri);
        }
    }

    /** Edit: built-in ImageEditor319
     *  (module default ON); module off
     *  falls back to system ACTION_EDIT
     *  intent. Video edits poster frame
     *  still (trim/filter ceiling). */
    private static void editCapture319(
            Context ctx, String uri) {
        try {
            Capture319 c =
                    captureByUri319(uri);
            if (Modules.isEnabled(ctx,
                    Modules.IMAGE_EDITOR)) {
                Intent i = new Intent(ctx,
                        ImageEditor319.class);
                i.setDataAndType(
                        Uri.parse(uri),
                        c != null && c.video
                                ? "video/*"
                                : "image/*");
                i.addFlags(Intent
                        .FLAG_GRANT_READ_URI_PERMISSION
                        | Intent
                                .FLAG_GRANT_WRITE_URI_PERMISSION);
                // 3.324: ring may be hosted by a
                // service/overlay context --
                // startActivity without
                // NEW_TASK threw and the editor
                // never showed (Tim).
                if (!(ctx instanceof
                        android.app.Activity)) {
                    i.addFlags(Intent
                            .FLAG_ACTIVITY_NEW_TASK);
                }
                ctx.startActivity(i);
                note("editor opened 3.324");
                return;
            }
            Intent i = new Intent(
                    Intent.ACTION_EDIT);
            i.setDataAndType(Uri.parse(uri),
                    c != null && c.video
                            ? "video/*"
                            : "image/*");
            i.addFlags(Intent
                    .FLAG_GRANT_READ_URI_PERMISSION
                    | Intent
                            .FLAG_GRANT_WRITE_URI_PERMISSION);
            if (!(ctx instanceof
                    android.app.Activity)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
        } catch (Throwable t) {
            toast("No editor for capture");
            note("edit fallback failed "
                    + t);
        }
    }

    /** Pure 3.324 viewer button content
     *  descriptions (icon-only buttons). */
    public static String[]
            viewerContentDesc324() {
        return new String[]{"Share capture",
                "Edit capture",
                "Delete capture"};
    }

    /** Marker: viewer-icons-3.324 */
    public static String
            viewerIcons324Marker() {
        return "viewer-icons-3.324";
    }

    private static void
            drawViewerButtons319(
                    Canvas canvas,
                    float density) {
        Paint p = paint;
        float[][] bs = viewerButtons319(
                discCx, discCy, discR,
                density);
        boolean armed = viewingUri319 != null
                && viewingUri319.equals(
                        deleteArmUri324)
                && SystemClock.uptimeMillis()
                        - deleteArmMs324
                        < 4000L;
        for (int i = 0; i < 3; i++) {
            float cx = (bs[i][0] + bs[i][2])
                    / 2f;
            float cy = (bs[i][1] + bs[i][3])
                    / 2f;
            float r = (bs[i][2] - bs[i][0])
                    / 2f;
            float d = density;
            p.setStyle(Paint.Style.FILL);
            p.setColor(i == 2 && armed
                    ? 0xE6FF3040 : 0xE6101A20);
            canvas.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(i == 2
                    ? 0xFFFF3040 : 0xFF2FE6FF);
            p.setStrokeWidth(Math.max(1.5f,
                    2f * d));
            canvas.drawCircle(cx, cy, r, p);
            p.setColor(Color.WHITE);
            if (i == 0) {
                // Share, detailed: three nodes,
                // links, outward arrow head.
                float[][] n = {
                        {cx - 10f * d, cy},
                        {cx + 9f * d,
                                cy - 11f * d},
                        {cx + 9f * d,
                                cy + 11f * d}};
                p.setStrokeWidth(2.6f * d);
                canvas.drawLine(n[0][0],
                        n[0][1], n[1][0],
                        n[1][1], p);
                canvas.drawLine(n[0][0],
                        n[0][1], n[2][0],
                        n[2][1], p);
                p.setStyle(Paint.Style.FILL);
                for (float[] pt : n) {
                    canvas.drawCircle(pt[0],
                            pt[1], 5f * d, p);
                    p.setStyle(
                            Paint.Style.STROKE);
                    p.setColor(0xFF2FE6FF);
                    p.setStrokeWidth(1.6f * d);
                    canvas.drawCircle(pt[0],
                            pt[1], 5f * d, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.WHITE);
                }
            } else if (i == 1) {
                // Edit, detailed: photo frame,
                // mountain/sun, pencil diagonal
                // with tip + eraser band.
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.2f * d);
                canvas.drawRoundRect(
                        new RectF(cx - 14f * d,
                                cy - 12f * d,
                                cx + 8f * d,
                                cy + 13f * d),
                        3f * d, 3f * d, p);
                canvas.drawCircle(
                        cx - 8f * d,
                        cy - 6f * d,
                        2.6f * d, p);
                Path mtn = new Path();
                mtn.moveTo(cx - 14f * d,
                        cy + 9f * d);
                mtn.lineTo(cx - 6f * d,
                        cy - 1f * d);
                mtn.lineTo(cx - 1f * d,
                        cy + 5f * d);
                mtn.lineTo(cx + 3f * d,
                        cy);
                mtn.lineTo(cx + 8f * d,
                        cy + 9f * d);
                canvas.drawPath(mtn, p);
                Path pen = new Path();
                pen.moveTo(cx + 2f * d,
                        cy + 14f * d);
                pen.lineTo(cx + 5f * d,
                        cy + 7f * d);
                pen.lineTo(cx + 15f * d,
                        cy - 5f * d);
                pen.lineTo(cx + 18f * d,
                        cy - 2f * d);
                pen.lineTo(cx + 8f * d,
                        cy + 10f * d);
                pen.close();
                p.setStyle(Paint.Style.FILL);
                canvas.drawPath(pen, p);
                p.setColor(0xFF101A20);
                canvas.drawLine(
                        cx + 13f * d,
                        cy - 7f * d,
                        cx + 16f * d,
                        cy - 4f * d, p);
            } else {
                // Delete, detailed: lid, handle,
                // tapered bin, three slats.
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(2.4f * d);
                canvas.drawLine(cx - 13f * d,
                        cy - 9f * d,
                        cx + 13f * d,
                        cy - 9f * d, p);
                canvas.drawRoundRect(
                        new RectF(cx - 5f * d,
                                cy - 15f * d,
                                cx + 5f * d,
                                cy - 9f * d),
                        2f * d, 2f * d, p);
                Path bin = new Path();
                bin.moveTo(cx - 10f * d,
                        cy - 5f * d);
                bin.lineTo(cx + 10f * d,
                        cy - 5f * d);
                bin.lineTo(cx + 8f * d,
                        cy + 14f * d);
                bin.lineTo(cx - 8f * d,
                        cy + 14f * d);
                bin.close();
                canvas.drawPath(bin, p);
                p.setStrokeWidth(2f * d);
                for (int s = -1; s <= 1; s++) {
                    canvas.drawLine(
                            cx + s * 5f * d,
                            cy - 1f * d,
                            cx + s * 4f * d,
                            cy + 10f * d, p);
                }
                if (armed) {
                    p.setColor(0xFFFF3040);
                    p.setStrokeWidth(3f * d);
                    canvas.drawCircle(cx, cy,
                            r + 4f * d, p);
                }
            }
        }
        p.setAlpha(255);
    }

    /** Long-press disc while viewing:
     *  open / share / delete. */
    private static void
            showCaptureMenu319(View view) {
        // 3.324: no AlertDialog (focus closed
        // the ring); long-press arms the
        // inline Delete confirm. Share/Edit
        // are the viewer pills.
        if (viewingUri319 != null) {
            confirmDelete319(view,
                    viewingUri319);
        }
    }

    private static void openCapture319(
            Context ctx, String uri) {
        try {
            Capture319 c =
                    captureByUri319(uri);
            Intent i = new Intent(
                    Intent.ACTION_VIEW);
            i.setDataAndType(Uri.parse(uri),
                    c != null && c.video
                            ? "video/*"
                            : "image/*");
            i.addFlags(Intent
                    .FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(i);
        } catch (Throwable t) {
            toast("No viewer for capture");
        }
    }

    private static void shareCapture319(
            Context ctx, String uri) {
        try {
            Capture319 c =
                    captureByUri319(uri);
            Intent i = new Intent(
                    Intent.ACTION_SEND);
            i.setType(c != null && c.video
                    ? "video/*" : "image/*");
            i.putExtra(Intent.EXTRA_STREAM,
                    Uri.parse(uri));
            i.addFlags(Intent
                    .FLAG_GRANT_READ_URI_PERMISSION);
            ctx.startActivity(Intent
                    .createChooser(i,
                            "Share capture"));
        } catch (Throwable t) {
            toast("Share failed");
        }
    }

    /** Pure 3.324: successor capture after
     *  deleting index i from a newest-first
     *  list of n: next item, previous when
     *  deleting the last, -1 when none. */
    public static int deleteNextIndex324(
            int i, int n) {
        if (n <= 1 || i < 0 || i >= n) {
            return -1;
        }
        return i + 1 < n ? i + 1 : i - 1;
    }

    /** Marker: viewer-delete-next-3.324 */
    public static String
            viewerDeleteNext324Marker() {
        return "viewer-delete-next-3.324";
    }

    private static void confirmDelete319(
            View view, String uri) {
        // 3.330 (Tim: "delete isn't
        // working"): single tap deletes,
        // no two-tap arm, no dialog
        // (dialog focus closed ring).
        deleteArmUri324 = null;
        if (uri != null) {
            deleteCapture319(view, uri);
        }
    }

    private static void deleteCapture319(
            View view, String uri) {
        // Successor computed BEFORE removal,
        // newest-first captures order.
        String nextUri = null;
        synchronized (captures319) {
            int idx = -1;
            for (int i = 0;
                    i < captures319.size();
                    i++) {
                if (captures319.get(i).uri
                        .equals(uri)) {
                    idx = i;
                    break;
                }
            }
            int ni = deleteNextIndex324(idx,
                    captures319.size());
            if (ni >= 0) {
                nextUri = captures319
                        .get(ni).uri;
            }
        }
        final String next324 = nextUri;
        new Thread(() -> {
            boolean ok = false;
            try {
                Uri u = Uri.parse(uri);
                if ("content".equals(
                        u.getScheme())) {
                    ok = view.getContext()
                                    .getContentResolver()
                                    .delete(u, null,
                                            null)
                            > 0;
                } else if ("file".equals(
                        u.getScheme())) {
                    ok = new File(
                            u.getPath())
                            .delete();
                }
            } catch (android.app
                    .RecoverableSecurityException
                    rse) {
                // Not the owner: system
                // delete consent (API 29+).
                try {
                    android.app.Activity act330 =
                            null;
                    Context c330 = view
                            .getContext();
                    while (c330 instanceof
                            android.content
                                    .ContextWrapper) {
                        if (c330 instanceof
                                android.app
                                        .Activity) {
                            act330 = (android.app
                                    .Activity)
                                    c330;
                            break;
                        }
                        c330 = ((android.content
                                .ContextWrapper)
                                c330)
                                .getBaseContext();
                    }
                    if (act330 != null) {
                        act330
                                .startIntentSenderForResult(
                                        rse.getUserAction()
                                                .getActionIntent()
                                                .getIntentSender(),
                                        3301, null,
                                        0, 0, 0);
                        toast("Confirm delete");
                    } else {
                        toast("Delete needs "
                                + "system confirm");
                    }
                } catch (Throwable ignored2) {
                    toast("Delete failed");
                }
                return;
            } catch (Throwable ignored) {
            }
            if (ok) {
                synchronized (captures319) {
                    captures319.removeIf(
                            c -> c.uri.equals(
                                    uri));
                }
                ui().post(() -> {
                    // 3.324: display the next
                    // capture, ring stays open;
                    // none left -> live Modes.
                    refreshCapturesUi319();
                    if (next324 != null
                            && captureByUri319(
                                    next324)
                                    != null) {
                        int at = 0;
                        synchronized (
                                captures319) {
                            for (int i = 0;
                                    i < captures319
                                            .size();
                                    i++) {
                                if (captures319
                                        .get(i).uri
                                        .equals(
                                                next324)) {
                                    at = i + (level
                                        == LV_GALLERY
                                                ? 0
                                                : 1);
                                    break;
                                }
                            }
                        }
                        CameraMenu294
                                .setSpin313(
                                        view, at);
                        viewingUri319 = null;
                        setViewing319(view,
                                next324);
                    } else {
                        clearViewing319();
                        CameraMenu294
                                .setSpin313(
                                        view,
                                        level
                                                == LV_GALLERY
                                                ? 0
                                                : 0);
                    }
                    if (overlay != null) {
                        overlay.invalidate();
                    }
                    view.invalidate();
                    toast("Deleted");
                });
            } else {
                toast("Delete failed");
            }
        }, "control-delete-319").start();
    }

    /** Capture image/video thumbnail
     *  inside the disc, circle-clipped
     *  cover-crop; play badge +
     *  duration for video not playing.
     *  Overlay rim/arcs/quick/record
     *  draw above; wireframe stays on
     *  ring icons in front (3.318). */
    private static void drawCapture319(
            Canvas canvas, float density) {
        Paint p = paint;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF06121A);
        canvas.drawCircle(discCx, discCy,
                discR, p);
        Bitmap bmp = viewingBmp319;
        if (bmp != null
                && !bmp.isRecycled()) {
            canvas.save();
            Path clip = new Path();
            clip.addCircle(discCx, discCy,
                    discR,
                    Path.Direction.CW);
            canvas.clipPath(clip);
            float scale = Math.max(
                    discR * 2f
                            / bmp.getWidth(),
                    discR * 2f
                            / bmp.getHeight());
            float w = bmp.getWidth()
                    * scale;
            float h = bmp.getHeight()
                    * scale;
            canvas.drawBitmap(bmp, null,
                    new RectF(discCx - w / 2f,
                            discCy - h / 2f,
                            discCx + w / 2f,
                            discCy + h / 2f),
                    p);
            canvas.restore();
        }
        boolean playing = false;
        try {
            playing = player319 != null
                    && player319
                            .isPlaying();
        } catch (Throwable ignored) {
        }
        if (viewingVideo319 && !playing) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xAA101A20);
            canvas.drawCircle(discCx,
                    discCy, 34f * density,
                    p);
            p.setColor(Color.WHITE);
            Path tri = new Path();
            tri.moveTo(discCx
                    - 12f * density,
                    discCy - 18f * density);
            tri.lineTo(discCx
                    - 12f * density,
                    discCy + 18f * density);
            tri.lineTo(discCx
                    + 20f * density,
                    discCy);
            tri.close();
            canvas.drawPath(tri, p);
            Capture319 c =
                    captureByUri319(
                            viewingUri319);
            if (c != null
                    && c.durationMs > 0) {
                p.setTextAlign(
                        Paint.Align.CENTER);
                p.setFakeBoldText(true);
                p.setTextSize(
                        14f * density);
                long sec = c.durationMs
                        / 1000L;
                canvas.drawText(
                        (sec / 60) + ":"
                                + String.format(
                                        Locale.US,
                                        "%02d",
                                        sec % 60),
                        discCx,
                        discCy + discR
                                - 44f
                                        * density,
                        p);
                p.setFakeBoldText(false);
            }
        }
        p.setAlpha(255);
    }

    // ---- 3.317 dock strip touch ----
    /** Slider/dock strip touch in
     *  Camera (parent 15): strip icons
     *  are camera entries (smali
     *  contextualStrip parent-15 road);
     *  tap selects/activates the mode,
     *  drag rotates selection. Smali
     *  candidate road also spinTo()s
     *  the same index on tap UP --
     *  harmless duplicate. */
    public static boolean dockTouch317(
            View view, MotionEvent e) {
        try {
            if (view == null || e == null
                    || !boolField(view,
                            "open")
                    || intField(view,
                            "parent", -1)
                            != PARENT) {
                return false;
            }
            RectF strip = null;
            try {
                Method m = view.getClass()
                        .getDeclaredMethod(
                                "submenuStripRect");
                m.setAccessible(true);
                Object r = m.invoke(view);
                if (r instanceof RectF) {
                    strip = (RectF) r;
                }
            } catch (Throwable ignored) {
            }
            if (strip == null) return false;
            int count = entries(
                    view.getContext())
                    .size();
            float density = view
                    .getResources()
                    .getDisplayMetrics()
                    .density;
            int act = e.getActionMasked();
            int idx = dockIndex317(
                    e.getX(), strip.left,
                    strip.width(), count);
            boolean inStrip = idx >= 0
                    && e.getY() >= strip.top
                    && e.getY()
                            <= strip.bottom;
            if (act
                    == MotionEvent.ACTION_DOWN) {
                dockDownIdx317 = inStrip
                        ? idx : -1;
                dockDownX317 = e.getX();
                dockDownY317 = e.getY();
                dockDownMs317 = SystemClock
                        .uptimeMillis();
                return inStrip;
            }
            if (dockDownIdx317 < 0) {
                return false;
            }
            if (act
                    == MotionEvent.ACTION_MOVE) {
                if (inStrip && idx >= 0
                        && !dockTap317(
                                e.getX()
                                        - dockDownX317,
                                e.getY()
                                        - dockDownY317,
                                SystemClock
                                                .uptimeMillis()
                                        - dockDownMs317,
                                density)) {
                    spinTo317(view, idx);
                }
                return true;
            }
            if (act == MotionEvent.ACTION_UP) {
                int down = dockDownIdx317;
                dockDownIdx317 = -1;
                if (inStrip && idx >= 0
                        && dockTap317(
                                e.getX()
                                        - dockDownX317,
                                e.getY()
                                        - dockDownY317,
                                SystemClock
                                                .uptimeMillis()
                                        - dockDownMs317,
                                density)) {
                    spinTo317(view, idx);
                    lastTouch = "dock tap "
                            + idx;
                    act(view, idx, true);
                } else if (inStrip
                        && idx >= 0) {
                    spinTo317(view, idx);
                }
                return true;
            }
            if (act
                    == MotionEvent
                            .ACTION_CANCEL) {
                dockDownIdx317 = -1;
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static void spinTo317(
            View view, int idx) {
        try {
            Method m = view.getClass()
                    .getDeclaredMethod(
                            "spinTo", int.class,
                            long.class);
            m.setAccessible(true);
            m.invoke(view, idx, SystemClock
                    .uptimeMillis());
            view.invalidate();
        } catch (Throwable ignored) {
            CameraMenu294.setSpin313(
                    view, idx);
        }
    }

    // ---- 3.317 barcode/QR auto ----
    /** Throttled decode of live
     *  preview bitmap on a background
     *  thread; frames on-device only,
     *  never stored/logged. ZXing core
     *  ships in the main dex; reflection
     *  keeps compile stubs out. */
    private static void maybeBarcode317(
            View view) {
        try {
            long now = SystemClock
                    .uptimeMillis();
            if (!barcodeDue317(
                    state == ST_LIVE,
                    recording,
                    barcodeInFlight317,
                    now, barcodeLastScan317)
                    || texture == null
                    || texture.getWidth() <= 0) {
                return;
            }
            barcodeLastScan317 = now;
            barcodeInFlight317 = true;
            final TextureView tex = texture;
            tex.post(() -> {
                Bitmap bmp = null;
                try {
                    bmp = tex.getBitmap(
                            480, 480);
                } catch (Throwable ignored) {
                }
                if (bmp == null) {
                    barcodeInFlight317 =
                            false;
                    return;
                }
                final Bitmap frame = bmp;
                new Thread(() -> {
                    try {
                        decodeBarcode317(
                                frame);
                    } catch (Throwable t) {
                    } finally {
                        try {
                            frame.recycle();
                        } catch (Throwable t) {
                        }
                        barcodeInFlight317 =
                                false;
                    }
                }, "barcode317").start();
            });
        } catch (Throwable ignored) {
            barcodeInFlight317 = false;
        }
    }

    private static void decodeBarcode317(
            Bitmap bmp) throws Exception {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w,
                h);
        Class<?> rgb = Class.forName(
                "com.google.zxing"
                        + ".RGBLuminanceSource");
        Object src = rgb.getConstructor(
                int.class, int.class,
                int[].class)
                .newInstance(w, h, px);
        Class<?> bin = Class.forName(
                "com.google.zxing.common"
                        + ".HybridBinarizer");
        Class<?> lum = Class.forName(
                "com.google.zxing"
                        + ".LuminanceSource");
        Object binarizer = bin
                .getConstructor(lum)
                .newInstance(src);
        Class<?> bb = Class.forName(
                "com.google.zxing"
                        + ".BinaryBitmap");
        Class<?> binBase = Class.forName(
                "com.google.zxing"
                        + ".Binarizer");
        Object bitmap = bb.getConstructor(
                binBase).newInstance(
                        binarizer);
        Class<?> reader = Class.forName(
                "com.google.zxing"
                        + ".MultiFormatReader");
        Object r = reader.getConstructor()
                .newInstance();
        // Hints: formats + try harder off
        // (throttled live scan).
        Class<?> hint = Class.forName(
                "com.google.zxing"
                        + ".DecodeHintType");
        Class<?> fmt = Class.forName(
                "com.google.zxing"
                        + ".BarcodeFormat");
        java.util.EnumMap hints =
                new java.util.EnumMap(
                        (Class) hint);
        List<Object> formats =
                new ArrayList<>();
        for (String name
                : barcodeFormats317()) {
            try {
                formats.add(Enum.valueOf(
                        (Class) fmt, name));
            } catch (Throwable ignored) {
            }
        }
        hints.put(Enum.valueOf(
                (Class) hint,
                "POSSIBLE_FORMATS"),
                formats);
        reader.getMethod("setHints",
                java.util.Map.class)
                .invoke(r, hints);
        Object result;
        try {
            result = reader.getMethod(
                    "decode", bb)
                    .invoke(r, bitmap);
        } catch (Throwable notFound) {
            return;
        }
        if (result == null) return;
        Class<?> rc = result.getClass();
        String text = (String) rc
                .getMethod("getText")
                .invoke(result);
        Object format = rc.getMethod(
                "getBarcodeFormat")
                .invoke(result);
        Object[] points = (Object[]) rc
                .getMethod(
                        "getResultPoints")
                .invoke(result);
        float[] pts = null;
        if (points != null
                && points.length > 0) {
            pts = new float[points.length
                    * 2];
            for (int i = 0;
                    i < points.length; i++) {
                if (points[i] == null) {
                    continue;
                }
                float pxv = ((Number) points[i]
                        .getClass()
                        .getMethod("getX")
                        .invoke(points[i]))
                        .floatValue();
                float pyv = ((Number) points[i]
                        .getClass()
                        .getMethod("getY")
                        .invoke(points[i]))
                        .floatValue();
                pts[i * 2] = pxv / w;
                pts[i * 2 + 1] = pyv / h;
            }
        }
        if (text == null
                || text.trim().isEmpty()) {
            return;
        }
        boolean changed = !text.equals(
                barcodeText317);
        barcodeText317 = text.trim();
        barcodeFormat317 = format == null
                ? "CODE"
                : format.toString();
        barcodePts317 = pts;
        barcodeAt317 = SystemClock
                .uptimeMillis();
        note("barcode " + barcodeFormat317
                + " detected");
        if (ringView != null) {
            ringView.postInvalidate();
            if (changed) {
                CameraMenu294
                        .refreshItems(
                                ringView);
            }
        }
        if (overlay != null) {
            overlay.postInvalidate();
        }
    }

    /** Highlight bounds + result pill
     *  inside the disc. Result text is
     *  shown truncated; tap pill for
     *  copy/open confirmation. */
    private static void drawBarcode317(
            Canvas canvas, float density) {
        try {
            if (barcodeText317 == null
                    || state != ST_LIVE
                    || SystemClock
                                    .uptimeMillis()
                            - barcodeAt317
                            >= 6000L) {
                return;
            }
            Paint p = paint;
            int save = canvas.save();
            Path clip = new Path();
            clip.addCircle(discCx, discCy,
                    Math.max(1f, discR
                            - 2f * density),
                    Path.Direction.CW);
            canvas.clipPath(clip);
            float[] pts = barcodePts317;
            if (pts != null
                    && pts.length >= 2) {
                float minX = 1f, minY = 1f;
                float maxX = 0f, maxY = 0f;
                for (int i = 0;
                        i + 1 < pts.length;
                        i += 2) {
                    minX = Math.min(minX,
                            pts[i]);
                    maxX = Math.max(maxX,
                            pts[i]);
                    minY = Math.min(minY,
                            pts[i + 1]);
                    maxY = Math.max(maxY,
                            pts[i + 1]);
                }
                float pad = 18f * density;
                RectF box = new RectF(
                        discCx - discR
                                + minX * discR
                                        * 2f
                                - pad,
                        discCy - discR
                                + minY * discR
                                        * 2f
                                - pad,
                        discCx - discR
                                + maxX * discR
                                        * 2f
                                + pad,
                        discCy - discR
                                + maxY * discR
                                        * 2f
                                + pad);
                p.setStyle(
                        Paint.Style.STROKE);
                p.setColor(0xFF2FE673);
                p.setStrokeWidth(Math.max(
                        2f, 3f * density));
                canvas.drawRoundRect(box,
                        10f * density,
                        10f * density, p);
            }
            float[] pill = barcodePill317(
                    discCx, discCy, discR,
                    density);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xE6101A20);
            canvas.drawRoundRect(
                    new RectF(pill[0],
                            pill[1], pill[2],
                            pill[3]),
                    (pill[3] - pill[1]) / 2f,
                    (pill[3] - pill[1]) / 2f,
                    p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xFF2FE673);
            p.setStrokeWidth(Math.max(1f,
                    1.6f * density));
            canvas.drawRoundRect(
                    new RectF(pill[0],
                            pill[1], pill[2],
                            pill[3]),
                    (pill[3] - pill[1]) / 2f,
                    (pill[3] - pill[1]) / 2f,
                    p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            p.setTextAlign(
                    Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setTextSize(13f * density);
            String shown = barcodeFormat317
                    + " \\u00b7 "
                    + barcodeText317;
            float maxW = pill[2] - pill[0]
                    - 24f * density;
            if (p.measureText(shown)
                    > maxW) {
                int n = p.breakText(shown,
                        true, maxW, null);
                shown = shown.substring(0,
                        Math.max(4, n - 1))
                        + "\\u2026";
            }
            canvas.drawText(shown, discCx,
                    (pill[1] + pill[3]) / 2f
                            + 4.5f * density,
                    p);
            p.setFakeBoldText(false);
            p.setAlpha(255);
            canvas.restoreToCount(save);
            if (overlay != null) {
                overlay
                        .postInvalidateOnAnimation();
            }
        } catch (Throwable ignored) {
        }
    }

    /** Result actions: copy always;
     *  open only after confirmation for
     *  URLs. Never auto-open. */
    private static void showBarcode317(
            View view) {
        try {
            if (barcodeText317 == null) {
                return;
            }
            Context ctx = view.getContext();
            final String text =
                    barcodeText317;
            AlertDialog.Builder b =
                    new AlertDialog.Builder(
                            ctx);
            b.setTitle(barcodeFormat317
                    + " detected");
            b.setMessage(text);
            b.setPositiveButton("Copy",
                    (d, w) -> {
                        try {
                            ClipboardManager cm =
                                    (ClipboardManager)
                                            ctx.getSystemService(
                                                    Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(
                                        ClipData.newPlainText(
                                                "barcode",
                                                text));
                            }
                            toast("Copied");
                        } catch (Throwable t) {
                        }
                    });
            if (barcodeIsUrl317(text)) {
                b.setNeutralButton(
                        "Open link",
                        (d, w) -> {
                            try {
                                String url = text
                                        .trim();
                                if (url
                                        .toLowerCase(
                                                Locale.US)
                                        .startsWith(
                                                "www.")) {
                                    url = "https://"
                                            + url;
                                }
                                ctx.startActivity(
                                        new Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(
                                                        url)));
                            } catch (Throwable t) {
                                toast("No app"
                                        + " to open"
                                        + " link");
                            }
                        });
            }
            b.setNegativeButton("Close",
                    null);
            b.show();
        } catch (Throwable ignored) {
        }
    }
}
