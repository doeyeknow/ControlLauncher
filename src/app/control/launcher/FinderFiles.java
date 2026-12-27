package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Finder messages as folders + text files (3.166, Tim:
 * "messages in the finder view to appear as text files
 * and the main conversation thread as a folder with icons
 * from where the message thread originates").
 *
 * Presentation layer only, hooked at render return points
 * in FinderMessagesActivity smali (threadCell, threadRow,
 * bubbleRow, msgCell, msgRow, renderReader). Underlying
 * data, archive-seen, cleanup and search are untouched:
 * bubble rows keep their Msg tag and bubbleViews
 * registration, they just gain a text-file header and
 * tap-to-open. Thread folders gain an origin badge and,
 * for app-origin threads, the originating app's real
 * icon. Reader gains Copy / Share / Export .txt.
 */
public final class FinderFiles {

    public static final String ORIGIN_SMS = "SMS";
    public static final String ORIGIN_RCS = "RCS";
    public static final String ORIGIN_GROUP = "Group text";
    public static final String ORIGIN_BYO = "Your number";
    public static final String ORIGIN_RELAY = "Control relay";
    public static final String ORIGIN_MESH = "Mesh";
    public static final String ORIGIN_WALKIE = "Walkie";
    public static final String ORIGIN_EMAIL = "Email";
    public static final String ORIGIN_APP = "App";
    public static final String ORIGIN_SIP = "SIP";
    public static final String ORIGIN_MMS = "MMS";

    private FinderFiles() {
    }

    // --------------------------------------------------
    // Control folders in Finder sidebar (3.190, Tim:
    // Finder includes messages, settings, applications,
    // decompiler as folders/entries). Messages folder
    // opens Finder thread folders/text files; the ring
    // Messages entry still defaults to ring view.
    // --------------------------------------------------

    public static final String[] CONTROL_FOLDERS = {
            "Files", "Messages", "Settings",
            "Applications", "Decompiler"};

    public static boolean isControlFolder(String name) {
        if (name == null) return false;
        for (String f : CONTROL_FOLDERS) {
            if (f.equals(name)) return true;
        }
        return false;
    }

    /** Hooked at FileManagerActivity.renderSidebar end. */
    public static void addControlFolders(
            final Activity activity,
            LinearLayout sidebarBody) {
        if (activity == null || sidebarBody == null) {
            return;
        }
        try {
            if (FinderPlugin325.on(activity)) {
                sidebarBody.addView(FinderPlugin325.sidebarHeader325(activity, "Control"));
            } else {
                TextView header = new TextView(activity);
                header.setText("Control");
                header.setTextSize(13f);
                header.setPadding(24, 24, 24, 8);
                sidebarBody.addView(header);
            }
            for (final String name : CONTROL_FOLDERS) {
                // 3.291 custom unique icons:
                // icon + label row when the
                // module is ON; OFF keeps the
                // 3.287 emoji text row exactly.
                final View row;
                final TextView label291;
                if (FinderPlugin325.on(activity)) {
                    boolean sel325 = FinderEmbed.sidebarSelected(name, FinderEmbed.currentType());
                    LinearLayout row325 = FinderPlugin325.sidebarRow325(activity, name, name, sel325,
                            v -> FinderEmbed.show(activity, name),
                            v -> { FinderEmbed.showNewTab(activity, name); return true; });
                    row325.setTag(name);
                    row325.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                    sidebarBody.addView(row325);
                    continue;
                }
                if (CustomIcons291
                        .enabled(activity)) {
                    LinearLayout lr =
                            new LinearLayout(
                                    activity);
                    lr.setOrientation(
                            LinearLayout
                                    .HORIZONTAL);
                    lr.setGravity(android.view
                            .Gravity
                            .CENTER_VERTICAL);
                    lr.setPadding(24, 14, 24,
                            14);
                    int glyph291 = 17;
                    for (int fi = 0;
                            fi < CustomIcons291
                                    .FINDER_VIEWS
                                    .length;
                            fi++) {
                        if (CustomIcons291
                                .FINDER_VIEWS[fi]
                                .equals(name)) {
                            glyph291 =
                                    CustomIcons291
                                    .FINDER_GLYPHS
                                            [fi];
                            break;
                        }
                    }
                    float density291 = activity
                            .getResources()
                            .getDisplayMetrics()
                            .density;
                    int px291 = Math.max(24,
                            Math.round(26f
                                    * density291));
                    ImageView iv291 =
                            new ImageView(
                                    activity);
                    android.graphics.Bitmap
                            bmp291 =
                            CustomIcons291
                                    .bitmap(
                                            activity,
                                            "finder/"
                                                    + name,
                                            glyph291,
                                            px291,
                                            0xFF35E0FF);
                    if (bmp291 != null) {
                        iv291.setImageBitmap(
                                bmp291);
                    }
                    int iconPx291 = Math.max(
                            18, Math.round(22f
                                    * density291));
                    lr.addView(iv291,
                            new LinearLayout
                                    .LayoutParams(
                                    iconPx291,
                                    iconPx291));
                    label291 = new TextView(
                            activity);
                    label291.setText(name);
                    label291.setTextSize(14f);
                    label291.setSingleLine(
                            true);
                    label291.setEllipsize(
                            android.text
                                    .TextUtils
                                    .TruncateAt
                                    .END);
                    label291.setPadding(16, 0,
                            0, 0);
                    lr.addView(label291,
                            new LinearLayout
                                    .LayoutParams(
                                            0, -2,
                                            1f));
                    row = lr;
                } else {
                    TextView tr = new TextView(
                            activity);
                    // 3.287 distinct sidebar
                    // icons (was identical
                    // folder for all).
                    String icon287 =
                            "Messages".equals(name)
                            ? "\uD83D\uDCAC"
                            : "Settings"
                                    .equals(name)
                            ? "\u2699"
                            : "Applications"
                                    .equals(name)
                            ? "\u25A6"
                            : "Decompiler"
                                    .equals(name)
                            ? "\uD83D\uDD27"
                            : "\uD83D\uDCC1";
                    tr.setText(icon287 + " "
                            + name);
                    tr.setTextSize(14f);
                    tr.setSingleLine(true);
                    tr.setEllipsize(
                            android.text
                                    .TextUtils
                                    .TruncateAt
                                    .END);
                    tr.setPadding(24, 18, 24,
                            18);
                    label291 = tr;
                    row = tr;
                }
                // 3.290: whole row tappable (was
                // wrap-content text width), tagged
                // for selected highlight sync in
                // FinderEmbed.updateSidebarHighlight.
                row.setTag(name);
                row.setLayoutParams(
                        new LinearLayout.LayoutParams(
                                LinearLayout
                                        .LayoutParams
                                        .MATCH_PARENT,
                                LinearLayout
                                        .LayoutParams
                                        .WRAP_CONTENT));
                boolean sel = FinderEmbed
                        .sidebarSelected(name,
                                FinderEmbed
                                        .currentType());
                row.setBackgroundColor(sel
                        ? FinderEmbed.MAC_SELECTION
                        : Color.TRANSPARENT);
                label291.setTextColor(sel
                        ? Color.WHITE
                        : 0xFFDDDDDD);
                row.setClickable(true);
                // Sidebar selection opens in the
                // current tab; long-press opens a
                // new tab (3.198 tabbing system).
                row.setOnClickListener(v ->
                        FinderEmbed.show(activity, name));
                row.setLongClickable(true);
                row.setOnLongClickListener(v -> {
                    FinderEmbed.showNewTab(activity,
                            name);
                    return true;
                });
                sidebarBody.addView(row);
            }
            StartupGuard.breadcrumb(activity,
                    "finder-control-folders-3.190");
        } catch (Throwable ignored) {
        }
    }

    public static void openControlFolder(
            Activity activity, String name) {
        // 3.198: contained in Finder right pane,
        // never an external activity/view.
        FinderEmbed.show(activity, name);
    }

    // --------------------------------------------------
    // Pure classification / naming (harness-tested)
    // --------------------------------------------------

    /**
     * Origin from thread key/source/pkg/relayKind as built
     * by FinderMessagesActivity.readThreads:
     * sms:… Text messages, byo:… Your number,
     * relay:<kind>:… (ims/mmsc/sms), app:<pkg>:<title>
     * notification threads, group threads.
     */
    public static String originFor(String key, String source,
                                   String pkg,
                                   String relayKind) {
        String k = key == null ? "" : key.toLowerCase(Locale.US);
        String s = source == null ? ""
                : source.toLowerCase(Locale.US);
        String rk = relayKind == null ? ""
                : relayKind.toLowerCase(Locale.US);
        if (k.startsWith("app:") || (pkg != null
                && !pkg.isEmpty())) {
            if (s.contains("mail") || s.contains("gmail")
                    || s.contains("outlook")
                    || s.contains("yahoo mail")) {
                return ORIGIN_EMAIL;
            }
            if (s.contains("walkie")) return ORIGIN_WALKIE;
            return ORIGIN_APP;
        }
        if (k.startsWith("byo:") || s.contains("your number")) {
            return ORIGIN_BYO;
        }
        if (k.startsWith("relay:") || !rk.isEmpty()) {
            if (rk.contains("ims") || s.contains("sip")) {
                return ORIGIN_SIP;
            }
            if (rk.contains("mms")) return ORIGIN_MMS;
            if (rk.contains("mesh") || s.contains("mesh")) {
                return ORIGIN_MESH;
            }
            if (rk.contains("walkie")
                    || s.contains("walkie")) {
                return ORIGIN_WALKIE;
            }
            return ORIGIN_RELAY;
        }
        if (s.contains("group")) return ORIGIN_GROUP;
        if (s.contains("rcs")) return ORIGIN_RCS;
        if (s.contains("walkie")) return ORIGIN_WALKIE;
        if (s.contains("mesh")) return ORIGIN_MESH;
        if (s.contains("mail")) return ORIGIN_EMAIL;
        return ORIGIN_SMS;
    }

    public static String originBadge(String origin) {
        if (ORIGIN_SMS.equals(origin)) return "💬 SMS";
        if (ORIGIN_RCS.equals(origin)) return "💬 RCS";
        if (ORIGIN_GROUP.equals(origin)) return "👥 Group";
        if (ORIGIN_BYO.equals(origin)) return "📱 Your number";
        if (ORIGIN_RELAY.equals(origin)) return "🛡 Relay";
        if (ORIGIN_MESH.equals(origin)) return "🕸 Mesh";
        if (ORIGIN_WALKIE.equals(origin)) return "📻 Walkie";
        if (ORIGIN_EMAIL.equals(origin)) return "✉ Email";
        if (ORIGIN_SIP.equals(origin)) return "☎ SIP";
        if (ORIGIN_MMS.equals(origin)) return "🖼 MMS";
        return "📲 App";
    }

    /** Text-file name for a message (matches existing
     *  Finder naming, sender-aware). */
    public static String fileName(boolean mine, long timeMs,
                                  String senderName) {
        String when = new SimpleDateFormat(
                "yyyy-MM-dd HH.mm", Locale.US)
                .format(new Date(timeMs));
        String who = mine ? "Sent"
                : (senderName == null
                        || senderName.trim().isEmpty()
                        ? "Received"
                        : sanitize(senderName.trim()));
        return who + " " + when + ".txt";
    }

    public static String sanitize(String name) {
        String s = name.replaceAll("[\\\\/:*?\"<>|]", "_")
                .trim();
        if (s.length() > 40) s = s.substring(0, 40).trim();
        return s.isEmpty() ? "Message" : s;
    }

    public static String sizeLabel(String body) {
        int bytes = body == null ? 0
                : body.getBytes(java.nio.charset
                        .StandardCharsets.UTF_8).length;
        if (bytes < 1024) return bytes + " B";
        return String.format(Locale.US, "%.1f KB",
                bytes / 1024.0);
    }

    public static String preview(String body, int max) {
        if (body == null) return "";
        String flat = body.replace('\n', ' ').trim();
        if (flat.length() <= max) return flat;
        return flat.substring(0, Math.max(0, max - 1)) + "…";
    }

    /** Exported .txt content with provenance header. */
    public static String exportText(String threadName,
                                    String origin,
                                    String source,
                                    boolean mine,
                                    long timeMs,
                                    String body) {
        String when = new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss", Locale.US)
                .format(new Date(timeMs));
        return "Thread: " + nullSafe(threadName) + "\n"
                + "Origin: " + nullSafe(origin)
                + (source == null || source.isEmpty()
                        ? "" : " (" + source + ")") + "\n"
                + "From: " + (mine ? "You"
                        : nullSafe(threadName)) + "\n"
                + "Date: " + when + "\n"
                + "---\n"
                + (body == null ? "" : body) + "\n";
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }

    // --------------------------------------------------
    // Smali-hook decoration (all guarded: presentation
    // must never break Finder)
    // --------------------------------------------------

    public static void decorateThreadCell(Activity activity,
                                          View cell,
                                          Object thread) {
        try {
            if (!(cell instanceof LinearLayout)) return;
            LinearLayout box = (LinearLayout) cell;
            String origin = originOf(thread);
            String pkg = strField(thread, "pkg");
            Drawable icon = appIcon(activity, pkg);
            if (icon != null) {
                ImageView iv = new ImageView(activity);
                iv.setImageDrawable(icon);
                int size = dp(activity, 28);
                box.addView(iv, 1,
                        new LinearLayout.LayoutParams(
                                size, size));
            }
            box.addView(badge(activity,
                    originBadge(origin)
                    + (pkg != null && !pkg.isEmpty()
                            ? " · " + pkg : ""),
                    origin));
        } catch (Throwable ignored) {
        }
    }

    public static void decorateThreadRow(Activity activity,
                                         View row,
                                         Object thread) {
        try {
            if (!(row instanceof LinearLayout)) return;
            LinearLayout box = (LinearLayout) row;
            String origin = originOf(thread);
            String pkg = strField(thread, "pkg");
            Drawable icon = appIcon(activity, pkg);
            if (icon != null) {
                ImageView iv = new ImageView(activity);
                iv.setImageDrawable(icon);
                int size = dp(activity, 26);
                box.addView(iv, 1,
                        new LinearLayout.LayoutParams(
                                size, size));
            }
            TextView badge = badge(activity,
                    originBadge(origin), origin);
            box.addView(badge);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Bubble row -> text-file row: file header (icon,
     * name, size, origin) above the existing bubble,
     * tap header opens the reader. Tag/bubbleViews are
     * preserved for archive-seen.
     */
    public static void decorateBubble(Activity activity,
                                      View row) {
        try {
            if (!(row instanceof LinearLayout)) return;
            Object msg = row.getTag();
            if (msg == null) return;
            LinearLayout box = (LinearLayout) row;
            String body = strField(msg, "body");
            boolean mine = boolField(msg, "mine");
            long time = longField(msg, "time");
            String source = strField(msg, "source");
            Object thread = field(activity, "openThread");
            String threadName = thread == null ? null
                    : strField(thread, "name");
            String name = fileName(mine, time, threadName);
            TextView header = new TextView(activity);
            String headerText = name + "  ·  "
                    + sizeLabel(body)
                    + (source == null || source.isEmpty()
                            ? "" : "  ·  " + source);
            Drawable headerIcon = CustomIcons291
                    .compoundKey(activity,
                            "finder/message-file", 45,
                            dp(activity, 16),
                            0xFF35E0FF);
            if (headerIcon != null) {
                header.setText(headerText);
                header.setCompoundDrawables(
                        headerIcon, null, null,
                        null);
                header.setCompoundDrawablePadding(
                        dp(activity, 4));
            } else {
                header.setText("📄 " + headerText);
            }
            header.setTextSize(11f);
            header.setTextColor(Color.rgb(147, 163, 153));
            header.setPadding(dp(activity, 8), dp(activity, 6),
                    dp(activity, 8), 0);
            header.setOnClickListener(
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    openMsg(activity, msg);
                }
            });
            box.addView(header, 0);
        } catch (Throwable ignored) {
        }
    }

    /** msgCell/msgRow already show TXT icon + name; add
     *  size + preview line. */
    public static void decorateMsgCell(Activity activity,
                                       View cell,
                                       Object msg) {
        try {
            if (!(cell instanceof LinearLayout)
                    || msg == null) return;
            LinearLayout box = (LinearLayout) cell;
            String body = strField(msg, "body");
            TextView meta = new TextView(activity);
            meta.setText(sizeLabel(body) + " · "
                    + preview(body, 42));
            meta.setTextSize(10f);
            meta.setTextColor(Color.rgb(147, 163, 153));
            meta.setGravity(17);
            meta.setMaxLines(2);
            box.addView(meta);
        } catch (Throwable ignored) {
        }
    }

    /** Reader: Copy / Share / Export .txt buttons. */
    public static void decorateReader(
            final Activity activity) {
        try {
            Object msg = field(activity, "openMsg");
            Object paneObj = field(activity, "readerPane");
            if (msg == null
                    || !(paneObj instanceof LinearLayout)) {
                return;
            }
            LinearLayout pane = (LinearLayout) paneObj;
            Object thread = field(activity, "openThread");
            final String threadName = thread == null ? ""
                    : strField(thread, "name");
            final String origin = thread == null
                    ? ORIGIN_SMS : originOf(thread);
            final String source = strField(msg, "source");
            final boolean mine = boolField(msg, "mine");
            final long time = longField(msg, "time");
            final String body = strField(msg, "body");
            final String name = fileName(mine, time,
                    threadName);
            final String content = exportText(threadName,
                    origin, source, mine, time, body);

            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            Button copy = new Button(activity);
            copy.setText("Copy");
            copy.setOnClickListener(
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    ClipboardManager cm =
                            (ClipboardManager) activity
                                    .getSystemService(
                                            Context
                                            .CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData
                                .newPlainText(name, body));
                    }
                    toast(activity, "Message copied.");
                }
            });
            row.addView(copy);
            Button share = new Button(activity);
            share.setText("Share");
            share.setOnClickListener(
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent send = new Intent(
                            Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_SUBJECT,
                            name);
                    send.putExtra(Intent.EXTRA_TEXT,
                            content);
                    activity.startActivity(
                            Intent.createChooser(send,
                                    "Share " + name));
                }
            });
            row.addView(share);
            Button export = new Button(activity);
            export.setText("Export .txt");
            export.setOnClickListener(
                    new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String where = exportTxt(activity,
                            name, content);
                    toast(activity, where == null
                            ? "Export failed."
                            : "Exported to " + where);
                }
            });
            row.addView(export);
            // 3.292: reader action icons.
            CustomIcons291.decorateButton(copy,
                    "finder-reader", 45,
                    0xFF35E0FF);
            CustomIcons291.decorateButton(share,
                    "finder-reader", 7,
                    0xFF35E0FF);
            // 3.292: label is "Export .txt";
            // explicit catalog key so it does
            // not slug to export-txt/dynamic.
            CustomIcons291.decorateButtonKey292(
                    export, "finder-reader/export",
                    29, 0xFF35E0FF);
            pane.addView(row);
        } catch (Throwable ignored) {
        }
    }

    private static String exportTxt(Context ctx, String name,
                                    String content) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME,
                        name);
                values.put(MediaStore.Downloads.MIME_TYPE,
                        "text/plain");
                values.put(MediaStore.Downloads
                        .RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS
                                + "/Control Messages");
                Uri uri = ctx.getContentResolver().insert(
                        MediaStore.Downloads
                                .EXTERNAL_CONTENT_URI,
                        values);
                if (uri == null) return null;
                OutputStream out = ctx.getContentResolver()
                        .openOutputStream(uri);
                if (out == null) return null;
                out.write(content.getBytes("UTF-8"));
                out.close();
                return "Downloads/Control Messages/" + name;
            }
            File dir = new File(ctx.getExternalFilesDir(
                    Environment.DIRECTORY_DOWNLOADS),
                    "Control Messages");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, name);
            FileOutputStream out =
                    new FileOutputStream(file);
            out.write(content.getBytes("UTF-8"));
            out.close();
            return file.getAbsolutePath();
        } catch (Throwable t) {
            return null;
        }
    }

    private static void openMsg(Activity activity,
                                Object msg) {
        try {
            Field f = activity.getClass()
                    .getDeclaredField("openMsg");
            f.setAccessible(true);
            f.set(activity, msg);
            Method render = activity.getClass()
                    .getDeclaredMethod("render");
            render.setAccessible(true);
            render.invoke(activity);
        } catch (Throwable ignored) {
        }
    }

    private static String originOf(Object thread) {
        return originFor(strField(thread, "key"),
                strField(thread, "source"),
                strField(thread, "pkg"),
                strField(thread, "relayKind"));
    }

    private static Drawable appIcon(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty()) return null;
        try {
            return ctx.getPackageManager()
                    .getApplicationIcon(pkg);
        } catch (Throwable t) {
            return null;
        }
    }

    private static TextView badge(Activity activity,
                                  String text) {
        return badge(activity, text, null);
    }

    /** 3.292: origin badge with custom icon
     *  compound instead of emoji prefix when
     *  the module is ON. */
    private static TextView badge(Activity activity,
                                  String text,
                                  String origin) {
        TextView t = new TextView(activity);
        String shown = text;
        if (origin != null
                && CustomIcons291.enabled(
                        activity)) {
            Drawable d = CustomIcons291
                    .compoundKey(activity,
                            originKey292(origin),
                            18, dp(activity, 16),
                            0xFF35E0FF);
            if (d != null) {
                int sp = text.indexOf(' ');
                if (sp > 0) {
                    shown = text.substring(
                            sp + 1);
                }
                t.setCompoundDrawables(d, null,
                        null, null);
                t.setCompoundDrawablePadding(
                        dp(activity, 4));
            }
        }
        t.setText(shown);
        t.setTextSize(10f);
        t.setTextColor(Color.rgb(147, 163, 153));
        t.setGravity(17);
        t.setPadding(dp(activity, 4), dp(activity, 2),
                dp(activity, 4), dp(activity, 2));
        return t;
    }

    /** Catalog key for a message origin. */
    public static String originKey292(
            String origin) {
        if (ORIGIN_SMS.equals(origin)) {
            return "origin/sms";
        }
        if (ORIGIN_RCS.equals(origin)) {
            return "origin/rcs";
        }
        if (ORIGIN_GROUP.equals(origin)) {
            return "origin/group";
        }
        if (ORIGIN_BYO.equals(origin)) {
            return "origin/byo";
        }
        if (ORIGIN_RELAY.equals(origin)) {
            return "origin/relay";
        }
        if (ORIGIN_MESH.equals(origin)) {
            return "origin/mesh";
        }
        if (ORIGIN_WALKIE.equals(origin)) {
            return "origin/walkie";
        }
        if (ORIGIN_EMAIL.equals(origin)) {
            return "origin/email";
        }
        if (ORIGIN_SIP.equals(origin)) {
            return "origin/sip";
        }
        if (ORIGIN_MMS.equals(origin)) {
            return "origin/mms";
        }
        if (ORIGIN_APP.equals(origin)) {
            return "origin/app";
        }
        return "origin/other";
    }

    private static int dp(Context ctx, int v) {
        return (int) (v * ctx.getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private static void toast(Context ctx, String s) {
        Toast.makeText(ctx, s, Toast.LENGTH_LONG).show();
    }

    private static Object field(Object obj, String name) {
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(obj);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String strField(Object obj, String name) {
        Object v = obj == null ? null : field(obj, name);
        return v instanceof String ? (String) v : null;
    }

    private static boolean boolField(Object obj, String name) {
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.getBoolean(obj);
        } catch (Throwable t) {
            return false;
        }
    }

    private static long longField(Object obj, String name) {
        try {
            Field f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.getLong(obj);
        } catch (Throwable t) {
            return 0L;
        }
    }
}
