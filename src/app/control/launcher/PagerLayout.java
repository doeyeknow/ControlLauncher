/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.Scroller;
import java.util.function.BooleanSupplier;

public class PagerLayout extends ViewGroup {
    private BooleanSupplier bottomStripGate;
    private BottomStripListener bottomStripListener;
    private ChromeLongPressListener chromeLongPressListener;
    private int current;
    private float downOffset;
    private float downX;
    private float downY;
    private boolean dragging;
    private final int edgePx;
    private Listener listener;
    private long lpDownTime;
    private boolean lpEligible;
    private final Runnable lpFire;
    private final Handler lpHandler;
    private float lpX;
    private float lpY;
    private boolean menuOpen;
    private MenuTouchHandler menuTouchHandler;
    private float offset;
    private int pendingPage;
    private SceneTapListener sceneTapListener;
    private final Scroller scroller;
    private boolean stripDown;
    private float stripDownX;
    private float stripDownY;
    private boolean stripFired;
    private final int stripPx;
    private long tapDownTime;
    private final int touchSlop;
    private WallpaperTapListener wallpaperTapListener;
    private boolean yieldGesture;

    public interface BottomStripListener {
        void onBottomSwipeUp();
    }

    public interface ChromeLongPressListener {
        void onChromeLongPress(float f, float f2);
    }

    public interface Listener {
        void onPageSelected(int i);
    }

    public interface MenuTouchHandler {
        boolean onMenuTouch(MotionEvent motionEvent);
    }

    public interface SceneTapListener {
        boolean onSceneTap(float f, float f2);
    }

    public interface WallpaperTapListener {
        void onWallpaperTap();
    }

    public interface PagerPage {
        void onPageDestroy();

        void onPageHidden();

        void onPageShown();

        boolean ownsHorizontalGesture(float f, float f2);

        default boolean ownsChromeLongPress(float f, float f2) {
            return ownsHorizontalGesture(f, f2);
        }

        default boolean ownsBottomSliderBand(float f, float f2) {
            return false;
        }
    }

