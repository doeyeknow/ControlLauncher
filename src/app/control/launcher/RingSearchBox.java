/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class RingSearchBox {
    private final Runnable closer;
    private final Context context;
    private final BrowserSearchPanel engine;
    private final EditText field;
    private final Handler idleHandler = new Handler(Looper.getMainLooper());
    private final Runnable idleHide = new Runnable() { // from class: app.control.launcher.RingSearchBox$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            RingSearchBox.this.idleHideNow();
        }
    };
    private boolean imeVisible;
    private final CircleMenuView menu;
    private boolean suppress;

    /* JADX INFO: Access modifiers changed from: private */
    public void idleHideNow() {
        if (this.imeVisible) {
            hideKeyboardNow();
            CircleMenuView circleMenuView = this.menu;
            CircleMenuView circleMenuView2 = this.menu;
            Objects.requireNonNull(circleMenuView2);
            circleMenuView.postDelayed(new MainActivity$$ExternalSyntheticLambda39(circleMenuView2), 400L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void noteSearchActivity() {
        this.idleHandler.removeCallbacks(this.idleHide);
        if (this.imeVisible) {
            this.idleHandler.postDelayed(this.idleHide, NotifyPolicy.TALKING_REFRESH_MS);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void hideKeyboardNow() {
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) this.context.getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(this.field.getWindowToken(), 0);
            }
        } catch (Exception e) {
        }
        this.field.clearFocus();
    }

    public RingSearchBox(final Context context, final CircleMenuView circleMenuView, final Runnable runnable) {
        this.context = context;
        this.menu = circleMenuView;
        this.closer = runnable;
        this.field = new EditText(context);
        this.field.setHint("Search apps, contacts, messages…");
        this.field.setSingleLine(true);
        this.field.setTextSize(17.0f);
        this.field.setTextColor(Ui.TEXT);
        this.field.setHintTextColor(Ui.DIM);
        this.field.setBackground(Ui.roundedStroke(context, Ui.SURFACE, 24.0f, Ui.LINE));
        int iDp = Ui.dp(context, 16.0f);
        this.field.setPadding(iDp, Ui.dp(context, 12.0f), iDp, Ui.dp(context, 12.0f));
        this.field.setImeOptions(3);
        this.engine = new BrowserSearchPanel(context, new BrowserSearchPanel.Host() { // from class: app.control.launcher.RingSearchBox.1
            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void openWeb(String str, String str2) {
                if (runnable != null) {
                    runnable.run();
                }
                Intent intent = new Intent(context, (Class<?>) MainActivity.class);
                intent.addFlags(268435456);
                intent.putExtra(MainActivity.EXTRA_URL, str);
                intent.putExtra(MainActivity.EXTRA_PAGE, 0);
                context.startActivity(intent);
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void openMessage(String str, String str2, String str3) {
                if (runnable != null) {
                    runnable.run();
                }
                MessagesActivity.openFloating(context);
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void openMessagesHome() {
                if (runnable != null) {
                    runnable.run();
                }
                MessagesActivity.openFloating(context);
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void openApps() {
                if (runnable != null) {
                    runnable.run();
                }
                Intent intent = new Intent(context, (Class<?>) MainActivity.class);
                intent.addFlags(268435456);
                context.startActivity(intent);
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void setSearchQuery(String str) {
                RingSearchBox.this.setQuery(str);
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public List<String[]> webHistory() {
                return new ArrayList();
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void openSearchRing(List<RingItems.Item> list, String str) {
                circleMenuView.showSearchRing(list, str);
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public boolean updateSearchRing(List<RingItems.Item> list, String str) {
                if (circleMenuView.isSearchRingOpen()) {
                    circleMenuView.updateSearchRing(list, str);
                    return true;
                }
                if (!RingSearchBox.this.field.getText().toString().trim().isEmpty()) {
                    circleMenuView.showSearchRing(list, str);
                    return true;
                }
                return false;
            }

            @Override // app.control.launcher.BrowserSearchPanel.Host
            public void onSearchResultChosen() {
                if (runnable != null) {
                    runnable.run();
                }
            }
        });
        this.engine.setRingMode(true);
        circleMenuView.setSearchExitListener(new CircleMenuView.SearchExitListener() { // from class: app.control.launcher.RingSearchBox$$ExternalSyntheticLambda1
            @Override // app.control.launcher.CircleMenuView.SearchExitListener
            public final void onSearchSwipeUp() {
                RingSearchBox.this.resetToMain();
            }
        });
        circleMenuView.setSearchActivityListener(new Runnable() { // from class: app.control.launcher.RingSearchBox$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                RingSearchBox.this.noteSearchActivity();
            }
        });
        this.field.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: app.control.launcher.RingSearchBox$$ExternalSyntheticLambda3
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z) {
                RingSearchBox.this.lambda$new$0(view, z);
            }
        });
        circleMenuView.setKeyboardGate(new CircleMenuView.KeyboardGate() { // from class: app.control.launcher.RingSearchBox.2
            @Override // app.control.launcher.CircleMenuView.KeyboardGate
            public boolean keyboardUp() {
                return RingSearchBox.this.imeVisible;
            }

            @Override // app.control.launcher.CircleMenuView.KeyboardGate
            public void hideKeyboard() {
                RingSearchBox.this.idleHandler.removeCallbacks(RingSearchBox.this.idleHide);
                RingSearchBox.this.hideKeyboardNow();
            }
        });
        final float[] fArr = new float[1];
        final boolean[] zArr = new boolean[1];
        this.field.setOnTouchListener(new View.OnTouchListener() { // from class: app.control.launcher.RingSearchBox$$ExternalSyntheticLambda4
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return RingSearchBox.this.lambda$new$1(fArr, zArr, circleMenuView, context, view, motionEvent);
            }
        });
        this.field.addTextChangedListener(new TextWatcher() { // from class: app.control.launcher.RingSearchBox.3
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                RingSearchBox.this.noteSearchActivity();
                if (RingSearchBox.this.suppress) {
                    return;
                }
                String strTrim = editable == null ? "" : editable.toString().trim();
                if (strTrim.isEmpty()) {
                    RingSearchBox.this.engine.setQuery("");
                    circleMenuView.exitSearchRingToMain();
                } else {
                    if (!circleMenuView.isSearchRingOpen()) {
                        circleMenuView.showSearchRing(RingSearchBox.this.engine.emptyRingItems(), "Search");
                    }
                    RingSearchBox.this.engine.setQuery(strTrim);
                }
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view, boolean z) {
        if (z) {
            noteSearchActivity();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ boolean lambda$new$1(float[] fArr, boolean[] zArr, CircleMenuView circleMenuView, Context context, View view, MotionEvent motionEvent) {
        noteSearchActivity();
        if (motionEvent.getActionMasked() == 0) {
            fArr[0] = motionEvent.getY();
            zArr[0] = false;
        } else if (motionEvent.getActionMasked() == 2 && !zArr[0] && circleMenuView.isSearchRingOpen() && fArr[0] - motionEvent.getY() > Ui.dp(context, 56.0f)) {
            zArr[0] = true;
            resetToMain();
            return true;
        }
        return zArr[0];
    }

    public void attachTo(FrameLayout frameLayout) {
        RingZoom.registerSearchBox292(this);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(-1, -2);
        int iDp = Ui.dp(this.context, 16.0f);
        layoutParams.setMargins(iDp, 0, iDp, Ui.dp(this.context, 12.0f));
        layoutParams.gravity = 80;
        frameLayout.addView(this.field, layoutParams);
        this.field.bringToFront();
        frameLayout.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: app.control.launcher.RingSearchBox$$ExternalSyntheticLambda5
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                return RingSearchBox.this.lambda$attachTo$2(view, windowInsets);
            }
        });
        frameLayout.requestApplyInsets();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ WindowInsets lambda$attachTo$2(View view, WindowInsets windowInsets) {
        int systemWindowInsetBottom;
        int i;
        if (Build.VERSION.SDK_INT >= 30) {
            i = windowInsets.getInsets(WindowInsets.Type.ime()).bottom;
            systemWindowInsetBottom = windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom;
        } else {
            systemWindowInsetBottom = windowInsets.getSystemWindowInsetBottom();
            i = 0;
        }
        boolean z = this.imeVisible;
        this.imeVisible = i > 0;
        if (this.imeVisible && !z) {
            noteSearchActivity();
        } else if (!this.imeVisible) {
            this.idleHandler.removeCallbacks(this.idleHide);
        }
        int iMax = Math.max(i, systemWindowInsetBottom);
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) this.field.getLayoutParams();
        layoutParams.bottomMargin = Ui.dp(this.context, 12.0f) + iMax;
        this.field.setLayoutParams(layoutParams);
        this.menu.setPadding(0, 0, 0, iMax + Ui.dp(this.context, 76.0f));
        return windowInsets;
    }

    public void setQuery(String str) {
        this.suppress = true;
        this.field.setText(str == null ? "" : str);
        this.field.setSelection(this.field.getText().length());
        this.suppress = false;
        BrowserSearchPanel browserSearchPanel = this.engine;
        if (str == null) {
            str = "";
        }
        browserSearchPanel.setQuery(str);
    }

    public void resetToMain() {
        this.idleHandler.removeCallbacks(this.idleHide);
        setQuery("");
        this.menu.exitSearchRingToMain();
        try {
            InputMethodManager inputMethodManager = (InputMethodManager) this.context.getSystemService("input_method");
            if (inputMethodManager != null) {
                inputMethodManager.hideSoftInputFromWindow(this.field.getWindowToken(), 0);
            }
        } catch (Exception e) {
        }
        this.field.clearFocus();
    }

    public void destroy() {
        this.idleHandler.removeCallbacks(this.idleHide);
        this.menu.setPadding(0, 0, 0, 0);
        this.engine.destroy();
    }
}
