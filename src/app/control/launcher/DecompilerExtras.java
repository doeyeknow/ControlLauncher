/* M1 provenance: exact-patch-java. Verbatim from patches/src/DecompilerExtras.java. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Entry buttons for the 3.148 decompiler extras, wired into
 * ResourceEditorActivity's top row. Carries the target package
 * and label across from the decompiler's own intent extras.
 */
public final class DecompilerExtras implements View.OnClickListener {

    public static final int OPEN_CHANGE_TRACKING = 1;
    public static final int OPEN_NETWORK_MONITOR = 2;
    public static final int OPEN_COMPONENT_INTERACT = 3;
    public static final int OPEN_RECEIVER_TRACE = 4;
    public static final int OPEN_COMMANDS = 5;
    public static final int OPEN_INJECT_BRIDGE = 6;
    public static final int OPEN_INVENTORY = 7;

    private final Activity activity;
    private final int which;

    public DecompilerExtras(Activity activity, int which) {
        this.activity = activity;
        this.which = which;
    }

    /**
     * 3.218: the decompiler top row held 10 buttons + search in
     * one non-scrolling horizontal row, so on a phone the last
     * buttons (Functions/Methods, Inject receiver, Commands,
     * Trace receivers) fell off-screen — Tim: "not seeing the
     * functions or broadcast receivers". Wrap the existing row
     * (inside the existing decompiler view, no new view) in a
     * HorizontalScrollView and move Functions / Receivers /
     * Make exported to the front so they are visible first.
     */
    public static void makeTopRowScrollable(Activity activity) {
        try {
            java.lang.reflect.Field cf = activity.getClass()
                    .getDeclaredField("convertBtn");
            cf.setAccessible(true);
            Object btn = cf.get(activity);
            if (!(btn instanceof View)) return;
            android.view.ViewParent parent0 =
                    ((View) btn).getParent();
            if (!(parent0 instanceof LinearLayout)) return;
            LinearLayout row = (LinearLayout) parent0;
            if (row == null || row.getParent() == null) return;
            if (row.getParent() instanceof HorizontalScrollView) {
                // 3.292: already wrapped; still
                // re-decorate so a Custom icons
                // module toggle applies (ON adds
                // icons, OFF clears ours).
                CustomIcons291.decorateButtonsIn(row,
                        "decompiler", 30, 0xFF35E0FF);
                addSidebarShortcuts(activity, row);
                return;
            }
            // Reorder: Convert, Functions, Receivers, Make exported,
            // Inject receiver, then the rest in original order.
            // 3.220 cleanup (nothing removed): grouped order --
            // convert, inspect, edit, run, monitor, then search.
            // 3.350: Inject helper second, right after
            // Make debuggable — Tim could not find the
            // option mid-toolbar as "Inject receiver".
            String[] front = {"Inject helper", "Make debuggable",
                    "Functions", "Receivers",
                    "Classes", "Make exported", "Permissions",
                    "Commands", "Trace", "Track",
                    "Network"};
            List<View> children = new ArrayList<>();
            for (int i = 0; i < row.getChildCount(); i++)
                children.add(row.getChildAt(i));
            List<View> ordered = new ArrayList<>();
            for (String prefix : front) {
                for (View child : children) {
                    if (ordered.contains(child)) continue;
                    if (child instanceof Button
                            && String.valueOf(((Button) child)
                                    .getText()).startsWith(prefix)) {
                        ordered.add(child);
                    }
                }
            }
            for (View child : children)
                if (!ordered.contains(child)) ordered.add(child);
            row.removeAllViews();
            float density = activity.getResources()
                    .getDisplayMetrics().density;
            for (View child : ordered) {
                // Uniform compact chips: same height/padding/margin
                // so the row reads as one toolbar, not mixed sizes.
                if (child instanceof Button) {
                    Button b = (Button) child;
                    b.setAllCaps(false);
                    b.setTextSize(13);
                    b.setMinHeight((int) (40 * density));
                    b.setPadding((int) (12 * density), 0,
                            (int) (12 * density), 0);
                }
                ViewGroup.LayoutParams lp = child.getLayoutParams();
                if (lp instanceof LinearLayout.LayoutParams) {
                    LinearLayout.LayoutParams ll =
                            (LinearLayout.LayoutParams) lp;
                    ll.weight = 0f;
                    ll.setMargins((int) (4 * density), 0,
                            (int) (4 * density), 0);
                    if (ll.width == 0)
                        ll.width = (int) (220 * density);
                    child.setLayoutParams(ll);
                }
                row.addView(child);
            }
            ViewGroup parent = (ViewGroup) row.getParent();
            int index = parent.indexOfChild(row);
            ViewGroup.LayoutParams rowLp = row.getLayoutParams();
            parent.removeView(row);
            HorizontalScrollView scroll =
                    new HorizontalScrollView(activity);
            scroll.setHorizontalScrollBarEnabled(false);
            scroll.setFillViewport(false);
            scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
            scroll.addView(row, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            parent.addView(scroll, index, rowLp);
            // 3.292: unique custom icon per
            // decompiler front button (unknown
            // labels get registry icons).
            CustomIcons291.decorateButtonsIn(row,
                    "decompiler", 30, 0xFF35E0FF);
            addSidebarShortcuts(activity, row);
        } catch (Throwable ignored) {
            // Row stays as-is; buttons still work where visible.
        }
    }

    /**
     * 3.218: Functions / Receivers / Make exported / Inject
     * receiver also live in the existing decompiler sidebar
     * (Tim's Domino's screenshot: sidebar had Debug menu /
     * Processes / Database / Network / Tracing / Components /
     * Files and Decompiler Activities / Files / Run-as /
     * Values / Changes / Repackage — no functions, receivers
     * or exported). Buttons forward to the top-row buttons.
     */
    private static void addSidebarShortcuts(Activity activity,
                                            LinearLayout row) {
        try {
            java.lang.reflect.Field f = activity.getClass()
                    .getDeclaredField("sidebarBox");
            f.setAccessible(true);
            Object boxObj = f.get(activity);
            if (!(boxObj instanceof LinearLayout)) return;
            LinearLayout box = (LinearLayout) boxObj;
            for (int i = 0; i < box.getChildCount(); i++) {
                View child = box.getChildAt(i);
                if (child instanceof TextView
                        && "Debugger".equals(String.valueOf(
                                ((TextView) child).getText()))) {
                    // 3.292: shortcuts already
                    // added; re-decorate whole
                    // sidebar for module toggle.
                    CustomIcons291
                            .decorateButtonsIn(box,
                                    "decompiler", 30,
                                    0xFF35E0FF);
                    return;
                }
            }
            float density = activity.getResources()
                    .getDisplayMetrics().density;
            box.addView(sidebarHeader(activity, "Debugger", density));
            String[] labels = {"Functions",
                    "Receivers", "Make exported"};
            for (String label : labels) {
                final Button target = findButton(row, label);
                if (target == null) continue;
                Button item = new Button(activity);
                item.setText(label);
                styleSidebarButton(item, density);
                item.setOnClickListener(v -> target.performClick());
                box.addView(item, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            box.addView(sidebarHeader(activity, "Scans", density));
            // Scan shortcuts open the existing Functions
            // inventory on the matching tab.
            String[] scanLabels = {"▶ Script debugger (10 steps)",
                    "Databases", "API calls", "Listeners", "Ads"};
            // tabs: script=6, databases=3, api=4, listeners=5, ads=7
            final int[] scanTabs = {6, 3, 4, 5, 7};
            for (int i = 0; i < scanLabels.length; i++) {
                final int scanTab = scanTabs[i];
                Button item = new Button(activity);
                item.setText(scanLabels[i]);
                styleSidebarButton(item, density);
                item.setOnClickListener(v -> {
                    try {
                        Intent intent = new Intent(activity,
                                MethodInventoryActivity.class);
                        intent.putExtra("control.resedit_pkg",
                                activity.getIntent() == null ? null
                                        : activity.getIntent()
                                                .getStringExtra(
                                                        "control.resedit_pkg"));
                        intent.putExtra("control.resedit_label",
                                activity.getIntent() == null ? null
                                        : activity.getIntent()
                                                .getStringExtra(
                                                        "control.resedit_label"));
                        intent.putExtra("control.inventory_tab",
                                scanTab);
                        activity.startActivity(intent);
                    } catch (Throwable ignored2) {
                    }
                });
                box.addView(item, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            box.addView(sidebarHeader(activity, "Data", density));
            String pkg = activity.getIntent() == null ? null
                    : activity.getIntent().getStringExtra(
                            "control.resedit_pkg");
            Button backup = new Button(activity);
            backup.setText("Backup app data");
            styleSidebarButton(backup, density);
            backup.setOnClickListener(v ->
                    DataBackup.confirmBackup(activity, pkg));
            box.addView(backup, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            Button restore = new Button(activity);
            restore.setText("Restore to clone");
            styleSidebarButton(restore, density);
            restore.setOnClickListener(v ->
                    DataBackup.confirmRestore(activity, pkg));
            box.addView(restore, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            // 3.292: existing sidebar sections
            // + added Debugger/Scans/Data
            // buttons all get unique icons.
            CustomIcons291.decorateButtonsIn(box,
                    "decompiler", 30, 0xFF35E0FF);
        } catch (Throwable ignored) {
        }
    }

    private static TextView sidebarHeader(Activity activity,
                                          String text, float density) {
        TextView header = new TextView(activity);
        header.setText(text);
        header.setTextSize(12);
        header.setTextColor(0xFF9AA0A6);
        header.setPadding((int) (8 * density),
                (int) (14 * density), 0, (int) (4 * density));
        return header;
    }

    private static void styleSidebarButton(Button item, float density) {
        item.setAllCaps(false);
        item.setTextSize(13);
        item.setMinHeight((int) (40 * density));
        item.setGravity(android.view.Gravity.CENTER_VERTICAL
                | android.view.Gravity.START);
        item.setPadding((int) (12 * density), 0,
                (int) (8 * density), 0);
    }

    private static Button findButton(LinearLayout row, String label) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child instanceof Button
                    && label.equals(String.valueOf(
                            ((Button) child).getText())))
                return (Button) child;
        }
        return null;
    }

    @Override
    public void onClick(View view) {
        try {
        Intent source = activity.getIntent();
        String pkg = source == null ? null
                : source.getStringExtra("control.resedit_pkg");
        String label = source == null ? null
                : source.getStringExtra("control.resedit_label");
        Class<?> target = which == OPEN_NETWORK_MONITOR
                ? NetworkMonitorActivity.class
                : which == OPEN_COMPONENT_INTERACT
                        ? ComponentInteractActivity.class
                        : which == OPEN_RECEIVER_TRACE
                                ? ReceiverTraceActivity.class
                                : which == OPEN_COMMANDS
                                        ? CommandsActivity.class
                                : which == OPEN_INJECT_BRIDGE
                                        ? InjectBridgeActivity.class
                                : which == OPEN_INVENTORY
                                        ? MethodInventoryActivity.class
                                : ChangeTrackingActivity.class;
        Intent intent = new Intent(activity, target);
        intent.putExtra("control.resedit_pkg", pkg);
        intent.putExtra("control.resedit_label", label);
        activity.startActivity(intent);
        } catch (Throwable t) {
            try {
                Toast.makeText(activity,
                        "Could not open: " + t,
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }
}
