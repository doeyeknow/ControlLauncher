/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;
import android.graphics.Bitmap;
import android.util.Base64;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.security.MessageDigest;
import org.json.JSONObject;

public final class ProvisioningQr {
    public static final String ADMIN_COMPONENT = "app.control.launcher/app.control.launcher.AdminReceiver";
    public static final String APK_URL = "https://launcher.eyeknow.app/control-launcher.apk";

    private ProvisioningQr() {
    }

    public static String signatureChecksum(Context context) {
        Signature[] apkContentsSigners;
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(context.getPackageName(), 134217728);
            if (packageInfo.signingInfo != null) {
                apkContentsSigners = packageInfo.signingInfo.getApkContentsSigners();
            } else {
                apkContentsSigners = null;
            }
            if (apkContentsSigners != null && apkContentsSigners.length != 0) {
                return Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(apkContentsSigners[0].toByteArray()), 10);
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public static String payload(Context context) {
        String strSignatureChecksum = signatureChecksum(context);
        if (strSignatureChecksum == null) {
            return null;
        }
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME", ADMIN_COMPONENT);
            jSONObject.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION", APK_URL);
            jSONObject.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM", strSignatureChecksum);
            jSONObject.put("android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED", true);
            jSONObject.put("android.app.extra.PROVISIONING_SKIP_ENCRYPTION", true);
            return AdminAccount.decoratePayload(context, jSONObject.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public static void show(final Activity activity) {
        if (ProvisioningProfiles.requireAdam(activity)) {
            final String strPayload = payload(activity);
            if (strPayload == null) {
                Toast.makeText(activity, "Could not read Control's signing certificate for the provisioning checksum.", 1).show();
                return;
            }
            LinearLayout linearLayoutColumn = Ui.column(activity);
            int iDp = Ui.dp(activity, 20.0f);
            linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
            TextView textViewBody = Ui.body(activity, "Provision another phone as device owner");
            textViewBody.setTextSize(18.0f);
            linearLayoutColumn.addView(textViewBody);
            linearLayoutColumn.addView(Ui.body(activity, "On the other phone: factory reset it, and on the first setup (welcome) screen tap the same spot six times. The QR scanner opens — scan this code, then join Wi-Fi when prompted. Android downloads Control, verifies its signature, installs it, and sets it device owner before any account is added. Do not add accounts first; provisioning only works on a fresh phone. This is the road for phones where developer options are blocked."), Ui.wrap(0, 10, 0, 0, activity));
            Bitmap bitmapRender = QrRender.render(strPayload, Ui.dp(activity, 280.0f));
            if (bitmapRender != null) {
                ImageView imageView = new ImageView(activity);
                imageView.setImageBitmap(bitmapRender);
                imageView.setBackgroundColor(-1);
                int iDp2 = Ui.dp(activity, 12.0f);
                imageView.setPadding(iDp2, iDp2, iDp2, iDp2);
                LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(Ui.dp(activity, 304.0f), Ui.dp(activity, 304.0f));
                layoutParams.topMargin = Ui.dp(activity, 14.0f);
                layoutParams.gravity = 1;
                linearLayoutColumn.addView(imageView, layoutParams);
            }
            TextView textViewBody2 = Ui.body(activity, strPayload);
            textViewBody2.setTextSize(11.0f);
            textViewBody2.setTextIsSelectable(true);
            linearLayoutColumn.addView(textViewBody2, Ui.wrap(0, 14, 0, 0, activity));
            ScrollView scrollView = new ScrollView(activity);
            scrollView.addView(linearLayoutColumn);
            Ui.dialogBuilder(activity).setView(scrollView).setPositiveButton("Copy payload", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningQr$$ExternalSyntheticLambda0
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ProvisioningQr.lambda$show$0(activity, strPayload, dialogInterface, i);
                }
            }).setNegativeButton("Close", (DialogInterface.OnClickListener) null).show();
        }
    }

    static /* synthetic */ void lambda$show$0(Activity activity, String str, DialogInterface dialogInterface, int i) {
        ClipboardManager clipboardManager = (ClipboardManager) activity.getSystemService("clipboard");
        if (clipboardManager != null) {
            clipboardManager.setPrimaryClip(ClipData.newPlainText("Control provisioning", str));
            Toast.makeText(activity, "Payload copied.", 0).show();
        }
    }
}
