/* M1 provenance: exact-patch-java. Verbatim from patches/src/Surfaces289.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.289 (Tim): Settings / Messages / Finder
 * are first-class surfaces.
 *
 * - Each creates its own Recent entry:
 *   Settings = SettingsFinderActivity
 *   (Finder frame subclass, Settings tab)
 *   with its own taskAffinity;
 *   Finder = FileManagerActivity task;
 *   Messages = MessageRingActivity task
 *   (excludeFromRecents removed). One task
 *   per surface (singleTask), relaunch
 *   brings it front with state preserved.
 * - They appear in the favorite app chooser
 *   (Choose favorites) alongside installed
 *   apps; selecting stores a surface id in
 *   the existing favorites set (comma-joined
 *   Profile favorites, order preserved, ids
 *   contain no comma and cannot collide
 *   with a package name), home favorites
 *   grid renders icon+label, tap opens the
 *   surface task, deselect removes.
 */
public final class Surfaces289 {

    private Surfaces289() {
    }

    public static final String MARKER =
            "surfaces-recents-favorites-3.289";

    public static final String ID_SETTINGS =
            "control:surface:settings";
    public static final String ID_MESSAGES =
            "control:surface:messages";
    public static final String ID_FINDER =
            "control:surface:finder";
    // 3.294: Camera menu favorite surface
    // (home tap opens the camera submenu
    // ring; no own task/Recent entry --
    // the camera app owns its entry).
    public static final String ID_CAMERA =
            "control:surface:camera";

    /** Chooser order: top section, Tim's order. */
    public static final String[] IDS = {
            ID_SETTINGS, ID_MESSAGES, ID_FINDER,
            ID_CAMERA};

    public static boolean isSurface(String id) {
        return ID_SETTINGS.equals(id)
                || ID_MESSAGES.equals(id)
                || ID_FINDER.equals(id)
                || ID_CAMERA.equals(id);
    }

    public static String label(String id) {
        if (ID_SETTINGS.equals(id)) {
            return "Settings";
        }
        if (ID_MESSAGES.equals(id)) {
            return "Messages";
        }
        if (ID_FINDER.equals(id)) {
            return "Finder";
        }
        if (ID_CAMERA.equals(id)) {
            return "Camera";
        }
        return id == null ? "" : id;
    }

    /** PageGlyphs ids matching main ring
     *  GLYPHS_ON: Settings gear 6, Files/
     *  Finder 17, Messages 18. (3.291 fix:
     *  Messages was 17 = Files glyph and
     *  Finder was 14 = Wallet glyph, so
     *  favorites/recents icons were wrong.) */
    public static int glyph(String id) {
        if (ID_SETTINGS.equals(id)) return 6;
        if (ID_MESSAGES.equals(id)) return 18;
        if (ID_FINDER.equals(id)) return 17;
        if (ID_CAMERA.equals(id)) return 15;
        return 13;
    }

    /** Pure: toggle id in an ordered set,
     *  no duplicates, order preserved. */
    public static LinkedHashSet<String>
            toggleFavorite(Set<String> current,
                    String id) {
        LinkedHashSet<String> out =
                new LinkedHashSet<>();
        if (current != null) out.addAll(current);
        if (id != null) {
            if (!out.remove(id)) out.add(id);
        }
        return out;
    }

    /** Pure: chooser item ids for favorites:
     *  three surfaces first, then apps in
     *  their existing order, no duplicates. */
    public static List<String> chooserIds289(
            List<String> appPkgs,
            boolean favoritesChooser) {
        List<String> out = new ArrayList<>();
        if (favoritesChooser) {
            for (String id : IDS) out.add(id);
        }
        if (appPkgs != null) {
            for (String pkg : appPkgs) {
                if (pkg != null
                        && !out.contains(pkg)) {
                    out.add(pkg);
                }
            }
        }
        return out;
    }

