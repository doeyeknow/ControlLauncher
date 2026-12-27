/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import android.content.Intent;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Surface;
import android.view.TextureView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Collections;

public class ScanActivity extends ThemedActivity {
    private static final int REQ_CAMERA = 7101;
    public static final String RESULT_TEXT = "qr_text";
    private Handler bgHandler;
    private HandlerThread bgThread;
    private CameraDevice camera;
    private volatile boolean done;
    private TextureView preview;
    private ImageReader reader;
    private CameraCaptureSession session;

    @Override // app.control.launcher.ThemedActivity
    protected boolean recreateOnThemeChange() {
        return false;
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout linearLayoutColumn = Ui.column(this);
        setContentView(linearLayoutColumn);
        TextView textViewText = Ui.text(this, "Point the camera at the profile QR code.", 16.0f, Ui.TEXT);
        textViewText.setPadding(Ui.dp(this, 20.0f), Ui.dp(this, 20.0f), Ui.dp(this, 20.0f), Ui.dp(this, 12.0f));
        linearLayoutColumn.addView(textViewText);
        this.preview = new TextureView(this);
        linearLayoutColumn.addView(this.preview, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        if (checkSelfPermission("android.permission.CAMERA") != 0) {
            requestPermissions(new String[]{"android.permission.CAMERA"}, 7101);
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i == 7101) {
            if (iArr.length == 0 || iArr[0] != 0) {
                Toast.makeText(this, "Camera permission is needed to scan.", 1).show();
                finish();
            }
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.bgThread = new HandlerThread("scan-bg");
        this.bgThread.start();
        this.bgHandler = new Handler(this.bgThread.getLooper());
        if (this.preview.isAvailable()) {
            openCamera();
        } else {
            this.preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() { // from class: app.control.launcher.ScanActivity.1
                @Override // android.view.TextureView.SurfaceTextureListener
                public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int i, int i2) {
                    ScanActivity.this.openCamera();
                }

                @Override // android.view.TextureView.SurfaceTextureListener
                public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int i, int i2) {
                }

                @Override // android.view.TextureView.SurfaceTextureListener
                public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
                    return true;
                }

                @Override // android.view.TextureView.SurfaceTextureListener
                public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
                }
            });
        }
    }

    @Override // app.control.launcher.ThemedActivity, android.app.Activity
    protected void onPause() {
        closeCamera();
        if (this.bgThread != null) {
            this.bgThread.quitSafely();
            this.bgThread = null;
        }
        super.onPause();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void openCamera() {
        String str;
        if (checkSelfPermission("android.permission.CAMERA") != 0) {
            return;
        }
        try {
            CameraManager cameraManager = (CameraManager) getSystemService("camera");
            String[] cameraIdList = cameraManager.getCameraIdList();
            int length = cameraIdList.length;
            int i = 0;
            while (true) {
                if (i >= length) {
                    str = null;
                    break;
                }
                str = cameraIdList[i];
                Integer num = (Integer) cameraManager.getCameraCharacteristics(str).get(CameraCharacteristics.LENS_FACING);
                if (num != null && num.intValue() == 1) {
                    break;
                } else {
                    i++;
                }
            }
            if (str == null) {
                str = cameraManager.getCameraIdList()[0];
            }
            this.reader = ImageReader.newInstance(1280, 720, 35, 3);
            this.reader.setOnImageAvailableListener(new ImageReader.OnImageAvailableListener() { // from class: app.control.launcher.ScanActivity$$ExternalSyntheticLambda1
                @Override // android.media.ImageReader.OnImageAvailableListener
                public final void onImageAvailable(ImageReader imageReader) {
                    ScanActivity.this.onFrame(imageReader);
                }
            }, this.bgHandler);
            cameraManager.openCamera(str, new CameraDevice.StateCallback() { // from class: app.control.launcher.ScanActivity.2
                @Override // android.hardware.camera2.CameraDevice.StateCallback
                public void onOpened(CameraDevice cameraDevice) {
                    ScanActivity.this.camera = cameraDevice;
                    ScanActivity.this.startSession();
                }

                @Override // android.hardware.camera2.CameraDevice.StateCallback
                public void onDisconnected(CameraDevice cameraDevice) {
                    cameraDevice.close();
                }

                @Override // android.hardware.camera2.CameraDevice.StateCallback
                public void onError(CameraDevice cameraDevice, int i2) {
                    cameraDevice.close();
                }
            }, this.bgHandler);
        } catch (Exception e) {
            Toast.makeText(this, "Camera unavailable: " + e.getMessage(), 1).show();
            finish();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void startSession() {
        try {
            Surface surface = new Surface(this.preview.getSurfaceTexture());
            final CaptureRequest.Builder builderCreateCaptureRequest = this.camera.createCaptureRequest(1);
            builderCreateCaptureRequest.addTarget(surface);
            builderCreateCaptureRequest.addTarget(this.reader.getSurface());
            this.camera.createCaptureSession(Arrays.asList(surface, this.reader.getSurface()), new CameraCaptureSession.StateCallback() { // from class: app.control.launcher.ScanActivity.3
                @Override // android.hardware.camera2.CameraCaptureSession.StateCallback
                public void onConfigured(CameraCaptureSession cameraCaptureSession) {
                    ScanActivity.this.session = cameraCaptureSession;
                    try {
                        builderCreateCaptureRequest.set(CaptureRequest.CONTROL_AF_MODE, 4);
                        cameraCaptureSession.setRepeatingRequest(builderCreateCaptureRequest.build(), null, ScanActivity.this.bgHandler);
                    } catch (Exception e) {
                    }
                }

                @Override // android.hardware.camera2.CameraCaptureSession.StateCallback
                public void onConfigureFailed(CameraCaptureSession cameraCaptureSession) {
                }
            }, this.bgHandler);
        } catch (Exception e) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onFrame(ImageReader imageReader) {
        Image imageAcquireLatestImage = imageReader.acquireLatestImage();
        if (imageAcquireLatestImage == null) {
            return;
        }
        try {
            if (this.done) {
                return;
            }
            Image.Plane plane = imageAcquireLatestImage.getPlanes()[0];
            ByteBuffer buffer = plane.getBuffer();
            int width = imageAcquireLatestImage.getWidth();
            int height = imageAcquireLatestImage.getHeight();
            int rowStride = plane.getRowStride();
            byte[] bArr = new byte[width * height];
            byte[] bArr2 = new byte[rowStride];
            for (int i = 0; i < height; i++) {
                buffer.get(bArr2, 0, Math.min(rowStride, buffer.remaining()));
                System.arraycopy(bArr2, 0, bArr, i * width, width);
            }
            String text = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new PlanarYUVLuminanceSource(bArr, width, height, 0, 0, width, height, false))), Collections.singletonMap(DecodeHintType.TRY_HARDER, Boolean.TRUE)).getText();
            if (text != null && !text.isEmpty()) {
                this.done = true;
                final Intent intent = new Intent();
                intent.putExtra(RESULT_TEXT, text);
                runOnUiThread(new Runnable() { // from class: app.control.launcher.ScanActivity$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        ScanActivity.this.lambda$onFrame$0(intent);
                    }
                });
            }
        } catch (Exception e) {
        } finally {
            imageAcquireLatestImage.close();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$onFrame$0(Intent intent) {
        setResult(-1, intent);
        finish();
    }

    private void closeCamera() {
        try {
            if (this.session != null) {
                this.session.close();
            }
            if (this.camera != null) {
                this.camera.close();
            }
            if (this.reader != null) {
                this.reader.close();
            }
        } catch (Exception e) {
        }
        this.session = null;
        this.camera = null;
        this.reader = null;
    }
}
