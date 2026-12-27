/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.FrameLayout;

public class CameraActivity extends ThemedActivity {
    private CameraPage cameraPage;
    private boolean intentApplied;

    public static void openFloating(Context context) {
        InstalledApps.startFloatingWindow(context, new Intent(context, (Class<?>) CameraActivity.class));
    }

    public static void openFloating(Context context, String str) {
        Intent intent = new Intent(context, (Class<?>) CameraActivity.class);
        if (str != null) {
            intent.putExtra(MainActivity.EXTRA_CAMERA_ID, str);
        }
        InstalledApps.startFloatingWindow(context, intent);
    }

    public static boolean isCameraIntent(Intent intent) {
        return (intent == null || intent.getComponent() == null || !CameraActivity.class.getName().equals(intent.getComponent().getClassName())) ? false : true;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.setBackgroundColor(Ui.BG);
        this.cameraPage = new CameraPage(this);
        frameLayout.addView(this.cameraPage, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.cameraPage.onPageShown();
        if (!this.intentApplied) {
            this.intentApplied = true;
            applyIntent(getIntent());
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        this.cameraPage.onPageHidden();
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.cameraPage.onPageDestroy();
        super.onDestroy();
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        applyIntent(intent);
        this.intentApplied = true;
    }

    private void applyIntent(Intent intent) {
        if (intent != null && this.cameraPage != null && intent.hasExtra(MainActivity.EXTRA_CAMERA_ID)) {
            this.cameraPage.openCameraById(intent.getStringExtra(MainActivity.EXTRA_CAMERA_ID));
        }
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        if (this.cameraPage == null || !this.cameraPage.onBackPressed()) {
            super.onBackPressed();
        }
    }

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }
}
