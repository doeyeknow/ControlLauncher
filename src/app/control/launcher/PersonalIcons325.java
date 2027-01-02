package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 3.325 personal-build icon pack (Tim:
 * "Use edited site icons only in my
 * personal build with credits").
 *
 * Edited macOSicons.com artwork lives
 * ONLY in assets/personal-icons/ in
 * Tim's personal APK. That directory is
 * gitignored and must never be committed,
 * pushed, or included in a public /
 * shipping build. Shipping builds omit
 * the pack and every road here falls
 * back to the original recreated icons
 * (CustomIcons291 / FinderPlugin325
 * line icons). Credits: About ->
 * Credits -> Icons section lists
 * macOSicons.com and each creator/icon.
 */
public final class PersonalIcons325 {

    private PersonalIcons325() {
    }

    public static final String MARKER =
            "personal-icons-3.325";
    public static final String MARKER_326 =
            "main-ring-repair-3.326";
    public static final String MARKER_327 =
            "mac-icon-pack-theme-3.327";
    /** Themes -> Menu icon pack id for the
     *  Mac personal pack (3.327). */
    public static final String PACK_ID = "mac";

    private static final Map<String, Bitmap> cache =
            new HashMap<>();
    private static final Map<String, Bitmap> roundCache =
            new HashMap<>();
    private static final Map<String, String> slugCache =
            new HashMap<>();
    private static final Paint drawPaint = new Paint(
            Paint.ANTI_ALIAS_FLAG
                    | Paint.FILTER_BITMAP_FLAG);
    private static final Path drawClip = new Path();
    private static final RectF drawRect = new RectF();
    private static Boolean present;

    // 3.347 OOM repair: trim eviction.
    public static int cacheSize356() {
        return cache.size() + roundCache.size();
    }
    public static void clearCache347() {
        cache.clear();
        roundCache.clear();
        slugCache.clear();
    }

    /** Personal pack present in this APK? */
    public static boolean present(Context ctx) {
        if (present != null) return present;
        try {
            String[] names = ctx.getAssets()
                    .list("personal-icons");
            present = names != null
                    && names.length > 0;
        } catch (Throwable t) {
            present = false;
        }
        return present;
    }

    /** 3.327: Mac pack applies only when
     *  selected in Themes (Menu icon pack)
     *  AND the Custom icons module is ON.
     *  Any other pack = Control original
     *  recreated icons everywhere. Credits
     *  stay listed whenever the pack is
     *  present in the APK, selected or not. */
    public static boolean selected(Context ctx) {
        return ctx != null && present(ctx)
                && CustomIcons291.enabled(ctx)
                && PACK_ID.equals(
                        IconPacks.menuPackId(ctx));
    }

    /** Map any catalog key / label / Finder
     *  kind to a personal-pack slug, or null
     *  when no edited site icon is assigned
     *  (original recreated icon is used). */
    static String slugFor(String key) {
        if (key == null) return null;
        String cached = slugCache.get(key);
        if (cached != null) {
            return cached.isEmpty() ? null : cached;
        }
        String slug = slugForUncached326(key);
        if (slugCache.size() > 512) slugCache.clear();
        slugCache.put(key, slug == null ? "" : slug);
        return slug;
    }

    private static String slugForUncached326(String key) {
        String k = key.trim().toLowerCase(Locale.US);
        if (k.isEmpty()) return null;
        // Finder/Settings catalog keys carry a surface
        // prefix; match the final segment exactly so
        // e.g. finder/message-file and ring labels that
        // merely contain a word keep original icons.
        int slash = k.lastIndexOf('/');
        String last = slash >= 0 ? k.substring(slash + 1) : k;
        switch (last) {
            case "home": return "home";
            case "browser": case "web": return "browser";
            case "walkie": case "radio": return "walkie";
            case "apps": case "applications":
                return "applications";
            case "activity": return "activity";
            case "connections": case "connection":
            case "network": case "wifi":
            case "vpn": case "bluetooth":
            case "mesh": case "hotspot":
                return "connections";
            case "location": case "maps": case "map":
                return "location";
            case "camera": return "camera";
            case "settings": case "gear": return "settings";
            case "wallet": return "wallet";
            case "files": case "finder": return "finder";
            case "messages": case "message": case "chat":
                return "messages";
            case "contacts": case "contact":
                return "contacts";
            case "dialer": case "phone": case "call":
                return "dialer";
            case "downloads": case "download":
                return "downloads";
            case "documents": case "document":
                return "documents";
            case "pictures": case "photos": case "image": case "dcim":
                return "pictures";
            case "music": return "music";
            case "movies": case "video": return "movies";
            case "recents": case "recent": return "recents";
            case "storage": case "internal storage":
                return "storage";
            case "decompiler": case "code":
                return "decompiler";
            default:
                break;
        }
        if (k.startsWith("finder/")) {
            if (last.contains("download")) return "downloads";
            if (last.contains("document")) return "documents";
            if (last.contains("picture") || last.contains("photo")) {
                return "pictures";
            }
            if (last.contains("music")) return "music";
            if (last.contains("movie") || last.contains("video")) {
                return "movies";
            }
            if (last.contains("storage")) return "storage";
            if (last.contains("home")) return "home";
            if (last.contains("recent")) return "recents";
        }
        return null;
    }

    public static Bitmap bitmap(Context ctx,
            String key) {
        return bitmap327(ctx, key, false);
    }

    private static Bitmap bitmap327(Context ctx,
            String key, boolean preview) {
        if (ctx == null || !present(ctx)
                || (!preview && !selected(ctx))) {
            return null;
        }
        String slug = slugFor(key);
        if (slug == null) return null;
        Bitmap cached = cache.get(slug);
        if (cached != null) return cached;
        try (InputStream in = ctx.getAssets()
                .open("personal-icons/"
                        + slug + ".png")) {
            BitmapFactory.Options opts =
                    new BitmapFactory.Options();
            // 512px pack art is drawn at ring/Finder
            // sizes; 256px halves memory and decode
            // cost while staying above display size.
            opts.inSampleSize = 2;
            Bitmap bmp = BitmapFactory
                    .decodeStream(in, null, opts);
            if (bmp != null) {
                if (cache.size() > 32) cache.clear();
                cache.put(slug, bmp);
            }
            return bmp;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Draw edited site icon round-clipped
     *  into the ring disc. The existing
     *  selected-only globe wireframe draws
     *  over it; unselected icons get no
     *  wireframe. False = use original. */
    public static boolean drawRound(Context ctx,
            Canvas canvas, String key,
            float cx, float cy, float size,
            int alpha) {
        return drawRound327(ctx, canvas, key,
                cx, cy, size, alpha, false);
    }

    private static boolean drawRound327(
            Context ctx, Canvas canvas,
            String key, float cx, float cy,
            float size, int alpha,
            boolean preview) {
        Bitmap bmp = bitmap327(ctx, key, preview);
        if (bmp == null || size <= 0f) return false;
        String slug = slugFor(key);
        // Pack art is a squircle inside transparent
        // corners. Drawing it at clip size left the
        // square visible inside the ring disc (Tim
        // 3.325). Scale artwork past the circular
        // clip so it fills edge-to-edge; 1.42x keeps
        // the central glyph in frame on every icon
        // in the pack (contact-sheet checked).
        float zoom = "storage".equals(slug) ? 1.62f : 1.42f;
        float half = size / 2f;
        float artHalf = half * zoom;
        drawPaint.setAlpha(alpha);
        int save = canvas.save();
        drawClip.reset();
        drawClip.addCircle(cx, cy, half,
                Path.Direction.CW);
        canvas.clipPath(drawClip);
        drawRect.set(cx - artHalf, cy - artHalf,
                cx + artHalf, cy + artHalf);
        canvas.drawBitmap(bmp, null, drawRect, drawPaint);
        canvas.restoreToCount(save);
        spectrumRim328(canvas, key, cx, cy,
                size, alpha, true);
        return true;
    }

    /** 3.328 Mac pack follows rainbow
     *  spectrum rules: spectrum hue by
     *  ring/Finder position (item-tied,
     *  spin-consistent) as rim + outer
     *  glow + faint harmonizing wash.
     *  Artwork stays recognizable. */
    private static void spectrumRim328(
            Canvas canvas, String key,
            float cx, float cy, float size,
            int alpha, boolean round) {
        int spectrum = HolographicIcons328
                .spectrumForKey(key);
        float half = size / 2f;
        Paint p = new Paint(
                Paint.ANTI_ALIAS_FLAG);
        // Harmonizing wash over artwork.
        p.setStyle(Paint.Style.FILL);
        p.setColor(HolographicIcons328
                .withAlpha(spectrum, 0x2E));
        if (round) {
            canvas.drawCircle(cx, cy, half, p);
        } else {
            drawRect.set(cx - half, cy - half,
                    cx + half, cy + half);
            canvas.drawRoundRect(drawRect,
                    half * 0.45f, half * 0.45f,
                    p);
        }
        // Spectrum rim + glow.
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f,
                size * 0.045f));
        p.setColor(spectrum);
        p.setAlpha(alpha);
        p.setShadowLayer(size * 0.07f, 0f, 0f,
                spectrum);
        float inset = p.getStrokeWidth() / 2f;
        if (round) {
            canvas.drawCircle(cx, cy,
                    half - inset, p);
        } else {
            drawRect.set(cx - half + inset,
                    cy - half + inset,
                    cx + half - inset,
                    cy + half - inset);
            canvas.drawRoundRect(drawRect,
                    half * 0.45f, half * 0.45f,
                    p);
        }
        p.clearShadowLayer();
    }

    /** Bitmap sized px, round-clipped, for
     *  Finder sidebar/tabs/settings rows.
     *  Null = original recreated icon. */
    /** Finder/sidebar/tab road (Tim 3.326):
     *  original uncropped square/squircle
     *  artwork, no circular mask. Ring uses
     *  drawRound full-bleed instead. */
    public static boolean drawOriginal(Context ctx,
            Canvas canvas, String key,
            float cx, float cy, float size,
            int alpha) {
        return drawOriginal327(ctx, canvas,
                key, cx, cy, size, alpha, false);
    }

    private static boolean drawOriginal327(
            Context ctx, Canvas canvas,
            String key, float cx, float cy,
            float size, int alpha,
            boolean preview) {
        Bitmap bmp = bitmap327(ctx, key, preview);
        if (bmp == null || size <= 0f) return false;
        float half = size / 2f;
        drawPaint.setAlpha(alpha);
        drawRect.set(cx - half, cy - half,
                cx + half, cy + half);
        canvas.drawBitmap(bmp, null, drawRect, drawPaint);
        spectrumRim328(canvas, key, cx, cy,
                size, alpha, false);
        return true;
    }

    public static Bitmap bitmapOriginal(Context ctx,
            String key, int px) {
        Bitmap bmp = bitmap(ctx, key);
        if (bmp == null || px <= 0) return null;
        String slug = slugFor(key);
        String cacheKey = "orig:" + slug + "@" + px;
        Bitmap cached = roundCache.get(cacheKey);
        if (cached != null) return cached;
        Bitmap out = Bitmap.createBitmap(px, px,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        drawOriginal327(ctx, canvas, key,
                px / 2f, px / 2f, px, 255, true);
        if (roundCache.size() > 128) roundCache.clear();
        roundCache.put(cacheKey, out);
        return out;
    }

    public static Bitmap bitmapRound(Context ctx,
            String key, int px) {
        String slug = slugFor(key);
        if (slug == null || px < 8) return null;
        String cacheKey = slug + "@" + px;
        Bitmap cached = roundCache.get(cacheKey);
        if (cached != null) return cached;
        Bitmap src = bitmap(ctx, key);
        if (src == null) return null;
        Bitmap out = Bitmap.createBitmap(px, px,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        drawRound327(ctx, canvas, key, px / 2f,
                px / 2f, px, 255, true);
        if (roundCache.size() > 128) roundCache.clear();
        roundCache.put(cacheKey, out);
        return out;
    }

    /** Themes preview: round Mac artwork
     *  whether or not Mac is selected. */
    public static Bitmap previewBitmap(
            Context ctx, String key, int px) {
        if (px < 8) return null;
        if (bitmap327(ctx, key, true) == null) {
            return null;
        }
        Bitmap out = Bitmap.createBitmap(px, px,
                Bitmap.Config.ARGB_8888);
        drawRound327(ctx, new Canvas(out), key,
                px / 2f, px / 2f, px, 255, true);
        return out;
    }

    /** Credits text: Maps + Icons sections.
     *  Icons lists macOSicons.com and each
     *  creator/icon/license from the
     *  personal pack manifest; shipping
     *  fallback credits original icons. */
    public static String creditsText(Context ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("Maps\n\n");
        sb.append(LocationPin287.mapCredits317());
        sb.append("\n\nIcons\n\n");
        if (!present(ctx)) {
            sb.append("Control's icons are "
                    + "original artwork created "
                    + "for Control Launcher.");
            return sb.toString();
        }
        sb.append("Personal build icon pack: "
                + "edited icons from "
                + "macOSicons.com "
                + "(https://macosicons.com), "
                + "used for personal "
                + "customization with creator "
                + "credits below. Icons remain "
                + "their creators' property; "
                + "not included in public / "
                + "shipping builds.\n");
        try (InputStream in = ctx.getAssets()
                .open("personal-icons/"
                        + "manifest.json")) {
            byte[] buf = new byte[65536];
            int n = in.read(buf);
            String json = new String(buf, 0,
                    Math.max(0, n), "UTF-8");
            JSONObject root = new JSONObject(json);
            JSONArray icons = root.optJSONArray(
                    "icons");
            if (icons != null) {
                for (int i = 0;
                        i < icons.length(); i++) {
                    JSONObject o = icons
                            .optJSONObject(i);
                    if (o == null) continue;
                    sb.append("\n• ")
                            .append(o.optString(
                                    "used_for",
                                    o.optString(
                                            "slug")))
                            .append(": ")
                            .append(o.optString(
                                    "title"))
                            .append(" by ")
                            .append(o.optString(
                                    "creator"))
                            .append(" — macOSicons.com");
                    String license = o.optString(
                            "license");
                    if (!license.isEmpty()) {
                        sb.append(" (")
                                .append(license)
                                .append(")");
                    }
                    String source = o.optString(
                            "source_url");
                    if (!source.isEmpty()) {
                        sb.append("\n  ")
                                .append(source);
                    }
                    sb.append("\n");
                }
            }
        } catch (Throwable t) {
            sb.append("\nIcon credits are in "
                    + "the personal icon pack "
                    + "manifest (macOSicons.com "
                    + "creators).");
        }
        return sb.toString();
    }

    /** About -> Credits screen: readable,
     *  searchable sections (Maps, Icons). */
    public static void showCredits(
            Activity activity) {
        LinearLayout col = new LinearLayout(
                activity);
        col.setOrientation(
                LinearLayout.VERTICAL);
        int pad = Math.round(16 * activity
                .getResources()
                .getDisplayMetrics().density);
        col.setPadding(pad, pad / 2, pad, 0);
        EditText search = new EditText(activity);
        search.setHint("Search credits");
        search.setSingleLine(true);
        col.addView(search);
        ScrollView scroll = new ScrollView(
                activity);
        TextView body = new TextView(activity);
        body.setTextSize(14f);
        body.setTextIsSelectable(true);
        final String full = creditsText(activity);
        body.setText(full);
        scroll.addView(body);
        col.addView(scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1f));
        search.addTextChangedListener(
                new TextWatcher() {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int a, int b,
                            int c) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int a, int b,
                            int c) {
                        String q = s == null ? ""
                                : s.toString()
                                        .trim()
                                        .toLowerCase(
                                                Locale.US);
                        if (q.isEmpty()) {
                            body.setText(full);
                            return;
                        }
                        StringBuilder out =
                                new StringBuilder();
                        for (String block : full
                                .split("\n\n")) {
                            if (block.toLowerCase(
                                    Locale.US)
                                    .contains(q)
                                    || block.startsWith(
                                            "Icons")
                                    || block.startsWith(
                                            "Maps")) {
                                out.append(block)
                                        .append("\n\n");
                            }
                        }
                        body.setText(out.length() == 0
                                ? "No credits match."
                                : out.toString());
                    }

                    @Override
                    public void afterTextChanged(
                            Editable e) {
                    }
                });
        new AlertDialog.Builder(activity)
                .setTitle("Credits")
                .setView(col)
                .setPositiveButton("Close", null)
                .show();
    }
}
