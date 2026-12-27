/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import org.apache.commons.lang3.time.DateUtils;
import org.bouncycastle.jcajce.util.AnnotatedPrivateKey;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ProvisioningProfiles {
    static final String ADAM_NUMBER = "6353522";
    private static final String KEY = "profiles_json";
    private static final String KEY_APPLIED = "applied_profile";
    private static final String PREFS = "provisioning_profiles";

    public interface IntentExtras {
        String get(String str);
    }

    private ProvisioningProfiles() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, 0);
    }

    static JSONArray load(Context context) {
        try {
            String string = prefs(context).getString(KEY, null);
            if (string != null) {
                return new JSONArray(string);
            }
        } catch (Exception e) {
        }
        return new JSONArray();
    }

    private static void save(Context context, JSONArray jSONArray) {
        prefs(context).edit().putString(KEY, jSONArray.toString()).apply();
    }

    private static JSONObject find(JSONArray jSONArray, String str) {
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i);
            if (jSONObjectOptJSONObject != null && str.equals(jSONObjectOptJSONObject.optString("id"))) {
                return jSONObjectOptJSONObject;
            }
        }
        return null;
    }

    private static JSONObject newProfile(String str) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("id", UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.US));
            jSONObject.put(FinderChrome.SORT_NAME, str);
            jSONObject.put("created", System.currentTimeMillis());
            jSONObject.put("expiryDays", 0);
            jSONObject.put("revoked", false);
            jSONObject.put("uses", 0);
            jSONObject.put("lastIssued", 0);
            jSONObject.put("leaveSystemApps", true);
            jSONObject.put("skipEncryption", true);
            jSONObject.put("wifiDebugOnBoot", false);
            jSONObject.put("orgName", "");
            jSONObject.put("lockInfo", "");
            jSONObject.put("devices", new JSONArray());
        } catch (Exception e) {
        }
        return jSONObject;
    }

    static boolean expired(JSONObject jSONObject) {
        int iOptInt = jSONObject.optInt("expiryDays", 0);
        if (iOptInt <= 0) {
            return false;
        }
        return System.currentTimeMillis() > jSONObject.optLong("created", 0L) + (((long) iOptInt) * DateUtils.MILLIS_PER_DAY);
    }

    static String status(JSONObject jSONObject) {
        if (jSONObject.optBoolean("revoked", false)) {
            return "REVOKED";
        }
        return expired(jSONObject) ? "EXPIRED" : "active";
    }

    private static String date(long j) {
        return j <= 0 ? "never" : new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(j));
    }

    static String payload(Context context, JSONObject jSONObject) {
        String strSignatureChecksum = ProvisioningQr.signatureChecksum(context);
        if (strSignatureChecksum == null) {
            return null;
        }
        try {
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME", ProvisioningQr.ADMIN_COMPONENT);
            jSONObject2.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION", ProvisioningQr.APK_URL);
            jSONObject2.put("android.app.extra.PROVISIONING_DEVICE_ADMIN_SIGNATURE_CHECKSUM", strSignatureChecksum);
            jSONObject2.put("android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED", jSONObject.optBoolean("leaveSystemApps", true));
            jSONObject2.put("android.app.extra.PROVISIONING_SKIP_ENCRYPTION", jSONObject.optBoolean("skipEncryption", true));
            JSONObject jSONObject3 = new JSONObject();
            jSONObject3.put("control_profile_id", jSONObject.optString("id"));
            jSONObject3.put("control_profile_name", jSONObject.optString(FinderChrome.SORT_NAME));
            jSONObject3.put("control_org_name", jSONObject.optString("orgName"));
            jSONObject3.put("control_lock_info", jSONObject.optString("lockInfo"));
            jSONObject3.put("control_wifi_debug_on_boot", jSONObject.optBoolean("wifiDebugOnBoot", false) ? "1" : "0");
            jSONObject2.put("android.app.extra.PROVISIONING_ADMIN_EXTRAS_BUNDLE", jSONObject3);
            return AdminAccount.decoratePayload(context, jSONObject2.toString());
        } catch (Exception e) {
            return null;
        }
    }

    public static void onProvisioned(Context context, IntentExtras intentExtras) {
        AdminAccount.onProvisioned(context, intentExtras);
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("id", intentExtras.get("control_profile_id"));
            jSONObject.put(FinderChrome.SORT_NAME, intentExtras.get("control_profile_name"));
            jSONObject.put("at", System.currentTimeMillis());
            prefs(context).edit().putString(KEY_APPLIED, jSONObject.toString()).apply();
            DevicePolicyManager devicePolicyManager = (DevicePolicyManager) context.getSystemService("device_policy");
            ComponentName componentName = new ComponentName(context, (Class<?>) AdminReceiver.class);
            if (devicePolicyManager != null && devicePolicyManager.isDeviceOwnerApp(context.getPackageName())) {
                String str = intentExtras.get("control_org_name");
                if (str != null && !str.isEmpty()) {
                    try {
                        devicePolicyManager.setOrganizationName(componentName, str);
                    } catch (Exception e) {
                    }
                }
                String str2 = intentExtras.get("control_lock_info");
                if (str2 != null && !str2.isEmpty()) {
                    try {
                        devicePolicyManager.setDeviceOwnerLockScreenInfo(componentName, str2);
                    } catch (Exception e2) {
                    }
                }
                if ("1".equals(intentExtras.get("control_wifi_debug_on_boot"))) {
                    try {
                        AdbWifiBoot.setEnabled(context, true);
                    } catch (Exception e3) {
                    }
                }
            }
        } catch (Exception e4) {
        }
    }

    public static String appliedProfile(Context context) {
        return prefs(context).getString(KEY_APPLIED, null);
    }

    /* JADX WARN: Unreachable blocks removed: 7, instructions: 10 */
    static boolean isAdamAccount(Context context) {
        return AdminAccount.isAdmin(context);
    }

    /* JADX WARN: Unreachable blocks removed: 17, instructions: 47 */
    static boolean requireAdam(Activity activity) {
        return AdminAccount.requireAdmin(activity);
    }

    public static void showManager(final Activity activity) {
        int i;
        String str;
        int i2;
        char c;
        LinearLayout linearLayout;
        if (requireAdam(activity)) {
            JSONArray jSONArrayLoad = load(activity);
            LinearLayout linearLayoutColumn = Ui.column(activity);
            int iDp = Ui.dp(activity, 18.0f);
            linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
            TextView textViewBody = Ui.body(activity, "Provisioning profiles");
            textViewBody.setTextSize(18.0f);
            linearLayoutColumn.addView(textViewBody);
            int i3 = 0;
            char c2 = '\b';
            linearLayoutColumn.addView(Ui.body(activity, "Profiles Control issues for device-owner provisioning. Each has its own QR, expiry, policies, and device records. Revoking/expiring stops Control issuing that QR again — a QR already printed cannot be un-printed; Android accepts it offline on a factory-reset phone."), Ui.wrap(0, 8, 0, 0, activity));
            String strAppliedProfile = appliedProfile(activity);
            if (strAppliedProfile != null) {
                linearLayoutColumn.addView(Ui.body(activity, "This phone was provisioned by profile: " + strAppliedProfile), Ui.wrap(0, 8, 0, 0, activity));
            }
            Button button = Ui.button(activity, "＋ New profile", true);
            linearLayoutColumn.addView(button, Ui.wrap(0, 12, 0, 0, activity));
            if (jSONArrayLoad.length() == 0) {
                linearLayoutColumn.addView(Ui.body(activity, "No profiles yet. Create one, then Show QR and scan it from a factory-reset phone's setup screen (tap welcome screen six times)."), Ui.wrap(0, 12, 0, 0, activity));
            }
            int i4 = 0;
            while (i4 < jSONArrayLoad.length()) {
                JSONObject jSONObjectOptJSONObject = jSONArrayLoad.optJSONObject(i4);
                if (jSONObjectOptJSONObject == null) {
                    jSONArrayLoad = jSONArrayLoad;
                    linearLayout = linearLayoutColumn;
                    i2 = i3;
                    c = c2;
                } else {
                    JSONArray jSONArrayOptJSONArray = jSONObjectOptJSONObject.optJSONArray("devices");
                    if (jSONArrayOptJSONArray == null) {
                        i = i3;
                    } else {
                        int i5 = i3;
                        i = i5;
                        while (i5 < jSONArrayOptJSONArray.length()) {
                            JSONObject jSONObjectOptJSONObject2 = jSONArrayOptJSONArray.optJSONObject(i5);
                            if (jSONObjectOptJSONObject2 != null && "installed".equals(jSONObjectOptJSONObject2.optString("status"))) {
                                i++;
                            }
                            i5++;
                        }
                    }
                    String strOptString = jSONObjectOptJSONObject.optString(FinderChrome.SORT_NAME);
                    String strOptString2 = jSONObjectOptJSONObject.optString("id");
                    String strStatus = status(jSONObjectOptJSONObject);
                    int iOptInt = jSONObjectOptJSONObject.optInt("uses", i3);
                    String strDate = date(jSONObjectOptJSONObject.optLong("lastIssued", 0L));
                    int length = jSONArrayOptJSONArray == null ? i3 : jSONArrayOptJSONArray.length();
                    if (jSONObjectOptJSONObject.optInt("expiryDays", i3) > 0) {
                        str = " · expires " + date(jSONObjectOptJSONObject.optLong("created", 0L) + (((long) jSONObjectOptJSONObject.optInt("expiryDays", 0)) * DateUtils.MILLIS_PER_DAY));
                    } else {
                        str = " · no expiry";
                    }
                    i2 = 0;
                    Button button2 = Ui.button(activity, strOptString + "  [" + strOptString2 + "] · " + strStatus + "\nIssued " + iOptInt + "× · last " + strDate + " · devices " + i + SharePayload.PAGE_PATH + length + " installed" + str, false);
                    final String strOptString3 = jSONObjectOptJSONObject.optString("id");
                    button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda0
                        @Override // android.view.View.OnClickListener
                        public final void onClick(View view) {
                            ProvisioningProfiles.showProfile(activity, strOptString3);
                        }
                    });
                    c = '\b';
                    linearLayout = linearLayoutColumn;
                    linearLayout.addView(button2, Ui.wrap(0, 8, 0, 0, activity));
                }
                c2 = c;
                i3 = i2;
                linearLayoutColumn = linearLayout;
                i4++;
                jSONArrayLoad = jSONArrayLoad;
            }
            ScrollView scrollView = new ScrollView(activity);
            scrollView.addView(linearLayoutColumn);
            final AlertDialog alertDialogCreate = Ui.dialogBuilder(activity).setView(scrollView).setNegativeButton("Close", (DialogInterface.OnClickListener) null).create();
            button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda1
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ProvisioningProfiles.lambda$showManager$1(alertDialogCreate, activity, view);
                }
            });
            alertDialogCreate.show();
        }
    }

    static /* synthetic */ void lambda$showManager$1(AlertDialog alertDialog, Activity activity, View view) {
        alertDialog.dismiss();
        editProfile(activity, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void showProfile(final Activity activity, final String str) {
        String str2;
        final JSONArray jSONArrayLoad = load(activity);
        final JSONObject jSONObjectFind = find(jSONArrayLoad, str);
        if (jSONObjectFind == null) {
            showManager(activity);
            return;
        }
        LinearLayout linearLayoutColumn = Ui.column(activity);
        int iDp = Ui.dp(activity, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        TextView textViewBody = Ui.body(activity, jSONObjectFind.optString(FinderChrome.SORT_NAME) + "  [" + str + "]");
        textViewBody.setTextSize(18.0f);
        linearLayoutColumn.addView(textViewBody);
        linearLayoutColumn.addView(Ui.body(activity, "Status: " + status(jSONObjectFind) + "\nCreated: " + date(jSONObjectFind.optLong("created", 0L)) + "\nQR issued: " + jSONObjectFind.optInt("uses", 0) + "×, last " + date(jSONObjectFind.optLong("lastIssued", 0L)) + "\nPolicies: leave system apps=" + jSONObjectFind.optBoolean("leaveSystemApps", true) + ", skip encryption=" + jSONObjectFind.optBoolean("skipEncryption", true) + ", wireless debugging on boot=" + jSONObjectFind.optBoolean("wifiDebugOnBoot", false) + (jSONObjectFind.optString("orgName").isEmpty() ? "" : "\nOrganization: " + jSONObjectFind.optString("orgName")) + (jSONObjectFind.optString("lockInfo").isEmpty() ? "" : "\nLock-screen info: " + jSONObjectFind.optString("lockInfo"))), Ui.wrap(0, 8, 0, 0, activity));
        JSONArray jSONArrayOptJSONArray = jSONObjectFind.optJSONArray("devices");
        linearLayoutColumn.addView(Ui.body(activity, "Devices:"), Ui.wrap(0, 12, 0, 0, activity));
        if (jSONArrayOptJSONArray == null || jSONArrayOptJSONArray.length() == 0) {
            linearLayoutColumn.addView(Ui.body(activity, "No device records yet — add one when you issue this profile to a phone."), Ui.wrap(0, 4, 0, 0, activity));
        } else {
            for (int i = 0; i < jSONArrayOptJSONArray.length(); i++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i);
                if (jSONObjectOptJSONObject != null) {
                    linearLayoutColumn.addView(Ui.body(activity, "• " + jSONObjectOptJSONObject.optString(AnnotatedPrivateKey.LABEL) + " — " + jSONObjectOptJSONObject.optString("status") + " (" + date(jSONObjectOptJSONObject.optLong("at", 0L)) + ")"), Ui.wrap(0, 4, 0, 0, activity));
                }
            }
        }
        boolean zEquals = "active".equals(status(jSONObjectFind));
        if (!zEquals) {
            str2 = "QR disabled (" + status(jSONObjectFind) + ")";
        } else {
            str2 = "Show provisioning QR";
        }
        Button button = Ui.button(activity, str2, zEquals);
        button.setEnabled(zEquals);
        Button button2 = Ui.button(activity, "Edit profile", false);
        Button button3 = Ui.button(activity, "Add device record", false);
        Button button4 = Ui.button(activity, "Mark a device installed", false);
        final boolean zOptBoolean = jSONObjectFind.optBoolean("revoked", false);
        Button button5 = Ui.button(activity, zOptBoolean ? "Restore (un-revoke)" : "Revoke profile", false);
        Button button6 = Ui.button(activity, "Delete profile", false);
        linearLayoutColumn.addView(button, Ui.wrap(0, 14, 0, 0, activity));
        linearLayoutColumn.addView(button2, Ui.wrap(0, 8, 0, 0, activity));
        linearLayoutColumn.addView(button3, Ui.wrap(0, 8, 0, 0, activity));
        linearLayoutColumn.addView(button4, Ui.wrap(0, 8, 0, 0, activity));
        linearLayoutColumn.addView(button5, Ui.wrap(0, 8, 0, 0, activity));
        linearLayoutColumn.addView(button6, Ui.wrap(0, 8, 0, 0, activity));
        ScrollView scrollView = new ScrollView(activity);
        scrollView.addView(linearLayoutColumn);
        final AlertDialog alertDialogCreate = Ui.dialogBuilder(activity).setView(scrollView).setNegativeButton("Back", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda11
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                ProvisioningProfiles.showManager(activity);
            }
        }).create();
        button.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ProvisioningProfiles.lambda$showProfile$3(alertDialogCreate, activity, str, view);
            }
        });
        button2.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda13
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ProvisioningProfiles.lambda$showProfile$4(alertDialogCreate, activity, str, view);
            }
        });
        button3.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda14
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ProvisioningProfiles.lambda$showProfile$5(alertDialogCreate, activity, str, view);
            }
        });
        button4.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ProvisioningProfiles.lambda$showProfile$6(alertDialogCreate, activity, str, view);
            }
        });
        button5.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda16
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ProvisioningProfiles.lambda$showProfile$7(jSONObjectFind, zOptBoolean, activity, jSONArrayLoad, alertDialogCreate, str, view);
            }
        });
        button6.setOnClickListener(new View.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda17
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Activity activity2 = activity;
                Ui.dialogBuilder(activity2).setTitle("Delete profile?").setMessage("Removes the profile and its device records from this phone. Phones already provisioned keep working; a printed QR still works offline.").setPositiveButton("Delete", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda9
                    @Override // android.content.DialogInterface.OnClickListener
                    public final void onClick(DialogInterface dialogInterface, int i2) {
                        ProvisioningProfiles.lambda$showProfile$8(jSONArrayLoad, str, activity2, alertDialogCreate, dialogInterface, i2);
                    }
                }).setNegativeButton("Cancel", (DialogInterface.OnClickListener) null).show();
            }
        });
        alertDialogCreate.show();
    }

    static /* synthetic */ void lambda$showProfile$3(AlertDialog alertDialog, Activity activity, String str, View view) {
        alertDialog.dismiss();
        showQr(activity, str);
    }

    static /* synthetic */ void lambda$showProfile$4(AlertDialog alertDialog, Activity activity, String str, View view) {
        alertDialog.dismiss();
        editProfile(activity, str);
    }

    static /* synthetic */ void lambda$showProfile$5(AlertDialog alertDialog, Activity activity, String str, View view) {
        alertDialog.dismiss();
        deviceDialog(activity, str, "issued");
    }

    static /* synthetic */ void lambda$showProfile$6(AlertDialog alertDialog, Activity activity, String str, View view) {
        alertDialog.dismiss();
        deviceDialog(activity, str, "installed");
    }

    static /* synthetic */ void lambda$showProfile$7(JSONObject jSONObject, boolean z, Activity activity, JSONArray jSONArray, AlertDialog alertDialog, String str, View view) {
        try {
            jSONObject.put("revoked", !z);
        } catch (Exception e) {
        }
        save(activity, jSONArray);
        alertDialog.dismiss();
        Toast.makeText(activity, z ? "Profile restored." : "Profile revoked — Control will not issue its QR again.", 1).show();
        showProfile(activity, str);
    }

    static /* synthetic */ void lambda$showProfile$8(JSONArray jSONArray, String str, Activity activity, AlertDialog alertDialog, DialogInterface dialogInterface, int i) {
        JSONArray jSONArray2 = new JSONArray();
        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
            JSONObject jSONObjectOptJSONObject = jSONArray.optJSONObject(i2);
            if (jSONObjectOptJSONObject != null && !str.equals(jSONObjectOptJSONObject.optString("id"))) {
                jSONArray2.put(jSONObjectOptJSONObject);
            }
        }
        save(activity, jSONArray2);
        alertDialog.dismiss();
        showManager(activity);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void deviceDialog(final Activity activity, final String str, final String str2) {
        String str3;
        final EditText editText = new EditText(activity);
        editText.setHint("Device label (e.g. Moto G Play, kitchen)");
        AlertDialog.Builder builderDialogBuilder = Ui.dialogBuilder(activity);
        if ("installed".equals(str2)) {
            str3 = "Mark device installed";
        } else {
            str3 = "Add device record";
        }
        builderDialogBuilder.setTitle(str3).setView(editText).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda4
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ProvisioningProfiles.lambda$deviceDialog$10(activity, str, editText, str2, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda5
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ProvisioningProfiles.showProfile(activity, str);
            }
        }).show();
    }

    static /* synthetic */ void lambda$deviceDialog$10(Activity activity, String str, EditText editText, String str2, DialogInterface dialogInterface, int i) {
        JSONArray jSONArrayLoad = load(activity);
        JSONObject jSONObjectFind = find(jSONArrayLoad, str);
        if (jSONObjectFind == null) {
            return;
        }
        String strTrim = editText.getText().toString().trim();
        if (strTrim.isEmpty()) {
            strTrim = "Unnamed device";
        }
        try {
            JSONArray jSONArrayOptJSONArray = jSONObjectFind.optJSONArray("devices");
            if (jSONArrayOptJSONArray == null) {
                jSONArrayOptJSONArray = new JSONArray();
                jSONObjectFind.put("devices", jSONArrayOptJSONArray);
            }
            JSONObject jSONObject = null;
            for (int i2 = 0; i2 < jSONArrayOptJSONArray.length(); i2++) {
                JSONObject jSONObjectOptJSONObject = jSONArrayOptJSONArray.optJSONObject(i2);
                if (jSONObjectOptJSONObject != null && strTrim.equalsIgnoreCase(jSONObjectOptJSONObject.optString(AnnotatedPrivateKey.LABEL))) {
                    jSONObject = jSONObjectOptJSONObject;
                }
            }
            if (jSONObject == null) {
                jSONObject = new JSONObject();
                jSONObject.put(AnnotatedPrivateKey.LABEL, strTrim);
                jSONArrayOptJSONArray.put(jSONObject);
            }
            jSONObject.put("status", str2);
            jSONObject.put("at", System.currentTimeMillis());
        } catch (Exception e) {
        }
        save(activity, jSONArrayLoad);
        showProfile(activity, str);
    }

    private static void editProfile(final Activity activity, final String str) {
        String str2;
        final JSONArray jSONArrayLoad = load(activity);
        final JSONObject jSONObjectFind = str == null ? null : find(jSONArrayLoad, str);
        final JSONObject jSONObjectNewProfile = jSONObjectFind != null ? jSONObjectFind : newProfile("New profile");
        LinearLayout linearLayoutColumn = Ui.column(activity);
        int iDp = Ui.dp(activity, 18.0f);
        linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
        if (jSONObjectFind == null) {
            str2 = "New provisioning profile";
        } else {
            str2 = "Edit profile [" + str + "]";
        }
        linearLayoutColumn.addView(Ui.body(activity, str2));
        final EditText editTextField = field(activity, linearLayoutColumn, "Profile name", jSONObjectNewProfile.optString(FinderChrome.SORT_NAME));
        final EditText editTextField2 = field(activity, linearLayoutColumn, "Expiry in days (0 = never)", String.valueOf(jSONObjectNewProfile.optInt("expiryDays", 0)));
        editTextField2.setInputType(2);
        final EditText editTextField3 = field(activity, linearLayoutColumn, "Organization name (optional)", jSONObjectNewProfile.optString("orgName"));
        final EditText editTextField4 = field(activity, linearLayoutColumn, "Lock-screen info (optional)", jSONObjectNewProfile.optString("lockInfo"));
        final CheckBox checkBoxCheck = check(activity, linearLayoutColumn, "Leave all system apps enabled", jSONObjectNewProfile.optBoolean("leaveSystemApps", true));
        final CheckBox checkBoxCheck2 = check(activity, linearLayoutColumn, "Skip encryption", jSONObjectNewProfile.optBoolean("skipEncryption", true));
        final CheckBox checkBoxCheck3 = check(activity, linearLayoutColumn, "Wireless debugging on boot (applied on device)", jSONObjectNewProfile.optBoolean("wifiDebugOnBoot", false));
        ScrollView scrollView = new ScrollView(activity);
        scrollView.addView(linearLayoutColumn);
        Ui.dialogBuilder(activity).setView(scrollView).setPositiveButton("Save", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda2
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ProvisioningProfiles.lambda$editProfile$12(editTextField, jSONObjectNewProfile, editTextField2, editTextField3, editTextField4, checkBoxCheck, checkBoxCheck2, checkBoxCheck3, jSONObjectFind, jSONArrayLoad, activity, dialogInterface, i);
            }
        }).setNegativeButton("Cancel", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda3
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i) {
                ProvisioningProfiles.lambda$editProfile$13(jSONObjectFind, activity, str, dialogInterface, i);
            }
        }).show();
    }

    static /* synthetic */ void lambda$editProfile$12(EditText editText, JSONObject jSONObject, EditText editText2, EditText editText3, EditText editText4, CheckBox checkBox, CheckBox checkBox2, CheckBox checkBox3, JSONObject jSONObject2, JSONArray jSONArray, Activity activity, DialogInterface dialogInterface, int i) {
        int i2;
        try {
            String strTrim = editText.getText().toString().trim();
            if (strTrim.isEmpty()) {
                strTrim = "Profile";
            }
            jSONObject.put(FinderChrome.SORT_NAME, strTrim);
            try {
                i2 = Integer.parseInt(editText2.getText().toString().trim());
            } catch (Exception e) {
                i2 = 0;
            }
            jSONObject.put("expiryDays", Math.max(0, i2));
            jSONObject.put("orgName", editText3.getText().toString().trim());
            jSONObject.put("lockInfo", editText4.getText().toString().trim());
            jSONObject.put("leaveSystemApps", checkBox.isChecked());
            jSONObject.put("skipEncryption", checkBox2.isChecked());
            jSONObject.put("wifiDebugOnBoot", checkBox3.isChecked());
        } catch (Exception e2) {
        }
        if (jSONObject2 == null) {
            jSONArray.put(jSONObject);
        }
        save(activity, jSONArray);
        showProfile(activity, jSONObject.optString("id"));
    }

    static /* synthetic */ void lambda$editProfile$13(JSONObject jSONObject, Activity activity, String str, DialogInterface dialogInterface, int i) {
        if (jSONObject != null) {
            showProfile(activity, str);
        } else {
            showManager(activity);
        }
    }

    private static EditText field(Activity activity, LinearLayout linearLayout, String str, String str2) {
        EditText editText = new EditText(activity);
        editText.setHint(str);
        editText.setText(str2);
        linearLayout.addView(editText, Ui.wrap(0, 10, 0, 0, activity));
        return editText;
    }

    private static CheckBox check(Activity activity, LinearLayout linearLayout, String str, boolean z) {
        CheckBox checkBox = new CheckBox(activity);
        checkBox.setText(str);
        checkBox.setChecked(z);
        linearLayout.addView(checkBox, Ui.wrap(0, 6, 0, 0, activity));
        return checkBox;
    }

    private static void showQr(final Activity activity, final String str) {
        JSONArray jSONArrayLoad = load(activity);
        JSONObject jSONObjectFind = find(jSONArrayLoad, str);
        if (jSONObjectFind == null) {
            showManager(activity);
            return;
        }
        if (!"active".equals(status(jSONObjectFind))) {
            Toast.makeText(activity, "Profile is " + status(jSONObjectFind) + " — QR not issued.", 1).show();
            showProfile(activity, str);
            return;
        }
        String strPayload = payload(activity, jSONObjectFind);
        if (strPayload != null) {
            try {
                jSONObjectFind.put("uses", jSONObjectFind.optInt("uses", 0) + 1);
                jSONObjectFind.put("lastIssued", System.currentTimeMillis());
            } catch (Exception e) {
            }
            save(activity, jSONArrayLoad);
            LinearLayout linearLayoutColumn = Ui.column(activity);
            int iDp = Ui.dp(activity, 20.0f);
            linearLayoutColumn.setPadding(iDp, iDp, iDp, iDp);
            TextView textViewBody = Ui.body(activity, jSONObjectFind.optString(FinderChrome.SORT_NAME) + "  [" + str + "]");
            textViewBody.setTextSize(18.0f);
            linearLayoutColumn.addView(textViewBody);
            linearLayoutColumn.addView(Ui.body(activity, "Factory-reset phone: tap the welcome screen six times, scan this QR, join Wi-Fi when prompted. Android installs Control as device owner and applies this profile's policies. Then mark the device installed in this profile's records."), Ui.wrap(0, 8, 0, 0, activity));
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
            Ui.dialogBuilder(activity).setView(scrollView).setPositiveButton("Mark device installed", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda7
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ProvisioningProfiles.deviceDialog(activity, str, "installed");
                }
            }).setNegativeButton("Back", new DialogInterface.OnClickListener() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda8
                @Override // android.content.DialogInterface.OnClickListener
                public final void onClick(DialogInterface dialogInterface, int i) {
                    ProvisioningProfiles.showProfile(activity, str);
                }
            }).show();
            return;
        }
        Toast.makeText(activity, "Could not read Control's signing certificate.", 1).show();
    }

    public static IntentExtras fromBundle(final Bundle bundle) {
        return new IntentExtras() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda10
            @Override // app.control.launcher.ProvisioningProfiles.IntentExtras
            public final String get(String str) {
                return ProvisioningProfiles.lambda$fromBundle$16(bundle, str);
            }
        };
    }

    static /* synthetic */ String lambda$fromBundle$16(Bundle bundle, String str) {
        Object obj;
        if (bundle == null || (obj = bundle.get(str)) == null) {
            return null;
        }
        return String.valueOf(obj);
    }

    public static IntentExtras fromPersistable(final PersistableBundle persistableBundle) {
        return new IntentExtras() { // from class: app.control.launcher.ProvisioningProfiles$$ExternalSyntheticLambda6
            @Override // app.control.launcher.ProvisioningProfiles.IntentExtras
            public final String get(String str) {
                return ProvisioningProfiles.lambda$fromPersistable$17(persistableBundle, str);
            }
        };
    }

    static /* synthetic */ String lambda$fromPersistable$17(PersistableBundle persistableBundle, String str) {
        Object obj;
        if (persistableBundle == null || (obj = persistableBundle.get(str)) == null) {
            return null;
        }
        return String.valueOf(obj);
    }
}