    /** Glyph icon on dark disc, same style
     *  as ring/settings glyph views. Null
     *  for non-surface ids (caller falls
     *  through to the app icon road). */
    public static Drawable iconForId(
            Context ctx, String id) {
        if (ctx == null || !isSurface(id)) {
            return null;
        }
        try {
            // 3.328: Mac/Holographic pack
            // artwork for favorites surfaces,
            // no neon disc/badge overlay.
            if (PersonalIcons325.selected(ctx)
                    || HolographicIcons328
                            .selected(ctx)) {
                String suffix328 = id.substring(
                        id.lastIndexOf(':') + 1);
                float density328 = ctx
                        .getResources()
                        .getDisplayMetrics()
                        .density;
                int px328 = Math.max(48,
                        Math.round(96f
                                * density328));
                Bitmap bmp328 = CustomIcons291
                        .bitmap(ctx,
                                "surface/"
                                        + suffix328,
                                glyph(id), px328,
                                0xFF35E0FF);
                if (bmp328 != null) {
                    return new BitmapDrawable(
                            ctx.getResources(),
                            bmp328);
                }
            }
            float density = ctx.getResources()
                    .getDisplayMetrics().density;
            int px = Math.max(48,
                    Math.round(96f * density));
            Bitmap bmp = Bitmap.createBitmap(px,
                    px, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF12242E);
            canvas.drawCircle(px / 2f, px / 2f,
                    px * 0.48f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xFF35E0FF);
            paint.setStrokeWidth(px * 0.045f);
            canvas.drawCircle(px / 2f, px / 2f,
                    px * 0.46f, paint);
            paint.setStrokeWidth(px * 0.07f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            Class<?> pg = Class.forName(
                    "app.control.launcher"
                            + ".PageGlyphs");
            Method draw = pg.getDeclaredMethod(
                    "draw", Canvas.class,
                    int.class, float.class,
                    float.class, float.class,
                    Paint.class);
            draw.setAccessible(true);
            draw.invoke(null, canvas, glyph(id),
                    px / 2f, px / 2f,
                    px * 0.72f, paint);
            // 3.291 custom unique icon detail
            // (module-gated; OFF is the prior
            // plain glyph disc).
            if (CustomIcons291.enabled(ctx)) {
                String suffix = id.substring(
                        id.lastIndexOf(':') + 1);
                CustomIcons291.drawBadge(
                        canvas,
                        "surface/" + suffix,
                        px / 2f, px / 2f,
                        px * 0.80f, 0xFF35E0FF);
            }
            return new BitmapDrawable(
                    ctx.getResources(), bmp);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Hook: AppPickerActivity.onCreate after
     * apps.addAll(InstalledApps.all). Only
     * the favorites chooser gets the three
     * surfaces, prepended as a top section;
     * Muted apps and other pickers unchanged.
     * Entries are InstalledApps$Entry(pkg,
     * label) so adapter render, search-free
     * list order, tap toggle and Prefs.putSet
     * all work unchanged.
     */
    public static void prependChooserItems(
            List apps, String prefKey) {
        prependChooserItems(null, apps,
                prefKey);
    }

    @SuppressWarnings("unchecked")
    public static void prependChooserItems(
            Context ctx, List apps,
            String prefKey) {
        try {
            if (apps == null
                    || !"favorites".equals(
                            prefKey)
                    || (ctx != null && !Modules
                            .isEnabled(ctx,
                                    Modules
                                            .FAVORITES))) {
                return;
            }
            Class<?> entry = Class.forName(
                    "app.control.launcher"
                            + ".InstalledApps$Entry");
            Constructor<?> ctor =
                    entry.getDeclaredConstructor(
                            String.class,
                            String.class);
            ctor.setAccessible(true);
            for (int i = IDS.length - 1;
                    i >= 0; i--) {
                if (ID_CAMERA.equals(IDS[i])
                        && ctx != null
                        && !Modules.isEnabled(
                                ctx, Modules
                                        .CAMERA_MENU)) {
                    continue;
                }
                apps.add(0, ctor.newInstance(
                        IDS[i], label(IDS[i])));
            }
        } catch (Throwable ignored) {
        }
    }

    /** Intent for a surface task. Settings
     *  goes through its own activity so its Recent
     *  entry is distinct from Finder even
     *  though both host the Finder frame. */
    public static Intent surfaceIntent(
            Context ctx, String id) {
        Intent i = new Intent();
        if (ID_SETTINGS.equals(id)) {
            i.setClassName(ctx,
                    "app.control.launcher"
                            + ".SettingsFinderActivity");
            i.putExtra("finder_embed",
                    "Settings");
        } else if (ID_MESSAGES.equals(id)) {
            i.setClassName(ctx,
                    "app.control.launcher"
                            + ".MessageRingActivity");
        } else if (ID_FINDER.equals(id)) {
            i.setClassName(ctx,
                    "app.control.launcher"
                            + ".FileManagerActivity");
            // No finder_embed extra: relaunch
            // keeps the last Finder tab/state.
        } else {
            return null;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return i;
    }

    /** Pure: surface id -> intent component
     *  + tab extra (harness). */
    public static String[] surfaceTarget289(
            String id) {
        if (ID_SETTINGS.equals(id)) {
            return new String[]{
                    "SettingsFinderActivity",
                    "Settings"};
        }
        if (ID_MESSAGES.equals(id)) {
            return new String[]{
                    "MessageRingActivity", ""};
        }
        if (ID_FINDER.equals(id)) {
            return new String[]{
                    "FileManagerActivity", ""};
        }
        return new String[]{"", ""};
    }

    public static boolean openSurface(
            Context ctx, String id) {
        try {
            if (ID_CAMERA.equals(id)) {
                RingZoom
                        .closeSearchForSurface290(
                                ctx);
                return ctx instanceof Activity
                        && CameraMenu294
                                .openFromHome294(
                                        (Activity)
                                                ctx);
            }
            // 3.290: ring search bar/backdrop
            // must never leak into a surface
            // (Finder sidebar/tabs blocked).
            RingZoom.closeSearchForSurface290(ctx);
            Intent i = surfaceIntent(ctx, id);
            if (i == null) return false;
            if (ctx instanceof Activity) {
                i.removeFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            if (!Modules.isEnabled(ctx,
                    Modules.RECENTS)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
            }
            ctx.startActivity(i);
            StartupGuard.breadcrumb(ctx,
                    MARKER + " open " + id);
            return true;
        } catch (Throwable t) {
            try {
                Toast.makeText(ctx,
                        label(id) + " failed: "
                                + t,
                        Toast.LENGTH_LONG)
                        .show();
            } catch (Throwable ignored) {
            }
            return false;
        }
    }

    public static boolean openSettings(
            Context ctx) {
        return openSurface(ctx, ID_SETTINGS);
    }

    public static boolean openMessages(
            Context ctx) {
        // 3.348: ring-menu Messages icon view
        // setting; ring keeps its own Recent
        // surface task, Finder/stack open theirs.
        if (MessagesViews348.VIEW_RING.equals(
                MessagesViews348.ringView(ctx))) {
            return openSurface(ctx, ID_MESSAGES);
        }
        MessagesViews348.openRingIcon(ctx, null);
        return true;
    }

    public static boolean openFinder(
            Context ctx) {
        return openSurface(ctx, ID_FINDER);
    }

    /** Finder task, Files tab explicit
     *  (ring Files item). Plain openFinder
     *  keeps the last Finder tab/state. */
    public static boolean openFinderFiles(
            Context ctx) {
        try {
            RingZoom.closeSearchForSurface290(ctx);
            Intent i = surfaceIntent(ctx,
                    ID_FINDER);
            i.putExtra("finder_embed", "Files");
            if (ctx instanceof Activity) {
                i.removeFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Surface id for an own-window class
     *  name (Open apps label/icon road). */
    public static String idForClass289(
            String className) {
        if (className == null) return null;
        if (className.endsWith(
                "SettingsFinderActivity")) {
            return ID_SETTINGS;
        }
        if (className.endsWith(
                "MessageRingActivity")) {
            return ID_MESSAGES;
        }
        if (className.endsWith(
                "FileManagerActivity")) {
            return ID_FINDER;
        }
        return null;
    }

    /** Open apps label for own windows;
     *  null = caller falls through. */
    public static String labelForClass289(
            String className) {
        String id = idForClass289(className);
        return id == null ? null : label(id);
    }

    public static Drawable iconForClass289(
            Context ctx, String className) {
        String id = idForClass289(className);
        return id == null ? null
                : iconForId(ctx, id);
    }

    /** System Recents identity: WindowIcons
     *  .apply sets TaskDescription from a
     *  class index (FileManagerActivity ->
     *  "Files", no SettingsFinder/Messages
     *  entry), overriding manifest label/
     *  icon. Hooked at apply() top: surface
     *  activities get Finder/Settings/
     *  Messages label + glyph bitmap and
     *  apply() returns early. */
    public static boolean
            applyTaskDescription289(
                    android.app.Activity act) {
        try {
            if (act == null) return false;
            String id = idForClass289(
                    act.getClass().getName());
            if (id == null) return false;
            android.graphics.Bitmap bmp =
                    android.graphics.Bitmap
                            .createBitmap(192, 192,
                                    android.graphics
                                            .Bitmap
                                            .Config
                                            .ARGB_8888);
            android.graphics.Canvas c =
                    new android.graphics.Canvas(
                            bmp);
            Drawable d = iconForId(act, id);
            if (d != null) {
                d.setBounds(0, 0, 192, 192);
                d.draw(c);
            }
            act.setTaskDescription(
                    new android.app
                            .ActivityManager
                            .TaskDescription(
                                    label(id), bmp,
                                    0xFF000000));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- tilt / volume one-time migration ----

    /** Pure: migration decision. Saved OFF
     *  values from before 3.289 are
     *  unreliable (tilt toggle was dead
     *  until 3.286, volume toggle buried in
     *  Themes), so first 3.289 run resets
     *  both ON once; after the flag is set
     *  an explicit OFF is respected. */
    public static boolean migrationReset289(
            boolean flagDone, boolean savedOn) {
        return !flagDone && !savedOn;
    }

    /** Pure: volume step wraps item-by-item
     *  (All apps/Contacts included, no
     *  letter jump); dir +1 up / -1 down. */
    public static int volumeStep289(
            int front, int dir, int count) {
        if (count <= 0) return -1;
        int v = (front + dir) % count;
        return v < 0 ? v + count : v;
    }

    /** Pure: ring-open volume keys are
     *  consumed to rotate; ring closed they
     *  pass through to media volume. The
     *  volume_ring_on toggle (Finder
     *  Settings > Ring & Controls) can
     *  still turn ring rotation off. */
    public static boolean volumeConsumed289(
            boolean ringOpen,
            boolean volumeRingOn) {
        return ringOpen && volumeRingOn;
    }

    private static volatile boolean
            migrationDone289;

    /** One-time: Tilt to rotate + Volume
     *  keys move ring back ON (see
     *  migrationReset289). Called on ring
     *  open and Finder Settings build, so
     *  whichever Tim opens first the
     *  toggles show ON and tilt/volume
     *  work. Later explicit OFF sticks. */
    public static void migrateTiltVolume289(
            Context ctx) {
        if (migrationDone289 || ctx == null) {
            return;
        }
        try {
            SharedPreferences p = prefs(ctx);
            if (!p.getBoolean(
                    "tilt_volume_migration_289",
                    false)) {
                SharedPreferences.Editor e =
                        p.edit();
                if (migrationReset289(false,
                        p.getBoolean(
                                "tilt_ring_on",
                                true))) {
                    e.putBoolean("tilt_ring_on",
                            true);
                }
                if (migrationReset289(false,
                        p.getBoolean(
                                "volume_ring_on",
                                true))) {
                    e.putBoolean(
                            "volume_ring_on",
                            true);
                }
                e.putBoolean(
                        "tilt_volume_migration_289",
                        true);
                e.commit();
                StartupGuard.breadcrumb(ctx,
                        MARKER + " tilt/volume"
                                + " migration ON");
            }
            migrationDone289 = true;
        } catch (Throwable ignored) {
        }
    }

    /** About row: version + Rescue road. */
    public static String versionText289(
            Context ctx) {
        try {
            android.content.pm.PackageInfo pi =
                    ctx.getPackageManager()
                            .getPackageInfo(ctx
                                    .getPackageName(),
                                    0);
            return "Control " + pi.versionName
                    + " (" + pi.versionCode
                    + ")";
        } catch (Throwable t) {
            return "Control";
        }
    }

    public static void openRescue289(
            Context ctx) {
        try {
            // Rescue-visible suspension state:
            // count/list/trigger/module states
            // in log + breadcrumb before the
            // Rescue screen opens.
            String summary = SuspendRecovery281
                    .suspendedSummary289(ctx);
            android.util.Log.i("ControlRescue",
                    summary);
            StartupGuard.breadcrumb(ctx,
                    "rescue-3.289 " + summary
                            .replace('\n', ';'));
            Toast.makeText(ctx, summary,
                    Toast.LENGTH_LONG).show();
            Intent i = new Intent();
            i.setClassName(ctx,
                    "app.control.launcher"
                            + ".RescueActivity");
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(ctx,
                    "Rescue failed: " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Hook: HomePage.buildFavorites loop when
     * InstalledApps.one() returns null (not an
     * installed package). Surface favorites
     * render in the same grid cell style as
     * app favorites; tap opens the surface
     * task. Returns true when handled.
     */
    public static boolean addHomeFavorite(
            final Activity activity,
            GridLayout grid, final String id,
            int cellWidth) {
        if (activity == null || grid == null
                || !isSurface(id)
                || (ID_CAMERA.equals(id)
                        && !Modules.isEnabled(
                                activity, Modules
                                        .CAMERA_MENU))
                || !Modules.isEnabled(activity,
                        Modules.FAVORITES)) {
            // Favorites-surfaces module off:
            // chosen surface favorites hidden
            // (kept in the set, restored when
            // back on); app favorites render
            // normally around them.
            return false;
        }
        try {
            float density = activity
                    .getResources()
                    .getDisplayMetrics().density;
            LinearLayout cell = new LinearLayout(
                    activity);
            cell.setOrientation(
                    LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            int pad = Math.round(10f * density);
            cell.setPadding(0, pad, 0, pad);
            ImageView icon = new ImageView(
                    activity);
            icon.setImageDrawable(
                    iconForId(activity, id));
            int iconPx = Math.round(
                    46f * density);
            cell.addView(icon,
                    new LinearLayout.LayoutParams(
                            iconPx, iconPx));
            TextView text = new TextView(
                    activity);
            text.setText(label(id));
            text.setTextSize(11f);
            text.setTextColor(0xFFB8C4CC);
            text.setGravity(Gravity.CENTER);
            text.setMaxLines(1);
            cell.addView(text);
            cell.setOnClickListener(v ->
                    openSurface(activity, id));
            GridLayout.LayoutParams lp =
                    new GridLayout.LayoutParams();
            lp.width = cellWidth;
            grid.addView(cell, lp);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    // ---- added settings actions (3.289) ----

    private static SharedPreferences prefs(
            Context ctx) {
        Context app = ctx
                .getApplicationContext();
        if (app == null) app = ctx;
        return app.getSharedPreferences(
                "control_prefs",
                Context.MODE_PRIVATE);
    }

    /** Export control_prefs as text to the
     *  clipboard (share/save from there).
     *  Values only from control_prefs; no
     *  keystore/credential material lives
     *  there and none is read. */
    public static void exportSettings(
            final Context ctx) {
        try {
            Map<String, ?> all = prefs(ctx)
                    .getAll();
            StringBuilder sb =
                    new StringBuilder();
            sb.append("control-settings-3.289\n");
            List<String> keys =
                    new ArrayList<>(all.keySet());
            java.util.Collections.sort(keys);
            for (String k : keys) {
                Object v = all.get(k);
                if (v instanceof Set) {
                    sb.append(k).append("=")
                            .append(String.join(
                                    ",",
                                    (Set<String>) v))
                            .append("\n");
                } else {
                    sb.append(k).append("=")
                            .append(String
                                    .valueOf(v))
                            .append("\n");
                }
            }
            ClipboardManager cm =
                    (ClipboardManager) ctx
                            .getSystemService(
                                    Context
                                    .CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(
                        ClipData.newPlainText(
                                "Control settings",
                                sb.toString()));
            }
            Toast.makeText(ctx,
                    "Settings copied ("
                            + keys.size()
                            + " values). Paste to "
                            + "save or share.",
                    Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Toast.makeText(ctx,
                    "Export failed: " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Import from clipboard text produced
     *  by exportSettings. Confirms first;
     *  only control_prefs keys written,
     *  types inferred (bool/int/long/float/
     *  string). */
    public static void importSettings(
            final Activity activity) {
        try {
            ClipboardManager cm =
                    (ClipboardManager) activity
                            .getSystemService(
                                    Context
                                    .CLIPBOARD_SERVICE);
            CharSequence text = null;
            if (cm != null
                    && cm.hasPrimaryClip()
                    && cm.getPrimaryClip()
                            .getItemCount() > 0) {
                text = cm.getPrimaryClip()
                        .getItemAt(0)
                        .coerceToText(activity);
            }
            if (text == null
                    || !text.toString()
                            .startsWith(
                                    "control-settings")) {
                Toast.makeText(activity,
                        "Copy an exported "
                                + "settings text "
                                + "first, then tap "
                                + "Import.",
                        Toast.LENGTH_LONG)
                        .show();
                return;
            }
            final String body = text.toString();
            new AlertDialog.Builder(activity)
                    .setTitle("Import settings?")
                    .setMessage("Replace "
                            + "matching Control "
                            + "settings with the "
                            + "copied values?")
                    .setNegativeButton("Cancel",
                            null)
                    .setPositiveButton("Import",
                            (d, w) -> {
                                int n = applyImport(
                                        activity,
                                        body);
                                Toast.makeText(
                                        activity,
                                        "Imported "
                                                + n
                                                + " settings. "
                                                + "Restart "
                                                + "Control "
                                                + "to apply "
                                                + "all.",
                                        Toast.LENGTH_LONG)
                                        .show();
                            })
                    .show();
        } catch (Throwable t) {
            Toast.makeText(activity,
                    "Import failed: " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Pure-ish: parse export text lines
     *  into key=value pairs (harness). */
    public static List<String[]> parseExport289(
            String body) {
        List<String[]> out = new ArrayList<>();
        if (body == null) return out;
        for (String line : body.split("\n")) {
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String k = line.substring(0, eq)
                    .trim();
            if (k.isEmpty()
                    || k.startsWith(
                            "control-settings")) {
                continue;
            }
            out.add(new String[]{k,
                    line.substring(eq + 1)});
        }
        return out;
    }

    private static int applyImport(
            Context ctx, String body) {
        SharedPreferences.Editor e =
                prefs(ctx).edit();
        int n = 0;
        for (String[] kv : parseExport289(body)) {
            String k = kv[0];
            String v = kv[1];
            try {
                if ("true".equals(v)
                        || "false".equals(v)) {
                    e.putBoolean(k,
                            Boolean.parseBoolean(v));
                } else if (v.matches(
                        "-?\\d+")) {
                    try {
                        e.putInt(k,
                                Integer.parseInt(v));
                    } catch (NumberFormatException
                            big) {
                        e.putLong(k,
                                Long.parseLong(v));
                    }
                } else if (v.matches(
                        "-?\\d+\\.\\d+")) {
                    e.putFloat(k,
                            Float.parseFloat(v));
                } else {
                    e.putString(k, v);
                }
                n++;
            } catch (Throwable ignored) {
            }
        }
        e.commit();
        HomeScene280.noteHolidayThemesChanged(
                ctx, "import");
        return n;
    }

    /** Reset all Control settings
     *  (control_prefs only) with confirm.
     *  Favorites/profile live in Profile
     *  storage and are not touched. */
    public static void resetSettings(
            final Activity activity) {
        new AlertDialog.Builder(activity)
                .setTitle("Reset all settings?")
                .setMessage("Control settings "
                        + "return to defaults "
                        + "(holiday themes on, "
                        + "mesh share on, haptics "
                        + "off, 1.5s baseline, "
                        + "2s pressure back). "
                        + "Favorites and profile "
                        + "are kept.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reset",
                        (d, w) -> {
                            prefs(activity).edit()
                                    .clear().commit();
                            HomeScene280
                                    .noteHolidayThemesChanged(
                                            activity,
                                            "reset");
                            Toast.makeText(
                                    activity,
                                    "Settings reset. "
                                            + "Restart "
                                            + "Control "
                                            + "to apply "
                                            + "all.",
                                    Toast.LENGTH_LONG)
                                    .show();
                        })
                .show();
    }

    /** Location permission status + open app
     *  settings road. */
    public static String locationStatus289(
            Context ctx) {
        return LocationPin287.hasPermission(ctx)
                ? "Location permission: granted"
                : "Location permission: not "
                        + "granted (map icon "
                        + "shows pin fallback)";
    }

    public static void openAppSettings(
            Context ctx) {
        try {
            Intent i = new Intent(
                    Settings
                    .ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:"
                            + ctx.getPackageName()));
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(ctx,
                    "App settings failed: " + t,
                    Toast.LENGTH_LONG).show();
        }
    }

    public static void openAccessibilitySettings(
            Context ctx) {
        try {
            Intent i = new Intent(Settings
                    .ACTION_ACCESSIBILITY_SETTINGS);
            if (!(ctx instanceof Activity)) {
                i.addFlags(Intent
                        .FLAG_ACTIVITY_NEW_TASK);
            }
            ctx.startActivity(i);
            Toast.makeText(ctx,
                    "Turn on Control in "
                            + "Accessibility for "
                            + "typing pause, app "
                            + "return and Recents "
                            + "button roads.",
                    Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            Toast.makeText(ctx,
                    "Accessibility settings "
                            + "failed: " + t,
                    Toast.LENGTH_LONG).show();
        }
    }
}
