/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

public class HomePage extends LinearLayout implements PagerLayout.PagerPage {
    private final Activity act;
    private Button addWidgetButton;
    private TextView clockView;
    private TextView dateView;
    private Button editWidgetsButton;
    private GridLayout favoritesGrid;
    private TextView heldView;
    private LinearLayout moduleSectionsBox;
    private boolean shown;
    private TextView statusView;
    private final Handler tick;
    private final Runnable ticker;
    private IdentityWidget392 identityWidget393;
    private LinearLayout widgetButtonsRow;
    private boolean widgetEditing;
    private LinearLayout widgetsBox;

    public HomePage(Activity activity) {
        super(activity);
        this.tick = new Handler();
        this.ticker = new Runnable() { // from class: app.control.launcher.HomePage.1
            @Override // java.lang.Runnable
            public void run() {
                HomePage.this.updateClock();
                HomePage.this.tick.postDelayed(this, 20000L);
            }
        };
        this.act = activity;
        setOrientation(1);
        setBackgroundColor(0);
        int iDp = Ui.dp(this.act, 24.0f);
        setPadding(iDp, Ui.dp(this.act, 36.0f), iDp, Ui.dp(this.act, 20.0f));
        // 3.393 (Tim screenshot): identity widget
        // lives IN the home flow at the top, not
        // as a stage overlay — the 3.392 overlay
        // sat on top of Favorites/icons and its
        // icon row clipped at the card edge. In
        // flow it pushes clock/Favorites down.
        // Marker: identity-widget-layout-3.393
        try {
            if (Modules.isEnabled(this.act,
                    Modules.IDENTITY_WIDGET)) {
                this.identityWidget393 =
                        new IdentityWidget392(this.act);
                LinearLayout.LayoutParams iwLp =
                        new LinearLayout.LayoutParams(-1, -2);
                iwLp.setMargins(-Ui.dp(this.act, 12.0f), 0,
                        -Ui.dp(this.act, 12.0f),
                        Ui.dp(this.act, 12.0f));
                addView(this.identityWidget393, iwLp);
                StartupGuard.breadcrumb(this.act,
                        "identity-widget-layout-3.393 in-flow");
            }
        } catch (Throwable ignored) {
        }
        this.clockView = Ui.text(this.act, "", 64.0f, Ui.TEXT);
        Ui.display(this.clockView);
        this.dateView = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.dateView.setTypeface(Typeface.MONOSPACE);
        this.dateView.setLetterSpacing(0.08f);
        addView(this.clockView);
        addView(this.dateView);
        this.statusView = Ui.text(this.act, "", 12.0f, Ui.ACCENT);
        this.statusView.setTypeface(Typeface.MONOSPACE);
        this.statusView.setPadding(0, Ui.dp(this.act, 14.0f), 0, 0);
        addView(this.statusView);
        this.heldView = Ui.text(this.act, "", 12.0f, Ui.DIM);
        this.heldView.setTypeface(Typeface.MONOSPACE);
        this.heldView.setPadding(0, Ui.dp(this.act, 4.0f), 0, 0);
        this.heldView.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HomePage$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HomePage.this.lambda$new$0(view);
            }
        });
        addView(this.heldView);
        this.moduleSectionsBox = Ui.column(this.act);
        addView(this.moduleSectionsBox, new LinearLayout.LayoutParams(-1, -2));
        this.widgetsBox = Ui.column(this.act);
        addView(this.widgetsBox, new LinearLayout.LayoutParams(-1, -2));
        this.widgetButtonsRow = Ui.row(this.act);
        this.addWidgetButton = Ui.button(this.act, "Add widget", false);
        this.addWidgetButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HomePage$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HomePage.this.lambda$new$1(view);
            }
        });
        this.widgetButtonsRow.addView(this.addWidgetButton, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.editWidgetsButton = Ui.button(this.act, "Edit widgets", false);
        this.editWidgetsButton.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HomePage$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                HomePage.this.lambda$new$2(view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.setMargins(Ui.dp(this.act, 8.0f), 0, 0, 0);
        this.widgetButtonsRow.addView(this.editWidgetsButton, layoutParams);
        addView(this.widgetButtonsRow, Ui.wrap(0, 12, 0, 0, this.act));
        addView(Ui.section(this.act, "Favorites"));
        this.favoritesGrid = new GridLayout(this.act);
        this.favoritesGrid.setColumnCount(4);
        addView(this.favoritesGrid, new LinearLayout.LayoutParams(-1, -2));
        addView(new View(this.act), new LinearLayout.LayoutParams(-1, 0, 1.0f));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view) {
        this.act.startActivity(new Intent(this.act, (Class<?>) HeldActivity.class));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$1(View view) {
        try {
            WidgetSupport.pick(this.act);
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$2(View view) {
        try {
            setWidgetEditing(!this.widgetEditing);
        } catch (Throwable th) {
        }
    }

    /** 3.393: identity widget live status. */
    public void refreshIdentity393() {
        try {
            if (this.identityWidget393 != null) {
                this.identityWidget393.refresh();
            }
        } catch (Throwable ignored) {
        }
    }

    public void refresh() {
        refreshIdentity393();
        try {
            if (this.moduleSectionsBox != null) {
                this.moduleSectionsBox.removeAllViews();
                Iterator<View> it = CodeModuleHost.homeSectionViews(this.act).iterator();
                while (it.hasNext()) {
                    this.moduleSectionsBox.addView(it.next());
                }
            }
        } catch (Throwable th) {
        }
        boolean zShowClock = Prefs.showClock(this.act);
        this.clockView.setVisibility(zShowClock ? 0 : 8);
        this.dateView.setVisibility(zShowClock ? 0 : 8);
        updateClock();
        updateStatus();
        boolean zWidgetsEnabled = ModuleStore.widgetsEnabled(this.act);
        this.widgetsBox.setVisibility(zWidgetsEnabled ? 0 : 8);
        this.widgetButtonsRow.setVisibility(zWidgetsEnabled ? 0 : 8);
        if (zWidgetsEnabled) {
            WidgetSupport.startListening(this.act);
            renderWidgets();
        } else {
            this.widgetEditing = false;
        }
        buildFavorites();
    }

    /* JADX WARN: Code duplicated, block: B:9:0x0013  */
    private void setWidgetEditing(boolean z) {
        boolean z2;
        if (!z) {
            z2 = false;
        } else {
            try {
                if (WidgetSupport.ids(this.act).isEmpty()) {
                    z2 = false;
                } else {
                    z2 = true;
                }
            } catch (Throwable th) {
                this.widgetEditing = false;
                return;
            }
        }
        this.widgetEditing = z2;
        renderWidgets();
    }

    private void renderWidgets() {
        try {
            if (this.widgetEditing && WidgetSupport.ids(this.act).isEmpty()) {
                this.widgetEditing = false;
            }
            WidgetSupport.render(this.act, this.widgetsBox, this.widgetEditing, new Runnable() { // from class: app.control.launcher.HomePage$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    HomePage.this.lambda$renderWidgets$3();
                }
            });
            syncWidgetButtons();
        } catch (Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$renderWidgets$3() {
        try {
            if (WidgetSupport.ids(this.act).isEmpty()) {
                this.widgetEditing = false;
            }
            syncWidgetButtons();
        } catch (Throwable th) {
        }
    }

    private void syncWidgetButtons() {
        try {
            this.editWidgetsButton.setVisibility(!WidgetSupport.ids(this.act).isEmpty() ? 0 : 8);
            this.editWidgetsButton.setText(this.widgetEditing ? "Done" : "Edit widgets");
            this.addWidgetButton.setVisibility(this.widgetEditing ? 8 : 0);
        } catch (Throwable th) {
        }
    }

    public boolean onBackPressed() {
        try {
            if (this.widgetEditing) {
                setWidgetEditing(false);
                return true;
            }
        } catch (Throwable th) {
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void updateClock() {
        Date date = new Date();
        this.clockView.setText(new SimpleDateFormat("h:mm", Locale.getDefault()).format(date));
        this.dateView.setText(new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(date));
    }

    private void updateStatus() {
        String str;
        SharedPreferences sharedPreferences = Prefs.get(this.act);
        boolean z = sharedPreferences.getBoolean(Prefs.KEY_FILTER_ON, false);
        long j = sharedPreferences.getLong(Prefs.KEY_BLOCKED_COUNT, 0L);
        TextView textView = this.statusView;
        if (z) {
            str = "Ad filter on · " + j + " blocked";
        } else {
            str = "Ad filter off";
        }
        textView.setText(str);
        int iCount = HeldStore.count(this.act);
        this.heldView.setText(iCount > 0 ? iCount + " notifications held — tap to view" : "");
        this.heldView.setVisibility(iCount <= 0 ? 8 : 0);
    }

    private void buildFavorites() {
        this.favoritesGrid.removeAllViews();
        Set<String> set = Prefs.getSet(this.act, Prefs.KEY_FAVORITES);
        int iDp = (this.act.getResources().getDisplayMetrics().widthPixels - Ui.dp(this.act, 48.0f)) / 4;
        if (set.isEmpty()) {
            this.favoritesGrid.addView(Ui.body(this.act, "No favorites yet. Swipe up from the bottom edge for all apps in the ring, or use Settings → Home screen → Choose favorites."));
            return;
        }
        for (final String str : set) {
            InstalledApps.Entry entryOne = InstalledApps.one(this.act, str);
            if (entryOne == null) {
                Surfaces289.addHomeFavorite(this.act, this.favoritesGrid, str, iDp);
            } else {
                LinearLayout linearLayout = new LinearLayout(this.act);
                linearLayout.setOrientation(1);
                linearLayout.setGravity(17);
                linearLayout.setPadding(0, Ui.dp(this.act, 10.0f), 0, Ui.dp(this.act, 10.0f));
                ImageView imageView = new ImageView(this.act);
                imageView.setImageDrawable(InstalledApps.iconFor(this.act, str));
                int iDp2 = Ui.dp(this.act, 46.0f);
                linearLayout.addView(imageView, new LinearLayout.LayoutParams(iDp2, iDp2));
                TextView textViewText = Ui.text(this.act, entryOne.label, 11.0f, Ui.DIM);
                textViewText.setGravity(17);
                textViewText.setMaxLines(1);
                linearLayout.addView(textViewText);
                linearLayout.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.HomePage$$ExternalSyntheticLambda4
                    @Override // android.view.View.OnClickListener
                    public final void onClick(View view) {
                        HomePage.this.lambda$buildFavorites$4(str, view);
                    }
                });
                GridLayout.LayoutParams layoutParams = new GridLayout.LayoutParams();
                layoutParams.width = iDp;
                this.favoritesGrid.addView(linearLayout, layoutParams);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$buildFavorites$4(String str, View view) {
        InstalledApps.launch(this.act, str);
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageShown() {
        this.shown = true;
        refresh();
        this.tick.removeCallbacks(this.ticker);
        this.tick.postDelayed(this.ticker, 20000L);
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageHidden() {
        this.shown = false;
        this.tick.removeCallbacks(this.ticker);
        try {
            if (this.widgetEditing) {
                setWidgetEditing(false);
            }
        } catch (Throwable th) {
        }
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public void onPageDestroy() {
        this.tick.removeCallbacks(this.ticker);
    }

    @Override // app.control.launcher.PagerLayout.PagerPage
    public boolean ownsHorizontalGesture(float f, float f2) {
        return false;
    }
}
