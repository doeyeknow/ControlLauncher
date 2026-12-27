/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.app.role.RoleManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.cmp.PKIFailureInfo;

public final class AssistantRole {
    private AssistantRole() {
    }

    public static boolean roleHeld(Context context) {
        try {
            RoleManager roleManager = (RoleManager) context.getSystemService(RoleManager.class);
            return roleManager != null && roleManager.isRoleHeld("android.app.role.ASSISTANT");
        } catch (Throwable th) {
            return false;
        }
    }

    public static String voiceServiceSetting(Context context) {
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "voice_interaction_service");
            return string == null ? "(unset)" : string;
        } catch (Throwable th) {
            return "(unreadable)";
        }
    }

    public static String recognitionSetting(Context context) {
        try {
            String string = Settings.Secure.getString(context.getContentResolver(), "voice_recognition_service");
            return string == null ? "(unset)" : string;
        } catch (Throwable th) {
            return "(unreadable)";
        }
    }

    public static String assistResolver(Context context) {
        try {
            ResolveInfo resolveInfoResolveActivity = context.getPackageManager().resolveActivity(new Intent("android.intent.action.ASSIST"), 65536);
            if (resolveInfoResolveActivity != null && resolveInfoResolveActivity.activityInfo != null) {
                return resolveInfoResolveActivity.activityInfo.packageName + SharePayload.PAGE_PATH + resolveInfoResolveActivity.activityInfo.name;
            }
            return "(none)";
        } catch (Throwable th) {
            return "(unreadable)";
        }
    }

    public static List<ComponentName> voiceServices(Context context) {
        ArrayList arrayList = new ArrayList();
        try {
            for (ResolveInfo resolveInfo : context.getPackageManager().queryIntentServices(new Intent("android.service.voice.VoiceInteractionService"), PKIFailureInfo.unsupportedVersion)) {
                if (resolveInfo.serviceInfo != null) {
                    arrayList.add(new ComponentName(resolveInfo.serviceInfo.packageName, resolveInfo.serviceInfo.name));
                }
            }
        } catch (Throwable th) {
        }
        return arrayList;
    }

    public static List<ComponentName> googleVoiceServices(Context context) {
        ArrayList arrayList = new ArrayList();
        for (ComponentName componentName : voiceServices(context)) {
            String packageName = componentName.getPackageName();
            if (packageName.contains("google") || packageName.contains("gsa")) {
                if (!packageName.equals(context.getPackageName())) {
                    arrayList.add(componentName);
                }
            }
        }
        return arrayList;
    }

    public static boolean componentEnabled(Context context, ComponentName componentName) {
        try {
            int componentEnabledSetting = context.getPackageManager().getComponentEnabledSetting(componentName);
            return (componentEnabledSetting == 2 || componentEnabledSetting == 3 || componentEnabledSetting == 4) ? false : true;
        } catch (Throwable th) {
            return true;
        }
    }

    public static boolean googleAssistantDisabled(Context context) {
        List<ComponentName> listGoogleVoiceServices = googleVoiceServices(context);
        if (listGoogleVoiceServices.isEmpty()) {
            return false;
        }
        Iterator<ComponentName> it = listGoogleVoiceServices.iterator();
        while (it.hasNext()) {
            if (componentEnabled(context, it.next())) {
                return false;
            }
        }
        return true;
    }

    public static String setGoogleAssistantEnabled(Context context, boolean z) {
        List<ComponentName> listGoogleVoiceServices = googleVoiceServices(context);
        if (listGoogleVoiceServices.isEmpty()) {
            return "No Google voice-interaction service found to " + (z ? "enable." : "disable.");
        }
        StringBuilder sb = new StringBuilder();
        for (ComponentName componentName : listGoogleVoiceServices) {
            PrivilegedHelperClient.Result componentEnabled = PrivilegedHelperClient.setComponentEnabled(componentName.getPackageName(), componentName.getClassName(), z);
            boolean zComponentEnabled = componentEnabled(context, componentName);
            sb.append(componentName.flattenToShortString()).append(": ").append(zComponentEnabled == z ? "verified " + (z ? "enabled" : "disabled") : "still " + (zComponentEnabled ? "enabled" : "disabled") + " (" + componentEnabled.message + ")").append(StringUtils.LF);
        }
        OwnLog.log(context, "Assistant", (z ? "Enabled" : "Disabled") + " Google assistant components:\n" + String.valueOf(sb));
        return sb.toString().trim();
    }

    public static String statusLine(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("Assistant role held by Control: ").append(roleHeld(context) ? "YES" : "NO").append(StringUtils.LF);
        sb.append("voice_interaction_service: ").append(voiceServiceSetting(context)).append(StringUtils.LF);
        sb.append("ACTION_ASSIST resolves to: ").append(assistResolver(context)).append(StringUtils.LF);
        sb.append("Voice-input (recognition) service: ").append(recognitionSetting(context)).append(" — separate setting, does not own Home long-press\n");
        sb.append("Voice services on phone:\n");
        for (ComponentName componentName : voiceServices(context)) {
            sb.append("  ").append(componentName.flattenToShortString()).append(componentEnabled(context, componentName) ? " [enabled]" : " [DISABLED]").append(StringUtils.LF);
        }
        sb.append("\nIf the role says YES and Google still opens, it is not the assistant role: Circle to Search owns Home long-press on Samsung (Settings → Display → Navigation bar → Circle to Search: off), and the side key is separate (Settings → Advanced features → Side button). Digital assistant default lives at Settings → Apps → Default apps → Digital assistant app.");
        return sb.toString();
    }
}
