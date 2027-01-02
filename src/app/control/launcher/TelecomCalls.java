/* M1 provenance: jadx-no-source. jadx of 3.294; no Java source existed. Baseline 3.294/499. */
package app.control.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.telecom.DisconnectCause;
import android.telecom.PhoneAccount;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.commons.lang3.StringUtils;

public final class TelecomCalls {
    public static final String ACCOUNT_ID = "control-relay";
    public static final String EXTRA_CALL_ID = "control_call_id";
    public static final String EXTRA_OFFER = "control_offer";
    public static final String EXTRA_PEER_NAME = "control_peer_name";
    public static final String EXTRA_PEER_NUMBER = "control_peer_number";
    public static final String EXTRA_PEER_PUB = "control_peer_pub";
    public static final String EXTRA_VIDEO = "control_video";
    static final Map<String, ControlConnectionService.ControlConnection> LIVE = new ConcurrentHashMap();
    static final Set<String> LOCAL_END = ConcurrentHashMap.newKeySet();
    public static final String PHONE_NUMBERS_WHY = "Android requires the READ_PHONE_NUMBERS permission before the system phone app will register and enable Control's calling account. Grant it, then tap Register again.";

    private TelecomCalls() {
    }

    public static boolean hasPhoneNumbersPermission(Context context) {
        try {
            return context.checkSelfPermission("android.permission.READ_PHONE_NUMBERS") == 0;
        } catch (Throwable th) {
            return false;
        }
    }

    public static PhoneAccountHandle handle(Context context) {
        return new PhoneAccountHandle(new ComponentName(context, (Class<?>) ControlConnectionService.class), ACCOUNT_ID);
    }

    private static TelecomManager tm(Context context) {
        try {
            return (TelecomManager) context.getSystemService(TelecomManager.class);
        } catch (Throwable th) {
            return null;
        }
    }

    private static String stamp() {
        return new SimpleDateFormat("HH:mm", Locale.US).format(new Date());
    }

    private static String recordRegister(Context context, String str) {
        String str2 = str + " at " + stamp();
        try {
            Prefs.get(context).edit().putString(Prefs.KEY_TELECOM_LAST_REGISTER, str2).apply();
        } catch (Throwable th) {
        }
        OwnLog.log(context, "Telecom", "Register: " + str2);
        return str2;
    }

