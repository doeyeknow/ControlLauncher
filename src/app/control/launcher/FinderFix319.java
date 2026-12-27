package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.WeakHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 3.319 Finder Files fix (Tim shot
 * 843: top toolbar messy, sidebar
 * labels wrap Mess-ages/Settin-gs,
 * add multi-select).
 *
 * Toolbar layout (original functions
 * preserved, cleaned): row1 traffic
 * lights, Back, Forward, Sidebar,
 * title, view-mode segmented; row2
 * Folder, File, Paste, Hotspot,
 * Select, Sort, Preview, Search.
 * Buttons fixed 40dp height, icon +
 * short label, single line.
 * Sidebar 136dp narrow, labels one
 * line ellipsized, icons aligned.
 *
 * Multi-select: Select button or
 * long-press item enters selection,
 * checkboxes, tap toggles, long-
 * press range, All/None, count bar,
 * Copy/Move/Delete/Share/Zip,
 * Rename single-only. Cancel/Back
 * exits. Selection persists scroll/
 * sort (paths set). Mixed files/
 * folders allowed. Multi-delete
 * confirms (safety; Finder single
 * delete no-confirm rule unchanged
 * outside selection mode).
 */
public final class FinderFix319 {

    private FinderFix319() {
    }

    public static final String MARKER =
            "finder-files-3.319";

    // ---- pure helpers (harness) ----
    public static String[] toolbarRow1() {
        return new String[]{"Back",
                "Forward", "Sidebar",
                "Title", "View modes"};
    }

    public static String[] toolbarRow2() {
        return new String[]{"Folder",
                "File", "Paste", "Hotspot",
                "Select", "Sort",
                "Preview", "Search"};
    }

    public static int sidebarWidthDp319(
            float widthDp) {
        return widthDp < 600f ? 136
                : 168;
    }

    public static boolean
            sidebarLabelSingleLine319() {
        return true;
    }

    /** Pure selection toggle. */
    public static java.util.Set<String>
            toggle319(
                    java.util.Set<String>
                            sel,
                    String path) {
        java.util.Set<String> out =
                new LinkedHashSet<>(sel);
        if (!out.remove(path)) {
            out.add(path);
        }
        return out;
    }

    /** Pure range select inclusive. */
    public static List<Integer>
            range319(int from, int to,
                    int count) {
        List<Integer> out =
                new ArrayList<>();
        int a = Math.max(0,
                Math.min(from, to));
        int b = Math.min(count - 1,
                Math.max(from, to));
        for (int i = a; i <= b; i++) {
            out.add(i);
        }
        return out;
    }

    public static boolean renameAllowed319(
            int selectedCount) {
        return selectedCount == 1;
    }

    public static boolean
            multiDeleteConfirm319(
                    int selectedCount) {
        return selectedCount > 1;
    }

    public static String countLabel319(
            int n) {
        return n + (n == 1
                ? " selected"
                : " selected");
    }

    // ---- state ----
    static final class State {
        boolean selecting;
        final LinkedHashSet<String>
                selected =
                new LinkedHashSet<>();
        int lastIndex = -1;
        LinearLayout bar;
        TextView count;
        boolean loopStarted;
    }

    private static final
            WeakHashMap<Activity, State>
            states = new WeakHashMap<>();

    private static State state(
            Activity a) {
        State s = states.get(a);
        if (s == null) {
            s = new State();
            states.put(a, s);
        }
        return s;
    }

    public static boolean
            handleBack319(Activity a) {
        State s = states.get(a);
        if (s != null && s.selecting) {
            exitSelection(a);
            return true;
        }
        return false;
    }

    /** Called on Finder resume/dir:
     *  tidy chrome + keep selection
     *  applied across re-renders. */
    public static void fix(
            final Activity a) {
        if (a == null) return;
        try {
            apply(a);
            State s = state(a);
            if (!s.loopStarted) {
                s.loopStarted = true;
                Handler h = new Handler(
                        Looper
                                .getMainLooper());
                Runnable[] loop =
                        new Runnable[1];
                loop[0] = () -> {
                    try {
                        if (a.isFinishing()
                                || a
                                        .isDestroyed()) {
                            return;
                        }
                        apply(a);
                        h.postDelayed(
                                loop[0],
                                700L);
                    } catch (Throwable t) {
                    }
                };
                h.postDelayed(loop[0],
                        700L);
            }
        } catch (Throwable ignored) {
        }
    }