    public PagerLayout(Context context) {
        super(context);
        this.lpHandler = new Handler(Looper.getMainLooper());
        this.lpFire = new Runnable() { // from class: app.control.launcher.PagerLayout$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                PagerLayout.this.fireLongPress();
            }
        };
        this.pendingPage = -1;
        this.scroller = new Scroller(context);
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.edgePx = Ui.dp(context, 28.0f);
        this.stripPx = Ui.dp(context, 32.0f);
    }

    public void setBottomStripListener(BottomStripListener bottomStripListener) {
        this.bottomStripListener = bottomStripListener;
    }

    public void setBottomStripGate(BooleanSupplier booleanSupplier) {
        this.bottomStripGate = booleanSupplier;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setChromeLongPressListener(ChromeLongPressListener chromeLongPressListener) {
        this.chromeLongPressListener = chromeLongPressListener;
    }

    public void setWallpaperTapListener(WallpaperTapListener wallpaperTapListener) {
        this.wallpaperTapListener = wallpaperTapListener;
    }

    public void setSceneTapListener(SceneTapListener sceneTapListener) {
        this.sceneTapListener = sceneTapListener;
    }

    public void setMenuTouchHandler(MenuTouchHandler menuTouchHandler) {
        this.menuTouchHandler = menuTouchHandler;
    }

    public void setMenuOpen(boolean z) {
        this.menuOpen = z;
        if (!z) {
            this.lpHandler.removeCallbacks(this.lpFire);
        }
    }

    public boolean isMenuOpen() {
        return this.menuOpen;
    }

    @Override // android.view.ViewGroup, android.view.View
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        if (this.menuOpen) {
            if (CircleMenuView.isAnyMenuOpen()) {
                return this.menuTouchHandler != null && this.menuTouchHandler.onMenuTouch(motionEvent);
            }
            this.menuOpen = false;
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                this.stripDown = getHeight() > 0 && motionEvent.getY() > ((float) (getHeight() - this.stripPx)) && (this.bottomStripGate == null || this.bottomStripGate.getAsBoolean()) && !currentPageOwnsBottomSliderBand(motionEvent.getX(), motionEvent.getY());
                this.stripFired = false;
                this.stripDownX = motionEvent.getX();
                this.stripDownY = motionEvent.getY();
                break;
            case 1:
            case 3:
                if (this.stripFired) {
                    this.stripFired = false;
                    this.stripDown = false;
                    this.lpHandler.removeCallbacks(this.lpFire);
                    return true;
                }
                this.stripDown = false;
                break; // M2: jadx duplicated break removed
            case 2:
                if (this.stripFired) {
                    return true;
                }
                if (this.stripDown && this.bottomStripListener != null) {
                    float y = this.stripDownY - motionEvent.getY();
                    float fAbs = Math.abs(motionEvent.getX() - this.stripDownX);
                    if (y > this.touchSlop * 2 && y > fAbs) {
                        this.stripFired = true;
                        this.lpHandler.removeCallbacks(this.lpFire);
                        MotionEvent motionEventObtain = MotionEvent.obtain(motionEvent.getDownTime(), SystemClock.uptimeMillis(), 3, this.stripDownX, this.stripDownY, 0);
                        super.dispatchTouchEvent(motionEventObtain);
                        motionEventObtain.recycle();
                        this.bottomStripListener.onBottomSwipeUp();
                        return true;
                    }
                }
                break;
        }
        switch (motionEvent.getActionMasked()) {
            case 0:
                this.lpX = motionEvent.getX();
                this.lpY = motionEvent.getY();
                this.lpDownTime = motionEvent.getDownTime();
                this.lpEligible = !computeYieldLongPress(this.lpX, this.lpY);
                this.lpHandler.removeCallbacks(this.lpFire);
                if (this.lpEligible) {
                    this.lpHandler.postDelayed(this.lpFire, 450L);
                }
                break;
            case 1:
            case 3:
                this.lpHandler.removeCallbacks(this.lpFire);
                break;
            case 2:
                if (Math.abs(motionEvent.getX() - this.lpX) > this.touchSlop || Math.abs(motionEvent.getY() - this.lpY) > this.touchSlop) {
                    this.lpHandler.removeCallbacks(this.lpFire);
                }
                break;
        }
        return super.dispatchTouchEvent(motionEvent);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void fireLongPress() {
        if (!this.lpEligible || this.menuOpen) {
            return;
        }
        this.menuOpen = true;
        MotionEvent motionEventObtain = MotionEvent.obtain(this.lpDownTime, SystemClock.uptimeMillis(), 3, this.lpX, this.lpY, 0);
        super.dispatchTouchEvent(motionEventObtain);
        motionEventObtain.recycle();
        if (this.chromeLongPressListener != null) {
            this.chromeLongPressListener.onChromeLongPress(this.lpX, this.lpY);
        }
    }

    public int getCurrentPage() {
        return this.current;
    }

    public void goToPage(int i, boolean z) {
        int childCount = getChildCount();
        if (childCount == 0) {
            return;
        }
        int iMax = Math.max(0, Math.min(childCount - 1, i));
        int width = getWidth();
        if (width == 0) {
            this.pendingPage = iMax;
            return;
        }
        int i2 = width * iMax;
        if (!z) {
            this.scroller.forceFinished(true);
            setOffset(i2);
            settle(iMax);
        } else {
            if (i2 != ((int) this.offset)) {
                this.scroller.forceFinished(true);
                this.scroller.startScroll((int) this.offset, 0, i2 - ((int) this.offset), 0, 260);
                this.pendingPage = iMax;
                postInvalidateOnAnimation();
                return;
            }
            settle(iMax);
        }
    }

    private void settle(int i) {
        if (i == this.current) {
            this.pendingPage = -1;
            return;
        }
        this.current = i;
        this.pendingPage = -1;
        if (this.listener != null) {
            this.listener.onPageSelected(i);
        }
    }

    private void setOffset(float f) {
        this.offset = Math.max(SkyCycle.ICE_SOLID_C, Math.min(Math.max(SkyCycle.ICE_SOLID_C, (getChildCount() - 1) * getWidth()), f));
        requestLayout();
    }

    @Override // android.view.View
    protected void onMeasure(int i, int i2) {
        int size = View.MeasureSpec.getSize(i);
        int size2 = View.MeasureSpec.getSize(i2);
        int iMakeMeasureSpec = View.MeasureSpec.makeMeasureSpec(size, 1073741824);
        int iMakeMeasureSpec2 = View.MeasureSpec.makeMeasureSpec(size2, 1073741824);
        for (int i3 = 0; i3 < getChildCount(); i3++) {
            getChildAt(i3).measure(iMakeMeasureSpec, iMakeMeasureSpec2);
        }
        setMeasuredDimension(size, size2);
    }

    @Override // android.view.ViewGroup, android.view.View
    protected void onLayout(boolean z, int i, int i2, int i3, int i4) {
        int i5 = i3 - i;
        int i6 = i4 - i2;
        if ((this.pendingPage < 0 || this.scroller.isFinished()) && this.pendingPage >= 0) {
            this.offset = this.pendingPage * i5;
            settle(this.pendingPage);
        }
        for (int i7 = 0; i7 < getChildCount(); i7++) {
            int i8 = (int) ((i7 * i5) - this.offset);
            getChildAt(i7).layout(i8, 0, i8 + i5, i6);
        }
    }

    @Override // android.view.View
    public void computeScroll() {
        if (this.scroller.computeScrollOffset()) {
            setOffset(this.scroller.getCurrX());
            postInvalidateOnAnimation();
        } else if (this.pendingPage >= 0) {
            settle(this.pendingPage);
        }
    }

    @Override // android.view.ViewGroup
    public boolean onInterceptTouchEvent(MotionEvent motionEvent) {
        switch (motionEvent.getActionMasked()) {
            case 0:
                if (!this.scroller.isFinished()) {
                    this.scroller.forceFinished(true);
                }
                this.downX = motionEvent.getX();
                this.downY = motionEvent.getY();
                this.downOffset = this.offset;
                this.dragging = false;
                this.yieldGesture = computeYield(motionEvent.getX(), motionEvent.getY());
                return false;
            case 1:
            case 3:
                return false;
            case 2:
                if (this.yieldGesture) {
                    return false;
                }
                float x = motionEvent.getX() - this.downX;
                float y = motionEvent.getY() - this.downY;
                if (Math.abs(x) <= this.touchSlop || Math.abs(x) <= Math.abs(y) * 1.4f) {
                    return false;
                }
                this.dragging = true;
                return true;
            default:
                return false;
        }
    }

    @Override // android.view.View
    public boolean onTouchEvent(MotionEvent motionEvent) {
        switch (motionEvent.getActionMasked()) {
            case 0:
                if (!this.scroller.isFinished()) {
                    this.scroller.forceFinished(true);
                }
                this.downX = motionEvent.getX();
                this.downY = motionEvent.getY();
                this.tapDownTime = motionEvent.getDownTime();
                this.downOffset = this.offset;
                this.dragging = false;
                this.yieldGesture = computeYield(motionEvent.getX(), motionEvent.getY());
                break;
            case 1:
                if (this.dragging) {
                    snapToPage(motionEvent.getX() - this.downX);
                } else if (!this.menuOpen && motionEvent.getEventTime() - this.tapDownTime < 450 && Math.abs(motionEvent.getX() - this.downX) <= this.touchSlop && Math.abs(motionEvent.getY() - this.downY) <= this.touchSlop) {
                    if (!(this.sceneTapListener != null && this.sceneTapListener.onSceneTap(this.downX, this.downY)) && !this.yieldGesture && this.wallpaperTapListener != null) {
                        this.wallpaperTapListener.onWallpaperTap();
                    }
                }
                this.dragging = false;
                break;
            case 2:
                if (!this.yieldGesture) {
                    float x = motionEvent.getX() - this.downX;
                    if (this.dragging || Math.abs(x) > this.touchSlop) {
                        this.dragging = true;
                        setOffset(this.downOffset - x);
                    }
                    break;
                }
                break;
            case 3:
                if (this.dragging) {
                    snapToPage(SkyCycle.ICE_SOLID_C);
                }
                this.dragging = false;
                break;
        }
        return true;
    }

    private void snapToPage(float f) {
        int width = getWidth();
        if (width <= 0 || getChildCount() == 0) {
            return;
        }
        float f2 = width;
        int iRound = Math.round(this.offset / f2);
        int iRound2 = Math.round(this.downOffset / f2);
        if (f < (-width) * 0.22f) {
            iRound = Math.max(iRound, iRound2 + 1);
        }
        if (f > f2 * 0.22f) {
            iRound = Math.min(iRound, iRound2 - 1);
        }
        int iMax = Math.max(0, Math.min(getChildCount() - 1, iRound));
        int i = width * iMax;
        if (i == ((int) this.offset)) {
            settle(iMax);
            return;
        }
        this.pendingPage = iMax;
        this.scroller.startScroll((int) this.offset, 0, i - ((int) this.offset), 0, 240);
        postInvalidateOnAnimation();
    }

    private boolean currentPageOwnsBottomSliderBand(float f, float f2) {
        KeyEvent.Callback childAt = getChildAt(this.current);
        return (childAt instanceof PagerPage) && ((PagerPage) childAt).ownsBottomSliderBand(f, f2);
    }

    private boolean computeYieldLongPress(float f, float f2) {
        int width = getWidth();
        if (width == 0) {
            return false;
        }
        if (currentPageOwnsBottomSliderBand(f, f2)) {
            return true;
        }
        if (f < this.edgePx || f > width - this.edgePx) {
            return false;
        }
        KeyEvent.Callback childAt = getChildAt(this.current);
        if (!(childAt instanceof PagerPage)) {
            return false;
        }
        return ((PagerPage) childAt).ownsChromeLongPress(f, f2);
    }

    private boolean computeYield(float f, float f2) {
        int width = getWidth();
        if (width == 0) {
            return false;
        }
        if (currentPageOwnsBottomSliderBand(f, f2)) {
            return true;
        }
        if (f < this.edgePx || f > width - this.edgePx) {
            return false;
        }
        KeyEvent.Callback childAt = getChildAt(this.current);
        if (!(childAt instanceof PagerPage)) {
            return false;
        }
        return ((PagerPage) childAt).ownsHorizontalGesture(f, f2);
    }
}