    public static String lastRegisterLine(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_TELECOM_LAST_REGISTER, "");
            if (string.isEmpty()) {
                return "Last Register tap: none recorded yet.";
            }
            return "Last Register tap: " + string + ".";
        } catch (Throwable th) {
            return "Last Register tap: unknown.";
        }
    }

    public static String registerWithOutcome(Context context) {
        String str;
        try {
            TelecomManager telecomManagerTm = tm(context);
            if (telecomManagerTm == null) {
                return recordRegister(context, "FAILED — Android gave no TelecomManager on this phone");
            }
            if (!hasPhoneNumbersPermission(context)) {
                return recordRegister(context, "FAILED — missing READ_PHONE_NUMBERS permission. Android requires the READ_PHONE_NUMBERS permission before the system phone app will register and enable Control's calling account. Grant it, then tap Register again.");
            }
            boolean zIsRegistered = isRegistered(context);
            boolean zIsEnabled = isEnabled(context);
            String strMyNumber = CallManager.myNumber(context);
            if (strMyNumber == null || strMyNumber.isEmpty()) {
                strMyNumber = "Control";
            }
            Uri uriFromParts = Uri.fromParts("tel", strMyNumber, null);
            telecomManagerTm.registerPhoneAccount(PhoneAccount.builder(handle(context), "Control").setAddress(uriFromParts).setSubscriptionAddress(uriFromParts).setCapabilities(10).setSupportedUriSchemes(Collections.singletonList("tel")).setShortDescription("Control relay calls" + (strMyNumber.matches("[1-9][0-9]{4}") ? " \u00b7 " + strMyNumber : "")).setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher)).build());
            PhoneAccount phoneAccount = telecomManagerTm.getPhoneAccount(handle(context));
            if (phoneAccount == null) {
                return recordRegister(context, "FAILED — Android accepted the call but the account is not listed afterwards (Samsung may be hiding it)");
            }
            if (!phoneAccount.hasCapabilities(2)) {
                return recordRegister(context, "registered WITHOUT call-provider capability (capabilities=" + phoneAccount.getCapabilities() + ") — system phone app may refuse it");
            }
            if (phoneAccount.isEnabled()) {
                if (zIsEnabled) {
                    str = "already registered and ON — system phone app should ring relay calls";
                } else {
                    str = "registered and ON — system phone app should ring relay calls";
                }
                return recordRegister(context, str);
            }
            return recordRegister(context, (zIsRegistered ? "already registered" : "registered OK") + ", but System phone app is OFF — tap Enable in Calling accounts and turn Control ON");
        } catch (Throwable th) {
            return recordRegister(context, "FAILED — Android refused: " + String.valueOf(th));
        }
    }

    /**
     * 3.389: after 5-digit migration the Android calling
     * account must show the new primary number, not the
     * old alias. Re-register only when the stored
     * account address differs; silent no-op without the
     * permission (the Register road names that honestly).
     */
    public static void refreshAddressIfNeeded(Context context) {
        try {
            if (!hasPhoneNumbersPermission(context)) return;
            TelecomManager tm = tm(context);
            if (tm == null) return;
            PhoneAccount account = tm.getPhoneAccount(handle(context));
            if (account == null) return;
            String my = CallManager.myNumber(context);
            if (my == null || my.isEmpty()) return;
            String current = "";
            try {
                if (account.getAddress() != null) {
                    current = account.getAddress()
                            .getSchemeSpecificPart();
                }
            } catch (Throwable t) {}
            if (!my.equals(current)) {
                registerWithOutcome(context);
            }
        } catch (Throwable t) {}
    }

    public static boolean ensureRegistered(Context context) {
        try {
            if (isRegistered(context)) {
                refreshAddressIfNeeded(context);
                return true;
            }
            return isRegistered(context) && !registerWithOutcome(context).startsWith("FAILED");
        } catch (Throwable th) {
            OwnLog.log(context, "Telecom", "registerPhoneAccount failed: " + String.valueOf(th));
            return false;
        }
    }

    public static boolean isRegistered(Context context) {
        try {
            TelecomManager telecomManagerTm = tm(context);
            return (telecomManagerTm == null || telecomManagerTm.getPhoneAccount(handle(context)) == null) ? false : true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static boolean isEnabled(Context context) {
        PhoneAccount phoneAccount;
        try {
            TelecomManager telecomManagerTm = tm(context);
            return (telecomManagerTm == null || (phoneAccount = telecomManagerTm.getPhoneAccount(handle(context))) == null || !phoneAccount.isEnabled()) ? false : true;
        } catch (Throwable th) {
            return false;
        }
    }

    public static String systemPhoneAppLine(Context context) {
        if (isEnabled(context)) {
            return "System phone app: ON";
        }
        return "System phone app: OFF — tap to enable";
    }

    private static void recordRing(Context context, String str) {
        try {
            Prefs.get(context).edit().putString(Prefs.KEY_TELECOM_LAST_RING, str + " at " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date())).apply();
        } catch (Throwable th) {
        }
        OwnLog.log(context, "Telecom", str);
    }

    public static String lastRingLine(Context context) {
        try {
            String string = Prefs.get(context).getString(Prefs.KEY_TELECOM_LAST_RING, "");
            return string.isEmpty() ? "Last ring: none recorded yet." : "Last ring: " + string + ".";
        } catch (Throwable th) {
            return "Last ring: unknown.";
        }
    }

    public static String stateLine(Context context) {
        String str = systemPhoneAppLine(context) + StringUtils.LF;
        if (!hasPhoneNumbersPermission(context)) {
            return str + "Missing permission: READ_PHONE_NUMBERS. Android requires the READ_PHONE_NUMBERS permission before the system phone app will register and enable Control's calling account. Grant it, then tap Register again.\n" + lastRegisterLine(context) + StringUtils.LF + lastRingLine(context);
        }
        if (!isRegistered(context)) {
            return str + "Control's calling account is not registered yet. Tap Register, then Open Calling accounts and turn Control ON. Android reserves that tap; Control cannot enable itself. Until then calls ring on Control's own screen, not the stock phone app.\n" + lastRegisterLine(context) + StringUtils.LF + lastRingLine(context);
        }
        if (!isEnabled(context)) {
            return str + "Control is registered but switched OFF in Android Calling accounts, so the stock phone app cannot ring relay calls. Tap Open Calling accounts and turn Control ON. Until then calls ring on Control's own screen.\n" + lastRegisterLine(context) + StringUtils.LF + lastRingLine(context);
        }
        return str + "Control is enabled in Android Calling accounts. Relay calls are handed to the stock phone app's in-call UI and stay there when answered, with system audio routing and call log.\n" + lastRegisterLine(context) + StringUtils.LF + lastRingLine(context);
    }

    public static String openCallingAccounts(Context context) {
        String strRegisterWithOutcome = registerWithOutcome(context);
        if (strRegisterWithOutcome.startsWith("FAILED")) {
            return strRegisterWithOutcome;
        }
        try {
            Intent intent = new Intent("android.telecom.action.CHANGE_PHONE_ACCOUNTS");
            intent.addFlags(268435456);
            context.startActivity(intent);
            OwnLog.log(context, "Telecom", "Opened Calling accounts");
            return "Opened Android Calling accounts — turn Control ON.";
        } catch (Throwable th) {
            try {
                Intent intent2 = new Intent("android.settings.MANAGE_DEFAULT_APPS_SETTINGS");
                intent2.addFlags(268435456);
                context.startActivity(intent2);
                OwnLog.log(context, "Telecom", "Calling accounts intent refused (" + String.valueOf(th) + "); opened Default apps");
                return "Android refused the Calling accounts screen (" + String.valueOf(th) + "); opened Default apps instead.";
            } catch (Throwable th2) {
                OwnLog.log(context, "Telecom", "Calling accounts open failed: " + String.valueOf(th2));
                return "Couldn't open Calling accounts: " + String.valueOf(th2);
            }
        }
    }

    private static Uri addressFor(String str, String str2) {
        if (str2 != null && !str2.isEmpty()) {
            str = str2;
        } else if (str == null || str.isEmpty()) {
            str = "Control";
        }
        return Uri.fromParts("tel", str, null);
    }

    public static boolean ringIncoming(Context context, String str, String str2, String str3, String str4) {
        return ringIncoming(context, str, str2, str3, "", str4);
    }

    public static boolean ringIncoming(Context context, String str, String str2, String str3, String str4, String str5) {
        try {
            ensureRegistered(context);
            if (!isRegistered(context)) {
                recordRing(context, "Control fallback screen — calling account was not registered");
                return false;
            }
            if (!isEnabled(context)) {
                recordRing(context, "Control fallback screen — system phone app OFF (Control not enabled in Calling accounts)");
                return false;
            }
            TelecomManager telecomManagerTm = tm(context);
            if (telecomManagerTm == null) {
                recordRing(context, "Control fallback screen — no TelecomManager");
                return false;
            }
            Bundle bundle = new Bundle();
            bundle.putParcelable("android.telecom.extra.INCOMING_CALL_ADDRESS", addressFor(str3, str4));
            bundle.putString(EXTRA_CALL_ID, str);
            bundle.putString(EXTRA_PEER_PUB, str2);
            bundle.putString(EXTRA_PEER_NAME, str3);
            if (str4 == null) {
                str4 = "";
            }
            bundle.putString(EXTRA_PEER_NUMBER, str4);
            bundle.putString(EXTRA_OFFER, str5);
            telecomManagerTm.addNewIncomingCall(handle(context), bundle);
            recordRing(context, "handed to system phone app");
            return true;
        } catch (Throwable th) {
            recordRing(context, "Control fallback screen — telecom refused: " + String.valueOf(th));
            return false;
        }
    }

    public static boolean placeOutgoing(Context context, String str, String str2, String str3, boolean z) {
        return placeOutgoing(context, str, str2, str3, "", z);
    }

    public static boolean placeOutgoing(Context context, String str, String str2, String str3, String str4, boolean z) {
        TelecomManager telecomManagerTm;
        try {
            if (!isEnabled(context) || (telecomManagerTm = tm(context)) == null) {
                return false;
            }
            Bundle bundle = new Bundle();
            bundle.putParcelable("android.telecom.extra.PHONE_ACCOUNT_HANDLE", handle(context));
            Bundle bundle2 = new Bundle();
            bundle2.putString(EXTRA_CALL_ID, str);
            bundle2.putString(EXTRA_PEER_PUB, str2);
            bundle2.putString(EXTRA_PEER_NAME, str3);
            bundle2.putString(EXTRA_PEER_NUMBER, str4 == null ? "" : str4);
            bundle2.putBoolean(EXTRA_VIDEO, z);
            bundle.putBundle("android.telecom.extra.OUTGOING_CALL_EXTRAS", bundle2);
            if (z) {
                bundle.putInt("android.telecom.extra.START_CALL_WITH_VIDEO_STATE", 3);
            }
            telecomManagerTm.placeCall(addressFor(str3, str4), bundle);
            OwnLog.log(context, "Telecom", "outgoing call placed via telecom");
            return true;
        } catch (Throwable th) {
            OwnLog.log(context, "Telecom", "placeCall failed: " + String.valueOf(th));
            return false;
        }
    }

    public static void setActive(String str) {
        try {
            ControlConnectionService.ControlConnection controlConnection = LIVE.get(str);
            if (controlConnection != null) {
                controlConnection.setActive();
            }
        } catch (Throwable th) {
        }
    }

    public static void disconnect(String str, int i) {
        try {
            LOCAL_END.add(str);
            ControlConnectionService.ControlConnection controlConnectionRemove = LIVE.remove(str);
            if (controlConnectionRemove != null) {
                controlConnectionRemove.setDisconnected(new DisconnectCause(i));
                controlConnectionRemove.destroy();
            }
        } catch (Throwable th) {
        }
    }

    public static boolean setSpeaker(String str, boolean z) {
        int i;
        try {
            ControlConnectionService.ControlConnection controlConnection = LIVE.get(str);
            if (controlConnection == null) {
                return false;
            }
            if (z) {
                i = 8;
            } else {
                i = 1;
            }
            controlConnection.setAudioRoute(i);
            return true;
        } catch (Throwable th) {
            return false;
        }
    }
}
