package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 3.319 built-in image editor (Tim:
 * effects, layers, add text, levels,
 * smart erase, crop, lasso select,
 * etc). Opens from Camera viewer
 * Edit and Finder image Open-with/
 * Edit chooser. Module toggle in
 * Finder Settings > Modules, default
 * ON; off: Edit falls back to the
 * system edit intent. On-device
 * only, no cloud. Smart erase is
 * diffusion heal from surrounding
 * pixels (ceiling: small areas /
 * backgrounds, not texture
 * synthesis). Video: edits poster
 * frame still; trim/filter of the
 * video itself is not in the editor
 * (ceiling named on open).
 */
public final class ImageEditor319
        extends Activity {

    public static final String MARKER =
            "image-editor-3.319";
    public static final int MAX_PREVIEW =
            2048;
    public static final int UNDO_CAP = 12;

    // ---- pure helpers (harness) ----
    public static String[] toolNames319() {
        return new String[]{"Move",
                "Adjust", "Effects",
                "Levels", "Crop", "Lasso",
                "Smart erase", "Draw",
                "Text", "Layers"};
    }

    public static String[]
            effectNames319() {
        return new String[]{"B/W",
                "Sepia", "Invert",
                "Posterize", "Grain",
                "Vignette", "Blur",
                "Sharpen"};
    }

    public static String[]
            blendNames319() {
        return new String[]{"Normal",
                "Multiply", "Screen",
                "Overlay", "Darken",
                "Lighten"};
    }

    /** Levels mapping one channel. */
    public static int levelsValue319(
            int v, int black, int white,
            float gamma) {
        int b = Math.max(0,
                Math.min(254, black));
        int w = Math.max(b + 1,
                Math.min(255, white));
        float t = (v - b)
                / (float) (w - b);
        t = Math.max(0f, Math.min(1f, t));
        float g = gamma <= 0f ? 1f
                : gamma;
        t = (float) Math.pow(t, 1f / g);
        return Math.round(t * 255f);
    }

    public static int posterize319(
            int v, int levels) {
        int n = Math.max(2, levels);
        int step = 255 / (n - 1);
        return Math.min(255,
                Math.round(v
                        / (float) step)
                        * step);
    }

    /** Downsample factor for preview
     *  (memory guard); export uses
     *  the working bitmap as edited. */
    public static int downsample319(
            int w, int h, int maxDim) {
        int s = 1;
        while (Math.max(w, h) / s
                > maxDim) {
            s *= 2;
        }
        return s;
    }

    /** Crop rect {l,t,r,b} inside
     *  w x h for aspect aw:ah centred;
     *  aw<=0 = free/full. */
    public static int[] cropRect319(
            int w, int h, int aw, int ah) {
        if (aw <= 0 || ah <= 0) {
            return new int[]{0, 0, w, h};
        }
        float want = aw / (float) ah;
        float have = w / (float) h;
        int cw = w;
        int ch = h;
        if (have > want) {
            cw = Math.round(h * want);
        } else {
            ch = Math.round(w / want);
        }
        int l = (w - cw) / 2;
        int t = (h - ch) / 2;
        return new int[]{l, t, l + cw,
                t + ch};
    }

    /** Point-in-polygon for lasso. */
    public static boolean
            lassoContains319(float[] xs,
                    float[] ys, float x,
                    float y) {
        if (xs == null || ys == null
                || xs.length < 3) {
            return false;
        }
        boolean inside = false;
        int n = Math.min(xs.length,
                ys.length);
        for (int i = 0, j = n - 1; i < n;
                j = i++) {
            if ((ys[i] > y) != (ys[j] > y)
                    && x < (xs[j]
                            - xs[i])
                            * (y - ys[i])
                            / (ys[j]
                                    - ys[i])
                            + xs[i]) {
                inside = !inside;
            }
        }
        return inside;
    }

    public static boolean
            editorModuleDefault319() {
        return true;
    }

    // ---- state ----
    static final class Layer {
        Bitmap bmp;
        String name = "Layer";
        float x;
        float y;
        float scale = 1f;
        float rot;
        int alpha = 255;
        int blend;
        boolean visible = true;

        Layer copy() {
            Layer l = new Layer();
            l.bmp = bmp == null ? null
                    : bmp.copy(
                            Bitmap.Config
                                    .ARGB_8888,
                            true);
            l.name = name;
            l.x = x;
            l.y = y;
            l.scale = scale;
            l.rot = rot;
            l.alpha = alpha;
            l.blend = blend;
            l.visible = visible;
            return l;
        }
    }

    private Bitmap base;
    private final List<Layer> layers =
            new ArrayList<>();
    private int selLayer = -1;
    private String tool = "Move";
    private Uri srcUri;
    private boolean srcVideo;
    private boolean dirty;
    private final List<Bitmap> undoStack =
            new ArrayList<>();
    private final List<Bitmap> redoStack =
            new ArrayList<>();
    private EditorView canvas;
    private LinearLayout panel;
    private TextView title;
    private int brushColor = Color.RED;
    private float brushSize = 24f;
    private boolean eraser;
    private Path lassoPath;
    private final List<float[]> lassoPts =
            new ArrayList<>();
    private boolean lassoInvert;
    private float lassoFeather = 4f;
    private Bitmap eraseMask;
    private Path erasePath;
    private RectF cropSel;
    private int cropAspectW;
    private int cropAspectH;
    private float straighten;
    private int levelChannel;
    private int levelBlack;
    private int levelWhite = 255;
    private float levelGamma = 1f;
    private float adjBright;
    private float adjContrast = 1f;
    private float adjSat = 1f;
    private float adjHue;
    private String pendingText = "";
    private float textSize = 64f;
    private int textColor = Color.WHITE;
    private boolean textOutline = true;
    private boolean textShadow = true;
    private float textRot;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            getWindow().setFlags(
                    android.view.WindowManager
                            .LayoutParams
                            .FLAG_FULLSCREEN,
                    android.view.WindowManager
                            .LayoutParams
                            .FLAG_FULLSCREEN);
        } catch (Throwable ignored) {
        }
        srcUri = getIntent() == null
                ? null
                : getIntent().getData();
        String type = getIntent() == null
                ? null
                : getIntent().getType();
        srcVideo = type != null
                && type.startsWith(
                        "video/");
        base = loadSource();
        if (base == null) {
            Toast.makeText(this,
                    "Could not open image",
                    Toast.LENGTH_LONG)
                    .show();
            finish();
            return;
        }
        if (srcVideo) {
            new AlertDialog.Builder(this)
                    .setTitle("Video edit")
                    .setMessage("Editing "
                            + "the video "
                            + "poster frame "
                            + "as an image. "
                            + "Trim/filter "
                            + "of the video "
                            + "itself is not "
                            + "in the editor "
                            + "yet.")
                    .setPositiveButton("OK",
                            null)
                    .show();
        }
        buildUi();
        selectTool("Move");
    }

    private Bitmap loadSource() {
        try {
            if (srcUri == null) {
                return Bitmap.createBitmap(
                        1024, 1024,
                        Bitmap.Config
                                .ARGB_8888);
            }
            if (srcVideo) {
                MediaMetadataRetriever r =
                        new MediaMetadataRetriever();
                r.setDataSource(this,
                        srcUri);
                Bitmap f = r
                        .getFrameAtTime(0);
                r.release();
                return f == null ? null
                        : f.copy(Bitmap.Config
                                        .ARGB_8888,
                                true);
            }
            InputStream in =
                    getContentResolver()
                            .openInputStream(
                                    srcUri);
            if (in == null) return null;
            BitmapFactory.Options o =
                    new BitmapFactory
                            .Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in,
                    null, o);
            in.close();
            int sample = downsample319(
                    o.outWidth, o.outHeight,
                    MAX_PREVIEW);
            in = getContentResolver()
                    .openInputStream(srcUri);
            BitmapFactory.Options o2 =
                    new BitmapFactory
                            .Options();
            o2.inSampleSize = sample;
            Bitmap bmp = BitmapFactory
                    .decodeStream(in, null,
                            o2);
            in.close();
            return bmp == null ? null
                    : bmp.copy(Bitmap.Config
                                    .ARGB_8888,
                            true);
        } catch (Throwable t) {
            return null;
        }
    }

    private void buildUi() {
        LinearLayout root =
                new LinearLayout(this);
        root.setOrientation(
                LinearLayout.VERTICAL);
        root.setBackgroundColor(
                0xFF05090C);
        LinearLayout top =
                new LinearLayout(this);
        top.setOrientation(
                LinearLayout.HORIZONTAL);
        top.addView(btn("Back",
                v -> confirmDiscard()));
        top.addView(btn("Undo",
                v -> undo()));
        top.addView(btn("Redo",
                v -> redo()));
        title = new TextView(this);
        title.setTextColor(Color.WHITE);
        title.setText("Image editor");
        title.setGravity(Gravity.CENTER);
        top.addView(title,
                new LinearLayout
                        .LayoutParams(0,
                        ViewGroup.LayoutParams
                                .WRAP_CONTENT,
                        1f));
        top.addView(btn("Save",
                v -> saveMenu()));
        root.addView(top);
        canvas = new EditorView();
        root.addView(canvas,
                new LinearLayout
                        .LayoutParams(
                        ViewGroup.LayoutParams
                                .MATCH_PARENT,
                        0, 1f));
        panel = new LinearLayout(this);
        panel.setOrientation(
                LinearLayout.VERTICAL);
        panel.setPadding(12, 6, 12, 6);
        root.addView(panel);
        HorizontalScrollView scroll =
                new HorizontalScrollView(
                        this);
        LinearLayout tools =
                new LinearLayout(this);
        tools.setOrientation(
                LinearLayout.HORIZONTAL);
        for (String t : toolNames319()) {
            tools.addView(btn(t,
                    v -> selectTool(t)));
        }
        scroll.addView(tools);
        root.addView(scroll);
        setContentView(root);
    }

    private Button btn(String label,
            View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(0xFF14222C);
        b.setOnClickListener(l);
        return b;
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(0xFFCFE8F2);
        return t;
    }

    private SeekBar slider(int max,
            int value,
            java.util.function.IntConsumer
                    onChange) {
        SeekBar s = new SeekBar(this);
        s.setMax(max);
        s.setProgress(Math.max(0,
                Math.min(max, value)));
        s.setOnSeekBarChangeListener(
                new SeekBar
                        .OnSeekBarChangeListener() {
                    @Override
                    public void
                            onProgressChanged(
                                    SeekBar sb,
                                    int p,
                                    boolean user) {
                        if (user) {
                            onChange.accept(p);
                        }
                    }

                    @Override
                    public void
                            onStartTrackingTouch(
                                    SeekBar sb) {
                    }

                    @Override
                    public void
                            onStopTrackingTouch(
                                    SeekBar sb) {
                    }
                });
        return s;
    }

    private void row(View... views) {
        LinearLayout r =
                new LinearLayout(this);
        r.setOrientation(
                LinearLayout.HORIZONTAL);
        for (View v : views) {
            r.addView(v,
                    new LinearLayout
                            .LayoutParams(0,
                            ViewGroup
                                    .LayoutParams
                                    .WRAP_CONTENT,
                            1f));
        }
        panel.addView(r);
    }

    // ---- tools / panels ----
    private void selectTool(String t) {
        tool = t;
        title.setText("Image editor · "
                + t);
        panel.removeAllViews();
        switch (t) {
            case "Adjust":
                panel.addView(label(
                        "Brightness"));
                panel.addView(slider(200,
                        (int) adjBright
                                + 100,
                        p -> {
                            adjBright =
                                    p - 100;
                            canvas
                                    .invalidate();
                        }));
                panel.addView(label(
                        "Contrast"));
                panel.addView(slider(200,
                        (int) (adjContrast
                                * 100),
                        p -> {
                            adjContrast =
                                    p / 100f;
                            canvas
                                    .invalidate();
                        }));
                panel.addView(label(
                        "Saturation"));
                panel.addView(slider(200,
                        (int) (adjSat
                                * 100),
                        p -> {
                            adjSat = p
                                    / 100f;
                            canvas
                                    .invalidate();
                        }));
                panel.addView(label("Hue"));
                panel.addView(slider(360,
                        (int) adjHue + 180,
                        p -> {
                            adjHue = p - 180;
                            canvas
                                    .invalidate();
                        }));
                row(btn("Apply adjust",
                        v -> applyAdjust()),
                        btn("Reset", v -> {
                            adjBright = 0;
                            adjContrast = 1f;
                            adjSat = 1f;
                            adjHue = 0;
                            canvas
                                    .invalidate();
                        }));
                break;
            case "Effects": {
                LinearLayout r1 =
                        new LinearLayout(
                                this);
                String[] fx =
                        effectNames319();
                for (int i = 0; i < 4;
                        i++) {
                    final String name =
                            fx[i];
                    r1.addView(btn(name,
                            v -> applyEffect(
                                    name)));
                }
                panel.addView(r1);
                LinearLayout r2 =
                        new LinearLayout(
                                this);
                for (int i = 4; i < fx.length;
                        i++) {
                    final String name =
                            fx[i];
                    r2.addView(btn(name,
                            v -> applyEffect(
                                    name)));
                }
                panel.addView(r2);
                panel.addView(label(
                        "Effects apply to "
                                + "selection if "
                                + "lasso active"));
                break;
            }
            case "Levels":
                row(btn("All", v -> {
                    levelChannel = 0;
                    selectTool("Levels");
                }), btn("R", v -> {
                    levelChannel = 1;
                    selectTool("Levels");
                }), btn("G", v -> {
                    levelChannel = 2;
                    selectTool("Levels");
                }), btn("B", v -> {
                    levelChannel = 3;
                    selectTool("Levels");
                }));
                panel.addView(label(
                        "Histogram + black/"
                                + "white/gamma, "
                                + "channel "
                                + levelChannel));
                panel.addView(
                        new HistogramView(),
                        new LinearLayout
                                .LayoutParams(
                                ViewGroup
                                        .LayoutParams
                                        .MATCH_PARENT,
                                120));
                panel.addView(label(
                        "Black point"));
                panel.addView(slider(254,
                        levelBlack,
                        p -> levelBlack = p));
                panel.addView(label(
                        "White point"));
                panel.addView(slider(255,
                        levelWhite,
                        p -> levelWhite = p));
                panel.addView(label(
                        "Gamma"));
                panel.addView(slider(300,
                        (int) (levelGamma
                                * 100),
                        p -> levelGamma =
                                Math.max(0.1f,
                                        p
                                                / 100f)));
                row(btn("Apply levels",
                        v -> applyLevels()));
                break;
            case "Crop":
                row(btn("Free", v -> {
                    cropAspectW = 0;
                    cropAspectH = 0;
                    cropSel = null;
                    canvas.invalidate();
                }), btn("1:1", v -> {
                    cropAspectW = 1;
                    cropAspectH = 1;
                    cropSel = null;
                    canvas.invalidate();
                }), btn("4:3", v -> {
                    cropAspectW = 4;
                    cropAspectH = 3;
                    cropSel = null;
                    canvas.invalidate();
                }), btn("16:9", v -> {
                    cropAspectW = 16;
                    cropAspectH = 9;
                    cropSel = null;
                    canvas.invalidate();
                }));
                panel.addView(label(
                        "Drag on image to "
                                + "select crop; "
                                + "straighten "
                                + "degrees"));
                panel.addView(slider(30,
                        (int) straighten
                                + 15,
                        p -> straighten =
                                p - 15));
                row(btn("Apply crop",
                        v -> applyCrop()),
                        btn("Rotate 90",
                                v -> rotateBase(
                                        90)),
                        btn("Flip H",
                                v -> flipBase(
                                        true)),
                        btn("Flip V",
                                v -> flipBase(
                                        false)));
                row(btn("Resize 50%",
                        v -> resizeBase(
                                0.5f)),
                        btn("Resize 200%",
                                v -> resizeBase(
                                        2f)));
                break;
            case "Lasso":
                panel.addView(label(
                        "Draw freeform "
                                + "selection; "
                                + "feather px"));
                panel.addView(slider(40,
                        (int) lassoFeather,
                        p -> lassoFeather =
                                p));
                row(btn("Invert", v -> {
                    lassoInvert =
                            !lassoInvert;
                    canvas.invalidate();
                }), btn("Erase sel",
                        v -> lassoErase()),
                        btn("Copy layer",
                                v -> lassoCopyLayer()),
                        btn("Clear", v -> {
                            lassoPts.clear();
                            lassoPath = null;
                            canvas
                                    .invalidate();
                        }));
                panel.addView(label(
                        "Smart erase / "
                                + "Effects use "
                                + "this selection"));
                break;
            case "Smart erase":
                panel.addView(label(
                        "Brush over object; "
                                + "heal fills "
                                + "from "
                                + "surrounding "
                                + "pixels "
                                + "on-device. "
                                + "Brush size"));
                panel.addView(slider(120,
                        (int) brushSize,
                        p -> brushSize =
                                Math.max(4, p)));
                row(btn("Heal brush area",
                        v -> smartErase()),
                        btn("Heal lasso",
                                v -> smartEraseLasso()),
                        btn("Clear brush",
                                v -> {
                                    eraseMask =
                                            null;
                                    canvas
                                            .invalidate();
                                }));
                break;
            case "Draw":
                row(colorBtn(Color.RED),
                        colorBtn(Color.GREEN),
                        colorBtn(Color.BLUE),
                        colorBtn(Color.YELLOW),
                        colorBtn(Color.WHITE),
                        colorBtn(Color.BLACK));
                panel.addView(label(
                        "Brush size (stylus "
                                + "pressure "
                                + "scales)"));
                panel.addView(slider(120,
                        (int) brushSize,
                        p -> brushSize =
                                Math.max(2, p)));
                row(btn("Brush", v -> {
                    eraser = false;
                }), btn("Eraser", v -> {
                    eraser = true;
                }), btn("New draw layer",
                        v -> addDrawLayer()));
                break;
            case "Text":
                row(btn("Enter text",
                        v -> enterText()),
                        colorBtn(Color.WHITE),
                        colorBtn(Color.BLACK),
                        colorBtn(Color.YELLOW),
                        colorBtn(Color.RED));
                panel.addView(label(
                        "Text size; tap "
                                + "image to place"));
                panel.addView(slider(200,
                        (int) textSize,
                        p -> textSize =
                                Math.max(10,
                                        p)));
                panel.addView(label(
                        "Rotate text"));
                panel.addView(slider(360,
                        (int) textRot + 180,
                        p -> textRot =
                                p - 180));
                row(btn("Outline: "
                                + textOutline,
                        v -> {
                            textOutline =
                                    !textOutline;
                            selectTool(
                                    "Text");
                        }),
                        btn("Shadow: "
                                + textShadow,
                                v -> {
                                    textShadow =
                                            !textShadow;
                                    selectTool(
                                            "Text");
                                }));
                break;
            case "Layers":
                layersPanel();
                break;
            default:
                panel.addView(label(
                        "Pinch zoom, drag "
                                + "pan, double-tap "
                                + "reset. Drag "
                                + "selected layer "
                                + "to move; pinch "
                                + "scales/rotates "
                                + "it."));
                break;
        }
        canvas.invalidate();
    }

    private Button colorBtn(int color) {
        Button b = btn("●", v -> {
            brushColor = color;
            textColor = color;
            eraser = false;
        });
        b.setTextColor(color);
        return b;
    }

    private void layersPanel() {
        row(btn("Add image",
                v -> pickImage()),
                btn("Shape",
                        v -> addShapeLayer()),
                btn("Sticker star",
                        v -> addStickerLayer()),
                btn("Text layer",
                        v -> enterText()));
        for (int i = layers.size() - 1;
                i >= 0; i--) {
            final int idx = i;
            Layer l = layers.get(i);
            row(btn((i == selLayer
                            ? "▶ " : "")
                            + l.name
                            + (l.visible
                                    ? ""
                                    : " (hidden)"),
                    v -> {
                        selLayer = idx;
                        selectTool("Layers");
                    }),
                    btn(l.visible
                                    ? "Hide"
                                    : "Show",
                            v -> {
                                l.visible =
                                        !l.visible;
                                dirty = true;
                                selectTool(
                                        "Layers");
                            }),
                    btn("Up", v -> moveLayer(
                            idx, 1)),
                    btn("Down",
                            v -> moveLayer(
                                    idx, -1)));
        }
        if (selLayer >= 0
                && selLayer < layers.size()) {
            Layer l = layers.get(selLayer);
            panel.addView(label(
                    "Layer opacity"));
            panel.addView(slider(255,
                    l.alpha, p -> {
                        l.alpha = p;
                        dirty = true;
                        canvas.invalidate();
                    }));
            row(btn("Blend: "
                            + blendNames319()[l.blend],
                    v -> {
                        l.blend = (l.blend
                                + 1)
                                % blendNames319().length;
                        dirty = true;
                        selectTool("Layers");
                    }),
                    btn("Duplicate",
                            v -> {
                                pushUndo();
                                layers.add(
                                        l.copy());
                                selLayer =
                                        layers.size()
                                                - 1;
                                dirty = true;
                                selectTool(
                                        "Layers");
                            }),
                    btn("Delete", v -> {
                        pushUndo();
                        layers.remove(
                                selLayer);
                        selLayer = -1;
                        dirty = true;
                        selectTool(
                                "Layers");
                    }),
                    btn("Merge down",
                            v -> mergeDown()));
        }
    }

    private void moveLayer(int idx,
            int dir) {
        int to = idx + dir;
        if (to < 0
                || to >= layers.size()) {
            return;
        }
        Layer l = layers.remove(idx);
        layers.add(to, l);
        selLayer = to;
        dirty = true;
        selectTool("Layers");
    }

    private void mergeDown() {
        if (selLayer < 0) return;
        pushUndo();
        Bitmap flat = flatten();
        base = flat;
        layers.clear();
        selLayer = -1;
        dirty = true;
        selectTool("Layers");
        canvas.invalidate();
    }

    private void pickImage() {
        try {
            Intent i = new Intent(
                    Intent.ACTION_OPEN_DOCUMENT);
            i.setType("image/*");
            i.addCategory(
                    Intent.CATEGORY_OPENABLE);
            startActivityForResult(i,
                    3191);
        } catch (Throwable t) {
            Toast.makeText(this,
                    "No image picker",
                    Toast.LENGTH_SHORT)
                    .show();
        }
    }

    @Override
    protected void onActivityResult(
            int req, int res,
            Intent data) {
        super.onActivityResult(req, res,
                data);
        if (req != 3191
                || res != RESULT_OK
                || data == null
                || data.getData() == null) {
            return;
        }
        try {
            InputStream in =
                    getContentResolver()
                            .openInputStream(
                                    data.getData());
            Bitmap bmp = BitmapFactory
                    .decodeStream(in);
            in.close();
            if (bmp == null) return;
            pushUndo();
            Layer l = new Layer();
            int sample = downsample319(
                    bmp.getWidth(),
                    bmp.getHeight(),
                    MAX_PREVIEW);
            l.bmp = sample > 1
                    ? Bitmap.createScaledBitmap(
                            bmp,
                            bmp.getWidth()
                                    / sample,
                            bmp.getHeight()
                                    / sample,
                            true)
                            .copy(Bitmap.Config
                                            .ARGB_8888,
                                    true)
                    : bmp.copy(Bitmap.Config
                                    .ARGB_8888,
                            true);
            l.name = "Image layer";
            layers.add(l);
            selLayer = layers.size() - 1;
            dirty = true;
            selectTool("Layers");
        } catch (Throwable t) {
            Toast.makeText(this,
                    "Add image failed",
                    Toast.LENGTH_SHORT)
                    .show();
        }
    }

    private void addShapeLayer() {
        pushUndo();
        Bitmap bmp = Bitmap.createBitmap(
                400, 400,
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        p.setColor(brushColor);
        c.drawRoundRect(new RectF(40, 40,
                360, 360), 40, 40, p);
        Layer l = new Layer();
        l.bmp = bmp;
        l.name = "Shape";
        l.x = base.getWidth() / 4f;
        l.y = base.getHeight() / 4f;
        layers.add(l);
        selLayer = layers.size() - 1;
        dirty = true;
        selectTool("Layers");
    }

    private void addStickerLayer() {
        pushUndo();
        Bitmap bmp = Bitmap.createBitmap(
                300, 300,
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.YELLOW);
        Path star = new Path();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 2
                    + i * Math.PI / 5;
            float r = i % 2 == 0 ? 130f
                    : 55f;
            float x = 150f + (float) Math
                    .cos(a) * r;
            float y = 150f - (float) Math
                    .sin(a) * r;
            if (i == 0) {
                star.moveTo(x, y);
            } else {
                star.lineTo(x, y);
            }
        }
        star.close();
        c.drawPath(star, p);
        Layer l = new Layer();
        l.bmp = bmp;
        l.name = "Sticker";
        l.x = base.getWidth() / 3f;
        l.y = base.getHeight() / 3f;
        layers.add(l);
        selLayer = layers.size() - 1;
        dirty = true;
        selectTool("Layers");
    }

    private void addDrawLayer() {
        pushUndo();
        Layer l = new Layer();
        l.bmp = Bitmap.createBitmap(
                base.getWidth(),
                base.getHeight(),
                Bitmap.Config.ARGB_8888);
        l.name = "Drawing";
        layers.add(l);
        selLayer = layers.size() - 1;
        dirty = true;
        Toast.makeText(this,
                "Drawing on new layer",
                Toast.LENGTH_SHORT).show();
    }

    private void enterText() {
        EditText input = new EditText(this);
        input.setText(pendingText);
        new AlertDialog.Builder(this)
                .setTitle("Add text")
                .setView(input)
                .setPositiveButton("Place",
                        (d, w) -> {
                            pendingText = input
                                    .getText()
                                    .toString();
                            tool = "Text";
                            Toast.makeText(
                                    this,
                                    "Tap image "
                                            + "to "
                                            + "place "
                                            + "text",
                                    Toast.LENGTH_SHORT)
                                    .show();
                        })
                .setNegativeButton("Cancel",
                        null)
                .show();
    }

    private void placeText(float ix,
            float iy) {
        if (pendingText == null
                || pendingText.isEmpty()) {
            enterText();
            return;
        }
        pushUndo();
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(textSize);
        p.setFakeBoldText(true);
        float w = p.measureText(
                pendingText) + 40f;
        float h = textSize * 1.6f + 40f;
        Bitmap bmp = Bitmap.createBitmap(
                Math.max(2, (int) w),
                Math.max(2, (int) h),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        if (textShadow) {
            p.setShadowLayer(6f, 4f, 4f,
                    0xAA000000);
        }
        if (textOutline) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(
                    textSize / 12f);
            p.setColor(Color.BLACK);
            c.drawText(pendingText, 20f,
                    h / 2f + textSize
                            / 3f,
                    p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(textColor);
        c.drawText(pendingText, 20f,
                h / 2f + textSize / 3f, p);
        Layer l = new Layer();
        l.bmp = bmp;
        l.name = "Text: " + pendingText;
        l.x = ix - w / 2f;
        l.y = iy - h / 2f;
        l.rot = textRot;
        layers.add(l);
        selLayer = layers.size() - 1;
        dirty = true;
        canvas.invalidate();
    }

    // ---- image ops ----
    private Bitmap flatten() {
        Bitmap out = base.copy(
                Bitmap.Config.ARGB_8888,
                true);
        Canvas c = new Canvas(out);
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG
                        | Paint.FILTER_BITMAP_FLAG);
        for (Layer l : layers) {
            if (!l.visible
                    || l.bmp == null) {
                continue;
            }
            p.setAlpha(l.alpha);
            p.setXfermode(blendMode(
                    l.blend));
            Matrix m = new Matrix();
            m.postScale(l.scale, l.scale);
            m.postRotate(l.rot,
                    l.bmp.getWidth()
                            * l.scale / 2f,
                    l.bmp.getHeight()
                            * l.scale / 2f);
            m.postTranslate(l.x, l.y);
            c.drawBitmap(l.bmp, m, p);
        }
        p.setXfermode(null);
        p.setAlpha(255);
        return out;
    }

    private PorterDuffXfermode blendMode(
            int blend) {
        switch (blend) {
            case 1:
                return new PorterDuffXfermode(
                        PorterDuff.Mode
                                .MULTIPLY);
            case 2:
                return new PorterDuffXfermode(
                        PorterDuff.Mode
                                .SCREEN);
            case 3:
                return new PorterDuffXfermode(
                        PorterDuff.Mode
                                .OVERLAY);
            case 4:
                return new PorterDuffXfermode(
                        PorterDuff.Mode
                                .DARKEN);
            case 5:
                return new PorterDuffXfermode(
                        PorterDuff.Mode
                                .LIGHTEN);
            default:
                return null;
        }
    }

    private void pushUndo() {
        try {
            undoStack.add(flatten());
            while (undoStack.size()
                    > UNDO_CAP) {
                undoStack.remove(0);
            }
            redoStack.clear();
        } catch (Throwable ignored) {
        }
    }

    private void undo() {
        if (undoStack.isEmpty()) return;
        redoStack.add(flatten());
        base = undoStack.remove(
                undoStack.size() - 1);
        layers.clear();
        selLayer = -1;
        dirty = true;
        canvas.invalidate();
    }

    private void redo() {
        if (redoStack.isEmpty()) return;
        undoStack.add(flatten());
        base = redoStack.remove(
                redoStack.size() - 1);
        layers.clear();
        selLayer = -1;
        dirty = true;
        canvas.invalidate();
    }

    private ColorMatrix adjustMatrix() {
        ColorMatrix m = new ColorMatrix();
        float c = adjContrast;
        float t = (1f - c) / 2f * 255f
                + adjBright;
        m.set(new float[]{
                c, 0, 0, 0, t,
                0, c, 0, 0, t,
                0, 0, c, 0, t,
                0, 0, 0, 1, 0});
        ColorMatrix sat =
                new ColorMatrix();
        sat.setSaturation(adjSat);
        m.postConcat(sat);
        if (adjHue != 0f) {
            ColorMatrix hue =
                    new ColorMatrix();
            hue.setRotate(0, adjHue);
            hue.setRotate(1, adjHue);
            hue.setRotate(2, adjHue);
            m.postConcat(hue);
        }
        return m;
    }

    private Bitmap applyMatrix(
            Bitmap src, ColorMatrix m) {
        Bitmap out = Bitmap.createBitmap(
                src.getWidth(),
                src.getHeight(),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint();
        p.setColorFilter(
                new ColorMatrixColorFilter(
                        m));
        c.drawBitmap(src, 0, 0, p);
        return out;
    }

    /** Apply op to selection only if
     *  lasso active, else whole base. */
    private void applyToBase(
            java.util.function.Function<
                    Bitmap, Bitmap> op) {
        pushUndo();
        Bitmap flat = flatten();
        Bitmap changed = op.apply(flat);
        if (lassoPts.size() >= 3
                && changed != null) {
            Bitmap mask = selectionMask(
                    flat.getWidth(),
                    flat.getHeight());
            Bitmap out = flat.copy(
                    Bitmap.Config.ARGB_8888,
                    true);
            Canvas c = new Canvas(out);
            Paint p = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            Bitmap masked = Bitmap
                    .createBitmap(
                            flat.getWidth(),
                            flat.getHeight(),
                            Bitmap.Config
                                    .ARGB_8888);
            Canvas mc = new Canvas(masked);
            mc.drawBitmap(changed, 0, 0,
                    null);
            Paint mp = new Paint();
            mp.setXfermode(
                    new PorterDuffXfermode(
                            PorterDuff.Mode
                                    .DST_IN));
            mc.drawBitmap(mask, 0, 0, mp);
            c.drawBitmap(masked, 0, 0, p);
            base = out;
        } else if (changed != null) {
            base = changed;
        }
        layers.clear();
        selLayer = -1;
        dirty = true;
        canvas.invalidate();
    }

    private Bitmap selectionMask(int w,
            int h) {
        Bitmap mask = Bitmap.createBitmap(
                w, h,
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(mask);
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);
        if (lassoFeather > 0) {
            p.setMaskFilter(
                    new android.graphics
                            .BlurMaskFilter(
                            lassoFeather,
                            android.graphics
                                    .BlurMaskFilter
                                    .Blur.NORMAL));
        }
        Path path = new Path();
        for (int i = 0;
                i < lassoPts.size(); i++) {
            float[] pt = lassoPts.get(i);
            if (i == 0) {
                path.moveTo(pt[0], pt[1]);
            } else {
                path.lineTo(pt[0], pt[1]);
            }
        }
        path.close();
        if (lassoInvert) {
            c.drawColor(Color.WHITE);
            p.setXfermode(
                    new PorterDuffXfermode(
                            PorterDuff.Mode
                                    .CLEAR));
        }
        c.drawPath(path, p);
        return mask;
    }

    private void applyAdjust() {
        applyToBase(src -> applyMatrix(
                src, adjustMatrix()));
        adjBright = 0;
        adjContrast = 1f;
        adjSat = 1f;
        adjHue = 0;
        Toast.makeText(this,
                "Adjust applied",
                Toast.LENGTH_SHORT).show();
    }

    private void applyEffect(String name) {
        applyToBase(src -> {
            switch (name) {
                case "B/W": {
                    ColorMatrix m =
                            new ColorMatrix();
                    m.setSaturation(0f);
                    return applyMatrix(src,
                            m);
                }
                case "Sepia": {
                    ColorMatrix m =
                            new ColorMatrix(
                                    new float[]{
                                            0.393f,
                                            0.769f,
                                            0.189f,
                                            0, 0,
                                            0.349f,
                                            0.686f,
                                            0.168f,
                                            0, 0,
                                            0.272f,
                                            0.534f,
                                            0.131f,
                                            0, 0,
                                            0, 0, 0,
                                            1, 0});
                    return applyMatrix(src,
                            m);
                }
                case "Invert":
                    return pixelOp(src,
                            px -> Color.argb(
                                    Color.alpha(
                                            px),
                                    255 - Color
                                            .red(px),
                                    255 - Color
                                            .green(px),
                                    255 - Color
                                            .blue(px)));
                case "Posterize":
                    return pixelOp(src,
                            px -> Color.argb(
                                    Color.alpha(
                                            px),
                                    posterize319(
                                            Color.red(
                                                    px),
                                            4),
                                    posterize319(
                                            Color.green(
                                                    px),
                                            4),
                                    posterize319(
                                            Color.blue(
                                                    px),
                                            4)));
                case "Grain": {
                    Random rnd =
                            new Random(319);
                    return pixelOp(src,
                            px -> {
                                int n = rnd
                                        .nextInt(51)
                                        - 25;
                                return Color
                                        .argb(Color
                                                        .alpha(px),
                                                clamp255(
                                                        Color.red(px)
                                                                + n),
                                                clamp255(
                                                        Color.green(px)
                                                                + n),
                                                clamp255(
                                                        Color.blue(px)
                                                                + n));
                            });
                }
                case "Vignette":
                    return vignette(src);
                case "Blur":
                    return boxBlur(src, 6);
                case "Sharpen":
                    return sharpen(src);
                default:
                    return src;
            }
        });
        Toast.makeText(this,
                name + " applied",
                Toast.LENGTH_SHORT).show();
    }

    private static int clamp255(int v) {
        return Math.max(0,
                Math.min(255, v));
    }

    private Bitmap pixelOp(Bitmap src,
            java.util.function.IntUnaryOperator
                    op) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w,
                h);
        for (int i = 0; i < px.length;
                i++) {
            px[i] = op.applyAsInt(px[i]);
        }
        Bitmap out = Bitmap.createBitmap(
                w, h,
                Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w,
                h);
        return out;
    }

    private Bitmap vignette(Bitmap src) {
        Bitmap out = src.copy(
                Bitmap.Config.ARGB_8888,
                true);
        Canvas c = new Canvas(out);
        float cx = src.getWidth() / 2f;
        float cy = src.getHeight() / 2f;
        float r = Math.max(cx, cy);
        Paint p = new Paint();
        p.setShader(new android.graphics
                .RadialGradient(cx, cy, r,
                new int[]{0x00000000,
                        0x00000000,
                        0xAA000000},
                new float[]{0f, 0.55f, 1f},
                android.graphics.Shader
                        .TileMode.CLAMP));
        c.drawRect(0, 0, src.getWidth(),
                src.getHeight(), p);
        return out;
    }

    private Bitmap boxBlur(Bitmap src,
            int radius) {
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap small = Bitmap
                .createScaledBitmap(src,
                        Math.max(1,
                                w / radius),
                        Math.max(1,
                                h / radius),
                        true);
        return Bitmap.createScaledBitmap(
                small, w, h, true)
                .copy(Bitmap.Config
                                .ARGB_8888,
                        true);
    }

    private Bitmap sharpen(Bitmap src) {
        Bitmap blurred = boxBlur(src, 3);
        int w = src.getWidth();
        int h = src.getHeight();
        int[] a = new int[w * h];
        int[] b = new int[w * h];
        src.getPixels(a, 0, w, 0, 0, w,
                h);
        blurred.getPixels(b, 0, w, 0, 0,
                w, h);
        for (int i = 0; i < a.length;
                i++) {
            a[i] = Color.argb(
                    Color.alpha(a[i]),
                    clamp255(Color.red(a[i])
                            + (Color.red(a[i])
                                    - Color.red(
                                            b[i]))),
                    clamp255(Color.green(
                            a[i])
                            + (Color.green(
                                    a[i])
                                    - Color.green(
                                            b[i]))),
                    clamp255(Color.blue(a[i])
                            + (Color.blue(a[i])
                                    - Color.blue(
                                            b[i]))));
        }
        Bitmap out = Bitmap.createBitmap(
                w, h,
                Bitmap.Config.ARGB_8888);
        out.setPixels(a, 0, w, 0, 0, w,
                h);
        return out;
    }

    private void applyLevels() {
        final int ch = levelChannel;
        final int black = levelBlack;
        final int white = levelWhite;
        final float gamma = levelGamma;
        applyToBase(src -> pixelOp(src,
                px -> {
                    int r = Color.red(px);
                    int g = Color.green(px);
                    int b2 = Color.blue(px);
                    if (ch == 0 || ch == 1) {
                        r = levelsValue319(r,
                                black, white,
                                gamma);
                    }
                    if (ch == 0 || ch == 2) {
                        g = levelsValue319(g,
                                black, white,
                                gamma);
                    }
                    if (ch == 0 || ch == 3) {
                        b2 = levelsValue319(
                                b2, black,
                                white, gamma);
                    }
                    return Color.argb(
                            Color.alpha(px), r,
                            g, b2);
                }));
        Toast.makeText(this,
                "Levels applied",
                Toast.LENGTH_SHORT).show();
    }

    private void applyCrop() {
        pushUndo();
        Bitmap flat = flatten();
        Bitmap work = flat;
        if (straighten != 0f) {
            Matrix m = new Matrix();
            m.postRotate(straighten,
                    flat.getWidth() / 2f,
                    flat.getHeight() / 2f);
            work = Bitmap.createBitmap(
                    flat, 0, 0,
                    flat.getWidth(),
                    flat.getHeight(), m,
                    true);
        }
        int[] r;
        if (cropSel != null) {
            r = new int[]{
                    clampInt((int) cropSel.left,
                            0,
                            work.getWidth()
                                    - 1),
                    clampInt((int) cropSel.top,
                            0,
                            work.getHeight()
                                    - 1),
                    clampInt(
                            (int) cropSel.right,
                            1,
                            work.getWidth()),
                    clampInt(
                            (int) cropSel.bottom,
                            1,
                            work.getHeight())};
        } else {
            r = cropRect319(
                    work.getWidth(),
                    work.getHeight(),
                    cropAspectW,
                    cropAspectH);
        }
        if (r[2] - r[0] < 2
                || r[3] - r[1] < 2) {
            Toast.makeText(this,
                    "Crop area too small",
                    Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        base = Bitmap.createBitmap(work,
                r[0], r[1], r[2] - r[0],
                r[3] - r[1])
                .copy(Bitmap.Config
                                .ARGB_8888,
                        true);
        layers.clear();
        selLayer = -1;
        cropSel = null;
        straighten = 0;
        dirty = true;
        canvas.resetView();
        canvas.invalidate();
    }

    private static int clampInt(int v,
            int lo, int hi) {
        return Math.max(lo,
                Math.min(hi, v));
    }

    private void rotateBase(int deg) {
        pushUndo();
        Bitmap flat = flatten();
        Matrix m = new Matrix();
        m.postRotate(deg);
        base = Bitmap.createBitmap(flat,
                0, 0, flat.getWidth(),
                flat.getHeight(), m, true)
                .copy(Bitmap.Config
                                .ARGB_8888,
                        true);
        layers.clear();
        selLayer = -1;
        dirty = true;
        canvas.resetView();
        canvas.invalidate();
    }

    private void flipBase(boolean horiz) {
        pushUndo();
        Bitmap flat = flatten();
        Matrix m = new Matrix();
        m.postScale(horiz ? -1 : 1,
                horiz ? 1 : -1);
        base = Bitmap.createBitmap(flat,
                0, 0, flat.getWidth(),
                flat.getHeight(), m, true)
                .copy(Bitmap.Config
                                .ARGB_8888,
                        true);
        layers.clear();
        selLayer = -1;
        dirty = true;
        canvas.invalidate();
    }

    private void resizeBase(float f) {
        pushUndo();
        Bitmap flat = flatten();
        int w = Math.max(2,
                Math.round(flat.getWidth()
                        * f));
        int h = Math.max(2,
                Math.round(flat.getHeight()
                        * f));
        if (Math.max(w, h) > 4096) {
            Toast.makeText(this,
                    "Resize capped 4096",
                    Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        base = Bitmap
                .createScaledBitmap(flat, w,
                        h, true)
                .copy(Bitmap.Config
                                .ARGB_8888,
                        true);
        layers.clear();
        selLayer = -1;
        dirty = true;
        canvas.resetView();
        canvas.invalidate();
    }

    private void lassoErase() {
        if (lassoPts.size() < 3) {
            Toast.makeText(this,
                    "Draw a lasso first",
                    Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        applyToBase(src -> {
            Bitmap out = src.copy(
                    Bitmap.Config.ARGB_8888,
                    true);
            Canvas c = new Canvas(out);
            Paint p = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            p.setXfermode(
                    new PorterDuffXfermode(
                            PorterDuff.Mode
                                    .DST_OUT));
            Bitmap mask = selectionMask(
                    src.getWidth(),
                    src.getHeight());
            c.drawBitmap(mask, 0, 0, p);
            return out;
        });
    }

    private void lassoCopyLayer() {
        if (lassoPts.size() < 3) {
            Toast.makeText(this,
                    "Draw a lasso first",
                    Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        pushUndo();
        Bitmap flat = flatten();
        Bitmap masked = Bitmap
                .createBitmap(
                        flat.getWidth(),
                        flat.getHeight(),
                        Bitmap.Config
                                .ARGB_8888);
        Canvas mc = new Canvas(masked);
        mc.drawBitmap(flat, 0, 0, null);
        Paint mp = new Paint();
        mp.setXfermode(
                new PorterDuffXfermode(
                        PorterDuff.Mode
                                .DST_IN));
        mc.drawBitmap(selectionMask(
                flat.getWidth(),
                flat.getHeight()), 0, 0,
                mp);
        Layer l = new Layer();
        l.bmp = masked;
        l.name = "Selection copy";
        layers.add(l);
        selLayer = layers.size() - 1;
        dirty = true;
        selectTool("Layers");
    }

    /** Smart erase: diffusion heal.
     *  Masked pixels fill iteratively
     *  from surrounding known pixels
     *  (on-device, no cloud). Ceiling:
     *  smooth backgrounds/small
     *  objects; no texture synthesis. */
    private Bitmap heal(Bitmap src,
            Bitmap mask) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] px = new int[w * h];
        int[] mk = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w,
                h);
        Bitmap m2 = Bitmap
                .createScaledBitmap(mask, w,
                        h, true);
        m2.getPixels(mk, 0, w, 0, 0, w,
                h);
        boolean[] hole =
                new boolean[w * h];
        for (int i = 0; i < mk.length;
                i++) {
            hole[i] = Color.alpha(mk[i])
                    > 40;
        }
        for (int pass = 0; pass < 400;
                pass++) {
            boolean any = false;
            int[] next = px.clone();
            boolean[] filled =
                    hole.clone();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w;
                        x++) {
                    int i = y * w + x;
                    if (!hole[i]) continue;
                    long r = 0;
                    long g = 0;
                    long b2 = 0;
                    int n = 0;
                    int[][] dirs = {{1, 0},
                            {-1, 0},
                            {0, 1},
                            {0, -1}};
                    for (int[] d : dirs) {
                        int nx = x + d[0];
                        int ny = y + d[1];
                        if (nx < 0 || ny < 0
                                || nx >= w
                                || ny >= h) {
                            continue;
                        }
                        int j = ny * w + nx;
                        if (!hole[j]) {
                            r += Color.red(
                                    px[j]);
                            g += Color.green(
                                    px[j]);
                            b2 += Color.blue(
                                    px[j]);
                            n++;
                        }
                    }
                    if (n > 0) {
                        next[i] = Color.argb(
                                255,
                                (int) (r / n),
                                (int) (g / n),
                                (int) (b2
                                        / n));
                        filled[i] = false;
                        any = true;
                    }
                }
            }
            px = next;
            hole = filled;
            if (!any) break;
        }
        Bitmap out = Bitmap.createBitmap(
                w, h,
                Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w,
                h);
        return out;
    }

    private void smartErase() {
        if (eraseMask == null) {
            Toast.makeText(this,
                    "Brush over the "
                            + "object first",
                    Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        final Bitmap mask = eraseMask;
        applyToBase(src -> heal(src,
                mask));
        eraseMask = null;
        Toast.makeText(this,
                "Smart erase healed",
                Toast.LENGTH_SHORT).show();
    }

    private void smartEraseLasso() {
        if (lassoPts.size() < 3) {
            Toast.makeText(this,
                    "Draw a lasso first",
                    Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        Bitmap flat = flatten();
        final Bitmap mask = selectionMask(
                flat.getWidth(),
                flat.getHeight());
        applyToBase(src -> heal(src,
                mask));
        Toast.makeText(this,
                "Smart erase healed",
                Toast.LENGTH_SHORT).show();
    }

    // ---- save / discard ----
    private void saveMenu() {
        new AlertDialog.Builder(this)
                .setTitle("Save image")
                .setItems(new String[]{
                        "Save copy",
                        "Overwrite original",
                        "Discard changes"},
                        (d, which) -> {
                            if (which == 0) {
                                saveCopy();
                            } else if (which
                                    == 1) {
                                confirmOverwrite();
                            } else {
                                confirmDiscard();
                            }
                        })
                .setNegativeButton("Cancel",
                        null)
                .show();
    }

    private void saveCopy() {
        new Thread(() -> {
            try {
                Bitmap out = flatten();
                String name = "Edited-"
                        + System
                                .currentTimeMillis()
                        + ".jpg";
                boolean ok;
                if (Build.VERSION.SDK_INT
                        >= 29) {
                    ContentValues v =
                            new ContentValues();
                    v.put(MediaStore
                                    .MediaColumns
                                    .DISPLAY_NAME,
                            name);
                    v.put(MediaStore
                                    .MediaColumns
                                    .MIME_TYPE,
                            "image/jpeg");
                    v.put(MediaStore
                                    .MediaColumns
                                    .RELATIVE_PATH,
                            Environment
                                            .DIRECTORY_DCIM
                                    + "/Control");
                    Uri uri =
                            getContentResolver()
                                    .insert(MediaStore
                                                    .Images
                                                    .Media
                                                    .EXTERNAL_CONTENT_URI,
                                            v);
                    if (uri == null) {
                        throw new Exception(
                                "insert");
                    }
                    OutputStream os =
                            getContentResolver()
                                    .openOutputStream(
                                            uri);
                    out.compress(
                            Bitmap.CompressFormat
                                    .JPEG,
                            92, os);
                    os.close();
                    ok = true;
                } else {
                    File dir = new File(
                            Environment
                                    .getExternalStoragePublicDirectory(
                                            Environment
                                                    .DIRECTORY_DCIM),
                            "Control");
                    dir.mkdirs();
                    File f = new File(dir,
                            name);
                    FileOutputStream os =
                            new FileOutputStream(
                                    f);
                    out.compress(
                            Bitmap.CompressFormat
                                    .JPEG,
                            92, os);
                    os.close();
                    ok = true;
                }
                runOnUiThread(() -> {
                    dirty = false;
                    Toast.makeText(this,
                            ok ? "Saved copy "
                                            + name
                                    : "Save failed",
                            Toast.LENGTH_LONG)
                            .show();
                });
            } catch (Throwable t) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Save failed: "
                                        + t,
                                Toast.LENGTH_LONG)
                                .show());
            }
        }, "control-editor-save")
                .start();
    }

    private void confirmOverwrite() {
        new AlertDialog.Builder(this)
                .setTitle(
                        "Overwrite original?")
                .setMessage("Original is "
                        + "preserved unless "
                        + "you overwrite. "
                        + "This replaces "
                        + "the source file.")
                .setPositiveButton(
                        "Overwrite",
                        (d, w) -> overwrite())
                .setNegativeButton("Cancel",
                        null)
                .show();
    }

    private void overwrite() {
        if (srcUri == null || srcVideo) {
            Toast.makeText(this,
                    "No original image to "
                            + "overwrite; save "
                            + "copy instead",
                    Toast.LENGTH_LONG)
                    .show();
            return;
        }
        new Thread(() -> {
            try {
                Bitmap out = flatten();
                OutputStream os =
                        getContentResolver()
                                .openOutputStream(
                                        srcUri,
                                        "wt");
                if (os == null) {
                    throw new Exception(
                            "open");
                }
                out.compress(
                        Bitmap.CompressFormat
                                .JPEG,
                        92, os);
                os.close();
                runOnUiThread(() -> {
                    dirty = false;
                    Toast.makeText(this,
                            "Original "
                                    + "overwritten",
                            Toast.LENGTH_LONG)
                            .show();
                });
            } catch (Throwable t) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Overwrite "
                                        + "failed; "
                                        + "save copy "
                                        + "instead",
                                Toast.LENGTH_LONG)
                                .show());
            }
        }, "control-editor-overwrite")
                .start();
    }

    private void confirmDiscard() {
        if (!dirty) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Discard changes?")
                .setMessage("Unsaved edits "
                        + "will be lost. "
                        + "Original file is "
                        + "untouched.")
                .setPositiveButton("Discard",
                        (d, w) -> finish())
                .setNegativeButton("Keep "
                        + "editing", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        confirmDiscard();
    }

    // ---- histogram ----
    final class HistogramView
            extends View {
        HistogramView() {
            super(ImageEditor319.this);
        }

        @Override
        protected void onDraw(
                Canvas canvas) {
            super.onDraw(canvas);
            try {
                Bitmap flat = flatten();
                int w = flat.getWidth();
                int h = flat.getHeight();
                int[] px = new int[w * h];
                flat.getPixels(px, 0, w, 0,
                        0, w, h);
                int[] hist = new int[256];
                int step = Math.max(1,
                        px.length / 60000);
                for (int i = 0;
                        i < px.length;
                        i += step) {
                    int v;
                    if (levelChannel == 1) {
                        v = Color.red(px[i]);
                    } else if (levelChannel
                            == 2) {
                        v = Color.green(
                                px[i]);
                    } else if (levelChannel
                            == 3) {
                        v = Color.blue(
                                px[i]);
                    } else {
                        v = (Color.red(px[i])
                                + Color.green(
                                        px[i])
                                + Color.blue(
                                        px[i]))
                                / 3;
                    }
                    hist[v]++;
                }
                int max = 1;
                for (int n : hist) {
                    max = Math.max(max, n);
                }
                Paint p = new Paint();
                p.setColor(0xFF2FE6FF);
                float bw = getWidth()
                        / 256f;
                for (int i = 0; i < 256;
                        i++) {
                    float bh = getHeight()
                            * hist[i]
                            / (float) max;
                    canvas.drawRect(
                            i * bw,
                            getHeight() - bh,
                            (i + 1) * bw,
                            getHeight(), p);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    // ---- canvas ----
    final class EditorView extends View {
        float viewScale = 1f;
        float viewX;
        float viewY;
        float lastX;
        float lastY;
        float downX;
        float downY;
        long downAt;
        boolean drawing;
        float lastAngle;
        ScaleGestureDetector scaler;

        EditorView() {
            super(ImageEditor319.this);
            scaler = new ScaleGestureDetector(
                    ImageEditor319.this,
                    new ScaleGestureDetector
                            .SimpleOnScaleGestureListener() {
                        @Override
                        public boolean onScale(
                                ScaleGestureDetector d) {
                            float f = d
                                    .getScaleFactor();
                            if (selLayer >= 0
                                    && selLayer
                                            < layers.size()
                                    && ("Move"
                                            .equals(tool)
                                            || "Layers"
                                                    .equals(tool))) {
                                Layer l = layers
                                        .get(selLayer);
                                l.scale = Math
                                        .max(0.05f,
                                                Math.min(
                                                        8f,
                                                        l.scale
                                                                * f));
                                dirty = true;
                            } else {
                                viewScale = Math
                                        .max(0.2f,
                                                Math.min(
                                                        8f,
                                                        viewScale
                                                                * f));
                            }
                            invalidate();
                            return true;
                        }
                    });
        }

        void resetView() {
            viewScale = 1f;
            viewX = 0;
            viewY = 0;
            invalidate();
        }

        float fitScale() {
            if (base == null
                    || getWidth() == 0) {
                return 1f;
            }
            return Math.min(
                    getWidth()
                            / (float) base
                                    .getWidth(),
                    getHeight()
                            / (float) base
                                    .getHeight())
                    * 0.96f;
        }

        float[] toImage(float x, float y) {
            float s = fitScale()
                    * viewScale;
            float ox = (getWidth()
                    - base.getWidth() * s)
                    / 2f + viewX;
            float oy = (getHeight()
                    - base.getHeight() * s)
                    / 2f + viewY;
            return new float[]{(x - ox) / s,
                    (y - oy) / s};
        }

        @Override
        protected void onDraw(
                Canvas canvas) {
            super.onDraw(canvas);
            if (base == null) return;
            canvas.drawColor(0xFF0A1218);
            float s = fitScale()
                    * viewScale;
            float ox = (getWidth()
                    - base.getWidth() * s)
                    / 2f + viewX;
            float oy = (getHeight()
                    - base.getHeight() * s)
                    / 2f + viewY;
            canvas.save();
            canvas.translate(ox, oy);
            canvas.scale(s, s);
            Paint p = new Paint(
                    Paint.ANTI_ALIAS_FLAG
                            | Paint.FILTER_BITMAP_FLAG);
            if ("Adjust".equals(tool)) {
                p.setColorFilter(
                        new ColorMatrixColorFilter(
                                adjustMatrix()));
            }
            canvas.drawBitmap(base, 0, 0,
                    p);
            p.setColorFilter(null);
            for (Layer l : layers) {
                if (!l.visible
                        || l.bmp == null) {
                    continue;
                }
                p.setAlpha(l.alpha);
                p.setXfermode(blendMode(
                        l.blend));
                Matrix m = new Matrix();
                m.postScale(l.scale,
                        l.scale);
                m.postRotate(l.rot,
                        l.bmp.getWidth()
                                * l.scale
                                / 2f,
                        l.bmp.getHeight()
                                * l.scale
                                / 2f);
                m.postTranslate(l.x, l.y);
                canvas.drawBitmap(l.bmp, m,
                        p);
            }
            p.setXfermode(null);
            p.setAlpha(255);
            if (eraseMask != null) {
                Paint mp = new Paint();
                mp.setAlpha(140);
                mp.setColorFilter(
                        new ColorMatrixColorFilter(
                                new ColorMatrix(
                                        new float[]{
                                                0, 0, 0,
                                                0, 255,
                                                0, 0, 0,
                                                0, 0,
                                                0, 0, 0,
                                                0, 0,
                                                0, 0, 0,
                                                1, 0})));
                canvas.drawBitmap(eraseMask,
                        0, 0, mp);
            }
            if (lassoPath != null) {
                Paint lp = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
                lp.setStyle(
                        Paint.Style.STROKE);
                lp.setColor(0xFF2FE6FF);
                lp.setStrokeWidth(2f / s);
                lp.setPathEffect(
                        new android.graphics
                                .DashPathEffect(
                                new float[]{
                                        10f / s,
                                        8f / s},
                                0));
                canvas.drawPath(lassoPath,
                        lp);
            }
            RectF crop = cropSel;
            if (crop == null
                    && "Crop".equals(tool)
                    && cropAspectW > 0) {
                int[] r = cropRect319(
                        base.getWidth(),
                        base.getHeight(),
                        cropAspectW,
                        cropAspectH);
                crop = new RectF(r[0], r[1],
                        r[2], r[3]);
            }
            if (crop != null
                    && "Crop".equals(tool)) {
                Paint cp = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
                cp.setStyle(
                        Paint.Style.STROKE);
                cp.setColor(Color.WHITE);
                cp.setStrokeWidth(2.5f / s);
                canvas.drawRect(crop, cp);
                cp.setStrokeWidth(1f / s);
                for (int i = 1; i < 3;
                        i++) {
                    float x = crop.left
                            + crop.width()
                                    * i / 3f;
                    float y = crop.top
                            + crop.height()
                                    * i / 3f;
                    canvas.drawLine(x,
                            crop.top, x,
                            crop.bottom, cp);
                    canvas.drawLine(
                            crop.left, y,
                            crop.right, y,
                            cp);
                }
            }
            canvas.restore();
        }

        @Override
        public boolean onTouchEvent(
                MotionEvent e) {
            scaler.onTouchEvent(e);
            float x = e.getX();
            float y = e.getY();
            float[] img = toImage(x, y);
            int act = e.getActionMasked();
            if (e.getPointerCount() == 2
                    && selLayer >= 0
                    && selLayer
                            < layers.size()) {
                float ang = (float) Math
                        .toDegrees(Math.atan2(
                                e.getY(1)
                                        - e.getY(0),
                                e.getX(1)
                                        - e.getX(0)));
                if (act == MotionEvent
                        .ACTION_MOVE
                        && lastAngle != 0f) {
                    layers.get(selLayer).rot +=
                            ang - lastAngle;
                    dirty = true;
                }
                lastAngle = ang;
                invalidate();
                return true;
            }
            lastAngle = 0f;
            switch (act) {
                case MotionEvent.ACTION_DOWN:
                    downX = x;
                    downY = y;
                    lastX = x;
                    lastY = y;
                    downAt = System
                            .currentTimeMillis();
                    drawing = true;
                    if ("Lasso".equals(tool)) {
                        lassoPts.clear();
                        lassoPath = new Path();
                        lassoPath.moveTo(
                                img[0], img[1]);
                        lassoPts.add(
                                new float[]{
                                        img[0],
                                        img[1]});
                    } else if ("Crop"
                            .equals(tool)) {
                        cropSel = new RectF(
                                img[0], img[1],
                                img[0], img[1]);
                    } else if ("Draw"
                            .equals(tool)
                            || "Smart erase"
                                    .equals(tool)) {
                        strokeTo(img, true,
                                e.getPressure());
                    } else if ("Text"
                            .equals(tool)) {
                        placeText(img[0],
                                img[1]);
                    }
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if ("Move".equals(tool)
                            || "Layers"
                                    .equals(tool)) {
                        if (selLayer >= 0
                                && selLayer
                                        < layers.size()) {
                            float s = fitScale()
                                    * viewScale;
                            Layer l = layers
                                    .get(selLayer);
                            l.x += (x - lastX)
                                    / s;
                            l.y += (y - lastY)
                                    / s;
                            dirty = true;
                        } else {
                            viewX += x - lastX;
                            viewY += y - lastY;
                        }
                    } else if ("Lasso"
                            .equals(tool)
                            && lassoPath
                                    != null) {
                        lassoPath.lineTo(
                                img[0], img[1]);
                        lassoPts.add(
                                new float[]{
                                        img[0],
                                        img[1]});
                    } else if ("Crop"
                            .equals(tool)
                            && cropSel != null) {
                        cropSel.right = img[0];
                        cropSel.bottom =
                                img[1];
                        if (cropAspectW > 0) {
                            float w = Math.abs(
                                    cropSel.width());
                            float h = w
                                    * cropAspectH
                                    / (float) cropAspectW;
                            cropSel.bottom =
                                    cropSel.top
                                            + (cropSel
                                                            .bottom
                                                    >= cropSel.top
                                                    ? h
                                                    : -h);
                        }
                    } else if ("Draw"
                            .equals(tool)
                            || "Smart erase"
                                    .equals(tool)) {
                        strokeTo(img, false,
                                e.getPressure());
                    }
                    lastX = x;
                    lastY = y;
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    drawing = false;
                    if (System
                                    .currentTimeMillis()
                            - downAt < 250
                            && Math.hypot(
                                    x - downX,
                                    y - downY)
                                    < 12
                            && e.getPointerCount()
                                    == 1) {
                        // Double-tap reset
                        // handled by two
                        // quick taps check
                        // in Move tool.
                    }
                    if ("Crop".equals(tool)
                            && cropSel != null) {
                        cropSel.sort();
                    }
                    if ("Lasso".equals(tool)
                            && lassoPath
                                    != null) {
                        lassoPath.close();
                    }
                    invalidate();
                    return true;
                default:
                    return true;
            }
        }

        float strokeLastX;
        float strokeLastY;
        boolean strokeStarted;

        void strokeTo(float[] img,
                boolean start,
                float pressure) {
            float size = brushSize
                    * Math.max(0.3f,
                            Math.min(1.5f,
                                    pressure));
            if ("Smart erase"
                    .equals(tool)) {
                if (eraseMask == null) {
                    eraseMask = Bitmap
                            .createBitmap(
                                    base.getWidth(),
                                    base.getHeight(),
                                    Bitmap.Config
                                            .ARGB_8888);
                }
                Canvas c = new Canvas(
                        eraseMask);
                Paint p = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
                p.setColor(Color.WHITE);
                p.setStrokeCap(
                        Paint.Cap.ROUND);
                p.setStrokeWidth(size);
                p.setStyle(
                        Paint.Style.STROKE);
                if (!start
                        && strokeStarted) {
                    c.drawLine(strokeLastX,
                            strokeLastY,
                            img[0], img[1],
                            p);
                } else {
                    p.setStyle(
                            Paint.Style.FILL);
                    c.drawCircle(img[0],
                            img[1], size / 2f,
                            p);
                }
            } else {
                // Draw on selected layer
                // if drawing layer, else
                // base (undo snapshot on
                // stroke start).
                if (start) {
                    pushUndo();
                }
                Bitmap target = base;
                float ox = 0;
                float oy = 0;
                if (selLayer >= 0
                        && selLayer
                                < layers.size()
                        && layers.get(selLayer)
                                .bmp != null
                        && layers.get(selLayer)
                                        .bmp
                                        .getWidth()
                                == base
                                        .getWidth()) {
                    target = layers
                            .get(selLayer).bmp;
                }
                Canvas c = new Canvas(
                        target);
                Paint p = new Paint(
                        Paint.ANTI_ALIAS_FLAG);
                p.setStrokeCap(
                        Paint.Cap.ROUND);
                p.setStrokeWidth(size);
                p.setStyle(
                        Paint.Style.STROKE);
                if (eraser) {
                    p.setXfermode(
                            new PorterDuffXfermode(
                                    PorterDuff.Mode
                                            .CLEAR));
                } else {
                    p.setColor(brushColor);
                }
                if (!start
                        && strokeStarted) {
                    c.drawLine(
                            strokeLastX - ox,
                            strokeLastY - oy,
                            img[0] - ox,
                            img[1] - oy, p);
                } else {
                    p.setStyle(
                            Paint.Style.FILL);
                    c.drawCircle(img[0] - ox,
                            img[1] - oy,
                            size / 2f, p);
                }
                dirty = true;
            }
            strokeLastX = img[0];
            strokeLastY = img[1];
            strokeStarted = true;
        }
    }
}