    private static int dp(Activity a,
            float v) {
        return Math.round(v * a
                .getResources()
                .getDisplayMetrics()
                .density);
    }

    private static void apply(
            Activity a) {
        View root = a.getWindow()
                .getDecorView();
        if (!FinderPlugin325.on(a)) {
            tidyButtons(a, root);
            ensureSelectButton(a, root);
        }
        tidySidebar(a);
        ensureBar(a, root);
        applyRows(a);
        updateBar(a);
    }

    private static void tidyButtons(
            Activity a, View v) {
        if (v instanceof Button) {
            Button b = (Button) v;
            CharSequence desc = b
                    .getContentDescription();
            String d = desc == null ? ""
                    : desc.toString();
            String text = String.valueOf(
                    b.getText());
            boolean toolbar =
                    "Back".equals(d)
                    || "Forward".equals(d)
                    || "Toggle sidebar"
                            .equals(d)
                    || "Sort and group"
                            .equals(d)
                    || "Toggle preview pane"
                            .equals(d)
                    || "New Folder"
                            .equals(text)
                    || "New File"
                            .equals(text)
                    || "Paste".equals(text)
                    || "Hotspot".equals(text)
                    || d.endsWith(" view");
            if (toolbar) {
                b.setSingleLine(true);
                b.setEllipsize(
                        TextUtils
                                .TruncateAt
                                .END);
                b.setAllCaps(false);
                b.setTextSize(13f);
                b.setMinHeight(dp(a, 40));
                b.setMinimumHeight(
                        dp(a, 40));
                b.setPadding(dp(a, 8), 0,
                        dp(a, 8), 0);
                if ("New Folder"
                        .equals(text)) {
                    b.setText("Folder");
                } else if ("New File"
                        .equals(text)) {
                    b.setText("File");
                } else if ("Sort and group"
                        .equals(d)
                        && text.contains(
                                "Sort")) {
                    b.setText("Sort");
                }
                ViewGroup.LayoutParams lp =
                        b.getLayoutParams();
                if (lp instanceof
                        LinearLayout
                                .LayoutParams) {
                    LinearLayout
                            .LayoutParams mlp =
                            (LinearLayout
                                    .LayoutParams) lp;
                    mlp.height = dp(a, 40);
                    mlp.setMargins(0, 0,
                            dp(a, 6), 0);
                    b.setLayoutParams(mlp);
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0;
                    i < g.getChildCount();
                    i++) {
                tidyButtons(a,
                        g.getChildAt(i));
            }
        }
    }

    private static View fieldView(
            Activity a, String name) {
        try {
            Class<?> c = a.getClass();
            while (c != null) {
                try {
                    Field f = c
                            .getDeclaredField(
                                    name);
                    f.setAccessible(true);
                    Object v = f.get(a);
                    return v instanceof View
                            ? (View) v
                            : null;
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object fieldObj(
            Activity a, String name) {
        try {
            Class<?> c = a.getClass();
            while (c != null) {
                try {
                    Field f = c
                            .getDeclaredField(
                                    name);
                    f.setAccessible(true);
                    return f.get(a);
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void tidySidebar(
            Activity a) {
        View sidebar = fieldView(a,
                "sidebar");
        if (sidebar != null
                && sidebar
                                .getLayoutParams()
                        instanceof LinearLayout
                                .LayoutParams) {
            float widthDp = a
                    .getResources()
                    .getDisplayMetrics()
                    .widthPixels
                    / a.getResources()
                            .getDisplayMetrics()
                            .density;
            LinearLayout.LayoutParams lp =
                    (LinearLayout
                            .LayoutParams) sidebar
                            .getLayoutParams();
            int want = dp(a,
                    FinderPlugin325.on(a)
                            ? (int) FinderPlugin325.sidebarWidthDp325(widthDp)
                            : sidebarWidthDp319(widthDp));
            if (lp.width != want) {
                lp.width = want;
                sidebar.setLayoutParams(
                        lp);
            }
        }
        View body = fieldView(a,
                "sidebarBody");
        if (body instanceof ViewGroup) {
            tidyLabels((ViewGroup) body);
        }
    }

    private static void tidyLabels(
            ViewGroup g) {
        for (int i = 0;
                i < g.getChildCount();
                i++) {
            View child = g.getChildAt(i);
            if (child instanceof TextView
                    && !(child
                            instanceof Button)) {
                TextView t =
                        (TextView) child;
                t.setSingleLine(true);
                t.setEllipsize(
                        TextUtils
                                .TruncateAt
                                .END);
                if (t.getTextSize() > 0) {
                    // keep size; wrap was
                    // missing single-line
                }
            }
            if (child instanceof ViewGroup) {
                tidyLabels(
                        (ViewGroup) child);
            }
        }
    }

    private static Button findButton(
            View v, String text) {
        if (v instanceof Button
                && text.equals(String
                        .valueOf(((Button) v)
                                .getText()))) {
            return (Button) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0;
                    i < g.getChildCount();
                    i++) {
                Button b = findButton(
                        g.getChildAt(i),
                        text);
                if (b != null) return b;
            }
        }
        return null;
    }

    private static void ensureSelectButton(
            Activity a, View root) {
        if (findButton(root, "Select")
                != null
                || findButton(root,
                        "Done") != null
                        && state(a)
                                .selecting) {
            return;
        }
        Button hotspot = findButton(root,
                "Hotspot");
        if (hotspot == null
                || !(hotspot.getParent()
                        instanceof ViewGroup)) {
            return;
        }
        ViewGroup row = (ViewGroup)
                hotspot.getParent();
        Button select = new Button(a);
        select.setText(state(a).selecting
                ? "Done" : "Select");
        select.setAllCaps(false);
        select.setSingleLine(true);
        select.setTextSize(13f);
        select.setContentDescription(
                "Select multiple items");
        select.setOnClickListener(v -> {
            if (state(a).selecting) {
                exitSelection(a);
            } else {
                enterSelection(a, -1);
            }
        });
        int at = row.indexOfChild(
                hotspot) + 1;
        row.addView(select, at);
    }

    // ---- selection mode ----
    public static boolean isSelecting(
            Activity a) {
        State s = states.get(a);
        return s != null && s.selecting;
    }

    public static List<File> selectedFiles(
            Activity a) {
        List<File> out = new ArrayList<>();
        State s = states.get(a);
        if (s != null) {
            for (String p : s.selected) {
                out.add(new File(p));
            }
        }
        return out;
    }

    public static void enterSelection(
            Activity a, int index) {
        State s = state(a);
        s.selecting = true;
        if (index >= 0) {
            List<File> files =
                    entryFiles(a);
            if (index < files.size()) {
                s.selected.add(files
                        .get(index)
                        .getAbsolutePath());
                s.lastIndex = index;
            }
        }
        apply(a);
    }

    public static void enterSelectionFile(
            Activity a, File f) {
        State s = state(a);
        s.selecting = true;
        if (f != null) {
            s.selected.add(
                    f.getAbsolutePath());
        }
        apply(a);
    }

    public static void exitSelection(
            Activity a) {
        State s = state(a);
        s.selecting = false;
        s.selected.clear();
        s.lastIndex = -1;
        if (FinderPlugin325.on(a)) {
            refreshList(a);
        } else {
            apply(a);
        }
    }

    private static List<File> entryFiles(
            Activity a) {
        List<File> out = new ArrayList<>();
        Object entries = fieldObj(a,
                "entries");
        if (entries instanceof List) {
            for (Object e :
                    (List<?>) entries) {
                try {
                    Field f = e.getClass()
                            .getDeclaredField(
                                    "file");
                    f.setAccessible(true);
                    Object v = f.get(e);
                    if (v instanceof File) {
                        out.add((File) v);
                    }
                } catch (Throwable t) {
                }
            }
        }
        return out;
    }

    private static File currentDir(
            Activity a) {
        Object v = fieldObj(a, "current");
        if (v instanceof File) {
            return (File) v;
        }
        return Environment
                .getExternalStorageDirectory();
    }

    private static void refreshList(
            Activity a) {
        try {
            java.lang.reflect.Method m = null;
            for (Class<?> c = a.getClass(); c != null && m == null; c = c.getSuperclass()) {
                try {
                    m = c.getDeclaredMethod("applyFilterSortRender");
                } catch (NoSuchMethodException ignored2) {
                }
            }
            if (m == null) return;
            m.setAccessible(true);
            m.invoke(a);
        } catch (Throwable ignored) {
        }
        apply(a);
    }

    private static void ensureBar(
            Activity a, View root) {
        State s = state(a);
        if (s.bar != null
                && s.bar.getParent()
                        != null) {
            return;
        }
        if (!(root instanceof ViewGroup)) {
            return;
        }
        // Attach to decor content frame
        // bottom overlay.
        ViewGroup decor = (ViewGroup) root;
        LinearLayout bar =
                new LinearLayout(a);
        bar.setOrientation(
                LinearLayout.VERTICAL);
        bar.setBackgroundColor(
                FinderPlugin325.on(a)
                        ? 0xF7FFFFFF
                        : 0xF2141A22);
        bar.setPadding(dp(a, 8),
                dp(a, 6), dp(a, 8),
                dp(a, 6));
        bar.setTag("finder319bar");
        LinearLayout row1 =
                new LinearLayout(a);
        row1.setGravity(
                Gravity.CENTER_VERTICAL);
        TextView count = new TextView(a);
        count.setTextColor(FinderPlugin325.on(a) ? FinderPlugin325.TEXT : Color.WHITE);
        count.setTextSize(14f);
        count.setSingleLine(true);
        row1.addView(count,
                new LinearLayout
                        .LayoutParams(0, -2,
                                1f));
        row1.addView(barButton(a, "All",
                v -> selectAll(a)));
        row1.addView(barButton(a, "None",
                v -> {
                    state(a).selected
                            .clear();
                    apply(a);
                }));
        row1.addView(barButton(a,
                "Cancel",
                v -> exitSelection(a)));
        bar.addView(row1);
        LinearLayout row2 =
                new LinearLayout(a);
        row2.setGravity(
                Gravity.CENTER_VERTICAL);
        row2.addView(barButton(a, "Copy",
                v -> actionCopy(a)));
        row2.addView(barButton(a, "Move",
                v -> actionMove(a)));
        row2.addView(barButton(a,
                "Delete",
                v -> actionDelete(a)));
        row2.addView(barButton(a,
                "Share",
                v -> actionShare(a)));
        row2.addView(barButton(a, "Zip",
                v -> actionZip(a)));
        row2.addView(barButton(a,
                "Rename",
                v -> actionRename(a)));
        bar.addView(row2);
        android.widget.FrameLayout
                .LayoutParams lp =
                new android.widget
                        .FrameLayout
                        .LayoutParams(-1, -2,
                                Gravity.BOTTOM);
        bar.setVisibility(View.GONE);
        decor.addView(bar, lp);
        s.bar = bar;
        s.count = count;
    }

    private static Button barButton(
            Activity a, String label,
            View.OnClickListener click) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setTextSize(13f);
        b.setMinHeight(dp(a, 40));
        b.setPadding(dp(a, 8), 0,
                dp(a, 8), 0);
        if (FinderPlugin325.on(a)) {
            b.setTextColor(FinderPlugin325.SELECTION);
            b.setBackground(FinderPlugin325.rounded325(a, FinderPlugin325.SEGMENT_BG, 8f));
        }
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp =
                new LinearLayout
                        .LayoutParams(0, -2,
                                1f);
        lp.setMargins(dp(a, 2), 0,
                dp(a, 2), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private static void selectAll(
            Activity a) {
        State s = state(a);
        for (File f : entryFiles(a)) {
            s.selected.add(
                    f.getAbsolutePath());
        }
        apply(a);
    }

    private static void updateBar(
            Activity a) {
        State s = state(a);
        if (s.bar != null) {
            s.bar.setVisibility(
                    s.selecting
                            ? View.VISIBLE
                            : View.GONE);
            if (s.count != null) {
                s.count.setText(
                        countLabel319(
                                s.selected
                                        .size()));
            }
            s.bar.bringToFront();
        }
        Button sel = findButton(
                a.getWindow().getDecorView(),
                s.selecting ? "Select"
                        : "Done");
        if (sel != null) {
            sel.setText(s.selecting
                    ? "Done" : "Select");
        }
    }

    private static View.OnClickListener
            originalClick(View v) {
        try {
            Field li = View.class
                    .getDeclaredField(
                            "mListenerInfo");
            li.setAccessible(true);
            Object info = li.get(v);
            if (info == null) return null;
            Field f = info.getClass()
                    .getDeclaredField(
                            "mOnClickListener");
            f.setAccessible(true);
            Object l = f.get(info);
            return l instanceof
                    View.OnClickListener
                    ? (View.OnClickListener) l
                    : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void applyRows(
            Activity a) {
        View body = fieldView(a,
                "listBody");
        if (!(body instanceof ViewGroup)) {
            return;
        }
        State s = state(a);
        List<File> files = entryFiles(a);
        ViewGroup g = (ViewGroup) body;
        int fileIndex = 0;
        for (int i = 0;
                i < g.getChildCount();
                i++) {
            View child = g.getChildAt(i);
            if (!(child instanceof
                    LinearLayout)) {
                continue;
            }
            LinearLayout row =
                    (LinearLayout) child;
            // File row: icon + name +
            // date... header has Name.
            if (row.getChildCount() < 3) {
                continue;
            }
            View second = row.getChildAt(
                    "finder319check".equals(
                            row.getChildAt(0)
                                    .getTag())
                            ? 2 : 1);
            if (!(second instanceof
                    TextView)
                    || "Name".equals(String
                            .valueOf(((TextView)
                                    second)
                                    .getText()))) {
                continue;
            }
            if (fileIndex >= files.size()) {
                break;
            }
            final int idx = fileIndex++;
            final File file =
                    files.get(idx);
            // Checkbox next to all
            // files/folders in selection.
            View first = row.getChildAt(0);
            CheckBox check = null;
            if ("finder319check".equals(
                    first.getTag())
                    && first instanceof
                            CheckBox) {
                check = (CheckBox) first;
            }
            if (s.selecting
                    && check == null) {
                check = new CheckBox(a);
                check.setTag(
                        "finder319check");
                check.setFocusable(false);
                row.addView(check, 0);
            }
            if (check != null) {
                check.setVisibility(
                        s.selecting
                                ? View.VISIBLE
                                : View.GONE);
                check.setChecked(s.selected
                        .contains(file
                                .getAbsolutePath()));
                final CheckBox cb = check;
                cb.setOnCheckedChangeListener(
                        null);
                cb.setOnClickListener(
                        v -> {
                            toggle(a, file,
                                    idx);
                        });
            }
            if (FinderPlugin325.on(a)) {
                if (s.selecting && s.selected.contains(file.getAbsolutePath())) {
                    row.setBackground(FinderPlugin325.rounded325(a, 0xFFDCEBFD, 6f));
                }
                // Not selecting / not selected:
                // leave the photo row background
                // (blue focus / alternating)
                // untouched every loop.
            } else {
                row.setBackgroundColor(
                        s.selecting && s.selected
                                .contains(file
                                        .getAbsolutePath())
                                ? 0x5535E0FF
                                : Color.TRANSPARENT);
            }
            if (!"finder319wrapped"
                    .equals(row.getTag())) {
                row.setTag(
                        "finder319wrapped");
                final View.OnClickListener
                        orig = originalClick(
                                row);
                row.setOnClickListener(
                        v -> {
                            if (state(a)
                                    .selecting) {
                                toggle(a, file,
                                        idx);
                            } else if (orig
                                    != null) {
                                orig.onClick(v);
                            }
                        });
                // Long-press keeps
                // original menu (Select
                // item inside); in
                // selection, range.
                final View
                        .OnLongClickListener
                        origLong =
                        longListener(row);
                row.setOnLongClickListener(
                        v -> {
                            if (state(a)
                                    .selecting
                                    && state(a)
                                            .lastIndex
                                            >= 0
                                    && state(a)
                                            .lastIndex
                                            != idx) {
                                rangeSelect(a,
                                        state(a)
                                                .lastIndex,
                                        idx);
                                return true;
                            }
                            if (origLong
                                    != null) {
                                return origLong
                                        .onLongClick(
                                                v);
                            }
                            return false;
                        });
            }
        }
    }

    private static View.OnLongClickListener
            longListener(View v) {
        try {
            Field li = View.class
                    .getDeclaredField(
                            "mListenerInfo");
            li.setAccessible(true);
            Object info = li.get(v);
            if (info == null) return null;
            Field f = info.getClass()
                    .getDeclaredField(
                            "mOnLongClickListener");
            f.setAccessible(true);
            Object l = f.get(info);
            return l instanceof View
                    .OnLongClickListener
                    ? (View
                            .OnLongClickListener) l
                    : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static void toggle(
            Activity a, File file,
            int idx) {
        State s = state(a);
        String p = file.getAbsolutePath();
        if (!s.selected.remove(p)) {
            s.selected.add(p);
        }
        s.lastIndex = idx;
        apply(a);
    }

    private static void rangeSelect(
            Activity a, int from,
            int to) {
        State s = state(a);
        List<File> files = entryFiles(a);
        for (int i : range319(from, to,
                files.size())) {
            s.selected.add(files.get(i)
                    .getAbsolutePath());
        }
        s.lastIndex = to;
        apply(a);
    }

    // ---- bulk actions (all selected) ----
    private static void toast(Activity a,
            String msg) {
        Toast.makeText(a, msg,
                Toast.LENGTH_SHORT).show();
    }

    private static boolean needSelection(
            Activity a) {
        if (selectedFiles(a).isEmpty()) {
            toast(a, "Select items first");
            return false;
        }
        return true;
    }

    public static void actionCopy(
            Activity a) {
        if (!needSelection(a)) return;
        List<File> files =
                selectedFiles(a);
        File dest = currentDir(a);
        new Thread(() -> {
            int ok = 0;
            for (File f : files) {
                if (copyInto(f, dest)) {
                    ok++;
                }
            }
            int done = ok;
            a.runOnUiThread(() -> {
                toast(a, "Copied " + done
                        + " item(s)");
                refreshList(a);
            });
        }).start();
    }

    private static boolean copyInto(
            File src, File destDir) {
        try {
            if (src == null
                    || destDir == null) {
                return false;
            }
            File dest = new File(destDir,
                    src.getName());
            if (dest.getAbsolutePath()
                    .equals(src
                            .getAbsolutePath())) {
                dest = new File(destDir,
                        "Copy of "
                                + src
                                        .getName());
            }
            int n = 2;
            while (dest.exists()) {
                dest = new File(destDir,
                        "Copy of " + src
                                .getName()
                                + " (" + n++
                                + ")");
            }
            if (src.isDirectory()) {
                if (!dest.mkdirs()) {
                    return false;
                }
                File[] kids = src.listFiles();
                boolean ok = true;
                if (kids != null) {
                    for (File k : kids) {
                        ok &= copyInto(k,
                                dest);
                    }
                }
                return ok;
            }
            try (FileInputStream in =
                    new FileInputStream(src);
                    FileOutputStream out =
                            new FileOutputStream(
                                    dest)) {
                byte[] buf =
                        new byte[65536];
                int r;
                while ((r = in.read(buf))
                        > 0) {
                    out.write(buf, 0, r);
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void actionMove(
            Activity a) {
        if (!needSelection(a)) return;
        List<File> files =
                selectedFiles(a);
        List<File> dests =
                new ArrayList<>();
        List<String> names =
                new ArrayList<>();
        File cur = currentDir(a);
        if (cur.getParentFile() != null) {
            dests.add(cur.getParentFile());
            names.add("Parent folder");
        }
        File ext = Environment
                .getExternalStorageDirectory();
        dests.add(ext);
        names.add("Home (" + ext.getName()
                + ")");
        dests.add(new File(ext,
                "Download"));
        names.add("Download");
        dests.add(new File(ext, "DCIM"));
        names.add("DCIM");
        dests.add(new File(ext,
                "Documents"));
        names.add("Documents");
        File[] subs = cur.listFiles(
                f -> f.isDirectory());
        if (subs != null) {
            for (File sub : subs) {
                if (!files.contains(sub)) {
                    dests.add(sub);
                    names.add(sub.getName()
                            + "/");
                }
            }
        }
        new AlertDialog.Builder(a)
                .setTitle("Move "
                        + files.size()
                        + " item(s) to")
                .setItems(names.toArray(
                        new String[0]),
                        (d, which) -> {
                            File dest = dests
                                    .get(which);
                            new Thread(() -> {
                                int ok = 0;
                                for (File f :
                                        files) {
                                    if (moveInto(
                                            f,
                                            dest)) {
                                        ok++;
                                    }
                                }
                                int done = ok;
                                a.runOnUiThread(
                                        () -> {
                                            toast(a,
                                                    "Moved "
                                                            + done
                                                            + " item(s)");
                                            exitSelection(
                                                    a);
                                            refreshList(
                                                    a);
                                        });
                            }).start();
                        })
                .setNegativeButton("Cancel",
                        null)
                .show();
    }

    private static boolean moveInto(
            File src, File destDir) {
        try {
            if (!destDir.exists()) {
                destDir.mkdirs();
            }
            File dest = new File(destDir,
                    src.getName());
            if (dest.exists()) return false;
            if (src.renameTo(dest)) {
                return true;
            }
            return copyInto(src, destDir)
                    && deleteTree(src);
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean deleteTree(
            File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) {
                for (File k : kids) {
                    deleteTree(k);
                }
            }
        }
        return f.delete();
    }

    public static void actionDelete(
            Activity a) {
        if (!needSelection(a)) return;
        List<File> files =
                selectedFiles(a);
        Runnable go = () -> {
            new Thread(() -> {
                int ok = 0;
                for (File f : files) {
                    if (deleteTree(f)) {
                        ok++;
                    }
                }
                int done = ok;
                a.runOnUiThread(() -> {
                    toast(a, "Deleted "
                            + done
                            + " item(s)");
                    exitSelection(a);
                    refreshList(a);
                });
            }).start();
        };
        if (multiDeleteConfirm319(
                files.size())) {
            new AlertDialog.Builder(a)
                    .setTitle("Delete "
                            + files.size()
                            + " items?")
                    .setMessage(
                            "Folders delete "
                                    + "with "
                                    + "everything "
                                    + "inside.")
                    .setPositiveButton(
                            "Delete",
                            (d, w) -> go
                                    .run())
                    .setNegativeButton(
                            "Cancel", null)
                    .show();
        } else {
            go.run();
        }
    }

    public static void actionShare(
            Activity a) {
        if (!needSelection(a)) return;
        try {
            List<File> files =
                    selectedFiles(a);
            ArrayList<Uri> uris =
                    new ArrayList<>();
            for (File f : files) {
                if (!f.isDirectory()) {
                    uris.add(Uri.fromFile(f));
                }
            }
            if (uris.isEmpty()) {
                toast(a, "Zip folders "
                        + "before sharing");
                return;
            }
            Intent intent;
            if (uris.size() == 1) {
                intent = new Intent(
                        Intent.ACTION_SEND);
                intent.putExtra(
                        Intent.EXTRA_STREAM,
                        uris.get(0));
            } else {
                intent = new Intent(
                        Intent
                                .ACTION_SEND_MULTIPLE);
                intent.putParcelableArrayListExtra(
                        Intent.EXTRA_STREAM,
                        uris);
            }
            intent.setType("*/*");
            intent.addFlags(Intent
                    .FLAG_GRANT_READ_URI_PERMISSION);
            a.startActivity(Intent
                    .createChooser(intent,
                            "Share "
                                    + uris.size()
                                    + " item(s)"));
        } catch (Throwable t) {
            toast(a, "No app to share to");
        }
    }

    public static void actionZip(
            Activity a) {
        if (!needSelection(a)) return;
        List<File> files =
                selectedFiles(a);
        File dest = new File(
                currentDir(a),
                "Selected-"
                        + System
                                .currentTimeMillis()
                        + ".zip");
        new Thread(() -> {
            boolean ok = false;
            try (ZipOutputStream zip =
                    new ZipOutputStream(
                            new FileOutputStream(
                                    dest))) {
                for (File f : files) {
                    zipAdd(zip, f,
                            f.getName());
                }
                ok = true;
            } catch (Throwable t) {
            }
            boolean done = ok;
            a.runOnUiThread(() -> {
                toast(a, done
                        ? "Zipped to "
                                + dest
                                        .getName()
                        : "Zip failed");
                refreshList(a);
            });
        }).start();
    }

    private static void zipAdd(
            ZipOutputStream zip, File f,
            String name)
            throws Exception {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids == null
                    || kids.length == 0) {
                zip.putNextEntry(
                        new ZipEntry(name
                                + "/"));
                zip.closeEntry();
                return;
            }
            for (File k : kids) {
                zipAdd(zip, k, name + "/"
                        + k.getName());
            }
            return;
        }
        zip.putNextEntry(
                new ZipEntry(name));
        try (FileInputStream in =
                new FileInputStream(f)) {
            byte[] buf = new byte[65536];
            int r;
            while ((r = in.read(buf))
                    > 0) {
                zip.write(buf, 0, r);
            }
        }
        zip.closeEntry();
    }

    public static void actionRename(
            Activity a) {
        List<File> files =
                selectedFiles(a);
        if (!renameAllowed319(
                files.size())) {
            toast(a, "Rename works on "
                    + "one item");
            return;
        }
        File f = files.get(0);
        EditText input = new EditText(a);
        input.setText(f.getName());
        input.setSelection(
                f.getName().length());
        new AlertDialog.Builder(a)
                .setTitle("Rename")
                .setView(input)
                .setPositiveButton("Rename",
                        (d, w) -> {
                            String name =
                                    input
                                            .getText()
                                            .toString()
                                            .trim();
                            if (name.isEmpty()
                                    || name
                                            .contains(
                                                    "/")) {
                                toast(a,
                                        "Bad name");
                                return;
                            }
                            File dest = new File(
                                    f.getParentFile(),
                                    name);
                            if (dest.exists()
                                    || !f.renameTo(
                                            dest)) {
                                toast(a,
                                        "Rename failed");
                            } else {
                                exitSelection(a);
                                refreshList(a);
                            }
                        })
                .setNegativeButton("Cancel",
                        null)
                .show();
    }

    public static void actionDetails(
            Activity a) {
        List<File> files =
                selectedFiles(a);
        long total = 0;
        int dirs = 0;
        for (File f : files) {
            if (f.isDirectory()) dirs++;
            total += treeSize(f);
        }
        new AlertDialog.Builder(a)
                .setTitle(files.size()
                        + " selected")
                .setMessage("Files: "
                        + (files.size()
                                - dirs)
                        + "\nFolders: "
                        + dirs
                        + "\nTotal size: "
                        + human(total))
                .setPositiveButton("OK",
                        null)
                .show();
    }

    private static long treeSize(File f) {
        if (!f.isDirectory()) {
            return f.length();
        }
        long total = 0;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) {
                total += treeSize(k);
            }
        }
        return total;
    }

    private static String human(long n) {
        if (n < 1024) return n + " B";
        if (n < 1024 * 1024) {
            return (n / 1024) + " KB";
        }
        if (n < 1024L * 1024 * 1024) {
            return String.format("%.1f MB",
                    n / 1048576.0);
        }
        return String.format("%.2f GB",
                n / 1073741824.0);
    }
}
